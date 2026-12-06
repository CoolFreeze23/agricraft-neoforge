package com.agricraft.agricraft.api.codecs;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * An item a plant or weed drops. {@code components} is optional item data (data components) given to the dropped item.
 */
public record AgriProduct(ExtraCodecs.TagOrElementLocation item, DataComponentPatch components, int min, int max, double chance,
                          boolean required) {

	public static final Codec<AgriProduct> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			ExtraCodecs.TAG_OR_ELEMENT_ID.fieldOf("item").forGetter(product -> product.item),
			DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY).forGetter(product -> product.components),
			Codec.INT.fieldOf("min").forGetter(product -> product.min),
			Codec.INT.fieldOf("max").forGetter(product -> product.max),
			Codec.DOUBLE.fieldOf("chance").forGetter(product -> product.chance),
			Codec.BOOL.fieldOf("required").forGetter(product -> product.required)
	).apply(instance, AgriProduct::new));

	public AgriProduct(ExtraCodecs.TagOrElementLocation item, int min, int max, double chance, boolean required) {
		this(item, DataComponentPatch.EMPTY, min, max, chance, required);
	}

	/**
	 * @return a stack of the given item (one of this product's items) with this product's item data
	 */
	public ItemStack createStack(Item item, int count) {
		ItemStack stack = new ItemStack(item, count);
		if (!this.components.isEmpty()) {
			stack.applyComponents(this.components);
		}
		return stack;
	}

	public boolean shouldDrop(RandomSource random) {
		return this.chance > random.nextDouble();
	}

	public static Builder builder() {
		return new Builder();
	}

	public int getAmount(RandomSource random) {
		return random.nextIntBetweenInclusive(this.min, this.max);
	}

	public static class Builder {
		ExtraCodecs.TagOrElementLocation item = new ExtraCodecs.TagOrElementLocation(ResourceLocation.withDefaultNamespace("air"), false);
		DataComponentPatch components = DataComponentPatch.EMPTY;
		int min = 1;
		int max = 3;
		double chance = 0.95;
		boolean required = true;

		public AgriProduct build() {
			return new AgriProduct(item, components, min, max, chance, required);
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
		public Builder count(int min, int max, double chance) {
			this.min = min;
			this.max = max;
			this.chance = chance;
			return this;
		}
		public Builder required(boolean required) {
			this.required = required;
			return this;
		}

	}
}
