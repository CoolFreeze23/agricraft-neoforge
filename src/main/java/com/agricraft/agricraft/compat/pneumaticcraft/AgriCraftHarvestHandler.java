package com.agricraft.agricraft.compat.pneumaticcraft;

import com.agricraft.agricraft.api.AgriApi;
import com.agricraft.agricraft.api.config.AgriCraftConfig;
import com.agricraft.agricraft.api.crop.AgriCrop;
import me.desht.pneumaticcraft.api.drone.IDrone;
import me.desht.pneumaticcraft.api.harvesting.HarvestHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Lets PneumaticCraft: Repressurized drones harvest mature AgriCraft crops. The plant stays on its crop sticks.
 */
public class AgriCraftHarvestHandler extends HarvestHandler {

	@Override
	public boolean canHarvest(Level level, BlockGetter chunkCache, BlockPos pos, BlockState state, IDrone drone) {
		return AgriCraftConfig.get(AgriCraftConfig.ENABLE_PNEUMATICCRAFT)
				&& AgriApi.get().getCrop(level, pos).map(AgriCrop::canBeHarvested).orElse(false);
	}

	@Override
	public void harvest(Level level, BlockGetter chunkCache, BlockPos pos, BlockState state, IDrone drone) {
		AgriApi.get().getCrop(level, pos).ifPresent(crop -> crop.harvest(drop -> spawnItem(level, pos, drop), null));
	}

	@Override
	public boolean harvestAndReplant(Level level, BlockGetter chunkCache, BlockPos pos, BlockState state, IDrone drone) {
		// harvesting an AgriCraft crop already leaves the plant in place
		this.harvest(level, chunkCache, pos, state, drone);
		return true;
	}

	static void spawnItem(Level level, BlockPos pos, ItemStack stack) {
		double x = pos.getX() + 0.5 + 0.25 * level.getRandom().nextDouble();
		double y = pos.getY() + 0.5 + 0.25 * level.getRandom().nextDouble();
		double z = pos.getZ() + 0.5 + 0.25 * level.getRandom().nextDouble();
		level.addFreshEntity(new ItemEntity(level, x, y, z, stack));
	}

}
