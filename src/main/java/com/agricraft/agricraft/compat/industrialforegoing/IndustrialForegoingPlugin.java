package com.agricraft.agricraft.compat.industrialforegoing;

import com.agricraft.agricraft.api.AgriApi;
import com.buuz135.industrial.registry.IFRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.RegisterEvent;

public final class IndustrialForegoingPlugin {

	public static final String ID = "industrialforegoing";

	private IndustrialForegoingPlugin() {
	}

	public static void register(RegisterEvent event) {
		event.register(IFRegistries.PLANT_RECOLLECTABLES_REGISTRY_KEY, helper ->
				helper.register(ResourceLocation.fromNamespaceAndPath(AgriApi.MOD_ID, "crop"), new AgriCraftPlantRecollectable()));
	}

}
