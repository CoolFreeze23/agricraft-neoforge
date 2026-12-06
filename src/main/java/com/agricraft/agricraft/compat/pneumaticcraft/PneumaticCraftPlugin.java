package com.agricraft.agricraft.compat.pneumaticcraft;

import com.agricraft.agricraft.api.AgriApi;
import me.desht.pneumaticcraft.api.registry.PNCRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.RegisterEvent;

public final class PneumaticCraftPlugin {

	public static final String ID = "pneumaticcraft";

	private PneumaticCraftPlugin() {
	}

	public static void register(RegisterEvent event) {
		event.register(PNCRegistries.HARVEST_HANDLERS_KEY, helper ->
				helper.register(ResourceLocation.fromNamespaceAndPath(AgriApi.MOD_ID, "crop"), new AgriCraftHarvestHandler()));
	}

}
