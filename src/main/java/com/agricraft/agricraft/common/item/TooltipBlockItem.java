package com.agricraft.agricraft.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** A block item with a few lines of explanation in its tooltip. */
public class TooltipBlockItem extends BlockItem {

	private final List<String> tooltips;

	public TooltipBlockItem(Block block, Properties properties, String... tooltips) {
		super(block, properties);
		this.tooltips = List.of(tooltips);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
		super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
		for (String tooltip : this.tooltips) {
			tooltipComponents.add(Component.translatable(tooltip).withStyle(ChatFormatting.DARK_GRAY));
		}
	}

}
