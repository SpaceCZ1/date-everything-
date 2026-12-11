# Date A Live: orbit (part 2 of 3: living up there)

Orbit isn't breathable any more. In the open your **air bar** runs down in about **15 seconds**, then the **vacuum** hurts you
(a heart a second, through armour). **Gravity** up there is a quarter of Earth's, so you fall slowly, jump high and get knocked a
long way. Every **20 to 40 minutes** the sun throws a **solar flare**: a minute's warning, then 30 seconds that burn anyone in the
open. And the asteroid field now has **derelicts** in it: DEM satellites and wrecked cruisers, still guarded by what's left of
their **Bandersnatch**.

Part 3 brings the Zero-G Foundry, the new custom CR-Unit tier, Monocrystal cyberware and the uplink. The **DEM Data Cores**
you find in the derelicts are for that.

Three gamerules and five new sections under `[orbit]` in the server settings (39 settings) change all of it.

## Breathing

Each tick, the first of these that applies is where your air comes from. The line above the hotbar tells you which, once,
whenever it changes.

| Where | What it says | What it costs |
|---|---|---|
| Aboard a **shuttle** | "The shuttle's cabin holds air" | nothing |
| In a **sealed room** an **Atmosphere Generator** keeps | "A sealed room: air" | the generator's ice and FE |
| Under a **Territory Shield's dome** that's up | "The Territory Shield holds the air in" | nothing extra |
| In your **own Territory** (a Wizard with Territory Shielding running) | "Your Territory holds the air in" | 0.6 of its strength a second, and a point of heat |
| Within **3 blocks** of an ally whose Territory is up | "An ally's Territory holds the air in" | they pay for you too |
| In an **Astral Dress**, transformed (middle or high tier) | "Your Astral Dress keeps the vacuum out" | 1 Reiryoku every 5 seconds |
| In a **basic-tier** Dress | "Your basic dress only slows the vacuum" | the same Reiryoku; the air still goes, at a third of the speed |
| None of these | "Vacuum: no air" | 15 seconds of air, then a heart a second |

- Wherever there's air, your bar fills again, 5 a tick (full in 3 seconds).
- A **torn** Dress, or one with no Reiryoku left, does nothing. Nor does a Dress you aren't wearing transformed.
- Territory regrows by itself unless you've just been hit. A tier-1 Territory module (it regrows 0.5 a second) slowly loses
  ground to the vacuum, about 10 minutes from full. Tier 2 and 3 hold it as long as nothing hits you, and tier 3 can hold
  two people.
- Creative and spectator players don't need air. Under water, the game's own air bar runs as usual.
- Back on Earth, your orbit air is full again.

### The Atmosphere Generator

A machine (steel, glass, packed ice, a Realizer Circuit and a bucket). Put it **inside a closed room** in orbit and give it
**ice** and **FE**.

- It floods the room from its six sides. Walls, glass, any block you can't walk through stop the air; doors that are shut count,
  open ones don't. Air doesn't slip out through corners, only through a side.
- **Sealed:** everyone inside breathes. Its window shows the room's size, how long its air lasts, and the FE it uses.
- **A leak:** if the air can get out to open space (16 blocks from the generator in any direction), it's a leak. The window says
  **where the gap is** from the generator, e.g. "Leak: 3 east, 1 up, 2 south of it". It uses nothing while it leaks.
- **Too big:** it fills at most **2,048 blocks** of air.
- **Ice:** one block of ice keeps 100 blocks of room breathable for 5 minutes (a 342-block room: about 1½ minutes). Packed ice
  lasts 9 times as long, blue ice 81 times. It melts a block only when its air is under a minute's worth, so put a stack in.
- **FE:** 20 FE a tick, plus 10 for every 100 blocks of room (a 342-block room: 55 FE a tick). It takes 2,000 FE a tick and
  holds 200,000.
- It looks at its room again every 2 seconds, so a broken wall shows up quickly. On Earth it says it isn't needed and uses
  nothing.
- Your first breath in one gives the **Breathe Easy** advancement.

## Low gravity

Everything living in orbit has a quarter of its gravity, half the fall damage and three quarters of its jump strength (low
gravity alone would make jumps far too high). **Knockback is 2.5 times** as strong. Arrows, thrown things and drops keep 30% of
their gravity, so they drift a long way. Shuttles fly as before. On Earth, everything is as it was.

## Solar flares

- Every 20 to 40 minutes (the same times in the same world). A **yellow bar** at the top of the screen counts down the last
  minute: "☀ Solar flare in 0:47: get behind rock or indoors". Then the bar turns **red** for the 30 seconds of the flare.
- Each flare comes from one direction, somewhere between 15° and 60° above the horizon. **Rock or any solid block** between you
  and the sun, within 48 blocks, shades you. Indoors is fine; in the open you get **3 damage every 2 seconds**.
- What takes it instead of you: a **Territory Shield's dome** (its strength); your own **Territory** (3 points of strength a
  hit) and your CR-Unit heats up; riding a **shuttle** (its battery loses 10,000 FE a second if it's in the open).
- Everyone who was in orbit for a whole flare and is still alive at the end gets **Weathered the Storm**.
- **Solar panels** in orbit make 150% of their noon output all the time (no night, no air), and 300% during a flare.

## Derelicts

- About 1 in 40 of the field's empty cells (the 40-block spaces with no asteroid) holds a derelict. About a third are **wrecked
  DEM cruisers**, the rest **satellites**. They're only in cells with no asteroid, so the field you know from part 1 stays as it
  was. Chunks of the field made before this update don't get them.
- **A satellite:** a DEM hull bus with holes punched in it, two solar panel wings on iron struts (some broken short), an antenna,
  and a cargo crate on top. Its **DEM core** is inside.
- **A cruiser:** a DEM ship like the wrecks on Earth, floating, with its core and cargo crates.
- Both work like the wrecks on Earth: the core wakes **Bandersnatch remnants** in waves when you come near, and the crates stay
  locked until they're beaten. Beat a derelict's core in orbit for **Ghost Ship**. Its core drops what it does on Earth, plus 1 or
  2 **DEM Data Cores**.
- The solar panels on satellites work: break them and take them.

## Settings

### Gamerules

All `true` by default:

| Gamerule | Off means |
|---|---|
| `orbitVacuum` | orbit is breathable, as it was in part 1 |
| `orbitLowGravity` | normal gravity and knockback in orbit |
| `solarFlares` | no solar flares |

### Under `[orbit]` in `config/datealive-server.toml`

The server file is sent to every player's game, so nothing secret belongs in it. It has none.

| Section | Settings (defaults) |
|---|---|
| `[orbit.life]` (11) | `vacuum` true, `maxAir` 300 (ticks), `drainPerTick` 1, `refillPerTick` 5, `damage` 2, `basicDressPercent` 34, `dressReiryoku` 1, `dressEverySeconds` 5, `territoryPerSecond` 6 (tenths), `territoryHeat` 1, `territoryShare` 3 (blocks; 0: nobody shares) |
| `[orbit.atmosphere]` (8) | `capacity` 200,000, `maxInput` 2,000, `maxVolume` 2,048, `radius` 16, `baseFe` 20, `fePer100` 10, `roomPerIce` 100, `secondsPerIce` 300 |
| `[orbit.gravity]` (6) | `lowGravity` true, `gravityPercent` 25, `fallDamagePercent` 50, `jumpPercent` 75, `knockbackPercent` 250, `thingsPercent` 30 |
| `[orbit.flares]` (11) | `flares` true, `minMinutes` 20, `maxMinutes` 40, `warningSeconds` 60, `flareSeconds` 30, `damage` 3, `shadeRange` 48, `shuttleDrain` 10,000, `heat` 4, `solarPercent` 150, `flareSolarPercent` 300 |
| `[orbit.derelicts]` (3) | `generate` true, `perMille` 25, `cruiserPercent` 35 |

Damage is in whole points (2 is a heart). Derelicts are placed when chunks are made, so changing `[orbit.derelicts]` only changes
chunks not yet made. The derelicts' guards and the cores' and crates' loot use the DEM wrecks' settings (`[ships]`, `[loot]`).

## Install

1. Copy `src/` over your project (the Java files and the resources).
2. Run `gradlew build`, then start the game once: `config/datealive-server.toml` gets the five new sections under `[orbit]`.

There's nothing to delete. The language file, the `mineable/pickaxe` tag and the ship core's loot table are replaced with
versions that keep every old line and add the new ones.

### What's in it

- **New code (3 files):**
  - `OrbitLife`: plain Java, testable on its own. Where your air comes from, how it runs down and fills, the dress and
    Territory costs; the generator's room (its flood fill, leaks and where they are, too big), its FE and ice; low gravity;
    the flares (when, from where, cover, the bar); the derelicts (where, which kind, the satellites' shape).
  - `OrbitLifeService`: breathing each tick, low gravity and knockback, the flares (the bar, the burn, the advancement), the
    rooms the generators keep.
  - `AtmosphereBlockEntity`: the Atmosphere Generator.
- **Changed code (9 files):**
  - `DateALiveMod`: the generator, its block entity and item, the DEM Data Core, your air (saved, and sent to your game for
    the air bar), 3 gamerules
  - `DateALiveConfig` (the five sections), `ModAdvancements` (3 advancements)
  - `PowerBlockEntity` (the machine kind), `PowerScreen` (its window), `PowerCapabilities` (cables reach it)
  - `AsteroidFieldGenerator` (the derelicts), `SolarPanelBlockEntity` (orbit and flares), `ShipCoreBlockEntity` (Ghost Ship)
- **Resources (22 files):** the generator (states, 2 models, 4 textures, item model, loot, recipe, pickaxe tag), the DEM Data
  Core (item model, texture, the ship core's loot), the vacuum's and the flare's damage types and 2 damage tags (armour doesn't
  help; they don't push you), 3 advancements, the language file (18 new lines).

## Pictures

- `orbit_derelicts.png`: a satellite and a wrecked cruiser among asteroids, placed by the generator's own code.
- `orbit_sealed_room.png`: a sealed room with its generator, and one beside it with a block knocked out.
- `orbit_life_screens.png`: the generator's window (sealed, a leak, out of ice, too big), the flare's bar with the air bar,
  and what each kind of air says.
- `round29_textures.png`: the new textures.

They're my mock-ups, not screenshots. The windows' and bars' texts come from the real code.

## Testing

- **New checks: 245**
  - **The rules (136):**
    - where air comes from, in order; each dress, torn or out of Reiryoku; draining, filling, the basic dress's third; when
      the vacuum hurts and the dress pays
    - rooms: sealed and their size, a gap and where it is, corners, open space, too big, walls past its reach, walled in; the
      FE and the ice; the leak in words; each state
    - gravity's numbers; the flares' times (20 to 40 minutes, the same each time in a world), warning, length, direction,
      cover (and not your own block), the bar and its clock; solar panels
    - derelicts: only in empty cells, how many, how many cruisers, within the field, turned every way, every chunk finding
      every one reaching into it; the satellite's shape (core, crate, wings, struts, antenna, holes); cruiser lengths
    - all 39 settings: in the server file, defaults matching, each read into its own place and only there
    - every resource, and the code's hooks read as text
  - **On a stand-in world, with the real classes (109):**
    - breathing: the air running out, the vacuum's damage and its type, told once, a shuttle, creative, water, each gamerule
      and setting, Earth
    - each dress tier, transformed or not, torn, out of Reiryoku; a Wizard's Territory (its cost and heat), an ally's (and too
      far), Territory down or offline; a dome up and down
    - the generator: its slot, sealing a room, melting ice one at a time, its FE, the room right up to its walls, a block
      knocked out (the leak, where it is, nothing used), a door in the gap shut and open, an open trapdoor, glass in the gap, out of power, saving, broken; too big; open space
      (its ice kept); on Earth; the window's lines, status, hint and bar
    - low gravity: the attributes on and off, a setting changed, every half second; drops and arrows, resting, still; the
      living not lifted twice; knockback
    - flares: the bar's warning and colours, who sees it, the burn and its damage type, creative, cover, a shuttle (and one
      under rock), a dome, a Territory; the advancement (and not for someone who came halfway), the next flare, the server
      stopping, the gamerule; solar panels in orbit and in a flare
    - derelicts generated into chunks: a satellite whole and turned, across chunk edges; a cruiser with its core and crates;
      no scorch marks or air written; none when off; the field generating them
- **Planted bugs:** 199 deliberately planted bugs (each rule, number, source, state, hook, setting and resource broken in
  turn) were all caught. The first run missed 22; I added checks for 19 of them and ran them all again. I left out 4 that
  change nothing anyone could see (each is explained in the test script).
- **Older checks:** all 13,766 checks in 41 suites still pass. The part-1 settings check knows the new sections; the
  windows check knows the new machine.
- **Compiling:** everything compiles with no warnings against my stand-ins for Minecraft and NeoForge, and all 401 Java
  files in the finished project parse.
- **Problems found along the way, all fixed:**
  - in open space the generator said "too big" instead of "leak"; and its leak was where the escaping air reached, 16 blocks
    out, not the gap in the wall
  - an open door counted as a wall, so a room with its door open still held air
  - low gravity didn't change when its settings did
  - a satellite's antenna put one block in the same place twice; a cruiser could be longer than its cell allowed

## Things to check in game

1. Fly to orbit and step out of the shuttle: the air bar runs down, "Vacuum: no air", then a heart a second. Get back in: it
   fills.
2. Build a small room of stone and glass on an asteroid, put an Atmosphere Generator inside with packed ice and FE: "Sealed",
   "A sealed room: air", Breathe Easy. Knock a wall block out: within 2 seconds "Leak: … of it", pointing at the gap.
3. As a transformed Spirit in a high-tier Dress: no air lost, a Reiryoku every 5 seconds. In a basic Dress: the air goes
   slowly.
4. As a Wizard with Territory Shielding: the air holds, the suit warms a little. Stand within 3 blocks of a friend.
5. Jump: far higher. Fall from 20 blocks: little damage. Hit a mob: it flies. Throw an item: it drifts.
6. Wait for the yellow bar (or set `minMinutes` and `maxMinutes` to 1): hide behind rock, then step out during the red bar
   and feel it. Solar panels up there show "(orbit, in a solar flare)".
7. Find a derelict satellite (new chunks only): Bandersnatch wake as you near its core. Beat them: the crate opens, the core
   drops DEM Data Cores, Ghost Ship.
8. `/gamerule orbitVacuum false`, `orbitLowGravity false`, `solarFlares false`: each does what it says.
