package com.agricraft.agricraft.common.registry;

import com.agricraft.agricraft.common.block.CropStickVariant;
import com.agricraft.agricraft.common.irrigation.Materials;
import com.agricraft.agricraft.common.item.AgriSeedItem;
import com.agricraft.agricraft.common.item.ChannelValveItem;
import com.agricraft.agricraft.common.item.ClipperItem;
import com.agricraft.agricraft.common.item.CropSticksItem;
import com.agricraft.agricraft.common.item.DebuggerItem;
import com.agricraft.agricraft.common.item.JournalItem;
import com.agricraft.agricraft.common.item.MagnifyingGlassItem;
import com.agricraft.agricraft.common.item.MaterialBlockItem;
import com.agricraft.agricraft.common.item.RakeItem;
import com.agricraft.agricraft.common.item.SeedBagItem;
import com.agricraft.agricraft.common.item.TooltipBlockItem;
import com.agricraft.agricraft.common.item.TrowelItem;
import net.minecraft.util.Unit;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.registries.DeferredItem;
import org.jetbrains.annotations.ApiStatus;

import java.util.List;

import static com.agricraft.agricraft.common.registry.AgriRegistries.ITEMS;

public interface AgriItems {


	DeferredItem<DebuggerItem> DEBUGGER = ITEMS.register("debugger", () -> new DebuggerItem(new Item.Properties()));

	DeferredItem<JournalItem> JOURNAL = ITEMS.register("journal", () -> new JournalItem(new Item.Properties().component(AgriDataComponents.JOURNAL_DATA.get(), new JournalItem.Data())));
	DeferredItem<BlockItem> SEED_ANALYZER = ITEMS.register("seed_analyzer", () -> new BlockItem(AgriBlocks.SEED_ANALYZER.get(), new Item.Properties()));
	DeferredItem<ClipperItem> CLIPPER = ITEMS.register("clipper", () -> new ClipperItem(new Item.Properties().stacksTo(1)));
	DeferredItem<MagnifyingGlassItem> MAGNIFYING_GLASS = ITEMS.register("magnifying_glass", () -> new MagnifyingGlassItem(new Item.Properties().component(AgriDataComponents.MAGNIFYING.get(), Unit.INSTANCE).stacksTo(1)));
	DeferredItem<RakeItem> WOODEN_RAKE = ITEMS.register("wooden_rake", () -> new RakeItem(new Item.Properties(), RakeItem.WOOD_LOGIC));
	DeferredItem<RakeItem> IRON_RAKE = ITEMS.register("iron_rake", () -> new RakeItem(new Item.Properties(), RakeItem.IRON_LOGIC));
	DeferredItem<TrowelItem> TROWEL = ITEMS.register("trowel", () -> new TrowelItem(new Item.Properties().stacksTo(1)));
	DeferredItem<CropSticksItem> WOODEN_CROP_STICKS = ITEMS.register("wooden_crop_sticks", () -> new CropSticksItem(AgriBlocks.CROP.get(), CropStickVariant.WOODEN));
	DeferredItem<CropSticksItem> IRON_CROP_STICKS = ITEMS.register("iron_crop_sticks", () -> new CropSticksItem(AgriBlocks.CROP.get(), CropStickVariant.IRON));
	DeferredItem<CropSticksItem> OBSIDIAN_CROP_STICKS = ITEMS.register("obsidian_crop_sticks", () -> new CropSticksItem(AgriBlocks.CROP.get(), CropStickVariant.OBSIDIAN));
	DeferredItem<SeedBagItem> SEED_BAG = ITEMS.register("seed_bag", () -> new SeedBagItem(new Item.Properties().component(AgriDataComponents.SEED_BAG_DATA.get(), new SeedBagItem.Data()).stacksTo(1)));
	DeferredItem<AgriSeedItem> SEED = ITEMS.register("seed", () -> new AgriSeedItem(new Item.Properties()));

	DeferredItem<MaterialBlockItem> IRRIGATION_TANK = ITEMS.register("irrigation_tank", () -> new MaterialBlockItem(AgriBlocks.IRRIGATION_TANK.get(), new Item.Properties(), "agricraft.tooltip.tank.l1"));
	DeferredItem<MaterialBlockItem> IRRIGATION_CHANNEL = ITEMS.register("irrigation_channel", () -> new MaterialBlockItem(AgriBlocks.IRRIGATION_CHANNEL.get(), new Item.Properties()));
	DeferredItem<MaterialBlockItem> IRRIGATION_CHANNEL_HOLLOW = ITEMS.register("irrigation_channel_hollow", () -> new MaterialBlockItem(AgriBlocks.IRRIGATION_CHANNEL_HOLLOW.get(), new Item.Properties()));
	DeferredItem<TooltipBlockItem> SPRINKLER = ITEMS.register("sprinkler", () -> new TooltipBlockItem(AgriBlocks.SPRINKLER.get(), new Item.Properties(), "agricraft.tooltip.sprinkler.l1"));
	DeferredItem<ChannelValveItem> CHANNEL_VALVE = ITEMS.register("channel_valve", () -> new ChannelValveItem(new Item.Properties()));
	DeferredItem<MaterialBlockItem> GRATE = ITEMS.register("grate", () -> new MaterialBlockItem(AgriBlocks.GRATE.get(), new Item.Properties(), "agricraft.tooltip.grate.l1", "agricraft.tooltip.grate.l2"));

	/** The planks the creative tab shows tanks, channels and grates in; any planks can be used to craft them. */
	List<Block> TAB_MATERIALS = List.of(Blocks.OAK_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.BIRCH_PLANKS, Blocks.JUNGLE_PLANKS,
			Blocks.ACACIA_PLANKS, Blocks.DARK_OAK_PLANKS, Blocks.MANGROVE_PLANKS, Blocks.CHERRY_PLANKS, Blocks.BAMBOO_PLANKS,
			Blocks.CRIMSON_PLANKS, Blocks.WARPED_PLANKS);

	DeferredItem<Item> COAL_PEBBLE = ITEMS.register("coal_pebble", () -> new Item(new Item.Properties()));
	DeferredItem<Item> COPPER_NUGGET = ITEMS.register("copper_nugget", () -> new Item(new Item.Properties()));
	DeferredItem<Item> DIAMOND_SHARD = ITEMS.register("diamond_shard", () -> new Item(new Item.Properties()));
	DeferredItem<Item> EMERALD_SHARD = ITEMS.register("emerald_shard", () -> new Item(new Item.Properties()));
	DeferredItem<Item> QUARTZ_SHARD = ITEMS.register("quartz_shard", () -> new Item(new Item.Properties()));
	DeferredItem<Item> NETHERITE_SLIVER = ITEMS.register("netherite_sliver", () -> new Item(new Item.Properties().fireResistant()));
	DeferredItem<Item> AMATHYLLIS_PETAL = ITEMS.register("amathyllis_petal", () -> new Item(new Item.Properties()));

	static void addItemsToTabs(CreativeModeTab.ItemDisplayParameters itemDisplayParameters, CreativeModeTab.Output output) {
		if (itemDisplayParameters.hasPermissions()) {
			output.accept(DEBUGGER.get());
		}
		output.accept(JOURNAL.get().getDefaultInstance());
		output.accept(SEED_ANALYZER.get());
		output.accept(CLIPPER.get());
		output.accept(MAGNIFYING_GLASS.get());
		output.accept(WOODEN_RAKE.get());
		output.accept(IRON_RAKE.get());
		output.accept(TROWEL.get());
		output.accept(WOODEN_CROP_STICKS.get());
		output.accept(IRON_CROP_STICKS.get());
		output.accept(OBSIDIAN_CROP_STICKS.get());
		output.accept(SEED_BAG.get());

		for (DeferredItem<MaterialBlockItem> item : List.of(IRRIGATION_TANK, IRRIGATION_CHANNEL, IRRIGATION_CHANNEL_HOLLOW)) {
			for (Block material : TAB_MATERIALS) {
				output.accept(Materials.stack(item.get(), material));
			}
		}
		output.accept(CHANNEL_VALVE.get());
		output.accept(SPRINKLER.get());
		for (Block material : TAB_MATERIALS) {
			output.accept(Materials.stack(GRATE.get(), material));
		}

		output.accept(COAL_PEBBLE.get());
		output.accept(COPPER_NUGGET.get());
		output.accept(DIAMOND_SHARD.get());
		output.accept(EMERALD_SHARD.get());
		output.accept(QUARTZ_SHARD.get());
		output.accept(NETHERITE_SLIVER.get());
		output.accept(AMATHYLLIS_PETAL.get());
	}

	@ApiStatus.Internal
	static void register() {}

}
