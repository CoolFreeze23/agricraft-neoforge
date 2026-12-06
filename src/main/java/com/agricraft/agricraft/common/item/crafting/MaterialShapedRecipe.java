package com.agricraft.agricraft.common.item.crafting;

import com.agricraft.agricraft.common.irrigation.Materials;
import com.agricraft.agricraft.common.registry.AgriRecipeSerializers;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

/**
 * A shaped recipe whose result is made of the same planks as its ingredients: planks, or tanks and channels made of
 * planks. All ingredients must be of the same material.
 */
public class MaterialShapedRecipe extends ShapedRecipe {

	public static final MapCodec<MaterialShapedRecipe> CODEC = ShapedRecipe.Serializer.CODEC.xmap(MaterialShapedRecipe::new, recipe -> recipe);
	public static final StreamCodec<RegistryFriendlyByteBuf, MaterialShapedRecipe> STREAM_CODEC = ShapedRecipe.Serializer.STREAM_CODEC.map(MaterialShapedRecipe::new, recipe -> recipe);

	public MaterialShapedRecipe(ShapedRecipe recipe) {
		super(recipe.getGroup(), recipe.category(), recipe.pattern, recipe.getResultItem(null), recipe.showNotification());
	}

	@Override
	public boolean matches(CraftingInput input, Level level) {
		return super.matches(input, level) && material(input) != null;
	}

	@Override
	public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
		ItemStack result = super.assemble(input, registries);
		Block material = material(input);
		return material == null ? result : Materials.set(result, material);
	}

	/** @return the material all ingredients share, or null if they do not share one */
	@Nullable
	private static Block material(CraftingInput input) {
		Block material = null;
		for (int i = 0; i < input.size(); i++) {
			ItemStack stack = input.getItem(i);
			if (stack.isEmpty()) {
				continue;
			}
			Block ingredient = Materials.ofIngredient(stack);
			if (ingredient == null || (material != null && material != ingredient)) {
				return null;
			}
			material = ingredient;
		}
		return material;
	}

	@Override
	public RecipeSerializer<?> getSerializer() {
		return AgriRecipeSerializers.MATERIAL_SHAPED.get();
	}

	public static class Serializer implements RecipeSerializer<MaterialShapedRecipe> {

		@Override
		public MapCodec<MaterialShapedRecipe> codec() {
			return CODEC;
		}

		@Override
		public StreamCodec<RegistryFriendlyByteBuf, MaterialShapedRecipe> streamCodec() {
			return STREAM_CODEC;
		}

	}

}
