package com.agricraft.agricraft.smoke;

import com.agricraft.agricraft.common.item.AgriSeedItem;
import com.agricraft.agricraft.common.registry.AgriItems;
import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.stack.EmiStack;

import java.util.HashSet;
import java.util.Set;

/** Dev-only: what EMI's index makes of AgriCraft seeds. Not in the release jar. */
final class SmokeEmi {
	private SmokeEmi() {
	}

	static String showRequirement(String species) {
		var key = net.minecraft.resources.ResourceKey.create(com.agricraft.agricraft.api.plant.AgriPlant.REGISTRY_KEY, net.minecraft.resources.ResourceLocation.parse(species));
		var recipe = EmiApi.getRecipeManager().getRecipe(com.agricraft.agricraft.compat.emi.AgriCraftEmiPlugin.prefixedId(key, "requirements"));
		if (recipe == null) {
			return "no requirement recipe";
		}
		EmiApi.displayRecipe(recipe);
		return "shown " + recipe.getId();
	}

	static String check(String species) {
		int seeds = 0;
		Set<String> distinct = new HashSet<>();
		for (EmiStack stack : EmiApi.getIndexStacks()) {
			if (stack.getItemStack().is(AgriItems.SEED.get())) {
				seeds++;
				distinct.add(AgriSeedItem.getSpecies(stack.getItemStack()));
			}
		}
		var seed = SmokeClient.seedOf(species);
		int recipes = EmiApi.getRecipeManager().getRecipesByOutput(EmiStack.of(seed)).size();
		return "index has " + seeds + " seed stacks of " + distinct.size() + " species; recipes making a " + species + " seed: " + recipes;
	}
}
