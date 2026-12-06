package com.agricraft.agricraft.gametest;

import com.agricraft.agricraft.api.AgriApi;
import com.agricraft.agricraft.common.block.GrateBlock;
import com.agricraft.agricraft.common.block.IrrigationChannelBlock;
import com.agricraft.agricraft.common.block.IrrigationTankBlock;
import com.agricraft.agricraft.api.config.AgriCraftConfig;
import com.agricraft.agricraft.common.irrigation.IrrigationChannelBlockEntity;
import com.agricraft.agricraft.common.irrigation.IrrigationTankBlockEntity;
import com.agricraft.agricraft.common.irrigation.Materials;
import com.agricraft.agricraft.common.irrigation.SprinklerBlockEntity;
import com.agricraft.agricraft.common.registry.AgriBlocks;
import com.agricraft.agricraft.common.registry.AgriItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

import static com.agricraft.agricraft.gametest.AgriCraftGameTests.PLATFORM;
import static com.agricraft.agricraft.gametest.AgriCraftGameTests.dropped;
import static com.agricraft.agricraft.gametest.AgriCraftGameTests.items;
import static com.agricraft.agricraft.gametest.AgriCraftGameTests.remove;
import static com.agricraft.agricraft.gametest.AgriCraftGameTests.survivalPlayer;
import static com.agricraft.agricraft.gametest.AgriCraftGameTests.use;

/**
 * GameTests for the irrigation blocks ported from AgriCraft 3 (1.16.5): tanks, channels, valves, sprinklers, grates,
 * their material recipes and the village greenhouses.
 */
@GameTestHolder(AgriApi.MOD_ID)
@PrefixGameTestTemplate(false)
public class IrrigationGameTests {

	// ---------------------------------------------------------------- helpers

	/** Places the item on top of the block below pos, as a player would. */
	static void place(GameTestHelper h, ServerPlayer player, ItemStack stack, BlockPos pos) {
		Item item = stack.getItem();
		use(h, player, stack, pos.below(), Direction.UP);
		h.assertTrue(h.getBlockState(pos).getBlock() == Block.byItem(item),
				"placing " + item + " at " + pos + " failed, found " + h.getBlockState(pos));
	}

	static IrrigationTankBlockEntity tank(GameTestHelper h, BlockPos pos) {
		if (h.getBlockEntity(pos) instanceof IrrigationTankBlockEntity tank) {
			return tank;
		}
		throw new GameTestAssertException("no tank at " + pos);
	}

	static IrrigationChannelBlockEntity channel(GameTestHelper h, BlockPos pos) {
		if (h.getBlockEntity(pos) instanceof IrrigationChannelBlockEntity channel) {
			return channel;
		}
		throw new GameTestAssertException("no channel at " + pos);
	}

	static IFluidHandler fluidHandler(GameTestHelper h, BlockPos pos) {
		IFluidHandler handler = h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, h.absolutePos(pos), Direction.UP);
		if (handler == null) {
			throw new GameTestAssertException("no fluid handler at " + pos);
		}
		return handler;
	}

	static void channelRow(GameTestHelper h, Block block, BlockPos... positions) {
		for (BlockPos pos : positions) {
			h.setBlock(pos, block);
		}
	}

	static ItemStack stack(Item item, int count) {
		return new ItemStack(item, count);
	}

	static void near(GameTestHelper h, int actual, int expected, int tolerance, String what) {
		h.assertTrue(Math.abs(actual - expected) <= tolerance, what + ": expected " + expected + " (±" + tolerance + "), got " + actual);
	}

	// ---------------------------------------------------------------- tanks

	/** Buckets fill and empty a tank, and its fluid capability takes water but not lava. */
	@GameTest(template = PLATFORM)
	public static void tankBucketsAndFluidHandler(GameTestHelper h) {
		ServerPlayer player = survivalPlayer(h);
		BlockPos pos = new BlockPos(4, 2, 4);
		place(h, player, stack(AgriItems.IRRIGATION_TANK.get(), 4), pos);
		IrrigationTankBlockEntity tank = tank(h, pos);
		h.assertTrue(tank.getContent() == 0 && tank.getCapacity() == 8000, "a new tank should be empty with 8000 mB room");

		ItemStack bucket = new ItemStack(Items.WATER_BUCKET);
		use(h, player, bucket, pos, Direction.UP);
		h.assertTrue(tank.getContent() == 1000, "a water bucket should add 1000 mB, has " + tank.getContent());
		h.assertTrue(player.getItemInHand(InteractionHand.MAIN_HAND).is(Items.BUCKET), "the player should get the empty bucket back");
		h.assertTrue(h.getBlockState(pos.east()).isAir() && h.getBlockState(pos.above()).isAir(), "the bucket placed water next to the tank");

		use(h, player, new ItemStack(Items.BUCKET), pos, Direction.UP);
		h.assertTrue(tank.getContent() == 0, "an empty bucket should take the water out, left " + tank.getContent());
		h.assertTrue(player.getItemInHand(InteractionHand.MAIN_HAND).is(Items.WATER_BUCKET), "the player should get a water bucket");

		IFluidHandler handler = fluidHandler(h, pos);
		h.assertTrue(handler.fill(new FluidStack(Fluids.LAVA, 1000), IFluidHandler.FluidAction.EXECUTE) == 0, "the tank took lava");
		h.assertTrue(handler.fill(new FluidStack(Fluids.WATER, 9000), IFluidHandler.FluidAction.EXECUTE) == 8000, "the tank should take 8000 mB of water");
		h.assertTrue(h.getBlockState(pos).getValue(IrrigationTankBlock.WATER), "a full tank should be marked as holding water");
		FluidStack drained = handler.drain(3000, IFluidHandler.FluidAction.EXECUTE);
		h.assertTrue(drained.is(Fluids.WATER) && drained.getAmount() == 3000 && tank.getContent() == 5000, "draining 3000 mB failed: " + drained.getAmount() + ", left " + tank.getContent());
		remove(h, player);
		h.succeed();
	}

	/**
	 * Tanks that fill a box join: two in a row, then four in a 2x1x2 box. They share their water, split up again when
	 * one is broken, and join again.
	 */
	@GameTest(template = PLATFORM)
	public static void tankMultiBlockFormsAndSplits(GameTestHelper h) {
		ServerPlayer player = survivalPlayer(h);
		ItemStack tanks = stack(AgriItems.IRRIGATION_TANK.get(), 16);
		BlockPos a = new BlockPos(6, 2, 6), b = new BlockPos(7, 2, 6), c = new BlockPos(6, 2, 7), d = new BlockPos(7, 2, 7);
		place(h, player, tanks, a);
		place(h, player, tanks, b);
		h.assertTrue(tank(h, a).isMultiBlock() && tank(h, a).getMultiBlockVolume() == 2, "two tanks in a row should join");
		place(h, player, tanks, c);
		h.assertTrue(!tank(h, c).isMultiBlock() && tank(h, a).getMultiBlockVolume() == 2, "three tanks in an L shape should not join");
		place(h, player, tanks, d);
		for (BlockPos pos : List.of(a, b, c, d)) {
			IrrigationTankBlockEntity tank = tank(h, pos);
			h.assertTrue(tank.isMultiBlock() && tank.getMultiBlockVolume() == 4 && tank.getCapacity() == 32000, "tank at " + pos + " did not join the 2x1x2 tank");
		}
		h.assertTrue(h.getBlockState(a).getValue(IrrigationTankBlock.EAST) == IrrigationTankBlock.Connection.TANK, "joined tanks should open towards each other");

		// half full: every block of the one layer is more than half full
		h.assertTrue(fluidHandler(h, d).fill(new FluidStack(Fluids.WATER, 16000), IFluidHandler.FluidAction.EXECUTE) == 16000, "filling the joined tank failed");
		for (BlockPos pos : List.of(a, b, c, d)) {
			h.assertTrue(tank(h, pos).getContent() == 16000, "every block should see the shared water, " + pos + " sees " + tank(h, pos).getContent());
			h.assertTrue(h.getBlockState(pos).getValue(IrrigationTankBlock.WATER), "block " + pos + " should be marked as holding water");
		}

		// breaking one block splits the tank; the others keep the water at the same height, and the broken one leaves water
		player.gameMode.destroyBlock(h.absolutePos(d));
		h.assertTrue(h.getBlockState(d).is(Blocks.WATER), "a broken tank holding water should leave water, found " + h.getBlockState(d));
		h.assertTrue(dropped(h, d, AgriItems.IRRIGATION_TANK.get()), "the broken tank should drop itself");
		for (BlockPos pos : List.of(a, b, c)) {
			IrrigationTankBlockEntity tank = tank(h, pos);
			h.assertFalse(tank.isMultiBlock(), "tank at " + pos + " is still joined");
			near(h, tank.getContent(), 4000, 1, "water left in " + pos);
		}

		// putting the block back joins them again, with their water
		place(h, player, tanks, d);
		IrrigationTankBlockEntity origin = tank(h, a);
		h.assertTrue(origin.isMultiBlock() && origin.isMultiBlockOrigin(), "the tanks did not join again");
		near(h, origin.getContent(), 12000, 3, "water after joining again");
		remove(h, player);
		h.succeed();
	}

	/** Tanks of different materials do not join. Breaking a tank drops it with its material. */
	@GameTest(template = PLATFORM)
	public static void tankMaterials(GameTestHelper h) {
		ServerPlayer player = survivalPlayer(h);
		ItemStack oak = stack(AgriItems.IRRIGATION_TANK.get(), 8);
		ItemStack spruce = Materials.stack(AgriItems.IRRIGATION_TANK.get(), Blocks.SPRUCE_PLANKS);
		spruce.setCount(8);
		BlockPos a = new BlockPos(6, 2, 6), b = new BlockPos(7, 2, 6), c = new BlockPos(6, 2, 7), d = new BlockPos(7, 2, 7);
		place(h, player, oak, a);
		place(h, player, oak, b);
		place(h, player, oak, c);
		place(h, player, spruce, d);
		h.assertTrue(tank(h, d).getMaterial() == Blocks.SPRUCE_PLANKS, "the tank should be spruce, is " + tank(h, d).getMaterial());
		h.assertFalse(tank(h, d).isMultiBlock(), "oak and spruce tanks joined");
		h.assertTrue(tank(h, a).getMultiBlockVolume() == 2 && !tank(h, c).isMultiBlock(), "only the two oak tanks in a row should join");

		player.gameMode.destroyBlock(h.absolutePos(d));
		h.assertTrue(items(h, d).stream().anyMatch(e -> e.getItem().is(AgriItems.IRRIGATION_TANK.get()) && Materials.get(e.getItem()) == Blocks.SPRUCE_PLANKS),
				"the spruce tank should drop a spruce tank");
		h.assertTrue(Materials.stack(AgriItems.IRRIGATION_TANK.get(), Blocks.OAK_PLANKS).getComponentsPatch().isEmpty(), "oak tanks should stack with plain ones");
		remove(h, player);
		h.succeed();
	}

	/** A ladder can be put on a tank, makes it climbable, and drops with it. */
	@GameTest(template = PLATFORM)
	public static void tankLadder(GameTestHelper h) {
		ServerPlayer player = survivalPlayer(h);
		BlockPos pos = new BlockPos(4, 2, 4);
		place(h, player, stack(AgriItems.IRRIGATION_TANK.get(), 1), pos);
		ItemStack ladders = stack(Items.LADDER, 2);
		use(h, player, ladders, pos, Direction.NORTH);
		BlockState state = h.getBlockState(pos);
		h.assertTrue(state.getValue(IrrigationTankBlock.LADDER) && ladders.getCount() == 1, "the ladder was not attached");
		h.assertTrue(state.isLadder(h.getLevel(), h.absolutePos(pos), player), "a tank with a ladder should be climbable");
		player.gameMode.destroyBlock(h.absolutePos(pos));
		h.assertTrue(dropped(h, pos, Items.LADDER), "the ladder should drop with the tank");
		remove(h, player);
		h.succeed();
	}

	/** Rain fills the top of an open tank. */
	@GameTest(template = PLATFORM, batch = "irrigation_rain", timeoutTicks = 400, skyAccess = true)
	public static void tankFillsWithRain(GameTestHelper h) {
		BlockPos pos = new BlockPos(7, 2, 7);
		h.setBlock(pos, AgriBlocks.IRRIGATION_TANK.get());
		h.getLevel().setWeatherParameters(0, 6000, true, false);
		h.succeedWhen(() -> {
			int content = tank(h, pos).getContent();
			h.assertTrue(content > 0, "no rain water in the tank yet (raining at the tank: "
					+ h.getLevel().isRainingAt(h.absolutePos(pos.above())) + ")");
			h.getLevel().setWeatherParameters(6000, 0, false, false);
		});
	}

	// ---------------------------------------------------------------- channels and valves

	/** Water spreads along a channel until the channels hold the same amount, and no water is lost. */
	@GameTest(template = PLATFORM)
	public static void channelsBalance(GameTestHelper h) {
		BlockPos a = new BlockPos(3, 2, 7), b = new BlockPos(4, 2, 7), c = new BlockPos(5, 2, 7);
		channelRow(h, AgriBlocks.IRRIGATION_CHANNEL.get(), a, b);
		h.setBlock(c, AgriBlocks.IRRIGATION_CHANNEL_HOLLOW.get());
		h.assertTrue(h.getBlockState(a).getValue(IrrigationChannelBlock.EAST), "channel at " + a + " should connect to its neighbour");
		h.assertTrue(channel(h, a).pushWater(450, true) == 450, "the channel should take 450 mB");
		h.succeedWhen(() -> {
			int sum = channel(h, a).getContent() + channel(h, b).getContent() + channel(h, c).getContent();
			h.assertTrue(sum == 450, "water was lost or made: " + sum);
			for (BlockPos pos : List.of(a, b, c)) {
				near(h, channel(h, pos).getContent(), 150, 6, "channel " + pos);
			}
		});
	}

	/** A full tank fills the channel next to it, and the channel shows it is connected. */
	@GameTest(template = PLATFORM)
	public static void tankFeedsChannel(GameTestHelper h) {
		ServerPlayer player = survivalPlayer(h);
		BlockPos tankPos = new BlockPos(6, 2, 7), channelPos = new BlockPos(7, 2, 7);
		place(h, player, stack(AgriItems.IRRIGATION_TANK.get(), 1), tankPos);
		place(h, player, stack(AgriItems.IRRIGATION_CHANNEL.get(), 1), channelPos);
		h.assertTrue(h.getBlockState(tankPos).getValue(IrrigationTankBlock.EAST) == IrrigationTankBlock.Connection.CHANNEL, "the tank should show the channel connection");
		h.assertTrue(h.getBlockState(channelPos).getValue(IrrigationChannelBlock.WEST), "the channel should connect to the tank");
		tank(h, tankPos).pushWater(8000, true);
		remove(h, player);
		h.succeedWhen(() -> {
			h.assertTrue(channel(h, channelPos).getContent() == 500, "the channel should fill up, has " + channel(h, channelPos).getContent());
			h.assertTrue(tank(h, tankPos).getContent() == 7500, "the tank should have given 500 mB, has " + tank(h, tankPos).getContent());
		});
	}

	/** A valve is attached with the valve item, turned by hand, and a closed valve stops the water. */
	@GameTest(template = PLATFORM, timeoutTicks = 200)
	public static void valveBlocksFlow(GameTestHelper h) {
		ServerPlayer player = survivalPlayer(h);
		BlockPos a = new BlockPos(3, 2, 7), b = new BlockPos(4, 2, 7), c = new BlockPos(5, 2, 7);
		channelRow(h, AgriBlocks.IRRIGATION_CHANNEL.get(), a, b, c);
		ItemStack valves = stack(AgriItems.CHANNEL_VALVE.get(), 2);
		use(h, player, valves, b, Direction.UP);
		h.assertTrue(h.getBlockState(b).getValue(IrrigationChannelBlock.VALVE) == IrrigationChannelBlock.Valve.OPEN && valves.getCount() == 1, "the valve was not attached");
		use(h, player, ItemStack.EMPTY, b, Direction.UP);
		h.assertTrue(h.getBlockState(b).getValue(IrrigationChannelBlock.VALVE) == IrrigationChannelBlock.Valve.CLOSED, "turning the valve by hand should close it");
		channel(h, a).pushWater(500, true);
		h.startSequence()
				.thenExecuteAfter(40, () -> {
					h.assertTrue(channel(h, b).getContent() == 0 && channel(h, c).getContent() == 0, "water went through a closed valve");
					use(h, player, ItemStack.EMPTY, b, Direction.UP);
					h.assertTrue(h.getBlockState(b).getValue(IrrigationChannelBlock.VALVE) == IrrigationChannelBlock.Valve.OPEN, "the valve did not open");
				})
				.thenWaitUntil(() -> h.assertTrue(channel(h, c).getContent() > 100, "water did not pass the opened valve"))
				.thenExecute(() -> {
					player.gameMode.destroyBlock(h.absolutePos(b));
					h.assertTrue(dropped(h, b, AgriItems.CHANNEL_VALVE.get()) && dropped(h, b, AgriItems.IRRIGATION_CHANNEL.get()), "a channel with a valve should drop both");
					remove(h, player);
				})
				.thenSucceed();
	}

	/** Valves in hollow channels follow redstone: closed while powered. They can't be turned by hand. */
	@GameTest(template = PLATFORM)
	public static void hollowValveFollowsRedstone(GameTestHelper h) {
		ServerPlayer player = survivalPlayer(h);
		BlockPos pos = new BlockPos(7, 2, 7);
		h.setBlock(pos, AgriBlocks.IRRIGATION_CHANNEL_HOLLOW.get());
		use(h, player, stack(AgriItems.CHANNEL_VALVE.get(), 1), pos, Direction.UP);
		h.assertTrue(h.getBlockState(pos).getValue(IrrigationChannelBlock.VALVE) == IrrigationChannelBlock.Valve.OPEN, "the valve was not attached");
		h.setBlock(pos.north(), Blocks.REDSTONE_BLOCK);
		h.assertTrue(h.getBlockState(pos).getValue(IrrigationChannelBlock.VALVE) == IrrigationChannelBlock.Valve.CLOSED, "a powered hollow valve should close");
		use(h, player, ItemStack.EMPTY, pos, Direction.UP);
		h.assertTrue(h.getBlockState(pos).getValue(IrrigationChannelBlock.VALVE) == IrrigationChannelBlock.Valve.CLOSED, "a hollow valve turned by hand");
		h.setBlock(pos.north(), Blocks.AIR);
		h.assertTrue(h.getBlockState(pos).getValue(IrrigationChannelBlock.VALVE) == IrrigationChannelBlock.Valve.OPEN, "the valve should open when the power goes");
		// a valve attached while powered starts closed
		BlockPos other = new BlockPos(9, 2, 7);
		h.setBlock(other, AgriBlocks.IRRIGATION_CHANNEL_HOLLOW.get());
		h.setBlock(other.north(), Blocks.REDSTONE_BLOCK);
		use(h, player, stack(AgriItems.CHANNEL_VALVE.get(), 1), other, Direction.UP);
		h.assertTrue(h.getBlockState(other).getValue(IrrigationChannelBlock.VALVE) == IrrigationChannelBlock.Valve.CLOSED, "a valve attached under power should close");
		remove(h, player);
		h.succeed();
	}

	// ---------------------------------------------------------------- sprinkler

	/**
	 * A sprinkler under a channel with water wets farmland below plants and gives plants growth ticks. The growth
	 * chance is set to 1 for the test, and a cactus (which ages on every random tick) shows the ticks.
	 */
	@GameTest(template = PLATFORM, batch = "irrigation_sprinkler", timeoutTicks = 400)
	public static void sprinklerWatersAndGrows(GameTestHelper h) {
		ServerPlayer player = survivalPlayer(h);
		BlockPos channelPos = new BlockPos(7, 5, 7), sprinklerPos = new BlockPos(7, 4, 7);
		ItemStack spruceChannel = Materials.stack(AgriItems.IRRIGATION_CHANNEL.get(), Blocks.SPRUCE_PLANKS);
		h.setBlock(channelPos.below(), Blocks.STONE);
		place(h, player, spruceChannel, channelPos);
		h.setBlock(channelPos.below(), Blocks.AIR);
		use(h, player, stack(AgriItems.SPRINKLER.get(), 1), channelPos, Direction.DOWN);
		h.assertBlockPresent(AgriBlocks.SPRINKLER.get(), sprinklerPos);
		SprinklerBlockEntity sprinkler = (SprinklerBlockEntity) h.getBlockEntity(sprinklerPos);
		h.assertTrue(sprinkler.getMaterial() == Blocks.SPRUCE_PLANKS, "the sprinkler should look like its channel");
		remove(h, player);

		BlockPos farmland = new BlockPos(5, 1, 5), wheat = farmland.above();
		h.setBlock(farmland, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 0));
		h.setBlock(wheat, Blocks.WHEAT);
		BlockPos cactus = new BlockPos(9, 2, 9);
		h.setBlock(cactus.below(2), Blocks.STONE);// sand falls
		h.setBlock(cactus.below(), Blocks.SAND);
		h.setBlock(cactus, Blocks.CACTUS);

		double chance = AgriCraftConfig.SPRINKLE_GROWTH_CHANCE.get();
		AgriCraftConfig.SPRINKLE_GROWTH_CHANCE.set(1.0);
		h.assertFalse(sprinkler.isActive(), "a dry sprinkler should not run");
		channel(h, channelPos).pushWater(500, true);
		h.succeedWhen(() -> {
			h.assertTrue(sprinkler.isActive(), "the sprinkler did not start");
			h.assertTrue(h.getBlockState(farmland).getValue(FarmBlock.MOISTURE) == FarmBlock.MAX_MOISTURE, "the farmland under the wheat is still dry");
			h.assertTrue(h.getBlockState(cactus).is(Blocks.CACTUS) && h.getBlockState(cactus).getValue(CactusBlock.AGE) >= 3,
					"the cactus got too few growth ticks: " + h.getBlockState(cactus));
			h.assertTrue(channel(h, channelPos).getContent() < 500, "the sprinkler used no water");
			AgriCraftConfig.SPRINKLE_GROWTH_CHANCE.set(chance);
		});
	}

	/** A sprinkler needs a channel above it, and breaks off when the channel goes. */
	@GameTest(template = PLATFORM)
	public static void sprinklerNeedsChannel(GameTestHelper h) {
		ServerPlayer player = survivalPlayer(h);
		BlockPos stone = new BlockPos(7, 4, 7);
		h.setBlock(stone, Blocks.STONE);
		ItemStack sprinklers = stack(AgriItems.SPRINKLER.get(), 2);
		use(h, player, sprinklers, stone, Direction.DOWN);
		h.assertBlockNotPresent(AgriBlocks.SPRINKLER.get(), stone.below());
		h.assertTrue(sprinklers.getCount() == 2, "a sprinkler was used up without being placed");
		h.setBlock(stone, AgriBlocks.IRRIGATION_CHANNEL.get());
		use(h, player, sprinklers, stone, Direction.DOWN);
		h.assertBlockPresent(AgriBlocks.SPRINKLER.get(), stone.below());
		h.setBlock(stone, Blocks.AIR);
		h.assertBlockNotPresent(AgriBlocks.SPRINKLER.get(), stone.below());
		h.assertTrue(dropped(h, stone.below(), AgriItems.SPRINKLER.get()), "the sprinkler should drop when its channel goes");
		remove(h, player);
		h.succeed();
	}

	// ---------------------------------------------------------------- grates

	/** Grates take vines from both sides, clippers take them off again, and standing grates can be climbed. */
	@GameTest(template = PLATFORM)
	public static void grateVinesAndClimbing(GameTestHelper h) {
		ServerPlayer player = survivalPlayer(h);
		BlockPos pos = new BlockPos(7, 2, 7);
		place(h, player, stack(AgriItems.GRATE.get(), 1), pos);
		BlockState state = h.getBlockState(pos);
		h.assertTrue(state.getValue(GrateBlock.AXIS) == Direction.Axis.Z && state.getValue(GrateBlock.OFFSET) == GrateBlock.Offset.MID,
				"a grate placed facing south from the middle of the floor should stand across z in the middle: " + state);
		h.assertTrue(state.isLadder(h.getLevel(), h.absolutePos(pos), player), "a standing grate should be climbable");

		ItemStack vines = stack(Items.VINE, 4);
		use(h, player, vines, pos, Direction.NORTH);
		use(h, player, vines, pos, Direction.SOUTH);
		h.assertTrue(h.getBlockState(pos).getValue(GrateBlock.VINES) == GrateBlock.Vines.BOTH && vines.getCount() == 2, "vines were not added on both sides: " + h.getBlockState(pos));
		use(h, player, new ItemStack(AgriItems.CLIPPER.get()), pos, Direction.NORTH);
		h.assertTrue(h.getBlockState(pos).getValue(GrateBlock.VINES).getVineCount() == 1, "the clipper should take one side's vines off");
		h.assertTrue(player.getInventory().countItem(Items.VINE) >= 1, "the clipped vines should go to the player");
		player.gameMode.destroyBlock(h.absolutePos(pos));
		h.assertTrue(dropped(h, pos, AgriItems.GRATE.get()) && dropped(h, pos, Items.VINE), "the grate should drop itself and its vines");

		// a flat grate (clicked from the side) is not a ladder
		h.setBlock(new BlockPos(9, 2, 7), Blocks.STONE);
		use(h, player, stack(AgriItems.GRATE.get(), 1), new BlockPos(9, 2, 7), Direction.WEST);
		BlockState flat = h.getBlockState(new BlockPos(8, 2, 7));
		h.assertTrue(flat.is(AgriBlocks.GRATE.get()) && flat.getValue(GrateBlock.AXIS) == Direction.Axis.Y, "a grate placed on a wall should lie flat: " + flat);
		h.assertFalse(flat.isLadder(h.getLevel(), h.absolutePos(new BlockPos(8, 2, 7)), player), "a flat grate should not be climbable");
		remove(h, player);
		h.succeed();
	}

	// ---------------------------------------------------------------- recipes

	static List<ItemStack> grid(String pattern, ItemStack... items) {
		List<ItemStack> list = new ArrayList<>();
		int item = 0;
		for (char c : pattern.toCharArray()) {
			list.add(c == ' ' ? ItemStack.EMPTY : items[Math.min(item++, items.length - 1)].copyWithCount(1));
		}
		return list;
	}

	static ItemStack craft(GameTestHelper h, CraftingInput input) {
		return h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, h.getLevel())
				.map(r -> r.value().assemble(input, h.getLevel().registryAccess()))
				.orElse(ItemStack.EMPTY);
	}

	/** Tanks, channels and grates are made of any planks and keep the material; mixed planks don't craft. */
	@GameTest(template = PLATFORM)
	public static void materialRecipes(GameTestHelper h) {
		ItemStack spruce = new ItemStack(Items.SPRUCE_PLANKS);
		ItemStack birch = new ItemStack(Items.BIRCH_PLANKS);
		ItemStack tank = craft(h, CraftingInput.of(3, 3, grid("p pp pppp", spruce)));
		h.assertTrue(tank.is(AgriItems.IRRIGATION_TANK.get()) && tank.getCount() == 4 && Materials.get(tank) == Blocks.SPRUCE_PLANKS,
				"spruce planks should make 4 spruce tanks, got " + tank + " " + Materials.get(tank));
		ItemStack mixed = craft(h, CraftingInput.of(3, 3, grid("p pp pppp", spruce, spruce, spruce, spruce, spruce, spruce, birch)));
		h.assertFalse(mixed.is(AgriItems.IRRIGATION_TANK.get()), "mixed planks made a tank");

		ItemStack channels = craft(h, CraftingInput.of(1, 1, List.of(tank.copyWithCount(1))));
		h.assertTrue(channels.is(AgriItems.IRRIGATION_CHANNEL.get()) && channels.getCount() == 8 && Materials.get(channels) == Blocks.SPRUCE_PLANKS,
				"a spruce tank should make 8 spruce channels, got " + channels);
		ItemStack hollow = craft(h, CraftingInput.of(3, 3, grid("ccccpcccc", channels, channels, channels, channels, spruce, channels)));
		h.assertTrue(hollow.is(AgriItems.IRRIGATION_CHANNEL_HOLLOW.get()) && hollow.getCount() == 8 && Materials.get(hollow) == Blocks.SPRUCE_PLANKS,
				"spruce channels around spruce planks should make 8 hollow channels, got " + hollow);
		ItemStack grates = craft(h, CraftingInput.of(3, 3, grid("p p p p p", birch)));
		h.assertTrue(grates.is(AgriItems.GRATE.get()) && grates.getCount() == 15 && Materials.get(grates) == Blocks.BIRCH_PLANKS,
				"birch planks should make 15 birch grates, got " + grates);
		ItemStack oak = craft(h, CraftingInput.of(3, 3, grid("p pp pppp", new ItemStack(Items.OAK_PLANKS))));
		h.assertTrue(oak.is(AgriItems.IRRIGATION_TANK.get()) && oak.getComponentsPatch().isEmpty(), "oak tanks should carry no material data");
		h.succeed();
	}

	// ---------------------------------------------------------------- village greenhouses

	/** Every village type can build a greenhouse, with the configured weight, and its structure loads. */
	@GameTest(template = PLATFORM)
	public static void villageGreenhouses(GameTestHelper h) {
		var pools = h.getLevel().registryAccess().registryOrThrow(Registries.TEMPLATE_POOL);
		int weight = AgriCraftConfig.get(AgriCraftConfig.GREENHOUSE_SPAWN_WEIGHT);
		for (String type : List.of("desert", "plains", "savanna", "snowy", "taiga")) {
			StructureTemplatePool pool = pools.get(ResourceLocation.withDefaultNamespace("village/" + type + "/houses"));
			h.assertTrue(pool != null, "no " + type + " village house pool");
			String name = "agricraft:village/" + type + "/greenhouse";
			long count = pool.getShuffledTemplates(RandomSource.create(0)).stream().map(StructurePoolElement::toString).filter(s -> s.contains(name)).count();
			h.assertTrue(count == weight, type + " villages should list the greenhouse " + weight + " times, found " + count);
			StructureTemplate template = h.getLevel().getStructureManager().get(ResourceLocation.parse(name))
					.orElseThrow(() -> new GameTestAssertException("the " + type + " greenhouse structure does not load"));
			h.assertTrue(template.getSize().getX() > 5 && template.getSize().getZ() > 5, type + " greenhouse is too small: " + template.getSize());
		}
		h.succeed();
	}

	// ---------------------------------------------------------------- saving

	/** Water, multi-block bounds, material and valve survive a save and load of the block entity. */
	@GameTest(template = PLATFORM)
	public static void irrigationSaveLoad(GameTestHelper h) {
		ServerPlayer player = survivalPlayer(h);
		BlockPos a = new BlockPos(6, 2, 6), b = new BlockPos(7, 2, 6);
		ItemStack spruce = Materials.stack(AgriItems.IRRIGATION_TANK.get(), Blocks.SPRUCE_PLANKS);
		spruce.setCount(2);
		place(h, player, spruce, a);
		place(h, player, spruce, b);
		tank(h, a).pushWater(5000, true);
		remove(h, player);
		var registries = h.getLevel().registryAccess();
		var tag = tank(h, a).saveWithFullMetadata(registries);
		IrrigationTankBlockEntity copy = new IrrigationTankBlockEntity(h.absolutePos(a), h.getBlockState(a));
		copy.loadWithComponents(tag, registries);
		h.assertTrue(copy.getMaterial() == Blocks.SPRUCE_PLANKS, "material not saved");
		h.assertTrue(copy.getMultiBlockMin().equals(h.absolutePos(a)) && copy.getMultiBlockMax().equals(h.absolutePos(b)), "multi-block bounds not saved");
		h.assertTrue(copy.isMultiBlockOrigin(), "the copy should be the origin");
		// the copy has no level, so read the stored water through the tag
		h.assertTrue(tag.getInt("content") == 5000, "water not saved: " + tag);
		h.succeed();
	}
}
