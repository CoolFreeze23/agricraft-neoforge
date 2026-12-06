package com.agricraft.agricraft.common.registry;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.ApiStatus;

import static com.agricraft.agricraft.common.registry.AgriRegistries.PARTICLE_TYPES;

public interface AgriParticles {

	/** Water drops thrown by a sprinkler. */
	DeferredHolder<ParticleType<?>, SimpleParticleType> SPRINKLER = PARTICLE_TYPES.register("sprinkler", () -> new SimpleParticleType(false));

	@ApiStatus.Internal
	static void register() {}

}
