package com.agricraft.agricraft.common.registry;

import com.agricraft.agricraft.common.block.entity.CropBlockEntity;
import com.agricraft.agricraft.common.block.entity.SeedAnalyzerBlockEntity;
import com.agricraft.agricraft.common.irrigation.GrateBlockEntity;
import com.agricraft.agricraft.common.irrigation.IrrigationChannelBlockEntity;
import com.agricraft.agricraft.common.irrigation.IrrigationTankBlockEntity;
import com.agricraft.agricraft.common.irrigation.SprinklerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.ApiStatus;

import static com.agricraft.agricraft.common.registry.AgriRegistries.BLOCK_ENTITY_TYPES;

public interface AgriBlockEntities {

	DeferredHolder<BlockEntityType<?>, BlockEntityType<CropBlockEntity>> CROP = BLOCK_ENTITY_TYPES.register("crop", () -> BlockEntityType.Builder.of(CropBlockEntity::new, AgriBlocks.CROP.get()).build(null));
	DeferredHolder<BlockEntityType<?>, BlockEntityType<SeedAnalyzerBlockEntity>> SEED_ANALYZER = BLOCK_ENTITY_TYPES.register("seed_analyzer", () -> BlockEntityType.Builder.of(SeedAnalyzerBlockEntity::new, AgriBlocks.SEED_ANALYZER.get()).build(null));
	DeferredHolder<BlockEntityType<?>, BlockEntityType<IrrigationTankBlockEntity>> IRRIGATION_TANK = BLOCK_ENTITY_TYPES.register("irrigation_tank", () -> BlockEntityType.Builder.of(IrrigationTankBlockEntity::new, AgriBlocks.IRRIGATION_TANK.get()).build(null));
	DeferredHolder<BlockEntityType<?>, BlockEntityType<IrrigationChannelBlockEntity>> IRRIGATION_CHANNEL = BLOCK_ENTITY_TYPES.register("irrigation_channel", () -> BlockEntityType.Builder.of(IrrigationChannelBlockEntity::new, AgriBlocks.IRRIGATION_CHANNEL.get(), AgriBlocks.IRRIGATION_CHANNEL_HOLLOW.get()).build(null));
	DeferredHolder<BlockEntityType<?>, BlockEntityType<SprinklerBlockEntity>> SPRINKLER = BLOCK_ENTITY_TYPES.register("sprinkler", () -> BlockEntityType.Builder.of(SprinklerBlockEntity::new, AgriBlocks.SPRINKLER.get()).build(null));
	DeferredHolder<BlockEntityType<?>, BlockEntityType<GrateBlockEntity>> GRATE = BLOCK_ENTITY_TYPES.register("grate", () -> BlockEntityType.Builder.of(GrateBlockEntity::new, AgriBlocks.GRATE.get()).build(null));

	@ApiStatus.Internal
	static void register() {}

}
