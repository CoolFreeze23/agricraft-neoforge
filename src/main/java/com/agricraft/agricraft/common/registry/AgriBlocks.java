package com.agricraft.agricraft.common.registry;

import com.agricraft.agricraft.common.block.CropBlock;
import com.agricraft.agricraft.common.block.GrateBlock;
import com.agricraft.agricraft.common.block.IrrigationChannelBlock;
import com.agricraft.agricraft.common.block.IrrigationTankBlock;
import com.agricraft.agricraft.common.block.SeedAnalyzerBlock;
import com.agricraft.agricraft.common.block.SprinklerBlock;
import net.neoforged.neoforge.registries.DeferredBlock;
import org.jetbrains.annotations.ApiStatus;

import static com.agricraft.agricraft.common.registry.AgriRegistries.BLOCKS;

public interface AgriBlocks {

	DeferredBlock<CropBlock> CROP = BLOCKS.register("crop", CropBlock::new);
	DeferredBlock<SeedAnalyzerBlock> SEED_ANALYZER = BLOCKS.register("seed_analyzer", SeedAnalyzerBlock::new);
	DeferredBlock<IrrigationTankBlock> IRRIGATION_TANK = BLOCKS.register("irrigation_tank", IrrigationTankBlock::new);
	DeferredBlock<IrrigationChannelBlock> IRRIGATION_CHANNEL = BLOCKS.register("irrigation_channel", () -> new IrrigationChannelBlock(false));
	DeferredBlock<IrrigationChannelBlock> IRRIGATION_CHANNEL_HOLLOW = BLOCKS.register("irrigation_channel_hollow", () -> new IrrigationChannelBlock(true));
	DeferredBlock<SprinklerBlock> SPRINKLER = BLOCKS.register("sprinkler", SprinklerBlock::new);
	DeferredBlock<GrateBlock> GRATE = BLOCKS.register("grate", GrateBlock::new);

	@ApiStatus.Internal
	static void register() {}

}
