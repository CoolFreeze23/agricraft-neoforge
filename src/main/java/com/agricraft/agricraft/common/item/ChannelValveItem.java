package com.agricraft.agricraft.common.item;

import com.agricraft.agricraft.common.block.IrrigationChannelBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** A valve, put into an irrigation channel to control its flow. */
public class ChannelValveItem extends Item {

	public ChannelValveItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		BlockState state = level.getBlockState(pos);
		if (state.getBlock() instanceof IrrigationChannelBlock channel && !state.getValue(IrrigationChannelBlock.VALVE).hasValve()) {
			if (!level.isClientSide()) {
				BlockState withValve = state.setValue(IrrigationChannelBlock.VALVE, IrrigationChannelBlock.Valve.OPEN);
				level.setBlock(pos, withValve, Block.UPDATE_ALL);
				IrrigationChannelBlock.playValveSound(level, pos);
				if (channel.isHollow()) {
					channel.updateRedstone(withValve, level, pos);
				}
				context.getItemInHand().consume(1, context.getPlayer());
			}
			return InteractionResult.sidedSuccess(level.isClientSide());
		}
		return super.useOn(context);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
		super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
		tooltipComponents.add(Component.translatable("agricraft.tooltip.valve.l1").withStyle(ChatFormatting.DARK_GRAY));
		tooltipComponents.add(Component.translatable("agricraft.tooltip.valve.l2").withStyle(ChatFormatting.DARK_GRAY));
		tooltipComponents.add(Component.translatable("agricraft.tooltip.valve.l3").withStyle(ChatFormatting.DARK_GRAY));
	}

}
