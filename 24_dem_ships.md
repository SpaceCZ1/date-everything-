# Date A Live: AST and DEM (crashed ships, the Bandersnatch, blueprints and prototypes)

DEM Industries' ships have come down around the world. Each wreck is guarded by **Bandersnatch**, DEM's unmanned Wizard units.
Beat the guard and the cargo crates open. Inside are **damaged blueprints** and **DEM logbooks**.

- A damaged blueprint is mended in a new multiblock, the **Blueprint Restorer**, by solving a circuit puzzle on a clock. What
  comes out is a Fabricator Blueprint of a **quality**, Common to Legendary. Gear made with it gets that quality's bonus.
- The players' own technology is built in a second multiblock, the **Prototype Workshop**. It's modular: you put it together
  from whatever modules you want. In it you design your own **weapons** and **CR-Unit modules** from parts. Most parts have to
  be **researched from scratch**: each one hides a code that you work out by testing guesses. The logbooks give true clues.

Gamerules can switch every part of this off, or skip straight to finished blueprints. Almost every number is in the config.

## How it goes

1. **Find a wreck.** About one chunk in 360 has one, on dry, fairly level ground in the overworld. It's a dark hull 15 to 23 blocks
   long, nose down in scorched ground, with wreckage around it.
2. **Beat the guard.** Come within 24 blocks and the Ship Core launches a wave of 3 Bandersnatch. When a wave is down, the next
   comes 5 seconds later. After 2 waves the wreck is cleared.
3. **Open the crates.** The 3 cargo crates in the hold open like chests. The Ship Core can be broken for Bandersnatch parts.
4. **Restore the blueprints** in a Blueprint Restorer.
5. **Build a Prototype Workshop** and research the parts. The logbooks help. Then design and build your own gear.

## The wrecks

- Each is built from its seed: the hull, a breach torn in its side (the way in), a hole in the roof, the engines at the tail,
  a viewport at the nose, lights along the ceiling, the Ship Core in the hold's middle, crates along the walls.
- They only appear in new chunks. In a world you already explored, go somewhere new.
- The hull blocks (DEM Hull Plating, DEM Engine Plating, DEM Hull Light, DEM Deck Grating) can be mined and used for building.
- **The Ship Core:**
  - It wakes when a player comes within 24 blocks. Players in creative or spectator mode don't wake it.
  - While its guard is up, it sparks, and neither the core nor the crates can be opened or broken (except in creative mode).
  - Each wave's Bandersnatch stay near the wreck. The next wave launches once the last one is down.
  - When the last wave is down, everyone near is told, and gets "Wreck Raider". The core then smokes.
  - Broken after that, it drops a Bandersnatch Core and 2 to 4 Bandersnatch Plating.
- **Cargo crates:**
  - A crate's cargo is picked the first time it's opened, from the world's seed and the crate's place. After that it's a
    27-slot chest. Opening one grants "Salvage Rights".
  - Each crate draws 4 times. Each draw is one of these, by weight:
    - a damaged blueprint (3): one of the tier II and III families, 20% to 85% damaged
    - a DEM logbook (4): about a part you can research
    - Bandersnatch salvage (5): 1 to 3 plating, or a core 1 time in 4
    - supplies (6): steel, Realizer Circuits, redstone, diamonds, iron, gold, amethyst or a Blank Schematic
  - Broken, it spills its cargo. The crate itself drops nothing.

## The Bandersnatch

DEM's unmanned Wizard units, with a GeckoLib model of my own design (`bandersnatch.png` shows its poses).

- It hovers, keeps about 9 blocks from its target, and fires a laser bolt every 1.5 seconds (5 damage). Now and then it darts
  in and slashes with its blade (7 damage).
- 40 health and 6 armor.
- Its **Territory** soaks up 8 damage before the unit takes any. Once it's down, it comes back at 2 a second after 4 seconds
  without a hit. While the Territory is up, a shell shows around it.
- It drops 1 to 3 Bandersnatch Plating. Killed by a player, it also drops a Bandersnatch Core 1 time in 4.
- Killing one grants "Doll Breaker". There's a spawn egg in the creative tab.

## Restoring blueprints

**The Blueprint Restorer (multiblock):**

- The Blueprint Restorer console, standing on a 3x3 floor of **Restorer Frames**, with a **Holo Emitter** on each side of it
  (left and right as you face it).
- Right-click the console. If parts are missing, it says how many and marks the wrong spots. The window opens anyway.

**Power:** 80 FE a tick while it restores. It holds 100,000 FE and takes up to 2,000 FE a tick.

**What it does:**

1. Put a damaged blueprint in and press **Restore**. The blueprint goes in, and the clock starts: 45 seconds, plus 8 for each
   10% of damage (77 seconds at 40%).
2. The window shows the blueprint's **circuit**: a grid of tiles (7 by 5), powered from the tile in the middle. The damaged
   tiles have an amber frame, and they're turned out of place. Click one to turn it a quarter.
3. Power runs along lines that meet, and lights them. A loose line shows dull red. A tile is fixed when power reaches it and
   none of its lines is loose. The more damaged the blueprint, the more tiles are damaged.
4. The **score** is the share of damaged tiles fixed. When the whole circuit is fixed, it finishes at once. Otherwise it
   finishes when the clock runs out.
5. **The result:**
   - At 50% or more: a Fabricator Blueprint of that family, of a quality rolled from the score. The first grants "Good as New",
     and a Legendary one grants "Masterwork".
   - Under 50%, or **Give up**: it fails. The blueprint comes back 15% more damaged. At 100% it crumbles.

**Also:**

- If the power runs out, the clock stops until it's back.
- Hoppers can put damaged blueprints in and take restored ones out.
- Broken mid-restoration, it drops the blueprint being restored.
- Gamerule `restoreMinigame` false: no puzzle. A restoration just takes its time and scores 70%.

**Quality** (what a better restoration makes more likely):

| Quality | Bonus | Chance at 50% | at 70% | at 100% |
|---|---|---|---|---|
| Common | none | 35% | 31% | 27% |
| Uncommon | +5% | 27% | 28% | 28% |
| Rare | +10% | 20% | 21% | 23% |
| Epic | +17% | 12% | 14% | 15% |
| Legendary | +25% | 6% | 7% | 8% |

- The Fabricator copies the blueprint's quality onto what it makes:
  - CR-Unit pieces: more armor and toughness. A Wiring Suit also runs more bandwidth.
  - Realizer weapons and the Laser Blade: more damage.
  - Modules: a chance of a second one from the same craft (twice the bonus: 50% at Legendary).
- The blueprint and what it makes show their quality and bonus in their tooltips.
- Blueprints researched in the Formula Lab have no quality, as before. Wrecks are a second way to get the same families.
- Gamerule `blueprintQuality` false: no bonus from any quality.

## Prototypes: your own gear

**The Prototype Workshop (modular multiblock):**

- A rectangle of **Workshop Plating**, from 3x3 to 9x9. The **Workshop Controller** stands on it.
- **Modules** stand anywhere else on the plating. Up to 4 of each kind count:

| Module | What it does |
|---|---|
| **Prototype Assembler** | Builds prototypes. Each one after the first builds 50% faster. |
| **Research Analyzer** | Runs research tests. Each one after the first takes 15% off a test's power. |
| **Capacitor Bank** | Holds 100,000 FE more. |
| **Fusion Forge** | Needed to build with the five Forge parts. |

- Right-click the controller: if the floor's wrong, it says why (not on plating, not a full rectangle, too small, too big, two
  controllers).
- **Power** goes in through the controller. It holds 50,000 FE plus the Capacitor Banks, and takes up to 2,000 FE a tick.

**What you can build:**

- **Weapons:** a core, an emitter, a frame and cooling.
- **CR-Unit modules** (Flight, Territory, Overclock, Scanner): a core, a regulator and a conduit.

**The parts:** 20 of them. 6 are known from the start, and the other 14 have to be worked out, each player for themselves.
Some can only be researched after another.

| Slot | Part | What it does | Research |
|---|---|---|---|
| Core | Scrap Core | 4 damage; modules tier I at 90% | known |
| | Reiryoku Core | 6 damage; tier II at 100% | |
| | Fissure Core | 8.5 damage; tier III at 110% | after Reiryoku Core; Forge |
| | Bandersnatch Core | 7.5 damage; tier III at 125%; runs 15% hotter | after Reiryoku Core; Forge |
| Emitter | Pulse Emitter | a bolt: 100% damage, every 0.6 s, 14 heat | known |
| | Beam Emitter | a fast beam: 55%, every 0.25 s, 7 heat | |
| | Scatter Emitter | five spread shots, 32% each, every 1.1 s, 28 heat | |
| | Lance Emitter | 190%, goes through 3 mobs, every 1.8 s, 36 heat | after Beam; Forge |
| Frame | Light Frame | 95% damage, 15% faster, 10% hotter | known |
| | Balanced Frame | 105% damage | |
| | Heavy Frame | 130% damage, 20% slower, 10% cooler | after Balanced |
| Cooling | Vents | sheds 12 heat a second | known |
| | Heat Sinks | sheds 18 | |
| | Cryo Loop | sheds 26, and shots heat 15% less | after Heat Sinks; Forge |
| Regulator | Basic Regulator | as a standard module | known |
| | Efficient Regulator | 5% weaker, 2 less bandwidth, 25% cooler | |
| | Overdrive Regulator | 25% stronger, 2 more bandwidth, 40% hotter | after Efficient |
| Conduit | Copper Conduit | 1 more bandwidth | known |
| | Superconductor | 10% stronger, 1 less bandwidth | |
| | Resonant Conduit | 20% stronger, 10% hotter | after Superconductor; Forge |

Some builds:

| Design | Damage | Every | Heat a shot | Cools |
|---|---|---|---|---|
| Scrap Core, Pulse, Light Frame, Vents (all known) | 3.8 | 0.5 s | 15 | 12/s |
| Reiryoku Core, Beam, Light Frame, Heat Sinks | 3.1 | 0.2 s | 8 | 18/s |
| Reiryoku Core, Scatter, Balanced Frame, Heat Sinks | 2.0 x5 | 1.1 s | 28 | 18/s |
| Fissure Core, Lance, Heavy Frame, Cryo Loop | 21 (through 3) | 2.15 s | 28 | 26/s |

A Territory module from a Bandersnatch Core, an Overdrive Regulator and a Resonant Conduit counts as tier III at 170%, with 2
more bandwidth than a tier III, and makes 77% more heat.

### Research

Each part hides a **code**: 4 elements in order, from 6 kinds (Capacitor, Coil, Lens, Crystal, Circuit, Conduit). An element can
appear more than once. The code is the same for everyone in a world, and different in every world. Only the server knows it.

1. Open the Workshop's **Research** tab and pick a part with the arrows. It says Known, Locked (work out its prerequisite
   first), or how many tests you've run.
2. Build a guess: click an element to put it in the next place, or click a place to clear it.
3. Press **Test**. A test needs a Research Analyzer, and uses 20,000 FE and 2 redstone from your inventory.
4. The answer: a green peg for each element that's right and in the right place, and a yellow one for each that's right but in
   the wrong place ("2 right, 1 close"). Your last 3 tests show under the guess. The last 10 are kept for each part.
5. All four right: the part is worked out. The first grants "Eureka", and all 14 grant "Mad Scientist".

- **Logbooks:** a DEM logbook names a part and gives 3 true clues about its code, such as "The third element isn't a Conduit."
  or "It has a Crystal in it, once."
- What you've worked out is yours alone, and you keep it when you die.
- Gamerule `prototypeResearch` false: every part is known, and no logbooks appear in the crates.

### Design and build

1. Open the **Design** tab. Pick what to build (a weapon, or one of the four modules) and a part for each slot. Parts you
   haven't worked out show in red with a "?". Forge parts say "(Forge)".
2. The window shows its numbers and the materials it needs, which is the sum of its parts' materials.
3. Press **Build**: the materials are taken from your inventory, and the build starts. It takes 60 seconds for a module and
   70 for a weapon with one Assembler, less with more. It uses 150 FE a tick, and waits while the power is short.
4. The prototype comes out in the output slot ("Made It Myself"). One build at a time, and the output has to be empty for the
   next.

**Prototype weapons:**

- Right-click to fire. Anyone can use them.
- They're named for their emitter ("Lance Prototype"), and the tooltip shows the design and the numbers.
- Each shot heats the weapon, like the Realizer guns. At 100 it locks out until it has cooled.
- A Wizard's Firepower, Overclock, Overdrive and a DEM suit make them hit harder, as they do the other Realizer weapons.

**Prototype modules:**

- They go into a Wiring Suit's socket of their own kind, in the Loadout, like a standard module. They count as their core's tier.
- Their bandwidth and what they do come from their parts.
- On the HUD, a prototype in a socket shows in pink with a star.

## Gamerule `directBlueprints`: skip it all

With `directBlueprints` true, the crates hold **finished** Fabricator Blueprints instead of damaged ones. Each comes with a
quality, rolled as if it had been restored at 70%. Instead of logbooks, they hold **Prototype Schematics**. Use a schematic to
learn its part at once (it's used up, unless you already know the part). There's no restoring and no research.

## Settings

**Gamerules** (per world):

| Gamerule | Default | What it does |
|---|---|---|
| `demShips` | true | false: no new wrecks |
| `shipGuards` | true | false: no Bandersnatch guard, and every crate opens |
| `directBlueprints` | false | true: finished blueprints and Prototype Schematics in the crates; no restoring, no research |
| `restoreMinigame` | true | false: no circuit puzzle; a restoration takes its time and scores 70% |
| `prototypeResearch` | true | false: every prototype part is known |
| `blueprintQuality` | true | false: quality gives no bonus |

**Config** (`config/datealive-server.toml` since round 25, or a world's own `serverconfig/datealive-server.toml`). Each
setting has its comment in the file.

| Section | Settings (defaults) |
|---|---|
| `[ships]` | `generate` true, `rarity` 360, `minLength` 15, `maxLength` 23, `guardsPerWave` 3 (0 = none: the crates open), `waves` 2, `guardRange` 24, `crates` 3 |
| `[cargo]` | `draws` 4, `blueprintWeight` 3, `logbookWeight` 4, `salvageWeight` 5, `suppliesWeight` 6, `damageMin` 20, `damageMax` 85, `families` (the eight tier II and III families), `supplies` (the list above, as "count item_id") |
| `[bandersnatch]` | `health` 40, `armor` 6, `laserDamage` 50, `bladeDamage` 70, `territory` 80, `territoryRegen` 20, `territoryDelay` 4, `fireTicks` 30, `keepAway` 9 (damage in tenths) |
| `[restorer]` | `energyCapacity` 100000, `maxEnergyInput` 2000, `energyPerTick` 80, `baseSeconds` 45, `secondsPerTenDamage` 8, `circuitWidth` 7, `circuitHeight` 5, `minScore` 50, `failureDamage` 15, `autoScore` 70 |
| `[quality]` | for each quality, its weight (50, 26, 14, 7, 3) and bonus (0, 5, 10, 17, 25); `scoreShift` 100 (how much a good score favours the better qualities) |
| `[prototypes]` | `damagePercent`, `cooldownPercent`, `heatPercent`, `effectPercent` (all 100) |
| `[prototypes.research]` | `codeLength` 4, `elements` 6, `repeats` true, `testEnergy` 20000, `testMaterials` (2 redstone), `cluesPerLogbook` 3, `testsKept` 10 |
| `[prototypes.workshop]` | `minSize` 3, `maxSize` 9, `maxEach` 4, `baseEnergy` 50000, `capacitorEnergy` 100000, `maxEnergyInput` 2000, `buildSeconds` 40, `buildEnergyPerTick` 150, `assemblerPercent` 50, `analyzerPercent` 15 |
| `[prototypes.materials]` | each part's materials (below) |

NeoForge sends this file to each player who joins, so the Workshop window and the tooltips show the server's numbers
(`docs/25_settings_files.md`).

### Recipes (crafting table)

| Block | Recipe | Notes |
|---|---|---|
| **Blueprint Restorer** | 4 steel ingots, glass, 2 Realizer Circuits, a cartography table, a redstone block | |
| **Restorer Frame** (4) | 4 iron ingots, 2 steel ingots, 2 redstone, an iron block | |
| **Holo Emitter** (2) | 3 glass, 2 amethyst shards, 2 steel ingots, quartz, redstone | |
| **Workshop Plating** (8) | 4 iron ingots, 4 steel ingots, purple dye | |
| **Workshop Controller** | 4 steel ingots, 3 Realizer Circuits, a diamond, a steel block | |
| **Prototype Assembler** | 5 steel ingots, 2 Realizer Circuits, a piston, a crafting table | |
| **Research Analyzer** | 5 steel ingots, 2 Realizer Circuits, glass, a comparator | |
| **Capacitor Bank** | 4 steel ingots, 4 redstone blocks, a Realizer Circuit | |
| **Fusion Forge** | 4 steel ingots, 2 Realizer Circuits, a blaze rod, a blast furnace, a diamond | |

### What the parts cost to build

| Part | Materials |
|---|---|
| Scrap Core | 3 iron ingots, 2 redstone |
| Reiryoku Core | 2 steel ingots, 2 amethyst shards, 4 redstone |
| Fissure Core | 4 steel ingots, 2 amethyst blocks, a diamond, a spirit ore |
| Bandersnatch Core | a Bandersnatch Core, 2 steel ingots, 2 redstone |
| Pulse Emitter | 2 glass, a redstone |
| Beam Emitter | 2 glass, a quartz, a gold ingot |
| Scatter Emitter | 3 glass, 2 gunpowder, a gold ingot |
| Lance Emitter | a diamond, 2 quartz, a blaze rod |
| Light / Balanced / Heavy Frame | 2 iron ingots / 2 steel ingots / 4 steel ingots and 2 Bandersnatch Plating |
| Vents / Heat Sinks / Cryo Loop | iron bars / 2 copper and a steel ingot / 2 blue ice, 2 copper and prismarine crystals |
| Basic / Efficient / Overdrive Regulator | a comparator / and 2 quartz / and blaze powder and 2 redstone |
| Copper Conduit / Superconductor / Resonant Conduit | 3 copper / 2 gold and lapis / 2 amethyst shards, 2 gold and a Bandersnatch Plating |

## Install

1. Copy `src/` over your project.
2. Run `gradlew build`.

There's nothing to delete. GeckoLib is already set up from round 12. Existing worlds keep working:

- Wrecks only appear in new chunks.
- Blueprints you already have keep working, with no quality and no bonus, as before.
- CR-Unit pieces, weapons and modules you already made are unchanged.

### What's in it

- **New code (29 files):**
  - Plain Java, testable on its own:
    - `Salvage`: quality, the ships, the cargo, restoring
    - `ShipLayout`: a wreck, block by block
    - `RestorePuzzle`: the circuit
    - `Prototypes`: the parts, designs, numbers and research codes
    - `WorkshopShape`: the Workshop's floor and modules
  - The wrecks: `DemShipFeature` (world generation), `ShipCoreBlock` and `ShipCoreBlockEntity`, `CargoCrateBlock` and
    `CargoCrateBlockEntity`, and `ShipLoot` (what a crate's draws become)
  - The Bandersnatch: `BandersnatchEntity` and `BandersnatchRenderer`
  - Restoring: `DamagedBlueprintItem`, `QualityItems`, `RestorerBlock`, `RestorerBlockEntity`, `RestorerMenu` and `RestorerScreen`
  - Prototypes: `PrototypeResearch` (each player's research), `PrototypeWeaponItem`, `PrototypeModuleItem`,
    `PrototypeSchematicItem`, `WorkshopModuleBlock`, `WorkshopControllerBlock`, `WorkshopControllerBlockEntity`, `WorkshopMenu`,
    `WorkshopScreen` and `WorkshopActionPayload` (the Test and Build buttons)
- **Changed code (15 files):**
  - `DateALiveMod`: the gamerules, blocks, items, block entities, windows, the Bandersnatch and its renderer, the world
    generation feature, research kept on each player, power and hoppers, the creative tab
  - `DateALiveConfig`: `[ships]`, `[cargo]`, `[bandersnatch]`, `[restorer]`, `[quality]` and `[prototypes]`
  - quality on what's made: `AstFabricatorBlockEntity`, `FabricatorBlueprintItem`, `CrUnitArmorItem`, `AstWeaponItem`,
    `LaserBladeItem` and `WizardSuit`
  - prototypes in the suit: `Loadout`, `WizardLoadoutMenu`, `WizardLoadoutScreen`, `WizardHud` and `WizardSuit`
  - `AstLaserEntity` (shots that go through mobs), `KeybindHandler` (the Workshop's buttons) and `ModAdvancements`
- **Resources (123 files):**
  - the Bandersnatch's model, animations, texture and glow
  - textures for the hull blocks, the core, the crate, the Restorer and its parts, the Workshop and its modules, and the
    six new items
  - models and block states for the 15 blocks
  - 15 loot tables and 9 crafting-table recipes
  - pickaxe tags
  - eight advancements: "Doll Breaker", "Wreck Raider", "Salvage Rights", "Good as New", "Masterwork", "Eureka", "Mad
    Scientist" and "Made It Myself"
  - world generation (the feature, where it's placed, and the biome modifier that puts it in the overworld)
  - 66 new lines in the language file, including the gamerules' names and descriptions in the world options

## Pictures

These are my mocks, not screenshots.

- `dem_wreck.png`: a wreck built from the mod's own ship layout, drawn in 3D with the mod's textures. Left: as you find it, the
  guard launching. Right: the same ship with its roof and near wall cut away, to show the hold.
- `bandersnatch.png`: the Bandersnatch in five poses: Territory up, hovering, flying, firing, and the blade.
- `blueprint_restorer.png`: the multiblock, and its window halfway through a real circuit.
- `prototype_workshop.png`: the multiblock, the Research tab after three tests, the Design tab mid-build, and a logbook's pages
  with the clues to the same code.
- `round21_textures.png`: the new textures.

## Testing

- **New checks: 523**
  - **The rules:**
    - quality odds by score, the bonuses
    - the wrecks, 400 of them: every core reachable from the breach, all within the world generation's reach, the crates by
      the walls, the viewport, the engines, the wreckage outside
    - the cargo draws and their weights
    - the circuit: always one tree, the score, turning, the same circuit from the same seed
    - the parts, every design's numbers, the config's percents
    - the codes, test answers, the clues (every one true), research saved and read back
    - the Workshop's floor: every shape problem, module counts, power, build times, test costs
  - **The game's code, read:**
    - the registrations, the config's keys, the gamerules
    - the windows' layout (every line fits)
    - every resource: models, textures, the Bandersnatch's model and animations, loot, recipes, tags, advancements, world
      generation and the language file
  - **On a stand-in world, with the real classes:**
    - a wreck: the guard waking, two waves, the crates locked and then open, the advancement, the gamerule and the config
    - crates: what turns up in 120 of them, logbooks with true and different clues, finished blueprints and schematics with
      `directBlueprints`, spilling, saving
    - the Bandersnatch: its laser, its blade, its Territory soaking up hits and coming back, its drops
    - the Restorer: from no frames to a Mk III blueprint of a quality; the window's numbers after their trip to your game;
      a failure, giving up, running out of power, hoppers, saving, breaking it
    - the Workshop: the floor, tests, research, a second Analyzer, a build from materials to the output slot, waiting for
      power, unknown parts, the Forge, saving
    - prototype weapons firing (a scatter of five, a lance through three, locking out from heat), a schematic, a module in a
      Wiring Suit's socket and what it does there
    - quality on what the Fabricator makes
- **Planted bugs:** 177 deliberately planted bugs were all caught. The first run missed 12. For 9 of them I added checks, and
  the other 3 couldn't make any difference, so I swapped in ones that could.
- **Older checks:** all the earlier suites still pass (10,017 checks in all, 28 suites).
- **Compiling:** everything compiles cleanly against my stand-ins for Minecraft and NeoForge, and all 317 Java files in the
  finished project parse.
- **Problems the tests turned up, all fixed:**
  - the Restorer's hint and some Workshop lines didn't fit their windows
  - the Workshop's test history ran into its status line
  - a test that could hang on a planted bug now stops
- **Not run in game:** it still needs a real build.

## Things to check in game

1. In new chunks, find a wreck (`/locate` won't find it; fly around, or set `[ships] rarity` to 20 for a test world).
2. Walk up in survival: the guard launches at 24 blocks. Try to open a crate while it's up: "Locked".
3. Fight a Bandersnatch: it keeps its distance and fires, and darts in with its blade. Watch its Territory shell break and
   come back. F5 to see its poses.
4. Beat both waves: the crates unlock. Open one, then break the Ship Core.
5. Build a Blueprint Restorer with one frame missing and right-click: the spot is marked. Finish it and power it.
6. Restore a damaged blueprint: click the amber tiles until the circuit lights up. Then try one and press Give up.
7. Put a restored blueprint in the Fabricator and make a piece: the tooltip shows its quality and bonus.
8. Build a Prototype Workshop: plating, the controller, an Assembler and an Analyzer. Power it.
9. Research a part with a logbook's clues, then design and build a weapon. Fire it until it locks out.
10. Build a module prototype and put it in your suit's Loadout. Check the HUD's pink star.
11. `/gamerule directBlueprints true`, then open a new wreck's crates: finished blueprints and schematics.
12. `/gamerule restoreMinigame false`, `prototypeResearch false`, `shipGuards false`, `blueprintQuality false`: each does what
    it says.
