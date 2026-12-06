package com.agricraft.agricraft.common.block;

import com.agricraft.agricraft.common.irrigation.MaterialBlockEntity;
import com.agricraft.agricraft.common.irrigation.Materials;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import java.util.ArrayList;
import java.util.List;

/** Drops and pick-block stacks for blocks that keep their planks material in a {@link MaterialBlockEntity}. */
public final class MaterialBlocks {

	private MaterialBlocks() {
	}

	/** @return a list holding the block's item, made of the block's material */
	public static List<ItemStack> drops(Block block, LootParams.Builder params) {
		List<ItemStack> drops = new ArrayList<>();
		if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof MaterialBlockEntity blockEntity) {
			drops.add(Materials.stack(block, blockEntity.getMaterial()));
		} else {
			drops.add(new ItemStack(block));
		}
		return drops;
	}

	public static ItemStack cloneStack(Block block, LevelReader level, BlockPos pos) {
		if (level.getBlockEntity(pos) instanceof MaterialBlockEntity blockEntity) {
			return Materials.stack(block, blockEntity.getMaterial());
		}
		return new ItemStack(block);
	}

}
