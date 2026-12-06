package com.agricraft.agricraft.client.particle;

import com.agricraft.agricraft.client.ber.IrrigationRenderUtil;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import org.jetbrains.annotations.Nullable;

/** A drop of water thrown by a sprinkler, drawn with the water texture and coloured like the water around it. */
public class SprinklerParticle extends TextureSheetParticle {

	protected SprinklerParticle(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
		super(level, x, y, z);
		this.setSprite(IrrigationRenderUtil.waterSprite());
		int color = IrrigationRenderUtil.waterColor(level, BlockPos.containing(x, y, z));
		this.setColor(((color >> 16) & 0xFF) / 255.0F, ((color >> 8) & 0xFF) / 255.0F, (color & 0xFF) / 255.0F);
		this.alpha = 0.8F;
		this.quadSize = 0.1F;
		this.gravity = 0.7F;
		this.lifetime = 40;
		this.xd = xSpeed;
		this.yd = ySpeed;
		this.zd = zSpeed;
		this.hasPhysics = true;
	}

	@Override
	public void tick() {
		super.tick();
		if (this.onGround) {
			this.remove();
		}
	}

	@Override
	public ParticleRenderType getRenderType() {
		return ParticleRenderType.TERRAIN_SHEET;
	}

	public static class Provider implements ParticleProvider<SimpleParticleType> {

		@Nullable
		@Override
		public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
			return new SprinklerParticle(level, x, y, z, xSpeed, ySpeed, zSpeed);
		}

	}

}
