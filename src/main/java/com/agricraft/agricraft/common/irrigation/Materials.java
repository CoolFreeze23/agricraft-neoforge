package com.agricraft.agricraft.common.irrigation;

import com.agricraft.agricraft.common.registry.AgriDataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;

/**
 * Tanks, channels and grates are made of planks, and look like the planks they are made of. The planks block is their
 * material: it is kept in the {@link AgriDataComponents#MATERIAL} component of the item and in the block entity.
 */
public final class Materials {

	public static final Block DEFAULT = Blocks.OAK_PLANKS;
	private static final String TAG = "material";

	private Materials() {
	}

	public static Block get(ItemStack stack) {
		return stack.getOrDefault(AgriDataComponents.MATERIAL.get(), DEFAULT);
	}

	/** @return a stack of the given item made of the given material; oak items carry no component, so all oak items stack */
	public static ItemStack stack(ItemLike item, Block material) {
		return set(new ItemStack(item), material);
	}

	public static ItemStack set(ItemStack stack, Block material) {
		if (material == DEFAULT) {
			stack.remove(AgriDataComponents.MATERIAL.get());
		} else {
			stack.set(AgriDataComponents.MATERIAL.get(), material);
		}
		return stack;
	}

	/**
	 * @return the material an ingredient brings to a recipe: the planks themselves, or the material of a tank or
	 * channel, or null for anything else
	 */
	@Nullable
	public static Block ofIngredient(ItemStack stack) {
		if (stack.isEmpty()) {
			return null;
		}
		Block material = stack.get(AgriDataComponents.MATERIAL.get());
		if (material != null) {
			return material;
		}
		if (stack.getItem() instanceof MaterialItem) {
			return DEFAULT;
		}
		if (stack.is(ItemTags.PLANKS) && stack.getItem() instanceof BlockItem blockItem) {
			return blockItem.getBlock();
		}
		return null;
	}

	public static void save(CompoundTag tag, Block material) {
		tag.putString(TAG, BuiltInRegistries.BLOCK.getKey(material).toString());
	}

	public static Block load(CompoundTag tag) {
		if (!tag.contains(TAG)) {
			return DEFAULT;
		}
		ResourceLocation id = ResourceLocation.tryParse(tag.getString(TAG));
		if (id == null) {
			return DEFAULT;
		}
		return BuiltInRegistries.BLOCK.getOptional(id).filter(block -> block != Blocks.AIR).orElse(DEFAULT);
	}

	/** Marks the items whose blocks take a material. */
	public interface MaterialItem {
	}

}
