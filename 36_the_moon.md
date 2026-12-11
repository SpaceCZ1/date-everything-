# Date A Live: the Moon (part 1)

The Moon is a new world above orbit:

- **Pale regolith and impact craters** under a pitch-black sky, with Earth hanging still in it.
- **Low gravity**, about a fifth of Earth's: big jumps and slow falls.
- **No ores and no metals**, only crashed DEM ships to salvage.
- **DEM's Hidden Lunar Ark:** one huge base in one giant crater, the only one on the Moon.

You get there with an **Adeptus Lunar Booster** fitted to your shuttle. Once you've placed a **Ratatoskr Beacon** on the Moon,
your next trips need no booster and land at the beacon.

This is part 1. The Ark's throne stands empty for now: Isaac Westcott comes next round, with the boss fight and the two
ultimate unlocks.

## Getting there

1. **Craft an Adeptus Lunar Booster** from orbit's materials (recipe below).
2. **Fit it to your shuttle:** hold it and use it on the shuttle (a pod or a cruiser). The shuttle keeps it until it's used.
3. **In orbit, fly up past height 300.** The shuttle burns its fuel cells, the same as breaking orbit (1 for a pod, 2 for a
   cruiser), uses up the booster and takes everyone aboard to the Moon.
4. **You land at height 180**, at a quarter of your orbit coordinates. For example, leaving orbit at 1000, -400 brings you to
   250, -100. You're told where the Ark lies: "DEM's Ark lies 420 blocks north-east."

Without a booster or a beacon the shuttle won't go: it's pushed back down and you're told why. It also won't go without
enough fuel cells, and then it keeps its booster. Once a trip is possible, the pilot's gauge shows "(Moon at 300)"; on the Moon it shows "(orbit at
300)".

### The Ratatoskr Beacon

- Place it on the Moon and it lights up. From then on, whenever you fly a shuttle out of orbit past 300, it needs no booster.
  It lands right above your beacon, and a booster on board is kept for another time.
- It counts for **the pilot**, so your beacon works in a friend's shuttle too. A shuttle flying out with nobody aboard goes to
  its owner's beacon.
- With several beacons, the first one you placed is used. Breaking a beacon takes it off your list.
- It needs no power. On Earth or in orbit it does nothing, and its status says so (right-click it).

### Going home

On the Moon, fly up past 300 and you're back in orbit at height 240, at four times your Moon coordinates. You need no fuel and
no booster for this, and it works even with `moonTravel` off, so nobody is ever stranded.

## Living there

- **Low gravity:**
  - Gravity is a fifth of Earth's.
  - A jump goes about 5.5 blocks high (1.25 on Earth, 2.2 in orbit).
  - Falls hurt a quarter as much.
  - Knockback carries 1.5 times as far.
  - Arrows and dropped items fall slowly.
  - The Zero-G Legs implant keeps you steady against knockback, as in orbit.
- **No air:** the Moon is a vacuum, with the same rules as orbit. Your air bar runs down unless something gives you air: a
  sealed CR-Unit, an Astral Dress, a Territory, a sealed room with an Atmosphere Generator (they work on the Moon), or Vacuum
  Lungs to make it last.
- **Always day:** the sun never sets on the land, and the sky is black with stars, the sun, and Earth hanging in the same place.
  There's no rain, no fog, no clouds, and you can't sleep there.
- **Nothing spawns by itself.** The only enemies are the DEM guards at crashed ships and the Ark.

## The land

- **Lunar Regolith** (pale) and **Mare Regolith** (dark, the maria) lie three blocks deep over **Lunar Rock**, with bedrock at
  the bottom. Regolith takes a shovel and rock takes a pickaxe. There are **no ores and no metals**.
- **Craters**, 5 to 28 blocks round: mostly small ones, each with a bowl and a raised rim.
- **Crashed DEM ships** are scattered across it, in about half of the 192-block squares. They work like the DEM wrecks on
  Earth: a DEM core that calls guards when you come near, and cargo crates.

## DEM's Hidden Lunar Ark

- It's **480 blocks from the Moon's middle**, in a direction that's different in every world. It sits in a giant crater 180
  across and 24 deep, with a flat floor and a raised rim.
- From afar, all that shows over the rim is the red light on its **spire** (60 blocks above the crater floor). Your landing
  message tells you which way to go.
- **The hall:** a dome 60 across and 24 high, shelled in DEM hull with bands of light. It has one **gate** framed in light (no
  other way in), eight pillars, four cargo crates, and at its heart a dais with an **empty throne**.
- **Two hangars**, one on each side of the hall. Each has four cargo crates and a **DEM core** at its far end that calls the
  guards.
- Walking into the hall gives "The Hidden Ark".

## Advancements

| Advancement | How |
|---|---|
| **Escape Velocity** (after Above the Sky) | fit an Adeptus Lunar Booster to a shuttle |
| **One Small Step** (goal) | land on the Moon |
| **A Light to Come Home To** | place a Ratatoskr Beacon on the Moon |
| **The Hidden Ark** (challenge) | walk into DEM's Hidden Lunar Ark |

## Recipes

| Item | Recipe |
|---|---|
| Adeptus Lunar Booster | `RMR` / `HDH` / `RDR`: R Realizite Ingot, M Monocrystal Shard, H Heat Shield Tile, D Dense Asteroid Rock |
| Ratatoskr Beacon | ` L ` / `MCM` / `RRR`: L End Rod, M Monocrystal Shard, C Realizer Circuit, R Realizite Ingot |

## Settings

### Gamerules

| Gamerule | Default | What it does |
|---|---|---|
| `moonTravel` | true | false: shuttles can't leave orbit for the Moon (they can always come back) |
| `moonLowGravity` | true | false: Earth's gravity on the Moon |
| `moonVacuum` | true | false: air on the Moon |

Orbit's own gamerules (`orbitLowGravity`, `orbitVacuum`) don't affect the Moon, and the Moon's don't affect orbit.

### `[moon]` in `config/datealive-server.toml` (29 settings)

The server file is sent to every player's game, so nothing secret belongs in it. It has none.

The land, the Ark and the ships are fixed when their chunks are first made. Changing those settings only changes chunks made
afterwards.

| Section | Setting | Default | |
|---|---|---|---|
| `[moon.moonTravel]` | `leaveOrbitY` | 300 | past this height in orbit: to the Moon |
| | `arrivalY` | 180 | where you come out on the Moon |
| | `returnY` | 300 | past this height on the Moon: back to orbit |
| | `orbitArrivalY` | 240 | where you come out in orbit |
| | `scalePercent` | 25 | orbit's coordinates to the Moon's |
| | `maxLanding` | 4000 | no landing further than this from the Moon's middle |
| | `boosterUsedUp` | true | false: the booster is never used up |
| `[moon.lowGravity]` | `lowGravity` | true | |
| | `gravityPercent` | 20 | |
| | `fallDamagePercent` | 25 | |
| | `jumpPercent` | 115 | |
| | `knockbackPercent` | 150 | |
| | `thingsPercent` | 20 | how hard arrows and drops fall |
| `[moon.land]` | `baseY` | 64 | the plains' height |
| | `hillsHeight` | 5 | |
| | `craterCell` | 64 | at most one crater in each square this wide |
| | `craterChancePercent` | 60 | |
| | `craterMinRadius`, `craterMaxRadius` | 5, 28 | |
| | `marePercent` | 35 | roughly how much is dark maria |
| `[moon.lunarArk]` | `distance` | 480 | from the Moon's middle |
| | `craterRadius` | 90 | keep it 80 or more: the Ark reaches 54 blocks from its middle |
| | `craterDepth` | 24 | |
| `[moon.crashedShips]` | `cell` | 192 | at most one ship in each square this wide |
| | `chancePercent` | 50 | |
| | `minLength`, `maxLength` | 13, 25 | |
| | `crates` | 3 | |
| | `clearOfArk` | 60 | how far from the Ark's crater they keep |

## Install

1. Copy `src/` over your project (the Java files and the resources).
2. Run `gradlew build`, then start the game once: `config/datealive-server.toml` gets the `[moon]` section.

There's nothing to delete. The language file and the pickaxe tag are replaced with versions that keep every old line and add the
new ones. There's also a new shovel tag, which adds to vanilla's.

### What's in it

- **New code (6 files):**
  - `Moon` (plain Java, testable on its own): the trip, the gravity numbers, the land, craters, maria, the crashed ships, the
    Ark's layout and the sky's stars
  - `LunarSurfaceGenerator`: the Moon's land, the Ark and the ships, chunk by chunk
  - `MoonService`: the trip, where gravity and air hold, the Ark's place
  - `MoonData`: everyone's beacons, saved with the world
  - `RatatoskrBeaconBlockEntity`
  - `MoonClient`: the sky
- **Changed code (7 files):**
  - `ShuttleEntity`: the booster (fitted, saved, dropped when the shuttle is wrecked) and the Moon crossing
  - `OrbitLifeService`: gravity, knockback and air on the Moon too
  - `AtmosphereBlockEntity`: works on the Moon
  - `DateALiveMod`: the Moon, its land, blocks, beacon, booster and gamerules
  - `DateALiveConfig`, `ConfigSplit`: `[moon]`, in the server file
  - `ModAdvancements`: 4 advancements
- **Resources (39 files):**
  - the Moon's dimension, its type and biome
  - the three blocks and the beacon (states, models, textures)
  - the booster's look, and Earth for the sky
  - recipes, loot, the pickaxe and shovel tags
  - 4 advancements, the language file (19 new lines)

### About the sky

The Moon's sky is drawn by the mod itself, through NeoForge's sky hook. This is the first time the mod draws something like this,
so if the sky looks wrong in game (Earth missing or in the wrong place, stars flickering, the sky not black), tell me what you
see and I'll fix it.

## Testing

- **New checks: 186**
  - **The rules (101):**
    - the trip: crossing both ways at their heights; the refusals in order; when the booster's spent; landing and coming home
      (scaled, kept in bounds, odd settings); compass directions; the landing message
    - gravity: the Moon's numbers, a jump about 5.5 blocks high (Earth 1.25, orbit 2.2)
    - the land: craters (how often, how big, where, smooth rims), the Ark's crater (flat floor, wall, rim, no small craters
      denting it), the land's range elsewhere, the maria, the columns
    - the crashed ships: how often, inside their square, clear of the Ark, found from any chunk they reach
    - the Ark: its size, its parts (deck, dais, throne, spire, gate, crates, cores, lights), east and west alike, and walking
      it: from the gate to the throne and into both hangars, with no other way in; its four ways round
    - the sky's stars; all 29 settings (in the server file, each read into its own place and only there)
    - the resources (the Moon's dimension, type and biome; the textures; Earth; the beacon's lamp; loot, recipes, the tags, the
      advancements, the language), and the code's hooks read as text
  - **On a stand-in world, with the real classes (85):**
    - the land generated chunk by chunk: the columns, the heightmaps, no ores in 25 chunks, the game's own way of filling a
      chunk, the settings
    - the Ark generated exactly as its layout says (over 20,000 places, in a world where it's turned a quarter), its 2 cores and
      12 crates, the throne, the gate, the spire's light; dug into the crater's wall when the crater's smaller
    - a crashed ship, every hull block where its layout (turned) puts it
    - the booster: fitted (one used, none in creative, not twice), saved, dropped from a wreck
    - the trip: refused and pushed back (told every two seconds), with a booster (spent, cells burned, landed, told where the
      Ark is, seated again), short of fuel, with her beacon (no booster needed; kept if aboard), someone else's beacon, her
      beacon in a friend's shuttle, the gamerule, the settings, the gauge
    - home: always, even with the gamerule off
    - gravity, knockback, falling things; the air running out, each by its own gamerule; Atmosphere Generators
    - the beacon: lit and listed, on Earth nothing, broken, unowned, saved
    - walking into the Ark (once, only inside, only on the Moon); the sky (the stars, the sun, Earth, the drawing state put back)
- **Planted bugs:** 156 deliberately planted bugs (each rule, refusal, step of the trip, piece of the land, the Ark and the
  sky, hook, setting and resource broken in turn). The runs along the way missed 12 in all, and I added checks for every one.
  Some needed a world where the difference shows: an Ark and a ship turned a quarter, a chunk with both kinds of ground, a
  smaller crater. They're all caught now.
- **Older checks:** all 14,698 checks in 49 suites still pass. Three older suites got small updates for this round: the part-1
  settings check knows [moon], the orbit air check reads the new air test, and the uplink checks allow a section and
  advancements after theirs.
- **Compiling:** everything compiles with no warnings against my stand-ins for Minecraft and NeoForge; all 426 Java files
  in the finished project parse.
- **Found along the way:**
  - The settings' list for `[moon]` was made after the settings were built. The game would have crashed on start; the oldest
    tests caught it. Fixed.
  - The hall's shell blocked the way into the hangars. A test that walks from the gate to the hangars' cores found it. Fixed.
  - The bands of light inside the hall didn't match from one side to the other. Fixed.
  - A jump went 4.4 blocks high; I raised it to about 5.5 for the "massive jump" feel (`jumpPercent` 115).
  - A refused trip told the pilot every tick. It's every two seconds now.
  - Added: the pilot's gauge says where the Moon is (once she can go) and, on the Moon, where orbit is.

## Things to check in game

1. Fit an Adeptus Lunar Booster to a shuttle ("Escape Velocity"). In orbit, fly up past 300. You land on the Moon ("One Small
   Step") and are told where the Ark lies.
2. Look up: a black sky with stars, the sun and Earth. Jump: about 5 blocks. Watch your air bar.
3. Place a Ratatoskr Beacon (it lights up). Fly up past 300 back to orbit, then up past 300 again with no booster: you land above
   your beacon.
4. Follow the red light on the spire to the Ark. Walk in through the gate ("The Hidden Ark"), clear the hangars' guards and open
   the crates.
5. Find a crashed ship and clear it.

## Pictures

- `moon_map.png`: 1,280 blocks of the Moon around the Ark, drawn from the generator's own numbers.
- `lunar_ark.png`: the Ark from its own layout, whole and cut open.
- `moon_sky.png`: the view from the surface.

They're my mock-ups, not screenshots.
