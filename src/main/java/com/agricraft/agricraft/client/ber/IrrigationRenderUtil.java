package com.agricraft.agricraft.client.ber;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import org.jetbrains.annotations.Nullable;

/** Drawing helpers for the irrigation renderers. Coordinates are in pixels (1/16 of a block). */
public final class IrrigationRenderUtil {

	private static final float PX = 1 / 16.0F;

	private IrrigationRenderUtil() {
	}

	public static TextureAtlasSprite sprite(ResourceLocation texture) {
		return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(texture);
	}

	public static TextureAtlasSprite waterSprite() {
		return sprite(IClientFluidTypeExtensions.of(Fluids.WATER).getStillTexture());
	}

	/** @return the water colour at the given position, as ARGB */
	public static int waterColor(@Nullable BlockAndTintGetter level, BlockPos pos) {
		IClientFluidTypeExtensions water = IClientFluidTypeExtensions.of(Fluids.WATER);
		int color = level == null ? water.getTintColor() : water.getTintColor(Fluids.WATER.defaultFluidState(), level, pos);
		return color | 0xFF000000;
	}

	public static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z, TextureAtlasSprite sprite, float u, float v,
							  int color, int light, int overlay, Direction normal) {
		consumer.addVertex(pose, x * PX, y * PX, z * PX)
				.setColor(color)
				.setUv(sprite.getU(u / 16.0F), sprite.getV(v / 16.0F))
				.setOverlay(overlay)
				.setLight(light)
				.setNormal(pose, normal.getStepX(), normal.getStepY(), normal.getStepZ());
	}

	/** Draws a horizontal face looking up, at height y. */
	public static void faceUp(VertexConsumer consumer, PoseStack.Pose pose, float minX, float minZ, float maxX, float maxZ, float y,
							  TextureAtlasSprite sprite, int color, int light, int overlay) {
		vertex(consumer, pose, minX, y, minZ, sprite, minX, minZ, color, light, overlay, Direction.UP);
		vertex(consumer, pose, minX, y, maxZ, sprite, minX, maxZ, color, light, overlay, Direction.UP);
		vertex(consumer, pose, maxX, y, maxZ, sprite, maxX, maxZ, color, light, overlay, Direction.UP);
		vertex(consumer, pose, maxX, y, minZ, sprite, maxX, minZ, color, light, overlay, Direction.UP);
	}

	/** Draws the six faces of a box. */
	public static void box(VertexConsumer consumer, PoseStack.Pose pose, float x1, float y1, float z1, float x2, float y2, float z2,
						   TextureAtlasSprite sprite, int light, int overlay) {
		int white = 0xFFFFFFFF;
		// up
		vertex(consumer, pose, x1, y2, z1, sprite, x1, z1, white, light, overlay, Direction.UP);
		vertex(consumer, pose, x1, y2, z2, sprite, x1, z2, white, light, overlay, Direction.UP);
		vertex(consumer, pose, x2, y2, z2, sprite, x2, z2, white, light, overlay, Direction.UP);
		vertex(consumer, pose, x2, y2, z1, sprite, x2, z1, white, light, overlay, Direction.UP);
		// down
		vertex(consumer, pose, x1, y1, z2, sprite, x1, z2, white, light, overlay, Direction.DOWN);
		vertex(consumer, pose, x1, y1, z1, sprite, x1, z1, white, light, overlay, Direction.DOWN);
		vertex(consumer, pose, x2, y1, z1, sprite, x2, z1, white, light, overlay, Direction.DOWN);
		vertex(consumer, pose, x2, y1, z2, sprite, x2, z2, white, light, overlay, Direction.DOWN);
		// north
		vertex(consumer, pose, x2, y2, z1, sprite, 16 - x2, 16 - y2, white, light, overlay, Direction.NORTH);
		vertex(consumer, pose, x2, y1, z1, sprite, 16 - x2, 16 - y1, white, light, overlay, Direction.NORTH);
		vertex(consumer, pose, x1, y1, z1, sprite, 16 - x1, 16 - y1, white, light, overlay, Direction.NORTH);
		vertex(consumer, pose, x1, y2, z1, sprite, 16 - x1, 16 - y2, white, light, overlay, Direction.NORTH);
		// south
		vertex(consumer, pose, x1, y2, z2, sprite, x1, 16 - y2, white, light, overlay, Direction.SOUTH);
		vertex(consumer, pose, x1, y1, z2, sprite, x1, 16 - y1, white, light, overlay, Direction.SOUTH);
		vertex(consumer, pose, x2, y1, z2, sprite, x2, 16 - y1, white, light, overlay, Direction.SOUTH);
		vertex(consumer, pose, x2, y2, z2, sprite, x2, 16 - y2, white, light, overlay, Direction.SOUTH);
		// west
		vertex(consumer, pose, x1, y2, z1, sprite, z1, 16 - y2, white, light, overlay, Direction.WEST);
		vertex(consumer, pose, x1, y1, z1, sprite, z1, 16 - y1, white, light, overlay, Direction.WEST);
		vertex(consumer, pose, x1, y1, z2, sprite, z2, 16 - y1, white, light, overlay, Direction.WEST);
		vertex(consumer, pose, x1, y2, z2, sprite, z2, 16 - y2, white, light, overlay, Direction.WEST);
		// east
		vertex(consumer, pose, x2, y2, z2, sprite, 16 - z2, 16 - y2, white, light, overlay, Direction.EAST);
		vertex(consumer, pose, x2, y1, z2, sprite, 16 - z2, 16 - y1, white, light, overlay, Direction.EAST);
		vertex(consumer, pose, x2, y1, z1, sprite, 16 - z1, 16 - y1, white, light, overlay, Direction.EAST);
		vertex(consumer, pose, x2, y2, z1, sprite, 16 - z1, 16 - y2, white, light, overlay, Direction.EAST);
	}

}
