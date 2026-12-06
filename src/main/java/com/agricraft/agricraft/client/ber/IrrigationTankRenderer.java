package com.agricraft.agricraft.client.ber;

import com.agricraft.agricraft.common.irrigation.IrrigationTankBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** Draws the water surface of a tank, in the layer of the multi-block that holds it. */
public class IrrigationTankRenderer implements BlockEntityRenderer<IrrigationTankBlockEntity> {

	public IrrigationTankRenderer(BlockEntityRendererProvider.Context context) {
	}

	@Override
	public void render(IrrigationTankBlockEntity tank, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
		if (tank.getContent() <= 0) {
			return;
		}
		float level = tank.getRenderLevel(partialTick) - tank.getBlockPos().getY();
		if (level <= 0 || level > 1) {
			return;
		}
		IrrigationRenderUtil.faceUp(bufferSource.getBuffer(Sheets.translucentCullBlockSheet()), poseStack.last(),
				0, 0, 16, 16, 16 * level, IrrigationRenderUtil.waterSprite(),
				IrrigationRenderUtil.waterColor(tank.getLevel(), tank.getBlockPos()), packedLight, packedOverlay);
	}

}
