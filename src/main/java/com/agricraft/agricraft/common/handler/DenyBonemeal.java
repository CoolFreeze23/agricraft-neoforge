package com.agricraft.agricraft.common.handler;

import com.agricraft.agricraft.api.AgriApi;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * Bone meal on a crop goes through AgriCraft's fertilizer when the crop is right clicked. Sneaking skips the crop and uses
 * vanilla bone meal, which can use up bone meal without growing the crop, so it is denied on crops.
 */
public class DenyBonemeal {

	public static boolean denyBonemeal(Player player, InteractionHand hand, BlockPos pos, Level level) {
		if (!player.isShiftKeyDown()) {
			return false;
		}
		ItemStack heldItem = player.getItemInHand(hand);
		if (!heldItem.isEmpty() && heldItem.is(Items.BONE_MEAL)) {
			return AgriApi.get().getCrop(level, pos).isPresent();
		}
		return false;
	}

}
