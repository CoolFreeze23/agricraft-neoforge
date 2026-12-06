package com.agricraft.agricraft.common.registry;

import com.agricraft.agricraft.api.AgriApi;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.ApiStatus;

import static com.agricraft.agricraft.common.registry.AgriRegistries.SOUND_EVENTS;

public interface AgriSounds {

	DeferredHolder<SoundEvent, SoundEvent> VALVE = SOUND_EVENTS.register("valve", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(AgriApi.MOD_ID, "valve")));

	@ApiStatus.Internal
	static void register() {}

}
