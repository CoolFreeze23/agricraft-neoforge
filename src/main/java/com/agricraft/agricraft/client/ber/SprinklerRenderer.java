package com.agricraft.agricraft.client.ber;

import com.agricraft.agricraft.common.irrigation.SprinklerBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;

/** Draws the turning head of a sprinkler: a tube with two crossed arms. */
public class SprinklerRenderer implements BlockEntityRenderer<SprinklerBlockEntity> {

	private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("block/iron_block");

	public SprinklerRenderer(BlockEntityRendererProvider.Context context) {
	}

	@Override
	public void render(SprinklerBlockEntity sprinkler, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
		poseStack.pushPose();
		poseStack.translate(0.5, 0, 0.5);
		poseStack.mulPose(Axis.YP.rotationDegrees(sprinkler.getAngle(partialTick)));
		poseStack.translate(-0.5, 0, -0.5);
		VertexConsumer consumer = bufferSource.getBuffer(Sheets.solidBlockSheet());
		TextureAtlasSprite sprite = IrrigationRenderUtil.sprite(TEXTURE);
		PoseStack.Pose pose = poseStack.last();
		IrrigationRenderUtil.box(consumer, pose, 6.5F, 4.0F, 6.5F, 9.5F, 15.0F, 9.5F, sprite, packedLight, packedOverlay);
		IrrigationRenderUtil.box(consumer, pose, 7.5F, 5.0F, 3.5F, 8.5F, 6.0F, 12.5F, sprite, packedLight, packedOverlay);
		IrrigationRenderUtil.box(consumer, pose, 3.5F, 5.0F, 7.5F, 12.5F, 6.0F, 8.5F, sprite, packedLight, packedOverlay);
		poseStack.popPose();
	}

}
