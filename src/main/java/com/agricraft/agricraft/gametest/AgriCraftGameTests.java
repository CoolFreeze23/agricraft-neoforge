package com.agricraft.agricraft.gametest;

import com.agricraft.agricraft.api.AgriApi;
import com.agricraft.agricraft.api.codecs.AgriMutation;
import com.agricraft.agricraft.api.codecs.AgriProduct;
import com.agricraft.agricraft.api.codecs.AgriSeed;
import com.agricraft.agricraft.api.crop.AgriCrop;
import com.agricraft.agricraft.api.crop.AgriGrowthStage;
import com.agricraft.agricraft.api.genetic.AgriGenome;
import com.agricraft.agricraft.api.plant.AgriPlant;
import com.agricraft.agricraft.api.plant.AgriWeed;
import com.agricraft.agricraft.api.requirement.AgriGrowthResponse;
import com.agricraft.agricraft.common.block.CropBlock;
import com.agricraft.agricraft.common.block.CropState;
import com.agricraft.agricraft.common.block.CropStickVariant;
import com.agricraft.agricraft.common.block.entity.CropBlockEntity;
import com.agricraft.agricraft.common.block.entity.SeedAnalyzerBlockEntity;
import com.agricraft.agricraft.common.item.AgriSeedItem;
import com.agricraft.agricraft.common.item.JournalItem;
import com.agricraft.agricraft.common.item.SeedBagItem;
import com.agricraft.agricraft.common.item.TrowelItem;
import com.agricraft.agricraft.common.inventory.container.SeedAnalyzerMenu;
import com.agricraft.agricraft.common.registry.AgriBlocks;
import com.agricraft.agricraft.common.registry.AgriItems;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import com.mojang.serialization.JsonOps;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import net.minecraft.world.level.levelgen.SingleThreadedRandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Dev GameTests for the AgriCraft NeoForge 1.21.1 port. They live in the main source set but are left out of the
 * release jar (see build.gradle), and only run with {@code runGameTestServer}.
 */
@GameTestHolder(AgriApi.MOD_ID)
@PrefixGameTestTemplate(false)
public class AgriCraftGameTests {

	static final String PLATFORM = "gametest_platform";
	// the platform's grass floor is at relative y=1 (the test origin is one block below the template), so crops go at y=2
	static final BlockPos A = new BlockPos(3, 2, 3);
	static final BlockPos B = new BlockPos(5, 2, 3);
	static final BlockPos MID = new BlockPos(4, 2, 3);

	// ---------------------------------------------------------------- helpers

	/** A random source that always takes the "success" branch: nextDouble 0, nextInt 0, nextBoolean true. */
	static final RandomSource ALWAYS = new RandomSource() {
		@Override
		public RandomSource fork() {
			return this;
		}

		@Override
		public PositionalRandomFactory forkPositional() {
			return new SingleThreadedRandomSource(0L).forkPositional();
		}

		@Override
		public void setSeed(long seed) {
		}

		@Override
		public int nextInt() {
			return 0;
		}

		@Override
		public int nextInt(int bound) {
			return 0;
		}

		@Override
		public long nextLong() {
			return 0;
		}

		@Override
		public boolean nextBoolean() {
			return true;
		}

		@Override
		public float nextFloat() {
			return 0;
		}

		@Override
		public double nextDouble() {
			return 0;
		}

		@Override
		public double nextGaussian() {
			return 0;
		}
	};

	static AgriGenome genome(String species, int stat) {
		return new AgriGenome.Builder(species).randomStats(s -> Math.max(s.getMin(), Math.min(s.getMax(), stat))).build();
	}

	static ItemStack seed(String species, int count) {
		ItemStack stack = AgriSeedItem.toStack(genome(species, 1));
		stack.setCount(count);
		return stack;
	}

	static void soil(GameTestHelper h, BlockPos cropPos, Block soil) {
		BlockState state = soil.defaultBlockState();
		if (soil == Blocks.FARMLAND) {
			state = state.setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE);
		}
		h.setBlock(cropPos.below(), state);
	}

	/** Puts soil and an empty crop (sticks or a bare plant spot) at pos. */
	static AgriCrop crop(GameTestHelper h, BlockPos pos, Block soil, CropState cropState) {
		soil(h, pos, soil);
		h.setBlock(pos, AgriBlocks.CROP.get().defaultBlockState().setValue(CropBlock.CROP_STATE, cropState));
		return AgriApi.get().getCrop(h.getLevel(), h.absolutePos(pos)).orElseThrow(() -> new GameTestAssertException("no crop block entity at " + pos));
	}

	static AgriCrop planted(GameTestHelper h, BlockPos pos, String species, int stat, boolean mature) {
		AgriCrop crop = crop(h, pos, Blocks.FARMLAND, CropState.SINGLE_STICKS);
		crop.plantGenome(genome(species, stat));
		h.assertTrue(crop.hasPlant(), "planting " + species + " failed");
		if (mature) {
			crop.setGrowthStage(finalStage(crop.getPlant()));
		}
		return crop;
	}

	static AgriGrowthStage finalStage(AgriPlant plant) {
		int total = plant.getInitialGrowthStage().total();
		return new AgriGrowthStage(total - 1, total);
	}

	static AgriCrop cropAt(GameTestHelper h, BlockPos pos) {
		return AgriApi.get().getCrop(h.getLevel(), h.absolutePos(pos)).orElseThrow(() -> new GameTestAssertException("no crop at " + pos));
	}

	static CropState state(GameTestHelper h, BlockPos pos) {
		BlockState state = h.getBlockState(pos);
		h.assertTrue(state.is(AgriBlocks.CROP.get()), "expected a crop at " + pos + ", found " + state + " above " + h.getBlockState(pos.below()) + " (abs " + h.absolutePos(pos) + ")");
		return state.getValue(CropBlock.CROP_STATE);
	}

	/** A survival player in the test level, so item use goes through the real server code and NeoForge events. */
	static ServerPlayer survivalPlayer(GameTestHelper h) {
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "agri-test"), false);
		ServerPlayer player = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), cookie.gameProfile(), cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		// let mod payloads (ours and other mods' join packets) through, as for a NeoForge client
		net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(connection);
		h.getLevel().getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
		player.setGameMode(GameType.SURVIVAL);
		Vec3 spot = Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1, 2, 1)));
		player.moveTo(spot.x, spot.y, spot.z, 0, 0);
		return player;
	}

	static void remove(GameTestHelper h, ServerPlayer player) {
		h.getLevel().getServer().getPlayerList().remove(player);
	}

	/** Right-clicks the given face of pos with the stack in the main hand, like a client packet would. */
	static InteractionResult use(GameTestHelper h, ServerPlayer player, ItemStack stack, BlockPos pos, Direction face) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockPos abs = h.absolutePos(pos);
		Vec3 hit = Vec3.atCenterOf(abs).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
		return player.gameMode.useItemOn(player, h.getLevel(), stack, InteractionHand.MAIN_HAND, new BlockHitResult(hit, face, abs, false));
	}

	static List<ItemEntity> items(GameTestHelper h, BlockPos pos) {
		return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(pos)).inflate(1.5));
	}

	static boolean dropped(GameTestHelper h, BlockPos pos, net.minecraft.world.item.Item item) {
		return items(h, pos).stream().anyMatch(e -> e.getItem().is(item));
	}

	static void day(GameTestHelper h) {
		h.getLevel().setDayTime(6000);
	}

	static String species(AgriCrop crop) {
		return crop.getGenome().species().trait();
	}

	// ---------------------------------------------------------------- data

	/** Every datapack registry loaded, with the sizes the generated data should have, and every mutation is complete. */
	@GameTest(template = PLATFORM)
	public static void dataLoads(GameTestHelper h) {
		var access = h.getLevel().registryAccess();
		Registry<AgriPlant> plants = AgriApi.get().getPlantRegistry(access).orElseThrow(() -> new GameTestAssertException("no plant registry"));
		Registry<AgriMutation> mutations = AgriApi.get().getMutationRegistry(access).orElseThrow(() -> new GameTestAssertException("no mutation registry"));
		h.assertTrue(plants.size() >= 50, "expected at least 50 plants (32 vanilla + 18 AgriCraft), got " + plants.size());
		h.assertTrue(mutations.size() >= 46, "expected at least 46 mutations, got " + mutations.size());
		h.assertTrue(AgriApi.get().getSoilRegistry(access).map(Registry::size).orElse(0) >= 10, "soils missing");
		h.assertTrue(AgriApi.get().getWeedRegistry(access).map(Registry::size).orElse(0) >= 1, "weeds missing");
		h.assertTrue(AgriApi.get().getFertilizerRegistry(access).map(Registry::size).orElse(0) >= 1, "fertilizers missing");
		for (var entry : mutations.entrySet()) {
			AgriMutation m = entry.getValue();
			for (ResourceLocation id : List.of(m.child(), m.parent1(), m.parent2())) {
				h.assertTrue(plants.containsKey(id), "mutation " + entry.getKey().location() + " names unknown plant " + id);
			}
		}
		for (String id : List.of("minecraft:wheat", "minecraft:poppy", "agricraft:redstodendron", "agricraft:nethereed")) {
			h.assertTrue(plants.containsKey(ResourceLocation.parse(id)), "plant " + id + " missing");
		}
		h.succeed();
	}

	/** Farming for Blockheads market entries are only loaded with that mod (100 recipe errors before the fix). */
	@GameTest(template = PLATFORM)
	public static void marketRecipesNeedFarmingForBlockheads(GameTestHelper h) {
		if (net.neoforged.fml.ModList.get().isLoaded("farmingforblockheads")) {
			h.succeed();
			return;
		}
		long market = h.getLevel().getRecipeManager().getRecipes().stream()
				.filter(r -> r.id().getNamespace().equals("agricraft") && r.id().getPath().startsWith("market/")).count();
		h.assertTrue(market == 0, market + " market recipes loaded without Farming for Blockheads");
		h.succeed();
	}

	/** Plant JSON is written as "clip_products", and the old "clipProducts" spelling still reads. */
	@GameTest(template = PLATFORM)
	public static void clipProductsFieldNames(GameTestHelper h) {
		AgriPlant poppy = AgriApi.get().getPlant(ResourceLocation.parse("minecraft:poppy"), h.getLevel().registryAccess())
				.orElseThrow(() -> new GameTestAssertException("no poppy"));
		JsonObject json = AgriPlant.CODEC.encodeStart(JsonOps.INSTANCE, poppy).getOrThrow().getAsJsonObject();
		h.assertTrue(json.has("clip_products") && !json.has("clipProducts"), "plant should be written with clip_products: " + json.keySet());
		JsonElement clips = json.remove("clip_products");
		json.add("clipProducts", clips);
		AgriPlant legacy = AgriPlant.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
		JsonObject again = AgriPlant.CODEC.encodeStart(JsonOps.INSTANCE, legacy).getOrThrow().getAsJsonObject();
		h.assertTrue(clips.equals(again.get("clip_products")), "clipProducts was not read: " + again.get("clip_products"));
		h.succeed();
	}

	// ---------------------------------------------------------------- crop sticks

	@GameTest(template = PLATFORM)
	public static void cropSticksPlaceAndCross(GameTestHelper h) {
		ServerPlayer player = survivalPlayer(h);
		soil(h, A, Blocks.FARMLAND);
		ItemStack sticks = new ItemStack(AgriItems.WOODEN_CROP_STICKS.get(), 3);
		use(h, player, sticks, A.below(), Direction.UP);
		h.assertTrue(state(h, A) == CropState.SINGLE_STICKS, "crop sticks were not placed");
		h.assertTrue(h.getBlockState(A).getValue(CropBlock.STICK_VARIANT) == CropStickVariant.WOODEN, "wrong stick variant");
		h.assertTrue(sticks.getCount() == 2, "placing should use one crop stick, left " + sticks.getCount());
		use(h, player, sticks, A, Direction.UP);
		h.assertTrue(state(h, A) == CropState.DOUBLE_STICKS, "second crop sticks did not make a cross");
		h.assertTrue(sticks.getCount() == 1, "crossing should use one crop stick, left " + sticks.getCount());
		// right click with an empty hand takes the cross away again
		use(h, player, ItemStack.EMPTY, A, Direction.UP);
		h.assertTrue(state(h, A) == CropState.SINGLE_STICKS, "empty hand should remove the cross sticks");
		h.assertTrue(dropped(h, A, AgriItems.WOODEN_CROP_STICKS.get()), "the removed crop stick should drop");
		// iron crop sticks can't cross wooden ones
		ItemStack iron = new ItemStack(AgriItems.IRON_CROP_STICKS.get(), 1);
		use(h, player, iron, A, Direction.UP);
		h.assertTrue(state(h, A) == CropState.SINGLE_STICKS && iron.getCount() == 1, "iron sticks crossed wooden ones");
		remove(h, player);
		h.succeed();
	}

	@GameTest(template = PLATFORM)
	public static void cropSticksNeedSoil(GameTestHelper h) {
		ServerPlayer player = survivalPlayer(h);
		h.setBlock(A.below(), Blocks.STONE);
		ItemStack sticks = new ItemStack(AgriItems.WOODEN_CROP_STICKS.get(), 2);
		use(h, player, sticks, A.below(), Direction.UP);
		h.assertBlockNotPresent(AgriBlocks.CROP.get(), A);
		// and crops pop off when their soil goes
		crop(h, B, Blocks.FARMLAND, CropState.SINGLE_STICKS);
		h.setBlock(B.below(), Blocks.STONE);
		h.assertBlockNotPresent(AgriBlocks.CROP.get(), B);
		remove(h, player);
		h.succeed();
	}

	// ---------------------------------------------------------------- planting, growth, harvest

	@GameTest(template = PLATFORM)
	public static void plantSeedOnSticks(GameTestHelper h) {
		ServerPlayer player = survivalPlayer(h);
		crop(h, A, Blocks.FARMLAND, CropState.SINGLE_STICKS);
		ItemStack seeds = seed("minecraft:wheat", 2);
		use(h, player, seeds, A, Direction.UP);
		AgriCrop crop = cropAt(h, A);
		h.assertTrue(crop.hasPlant(), "seed was not planted");
		h.assertTrue(species(crop).equals("minecraft:wheat"), "wrong species " + species(crop));
		h.assertTrue(state(h, A) == CropState.PLANT_STICKS, "state should be plant_sticks, is " + state(h, A));
		h.assertTrue(seeds.getCount() == 1, "planting should use one seed, left " + seeds.getCount());
		// a second seed on an occupied crop is refused
		use(h, player, seeds, A, Direction.UP);
		h.assertTrue(seeds.getCount() == 1, "an occupied crop took a seed");
		remove(h, player);
		h.succeed();
	}

	@GameTest(template = PLATFORM)
	public static void plantSeedWithoutSticks(GameTestHelper h) {
		ServerPlayer player = survivalPlayer(h);
		soil(h, A, Blocks.FARMLAND);
		ItemStack seeds = seed("minecraft:wheat", 2);
		InteractionResult r = use(h, player, seeds, A.below(), Direction.UP);
		h.assertTrue(r.consumesAction(), "using the seed on soil gave " + r);
		h.assertTrue(state(h, A) == CropState.PLANT, "a seed on bare soil should plant without sticks");
		h.assertTrue(cropAt(h, A).hasPlant(), "no plant after planting on soil");
		h.assertTrue(seeds.getCount() == 1, "planting should use one seed");
		remove(h, player);
		h.succeed();
	}

	@GameTest(template = PLATFORM)
	public static void vanillaSeedsBecomeAgriCraftPlants(GameTestHelper h) {
		ServerPlayer player = survivalPlayer(h);
		soil(h, A, Blocks.FARMLAND);
		ItemStack seeds = new ItemStack(Items.WHEAT_SEEDS, 2);
		use(h, player, seeds, A.below(), Direction.UP);
		h.assertBlockNotPresent(Blocks.WHEAT, A);
		AgriCrop crop = cropAt(h, A);
		h.assertTrue(crop.hasPlant() && species(crop).equals("minecraft:wheat"), "wheat seeds did not become an AgriCraft wheat plant");
		h.assertTrue(seeds.getCount() == 1, "the vanilla seed should be used up, left " + seeds.getCount());
		// on crop sticks too
		crop(h, B, Blocks.FARMLAND, CropState.SINGLE_STICKS);
		use(h, player, seeds, B, Direction.UP);
		h.assertTrue(cropAt(h, B).hasPlant() && state(h, B) == CropState.PLANT_STICKS, "wheat seeds on crop sticks were not planted");
		remove(h, player);
		h.succeed();
	}

	@GameTest(template = PLATFORM)
	public static void wheatGrowsToMaturity(GameTestHelper h) {
		day(h);
		AgriCrop crop = planted(h, A, "minecraft:wheat", 10, false);
		AgriGrowthResponse response = crop.getFertilityResponse();
		h.assertTrue(response.isFertile(), "wheat on wet farmland in daylight should be fertile, is " + response);
		for (int i = 0; i < 4000 && !crop.isFullyGrown(); i++) {
			crop.applyGrowthTick();
			if (crop.hasWeeds()) {
				crop.removeWeeds();
			}
		}
		h.assertTrue(crop.hasPlant(), "the plant died while growing");
		h.assertTrue(crop.isFullyGrown(), "wheat did not grow up, stage " + crop.getGrowthStage().index());
		h.succeed();
	}

	@GameTest(template = PLATFORM)
	public static void harvestByHand(GameTestHelper h) {
		ServerPlayer player = survivalPlayer(h);
		AgriCrop crop = planted(h, A, "minecraft:wheat", 10, true);
		AgriPlant plant = crop.getPlant();
		h.assertTrue(crop.canBeHarvested(), "mature wheat should be harvestable");
		use(h, player, ItemStack.EMPTY, A, Direction.UP);
		h.assertTrue(dropped(h, A, Items.WHEAT), "harvest dropped no wheat");
		h.assertTrue(crop.hasPlant(), "harvest should keep the plant");
		h.assertTrue(crop.getGrowthStage().index() == plant.getGrowthStageAfterHarvest().index(), "growth not reset after harvest");
		// harvesting with an unrelated item in hand works too
		crop.setGrowthStage(finalStage(plant));
		items(h, A).forEach(ItemEntity::discard);
		use(h, player, new ItemStack(Items.STICK), A, Direction.UP);
		h.assertTrue(dropped(h, A, Items.WHEAT), "harvest with an item in hand dropped no wheat");
		remove(h, player);
		h.succeed();
	}

	@GameTest(template = PLATFORM)
	public static void boneMealGrowsCrops(GameTestHelper h) {
		day(h);
		ServerPlayer player = survivalPlayer(h);
		AgriCrop crop = planted(h, A, "minecraft:wheat", 10, false);
		ItemStack boneMeal = new ItemStack(Items.BONE_MEAL, 16);
		int before = crop.getGrowthStage().index();
		for (int i = 0; i < 16 && crop.getGrowthStage().index() == before; i++) {
			use(h, player, boneMeal, A, Direction.UP);
		}
		h.assertTrue(crop.getGrowthStage().index() > before, "bone meal never grew the wheat");
		h.assertTrue(boneMeal.getCount() < 16, "bone meal was not used up");
		// AgriCraft's own plants ignore bone meal
		AgriCrop redstodendron = planted(h, B, "agricraft:redstodendron", 10, false);
		ItemStack more = new ItemStack(Items.BONE_MEAL, 8);
		for (int i = 0; i < 8; i++) {
			use(h, player, more, B, Direction.UP);
		}
		h.assertTrue(redstodendron.getGrowthStage().index() == 0, "bone meal grew a plant it should be neutral on");
		remove(h, player);
		h.succeed();
	}

	@GameTest(template = PLATFORM)
	public static void breakingDropsSticksProductsAndSeed(GameTestHelper h) {
		planted(h, A, "minecraft:wheat", 10, true);
		h.getLevel().destroyBlock(h.absolutePos(A), true);
		h.assertBlockNotPresent(AgriBlocks.CROP.get(), A);
		h.assertTrue(dropped(h, A, AgriItems.WOODEN_CROP_STICKS.get()), "no crop sticks dropped");
		h.assertTrue(dropped(h, A, Items.WHEAT), "no wheat dropped");
		h.assertTrue(dropped(h, A, AgriItems.SEED.get()), "no seed dropped from a mature plant");
		h.succeed();
	}

	@GameTest(template = PLATFORM)
	public static void wrongSoilIsInfertile(GameTestHelper h) {
		day(h);
		AgriCrop crop = crop(h, A, Blocks.SAND, CropState.SINGLE_STICKS);
		crop.plantGenome(genome("minecraft:wheat", 1));
		h.assertTrue(crop.hasPlant(), "planting on sand failed");
		h.assertFalse(crop.getFertilityResponse().isFertile(), "wheat on sand should not be fertile");
		h.succeed();
	}

	@GameTest(template = PLATFORM)
	public static void redstodendronGivesRedstonePower(GameTestHelper h) {
		AgriCrop crop = planted(h, A, "agricraft:redstodendron", 10, true);
		int signal = h.getBlockState(A).getSignal(h.getLevel(), h.absolutePos(A), Direction.NORTH);
		h.assertTrue(signal == 15, "a mature redstodendron should give power 15, gave " + signal);
		crop.setGrowthStage(crop.getPlant().getInitialGrowthStage());
		int young = h.getBlockState(A).getSignal(h.getLevel(), h.absolutePos(A), Direction.NORTH);
		h.assertTrue(young < 15, "a young redstodendron gave full power");
		h.succeed();
	}

	// ---------------------------------------------------------------- breeding

	@GameTest(template = PLATFORM)
	public static void crossSticksCloneANeighbour(GameTestHelper h) {
		planted(h, A, "minecraft:wheat", 10, true);
		AgriCrop cross = crop(h, MID, Blocks.FARMLAND, CropState.DOUBLE_STICKS);
		boolean spread = AgriApi.get().getMutationHandler().getCrossBreedEngine().handleCrossBreedTick(cross, ((CropBlockEntity) cross).streamNeighbours(), ALWAYS);
		h.assertTrue(spread, "a lone mature neighbour should spread onto cross sticks");
		h.assertTrue(cross.hasPlant() && species(cross).equals("minecraft:wheat"), "the clone is not wheat");
		h.assertTrue(state(h, MID) == CropState.PLANT_STICKS, "cross sticks should become a planted crop, is " + state(h, MID));
		h.succeed();
	}

	@GameTest(template = PLATFORM)
	public static void crossSticksMutate(GameTestHelper h) {
		planted(h, A, "minecraft:poppy", 10, true);
		planted(h, B, "minecraft:blue_orchid", 10, true);
		Set<String> children = AgriApi.get().getMutationsFromParents("minecraft:poppy", "minecraft:blue_orchid")
				.map(m -> m.child().toString()).collect(Collectors.toSet());
		h.assertTrue(children.contains("minecraft:allium"), "poppy + blue orchid should have a mutation to allium, has " + children);
		AgriCrop cross = crop(h, MID, Blocks.FARMLAND, CropState.DOUBLE_STICKS);
		AgriApi.get().getMutationHandler().getCrossBreedEngine().handleCrossBreedTick(cross, ((CropBlockEntity) cross).streamNeighbours(), ALWAYS);
		h.assertTrue(cross.hasPlant(), "two mature parents gave no child");
		h.assertTrue(children.contains(species(cross)), "expected a mutation child " + children + ", got " + species(cross));
		h.succeed();
	}

	@GameTest(template = PLATFORM)
	public static void immatureParentsDoNotBreed(GameTestHelper h) {
		planted(h, A, "minecraft:wheat", 10, false);
		AgriCrop cross = crop(h, MID, Blocks.FARMLAND, CropState.DOUBLE_STICKS);
		boolean spread = AgriApi.get().getMutationHandler().getCrossBreedEngine().handleCrossBreedTick(cross, ((CropBlockEntity) cross).streamNeighbours(), ALWAYS);
		h.assertFalse(spread || cross.hasPlant(), "an immature neighbour spread");
		h.succeed();
	}

	// ---------------------------------------------------------------- weeds and tools

	@GameTest(template = PLATFORM)
	public static void weedsGrowAndRakeRemovesThem(GameTestHelper h) {
		day(h);
		ServerPlayer player = survivalPlayer(h);
		AgriCrop crop = crop(h, A, Blocks.FARMLAND, CropState.SINGLE_STICKS);
		for (int i = 0; i < 2000 && !crop.hasWeeds(); i++) {
			crop.applyGrowthTick();
		}
		h.assertTrue(crop.hasWeeds(), "no weeds grew on empty crop sticks");
		use(h, player, new ItemStack(AgriItems.IRON_RAKE.get()), A, Direction.UP);
		h.assertFalse(crop.hasWeeds(), "the iron rake did not remove the weeds");
		h.assertTrue(state(h, A) == CropState.SINGLE_STICKS, "raking should keep the crop sticks");
		// weeds can also be set directly and raked with the wooden rake until gone
		crop.setWeed(ResourceKey.create(AgriWeed.REGISTRY_KEY, ResourceLocation.fromNamespaceAndPath("agricraft", "weed")));
		h.assertTrue(crop.hasWeeds(), "setWeed did nothing");
		ItemStack woodenRake = new ItemStack(AgriItems.WOODEN_RAKE.get());
		for (int i = 0; i < 20 && crop.hasWeeds(); i++) {
			use(h, player, woodenRake, A, Direction.UP);
		}
		h.assertFalse(crop.hasWeeds(), "the wooden rake never removed the weeds");
		remove(h, player);
		h.succeed();
	}

	@GameTest(template = PLATFORM)
	public static void clipperResetsAMaturePlant(GameTestHelper h) {
		ServerPlayer player = survivalPlayer(h);
		AgriCrop crop = planted(h, A, "minecraft:poppy", 10, true);
		use(h, player, new ItemStack(AgriItems.CLIPPER.get()), A, Direction.UP);
		h.assertTrue(crop.hasPlant() && crop.getGrowthStage().index() == 0, "clipping should put the plant back to its first stage");
		// clipping empty crop sticks is refused instead of crashing (automation used to hit this)
		crop(h, B, Blocks.FARMLAND, CropState.SINGLE_STICKS);
		InteractionResult result = use(h, player, new ItemStack(AgriItems.CLIPPER.get()), B, Direction.UP);
		h.assertFalse(result.consumesAction(), "clipping empty crop sticks did something: " + result);
		remove(h, player);
		h.succeed();
	}

	@GameTest(template = PLATFORM)
	public static void trowelMovesAPlant(GameTestHelper h) {
		ServerPlayer player = survivalPlayer(h);
		AgriCrop from = planted(h, A, "minecraft:wheat", 10, false);
		from.setGrowthStage(new AgriGrowthStage(3, from.getGrowthStage().total()));
		ItemStack trowel = new ItemStack(AgriItems.TROWEL.get());
		use(h, player, trowel, A, Direction.UP);
		h.assertTrue(((TrowelItem) trowel.getItem()).hasPlant(trowel), "the trowel did not pick up the plant");
		h.assertFalse(cropAt(h, A).hasPlant(), "the plant is still there");
		h.assertTrue(state(h, A) == CropState.SINGLE_STICKS, "the crop sticks should stay");
		crop(h, B, Blocks.FARMLAND, CropState.SINGLE_STICKS);
		use(h, player, trowel, B, Direction.UP);
		AgriCrop to = cropAt(h, B);
		h.assertTrue(to.hasPlant() && species(to).equals("minecraft:wheat"), "the trowel did not plant the wheat");
		h.assertTrue(to.getGrowthStage().index() == 3, "the growth stage should move with the plant, is " + to.getGrowthStage().index());
		h.assertFalse(((TrowelItem) trowel.getItem()).hasPlant(trowel), "the trowel still holds the plant");
		remove(h, player);
		h.succeed();
	}

	@GameTest(template = PLATFORM)
	public static void seedAnalyzerFillsTheJournal(GameTestHelper h) {
		ServerPlayer player = survivalPlayer(h);
		h.setBlock(A, AgriBlocks.SEED_ANALYZER.get());
		BlockEntity be = h.getBlockEntity(A);
		h.assertTrue(be instanceof SeedAnalyzerBlockEntity, "no seed analyzer block entity");
		SeedAnalyzerBlockEntity analyzer = (SeedAnalyzerBlockEntity) be;
		analyzer.insertJournal(new ItemStack(AgriItems.JOURNAL.get()), null);
		// a plain right click opens the analyzer screen, a sneaking one puts the seed in
		use(h, player, seed("minecraft:carrot", 3), A, Direction.UP);
		h.assertFalse(analyzer.hasSeed(), "a plain right click should not insert the seed");
		player.setShiftKeyDown(true);
		ItemStack seeds = seed("minecraft:carrot", 3);
		use(h, player, seeds, A, Direction.UP);
		player.setShiftKeyDown(false);
		h.assertTrue(analyzer.hasSeed(), "the seed was not put in the analyzer");
		h.assertTrue(seeds.getCount() == 2, "the analyzer should take one seed");
		List<ResourceLocation> discovered = JournalItem.getJournalData(analyzer.getJournal()).getDiscoveredSeeds();
		h.assertTrue(discovered.contains(ResourceLocation.parse("minecraft:carrot")), "the journal did not learn the carrot: " + discovered);
		// the last seed of a stack teaches the journal too
		analyzer.extractSeed();
		analyzer.insertSeed(seed("minecraft:potato", 1), player);
		discovered = JournalItem.getJournalData(analyzer.getJournal()).getDiscoveredSeeds();
		h.assertTrue(discovered.contains(ResourceLocation.parse("minecraft:potato")), "a single seed did not teach the journal: " + discovered);
		remove(h, player);
		h.succeed();
	}

	@GameTest(template = PLATFORM)
	public static void seedBagStoresAndPlants(GameTestHelper h) {
		ServerPlayer player = survivalPlayer(h);
		ItemStack bag = new ItemStack(AgriItems.SEED_BAG.get());
		h.assertTrue(SeedBagItem.add(bag, seed("minecraft:potato", 5)) == 5, "the bag did not take 5 seeds");
		h.assertTrue(SeedBagItem.add(bag, seed("minecraft:carrot", 5)) == 0, "the bag took a second species");
		h.assertTrue(SeedBagItem.size(bag) == 5, "bag size should be 5, is " + SeedBagItem.size(bag));
		crop(h, A, Blocks.FARMLAND, CropState.SINGLE_STICKS);
		use(h, player, bag, A, Direction.UP);
		AgriCrop crop = cropAt(h, A);
		h.assertTrue(crop.hasPlant() && species(crop).equals("minecraft:potato"), "the bag did not plant a potato");
		h.assertTrue(SeedBagItem.size(bag) == 4, "planting should take one seed from the bag");
		ItemStack out = SeedBagItem.extractFirstStack(bag);
		h.assertTrue(out.getCount() == 4 && AgriSeedItem.getSpecies(out).equals("minecraft:potato"), "extracting gave " + out);
		remove(h, player);
		h.succeed();
	}

	// ---------------------------------------------------------------- lava and robustness

	@GameTest(template = PLATFORM)
	public static void lavaBurnsWoodenSticksOnly(GameTestHelper h) {
		soil(h, A, Blocks.FARMLAND);
		soil(h, B, Blocks.FARMLAND);
		BlockState wooden = AgriBlocks.CROP.get().defaultBlockState().setValue(CropBlock.LAVALOGGED, true);
		BlockState obsidian = wooden.setValue(CropBlock.STICK_VARIANT, CropStickVariant.OBSIDIAN);
		h.setBlock(A, wooden);
		h.setBlock(B, obsidian);
		h.getBlockState(A).randomTick(h.getLevel(), h.absolutePos(A), h.getLevel().getRandom());
		h.getBlockState(B).randomTick(h.getLevel(), h.absolutePos(B), h.getLevel().getRandom());
		h.assertBlockNotPresent(AgriBlocks.CROP.get(), A);
		h.assertTrue(state(h, B) == CropState.SINGLE_STICKS, "obsidian crop sticks should survive lava");
		h.assertTrue(h.getBlockState(B).getLightEmission(h.getLevel(), h.absolutePos(B)) >= 15, "lavalogged crop sticks should glow like lava");
		h.succeed();
	}

	/** A crop whose plant is gone (its datapack or mod was removed) must not crash ticks, drops or clicks. */
	@GameTest(template = PLATFORM)
	public static void missingPlantIsHarmless(GameTestHelper h) {
		ServerPlayer player = survivalPlayer(h);
		AgriCrop crop = planted(h, A, "minecraft:wheat", 10, true);
		CropBlockEntity be = (CropBlockEntity) crop;
		CompoundTag tag = be.saveWithoutMetadata(h.getLevel().registryAccess());
		AgriGenome gone = genome("agricraft:not_a_plant", 5);
		tag.put("genome", AgriGenome.CODEC.encodeStart(h.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE), gone).getOrThrow());
		be.loadWithComponents(tag, h.getLevel().registryAccess());
		h.assertFalse(be.hasPlant(), "a crop with an unknown plant should count as empty");
		be.applyGrowthTick();
		h.getBlockState(A).randomTick(h.getLevel(), h.absolutePos(A), h.getLevel().getRandom());
		use(h, player, ItemStack.EMPTY, A, Direction.UP);
		use(h, player, new ItemStack(AgriItems.CLIPPER.get()), A, Direction.UP);
		use(h, player, new ItemStack(AgriItems.TROWEL.get()), A, Direction.UP);
		Block.getDrops(h.getBlockState(A), h.getLevel(), h.absolutePos(A), be);
		h.getLevel().destroyBlock(h.absolutePos(A), true);
		remove(h, player);
		h.succeed();
	}

	/** A seed of an unknown plant is never planted and never used up. */
	@GameTest(template = PLATFORM)
	public static void unknownSeedsAreNotPlanted(GameTestHelper h) {
		ServerPlayer player = survivalPlayer(h);
		crop(h, A, Blocks.FARMLAND, CropState.SINGLE_STICKS);
		ItemStack seeds = seed("agricraft:not_a_plant", 2);
		use(h, player, seeds, A, Direction.UP);
		h.assertFalse(cropAt(h, A).hasPlant(), "an unknown seed was planted");
		h.assertTrue(state(h, A) == CropState.SINGLE_STICKS, "the crop sticks changed state: " + state(h, A));
		h.assertTrue(seeds.getCount() == 2, "an unknown seed was used up");
		soil(h, B, Blocks.FARMLAND);
		use(h, player, seeds, B.below(), Direction.UP);
		h.assertBlockNotPresent(AgriBlocks.CROP.get(), B);
		h.assertTrue(seeds.getCount() == 2, "an unknown seed was used up on bare soil");
		remove(h, player);
		h.succeed();
	}

	/** Crops keep their plant, growth and weeds through a save and load. */
	@GameTest(template = PLATFORM)
	public static void cropSavesAndLoads(GameTestHelper h) {
		AgriCrop crop = planted(h, A, "minecraft:carrot", 7, false);
		crop.setGrowthStage(new AgriGrowthStage(2, crop.getGrowthStage().total()));
		CropBlockEntity be = (CropBlockEntity) crop;
		CompoundTag tag = be.saveWithoutMetadata(h.getLevel().registryAccess());
		crop(h, B, Blocks.FARMLAND, CropState.PLANT_STICKS);
		CropBlockEntity copy = (CropBlockEntity) cropAt(h, B);
		copy.loadWithComponents(tag, h.getLevel().registryAccess());
		h.assertTrue(copy.hasPlant() && species(copy).equals("minecraft:carrot"), "the plant was not loaded");
		h.assertTrue(copy.getGrowthStage().index() == 2, "the growth stage was not loaded");
		h.assertTrue(copy.getGenome().getGrowth().trait() == 7, "the stats were not loaded");
		h.succeed();
	}

	// ---------------------------------------------------------------- fixes from the 1.20.1 branch

	/** Vanilla seeds keep their stack size in the analyzer, and shift-clicking moves them in. */
	@GameTest(template = PLATFORM)
	public static void seedAnalyzerKeepsVanillaSeedStacks(GameTestHelper h) {
		ServerPlayer player = survivalPlayer(h);
		h.setBlock(A, AgriBlocks.SEED_ANALYZER.get());
		SeedAnalyzerBlockEntity analyzer = (SeedAnalyzerBlockEntity) h.getBlockEntity(A);
		SeedAnalyzerMenu menu = new SeedAnalyzerMenu(1, player.getInventory(), player, h.absolutePos(A));
		menu.getSlot(0).set(new ItemStack(Items.WHEAT_SEEDS, 5));
		ItemStack inSlot = analyzer.getSeed();
		h.assertTrue(inSlot.getItem() instanceof AgriSeedItem && inSlot.getCount() == 5, "5 wheat seeds became " + inSlot);
		analyzer.extractSeed();
		// menu slot 2 is the first slot of the player's main inventory
		player.getInventory().setItem(9, new ItemStack(Items.CARROT, 7));
		String before = "menu slot 2 " + menu.getSlot(2).getItem() + ", slot 0 may place " + menu.getSlot(0).mayPlace(menu.getSlot(2).getItem());
		ItemStack moved = menu.quickMoveStack(player, 2);
		inSlot = analyzer.getSeed();
		h.assertTrue(inSlot.getItem() instanceof AgriSeedItem && inSlot.getCount() == 7 && AgriSeedItem.getSpecies(inSlot).equals("minecraft:carrot"),
				"shift-clicking 7 carrots gave " + inSlot + " (" + before + ", moved " + moved + ", menu slot 0 " + menu.getSlot(0).getItem() + ", slot 2 now " + menu.getSlot(2).getItem() + ")");
		h.assertTrue(player.getInventory().getItem(9).isEmpty(), "the carrots stayed in the inventory");
		remove(h, player);
		h.succeed();
	}

	/** Cactus, sugar cane, bamboo and the like are placed the vanilla way, and are still planted on crop sticks. */
	@GameTest(template = PLATFORM)
	public static void cactusKeepsVanillaPlacement(GameTestHelper h) {
		ServerPlayer player = survivalPlayer(h);
		h.setBlock(A.below(), Blocks.SAND);
		ItemStack cactus = new ItemStack(Items.CACTUS, 2);
		use(h, player, cactus, A.below(), Direction.UP);
		h.assertBlockPresent(Blocks.CACTUS, A);
		h.assertTrue(cactus.getCount() == 1, "placing a cactus should use one, left " + cactus.getCount());
		crop(h, B, Blocks.SAND, CropState.SINGLE_STICKS);
		use(h, player, cactus, B, Direction.UP);
		AgriCrop crop = cropAt(h, B);
		h.assertTrue(crop.hasPlant() && species(crop).equals("minecraft:cactus"), "a cactus on crop sticks was not planted");
		remove(h, player);
		h.succeed();
	}

	/** Sneaking skips the crop's fertilizer handling, so bone meal does nothing then. */
	@GameTest(template = PLATFORM)
	public static void sneakingBoneMealDoesNothing(GameTestHelper h) {
		day(h);
		ServerPlayer player = survivalPlayer(h);
		AgriCrop crop = planted(h, A, "minecraft:wheat", 10, false);
		int before = crop.getGrowthStage().index();
		ItemStack boneMeal = new ItemStack(Items.BONE_MEAL, 8);
		player.setShiftKeyDown(true);
		for (int i = 0; i < 8; i++) {
			use(h, player, boneMeal, A, Direction.UP);
		}
		player.setShiftKeyDown(false);
		h.assertTrue(boneMeal.getCount() == 8, "sneaking used up bone meal, left " + boneMeal.getCount());
		h.assertTrue(crop.getGrowthStage().index() == before, "sneaking bone meal grew the crop");
		remove(h, player);
		h.succeed();
	}

	/** Products and seeds can carry item data ("components"), and plants without it write the same json as before. */
	@GameTest(template = PLATFORM)
	public static void productsAndSeedsCarryItemData(GameTestHelper h) {
		var ops = h.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
		JsonElement productJson = com.google.gson.JsonParser.parseString(
				"{\"item\":\"minecraft:paper\",\"components\":{\"minecraft:max_stack_size\":16},\"min\":1,\"max\":1,\"chance\":1.0,\"required\":true}");
		AgriProduct product = AgriProduct.CODEC.parse(ops, productJson).getOrThrow();
		ItemStack paper = product.createStack(Items.PAPER, 1);
		h.assertTrue(paper.getMaxStackSize() == 16, "the product's item data was not applied: " + paper.getComponentsPatch());
		JsonElement seedJson = com.google.gson.JsonParser.parseString(
				"{\"item\":\"minecraft:paper\",\"override_planting\":false,\"components\":{\"minecraft:max_stack_size\":16}}");
		AgriSeed seed = AgriSeed.CODEC.parse(ops, seedJson).getOrThrow();
		h.assertTrue(seed.isVariant(paper), "paper with the seed's item data should be the seed");
		h.assertFalse(seed.isVariant(new ItemStack(Items.PAPER)), "paper without the item data should not be the seed");
		JsonElement plain = AgriProduct.CODEC.encodeStart(ops, AgriProduct.builder().item("minecraft:wheat").build()).getOrThrow();
		h.assertFalse(plain.getAsJsonObject().has("components"), "a product without item data wrote " + plain);
		h.succeed();
	}

	/** Plant data fixes: melon slices, the osmium ore tag, aluminum spellings and which items keep vanilla placement. */
	@GameTest(template = PLATFORM)
	public static void plantDataFixes(GameTestHelper h) {
		Registry<AgriPlant> plants = AgriApi.get().getPlantRegistry(h.getLevel().registryAccess()).orElseThrow();
		java.util.function.Function<String, AgriPlant> plant = id -> plants.getOptional(ResourceLocation.parse(id))
				.orElseThrow(() -> new GameTestAssertException("plant " + id + " missing"));
		List<ItemStack> melon = new java.util.ArrayList<>();
		plant.apply("minecraft:melon").getHarvestProducts(melon::add, finalStage(plant.apply("minecraft:melon")), genome("minecraft:melon", 1), ALWAYS);
		h.assertTrue(!melon.isEmpty() && melon.stream().allMatch(stack -> stack.is(Items.MELON_SLICE)), "melons should drop slices, dropped " + melon);
		Set<String> osmonium = plant.apply("agricraft:osmonium").getGrowthRequirements().blockConditions().stream()
				.map(condition -> condition.block().id().toString()).collect(Collectors.toSet());
		h.assertTrue(osmonium.equals(Set.of("c:ores/osmium")), "osmonium should need c:ores/osmium, needs " + osmonium);
		Set<String> jaslumine = plant.apply("agricraft:jaslumine").getGrowthRequirements().blockConditions().stream()
				.map(condition -> condition.block().id().toString()).collect(Collectors.toSet());
		h.assertTrue(jaslumine.equals(Set.of("c:ores/aluminum")), "jaslumine should need c:ores/aluminum, needs " + jaslumine);
		for (String id : List.of("minecraft:bamboo", "minecraft:cactus", "minecraft:sugar_cane", "minecraft:torchflower", "minecraft:warped_fungus",
				"minecraft:kelp", "minecraft:seagrass", "minecraft:sea_pickle")) {
			h.assertTrue(plant.apply(id).seeds().findAny().isPresent(), id + " has no seed item");
			h.assertFalse(plant.apply(id).seeds().anyMatch(AgriSeed::overridePlanting), id + " should keep its vanilla placement");
		}
		h.assertTrue(plant.apply("minecraft:sweet_berries").isSeedItem(new ItemStack(Items.SWEET_BERRIES)), "sweet berries are not the sweet berry seed");
		h.succeed();
	}

}
