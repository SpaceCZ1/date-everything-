# Date A Live: orbit (part 3, first half: the custom CR-Unit)

A new top tier of CR-Unit that you design yourself. The **Zero-G Foundry** (a machine that only works in orbit) makes its
**parts**, then builds each of the four **pieces** to your **design**: how it's built (frame, reactor, thrusters, Realizer Core)
and how it looks (visor, crest, shoulders, emblem, back, knees, skirt, heels, toes, and three colours). Everyone sees your
design. The look can be changed later for free; the parts need a rebuild.

Each **Realizer Core** gives the Wiring Suit one power on the quick wheel: the **Lance**, the **Aegis Dome**, the **Phantom
Blink** or the **Graviton Well**. This is what the **DEM Data Cores** from the derelicts are for: every core needs one.

The second half of part 3 (next) brings Monocrystal cyberware and the Earth–orbit uplink.

Two gamerules and a new `[customSuit]` section in the server settings (82 settings) change all of it.

## The Zero-G Foundry

- **Recipe:** four Adeptus-Grade Alloy, a Realizer Circuit, two Monocrystal Shards, a Condensed Reiryoku Cell and a block of
  steel (`ACA` / `MRM` / `ASA`). A pickaxe breaks it.
- **It only works in orbit** (gamerule `foundryAnywhere` lets it work anywhere). On Earth it says "Only works in orbit (zero
  gravity)" and takes nothing.
- **Power:** cables, like every machine. It holds 500,000 FE, takes 4,000 FE a tick and uses **400 FE a tick** while it works.
  A part takes **30 seconds** (120,000 FE), a piece **60 seconds** (480,000 FE). Out of power it waits where it was.
- **One job at a time**, into its one slot. Take out what it made before you start the next. Materials come out of **your
  inventory** when the job starts.
- Its window has two pages, picked with the tabs at the top. The status line, the power bar and the job's progress are under
  both.

### Page 1: Fabricate

Pick a part with the arrows. The window lists what it takes, green if you have enough, red if not (and how many you have).
**Make** starts it.

| Part | Makes | Takes |
|---|---|---|
| Light Frame Plating | 4 | 2 Adeptus-Grade Alloy, 2 Steel Ingots, 1 Monocrystal Shard |
| Balanced Frame Plating | 4 | 3 Adeptus-Grade Alloy, 2 Steel Ingots, 2 Bandersnatch Plating |
| Heavy Frame Plating | 4 | 4 Adeptus-Grade Alloy, a block of steel, 4 Bandersnatch Plating |
| Standard Reactor | 1 | a Condensed Reiryoku Cell, 4 Realizite Ingots, 2 Realizer Circuits |
| Overcharged Reactor | 1 | 2 Condensed Reiryoku Cells, 4 Realizite Ingots, 4 Realizer Circuits, a Quantum Battery Cell |
| Monocrystal Reactor | 1 | a Condensed Reiryoku Cell, 4 Realizite Ingots, 2 Realizer Circuits, 8 Monocrystal Shards |
| Vector Thrusters | 1 | 4 Realizite Ingots, 2 Shuttle Hull Plating, 2 Realizer Circuits |
| Burst Thrusters | 1 | the same and 2 Blaze Rods |
| Cruise Thrusters | 1 | the same and 4 Monocrystal Shards |
| Lance Core | 1 | a **DEM Data Core**, 6 Monocrystal Shards, 2 Realizer Circuits |
| Aegis Core | 1 | a DEM Data Core, a Bandersnatch Core, 4 Realizite Ingots, 2 Realizer Circuits |
| Phantom Core | 1 | a DEM Data Core, 2 Ender Pearls, 4 Monocrystal Shards, 2 Realizer Circuits |
| Graviton Core | 1 | a DEM Data Core, 4 Crying Obsidian, 4 Realizite Ingots, 2 Realizer Circuits |

Every list can be changed in the settings (`[customSuit.foundry.partMaterials]`).

### Page 2: Custom Suit

- On the left, **you** (your own skin) wearing the suit as designed. Drag to turn it. Hover the **ⓘ** for what a whole suit of
  this design does.
- Tabs for the four pieces: **Head**, **Suit**, **Legs**, **Boots**. Each shows its own rows; the arrows step through the
  choices.
  - every piece: **Frame**, then its look, then its three colours (**Main**, **Trim**, **Glow**, any of the 16 dyes)
  - the Wiring Suit also: **Reactor** and **Core**
  - the Thruster Boots also: **Thrusters**
- Under the rows, the parts that piece needs, as icons (green if you have them; hover for how many). **Build** takes them and
  builds the piece to your design. Only a licensed **Wizard** can have one built.

| Piece | Takes |
|---|---|
| Custom CR-Unit Headgear | 2 frame plating |
| Custom CR-Unit Wiring Suit | 4 frame plating, a reactor, a core |
| Custom CR-Unit Leg Guards | 3 frame plating |
| Custom CR-Unit Thruster Boots | 2 frame plating, thrusters |

- **Restyle** puts the look on the page (all of it, every piece's options and the colours) on **every custom piece you're
  wearing**, at once and free. Their parts stay as they are. To change a frame, reactor, thrusters or core, build the piece
  again.
- Your first piece built gives **Made to Measure**.

### The look

| Piece | Option | Choices |
|---|---|---|
| Headgear | Visor | Glass, Solid, Twin-eye, Open |
| | Crest | None, Blade fin, Antennas, Horn |
| Wiring Suit | Shoulders | None, Rounded, Angular, Winged |
| | Emblem | None, AST, DEM, Ratatoskr, Core window |
| | Back | None, Thruster pack, Wing fins |
| Leg Guards | Knees | None, Plates, Spikes |
| | Skirt | None, Armour skirt |
| Thruster Boots | Heels | Small, Big |
| | Toes | Rounded, Pointed |

- The **thruster pack** on the back takes the shape of the thrusters in your boots: Vector, Burst and Cruise packs each look
  different.
- **Main** colours the armour, **Trim** the edges and stripes, **Glow** the lights. The lights glow in the dark. The items'
  icons show your colours too.
- The default: glass visor, rounded shoulders, AST emblem, a thruster pack, knee plates; white, blue, light blue.

## What it does

A custom piece counts as **Mk III** wherever a CR-Unit's mark matters (a Wizard's suit model, its Loadout, how many coils it takes).

### Frame (every piece)

| Frame | Armour (head, suit, legs, boots) | Toughness | Knockback resistance | Walking speed | Territory |
|---|---|---|---|---|---|
| Light | 5, 12, 8, 5 (30) | 4 | none | +15% (a whole set) | 90% |
| Balanced | 6, 14, 10, 6 (36) | 6 | 10% each | normal | 110% |
| Heavy | 7, 16, 12, 7 (42) | 8 | 20% each | −10% | 140% |

Each piece gives a quarter of the speed. The Territory is your Territory Shield's strength, from your Wiring Suit's frame.

### Reactor (Wiring Suit)

The custom Wiring Suit runs **18 bandwidth** by itself, and each other custom piece you wear adds **3** (a Mk III piece worn with
it adds what it always does). Bandwidth Coils add theirs as usual.

| Reactor | Bandwidth | Heat it holds | Cooling |
|---|---|---|---|
| Standard | +0 | 100 | 100% |
| Overcharged | +4 | 100 | 75% |
| Monocrystal | +2 | 120 | 150% |

A whole custom suit with a Standard Reactor runs 27, or 31 with its two coils (a full Mk III with its coils: 29).

### Thrusters (Thruster Boots)

| Thrusters | Flight speed | Flight heat |
|---|---|---|
| Vector | 110% | 100% |
| Burst | 130% | 125% |
| Cruise | 100% | 70% |

### Realizer Core (Wiring Suit): its power

The core's power appears on your **quick wheel** (in gold) while you wear the Wiring Suit. Bind and cast it like a technique.
It heats your suit, recharges, counts as a technique (experience, neural strain) and is refused when you're overheated or
blacked out. A Cortex Overclock recharges it faster.

| Core | Power | Heat | Recharge |
|---|---|---|---|
| Lance | **◆ Monocrystal Lance:** a beam along your look, 32 blocks or to the first wall. It hits the 5 nearest things in its line for 24 damage, raised by your Firepower, Overclock and Overdrive as a sniper shot is. | 35 | 12 s |
| Aegis | **◆ Aegis Dome:** a dome 5 blocks round where you stand, for 8 seconds. It destroys arrows, fireballs and other shots from mobs (not players') and pushes hostile mobs out. Allies inside are covered too. | 40 | 30 s |
| Phantom | **◆ Phantom Blink:** up to 12 blocks along your look, stopping short of walls. For a second after, nothing can hurt you (except the void and `/kill`). | 20 | 6 s |
| Graviton | **◆ Graviton Well:** a well where you look (up to 24 blocks; at a wall, just in front of it). For 3 seconds it pulls in every creature within 7 blocks (not players, not anyone's pets), then slams them down for 10 damage. | 45 | 25 s |

Heat is in percent of what your suit holds. The first power you use gives **Signature Move**; wearing all four custom pieces
gives **One of a Kind**.

## Settings

### Gamerules

| Gamerule | Default | What it does |
|---|---|---|
| `foundryAnywhere` | false | true: the Foundry works on Earth too |
| `corePowers` | true | false: the cores' powers can't be used |

### `[customSuit]` in `config/datealive-server.toml`

The server file is sent to every player's game, so nothing secret belongs in it. It has none.

| Section | Settings (defaults) |
|---|---|
| `[customSuit.suit]` (2) | `suitBandwidth` 18, `pieceBandwidth` 3 |
| `[customSuit.suit.light]`, `.balanced`, `.heavy` (8 each) | `armorHeadgear`, `armorSuit`, `armorLegs`, `armorBoots` (the table above), `toughness` 4 / 6 / 8, `knockback` 0 / 10 / 20 (hundredths), `speedPercent` 15 / 0 / −10, `territoryPercent` 90 / 110 / 140 |
| `[customSuit.suit.standardReactor]`, `.overchargedReactor`, `.monocrystalReactor` (3 each) | `bandwidth` 0 / 4 / 2, `heat` 0 / 0 / 20, `coolingPercent` 100 / 75 / 150 |
| `[customSuit.suit.vectorThrusters]`, `.burstThrusters`, `.cruiseThrusters` (2 each) | `speedPercent` 110 / 130 / 100, `heatPercent` 100 / 125 / 70 |
| `[customSuit.foundry]` (9) | `capacity` 500,000, `maxInput` 4,000, `fePerTick` 400, `partSeconds` 30, `pieceSeconds` 60, `platingHeadgear` 2, `platingSuit` 4, `platingLegs` 3, `platingBoots` 2 |
| `[customSuit.foundry.partMaterials]` (13 lists) | one per part (`lightFramePlating` … `gravitonCore`): `"count item_id"` lines, as in the table above |
| `[customSuit.powers.lance]` (5) | `heat` 35, `recharge` 12, `damage` 24, `range` 32, `through` 5 |
| `[customSuit.powers.aegis]` (4) | `heat` 40, `recharge` 30, `seconds` 8, `radius` 5 |
| `[customSuit.powers.phantom]` (4) | `heat` 20, `recharge` 6, `distance` 12, `untouchableTicks` 20 |
| `[customSuit.powers.graviton]` (6) | `heat` 45, `recharge` 25, `range` 24, `radius` 7, `seconds` 3, `damage` 10 |

A piece's armour is set when it's built, so changing a frame's armour changes pieces built after. Everything else is read as
you wear it.

## Install

1. Copy `src/` over your project (the Java files and the resources).
2. Run `gradlew build`, then start the game once: `config/datealive-server.toml` gets the `[customSuit]` section.

There's nothing to delete. The language file and the `mineable/pickaxe` tag are replaced with versions that keep every old line
and add the new ones.

### What's in it

- **New code (9 files):**
  - `CustomSuit`: plain Java, testable on its own. The parts, the pieces, a design and its look (as text, as kept on the item),
    which parts of the model each look shows and how each is tinted; what each frame, reactor and thrusters do; what each
    piece needs; the Foundry's rules and states; the powers' numbers, the well's pull and the dome's push.
  - `FoundryLayout`: plain Java. The window's layout, its rows and what clicks do.
  - `FoundryBlockEntity`, `FoundryMenu`, `FoundryScreen`, `FoundryActionPayload`: the Foundry, its window (with you in the
    design, drawn by the game's own inventory-player code) and its buttons.
  - `CustomCrUnitItem`, `CustomCrUnitRenderer`: the four pieces (their design, armour, name and tooltip) and their GeckoLib
    renderer (it hides what your look doesn't use, tints by your colours and lights the glow).
  - `CorePowers`: the four powers, the domes and wells each tick, the Phantom's moment.
- **Changed code (9 files):**
  - `DateALiveMod`: the Foundry, its block entity, item and window, the 13 parts, the 4 pieces, the icons' colours, the DEM Data
    Core's tooltip, 2 gamerules
  - `WizardSuit` (bandwidth, heat, cooling, flight, Territory from the custom parts; One of a Kind), `WizardTechniques` (the
    power on the quick wheel), `AbilityWheelScreen` (in gold)
  - `DateALiveConfig` (the section), `ConfigSplit` (in the server file), `ModAdvancements` (3 advancements),
    `PowerCapabilities` (cables reach it), `KeybindHandler` (the window's buttons)
- **Resources (59 files):** the suit's GeckoLib model (105 bones) and its texture; the Foundry (states, 2 models, 4 textures,
  item model, loot, recipe, pickaxe tag); 13 parts (models, textures); the 4 pieces' icons (models; 3 layers each); 3
  advancements; the language file (28 new lines).

## Pictures

- `custom_suit_designs.png`: five designs, front and back, on the real model, with their icons.
- `foundry_window.png`: the Foundry's two pages (a part at work; the Wiring Suit's rows; the headgear with the ⓘ summary) and a
  built piece's tooltip.
- `round30_textures.png`: the parts, the pieces' icons in four colourways, the Foundry.

They're my mock-ups, not screenshots. The windows' positions, colours and texts come from the real code.

## Testing

- **New checks: 268**
  - **The rules (167):**
    - looks: the default, choices and dyes kept in range (a bad dye: that colour's default), stepping round, as text and back,
      equal looks; which bones a look shows (the pack by the thrusters), each bone's tint
    - designs: the default, changing one part keeps the rest, as text and back, a part it doesn't know
    - parts: their ids and what they make, the four kinds in order, what each takes, what each piece needs (merged into lines)
    - numbers: each frame's armour, toughness, footing, speed and Territory; each reactor's bandwidth, heat and cooling; the
      thrusters; bandwidth with pieces, other marks and coils; the ⓘ summary
    - the Foundry's refusals in order, its states; the powers' numbers and words, the well's pull, the dome's push; no
      negative heat or recharge
    - the window: rows for each piece in order, each row's value and arrows changing only it, every label and value between
      its arrows, nothing overlapping on either page (the materials at their longest, the status, the bars, the inventory's
      label), the inventory inside a window that fits a small screen, clicks to the last pixel and not one past
    - all 82 settings: in the server file, defaults matching, each read into its own place and only there
    - every resource (the model's bones named as the renderer reads them, each pack, the texture; the icons' three layers;
      the recipe, loot, tags, advancements and their frames, language), and the code's hooks read as text
  - **On a stand-in world, with the real classes (101):**
    - the pieces: design kept, armour, toughness, footing and speed from the frame (rebuilt: they follow), a share of your
      speed, each piece's own modifiers, names, tooltips (coils counted); Mk III boots don't make a whole custom suit
    - wearing them: bandwidth, heat, cooling, flight speed and heat, Territory; One of a Kind
    - the quick wheel: the power listed and cast; each refusal (gamerule, not a Wizard, wrong core, overheated, blacked out,
      recharging); heat, experience, a Cortex Overclock's faster recharge
    - the Lance: its line, the 5 nearest, not beside it, never you (even from inside you), a wall, 24 damage raised in Overdrive
    - the Aegis: shots from mobs stopped (not players', not outside), enemies pushed, still up at 7 s, gone at 8
    - the Phantom: 12 blocks, up to a wall, untouchable for a second (not to the void), only you
    - the Graviton: 24 blocks off, or in front of a wall; pulls creatures in (not players, not pets), slams them at 3 s
    - the Foundry: materials checked and taken, one job at a time, 400 FE a tick, out of power, 30 s, 4 plating out; its
      slot taken (it waits); a piece needs a Wizard and its parts, built to the design in a minute, Made to Measure;
      Restyle (custom pieces only, parts kept); the buttons; saved; on Earth, the gamerule, the settings
- **Planted bugs:** 252 deliberately planted bugs (each rule, number, layout, state, power, hook, setting and resource broken in
  turn) were all caught. The first run missed 40; I added checks for 39 of them and ran them all again. I left out 1 that
  changes nothing anyone could see (explained in the test script).
- **Older checks:** all 14,011 checks in 43 suites still pass. The part-1 settings check knows the new section.
- **Compiling:** everything compiles with no warnings against my stand-ins for Minecraft and NeoForge, and against the GeckoLib
  jar you sent; all 410 Java files in the finished project parse.
- **Problems found along the way, all fixed:**
  - in the window, the inventory's label sat on the power bar, the Fabricate page's "It takes:" on the line above it, and long
    choices ("Thruster pack") ran into their arrows; the window is rearranged
  - a finished job came out one tick late

## Things to check in game

1. Craft a Zero-G Foundry, take it to orbit, power it: "Ready". On Earth: "Only works in orbit".
2. Fabricate page: step through the 13 parts; the materials go green as you carry them. Make Balanced Frame Plating: 30
   seconds, 4 plating.
3. Custom Suit page: you in the design; drag to turn; step every option and colour on each tab and watch the model change.
   Hover the ⓘ and the parts' icons.
4. Build all four pieces (a core needs a DEM Data Core). Wear them: One of a Kind. Your colours on the icons; the lights glow in
   the dark; another player sees your design.
5. Restyle with a new look: every custom piece you wear changes, free.
6. Bind the core's power on the quick wheel (gold) and use it: the Lance through a line of mobs; the Aegis against skeletons;
   the Phantom through a corridor; the Graviton on a group.
7. `/gamerule corePowers false`, `/gamerule foundryAnywhere true`: each does what it says.
