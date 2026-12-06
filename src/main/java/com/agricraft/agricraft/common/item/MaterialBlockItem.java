package com.agricraft.agricraft.common.item;

import com.agricraft.agricraft.common.irrigation.Materials;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** The item of a block made of planks; the planks are in the item's material component. */
public class MaterialBlockItem extends BlockItem implements Materials.MaterialItem {

	private final List<String> tooltips;

	public MaterialBlockItem(Block block, Properties properties, String... tooltips) {
		super(block, properties);
		this.tooltips = List.of(tooltips);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
		super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
		tooltipComponents.add(Component.translatable("agricraft.tooltip.material", Materials.get(stack).getName()).withStyle(ChatFormatting.GRAY));
		for (String tooltip : this.tooltips) {
			tooltipComponents.add(Component.translatable(tooltip).withStyle(ChatFormatting.DARK_GRAY));
		}
	}

}
