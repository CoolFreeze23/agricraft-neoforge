package com.agricraft.agricraft.smoke;

import com.agricraft.agricraft.api.AgriApi;
import com.agricraft.agricraft.compat.jei.CropClippingCategory;
import com.agricraft.agricraft.compat.jei.CropMutationCategory;
import com.agricraft.agricraft.compat.jei.CropProduceCategory;
import com.agricraft.agricraft.compat.jei.CropRequirementCategory;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Dev-only: keeps JEI's runtime so the smoke client can open recipe screens. Not in the release jar. */
@JeiPlugin
public class SmokeJeiPlugin implements IModPlugin {
	private static IJeiRuntime runtime;

	@Override
	public ResourceLocation getPluginUid() {
		return ResourceLocation.fromNamespaceAndPath(AgriApi.MOD_ID, "smoke");
	}

	@Override
	public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
		runtime = jeiRuntime;
	}

	static String showCategory(String name) {
		if (runtime == null) {
			return "no JEI runtime";
		}
		RecipeType<?> type = switch (name) {
			case "produce" -> CropProduceCategory.TYPE;
			case "mutation" -> CropMutationCategory.TYPE;
			case "clipping" -> CropClippingCategory.TYPE;
			case "requirement" -> CropRequirementCategory.TYPE;
			default -> null;
		};
		if (type == null) {
			return "unknown category";
		}
		long recipes = runtime.getRecipeManager().createRecipeLookup(type).get().count();
		runtime.getRecipesGui().showTypes(List.of(type));
		return recipes + " recipes";
	}

	static String showRequirement(String species) {
		if (runtime == null) {
			return "no JEI runtime";
		}
		ItemStack seed = SmokeClient.seedOf(species);
		var focus = runtime.getJeiHelpers().getFocusFactory().createFocus(RecipeIngredientRole.INPUT, VanillaTypes.ITEM_STACK, seed);
		var category = runtime.getRecipeManager().getRecipeCategory(CropRequirementCategory.TYPE);
		List<CropRequirementCategory.Recipe> recipes = runtime.getRecipeManager().createRecipeLookup(CropRequirementCategory.TYPE)
				.limitFocus(List.of(focus)).get().toList();
		runtime.getRecipesGui().showRecipes(category, recipes, List.of(focus));
		return recipes.size() + " recipes";
	}

	static String showSeed(Minecraft mc, String species) {
		if (runtime == null) {
			return "no JEI runtime";
		}
		ItemStack seed = SmokeClient.seedOf(species);
		if (seed.isEmpty()) {
			return "unknown plant";
		}
		var focus = runtime.getJeiHelpers().getFocusFactory().createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, seed);
		runtime.getRecipesGui().show(focus);
		return "shown " + (mc.screen == null ? "nothing" : mc.screen.getClass().getSimpleName());
	}
}
