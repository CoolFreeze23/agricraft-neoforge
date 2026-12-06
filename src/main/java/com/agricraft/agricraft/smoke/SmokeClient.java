package com.agricraft.agricraft.smoke;

import com.agricraft.agricraft.api.AgriApi;
import com.agricraft.agricraft.api.LangUtils;
import com.agricraft.agricraft.api.crop.AgriCrop;
import com.agricraft.agricraft.api.crop.AgriGrowthStage;
import com.agricraft.agricraft.api.genetic.AgriGenome;
import com.agricraft.agricraft.api.plant.AgriPlant;
import com.agricraft.agricraft.api.plant.AgriWeed;
import com.agricraft.agricraft.client.gui.JournalScreen;
import com.agricraft.agricraft.common.block.CropBlock;
import com.agricraft.agricraft.common.block.CropState;
import com.agricraft.agricraft.common.block.CropStickVariant;
import com.agricraft.agricraft.common.item.AgriSeedItem;
import com.agricraft.agricraft.common.item.JournalItem;
import com.agricraft.agricraft.common.registry.AgriBlocks;
import com.agricraft.agricraft.common.registry.AgriItems;
import com.mojang.logging.LogUtils;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Dev-only client check that drives itself in a hidden window (tools/smoke.sh). It is not in the release jar.
 * <p>
 * It creates a flat creative world, checks that every AgriCraft item, block state, plant stage, seed and weed has a model
 * and a name, then plays a script. A script line is a server command, or one of:
 * wait N, shot NAME, hud on|off, view 0|1|2, report TEXT, tooltip on|off, closegui, inventory, screen pause|none,
 * hold SPECIES [SLOT] [STAT], select SLOT,
 * plant X Y Z SPECIES STAGE|max [bare] [iron|obsidian] [soil=BLOCK], weed X Y Z STAGE, useon X Y Z [sneak], clientuse X Y Z,
 * jeireq SPECIES, emireq SPECIES,
 * journal SPECIES..., journalpage N, jei produce|mutation|clipping|requirement, jeiseed SPECIES, emi SPECIES.
 */
@Mod(value = AgriApi.MOD_ID, dist = Dist.CLIENT)
public class SmokeClient {
	private static final Logger LOGGER = LogUtils.getLogger();
	private static final String WORLD = "smoke";

	private final Deque<String> script = new ArrayDeque<>();
	private final List<String> report = new ArrayList<>();
	private Path dir;
	private int state;
	private int wait = 40;
	private boolean tooltip;

	public SmokeClient() {
		if (Boolean.getBoolean("agricraft.smoke")) {
			NeoForge.EVENT_BUS.addListener(this::onTick);
			NeoForge.EVENT_BUS.addListener(this::onRenderGui);
		}
	}

	private void onRenderGui(RenderGuiEvent.Post event) {
		Minecraft mc = Minecraft.getInstance();
		if (tooltip && mc.player != null && mc.screen == null) {
			event.getGuiGraphics().renderTooltip(mc.font, mc.player.getMainHandItem(), 40, 40);
		}
	}

	private void onTick(ClientTickEvent.Post event) {
		Minecraft mc = Minecraft.getInstance();
		try {
			tick(mc);
		} catch (Exception e) {
			LOGGER.error("SMOKE: failed", e);
			report.add("EXCEPTION " + e);
			finish(mc);
		}
	}

	private void tick(Minecraft mc) throws IOException {
		if (--wait > 0) {
			return;
		}
		switch (state) {
			case 0 -> {
				if (!(mc.screen instanceof TitleScreen)) {
					wait = 20;
					return;
				}
				dir = mc.gameDirectory.toPath().resolve("smoke-out");
				Files.createDirectories(dir);
				mc.options.pauseOnLostFocus = false;
				checkRegistryModels(mc);
				Path file = Path.of(System.getProperty("agricraft.smoke.script", "smoke-script.txt"));
				if (Files.exists(file)) {
					script.addAll(Files.readAllLines(file));
				}
				createWorld(mc);
				state = 1;
				wait = 40;
			}
			case 1 -> {
				if (mc.level == null || mc.player == null || mc.getSingleplayerServer() == null) {
					wait = 20;
					return;
				}
				mc.options.pauseOnLostFocus = false;
				checkPlantModels(mc);
				checkSeedTab(mc);
				state = 2;
				wait = 60;
			}
			case 2 -> {
				String line = null;
				while (!script.isEmpty() && (line == null || line.isBlank() || line.startsWith("#"))) {
					line = script.poll();
				}
				if (line == null || line.isBlank() || line.startsWith("#")) {
					finish(mc);
					return;
				}
				run(mc, line.strip());
			}
			default -> {
			}
		}
	}

	/** Runs code as the player on the integrated server. */
	private void onServer(Minecraft mc, Consumer<ServerPlayer> action) {
		var server = mc.getSingleplayerServer();
		UUID uuid = mc.player.getUUID();
		server.execute(() -> {
			try {
				action.accept(server.getPlayerList().getPlayer(uuid));
			} catch (Exception e) {
				LOGGER.error("SMOKE: server action failed", e);
				report.add("EXCEPTION on server " + e);
			}
		});
	}

	private static BlockPos pos(String[] args, int from) {
		return new BlockPos(Integer.parseInt(args[from]), Integer.parseInt(args[from + 1]), Integer.parseInt(args[from + 2]));
	}

	private void run(Minecraft mc, String line) {
		String[] parts = line.split(" ", 2);
		String[] args = parts.length > 1 ? parts[1].split(" ") : new String[0];
		switch (parts[0]) {
			case "wait" -> wait = Integer.parseInt(args[0]);
			case "shot" -> {
				Screenshot.grab(dir.toFile(), args[0] + ".png", mc.getMainRenderTarget(), m -> {
				});
				wait = 5;
			}
			case "hud" -> mc.options.hideGui = !args[0].equals("on");
			case "view" -> mc.options.setCameraType(CameraType.values()[Integer.parseInt(args[0])]);
			case "report" -> report.add(parts[1]);
			case "tooltip" -> tooltip = args[0].equals("on");
			case "closegui" -> {
				if (mc.player.containerMenu != mc.player.inventoryMenu) {
					mc.player.closeContainer();
				} else {
					mc.setScreen(null);
				}
			}
			case "inventory" -> mc.setScreen(new InventoryScreen(mc.player));
			case "screen" -> mc.setScreen(args[0].equals("pause") ? new PauseScreen(true) : null);
			case "plant" -> {
				// plant X Y Z SPECIES STAGE|max [bare] [iron|obsidian]: farmland, a crop and a plant at that growth stage
				BlockPos pos = pos(args, 0);
				String species = args[3];
				String stageArg = args[4];
				boolean bare = List.of(args).contains("bare");
				Block soilBlock = List.of(args).stream().filter(a -> a.startsWith("soil=")).findFirst()
						.map(a -> BuiltInRegistries.BLOCK.get(ResourceLocation.parse(a.substring(5)))).orElse(Blocks.FARMLAND);
				CropStickVariant variant = List.of(args).contains("iron") ? CropStickVariant.IRON
						: List.of(args).contains("obsidian") ? CropStickVariant.OBSIDIAN : CropStickVariant.WOODEN;
				onServer(mc, player -> {
					ServerLevel level = player.serverLevel();
					BlockState soilState = soilBlock.defaultBlockState();
					if (soilBlock == Blocks.FARMLAND) {
						soilState = soilState.setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE);
					}
					level.setBlockAndUpdate(pos.below(), soilState);
					level.setBlockAndUpdate(pos, AgriBlocks.CROP.get().defaultBlockState()
							.setValue(CropBlock.CROP_STATE, bare ? CropState.PLANT : CropState.SINGLE_STICKS)
							.setValue(CropBlock.STICK_VARIANT, variant));
					AgriCrop crop = AgriApi.get().getCrop(level, pos).orElseThrow();
					crop.plantGenome(new AgriGenome.Builder(species).randomStats(s -> Math.max(s.getMin(), Math.min(s.getMax(), 5))).build());
					if (!crop.hasPlant()) {
						report.add("PLANT FAILED " + species + " at " + pos.toShortString());
						return;
					}
					int total = crop.getPlant().getInitialGrowthStage().total();
					int index = stageArg.equals("max") ? total - 1 : Math.min(Integer.parseInt(stageArg), total - 1);
					crop.setGrowthStage(new AgriGrowthStage(index, total));
				});
				wait = 2;
			}
			case "weed" -> {
				// weed X Y Z STAGE: empty crop sticks with weeds at that stage
				BlockPos pos = pos(args, 0);
				int stage = Integer.parseInt(args[3]);
				onServer(mc, player -> {
					ServerLevel level = player.serverLevel();
					level.setBlockAndUpdate(pos.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE));
					level.setBlockAndUpdate(pos, AgriBlocks.CROP.get().defaultBlockState().setValue(CropBlock.CROP_STATE, CropState.SINGLE_STICKS));
					AgriCrop crop = AgriApi.get().getCrop(level, pos).orElseThrow();
					crop.setWeed(ResourceKey.create(AgriWeed.REGISTRY_KEY, ResourceLocation.fromNamespaceAndPath(AgriApi.MOD_ID, "weed")));
					AgriWeed weed = crop.getWeed();
					if (weed == null) {
						report.add("WEED FAILED at " + pos.toShortString());
						return;
					}
					int total = weed.getInitialGrowthStage().total();
					crop.setWeedGrowthStage(new AgriGrowthStage(Math.min(stage, total - 1), total));
				});
				wait = 2;
			}
			case "hold" -> {
				// hold SPECIES [SLOT] [STAT]: a seed of that plant in a hotbar slot (default: the selected one), stats at STAT
				String species = args[0];
				int slot = args.length > 1 ? Integer.parseInt(args[1]) : -1;
				int stat = args.length > 2 ? Integer.parseInt(args[2]) : 5;
				onServer(mc, player -> {
					ItemStack seed = AgriSeedItem.toStack(new AgriGenome.Builder(species).randomStats(s -> Math.max(s.getMin(), Math.min(s.getMax(), stat))).build());
					player.getInventory().setItem(slot < 0 ? player.getInventory().selected : slot, seed);
				});
				wait = 2;
			}
			case "select" -> mc.player.getInventory().selected = Integer.parseInt(args[0]);
			case "blockdata" -> {
				// blockdata X Y Z: the server's block state and block entity data at a position, into the report
				BlockPos pos = pos(args, 0);
				onServer(mc, player -> {
					var level = player.serverLevel();
					var blockEntity = level.getBlockEntity(pos);
					report.add("blockdata " + parts[1] + " -> " + level.getBlockState(pos)
							+ (blockEntity == null ? "" : " " + blockEntity.saveWithoutMetadata(level.registryAccess())));
				});
				wait = 2;
			}
			case "clientuse" -> {
				// clientuse X Y Z: a right click on the top of a block through the client's own game mode, as a real click goes
				BlockPos pos = pos(args, 0);
				var hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false);
				var result = mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit);
				report.add("clientuse " + parts[1] + " -> " + result);
				wait = 5;
			}
			case "jeireq" -> {
				report.add(ModList.get().isLoaded("jei") ? "jeireq " + args[0] + " -> " + SmokeJeiPlugin.showRequirement(args[0]) : "jei not loaded");
				wait = 10;
			}
			case "emireq" -> {
				report.add(ModList.get().isLoaded("emi") ? "emireq " + args[0] + " -> " + SmokeEmi.showRequirement(args[0]) : "emi not loaded");
				wait = 10;
			}
			case "useon" -> {
				// the player uses the held item on the top of a block, as a client click would (sneak: while sneaking)
				BlockPos pos = pos(args, 0);
				boolean sneak = args.length > 3 && args[3].equals("sneak");
				onServer(mc, player -> {
					player.setShiftKeyDown(sneak);
					var hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false);
					var result = player.gameMode.useItemOn(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
					player.setShiftKeyDown(false);
					report.add("useon " + parts[1] + " -> " + result);
				});
				wait = 5;
			}
			case "journal" -> {
				// opens the journal screen for a journal that has researched the given plants
				ItemStack journal = new ItemStack(AgriItems.JOURNAL.get());
				for (String species : args) {
					JournalItem.researchPlant(journal, ResourceLocation.parse(species));
				}
				mc.setScreen(new JournalScreen(JournalItem.getJournalData(journal)));
				wait = 5;
			}
			case "journalpage" -> {
				try {
					Method next = JournalScreen.class.getDeclaredMethod("nextPage");
					next.setAccessible(true);
					for (int i = 0; i < Integer.parseInt(args[0]); i++) {
						next.invoke(mc.screen);
					}
				} catch (ReflectiveOperationException e) {
					report.add("EXCEPTION journalpage " + e);
				}
				wait = 5;
			}
			case "jei" -> {
				if (!ModList.get().isLoaded("jei")) {
					report.add("jei not loaded");
					return;
				}
				report.add("jei " + args[0] + " -> " + SmokeJeiPlugin.showCategory(args[0]));
				wait = 10;
			}
			case "emi" -> {
				// emi SPECIES: EMI's seed stacks and the recipes it finds for one seed
				report.add(ModList.get().isLoaded("emi") ? "emi " + SmokeEmi.check(args[0]) : "emi not loaded");
				wait = 2;
			}
			case "jeiseed" -> {
				if (!ModList.get().isLoaded("jei")) {
					report.add("jei not loaded");
					return;
				}
				report.add("jeiseed " + args[0] + " -> " + SmokeJeiPlugin.showSeed(mc, args[0]));
				wait = 10;
			}
			default -> {
				String command = line.startsWith("/") ? line.substring(1) : line;
				onServer(mc, player -> player.server.getCommands().performPrefixedCommand(
						player.createCommandSourceStack().withPermission(4).withSuppressedOutput(), command));
				wait = 2;
			}
		}
	}

	private void createWorld(Minecraft mc) {
		GameRules rules = new GameRules();
		rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
		rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
		rules.getRule(GameRules.RULE_RANDOMTICKING).set(0, null);
		var settings = new LevelSettings(WORLD, GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT);
		var options = new WorldOptions(12345L, false, false);
		Function<net.minecraft.core.RegistryAccess, net.minecraft.world.level.levelgen.WorldDimensions> dimensions =
				registries -> registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions();
		mc.createWorldOpenFlows().createFreshLevel(WORLD, settings, options, dimensions, mc.screen);
	}

	/** AgriCraft's own items and block states: a model and a name each. */
	private void checkRegistryModels(Minecraft mc) {
		BakedModel missing = mc.getModelManager().getMissingModel();
		int items = 0;
		int states = 0;
		for (var entry : BuiltInRegistries.ITEM.entrySet()) {
			if (!entry.getKey().location().getNamespace().equals(AgriApi.MOD_ID)) {
				continue;
			}
			items++;
			ItemStack stack = new ItemStack(entry.getValue());
			// the seed draws itself through its item renderer, which the plant check below covers
			if (entry.getValue() != AgriItems.SEED.get() && mc.getItemRenderer().getModel(stack, null, null, 0) == missing) {
				report.add("MISSING ITEM MODEL " + entry.getKey().location());
			}
			// the seed names itself after its plant (checked per plant below)
			if (entry.getValue() != AgriItems.SEED.get() && !I18n.exists(stack.getDescriptionId())) {
				report.add("MISSING ITEM NAME " + entry.getKey().location() + " " + stack.getDescriptionId());
			}
		}
		for (var entry : BuiltInRegistries.BLOCK.entrySet()) {
			if (!entry.getKey().location().getNamespace().equals(AgriApi.MOD_ID)) {
				continue;
			}
			Block block = entry.getValue();
			for (BlockState blockState : block.getStateDefinition().getPossibleStates()) {
				states++;
				if (blockState.getRenderShape() == RenderShape.MODEL && mc.getBlockRenderer().getBlockModel(blockState) == missing) {
					report.add("MISSING BLOCK MODEL " + blockState);
				}
			}
		}
		for (String sticks : List.of("wooden", "iron", "obsidian")) {
			for (String shape : List.of("crop_sticks", "cross_crop_sticks")) {
				if (standalone(mc, ResourceLocation.fromNamespaceAndPath(AgriApi.MOD_ID, "block/" + sticks + "_" + shape)) == missing) {
					report.add("MISSING STICK MODEL " + sticks + "_" + shape);
				}
			}
		}
		if (standalone(mc, ResourceLocation.fromNamespaceAndPath(AgriApi.MOD_ID, "block/channel/valve_wheel")) == missing) {
			report.add("MISSING VALVE WHEEL MODEL");
		}
		report.add("checked " + items + " items and " + states + " block states");
	}

	private static BakedModel standalone(Minecraft mc, ResourceLocation id) {
		return mc.getModelManager().getModel(ModelResourceLocation.standalone(id));
	}

	private static boolean hasName(Component component) {
		return !(component.getContents() instanceof TranslatableContents translatable) || I18n.exists(translatable.getKey());
	}

	/** Every loaded plant: a crop model for each growth stage, a seed model, a plant name and a seed name; and the weeds. */
	private void checkPlantModels(Minecraft mc) {
		BakedModel missing = mc.getModelManager().getMissingModel();
		Map<String, int[]> perNamespace = new TreeMap<>();
		List<String> problems = new ArrayList<>();
		AgriApi.get().getPlantRegistry(mc.level.registryAccess()).ifPresent(registry -> {
			for (var entry : registry.entrySet()) {
				ResourceLocation id = entry.getKey().location();
				AgriPlant plant = entry.getValue();
				int[] counts = perNamespace.computeIfAbsent(id.getNamespace(), k -> new int[4]);
				counts[0]++;
				int total = plant.getInitialGrowthStage().total();
				for (int stage = 0; stage < total; stage++) {
					if (standalone(mc, ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "crop/" + id.getPath() + "_stage" + stage)) == missing) {
						counts[1]++;
						problems.add("MISSING CROP MODEL " + id + " stage " + stage + "/" + total);
					}
				}
				if (standalone(mc, ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "seed/" + id.getPath())) == missing) {
					counts[2]++;
					problems.add("MISSING SEED MODEL " + id);
				}
				if (!hasName(LangUtils.plantName(id.toString())) || !hasName(LangUtils.seedName(id.toString()))) {
					counts[3]++;
					problems.add("MISSING PLANT OR SEED NAME " + id);
				}
			}
		});
		perNamespace.forEach((ns, c) -> report.add("plants " + ns + ": " + c[0] + " (missing: " + c[1] + " crop stage models, " + c[2] + " seed models, " + c[3] + " names)"));
		report.addAll(problems);
		AgriApi.get().getWeedRegistry(mc.level.registryAccess()).ifPresent(registry -> {
			for (var entry : registry.entrySet()) {
				ResourceLocation id = entry.getKey().location();
				int total = entry.getValue().getInitialGrowthStage().total();
				for (int stage = 0; stage < total; stage++) {
					if (standalone(mc, ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "weed/" + id.getPath() + "_stage" + stage)) == missing) {
						report.add("MISSING WEED MODEL " + id + " stage " + stage);
					}
				}
				report.add("weed " + id + ": " + total + " stages checked");
			}
		});
	}

	/** The seed creative tab (which JEI and EMI list from): one seed per plant, each with its own species. */
	private void checkSeedTab(Minecraft mc) {
		net.minecraft.world.item.CreativeModeTabs.tryRebuildTabContents(mc.player.connection.enabledFeatures(), true, mc.level.registryAccess());
		var tab = com.agricraft.agricraft.common.registry.AgriTabs.SEED_TAB.get();
		Map<String, Integer> species = new TreeMap<>();
		for (ItemStack stack : tab.getDisplayItems()) {
			species.merge(AgriSeedItem.getSpecies(stack), 1, Integer::sum);
		}
		report.add("seed tab: " + tab.getDisplayItems().size() + " seeds, " + species.size() + " species"
				+ (species.size() < 5 ? " " + species : ", e.g. " + species.keySet().stream().limit(3).toList()));
	}

	private void finish(Minecraft mc) {
		state = 3;
		try {
			Files.write(dir.resolve("report.txt"), report);
		} catch (IOException e) {
			LOGGER.error("SMOKE: report", e);
		}
		LOGGER.info("SMOKE: finished, {} report lines", report.size());
		mc.stop();
	}

	static ItemStack seedOf(String species) {
		return AgriApi.get().getPlant(ResourceLocation.parse(species)).map(AgriSeedItem::toStack).orElse(ItemStack.EMPTY);
	}
}
