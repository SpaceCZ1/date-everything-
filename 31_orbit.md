# Date A Live: orbit (part 1 of 3: the asteroid field, its ores, and getting there)

There's now an **orbit** above the world: an **asteroid field** in endless night, with the stars all round. Get there in a
**Realizer Shuttle** you build on an **Orbital Launch Pad** and fly yourself: a one-seat **Ratatoskr Pod** or a three-seat **DEM
Drop-Cruiser**. Climb past height **400** over the overworld and it **burns Condensed Reiryoku Cells to break orbit**, coming out
right above where you left. Fly down out of the bottom of the field and you're back over the same spot on Earth.

The field has **rocky** asteroids (iron and copper), **icy** ones (packed ice with blue ice inside), **dense metallic** ones whose
cores hold **Exospheric Realizite (Asteroid Core Ore)**, and **hollow crystalline** ones lined inside with **Zero-G Monocrystal**.
Very rarely, a **Spacequake Fissure** sits on top of one.

Up there it's breathable for now. Vacuum, low gravity, solar flares and derelicts come in part 2; the Zero-G Foundry, the new
custom CR-Unit tier, Monocrystal cyberware and the uplink come in part 3.

Three gamerules and a new `[orbit]` section of the server settings (55 settings) change all of it.

## How it goes

1. **Make the parts on Earth.** Nothing for the first launch needs anything from orbit:
   - **Launch Pad** (8 from steel, iron and redstone): you need 25, for a **5×5 square right beside** the console, centred on it.
   - **Launch Control** (steel, glass panes, Realizer Circuits, a diamond and a redstone block): the pad's console. It takes FE.
   - **Shuttle Hull Plating** (4 from steel and iron), **Heat Shield Tiles** (4 from clay, nether bricks and obsidian), a
     **Shuttle Energy Core** (steel, circuits, redstone blocks and a diamond block), and **Flight Thrusters III** (the CR-Unit
     module).
   - A **Reiryoku Condenser** (steel, glass, circuits, a Reiryoku Container and a blast furnace) and **Empty Reiryoku Cells** (4 from
     iron, glass and lapis).
2. **Fuel.** Put full Reiryoku Containers and empty cells into the condenser and give it FE. Two full containers make one
   **Condensed Reiryoku Cell** (2,000 Reiryoku and 40,000 FE, in 10 seconds). The containers come back out empty.
3. **Build.** Open Launch Control and put the parts in. **Design** switches between the pod and the cruiser; the lines under the
   power bar say what's still missing. **Build** (200,000 FE) and the shuttle appears on the pad, facing away from the console.
4. **Charge and fuel.** A shuttle parked on the pad charges from the console (5,000 FE a tick) and takes on the cells you put in
   its cell slot, one every half second. Its spent cells come back out. **Strip** takes a parked, empty shuttle apart again:
   its parts and cells go back into the console, and its cargo drops.
5. **Fly.** Right-click a shuttle to board (the first aboard flies it). Forward and sideways are as on foot; **jump climbs,
   sprint dives**. Flying uses its battery; with the battery flat it slowly sinks. The pilot sees the gauge above the hotbar:
   `Battery 64% · Cells 1/2 · Alt 318 (orbit at 400)`. **Sneak-right-click** for its cargo (a row in the pod, three in the cruiser).
6. **Break orbit.** Climb past 400. The pod burns 1 cell, the cruiser 2. Without enough it's pushed back down and you're told
   once. Everyone aboard comes along and is back in their seat a moment later.
7. **In orbit:** you arrive at height 260, above the field (it spans about 24 to 240). Fly down below height 8 to go home: you
   come out at 340 over the same spot. Anyone who falls out of the field without a shuttle falls to Earth from 340 too.
8. **Mine.** Exospheric Realizite needs a **diamond pickaxe**. It drops **Raw Realizite** (1 to 2, more with Fortune; Silk Touch
   gives the ore). Blast Raw Realizite into a **Realizite Ingot**. Two ingots, two steel ingots and a Realizer Circuit make two
   **Adeptus-Grade Alloy**. The alloy and the shards are materials for part 3.
9. **Monocrystal** is fragile and only forms in vacuum. Mined, a cluster gives 2 to 4 **Monocrystal Shards** (Silk Touch: the
   cluster). A cluster placed anywhere but orbit fractures within 3 seconds, leaving one shard.
10. **Advancements:** "Realizer Shuttle" (build one), "Above the Sky" (reach orbit) and "Heart of the Rock" (mine Realizite).

## The shuttles

| | Ratatoskr Pod | DEM Drop-Cruiser |
|---|---|---|
| Seats | 1 | 3 |
| Cargo | 9 slots | 27 slots |
| Parts | 8 plating, 2 Flight Thrusters III, 2 heat shield tiles, a core | 20 plating, 4 thrusters, 4 tiles, a core |
| Hull (health) | 60 | 140 |
| Battery | 200,000 FE | 500,000 FE |
| Cells carried / burned to break orbit | 2 / 1 | 4 / 2 |
| Top speed | 1.2 blocks a tick | 0.85 blocks a tick |
| FE a tick: idle, plus at full thrust | 10 + 60 | 20 + 140 |

They don't take fall damage and never despawn. A destroyed shuttle drops its cargo, half its plating and half its tiles (not its
core).

## Settings

### Gamerules

All `true` by default:

| Gamerule | Off means |
|---|---|
| `orbitTravel` | shuttles fly, but never leave their world (and nobody falls out of orbit to Earth) |
| `shuttleFuel` | shuttles fly without using their battery, and break orbit without burning cells |
| `shuttleDamage` | shuttles can't be hurt (only `/kill`) |

### `[orbit]` in `config/datealive-server.toml`

The server file is sent to every player's game, so nothing secret belongs in it. It has none.

| Section | Settings (defaults) |
|---|---|
| `[orbit.field]` (11) | `cell` 40, `densityPercent` 35, `minRadius` 4, `maxRadius` 14, `minY` 24, `maxY` 240, `roughnessPercent` 25, `rockyWeight` 50, `icyWeight` 20, `metallicWeight` 20, `crystallineWeight` 10 |
| `[orbit.ores]` (6) | `corePercent` 45, `realizitePercent` 30, `ironPercent` 3, `copperPercent` 4, `clusterPercent` 30, `fissurePerMille` 15 |
| `[orbit.travel]` (6) | `launchAltitude` 400, `arrivalY` 260, `reentryY` 8, `returnY` 340, `fallToEarth` true, `scalePercent` 100 |
| `[orbit.pod]`, `[orbit.cruiser]` (11 each) | `hull`, `thrusters`, `shields`, `hullHp`, `battery`, `cellCapacity`, `orbitCells`, `speedPercent`, `accelPercent`, `idleFe`, `thrustFe` (the table above) |
| `[orbit.pad]` (5) | `capacity` 2,000,000, `maxInput` 20,000, `assembleFe` 200,000, `chargePerTick` 5,000, `anyoneBoards` true |
| `[orbit.condenser]` (5) | `capacity` 200,000, `maxInput` 2,000, `reiryokuPerCell` 2,000, `fePerCell` 40,000, `seconds` 10 |

The field's shape is fixed when its chunks are made, so changing `[orbit.field]` or `[orbit.ores]` only changes chunks not yet
made. `scalePercent` 800 makes orbit eight times wider than the world below, like the Nether the other way round.

## Install

1. Copy `src/` over your project (the Java files and the resources).
2. Run `gradlew build`, then start the game once: `config/datealive-server.toml` gets the new `[orbit]` section.

There's nothing to delete. The language file and three block tag files (`mineable/pickaxe`, `needs_iron_tool`,
`needs_diamond_tool`) are replaced with versions that keep every old line and add the new ones. The orbit is a dimension in the
mod's data (`data/datealive/dimension/orbit.json`), so existing worlds get it too.

### What's in it

- **New code (8 files):**
  - `Orbit`: plain Java, testable on its own. It has the field (where asteroids are, their kinds, shapes and insides, the
    clusters' facing, the fissures), the crossing heights, the designs and their parts, flying and its FE, the pad's shape, the
    console's and condenser's windows and states, and the gauge.
  - `AsteroidFieldGenerator`: the orbit's chunk generator (`datealive:asteroid_field`), filling each chunk from `Orbit`.
  - `MonocrystalClusterBlock`: grows out of the block behind it; fractures out of orbit.
  - `ShuttleEntity`: both shuttles: riding, flying, the battery and cells, cargo, damage, saving, its GeckoLib animations.
  - `OrbitService`: crossing to orbit and back with the passengers, falling out of the field, the Realizite advancement.
  - `LaunchControlBlockEntity`, `ReiryokuCondenserBlockEntity`: the two machines.
  - `OrbitClient`: the shuttles' looks, the pilot's up and down keys, and the orbit's sky (stars, no clouds).
- **Changed code (7 files):**
  - `DateALiveMod`: the dimension's key, the chunk generator, 7 blocks, 16 items, 2 machines, 2 shuttles and their attributes,
    3 gamerules
  - `DateALiveConfig` (the `[orbit]` section), `ConfigSplit` (it goes in the server file), `ModAdvancements`
  - `PowerBlockEntity` (the two machine kinds), `PowerScreen` (their windows), `PowerCapabilities` (cables reach them)
- **Resources (90 files):**
  - the orbit: its dimension, dimension type and biome
  - 7 blocks (states, models, textures), 9 items, the two shuttles (GeckoLib models, animations, textures and glow masks)
  - loot tables, 10 recipes, 3 tag files, 3 advancements, the language file (30 new lines)

## Pictures

- `orbit_field.png`: a patch of the asteroid field, generated from `Orbit` itself, two asteroids cut open, a pod among them.
- `orbit_launch_pad.png`: a launch pad with its console and a condenser, a pod and a cruiser on their pads.
- `orbit_windows.png`: Launch Control (ready, missing parts, a pod docked) and the condenser at work, and the pilot's gauge.
- `round28_textures.png`: the new textures, and both shuttles front and back.

They're my mock-ups, not screenshots. The windows' texts come from the real code.

## Testing

- **New checks: 383**
  - **The rules (225):**
    - the field: how full it is, where asteroids sit (in their cells, at the field's heights), sizes, the same field for the same
      world, every chunk finding every asteroid that reaches into it, the rough surface and its noise
    - the kinds by their weights; what's inside each (iron and copper, the ice's layers, Realizite only in the core, the hollow
      and its shell); the clusters (lining the shell, facing in, rock behind each); the fissures (rare, only on rock, on top)
    - crossing both ways, the scale; the designs, their parts and what's missing; flying (speed, turning, strafing, diagonals,
      up and down, hovering, sinking), its FE, how far a battery goes
    - the pad on each side (and one block short), the windows' slots, buttons, lines (wrapped between parts) and states; the
      condenser's states
    - all 55 settings: in the server file, defaults matching, each read into its own place and only there
    - every resource (the dimension, models and textures, loot, recipes and that the first launch needs nothing from orbit,
      tags, advancements, lang, the shuttles' bones and animations), and the code's hooks read as text
  - **On a stand-in world, with the real classes (158):**
    - the generator filling chunks: every block as `Orbit` says, whole across chunk edges, nothing else, heightmaps, the
      clusters' facing, fissures on rock, its seed, its empty base columns, the world's floor
    - Monocrystal: placing, needing rock behind, fracturing on Earth (a shard left), lasting in orbit, breaking off
    - the condenser: what it takes, drawing in containers, each state, a cell, its cost, its window's numbers, saving
    - Launch Control: finding its pad, each refusal (no pad, blocked, parts, power), building each design, charging and fuelling,
      spent cells out, Strip (and not with someone aboard), saving, a pad on another side
    - the shuttles: boarding, seats, cargo, owners only; flying's battery, the gauge, sinking, hovering, the keys, each gamerule;
      breaking orbit and coming back with everyone aboard, not enough fuel, someone who left, the scale, the Nether; falling out
      of the field; damage and wreckage; saving
    - the windows' buttons, lines, bars and states
- **Planted bugs:** 201 deliberately planted bugs (each rule, number, shape, state, refusal, hook, setting and resource broken in turn) were all caught. The first run missed 10; I added checks for those and ran them all again.
- **Older checks:** all 13,383 checks in 39 suites still pass. The settings-file check knows the new section; the
  windows check knows the two new machines.
- **Compiling:** everything compiles with no warnings against my stand-ins for Minecraft and NeoForge, and all 398 Java
  files in the finished project parse.
- **Problems found along the way, all fixed:**
  - an asteroid near a chunk's edge could be cut off flat where its rough surface reached into the next chunk
  - Monocrystal at the shell's very edge had nothing behind it, so it would break off as soon as anything nearby changed
  - the field's top layer of cells was never used
  - the console's and the condenser's lines ran past the window's edge, and "Needs …" could break in the middle of "3 shield
    tiles"
  - a cell took four full Reiryoku Containers; it's two now

## Things to check in game

1. Build a 5×5 of Launch Pads with Launch Control in the middle of one edge, feed it FE: "Needs …". Put a pod's parts in: "Ready".
   Build: a Ratatoskr Pod on the pad.
2. Fill a few cells in a Reiryoku Condenser, put them into the console's cell slot: the parked pod takes 2, and charges.
3. Board it (right-click), fly: forward, sideways, jump up, sprint down; the gauge above the hotbar. Sneak-right-click: cargo.
4. Climb past 400: orbit, back in your seat, a cell burned. Look around: stars, asteroids, no clouds, no dark ground.
5. Find a dense metallic asteroid (dark, metal-flecked), dig to its core with a diamond pickaxe: glowing Realizite. Blast it.
6. Find a crystalline one and break in: clusters line the hollow. Take one home with Silk Touch and place it: it shatters into a
   shard in 3 seconds.
7. Fly down out of the field: back over Earth at 340, near where you left. Step off a shuttle in orbit below height 8: you fall
   to Earth.
8. A cruiser with three friends: everyone goes up and comes back down together.
9. `/gamerule shuttleFuel false`, `/gamerule orbitTravel false`, `/gamerule shuttleDamage false`: each does what it says.
