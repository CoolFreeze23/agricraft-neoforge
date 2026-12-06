package com.agricraft.agricraft.common.irrigation;

import com.agricraft.agricraft.common.registry.AgriBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** A grate only needs to remember its material. */
public class GrateBlockEntity extends MaterialBlockEntity {

	public GrateBlockEntity(BlockPos pos, BlockState state) {
		super(AgriBlockEntities.GRATE.get(), pos, state);
	}

}
