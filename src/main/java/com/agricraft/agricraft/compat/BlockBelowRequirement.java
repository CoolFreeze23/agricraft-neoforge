package com.agricraft.agricraft.compat;

import com.agricraft.agricraft.api.codecs.AgriBlockCondition;
import com.agricraft.agricraft.api.plant.AgriPlant;
import com.agricraft.agricraft.api.TagUtils;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.List;
import java.util.Optional;

/**
 * The blocks a plant needs under its soil, for recipe viewers. It follows the "block" growth condition: a condition
 * counts while the plant's strength is below the condition's strength, and its listed states are part of the requirement.
 */
public final class BlockBelowRequirement {

	private BlockBelowRequirement() {
	}

	public static List<BlockState> blocksBelow(AgriPlant plant, int strength) {
		return plant.getGrowthRequirements().blockConditions().stream()
				.filter(condition -> strength < condition.strength())
				.flatMap(condition -> TagUtils.blocks(condition.block()).stream().map(block -> withStates(block, condition)))
				.distinct()
				.toList();
	}

	private static BlockState withStates(Block block, AgriBlockCondition condition) {
		BlockState state = block.defaultBlockState();
		for (String entry : condition.states()) {
			String[] keyValue = entry.split("=", 2);
			Property<?> property = block.getStateDefinition().getProperty(keyValue[0]);
			if (property != null) {
				state = setValue(state, property, keyValue[1]);
			}
		}
		return state;
	}

	private static <T extends Comparable<T>> BlockState setValue(BlockState state, Property<T> property, String value) {
		Optional<T> parsed = property.getValue(value);
		return parsed.map(v -> state.setValue(property, v)).orElse(state);
	}
}
