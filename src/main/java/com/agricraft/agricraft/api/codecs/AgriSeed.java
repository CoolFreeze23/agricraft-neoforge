package com.agricraft.agricraft.api.codecs;

import com.agricraft.agricraft.api.TagUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Objects;

/**
 * An item that is the seed of a plant. {@code components} is optional item data (data components) the item must have
 * to count as this seed.
 */
public record AgriSeed(ExtraCodecs.TagOrElementLocation item, boolean overridePlanting, DataComponentPatch components) {

	public static final Codec<AgriSeed> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			ExtraCodecs.TAG_OR_ELEMENT_ID.fieldOf("item").forGetter(seed -> seed.item),
			Codec.BOOL.fieldOf("override_planting").forGetter(seed -> seed.overridePlanting),
			DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY).forGetter(seed -> seed.components)
	).apply(instance, AgriSeed::new));

	public AgriSeed(ExtraCodecs.TagOrElementLocation item, boolean overridePlanting) {
		this(item, overridePlanting, DataComponentPatch.EMPTY);
	}

	public static Builder builder() {
		return new Builder();
	}

	public boolean isVariant(ItemStack itemStack) {
		List<Item> items = TagUtils.items(this.item());
		if (items.contains(itemStack.getItem())) {
			// every component the seed sets must be on the stack with the same value, every removed one must be absent
			return this.components.entrySet().stream().allMatch(entry -> entry.getValue()
					.map(value -> Objects.equals(itemStack.get(entry.getKey()), value))
					.orElseGet(() -> !itemStack.has(entry.getKey())));
		}
		return false;
	}

	public static class Builder {

		ExtraCodecs.TagOrElementLocation item;
		boolean overridePlanting = true;
		DataComponentPatch components = DataComponentPatch.EMPTY;

		public AgriSeed build() {
			return new AgriSeed(item, overridePlanting, components);
		}

		public Builder item(String location) {
			this.item = new ExtraCodecs.TagOrElementLocation(ResourceLocation.parse(location), false);
			return this;
		}

		public Builder item(String namespace, String path) {
			this.item = new ExtraCodecs.TagOrElementLocation(ResourceLocation.fromNamespaceAndPath(namespace, path), false);
			return this;
		}

		public Builder tag(String location) {
			this.item = new ExtraCodecs.TagOrElementLocation(ResourceLocation.parse(location), true);
			return this;
		}

		public Builder tag(String namespace, String path) {
			this.item = new ExtraCodecs.TagOrElementLocation(ResourceLocation.fromNamespaceAndPath(namespace, path), true);
			return this;
		}

		public Builder components(DataComponentPatch components) {
			this.components = components;
			return this;
		}

		public Builder overridePlanting(boolean overridePlanting) {
			this.overridePlanting = overridePlanting;
			return this;
		}

	}

}
