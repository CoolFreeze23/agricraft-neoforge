package com.agricraft.agricraft.api.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class AgriCraftConfig {

	private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

	public static final ModConfigSpec.BooleanValue REGISTER_PACKS_BY_DEFAULT = BUILDER.push("core")
			.comment("Set to false to prevent AgriCraft from enabling its mod compatibility datapacks / resourcepacks by default")
			.define("register_packs_by_default", true);
	public static final ModConfigSpec.BooleanValue PLANT_OFF_CROP_STICKS = BUILDER
			.comment("Set to false to disable planting of (agricraft) seeds outside crop sticks")
			.define("plant_off_crop_sticks", true);
	public static final ModConfigSpec.BooleanValue CROP_STICKS_COLLIDE = BUILDER
			.comment("Set to false to disable collision boxes on crop sticks")
			.define("crop_sticks_collide", true);
	public static final ModConfigSpec.BooleanValue ONLY_FERTILE_CROPS_SPREAD = BUILDER
			.comment("Set to true to allow only fertile plants to be able to cause, participate in, or contribute to a spreading / mutation action (note that this may cause issues with obtaining some specific plants)")
			.define("only_fertile_crops_spread", false);
	public static final ModConfigSpec.BooleanValue ALLOW_FERTILIZER_MUTATION = BUILDER
			.comment("Set to false if to disable triggering of mutations by using fertilizers on a cross crop.")
			.define("allow_fertilizer_mutation", true);
	public static final ModConfigSpec.BooleanValue CLONE_MUTATIONS = BUILDER
			.comment("Set to true to allow mutations on clone events (spreading from single crop).")
			.define("clone_mutations", false);
	public static final ModConfigSpec.BooleanValue OVERRIDE_VANILLA_FARMING = BUILDER
			.comment("Set to true to override vanilla farming, meaning vanilla seeds will be converted to agricraft seeds on planting.")
			.define("override_vanilla_farming", true);
	public static final ModConfigSpec.BooleanValue CONVERTS_SEED_ONLY_IN_ANALYZER = BUILDER
			.comment("Set to true to convert seeds only in the analyzer. Has no effect if \"Override vanilla farming\" is set to false.")
			.define("converts_seed_only_in_analyzer", false);
	public static final ModConfigSpec.DoubleValue GROWTH_MULTIPLIER = BUILDER
			.comment("Global growth rate multiplier for crops.")
			.defineInRange("growth_multiplier", 1.0, 0.0, 3.0);
	public static final ModConfigSpec.BooleanValue ONLY_MATURE_SEED_DROPS = BUILDER
			.comment("Set this to true to make only mature crops drop seeds (to encourage trowel usage).")
			.define("only_mature_seed_drops", false);
	public static final ModConfigSpec.BooleanValue DISABLE_WEEDS = BUILDER
			.comment("Set to true to completely disable the spawning of weeds")
			.define("disable_weeds", false);
	public static final ModConfigSpec.BooleanValue MATURE_WEEDS_KILL_PLANTS = BUILDER
			.comment("Set to false to disable mature weeds killing plants")
			.define("mature_weeds_kill_plants", true);
	public static final ModConfigSpec.BooleanValue WEEDS_SPREADING = BUILDER
			.comment("Set to false to disable the spreading of weeds")
			.define("weeds_spreading", true);
	public static final ModConfigSpec.BooleanValue WEEDS_DESTROY_CROP_STICKS = BUILDER
			.comment("Set this to true to have weeds destroy the crop sticks when they are broken with weeds (to encourage rake usage).")
			.define("weeds_destroy_crop_sticks", false);
	public static final ModConfigSpec.BooleanValue RAKING_DROPS_ITEMS = BUILDER
			.comment("Set to false if you wish to disable drops from raking weeds.")
			.define("raking_drops_items", true);
//	public static boolean animalAttraction = false;
	public static final ModConfigSpec.IntValue SEED_BAG_CAPACITY = BUILDER
			.comment("The amount of seeds one seed bag can hold.")
			.defineInRange("seed_bag_capacity", 64, 0, 256);
	public static final ModConfigSpec.IntValue SEED_BAG_ENCHANT_COST = BUILDER
			.comment("Enchantment cost in player levels to enchant the seed bag.")
			.defineInRange("seed_bag_enchant_cost", 10, 0, 30);
	public static final ModConfigSpec.BooleanValue ALLOW_GRASS_DROP_RESETS = BUILDER
			.comment("Set to false if AgriCraft loot modifiers are not allowed to reset grass drops (this overrides the \"reset\" property in the loot modifier entries")
			.define("allow_grass_drop_resets", true);


	public static final ModConfigSpec.IntValue GAIN_MIN = BUILDER.pop().push("stats")
			.comment("Minimum allowed value of the Gain stat (setting min and max equal will freeze the stat to that value in crop breeding)")
			.defineInRange("gain_min", 1, 1, 10);
	public static final ModConfigSpec.IntValue GAIN_MAX = BUILDER
			.comment("Maximum allowed value of the Gain stat (setting min and max equal will freeze the stat to that value in crop breeding)")
			.defineInRange("gain_max", 10, 1, 10);
	public static final ModConfigSpec.BooleanValue GAIN_HIDDEN = BUILDER
			.comment("Set to true to hide the Gain stat (hidden stats will not show up in tooltips or seed analysis). Setting min and max equal and hiding a stat effectively disables it, with its behaviour at the defined value for min and max.")
			.define("gain_hidden", false);
	public static final ModConfigSpec.IntValue GROWTH_MIN = BUILDER.pop().push("stats")
			.comment("Minimum allowed value of the Growth stat (setting min and max equal will freeze the stat to that value in crop breeding)")
			.defineInRange("growth_min", 1, 1, 10);
	public static final ModConfigSpec.IntValue GROWTH_MAX = BUILDER
			.comment("Maximum allowed value of the Growth stat (setting min and max equal will freeze the stat to that value in crop breeding)")
			.defineInRange("growth_max", 10, 1, 10);
	public static final ModConfigSpec.BooleanValue GROWTH_HIDDEN = BUILDER
			.comment("Set to true to hide the Growth stat (hidden stats will not show up in tooltips or seed analysis). Setting min and max equal and hiding a stat effectively disables it, with its behaviour at the defined value for min and max.")
			.define("growth_hidden", false);
	public static final ModConfigSpec.IntValue STRENGTH_MIN = BUILDER.pop().push("stats")
			.comment("Minimum allowed value of the Strength stat (setting min and max equal will freeze the stat to that value in crop breeding)")
			.defineInRange("strength_min", 1, 1, 10);
	public static final ModConfigSpec.IntValue STRENGTH_MAX = BUILDER
			.comment("Maximum allowed value of the Strength stat (setting min and max equal will freeze the stat to that value in crop breeding)")
			.defineInRange("strength_max", 10, 1, 10);
	public static final ModConfigSpec.BooleanValue STRENGTH_HIDDEN = BUILDER
			.comment("Set to true to hide the Strength stat (hidden stats will not show up in tooltips or seed analysis). Setting min and max equal and hiding a stat effectively disables it, with its behaviour at the defined value for min and max.")
			.define("strength_hidden", false);
	public static final ModConfigSpec.IntValue RESISTANCE_MIN = BUILDER.pop().push("stats")
			.comment("Minimum allowed value of the Resistance stat (setting min and max equal will freeze the stat to that value in crop breeding)")
			.defineInRange("resistance_min", 1, 1, 10);
	public static final ModConfigSpec.IntValue RESISTANCE_MAX = BUILDER
			.comment("Maximum allowed value of the Resistance stat (setting min and max equal will freeze the stat to that value in crop breeding)")
			.defineInRange("resistance_max", 10, 1, 10);
	public static final ModConfigSpec.BooleanValue RESISTANCE_HIDDEN = BUILDER
			.comment("Set to true to hide the Resistance stat (hidden stats will not show up in tooltips or seed analysis). Setting min and max equal and hiding a stat effectively disables it, with its behaviour at the defined value for min and max.")
			.define("resistance_hidden", false);
	public static final ModConfigSpec.IntValue FERTILITY_MIN = BUILDER.pop().push("stats")
			.comment("Minimum allowed value of the Fertility stat (setting min and max equal will freeze the stat to that value in crop breeding)")
			.defineInRange("fertility_min", 1, 1, 10);
	public static final ModConfigSpec.IntValue FERTILITY_MAX = BUILDER
			.comment("Maximum allowed value of the Fertility stat (setting min and max equal will freeze the stat to that value in crop breeding)")
			.defineInRange("fertility_max", 10, 1, 10);
	public static final ModConfigSpec.BooleanValue FERTILITY_HIDDEN = BUILDER
			.comment("Set to true to hide the Fertility stat (hidden stats will not show up in tooltips or seed analysis). Setting min and max equal and hiding a stat effectively disables it, with its behaviour at the defined value for min and max.")
			.define("fertility_hidden", false);
	public static final ModConfigSpec.IntValue MUTATIVITY_MIN = BUILDER.pop().push("stats")
			.comment("Minimum allowed value of the Mutativity stat (setting min and max equal will freeze the stat to that value in crop breeding)")
			.defineInRange("mutativity_min", 1, 1, 10);
	public static final ModConfigSpec.IntValue MUTATIVITY_MAX = BUILDER
			.comment("Maximum allowed value of the Mutativity stat (setting min and max equal will freeze the stat to that value in crop breeding)")
			.defineInRange("mutativity_max", 10, 1, 10);
	public static final ModConfigSpec.BooleanValue MUTATIVITY_HIDDEN = BUILDER
			.comment("Set to true to hide the Mutativity stat (hidden stats will not show up in tooltips or seed analysis). Setting min and max equal and hiding a stat effectively disables it, with its behaviour at the defined value for min and max.")
			.define("mutativity_hidden", false);

	public static final ModConfigSpec.BooleanValue ENABLE_BOTANIA = BUILDER.pop().push("compat")
			.comment("Set to false to disable Botania compatibility (mana growth condition, Horn of the Wild harvesting)")
			.define("enable_botania", true);
	public static final ModConfigSpec.BooleanValue ENABLE_PNEUMATICCRAFT = BUILDER
			.comment("Set to false to disable harvesting AgriCraft crops with PneumaticCraft: Repressurized drones")
			.define("enable_pneumaticcraft", true);
	public static final ModConfigSpec.BooleanValue ENABLE_INDUSTRIAL_FOREGOING = BUILDER
			.comment("Set to false to disable harvesting AgriCraft crops with the Industrial Foregoing plant gatherer")
			.define("enable_industrial_foregoing", true);
	public static final ModConfigSpec.BooleanValue ENABLE_CREATE = BUILDER
			.comment("Set to false to disable harvesting AgriCraft crops with Create mechanical harvesters")
			.define("enable_create", true);

	public static final ModConfigSpec.IntValue TANK_CAPACITY = BUILDER.pop().push("irrigation")
			.comment("The capacity (in mB) of one irrigation tank block")
			.defineInRange("tank_capacity", 8000, 1000, 40000);
	public static final ModConfigSpec.IntValue CHANNEL_CAPACITY = BUILDER
			.comment("The capacity (in mB) of one irrigation channel block")
			.defineInRange("channel_capacity", 500, 50, 2000);
	public static final ModConfigSpec.IntValue RAIN_FILL_RATE = BUILDER
			.comment("The rate (in mB per tick) at which each top block of a tank collects water while it rains on it (0 disables filling from rainfall)")
			.defineInRange("rain_fill_rate", 5, 0, 50);
	public static final ModConfigSpec.BooleanValue TANK_SPAWNS_WATER = BUILDER
			.comment("Set to false to stop a broken tank block from leaving a water block behind when it was at least half full")
			.define("tank_spawns_water_block", true);
	public static final ModConfigSpec.IntValue SPRINKLE_INTERVAL = BUILDER
			.comment("The minimum number of ticks between successive passes of a sprinkler over its area")
			.defineInRange("sprinkle_interval", 40, 1, 1200);
	public static final ModConfigSpec.DoubleValue SPRINKLE_GROWTH_CHANCE = BUILDER
			.comment("On every pass, each plant in a sprinkler's range has this chance to get a growth tick")
			.defineInRange("sprinkle_growth_chance", 0.2, 0.0, 1.0);
	public static final ModConfigSpec.IntValue SPRINKLER_WATER_USAGE = BUILDER
			.comment("The water a sprinkler uses (in mB per second). A sprinkler pauses when it does not get enough water.")
			.defineInRange("sprinkler_water_usage", 10, 0, 1000);

	public static final ModConfigSpec.BooleanValue GRATES_CLIMBABLE = BUILDER.pop().push("decoration")
			.comment("Set to false to stop entities from climbing upright grates")
			.define("grates_climbable", true);

	public static final ModConfigSpec.IntValue GREENHOUSE_SPAWN_WEIGHT = BUILDER.pop().push("world")
			.comment("The weight of greenhouses among village houses (0 disables greenhouses in villages)")
			.defineInRange("greenhouse_spawn_weight", 10, 0, 1000);

	/** Reads a boolean config value, falling back to the default before the config file is loaded. */
	public static boolean get(ModConfigSpec.BooleanValue value) {
		return SPEC.isLoaded() ? value.get() : value.getDefault();
	}

	/** Reads an integer config value, falling back to the default before the config file is loaded. */
	public static int get(ModConfigSpec.IntValue value) {
		return SPEC.isLoaded() ? value.get() : value.getDefault();
	}

	/** Reads a decimal config value, falling back to the default before the config file is loaded. */
	public static double get(ModConfigSpec.DoubleValue value) {
		return SPEC.isLoaded() ? value.get() : value.getDefault();
	}

	public static final ModConfigSpec SPEC = BUILDER.pop().build();

}
