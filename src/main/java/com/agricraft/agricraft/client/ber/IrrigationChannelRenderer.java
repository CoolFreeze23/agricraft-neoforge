package com.agricraft.agricraft.client.ber;

import com.agricraft.agricraft.api.AgriApi;
import com.agricraft.agricraft.common.irrigation.IrrigationChannelBlockEntity;
import com.agricraft.agricraft.common.irrigation.IrrigationComponentBlockEntity;
import com.agricraft.agricraft.common.irrigation.IrrigationTankBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * Draws the water in a channel, sloping towards the water level of the tanks and channels it connects to, and the
 * hand wheel of a valve, which turns and lifts the valve's gate when it opens.
 */
public class IrrigationChannelRenderer implements BlockEntityRenderer<IrrigationChannelBlockEntity> {

	public static final ModelResourceLocation HAND_WHEEL = ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(AgriApi.MOD_ID, "block/channel/valve_wheel"));
	private static final ResourceLocation VALVE_TEXTURE = ResourceLocation.withDefaultNamespace("block/iron_block");

	public IrrigationChannelRenderer(BlockEntityRendererProvider.Context context) {
	}

	@Override
	public void render(IrrigationChannelBlockEntity channel, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
		int y = channel.getBlockPos().getY();
		float level = channel.getRenderLevel(partialTick) - y;
		TextureAtlasSprite water = IrrigationRenderUtil.waterSprite();
		int color = IrrigationRenderUtil.waterColor(channel.getLevel(), channel.getBlockPos());
		VertexConsumer consumer = bufferSource.getBuffer(Sheets.translucentCullBlockSheet());
		PoseStack.Pose pose = poseStack.last();
		if (channel.getContent() > 0 && channel.isOpen()) {
			IrrigationRenderUtil.faceUp(consumer, pose, 6, 6, 10, 10, 16 * level, water, color, packedLight, packedOverlay);
		}
		for (Direction dir : Direction.Plane.HORIZONTAL) {
			this.drawConnection(consumer, pose, channel, dir, level, partialTick, water, color, packedLight, packedOverlay);
		}
		if (channel.hasValve() && channel.hasHandWheel()) {
			this.renderHandWheel(channel, partialTick, poseStack, bufferSource, packedLight, packedOverlay);
		}
	}

	/** Draws the water between the middle of this channel and the edge it shares with a neighbour. */
	private void drawConnection(VertexConsumer consumer, PoseStack.Pose pose, IrrigationChannelBlockEntity channel, Direction dir, float ownLevel,
								float partialTick, TextureAtlasSprite water, int color, int light, int overlay) {
		IrrigationComponentBlockEntity other = channel.getNeighbour(dir);
		if (other == null) {
			return;
		}
		float edgeLevel = this.getConnectionLevel(channel, other, partialTick);
		if (this.dontRenderConnection(channel, other, edgeLevel)) {
			return;
		}
		float y1 = 16 * (channel.isClosed() ? edgeLevel : ownLevel);
		float y2 = 16 * edgeLevel;
		// a quad from the middle (level y1) to the edge (level y2), built for the north side and rotated around
		float[][] corners = {{10, y2, 0}, {6, y2, 0}, {6, y1, 6}, {10, y1, 6}};
		for (float[] corner : corners) {
			float[] c = rotate(corner, dir);
			IrrigationRenderUtil.vertex(consumer, pose, c[0], c[1], c[2], water, c[0], c[2], color, light, overlay, Direction.UP);
		}
	}

	private static float[] rotate(float[] c, Direction dir) {
		return switch (dir) {
			case EAST -> new float[]{16 - c[2], c[1], c[0]};
			case SOUTH -> new float[]{16 - c[0], c[1], 16 - c[2]};
			case WEST -> new float[]{c[2], c[1], 16 - c[0]};
			default -> c;
		};
	}

	private boolean dontRenderConnection(IrrigationChannelBlockEntity self, IrrigationComponentBlockEntity other, float otherLevel) {
		if (self.getContent() == 0) {
			if (other.getContent() == 0) {
				return true;
			}
			if (other instanceof IrrigationChannelBlockEntity channel) {
				return channel.isClosed();
			}
			return other instanceof IrrigationTankBlockEntity && otherLevel + self.getBlockPos().getY() < other.getMinLevel();
		}
		return self.isClosed() && other.getContent() == 0;
	}

	/** @return the water level, relative to this channel, at the edge it shares with the other component */
	private float getConnectionLevel(IrrigationChannelBlockEntity self, IrrigationComponentBlockEntity other, float partialTick) {
		int y = self.getBlockPos().getY();
		float ownLevel = self.getRenderLevel(partialTick) - y;
		float level = other.getRenderLevel(partialTick) - y;
		float minLevel = self.getMinLevel() - y;
		float maxLevel = self.getMaxLevel() - y;
		if (other instanceof IrrigationChannelBlockEntity channel) {
			if (channel.isOpen()) {
				return (ownLevel + level) / 2;
			}
			return self.isOpen() ? ownLevel : (ownLevel + level) / 2;
		} else if (other instanceof IrrigationTankBlockEntity) {
			return Math.max(minLevel, Math.min(level, maxLevel));
		}
		return ownLevel;
	}

	private void renderHandWheel(IrrigationChannelBlockEntity channel, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int light, int overlay) {
		float progress = channel.getValveAnimationProgress(partialTick);
		float minY = Mth.lerp(progress, 6, 9);
		float maxY = Mth.lerp(progress, 10, 13);
		// the gate of the valve
		IrrigationRenderUtil.box(bufferSource.getBuffer(Sheets.solidBlockSheet()), poseStack.last(), 6, minY, 6, 10, maxY, 10,
				IrrigationRenderUtil.sprite(VALVE_TEXTURE), light, overlay);
		// the hand wheel on top
		poseStack.pushPose();
		poseStack.translate(0.5, 0, 0.5);
		poseStack.mulPose(Axis.YP.rotationDegrees(Mth.lerp(progress, 0, 180)));
		poseStack.translate(-0.5, 0, -0.5);
		BakedModel wheel = Minecraft.getInstance().getModelManager().getModel(HAND_WHEEL);
		Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(poseStack.last(), bufferSource.getBuffer(Sheets.cutoutBlockSheet()),
				null, wheel, 1, 1, 1, light, overlay, ModelData.EMPTY, Sheets.cutoutBlockSheet());
		poseStack.popPose();
	}

}
