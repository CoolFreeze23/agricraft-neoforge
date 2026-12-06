package com.agricraft.agricraft.common.world;

import com.agricraft.agricraft.AgriCraft;
import com.agricraft.agricraft.api.AgriApi;
import com.agricraft.agricraft.api.config.AgriCraftConfig;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Adds AgriCraft's greenhouses to the houses villages are built from, in each of the five village types.
 */
public final class VillageGreenhouses {

	public static final List<String> VILLAGE_TYPES = List.of("desert", "plains", "savanna", "snowy", "taiga");

	private VillageGreenhouses() {
	}

	public static ResourceLocation greenhouse(String villageType) {
		return ResourceLocation.fromNamespaceAndPath(AgriApi.MOD_ID, "village/" + villageType + "/greenhouse");
	}

	public static ResourceLocation housesPool(String villageType) {
		return ResourceLocation.withDefaultNamespace("village/" + villageType + "/houses");
	}

	public static void onServerAboutToStart(ServerAboutToStartEvent event) {
		addGreenhouses(event.getServer().registryAccess(), AgriCraftConfig.get(AgriCraftConfig.GREENHOUSE_SPAWN_WEIGHT));
	}

	public static void addGreenhouses(RegistryAccess registryAccess, int weight) {
		if (weight <= 0) {
			return;
		}
		Registry<StructureTemplatePool> pools = registryAccess.registryOrThrow(Registries.TEMPLATE_POOL);
		for (String villageType : VILLAGE_TYPES) {
			StructureTemplatePool pool = pools.get(housesPool(villageType));
			if (pool == null) {
				AgriCraft.LOGGER.warn("No village house pool {}, no greenhouses there", housesPool(villageType));
				continue;
			}
			String id = greenhouse(villageType).toString();
			if (pool.rawTemplates.stream().anyMatch(entry -> entry.getFirst().toString().contains(id))) {
				// already added (the registry outlives a single server in single player)
				continue;
			}
			StructurePoolElement element = StructurePoolElement.single(id).apply(StructureTemplatePool.Projection.RIGID);
			for (int i = 0; i < weight; i++) {
				pool.templates.add(element);
			}
			List<Pair<StructurePoolElement, Integer>> raw = new ArrayList<>(pool.rawTemplates);
			raw.add(Pair.of(element, weight));
			pool.rawTemplates = raw;
		}
	}

}
