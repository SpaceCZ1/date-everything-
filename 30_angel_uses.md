# Date A Live: non-combat Angel uses

Spirits can now use their **Angels for more than fighting**. Every Angel has **three non-combat uses** (each Demon King's has two),
**38 in all**, in four groups: **building & gathering**, **farming & time**, **travel & finding**, and **helping people**.
Sandalphon fells trees and cuts tunnels, Zadkiel freezes bridges and lakes, Camael smelts and heals, Zafkiel moves crops and
furnaces forward in time, Raphael's wind carries you and your things, Gabriel's songs calm mobs and charm villagers, Haniel swaps
and mends, Rasiel reads where ores and places are, Metatron lights caves and scans the land, and Michael's Key opens your ender
chest and the way home.

They're on the **quick wheel (R)** after your combat skills, marked **✧**, and work like any skill. Bind one to V or B and cast it.
Each costs **Reiryoku** and has a **recharge**. Pointing at one on the wheel shows what it does, its group, and what you'd really
pay and wait (your Efficiency and Casting Speed upgrades count, as for any skill). A use that finds nothing to do says so and costs
nothing.

**Blocks they change** are changed only where you could build. Spawn protection and the world border count, and so does adventure
mode. A bunker's blocks are never touched (unless it's yours), nor is any Spacequake Shelter. Every block asks other mods first, with
the same break and place events your own hands would send, so **land claims hold**.

Six gamerules and a new `[angelUses]` section of the server settings (235 settings) change all of it.

## How it goes

1. **Be a spirit** (or a Shido who has sealed one). Transform, open the quick wheel (R) and scroll to your Angel's ✧ uses.
2. **Bind one** to V or B (left or right click), and cast it. What it did shows above your hotbar, like "✧ Lumber Cleave: 23 logs".
3. **Spirit levels:** the first use of each Angel is there from level 1, the second from level 5 and the third from level 10 (with
   `spiritProgression` off, you have them all).
4. **Who gets what:**
   - A spirit gets her own Angel's uses, and her Resonance partner's.
   - A Shido gets the uses of every spirit he has sealed. He pays **half** and gets **60%** of the reach and size.
   - Haniel can use the uses of the Angel she's mimicking, at **20%** of the reach and size and the full cost.
   - Times, levels and settings that are on or off never shrink.
5. **Advancements:** "Not Just for Fighting" (your first use) and "Odd Jobs", a challenge: uses from all four groups.

## The uses

Default numbers. Every one is in the settings (`[angelUses.list.<id>]`): on or off, its cost, recharge, the level it needs, and
the numbers listed here.

| Angel | Use | Group | What it does | Reiryoku | Recharge | Level | Its numbers |
|---|---|---|---|---|---|---|---|
| Sandalphon (Tohka) | **Lumber Cleave** (`lumber_cleave`) | Building & gathering | Fells the tree whose log you look at (up to 64 logs) in one cut. The logs drop at your feet. | 6 | 3s | 1 | `maxLogs` 64, `reach` 10 |
|  | **Quarry Cut** (`quarry_cut`) | Building & gathering | Cuts a 3×3 tunnel 5 deep into the stone, dirt or sand you look at. The blocks drop at your feet. | 10 | 4s | 5 | `width` 3, `height` 3, `depth` 5, `maxHardness` 6 |
|  | **Throne Step** (`throne_step`) | Travel & finding | Raises a 3×3 step of Sandalphon's throne under your feet. It breaks a fall, and fades after 30 seconds. | 4 | 2s | 10 | `size` 3, `seconds` 30 |
| Zadkiel (Yoshino) | **Ice Bridge** (`ice_bridge`) | Building & gathering | Freezes a bridge 20 blocks long and 3 wide the way you face, over water or thin air (never on lava). It melts after 120 seconds. | 6 | 3s | 1 | `length` 20, `width` 3, `seconds` 120 |
|  | **Frozen Lake** (`frozen_lake`) | Building & gathering | Freezes the water's surface within 8 blocks into ice you can walk on, and lava into obsidian. | 8 | 5s | 5 | `radius` 8, `lavaToObsidian` 1 |
|  | **Gentle Rain** (`gentle_rain`) | Helping people | Rain within 8 blocks: fires go out, burning people and mobs stop burning, farmland is watered. | 5 | 5s | 10 | `radius` 8 |
| Camael (Kotori) | **Forge Flame** (`forge_flame`) | Building & gathering | Smelts the stack in your off hand (or else your main hand) as a furnace would, up to 16 items, with the experience. | 5 | 3s | 1 | `maxItems` 16 |
|  | **Healing Flames** (`healing_flames`) | Helping people | Heals you, the players, your pets and the villagers within 6 blocks by 8 half-hearts, then Regeneration for 5 seconds. | 10 | 10s | 5 | `radius` 6, `health` 8, `regenSeconds` 5 |
|  | **Clearing Flame** (`clearing_flame`) | Building & gathering | Burns away the grass, ferns, flowers, vines and cobwebs within 5 blocks, with no fire left behind. | 4 | 3s | 10 | `radius` 5, `leaves` 0 |
| Zafkiel (Kurumi) | **Hasten Growth** (`hasten_growth`) | Farming & time | Moves the crops and saplings within 6 blocks forward in time: 2 bone meal's worth each, up to 48 plants. | 8 | 6s | 1 | `radius` 6, `times` 2, `maxPlants` 48 |
|  | **Age Forward** (`age_forward`) | Farming & time | Grows up the young animals within 8 blocks, and lets the grown ones breed again (up to 16). | 6 | 8s | 5 | `radius` 8, `maxAnimals` 16 |
|  | **Quicken Hearths** (`quicken_hearths`) | Farming & time | Runs the furnaces, smokers, blast furnaces, campfires and brewing stands within 4 blocks 400 ticks ahead (20 ticks a second). | 8 | 10s | 10 | `radius` 4, `ticks` 400, `maxBlocks` 16 |
| Raphael (the Yamai) | **Tailwind** (`tailwind`) | Travel & finding | Speed (level 2) and Jump Boost for 60 seconds, for you, your pets and the players within 8 blocks. | 5 | 20s | 1 | `radius` 8, `seconds` 60, `speedLevel` 2 |
|  | **Updraft** (`updraft`) | Travel & finding | Throws you 12 blocks up, then you glide down for 10 seconds. | 4 | 4s | 5 | `height` 12, `glideSeconds` 10 |
|  | **Wind Gather** (`wind_gather`) | Building & gathering | Blows every dropped item and experience orb within 16 blocks to your feet. | 3 | 3s | 10 | `radius` 16 |
| Gabriel (Miku) | **Lullaby** (`lullaby`) | Helping people | Hostile and angry mobs within 12 blocks calm down and leave players alone for 30 seconds, unless someone hurts them. | 10 | 20s | 1 | `radius` 12, `seconds` 30 |
|  | **Pastoral Song** (`pastoral_song`) | Farming & time | The grown animals within 8 blocks fall in love, no food needed (up to 12). | 8 | 30s | 5 | `radius` 8, `maxAnimals` 12 |
|  | **Village Concert** (`village_concert`) | Helping people | Play for the villagers within 16 blocks: you and the players there get Hero of the Village (level 1) for 120 seconds. | 12 | 120s | 10 | `radius` 16, `seconds` 120, `heroLevel` 1 |
| Haniel (Natsumi) | **Mirror Swap** (`mirror_swap`) | Building & gathering | Turns up to 3×3 of the block you look at into the block in your off hand, which it uses up. You get the old ones. | 4 | 1s | 1 | `size` 3 |
|  | **Restore** (`restore`) | Helping people | Mends the tool, weapon or armor in your main hand by 25% of its durability. | 10 | 10s | 5 | `percent` 25 |
|  | **Disguise** (`disguise`) | Travel & finding | For 60 seconds mobs don't see you as a threat and won't go after you, until you attack. | 8 | 60s | 10 | `seconds` 60 |
| Rasiel (Nia) | **Seek Ore** (`seek_ore`) | Travel & finding | Reads the ores within 16 blocks: the nearest of each kind, how far and which way, with sparks toward the nearest. | 6 | 10s | 1 | `radius` 16 |
|  | **Seek Structure** (`seek_structure`) | Travel & finding | How far and which way the nearest structure of the next kind on the list is (within 64 chunks). | 15 | 30s | 5 | `searchChunks` 64 |
|  | **Seek the Lost** (`seek_the_lost`) | Travel & finding | How far and which way the place you last died is, and your bed or respawn point. | 4 | 10s | 10 | - |
| Metatron (Origami) | **Light Orbs** (`light_orbs`) | Travel & finding | Sets up to 12 orbs of light in the dark places within 12 blocks. They fade after 600 seconds. | 8 | 8s | 1 | `radius` 12, `maxLights` 12, `spacing` 6, `seconds` 600 |
|  | **Sky Scan** (`sky_scan`) | Travel & finding | Every creature within 48 blocks glows for 15 seconds, seen through walls. | 6 | 15s | 5 | `radius` 48, `seconds` 15 |
|  | **Ascend** (`ascend`) | Travel & finding | Lifts you straight up to the open sky above you, up to 160 blocks (not under a ceiling like the Nether's). | 12 | 30s | 10 | `maxRise` 160 |
| Michael (Mukuro) | **Key Space** (`key_space`) | Travel & finding | Unlocks your ender chest, wherever you are. | 5 | 3s | 1 | - |
|  | **Unlock (Cleanse)** (`unlock`) | Helping people | Unlocks you and the players within 6 blocks from every harmful effect. | 8 | 15s | 5 | `radius` 6 |
|  | **Return Home** (`return_home`) | Travel & finding | Opens a door to your bed or respawn point, and through it you go. | 25 | 300s | 10 | `crossDimension` 0 |
| Nahemah (Tenka) | **Shadow Quarry** (`shadow_quarry`) | Building & gathering | Cuts a 5×5 tunnel 4 deep into the stone, dirt or sand you look at. The blocks drop at your feet. | 14 | 5s | 1 | `width` 5, `height` 5, `depth` 4, `maxHardness` 6 |
|  | **Dark Throne** (`dark_throne`) | Travel & finding | Raises a 5×5 step of Nahemah's dark throne under your feet. It breaks a fall, and fades after 30 seconds. | 4 | 2s | 10 | `size` 5, `seconds` 30 |
| Satan (inverse Origami) | **Dark Scan** (`dark_scan`) | Travel & finding | Every creature within 64 blocks glows for 20 seconds, seen through walls. | 8 | 15s | 1 | `radius` 64, `seconds` 20 |
|  | **Dark Ascent** (`dark_ascent`) | Travel & finding | Lifts you straight up to the open sky above you, up to 160 blocks (not under a ceiling like the Nether's). | 12 | 30s | 10 | `maxRise` 160 |
| Beelzebub (inverse Nia) | **Grim Index (Ores)** (`grim_index_ores`) | Travel & finding | Reads the ores within 24 blocks: the nearest of each kind, how far and which way, with sparks toward the nearest. | 6 | 10s | 1 | `radius` 24 |
|  | **Grim Index (Places)** (`grim_index_places`) | Travel & finding | How far and which way the nearest structure of the next kind on the list is (within 96 chunks). | 15 | 30s | 10 | `searchChunks` 96 |
| Lucifugus (inverse Kurumi) | **Devouring Growth** (`devouring_growth`) | Farming & time | Moves the crops and saplings within 8 blocks forward in time: 3 bone meal's worth each, up to 64 plants. | 8 | 6s | 1 | `radius` 8, `times` 3, `maxPlants` 64 |
|  | **Stolen Hours** (`stolen_hours`) | Farming & time | Runs the furnaces, smokers, blast furnaces, campfires and brewing stands within 6 blocks 600 ticks ahead (20 ticks a second). | 8 | 10s | 10 | `radius` 6, `ticks` 600, `maxBlocks` 24 |

More on some of them:

- **Felling, tunnels and swaps** drop what they cut **at your feet**, as if cut with a diamond axe, pickaxe or shovel (ores give their
  ore, stone gives cobblestone). They don't give the experience mining an ore would. Tunnels cut only what a pickaxe or shovel
  would mine, no harder than `maxHardness` (6 by default: stone, deepslate, ores; not obsidian), and nothing with contents (chests,
  machines). Bedrock and other unbreakable blocks are never cut.
- **Ice bridges, throne steps and light orbs** are **Angel Constructs**: they drop nothing, break at a touch, and fade when their
  time's up. One built over water turns back into water when it fades or is broken. One that never fades (`seconds` 0) stays as it
  is. Bridges are never built on lava.
- **Frozen Lake** freezes only the water's surface (water with air above it), into ordinary ice. Lava turns to obsidian, flowing lava
  to cobblestone (`lavaToObsidian`).
- **Gentle Rain** always puts out burning people and mobs. Putting out fire blocks and watering farmland change blocks, so those
  parts are skipped when `angelBlockEdits` is off.
- **Lullaby** calms hostile and neutral mobs: they forget you and won't go after a player until the time's up or someone hurts
  them. Bosses, pets and passive animals are left alone. **Disguise** does the same for you alone, until you attack something.
- **Hasten Growth** grows what bone meal would grow (crops, saplings, sweet berries), a bone meal's worth at a time. **Quicken
  Hearths** runs furnaces, smokers, blast furnaces, campfires and brewing stands ahead, fuel and all.
- **Seek Ore** lists the nearest ore of each kind (anything tagged `c:ores`, so other mods' ores too) in chat, with sparks only you see
  pointing to the nearest. **Seek Structure** looks for the next kind on the settings' list each time (village, mineshaft, ruined
  portal, shipwreck, ocean ruin by default).
- **Ascend** isn't for the Nether or anywhere with a ceiling. **Return Home** goes to your bed or respawn anchor (or the world spawn).
  It works only in the same dimension unless `crossDimension` is 1. It finds a spot to stand within two blocks.
- **AST alerts:** unlike combat skills, these don't set off AST raids (`alertAst`).

## Settings

### Gamerules

All `true` by default:

| Gamerule | Off means |
|---|---|
| `angelUses` | none of the ✧ uses work |
| `angelBlockEdits` | none that change blocks (felling, tunnels, steps, bridges, ice, clearing, swaps, light orbs; Gentle Rain still puts out people) |
| `angelBuilding` | none of the building & gathering group |
| `angelFarming` | none of the farming & time group |
| `angelTravel` | none of the travel & finding group |
| `angelHelping` | none of the helping people group |

### `[angelUses]` in `config/datealive-server.toml`

The server file is sent to every player's game (so the wheel can show the right uses and numbers), so nothing secret belongs in it.
It has none.

**`[angelUses.general]` (11):**

| Setting | Default | What it is |
|---|---|---|
| `enabled` | true | false: no uses at all (as `/gamerule angelUses false`) |
| `shidoCostPercent` | 50 | what a Shido pays, in percent of a use's cost |
| `shidoPowerPercent` | 60 | how much of the reach and size a Shido gets |
| `mimicPowerPercent` | 20 | how much Haniel gets, mimicking another Angel |
| `alertAst` | false | whether a use sets off AST alerts, as combat skills do |
| `spawnProtection` | true | spawn protection and the world border stop them changing blocks |
| `bunkers` | true | they leave a bunker's blocks alone (while its core has HP)... |
| `bunkerOwners` | true | ...except in the owner's own bunker |
| `claimEvents` | true | each block they change asks other mods first (claims hold) |
| `dropsAtFeet` | true | what they cut drops at your feet (false: where it stood) |
| `structures` | village, mineshaft, ruined_portal, shipwreck, ocean_ruin | what Seek Structure and Grim Index (Places) look for, in turn (structure tags) |

**`[angelUses.list.<id>]` (224):** for each of the 38 uses, `enabled`, `cost`, `cooldownSeconds`, `level`, and its numbers
(the table above). The file's comments say what each one is.

## Install

1. Copy `src/` over your project (the Java files and the resources).
2. Run `gradlew build`, then start the game once: `config/datealive-server.toml` gets the new `[angelUses]` section.

There's nothing to delete. The language file is replaced with a version that has the new lines.

### What's in it

- **New code (3 files):**
  - `AngelUses`: plain Java, testable on its own. It has the uses and their numbers, costs and power, the refusals, directions in
    words, the shapes (a tree, a tunnel, a step, a bridge, a face, the dark spots, a spot to arrive at, the rise to the sky), the
    throw, and the wheel's tooltip.
  - `AngelUseService`: casting, what protects blocks, each use in the world, and the calm and disguise listeners.
  - `AngelConstructBlock`: ice bridges, throne steps and light orbs, which fade.
- **Changed code (8 files):**
  - `DateALiveMod`: the six gamerules, the Angel Construct block (no item; it drops nothing)
  - `DateALiveConfig` (the `[angelUses]` section), `ConfigSplit` (it goes in the server file), `ModAdvancements`
  - `SpiritAbilities`: the uses go on the wheel after the combat skills (and the server checks them like any skill)
  - `AbilityExecutor`: casting one goes to `AngelUseService`
  - `ExecuteAbilityPayload`: uses don't set off AST alerts unless the server says so
  - `AbilityWheelScreen`: the ✧ mark, the Angel's colour, and the tooltip
- **Resources (12 files):**
  - the Angel Construct: its block states (four looks, over water or not), four models (clear ice, the two thrones, a small glowing
    orb) and four textures
  - two advancements, "Not Just for Fighting" and "Odd Jobs"
  - the language file, with 17 new lines (the gamerules' names and descriptions among them)

## Pictures

- `angel_uses_wheel.png`: the quick wheel with the uses (Tohka's, and a Shido's page with a tooltip), and more tooltips.
- `angel_uses_world.png`: an ice bridge over a lake, a tunnel cut into a hill, a throne step over a gap, light orbs in a cave.
- `angel_uses_list.png`: every Angel's uses at a glance, coloured by group.
- `round27_textures.png`: the Angel Construct's four looks.

They're my mock-ups, not screenshots. The wheel's texts come from the real code.

## Testing

- **New checks: 348**
  - **The rules (145):**
    - the catalogue: every Angel's uses, groups, names (none like a combat skill), numbers in range, levels, descriptions
    - what each caster pays and gets (own, a Shido, a mimic), every refusal in order, what the wheel lists at each level
    - directions and distances in words; structure names and the list in turn; the tooltip's lines
    - every shape: trees (joined at corners, capped, not too far), tunnels each way, steps, bridges each way, faces, discs, balls,
      the dark spots 6 apart, a spot to arrive at, the rise; the throw's height (and a jump's 1.25 blocks); mending; smelting
    - all 235 settings: in the server file, defaults matching, each read into its own place and only there
    - every resource, and the code's hooks read as text
  - **On a stand-in world, with the real classes (203):**
    - casting: the cost, the recharge, the line, nothing paid for nothing done, recharging, creative, both advancements, every
      gamerule and setting, adventure mode; upgrades and the tooltip's numbers
    - protection: spawn protection, other mods' claims when breaking and placing, a shelter, all protected
    - each use in the world: felling (its branches; not the next tree), tunnels (not obsidian, bedrock or glass; down; Nahemah's),
      steps (a fall broken, fading), bridges (over water and gaps, never lava; the water back when it melts or is broken), frozen
      lakes (lava too, or not), rain, smelting (either hand, the experience), healing (who), clearing (leaves or not), growth,
      ageing, hearths, the wind, gathering, lullabies (not bosses or pets; hurt it and it's over; time), love songs, concerts,
      swaps (used up, creative, refusals), mending, disguises, ores, structures in turn, the lost, light orbs, scans, rising, the
      ender chest, going home (blocked, buried, the world spawn, other dimensions), cleansing
    - a Shido, Haniel mimicking, a Resonance partner, spirit levels
- **Planted bugs:** 168 deliberately planted bugs (each rule, number, refusal, shape, use, protection, setting, hook and resource broken in turn) were all caught. The first run missed 10; I added checks for those and ran them again.
- **Older checks:** all 13,035 checks in 37 suites still pass. The settings-file check knows the new section.
- **Compiling:** everything compiles with no warnings against my stand-ins for Minecraft and NeoForge, and all 390 Java
  files in the finished project parse.
- **Problems the tests turned up, all fixed:**
  - the wheel's tooltip showed a use's base cost and recharge, not what she'd really pay and wait with her upgrades
  - an ice-bridge block over water broken by hand left a hole instead of the water

## Things to check in game

1. As Tohka, transformed: the quick wheel has ✧ Lumber Cleave after her combat skills (with progression on, the others at levels 5
   and 10). Point at it: its tooltip. Bind it to V, look at a tree's log, press V: the tree falls, its logs at your feet.
2. Quarry Cut into a hillside: a 3×3 tunnel 5 deep. Obsidian and chests in the way stay.
3. Jump off a cliff and cast Throne Step: you land on it; 30 seconds later it's gone.
4. As Yoshino: Ice Bridge across a river (it melts in 2 minutes and the water's back); Frozen Lake by a lake and a lava pool;
   Gentle Rain on a fire.
5. As Kotori: Forge Flame with raw iron in your off hand; Healing Flames with a friend and a villager nearby.
6. As Kurumi: Hasten Growth on a wheat field and a sapling; Quicken Hearths beside a smelting furnace.
7. As Miku: Lullaby with zombies after you (they stop; hit one and it comes); Village Concert in a village (cheaper trades).
8. As Natsumi: Mirror Swap with glass in your off hand at a stone wall; Restore on a worn pickaxe; Disguise near a creeper.
9. As Nia: Seek Ore underground (the list in chat, sparks to the nearest); Seek Structure twice (village, then mineshaft).
10. As Origami: Light Orbs in a dark cave; Sky Scan; Ascend from a cave (not in the Nether).
11. As Mukuro: Key Space opens your ender chest; Return Home from far away.
12. With spawn protection, and in a claimed chunk (FTB Chunks or similar): nothing there changes. In someone else's bunker: its
    walls stay.
13. Each gamerule off: it does what it says. `alertAst` true: casting one alerts the AST.
