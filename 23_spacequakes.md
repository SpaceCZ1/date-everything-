# Date A Live: spacequakes remade (fissures, Reiryoku, the ritual, DEM's CR-Units)

Spacequakes now take work. **Fissures** in the ground leak raw magic, **Reiryoku**. A **Fissure Extractor** built around one fills
**Reiryoku Containers** with it. Enough full containers around a **Blank Ritual**, plus a Spirit Formula, start a spacequake.

Full containers are also a crafting ingredient. The Fabricator's Mk II and Mk III pieces need them, and so does a new line of
CR-Units: **DEM Industries' Mk II Vanargand and Mk III Pendragon**.

Almost everything can be changed with gamerules (per world) or the config (per server).

## How it goes

1. **Find a fissure.** It's a rare glowing crack on the surface, in about one chunk in 160. It glows purple at night, and
   wisps of light rise from a full one. The **Crystal Radar** finds fissures, and so does a Wizard's **Reiryoku Scanner**.
2. **Build a Fissure Extractor on it.** Dig out the 8 blocks around the fissure and put an **Extractor Casing** in each, at the
   fissure's height. Put the **Fissure Extractor** on top of the fissure, and run power into it.
3. **Fill containers.** Put empty **Reiryoku Containers** in. A full one comes out every 20 seconds while the fissure has
   Reiryoku.
4. **Start the ritual.** Place a **Blank Ritual**, put 8 full containers on the 8 spots two blocks out from it, and use a
   **Spirit Formula** on it. A minute later the spacequake strikes there.

## Fissures

- They hold 2,000 to 4,000 Reiryoku each (rolled when the fissure appears) and start full.
- They refill 1,000 a Minecraft day (20 minutes), whether their chunk is loaded or not. Gamerule `fissureRecharge` false: once
  drawn, they stay as they are.
- They glow by how full they are. Under 10% they're **dormant**: dark, with only a little light so they can be found at night.
- Right-click one: how much it holds, and when it's full again.
- They can't be broken, except in creative mode. The fissure item is for creative mode and operators
  (`/give @s datealive:spacequake_fissure`).
- New chunks get fissures in the overworld, on solid ground away from water, trees and ice. In a world you already explored,
  go somewhere new. A spacequake can also leave a new fissure where it struck (1 time in 4).
- **Finding them:**
  - The **Crystal Radar** reports the nearest fissure within 160 blocks, next to the nearest crystal: "Signal Detected:
    Crystal 40m [EAST] · Fissure 84m [NORTH-EAST], 2,340 Reiryoku".
  - A Wizard's **Reiryoku Scanner** shows fissures on the compass from tier I, in its own colour (violet).
  - Both only know fissures in loaded chunks.

## The Fissure Extractor

**The multiblock:**

- The fissure, 8 **Extractor Casings** round it at its height, and the **Fissure Extractor** on top of the fissure.
- Right-click the Extractor. If it isn't on a fissure, or casings are missing, it says what's wrong and marks the spots. The window
  opens anyway.

**Power:** 20 FE a tick while it's drawing. It holds 20,000 FE and takes up to 1,000 FE a tick, through itself or through any of
its casings.

**What it does:**

- It draws 50 Reiryoku a second from the fissure into the container being filled, so a container takes 20 seconds.
- Containers go in on the left, and full ones come out on the right (up to 16).
- A container that's partly full starts from what it has.
- If the fissure runs dry, it waits.
- Hoppers and pipes can feed it containers and take the full ones out.
- Its top glows while it works.
- The first container it fills grants "Tapping the Rift" to whoever placed it (or last opened it).
- Broken, it drops its containers, including the one being filled, with what it got so far.

**The window:**

- the fissure's Reiryoku and when it's full again
- the container going in, an arrow filling as it fills, and the full ones
- the power bar (hover it for the numbers)
- a status line, in the order you'd fix things: no fissure under it, casings missing, put in a container, take out the full
  ones, the fissure is dormant, not enough power, extracting

| Block | Recipe (crafting table) | Notes |
|---|---|---|
| **Reiryoku Container** (2) | 4 steel ingots, 4 glass, an amethyst shard | stacks to 16; full ones stack with full ones |
| **Extractor Casing** (4) | 4 iron ingots, 4 steel ingots, a redstone block | needs an iron pickaxe |
| **Fissure Extractor** | 4 steel blocks, 2 Realizer Circuits, 2 amethyst blocks, a hopper | needs an iron pickaxe |
| **Blank Ritual** | 4 amethyst shards, 4 lapis lazuli, a white carpet | a circle drawn on the ground |

**Reiryoku Containers:**

- A container holds 1,000 Reiryoku.
- The item shows how full it is, with its picture and a bar.
- Placed, the container shows how full it is, and glows more the fuller it is. Right-click it to see how much is in it.
- Broken, it comes back with its Reiryoku.

## The spacequake ritual

1. Place a **Blank Ritual**.
2. Put full **Reiryoku Containers** on the 8 spots two blocks out: straight out and diagonally. Right-click the circle with an
   empty hand: it says how many full containers it has, and marks the spots (green: full, smoke: still needed).
3. Use a **Spirit Formula** on it. If it's ready:
   - Each full container gives 1,000 Reiryoku.
   - All the containers come back to you, so the crater doesn't take them. A container holding more than the ritual takes keeps the rest.
   - The formula is used up.
   - The circle lights up.
   - "Calling the Storm" is granted.
4. A minute later the spacequake strikes there. The countdown bar and the 30-second alarm are as before. With a countdown
   under 30 seconds, the alarm sounds at once.

**It won't start, and says why, when:**

- gamerule `spacequakeRituals` is false
- it's short of full containers
- you started one less than an hour ago (not in creative mode)
- another player (not a spectator) is within 100 blocks
- a spacequake is already coming within 64 blocks

**Calling it off:** break the lit circle before the spacequake strikes. It's called off, and the Reiryoku is lost.

**Spacequakes aren't saved.** If the server restarts during the countdown, it's called off, and the circle can be used again.

**The Spirit Formula on its own does nothing now.** Used in the air, it says what it needs. Its tooltip says the same.

## The spacequake

As before:

- a countdown with a bar and an alarm
- a crater, unless a **Spacequake Shelter** is within the crater's reach
- a random spirit
- an AST squad sent for her

New:

- The crater's radius (25), the squad's size (4), the countdown (60 s) and which spirits can come are config settings.
- Gamerule `spacequakeCraters` false: no crater ever. The blast still hurts, and the spirit and the AST still come.
- 1 time in 4 it leaves a **new fissure**: at the bottom of the crater once it's carved, or under where it struck if there's no
  crater.
- The circle that started it is used up.

## DEM's CR-Units

DEM Industries' own line, beside the AST's Mk II and Mk III. Both lines use the same Fabricator, add-ons and blueprints.

| | Mk II (AST) | **DEM Mk II Vanargand** | Mk III (AST) | **DEM Mk III Pendragon** |
|---|---|---|---|---|
| Look | blue | dark steel and red | purple | ivory and gold |
| Wiring Suit bandwidth | 12 | **14** | 16 | **18** |
| Each other piece | +2 | +2 | +3 | +3 |
| Full suit with 2 coils | 22 | **24** | 29 | **31** |
| Armor toughness | as before | **+1** | as before | **+1** |
| Realizer weapon damage | | **+10%** | | **+10%** |
| Cooling | | **75%** (it runs hot) | | **75%** |
| Full containers to make (head, suit, legs, boots) | 1, 2, 1, 1 | 2, 3, 2, 2 | 2, 3, 2, 2 | 3, 4, 3, 3 |

- You asked for DEM gear to need raw Reiryoku, and nothing drains a suit once it's made. So the drawback is **heat**. DEM
  pieces cost more Reiryoku, and while you wear a DEM Wiring Suit it sheds heat at three quarters of the usual rate.
- What decides is the **Wiring Suit** you wear. Its bandwidth, its damage bonus and its cooling count, and the other pieces add
  their own bandwidth whichever line they're from.
- Their tooltips say which model they are, and show the DEM bonus and heat.
- The first DEM piece you make grants "Deus Ex Machina".
- The blueprints are researched in the Formula Lab, like the others. The DEM Mk III blueprint needs the DEM Mk II one in the lab.

| Blueprint | Materials |
|---|---|
| DEM Mk II | 8 steel ingots, 4 diamonds, 4 crying obsidian, 2 eyes of ender |
| DEM Mk III | 2 netherite ingots, 4 diamonds, 4 spirit ore, 4 crying obsidian |

**Containers in the Fabricator:**

- Mk II, Mk III and DEM pieces have **full Reiryoku Containers** in their patterns. A hint over such a slot says "a full Reiryoku
  Container".
- If a container in the grid isn't full, the status says "Its Reiryoku Containers aren't full" and it won't craft.
- **Fill** takes only full containers from your inventory. It also swaps a container in the grid that isn't full for a full one of
  yours, and gives you the old one back.
- When the craft finishes, the containers give their Reiryoku and **stay in the grid, empty**. Take them back to the Extractor.
- Config `suitReiryokuPerContainer` sets how full they must be. 0 lets empty ones do.

## Settings

**Gamerules** (per world):

| Gamerule | Default | What it does |
|---|---|---|
| `spacequakeRituals` | true | false: a ritual never starts a spacequake |
| `fissureRecharge` | true | false: fissures don't refill. While the rule is off, a fissure in a loaded chunk doesn't build up time towards a later refill. |
| `spacequakeCraters` | true | false: spacequakes never leave a crater |

**Config** (`config/datealive-common.toml`). Each setting has its comment in the file.

| Section | Settings (defaults) |
|---|---|
| `[reiryoku]` | `containerCapacity` 1000, `suitReiryokuPerContainer` 1000 (0 = an empty container does) |
| `[fissures]` | `generate` true, `rarity` 160 (one in this many chunks), `capacityMin` 2000, `capacityMax` 4000, `rechargePerDay` 1000 |
| `[extractor]` | `perSecond` 50, `energyPerTick` 20 (0 = no power needed), `energyCapacity` 20000, `maxEnergyInput` 1000 |
| `[ritual]` | `containers` 8 (1 to 8), `reiryokuPerContainer` 1000, `clearRadius` 100 (0 = anyone may be near), `cooldownMinutes` 60 (0 = none) |
| `[spacequakes]` | `countdownSeconds` 60, `craterRadius` 25, `astSquadSize` 4, `fissureChance` 25 (percent), `spirits` (all ten) |
| `[wizard.dem]` | `damagePercent` 10, `coolingPercent` 75 |
| `[wizard.bandwidth]` | adds `dem2SuitBandwidth` 14, `dem3SuitBandwidth` 18, `dem2PieceBandwidth` 2, `dem3PieceBandwidth` 3, `dem2MaxCoils` 2, `dem3MaxCoils` 2 |
| `[research.blueprints]` | adds `dem_mk2Materials` and `dem_mk3Materials` (the table above) |

The settings that matter to every player (the DEM numbers and bandwidth) reach each player's game with the other Wizard rules.
The rest stay on the server.

## Install

1. Copy `src/` over your project.
2. Run `gradlew build`.

There's nothing to delete. Existing worlds keep working, with these changes:

- A Spirit Formula you already have now needs a ritual.
- Mk II and Mk III recipes now need full containers. Pieces already made aren't affected.
- Blueprints you already have still work. The DEM families come after the old ones, so saved blueprints keep their families.
- A spacequake coming when you update is lost on the restart, as before.

### What's in it

- **New code (15 files):**
  - Plain Java, testable on its own: `Reiryoku` (fissures, containers, the Extractor, the ritual and the spacequake's rules and
    arithmetic)
  - Fissures: `SpacequakeFissureBlock`, `SpacequakeFissureBlockEntity`, `SpacequakeFissureFeature` (world generation) and
    `FissureIndex` (for the radar and the scanner)
  - Containers: `ReiryokuContainerItem`, `ReiryokuContainerBlock` and `ReiryokuContainerBlockEntity`
  - The Extractor: `ReiryokuExtractorBlock`, `ReiryokuExtractorBlockEntity`, `ReiryokuExtractorMenu` and `ReiryokuExtractorScreen`
  - The ritual: `BlankRitualBlock` and `SpacequakeRitual`
  - `ReiryokuClientEvents`: the container's picture by how full it is
- **Changed code (20 files):**
  - `DateALiveMod`: the gamerules, blocks, items, block entities, the window, the world generation feature, power and hoppers,
    DEM's armor
  - `DateALiveConfig`: `[reiryoku]`, `[fissures]`, `[extractor]`, `[ritual]`, `[spacequakes]` and `[wizard.dem]`, bandwidth by
    model
  - the spacequake: `SpacequakeEvents`, `SpacequakeWarning`, `SpacequakeWarnings` and `BlockCarver` (a fissure after the crater)
  - `SpiritFormulaItem` (no spacequake on its own) and `CrystalRadarItem` (fissures)
  - DEM: `Wizards`, `CrUnitArmorItem`, `WizardSuit` (also: fissures on the scanner), `WizardHud`, `WizardLoadoutMenu`,
    `WizardLoadoutScreen` and `AstWeaponItem`
  - the Fabricator: `FabricatorRecipes` (39 recipes), `AstFabricatorBlockEntity`, `AstFabricatorScreen` and `ResearchProjects`
  - `ModAdvancements`
- **Resources (97 files):**
  - textures for:
    - the fissure: four glow levels, the tops animated
    - the container: five fill levels, block and picture
    - the casing, the Extractor (idle and working) and the Blank Ritual (drawn and lit)
    - the eight DEM pieces and DEM's armor
  - models and block states for the five blocks
  - four loot tables and four crafting-table recipes
  - pickaxe tags
  - three advancements: "Tapping the Rift", "Calling the Storm" and "Deus Ex Machina"
  - world generation (the feature, where it's placed, and the biome modifier that puts it in the overworld)
  - 30 new lines in the language file, including the gamerules' names and descriptions in the world options

## Pictures

These are my mocks, not screenshots.

- `spacequake_machines.png`: the Extractor on its fissure, and the ritual with its containers, drawn in 3D with the mod's
  textures.
- `extractor_window.png`: three windows:
  - the Extractor filling a container
  - the Fabricator with a DEM piece whose container isn't full
  - the Extractor with a casing missing
- `reiryoku_textures.png`: the new textures, and DEM's CR-Units worn, front and back.

## Testing

- **New checks: 625**
  - **The rules:**
    - a fissure's recharge (it never loses part of a point, never passes its capacity, a full one refills from when it's drawn)
    - the glow, the capacity roll, durations, the radar's line
    - containers, the Extractor's steps (exactly the set amount a second, whatever it is)
    - the casing and ring spots
    - every status in order, the ritual's reasons in order, which containers it drains
    - the spirit pick and the fissure chance
    - DEM's models, bandwidth, cooling and damage, the rules' round trip
    - all 39 recipes and where the containers are
    - the research projects
  - **The game's code, read:**
    - the registrations, the config's keys
    - the windows' layout (every line fits)
    - every resource: models, textures, animations, loot, recipes, tags, advancements, world generation and the language file
  - **On a stand-in world, with the real classes:**
    - containers placed, broken and carried
    - fissures: recharge, the glow, the gamerule switched off and on, the config, saving, the index
    - the Extractor: from no fissure to full containers, power through a casing, hoppers, a dry fissure, a part-full
      container, a full output, a casing taken away, shift-click, saving, breaking it
    - its window's numbers after the trip to your game (they arrive in halves), and the window drawn
    - the ritual:
      - every reason it won't start
      - a start
      - the containers coming back
      - the cooldown
      - another spacequake nearby
      - the config's numbers
      - a stale lit circle
    - the spacequake:
      - the alarm and the blast
      - the spirit and the squad
      - a fissure left with and without a crater
      - a shelter
      - calling it off
    - the Spirit Formula on its own
    - the scanner seeing a fissure
    - the Fabricator making a DEM piece, with a container that isn't full, Fill's swap, and the empty containers left after
- **Planted bugs:** 107 deliberately planted bugs were all caught.
- **Older checks:** all the earlier suites still pass (9,494 checks in all). Some round-19 checks counted recipes and projects
  exactly (31, 7). Those were changed to allow more.
- **Compiling:** everything compiles cleanly against my stand-ins for Minecraft and NeoForge.
- **Problems the tests turned up, all fixed:**
  - a fissure would have been handed the time `fissureRecharge` was off when it was turned back on
  - a lit circle left after a restart couldn't be used again
  - the Extractor's window had its status line over "Inventory"; the window is taller now
  - its "casings missing" line didn't fit, so it has a short version
  - a container could be made to look fuller than it can hold
- **Not run in game:** it still needs a real build.

## Things to check in game

1. Make a new world, or go somewhere new, and find a fissure: purple light at night. The Crystal Radar points at it.
2. Right-click it: its Reiryoku and when it's full again.
3. Put the Fissure Extractor on it with no casings and right-click: the 8 spots are marked. Dig them out and put casings in.
4. Run power into a casing (a Coal Generator, for instance). Put empty containers in: a full one every 20 seconds, the
   Extractor's top glowing.
5. Place a container and break it: it keeps its Reiryoku.
6. Place a Blank Ritual with 7 full containers around it and right-click: the spots are marked. Add the 8th and use a Spirit
   Formula on it.
7. Watch the countdown from a shelter. Then look for the spirit, the AST, and sometimes a fissure in the crater.
8. Start another ritual and break the lit circle before it strikes: called off.
9. Research the DEM Mk II blueprint, make a DEM II piece with a half-full container in the grid, then press Fill.
10. Wear a DEM Wiring Suit and fly: it heats up faster than an AST one. Check DEM's armor in F5.
11. `/gamerule spacequakeCraters false`, `fissureRecharge false` and `spacequakeRituals false`: each does what it says.
