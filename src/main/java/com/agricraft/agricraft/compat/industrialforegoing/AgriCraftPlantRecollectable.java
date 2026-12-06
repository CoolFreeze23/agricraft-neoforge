package com.agricraft.agricraft.compat.industrialforegoing;

import com.agricraft.agricraft.api.AgriApi;
import com.agricraft.agricraft.api.config.AgriCraftConfig;
import com.agricraft.agricraft.api.crop.AgriCrop;
import com.buuz135.industrial.api.plant.PlantRecollectable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * Lets the Industrial Foregoing plant gatherer harvest mature AgriCraft crops. The plant stays on its crop sticks.
 */
public class AgriCraftPlantRecollectable extends PlantRecollectable {

	public AgriCraftPlantRecollectable() {
		super("agricraft");
	}

	@Override
	public boolean canBeHarvested(Level level, BlockPos pos, BlockState state) {
		return AgriCraftConfig.get(AgriCraftConfig.ENABLE_INDUSTRIAL_FOREGOING)
				&& AgriApi.get().getCrop(level, pos).map(AgriCrop::canBeHarvested).orElse(false);
	}

	@Override
	public List<ItemStack> doHarvestOperation(Level level, BlockPos pos, BlockState state) {
		List<ItemStack> drops = new ArrayList<>();
		AgriApi.get().getCrop(level, pos).ifPresent(crop -> crop.harvest(drops::add, null));
		return drops;
	}

	@Override
	public boolean shouldCheckNextPlant(Level level, BlockPos pos, BlockState state) {
		return true;
	}

}
