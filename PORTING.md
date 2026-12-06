# AgriCraft for NeoForge 1.21.1: changes on this branch

Branch `neoforge-1.21.1` starts from the upstream `1.21` branch with the "Create harvester" pull request
([AgriCraft#1710](https://github.com/AgriCraft/AgriCraft/pull/1710): NeoForge 21.1.255, NeoGradle 7.0.192, version 4.0.7-alpha) and adds the following.

## Compatibility

- **PneumaticCraft: Repressurized** drones harvest and replant AgriCraft crops (harvest handler `agricraft:crop`).
- **Industrial Foregoing** Plant Gatherers harvest AgriCraft crops (plant recollectable `agricraft:crop`).
- **Create** harvesters harvest through the same code path as a hand harvest, so plant callbacks and the
  after-harvest growth stage apply.
- Each integration can be turned off in the `compat` section of the common config
  (`enable_pneumaticcraft`, `enable_industrial_foregoing`, `enable_create`).
- **Botania** is not included. There is no Botania release for 1.21.1, and its development API has changed since the
  1.20 integration was written. The `enable_botania` option exists but does nothing yet.

## Data fixes

- Croptopia turnips dropped chile peppers, and Croptopia's vanilla seed entry pointed at a missing item. Both are fixed.
- Farming for Blockheads market recipes only load when that mod is installed. Before, a server without it logged about
  a hundred recipe errors.
- Bone meal does not grow Mystical Agriculture crops. They are listed in the new plant tag
  `#agricraft:bone_meal_neutral`, which the bone meal fertilizer checks.
- Plants write `clip_products` and still read the old `clipProducts` field, so older datapacks keep working.
- `tools/check_data.py` checks that every plant and mutation refers to items and plants that exist
  (last run: 355 plants, 215 mutations, 0 errors).

## Robustness

- A crop whose plant is no longer loaded (a datapack or mod was removed) no longer crashes the game. It stays an
  empty crop.
- Unknown seeds are not planted and not used up, whether placed by hand, from a seed bag or with a trowel.
- Clippers, trowels and seed bags handle crops without a plant.
- A lavalogged plant leaves lava behind when it is removed.
- The seed analyzer records the right species in the journal when the inserted seed was the last one in the stack.
  Before, it recorded `agricraft:unknown`.

## Recipe viewers

- EMI tells seeds apart by species. Before, looking up any seed in EMI listed the recipes of every plant (575 of them).
- The growth requirement page in JEI and EMI shows the block a plant needs under its soil (for example redstone ore
  for Redstodendron), with its required block states, and names it on hover.

## Fixes from open upstream pull requests

- [AgriCraft#1709](https://github.com/AgriCraft/AgriCraft/pull/1709): bone meal on a fungus crop no longer crashes the client.
- [AgriCraft#1707](https://github.com/AgriCraft/AgriCraft/pull/1707): the block-below requirement in JEI and EMI (above).
- [AgriCraft#1592](https://github.com/AgriCraft/AgriCraft/pull/1592): Pam's chia mutation parent. The `1.21` branch already had this fix.

## Fixes from the 1.20.1 branch

Upstream's `1.20.1` branch kept getting fixes after the `1.21` branch was last synced with it (up to 1.20.1-4.0.6).
Everything that applies to NeoForge 1.21.1 is here. The rest is Fabric-only, Botania (no 1.21.1 release) or already
on `1.21` (particles, crop shapes, clipper and pamhc2crops mutation fixes).

- The seed analyzer keeps the whole stack when vanilla seeds are put in. Before, a stack of vanilla seeds turned into
  a single AgriCraft seed. Shift-clicking vanilla seeds from the inventory moves them into the analyzer.
- Bamboo, cactus, sugar cane, torchflower seeds, warped fungus, kelp, seagrass and sea pickles are placed the vanilla
  way again (their seed has `"override_planting": false`). They can still be planted on crop sticks and analyzed.
  Before, a cactus or sugar cane placed on sand became an AgriCraft crop. Kelp, seagrass, sea pickles and sweet
  berries have seed items again.
- Melon plants drop melon slices, not whole melons.
- Osmonium needs osmium ore (`c:ores/osmium`). The tag was misspelled, so its block-below requirement could never be met.
- Jaslumine uses `c:ores/aluminum` and `c:nuggets/aluminum`, which also include the `aluminium` tags.
- Sneaking with bone meal does nothing on a crop. Bone meal goes through the crop's fertilizer with a normal right
  click.
- Plant products and seeds can carry item data again, as a `components` field (data components, the 1.21
  replacement for the old `nbt` field). A product's items get that data; a seed item must have it to count.
- `/agricraft_dump complexities` lists each plant's mutation complexity.

## Irrigation from AgriCraft 3

AgriCraft 4 left out the irrigation system of AgriCraft 3 (Minecraft 1.16.5). This branch ports it:

- **Irrigation tanks** hold 8000 mB of water per block. Tanks of the same wood that fill a box join into one tank, of
  up to 4096 blocks. Breaking a block splits the tank again, and every part keeps the water up to the same height.
  - Buckets and other fluid containers fill and empty tanks, and so do other mods' pipes: the tank is a fluid handler
    for water.
  - Rain fills the top layer at 5 mB per tick (`rain_fill_rate`).
  - A ladder can be put on a tank.
  - A broken tank that was at least half full leaves a water source (`tank_spawns_water_block`), except in the Nether.
- **Irrigation channels** and **hollow channels** carry water between tanks, channels and sprinklers. Water flows
  towards the lower water surface.
- **Valves** go on channels. In a channel they are turned by hand; in a hollow channel a redstone signal closes them.
- **Sprinklers** hang under a channel and use 10 mB of water a second (`sprinkler_water_usage`). They water a 7x7 area
  up to 5 blocks down: farmland is kept wet, and plants get extra growth ticks (`sprinkle_growth_chance`, 20%).
- **Grates** are decorative. A standing grate can be climbed (`grates_climbable`). Vines go on either side and come off
  with clippers.
- In the Nether, the water in tanks and channels evaporates.
- Tanks, channels and grates are made from any planks and keep the wood they were made from (item data
  `agricraft:material`; oak items carry none, so they stack with plain ones). The recipes are AgriCraft 3's. The
  creative tab lists them in every vanilla wood.
- **Village greenhouses**: villages of all five types can build AgriCraft 3's greenhouse (`greenhouse_spawn_weight`,
  10; 0 turns them off).
- The magnifying glass and Jade show the water in tanks and channels, a channel's valve, and whether a sprinkler runs.
- Axes are the tool for all of these blocks, and the recipes unlock in the recipe book.

The options are in the `irrigation`, `decoration` and `world` sections of the common config.

Not ported:

- AgriCraft 3's own fluid for the water inside tanks. You cannot swim in a tank.
- The greenhouse multiblock (glass greenhouses that help crops grow). AgriCraft 3 never finished it.
- Seed storage. It only exists in AgriCraft 2 (Minecraft 1.12.2); AgriCraft 3 has a placeholder.

## Translations

- **Brazilian Portuguese** (`pt_br`): every text of the mod, plus the seed names and descriptions of the Biomes O'
  Plenty and Farmer's Delight crop packs (`src/main/resources/resourcepacks/<mod>/assets/<mod>/lang/pt_br.json`).
  Vanilla plants and blocks use Minecraft's own pt-BR names, and the Biomes O' Plenty seeds use that mod's names.
  The other packs name their crops through their mods' own translations, so they need no file of their own.
- The seed analyzer shrinks a stat name that is too wide for its column (Portuguese "Mutatividade", for example).
- The journal's notice no longer lists irrigation and greenhouses as missing, and a few English typos are fixed.
- `python tools/check_lang.py` compares every translation with en_us: missing or extra keys, duplicates, and
  placeholders that differ. Run it after changing en_us.
- `SMOKE_LANG=pt_br bash tools/smoke.sh tools/smoke/pt_br.txt` runs the client check in Portuguese.

## Building

Generated data (`src/generated/resources`) is not committed. Run datagen first, then build, as two Gradle calls:
`runData` needs compiled classes, so `processResources` cannot wait for it within one call.

```
./gradlew runData
./gradlew build
```

The jar is `build/libs/agricraft-1.21.1-4.0.7-alpha.jar`.

## Tests

52 server GameTests in `com.agricraft.agricraft.gametest` cover:

- planting, with and without crop sticks
- vanilla seed conversion
- growth, bone meal and soil fertility
- cross-breeding, both cloning and mutation
- weeds and the rake
- the clipper, trowel, seed bag and seed analyzer
- lava, redstone output, missing plants and save/load
- the fixes from the 1.20.1 branch
- irrigation: tanks joining and splitting, buckets and the fluid handler, rain, channels, valves and redstone,
  sprinklers, grates, the material recipes, save/load, the village greenhouses, evaporation in the Nether, the
  magnifying glass, and the network codecs a dedicated server uses for the material items and recipes

Run them after `runData`:

```
./gradlew runGameTestServer
```

They and their test platform (`data/agricraft/structure/gametest_platform.nbt`) are left out of the release jar.
The platform's floor is at relative y=1, so test crops stand at y=2.

## Client check

`tools/smoke.sh [script]` starts a dev client in a hidden window. It needs the generated data from `runData`. The client:

- builds a flat creative world
- checks that every item, block state, plant growth stage, seed and weed has a model and a name
- plays a script (`tools/smoke/basic.txt`) that plants a test field and opens the seed analyzer, the journal, and the
  JEI recipe screens, taking screenshots along the way

Results go to `run-smoke/smoke-out` (`report.txt` and screenshots). `GRADLE_ARGS=-PnoEmi` runs it without EMI, so JEI's
own screens open. `tools/smoke/emi.txt` checks how EMI lists the seeds. `tools/smoke/upstream-fixes.txt` uses bone
meal on a fungus crop through the client and opens the growth requirement pages. `tools/smoke/irrigation.txt` builds a
tank, channels, a valve, a sprinkler and grates, and turns the valve through the client. Like the GameTests, the client is left out of
the release jar.
