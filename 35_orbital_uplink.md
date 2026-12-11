# Date A Live: the Earth–orbit uplink

Two new blocks link Earth and orbit:

- **The Uplink Array** goes in orbit. It's the link, and it needs nothing else.
- **The Uplink Dish** goes on Earth. Once its owner has an array in orbit, the dish can do three things:
  - **Decrypt** DEM Data Cores into Fabricator Blueprints.
  - **Scan** the land around it: a map from above, with spirits, DEM, wrecks, players and hostile mobs marked on it.
  - **Call down an orbital strike** on a spot on that map.

Two gamerules (`orbitalStrikes`, `orbitalStrikeCraters`) and a new `[uplink]` section in the server settings (20 settings)
change all of it.

The moon is next, once you've described it.

## The Uplink Array (in orbit)

- Place it anywhere in orbit. It becomes yours (or right-click it if it was placed by a machine) and it **links**: from then on,
  your Uplink Dishes on Earth work, whether the array's chunk is loaded or not.
- It needs no power and has no window. Right-click it to see whether it's linked (and how many arrays you have).
- On Earth it does nothing ("only works in orbit"). Breaking it breaks the link, unless you have another one.
- The links are saved with the world.

## The Uplink Dish (on Earth)

- It works only **on Earth** (the Overworld), under **open sky**, and while **you have an Uplink Array in orbit**. If any of
  these is missing, the window's status line says which.
- It holds **2,000,000 FE** and takes up to 10,000 FE a tick through cables, like the other machines. Hoppers can feed it cores
  and take out blueprints.
- Right-click it for its window. The first player to use an unowned dish owns it, and its array has to be theirs.

### Decrypting

- Put DEM Data Cores in its left slot (they stack). It takes one, decrypts it for **90 seconds** at 200 FE a tick
  (360,000 FE), and puts a **Fabricator Blueprint** in its right slot. The next core starts once you take the blueprint out.
- What it can become:
  - Tier II: Mk II suit, Modules II, Sniper (weight 1 each)
  - Tier III: Mk III suit, Modules III, Blaster (weight 2 each)
  - DEM: DEM Mk II, DEM Mk III (weight 2 each)
- Its quality is never Common: Uncommon 30%, Rare 40%, Epic 22%, Legendary 8%. That's better than a blueprint restored from a
  wreck.
- Out of power, it waits. If the right slot is taken by something else when it's done, it waits too ("take out the blueprint
  first").

### Scanning

- **Scan** costs 50,000 FE, and the dish needs **30 seconds** before it can scan again.
- The map covers **128 blocks each way** (256 across), north up, coloured like a vanilla map: green grass, blue water, grey
  stone, and so on. A slope facing north is darker and one facing south is lighter. Land that isn't loaded shows dark. The dish
  is the cyan cross in the middle.
- Marked on it (from the loaded land within 128 blocks, round):

  | Colour | Mark |
  |---|---|
  | pink | spirits |
  | red | DEM: Bandersnatch, Adeptus Wizards, Nibelcol |
  | dark red | DEM wrecks (their core): "guarded" or "cleared" |
  | white | other players (not spectators, not you) |
  | orange | hostile mobs |

- Hover a mark to see what it is, its coordinates and how far away it is. Hover anywhere else on the map for the coordinates.
  At most the nearest 256 marks are shown.
- The map goes only to the player who scanned, and the window keeps it while it's open (another dish's window won't show it).

### Orbital strikes

1. **Aim:** click the scanned map. A crosshair and the ring the strike would hit appear. Right-click the map to clear it.
2. **Fire:** press Fire. The button turns into **CONFIRM STRIKE** for 5 seconds.
3. **Confirm:** press it again.

Then:

- **The warning:** for **3 seconds**, a beam of light comes down from the sky with a ring of sparks where it will land, and a bell
  rings. Every player within 64 blocks sees "⚠ ORBITAL STRIKE INCOMING ⚠ get clear!".
- **The impact:** a flash, an explosion and thunder. Everything within **6 blocks** takes magic damage from you: 40 (20 hearts)
  in the middle, down to 10 at the edge. Armour doesn't help.
- **Spared:** your own pets. Other players are hit only where PvP is on and they aren't on your team. You aren't spared, so
  don't stand under it.
- **No block breaking**, unless `orbitalStrikeCraters` is on. Then it digs a crater 3 blocks round. It never breaks bedrock,
  anything as hard as obsidian, or anything that holds things (chests, machines).
- A strike costs **1,500,000 FE**, and the dish needs **5 minutes** to cool down. It reaches as far as the scan (128 blocks,
  round). It needs the target's land loaded when you fire, and if the land has unloaded by the time it lands, it fizzles. If
  the world closes before it lands, it's gone.
- You aim on your last scan, so scan again first if things may have moved.

## Advancements

| Advancement | How |
|---|---|
| **Eye in the Sky** (after Above the Sky) | place an Uplink Array in orbit |
| **Bird's-Eye View** | scan with an Uplink Dish |
| **Cracked** | have an Uplink Dish decrypt a DEM Data Core |
| **Rods from God** (challenge) | call down an orbital strike |

## Recipes

| Block | Recipe |
|---|---|
| Uplink Dish | `AMA` / `CQC` / `SBS`: A Adeptus-Grade Alloy, M Monocrystal Shard, C Realizer Circuit, Q **DEM Data Core**, S Steel Block, B Quantum Battery Cell |
| Uplink Array | `MPM` / `CAC` / `MPM`: M Monocrystal Shard, P Solar Panel, C Realizer Circuit, A Adeptus-Grade Alloy |

Both need a pickaxe and drop themselves. The DEM Data Core's tooltip now mentions the dish.

## Settings

### Gamerules

| Gamerule | Default | What it does |
|---|---|---|
| `orbitalStrikes` | true | false: no strikes (the dish still decrypts and scans) |
| `orbitalStrikeCraters` | false | true: strikes dig craters |

### `[uplink]` in `config/datealive-server.toml`

The server file is sent to every player's game, so nothing secret belongs in it. It has none.

| Setting | Default | |
|---|---|---|
| `capacity` | 2000000 | FE the dish holds |
| `maxInput` | 10000 | FE a tick it takes in |
| `decryptSeconds` | 90 | |
| `decryptFePerTick` | 200 | |
| `scanRadius` | 128 | blocks each way (16–512); strikes reach as far, round |
| `scanFe` | 50000 | |
| `scanCooldown` | 30 | seconds |
| `strikeFe` | 1500000 | |
| `strikeCooldown` | 300 | seconds |
| `strikeWarningTicks` | 60 | the warning beam (20 ticks a second) |
| `strikeRadius` | 6 | blocks |
| `strikeDamage` | 40 | in the middle (2 is a heart) |
| `strikeEdgePercent` | 25 | the damage at the edge, percent of that |
| `craterRadius` | 3 | blocks (with `orbitalStrikeCraters` only) |
| `families` | the list above | `"family weight"` lines: any Fabricator Blueprint family (`mk1_suit`, `basic_weapons`, `license`, `modules_1`, `mk2_suit`, `modules_2`, `sniper`, `mk3_suit`, `modules_3`, `blaster`, `dem_mk2`, `dem_mk3`) |
| `[uplink.blueprintQuality]` `common` `uncommon` `rare` `epic` `legendary` | 0, 30, 40, 22, 8 | the weights |

## Install

1. Copy `src/` over your project (the Java files and the resources).
2. Run `gradlew build`, then start the game once: `config/datealive-server.toml` gets the `[uplink]` section.

There's nothing to delete. The language file and the pickaxe tag are replaced with versions that keep every old line and add the
new ones.

### What's in it

- **New code (9 files):**
  - `Uplink` (plain Java, testable on its own): the rules, the statuses and refusals, what a core becomes, the map's cells and
    colours, the marks, a strike's damage and crater, and the window's layout
  - `UplinkData` (who has arrays in orbit, saved with the world), `UplinkArrayBlockEntity`, `UplinkDishBlockEntity`
  - `UplinkService` (the scan, and strikes: the warning, the impact, who's spared, craters)
  - `UplinkMenu`, `UplinkScreen` (the window), `UplinkActionPayload` (Scan and Fire), `UplinkScanPayload` (the map, to the
    player who scanned)
- **Changed code (8 files):** `DateALiveMod` (the blocks, items, block entities, window, gamerules; the data core's tooltip),
  `DateALiveConfig` (the section), `ConfigSplit` (in the server file), `ModAdvancements` (4 advancements), `KeybindHandler`
  (the two payloads), `PowerCapabilities` (the dish takes power and hoppers), `ShipCoreBlockEntity` and `PowerIndex` (the scan
  finds wrecks without searching blocks)
- **Resources (28 files):** the dish's and the array's block states, models (off and working) and 10 textures, their item
  models, recipes and loot, the pickaxe tag, 4 advancements, the language file (14 new lines)

## Testing

- **New checks: 228**
  - **The rules (106):**
    - the dish: its statuses and what they say, what's checked first, the defaults; every refusal of a scan and a strike, in
      order; FE written short; seconds left
    - decrypting: the families and their weights (each a real blueprint family), reading the lines, picks and quality rolls at
      their edges
    - the map: cells and offsets (round trips at every radius), shades, packed colours (even through a byte), vanilla's shading
    - the marks: five colours, reach (round), nearest first, at most 256
    - strikes: the damage from the middle to the edge and past it, the settings' odd values, what a crater takes
    - the window: the map, slots, arrow, buttons, lines and legend each in its place and apart, the words fitting, a click's cell
      and button to the edges
    - all 20 settings: in the server file, defaults matching, each read into its own place and only there
    - the resources (states, models and their pieces, every texture, the lit receiver, recipes, loot, the pickaxe tag, the
      advancements and the language), and the code's hooks read as text
  - **On a stand-in world, with the real classes (122):**
    - the array: on Earth no link; in orbit linked, the advancement, two of them, broken, someone else's, unowned, saved
    - where the dish works: no array, someone else's, hers, the sky (once a second), in orbit
    - decrypting: only cores go in, one at a time, 200 FE a tick, 90 s, out of power, the blueprint (family and quality), the
      advancement, waiting for the slot, the link gone; 300 decrypts by the weights; the settings
    - the scan: refusals, 50k FE, 30 s, the advancement; the map's colours and shades, air and unloaded land unknown; the
      payload both ways
    - the marks: a spirit by name, the Bandersnatch and the Wizard, another player (not her, not a spectator), a hostile (not
      the cow, not out of reach), a guarded and a cleared wreck, nearest first, a crowd cut to 256, a broken wreck gone
    - strikes: every refusal, 1.5M FE, 5 minutes, the advancement, the warning to everyone near, the beam and bell, then 40 in
      the middle, 25 three blocks out, none past six, magic from her; cooled down; a stopped server; fizzling on unloaded land
    - who's spared: her pets (not others'), players with PvP off or on her team, not her; plain magic when she's offline; the
      settings
    - craters: off by default; 3 blocks round; never bedrock, the hardest blocks or anything holding things; radius 0
    - the window's buttons and slots, using the dish, saving and loading, breaking it
- **Planted bugs:** 138 deliberately planted bugs (each rule, refusal, weight, map step, mark, strike step, hook, setting and
  resource broken in turn). The first run missed 3. I added checks for two of them, and they're caught now. The third ("shift-click
  puts anything in") changes nothing: Minecraft's own shift-click already refuses what a slot won't take.
- **Older checks:** all 14,470 checks in 47 suites still pass. Three older suites got small updates for this round: the part-1
  settings check knows [uplink], the custom CR-Unit's checks allow a machine after the Foundry and the data core's longer
  tooltip, and the cyberware checks allow a section after [cyberware].
- **Compiling:** everything compiles with no warnings against my stand-ins for Minecraft and NeoForge; all 420 Java files
  in the finished project parse.
- **Found along the way:**
  - The settings' quality weights were first called `[uplink.quality]`, the same name as an older section's. I renamed them to
    `[uplink.blueprintQuality]`.
  - With a small scan radius, clicking a map cell could aim at the block of the cell next to it. Fixed.
  - The window's "marks" line ran past the side. It now says "N marks seen".
  - A very long strike cooldown would have shown as a negative number in the window (its numbers travel as shorts). It's capped
    now.

## Things to check in game

1. Place an Uplink Array in orbit: "Eye in the Sky". Right-click it: linked.
2. On Earth, place an Uplink Dish under open sky and power it. Its window says Ready. Put a roof over it and the status line
   changes to "Needs open sky above it".
3. Put a DEM Data Core in it. After 90 s you get a Fabricator Blueprint (Uncommon or better).
4. Scan near a village or a wreck: check the map's colours and the marks, and hover a mark.
5. Aim at a mob, press Fire and then Confirm. Watch the beam and the warning, then the hit. Check that your pet next to it is
   fine. Then `/gamerule orbitalStrikeCraters true` and strike some dirt.
6. `/gamerule orbitalStrikes false`: Fire says strikes are off.

## Pictures

- `uplink_window.png`: the dish's window, with a scan, a strike armed on a guarded wreck, and a hovered player.
- `uplink_blocks.png`: the Uplink Dish and Array, drawn from their block models.

They're my mock-ups, not screenshots.
