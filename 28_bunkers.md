# Date A Live: Bunkers (the Spacequake Shelter, built big)

The **Spacequake Shelter** is now the core of a bunker. Craft a **Bunker Kit**, right-click the ground with it, and pick one of
**eight designs**: a picker shows each one floor by floor, turns it, moves it, and shows a **ghost preview** of it in the world.
Then it's **built all at once**, like Prefab's structures, with the Shelter in it as its **Shelter Core**.

The core has **HP**. While it has HP, **everyone inside the bunker is safe from spacequakes**: the whole inside, however big the
bunker, turned the way you built it. Spacequakes, explosions, DEM and AST raids, and mining its walls wear the HP down. At 0 it
protects nothing until you **repair** it: with repair materials (in its slot, or by hand), with FE, or let it **mend itself**.

A Shelter placed on its own still works as before: it protects everyone within 6 blocks. It now has HP too.

Five gamerules and a new `[bunkers]` section of the server settings (33 settings) change all of it.

## How it goes

1. **Craft a Bunker Kit:** Small, Medium or Large. A kit builds designs of its own size or smaller, and is used up.
2. **Right-click the ground with it** (where the bunker's door or hatch should be). The picker opens, the bunker's front toward
   you.
3. **Pick a design.** The map shows it floor by floor (`<` and `>`). **Turn L / Turn R** turn it, **Up / Down / Left / Right /
   Fwd / Back** move it (Fwd pushes it away from you).
4. **Preview:** the picker closes and the bunker shows as a ghost where it would go. Blocks in its way are boxed in red, and the
   space it will protect is outlined in cyan. Right-click the same block with the kit to adjust it again.
5. **Build:** the button, or **sneak-right-click** the same block while the preview shows. It's built at once and the kit is
   used up.
6. **Shelter inside** when a spacequake comes. The warning tells you whether you're in a shelter's protection.

## The designs

| Design | Kit | Kind | Size (W x D x H) | Floors | HP | Inside |
|---|---|---|---|---|---|---|
| **Foxhole** | Small | underground | 5 x 5 x 6 | 1 | 800 | a hatch, a ladder down, one room and the core |
| **Storm Cellar** | Small | underground | 7 x 11 x 6 | 1 | 900 | a wide stairway down behind an iron door, a room with stores |
| **Pillbox** | Small | surface | 7 x 8 x 4 | 1 | 1,000 | a squat box with firing slits on every side |
| **Blast Dome** | Medium | surface | 9 x 10 x 6 | 1 | 1,800 | a stepped dome with a glass crown, beds and stores |
| **Sunken Bunker** | Medium | surface | 9 x 10 x 6 | 1 | 1,500 | half sunk into the earth, slits at eye level, moss on its roof |
| **Command Bunker** | Large | underground | 15 x 13 x 7 | 1 | 3,000 | a command hall between a barracks and a store room, down a wide stairway |
| **Deep Vault** | Large | underground | 9 x 9 x 12 | 2 | 2,500 | down a long ladder: stores and the core below, beds and a workshop above |
| **Fortified Outpost** | Large | surface | 9 x 10 x 10 | 2 | 2,200 | a two-storey tower, firing slits above, a ladder to a walled roof |

- They're built of **Bunker Wall** (poured, reinforced concrete) and **Bunker Glass** (armoured glass in a steel mesh), with
  iron doors, ladders, lanterns, beds, chests, barrels and crafting tables.
- **What gets replaced:** dirt, stone, deepslate, ores, plants, water and lava are cleared. Anything that holds things (a chest,
  a furnace, a machine) and anything harder than that (obsidian, bedrock) is **in the way**: the build is refused, and the
  preview shows which blocks. With `skipBlocked` on, it builds around them instead.
- **Refused too:** a design bigger than your kit, standing more than 24 blocks away, overlapping another shelter's space,
  reaching past the world's top or bottom, and a fourth shelter (each player may have 3, lone ones included).
- **More designs:** they're data. A data pack can add its own in `data/<namespace>/bunker_designs/*.json` (the eight built-in ones
  show the format), and the server sends them to players when they join and after `/reload`. A design that doesn't read, or
  has no Shelter Core, two of them, or a core nobody can reach from outside, is left out, and the server's log says why.
  `disabledDesigns` switches designs off.

## Who is protected

| Shelter | It protects | While |
|---|---|---|
| A bunker's core | everyone **inside the bunker's space**: from its floor to its roof (an underground one, to the hatch), wall to wall, turned the way it was built | its HP is above 0 |
| A lone Shelter | everyone within **6 blocks** of it (`standaloneRadius`) | its HP is above 0 |

**What a spacequake does now:** the blast still happens, but **what's inside a shelter's space is spared**: its crater is carved
around the bunker and stops at its walls, and nobody sheltering inside is hurt. Every shelter it reaches loses 300 HP. Ride one
out inside your bunker for "Weathered It".

> This is a change. Before, any Shelter within reach stopped the whole spacequake, crater and blast, for everyone. To keep that,
> set `wholeQuake = true` (the shelter still loses HP).

## HP and what wears it down

| What | HP lost | Gamerule |
|---|---|---|
| A spacequake that reaches it | 300 | `bunkerDamage` |
| An explosion | 4 for each of the bunker's blocks it would have broken, at most 150. **The blocks hold.** | `bunkerWalls` |
| Mining a Bunker Wall or Bunker Glass of the bunker | 40. Its walls also mine **8 times slower**. Its owner mines them at the normal speed and for free. | `bunkerWalls` |
| A DEM raid on someone sheltering inside (or on a Base Core inside it) | DEM's strike team breaks in first: they close in on the bunker and strike its core as they would a Base Core (a Bandersnatch 4, a Nibelcol 2, an Adeptus 8, a named one 20) | `bunkerSieges` |
| An AST raid on a spirit sheltering inside | each wizard within 16 blocks of the bunker: 3 a second; the others close in | `bunkerSieges` |

With `bunkerDamage` off, shelters never lose HP. At 0 its owner is told: "Your Pillbox is broken (a spacequake)! It protects
nothing until you repair it."

**HP:** a bunker's comes from its design (800 to 3,000); a lone Shelter has 500. `hpPercent` scales them all.

## Repairs

- **Repair materials,** in its slot (a hopper can fill it) or used on it by hand: an iron ingot 20 HP, a steel ingot 50, obsidian
  30, an iron block 180, a steel block 450. In the slot it uses one a second. By hand it uses one; **sneak** to use as many as it
  needs. "Patch Job" for the first repair.
- **FE,** from cables: 10 HP a second at 250 FE each. It holds 100,000 FE.
- **Self-repair:** 10 HP a minute, once it hasn't been damaged for 5 minutes (gamerule `bunkerSelfRepair`). Never from 0: a broken
  shelter needs a hand.

**Its window** (right-click the core): HP, power, what it protects ("Protects its 15x13x7 bunker", or "Protects all within 6
blocks"), the self-repair ("starts in 3:12", "10 HP a minute", "not once broken"), and its status: Intact, Damaged, Repairing or
Broken.

## Settings

**Gamerules** (per world, all on by default):

| Gamerule | Off |
|---|---|
| `bunkerKits` | Bunker Kits build nothing |
| `bunkerDamage` | shelters never lose HP |
| `bunkerWalls` | explosions break bunkers like anything else, and their walls mine as usual |
| `bunkerSieges` | raids ignore bunkers and come for whoever is inside as usual |
| `bunkerSelfRepair` | shelters don't mend themselves |

**Config** (`config/datealive-server.toml`, or a world's own `serverconfig/datealive-server.toml`). Each setting has its comment
in the file.

| Section | Settings (defaults) |
|---|---|
| `[bunkers.build]` | `enabled` true, `disabledDesigns` (none; by id or bare name: `"foxhole"`), `consumeKit` true, `maxDistance` 24, `maxOffset` 16, `replaceHardness` 30 (tenths: stone, deepslate and ores, not obsidian), `clearFluids` true, `skipBlocked` false, `dropReplaced` false, `blocksPerTick` 0 (all at once), `previewSeconds` 60, `maxPerPlayer` 3 (0: no limit) |
| `[bunkers.core]` | `standaloneRadius` 6, `standaloneHp` 500, `hpPercent` 100, `regenPerMinute` 10, `regenDelayMinutes` 5, `fePerHp` 250, `feRepairPerSecond` 10, `capacity` 100000, `maxInput` 1000, `zoneMargin` 0 (blocks added round a bunker's space), `repairMaterials` ("20 minecraft:iron_ingot", "50 datealive:steel_ingot", "30 minecraft:obsidian", "180 minecraft:iron_block", "450 datealive:steel_block"), `wholeQuake` false |
| `[bunkers.damage]` | `spacequake` 300, `explosionPerBlock` 4, `explosionMax` 150, `mining` 40, `wallMiningPercent` 800, `ownerExempt` true, `demStrikePercent` 100, `astStrike` 3, `astRange` 16 |

NeoForge sends this file to each player who joins, so the picker and the windows show the server's numbers. It holds no keys.

### Recipes (crafting table)

| Block or item | Recipe |
|---|---|
| **Bunker Wall** (8) | 8 stone bricks round a steel ingot |
| **Bunker Glass** (4) | 4 glass round iron bars |
| **Small Bunker Kit** | 7 Bunker Wall, a Spacequake Shelter, an iron door |
| **Medium Bunker Kit** | a Small Bunker Kit, 5 Bunker Wall, a Bunker Glass, 2 steel blocks |
| **Large Bunker Kit** | a Medium Bunker Kit, 4 steel blocks, 2 Realizer Circuits, 2 Bunker Wall |

Bunker Wall and Bunker Glass need an iron pickaxe.

## Install

1. Copy `src/` over your project (the Java files and the resources).
2. Run `gradlew build`, then start the game once: `config/datealive-server.toml` gets the new `[bunkers]` section.

There's nothing to delete. The language file and the two block tags are replaced with versions that have the new lines.

- **The Shelter's own look stays.** `SpacequakeShelterBlock` was rewritten, but it still has no block-state properties, so your
  shelter's block state and model files keep working. I didn't make a model or texture for it (the pictures use a stand-in). If it
  has none, say so and I'll make one.
- **Existing worlds:** break any Shelter placed before this update and place it again. That makes it a Shelter Core (with HP,
  its window, and you as its owner); until then the game may not count it as a shelter.
- **Known limit:** a lone Shelter broken and placed again comes back at full HP (its HP isn't kept on the item).

### What's in it

- **New code (13 files):**
  - Plain Java, testable on its own: `Bunker` (the designs and their checks, turning blocks and cells, planning a build, what's in
    the way, HP and repairs, the picker's layout) and `BunkerDesigns` (the design list)
  - The server: `BunkerService` (reading the designs, building, who's protected, spacequakes, explosions, mining, sieges),
    `ShelterCoreBlockEntity` (HP, repairs, the window), `BunkerData` (who has which shelters, saved with the world),
    `BunkerWallBlock`, `BunkerKitItem`
  - Network messages (game data only): `OpenBunkerKitPayload`, `BuildBunkerPayload`, `BunkerDesignsPayload`
  - The client: `BunkerClient` (the picker's state), `BunkerScreen` (the picker), `BunkerPreviewRenderer` (the ghost)
- **Changed code (13 files):**
  - `SpacequakeShelterBlock`: now the Shelter Core (a block entity, the window, repairs by hand, the limit)
  - `DateALiveMod`: the gamerules, blocks, items and block entity
  - `DateALiveConfig` (the `[bunkers]` section), `ConfigSplit` (`[bunkers]` goes in the server file), `ModAdvancements`
  - `PowerBlockEntity`, `PowerScreen`, `PowerCapabilities`: the Shelter's window, and cables and hoppers reaching it
  - `SpacequakeEvents` (the crater spares shelters' insides; shelters lose HP), `SpacequakeWarnings` (who counts as sheltered)
  - `DemRaidService`, `AstRaidService` (sieges), `KeybindHandler` (the three messages)
- **Resources (35 files):**
  - the eight designs (`data/datealive/bunker_designs`)
  - block states, models and loot for Bunker Wall and Bunker Glass; their textures; models and textures for the three kits
  - 5 crafting-table recipes; the pickaxe and iron-tool tags
  - three advancements: "Duck and Cover" (build a bunker), "Weathered It" (ride out a spacequake inside one) and "Patch Job"
  - the language file, with 23 new lines (the gamerules' names and descriptions in the world options among them)

## Pictures

These are my mocks, not screenshots. Vanilla blocks (doors, ladders, lanterns, beds, chests) are simple stand-ins, and so is the
Shelter Core's look.

- `bunker_designs.png`: all eight designs, cut open through their core, from their own design files.
- `bunker_crater.png`: a Pillbox after a spacequake: the crater stops at its walls.
- `bunker_preview.png`: the ghost preview of a Blast Dome, its space in cyan and a chest in the way in red.
- `bunker_picker_and_window.png`: the picker with three kits, and the Shelter's window (damaged, repairing, broken), drawn from
  their own layout code.
- `round25_textures.png`: the new textures.

## Testing

- **New checks: 464**
  - **The rules (254):**
    - each design: read, checked, its numbers, reachable from outside, its core inside its space, its hatch or stairs where you
      click; what `problems` catches (short rows, unknown blocks, no core, two, a sealed core, a bad tier, anchor or ground)
    - turning block states (facings, axes, signs, fence sides) and cells; planning a build at each turn and move; the protected
      space turning with it; boxes meeting; what's in the way; moves kept in bounds
    - HP, mending, FE and material repairs, explosions, mining, DEM's strikes
    - the picker: every button inside the window and apart, every label, name, info line, floor label and description fitting,
      at every turn and the furthest moves
    - the design list: sorting, broken designs left out with their problems, the client's own list, switching designs off
    - all 33 settings: in the server file, defaults matching the rules, each read into its own place and only there
    - every resource, and the code's registrations, messages and hooks
  - **On a stand-in world, with the real classes (210):**
    - the designs read through the reload listener, sent to players and back; every block they use exists
    - building each design (every block where the plan puts it, the core set up, the kit used, counted, the advancement),
      turned and moved; every refusal; `skipBlocked`, `consumeKit`, creative, `blocksPerTick`, `dropReplaced`, water, hard blocks,
      a machine put down mid-build
    - who's protected: every block of a Command Bunker's inside and a step outside it, a Deep Vault from floor to hatch, lone
      cores and their radius, broken cores, the limit, breaking one
    - a real spacequake beside a Pillbox (the crater around it, every block of it still standing, its HP, the advancement),
      `wholeQuake`, the gamerules
    - explosions, mining (speed, cost, owner, creative), repairs (slot, FE, self-repair, by hand, sneaking), sieges by the AST and
      by a real DEM raid, the window, saving, the kit's facing, the picker's buttons
- **Planted bugs:** 125 deliberately planted bugs were all caught. The first run missed 3, and each showed a real gap, so I added
  checks: the core's colour on the map must be its own, a machine put down while a bunker is being built is never replaced, and
  the Shelter's window text must fit.
- **Older checks:** all 12,333 checks in 33 suites still pass. A round-20 check that a nearby Shelter stops a whole
  spacequake now runs with `wholeQuake` on; checks on the settings files, a window list and a few source lines now know the new
  section and blocks.
- **Compiling:** everything compiles with no warnings against my stand-ins for Minecraft and NeoForge, and all 382 Java
  files in the finished project parse.
- **Problems the tests turned up, all fixed:**
  - "Fwd" moved the bunker toward you (its front faces you); it now pushes it away
  - a few of the picker's lines were too wide (the floor label, the move, the longest design name, now "Sunken Bunker"), and a
    long description touched the warning under it
  - the preview's message was too long for the action bar on a small screen
  - the Shelter's power bar label didn't fit beside big numbers, and a broken shelter's window said it was mending itself
  - the map marked the block you clicked on the wrong floor for underground designs
- **Not run in game:** it still needs a real build.

## Things to check in game

1. Craft a Small Bunker Kit and right-click grass: the picker. Flip floors with `<` `>`; turn it; move it (Fwd away from you).
2. Preview: the ghost, the cyan outline, and a chest you've put in the way boxed in red. Build is refused; move it and build.
3. Build each design once (a Large kit in creative): they stand where the preview showed, turned the right way; doors, ladders,
   stairs and beds face the right way and work.
4. Right-click the core: its window. Put iron ingots in its slot after hitting it with TNT outside: they're used one a second.
5. Stand inside a bunker and summon a spacequake next to it: the crater stops at the walls, you're unhurt, the core loses 300 HP,
   and "Weathered It". Stand just outside: you're not protected.
6. Set `wholeQuake = true`: a Shelter in reach stops the whole spacequake, as before.
7. TNT against a bunker wall: the wall holds, the core pays. Mine a wall as someone else: slow, and it costs HP.
8. `/demthreat <you> set 35` while inside a bunker: DEM's units gather round it and strike it, not you.
9. Place a Shelter on its own: "Everyone within 6 blocks". A fourth shelter pops back out. In an old world, break and replace a
   Shelter placed before the update: it gets its window and HP.
10. Each gamerule off: it does what it says.
11. Each GUI scale: nothing in the picker or the window overlaps or runs off the edge.
