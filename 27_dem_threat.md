# Date A Live: DEM Threat (a wanted level, raids, and base defense)

DEM Industries keep a file on every spirit and every Shido. The more you do, the more they want you: like a wanted level, a
hidden **DEM Threat** of 0 to 100 shows as **five stars**. At two stars and up, DEM send **strike teams**: Bandersnatch in drop
pods, then a **Nibelcol** swarm, then ranked **Adepti**, and at five stars, sometimes **Ellen Mathers** or **Artemisia Bell
Ashcroft** herself. They go for your **Base Core**, or a Fissure Extractor of yours, or you.

To hold them off: a **Territory Shield Generator** (a dome that runs on FE and keeps DEM out), and **Reiryoku Beam and Pulse
Turrets**, fed with Reiryoku through **Reiryoku Conduits** from your Fissure Extractors or Reiryoku Containers.

Only spirits and Shidos draw DEM's eye. A Wizard, or a player in creative or spectator, is never raided, and nothing they do
raises Threat. Five gamerules and the new `[dem]` section of the server settings (106 settings) change all of it.

## How it goes

1. **You get noticed.** Seal a spirit, harvest a fissure, shoot down a Bandersnatch, clear a crashed DEM ship: DEM's radio, in
   chat, says they've opened a file on you, and the first star lights up at the top right of the screen.
2. **Make a Base Core** and place it where you want to make your stand. While you're within 96 blocks of it, raids come there.
3. **Defend it:** a Territory Shield Generator over it, turrets around it, and conduits from a Reiryoku Container (or your
   Fissure Extractors) to the turrets.
4. **At two stars, they come.** The radio warns you 30 seconds ahead, the stars flash and count down, and a boss bar shows the
   strike team. Beat them all for salvage and a big drop in Threat, or hold out for 8 minutes.
5. **Lie low** and Threat fades. Or make a **Signal Scrambler** from Nibelcol Fragments and send DEM false readings.

## DEM Threat

| Stars | From Threat | DEM's radio calls you | What comes |
|---|---|---|---|
| ★ | 10 | a person of interest | nothing yet |
| ★★ | 30 | a target | 3 Bandersnatch in a drop pod |
| ★★★ | 50 | a priority target | 4 Bandersnatch (2 pods), 6 Nibelcol |
| ★★★★ | 70 | a high-value target | 5 Bandersnatch (2 pods), 9 Nibelcol, an Adeptus |
| ★★★★★ | 90 | most wanted | 6 Bandersnatch (2 pods), 12 Nibelcol, 2 Adepti, and 1 time in 4 Ellen Mathers or Artemisia |

**What raises it:**

| You... | Threat |
|---|---|
| seal a spirit | 15 |
| harvest 1,000 Reiryoku from fissures (into containers or through conduits) | 6; 50% more for each of your Extractors at work past the first two |
| kill a Bandersnatch or a Nibelcol (not one in a raid) | 2 |
| kill an Adeptus (not one in a raid) | 8 |
| clear a crashed DEM ship's guard | 10 |

- **Fading:** once it hasn't risen for 5 minutes, it fades 2 a minute. Never during a raid.
- **Where you see it:** the stars at the top right (under any potion effect icons), the Spirit Journal's header ("DEM 3★"), and
  the Base Core's window. A star gained flashes them red and blue, and DEM's radio says so in chat. `display` in the settings can
  show them only in the journal, or hide them (DEM still warn you before a raid).
- Two advancements: "Person of Interest" (the first star) and "Most Wanted" (five).

## Raids

- **When:** at 2 stars or more, as soon as the last raid is long enough ago: 25 minutes at 2 stars, 20 at 3, 15 at 4, 10 at 5.
- **Where:** your Base Core, if you're within 96 blocks of it and it's online. Otherwise your nearest Fissure Extractor within
  48 blocks (an **outpost**). Otherwise, you, wherever you are (`huntInField`). Only in the overworld (`overworldOnly`).
- **The warning:** "Strike team launching, ETA 30 seconds." The stars flash and count down, and the Base Core's window says
  "Strike team inbound!".
- **The waves:** the drop pods first (they fall from 45 blocks up, crush whoever is under them, and open after a second), the
  Nibelcol swarm 25 seconds later, the Adepti 25 seconds after that. At most 24 units in all (the swarm is cut first).
- **What they do:** they fight you if you're near. Otherwise they close in on the Base Core and strike it each second:
  a Bandersnatch for 4, a Nibelcol for 2, an Adeptus for 8, a named Adeptus for 20. A Bandersnatch or an Adeptus strikes from up
  to 14 blocks away, a Nibelcol from up close. Under a Territory Shield, they strike the dome from outside instead.
- A boss bar shows how many are left and how the core stands ("DEM Strike Team: 11 left · Base Core 86%"), and so does the line
  under the stars.

**How it ends:**

| Outcome | When | Threat |
|---|---|---|
| **Won** | every unit down | -30, and the salvage: 4 steel ingots, 2 Realizer Circuits and a diamond, once more for each star past 2. "Not Today, Westcott" |
| **Held** | 8 minutes and the core still stands: they withdraw | -10 |
| **Breached** | the core's (or outpost's) integrity hits 0 | -40: they got what they came for (below) |
| **Downed** | in a raid on you, you die | -30 |
| **Called off** | you go more than 160 blocks away, to another world, or log out | none; the next raid comes after half the wait |

**A breach:** the Base Core goes **offline** for 10 minutes (no raid goes for it then, and it comes back at a quarter of its
integrity), and DEM take half the Reiryoku stored within 24 blocks (in placed Reiryoku Containers and turrets). An outpost's breach
drains half its fissure. With `demRaidGriefing` on (off by default), the core also blows up (a small explosion that breaks blocks).

## DEM's units

| Unit | Health | Territory | Notes |
|---|---|---|---|
| **Bandersnatch** | 40 | 8 | as in DEM's crashed ships (round 24): lasers and blades, a Territory shell that comes back |
| **Nibelcol** | 12 | none | Westcott's dolls: pale girls in black who swarm, circle and dive at you. 1 in 2 drops a **Nibelcol Fragment** |
| **Adeptus** (rank 3 to 10) | 60 at rank 10, +8 a rank up | 12 at rank 10, +1.5 a rank up | DEM's Wizards, in a wiring suit and DEM Mk III armor, with laser rifles and blades. Drop 1 **Adeptus Insignia** (2 at rank 5 or better), sometimes a Realizer Circuit |
| **Ellen Mathers**, Adeptus 1 | 400 | 40 | a boss bar; her blade hits for 7 hearts. At 15% health she **withdraws**, beaten: 3 insignia, 2 Realizer Circuits and a Bandersnatch Core. "The World's Strongest" |
| **Artemisia Bell Ashcroft**, Adeptus 2 | 320 | 30 | the same |

- A rank 3 Adeptus has 116 health and a 22.5 Territory. A Territory takes the damage first; what's left goes through.
- DEM's lasers pass through DEM's own units, and their drop pods don't crush them.
- Spawn eggs for the Nibelcol and the Adeptus are in the creative tab.

## The Base Core

- Place it: it's **your base** (one per player). Placing another moves your base there; the old one goes dark and its window
  offers "Make this my Base Core". Breaking it means you have no base.
- 1,200 integrity. It mends 2 a second once it hasn't been struck for 30 seconds.
- Its window: integrity, your Threat and stars, the countdown or the units left in a raid, the shields and turrets near it, and
  its status ("Quiet", "Strike team inbound!", "Under attack: defend the core!", "Breached", "Not its owner's Base Core now").

## The Territory Shield Generator

- A dome around it that **keeps DEM's units out**: one inside is thrown back out through the dome (it costs the shield 2, once a
  second per unit). Shots fired at the dome from outside stop on it (what they'd have done comes off its strength).
- It keeps the AST out too (`blocksAst`), but not other monsters unless `blocksMonsters` is on. Players, spirits and pets pass.
- **Power:** FE, from cables like any machine. It holds 2,000,000 FE and takes up to 20,000 a tick.
- **Radius:** 16 when placed; the window's - and + change it by 2, from 6 to 32. Its upkeep grows with the dome's area: 40 FE/t
  at 16, 10 at 8, 160 at 32.
- **Strength:** 1,500, and +50% for each **Territory Amplifier** in its two slots (3,000 with both). It wins back 20 a second at
  200 FE a point. Knocked to 0, it falls, and **reboots** in 30 seconds.
- The button switches it off and on. Off, it uses nothing.
- Its window: power, strength, upkeep, the amplifiers, and its status ("Up", "Charging", "Down: back up in 12s", "No power").
- "Under the Dome": the first time it stops something.

## Turrets and conduits

| Turret | Range | Damage | Rate | Reiryoku a shot |
|---|---|---|---|---|
| **Reiryoku Beam Turret** | 32 | 6 hearts (12 against a Territory that's up) | every second | 4 |
| **Reiryoku Pulse Turret** | 10 | 3 hearts to everything in range | every 1.5 seconds | 8 |

- A Beam Turret goes for DEM's units first, then whatever is nearest. Both need a clear line of sight.
- They fire at DEM's units and other monsters (`targetMonsters`), not the AST (`targetAst` off). **Never** at players, villagers,
  spirits or pets.
- Each holds 1,000 Reiryoku (250 beams). **Feed it:** a Reiryoku Container in its slot (hoppers too; the empty one comes out of
  the other slot), or **Reiryoku Conduits**.
- **Conduits** join turrets, placed Reiryoku Containers and Fissure Extractors (up to 1,024 conduits in one network). A network
  moves 100 Reiryoku a tick. A turret takes from containers first, then straight from an Extractor's fissure
  (`extractorFeeds`), which counts as harvesting (Threat).
- Its window: the Reiryoku stored, its range and damage, the cost, what the conduits hold, its kills, and its status.

## The Signal Scrambler

- Use it: -20 Threat, and it's used up. Once every 15 minutes, and not while a strike team is on its way.

## Settings

**Gamerules** (per world):

| Gamerule | Default | What it does |
|---|---|---|
| `demThreat` | true | false: Threat never rises, the stars don't show, no raids |
| `demRaids` | true | false: Threat still rises, but DEM never raid |
| `demThreatVisible` | true | false: the stars are hidden everywhere (DEM still warn you) |
| `demNamedAdepti` | true | false: Ellen and Artemisia never come |
| `demRaidGriefing` | false | true: a breached Base Core blows up |

**Config** (`config/datealive-server.toml`, or a world's own `serverconfig/datealive-server.toml`). Each setting has its comment
in the file. Damage is in tenths (20 = a heart).

| Section | Settings (defaults) |
|---|---|
| `[dem.threat]` | `enabled` true, `display` HUD (or JOURNAL, or HIDDEN), `warnings` true, `seal` 15, `fissurePerThousand` 6, `freeExtractors` 2, `extraExtractorPercent` 50, `demKilled` 2, `adeptusKilled` 8, `wreckCleared` 10, `quietMinutes` 5, `decayPerMinute` 2, `star1` to `star5` 10, 30, 50, 70, 90 |
| `[dem.raids]` | `enabled` true, `minStars` 2, `cooldown2Stars` to `cooldown5Stars` 25, 20, 15, 10 (minutes), `warningSeconds` 30, `maxMinutes` 8, `waveSeconds` 25, `baseRadius` 96, `outpostRadius` 48, `huntInField` true, `overworldOnly` true, `leashRadius` 160, `wonDrop` 30, `heldDrop` 10, `breachedDrop` 40, `downedDrop` 30, `rewards` ("4 datealive:steel_ingot", "2 datealive:realizer_circuit", "1 minecraft:diamond") |
| `[dem.squads]` | `perPod` 3, `bandersnatch` 3, `bandersnatchPerStar` 1, `nibelcolStars` 3, `nibelcol` 6, `nibelcolPerStar` 3, `adeptusStars` 4, `adeptus` 1, `adeptusPerStar` 1, `namedStars` 5, `namedChance` 25, `maxUnits` 24 |
| `[dem.nibelcol]` | `health` 12, `damage` 40, `dropChance` 50 |
| `[dem.adeptus]` | `health` 60, `healthPerRank` 8, `shield` 120, `shieldPerRank` 15, `laserDamage` 70, `bladeDamage` 90, `fireTicks` 24, `ellenHealth` 400, `ellenShield` 400, `artemisiaHealth` 320, `artemisiaShield` 300, `namedBladeDamage` 140, `retreatPercent` 15 |
| `[dem.base]` | `integrity` 1200, `regenPerSecond` 2, `regenDelaySeconds` 30, `offlineMinutes` 10, `stealPercent` 50, `stealRadius` 24, `griefPower` 30, `bandersnatchStrike` 4, `nibelcolStrike` 2, `adeptusStrike` 8, `namedStrike` 20 |
| `[dem.shield]` | `capacity` 2000000, `maxInput` 20000, `radius` 16, `minRadius` 6, `maxRadius` 32, `upkeep` 40, `strength` 1500, `amplifierPercent` 50, `regenPerSecond` 20, `fePerPoint` 200, `rebootSeconds` 30, `pushCost` 2, `blocksAst` true, `blocksMonsters` false |
| `[dem.turrets]` | `beamRange` 32, `beamDamage` 120, `beamTicks` 20, `beamCost` 4, `territoryPercent` 200, `pulseRange` 10, `pulseDamage` 60, `pulseTicks` 30, `pulseCost` 8, `buffer` 1000, `targetAst` false, `targetMonsters` true |
| `[dem.conduits]` | `rate` 100, `maxNetwork` 1024, `extractorFeeds` true |
| `[dem.scrambler]` | `drop` 20, `cooldownMinutes` 15 |

NeoForge sends this file to each player who joins, so the windows, the stars and the tooltips show the server's numbers.

**The `/demthreat` command** (operators): `/demthreat` shows your Threat, stars, the next raid's wait and your Extractors at
work. `/demthreat <player> set <0-100>`, `raid` (one now), `end` (the raid on now) and `clear`.

### Recipes (crafting table)

| Block or item | Recipe |
|---|---|
| **Base Core** | 4 steel ingots, a Realizer Circuit, 2 glass, an ender eye, a redstone block |
| **Territory Shield Generator** | 4 steel ingots, 2 amethyst blocks, a Realizer Circuit, a Bandersnatch Core, a redstone block |
| **Territory Amplifier** | 4 Adeptus Insignia, 4 gold ingots, a Realizer Circuit |
| **Reiryoku Beam Turret** | 3 steel ingots, 2 Bandersnatch Plating, 2 amethyst shards, a Realizer Circuit, an AST laser rifle |
| **Reiryoku Pulse Turret** | 3 steel ingots, 2 Bandersnatch Plating, 2 amethyst shards, an amethyst block, a Realizer Circuit |
| **Reiryoku Conduit** (8) | 4 steel ingots, 2 glass, 3 amethyst shards |
| **Signal Scrambler** (2) | 2 Nibelcol Fragments, 2 steel ingots, a Realizer Circuit, an ender pearl, a redstone |

The Bandersnatch Plating and Cores come from shooting down Bandersnatch and from crashed DEM ships (round 24's).

## Install

1. Copy `src/` over your project (the Java files and the resources).
2. Run `gradlew build`, then start the game once: `config/datealive-server.toml` gets the new `[dem]` section.

There's nothing to delete. The language file and the two block tags are replaced with versions that have the new lines. Existing
worlds keep working. Everyone starts at no Threat; sealing a spirit from now on counts.

### What's in it

- **New code (21 files):**
  - Plain Java, testable on its own: `DemThreat` (every rule: the stars, the meter rising and fading, the raid schedule, the
    strike team by stars, the Adepti's ranks, where a raid goes and how it ends, the core, the shield, the turrets)
  - The raids: `DemRaidService` (the meter, raids, waves, the units' orders, the endings, the `/demthreat` command),
    `DemThreatData` (each player's Threat and base, saved with the world), `DemUnits`
  - The stars: `DemThreatPayload` (game numbers only) and `DemThreatHud`
  - Units: `NibelcolEntity`, `AdeptusWizardEntity`, `DemDropPodEntity`, and their renderers `NibelcolRenderer`,
    `AdeptusRenderer`, `DemDropPodRenderer`
  - Defenses: `BaseCoreBlockEntity`, `ShieldGeneratorBlockEntity` and `ShieldDomeRenderer` (the dome),
    `ReiryokuTurretBlockEntity` and `ReiryokuTurretRenderer` (the head turns to its target), `ConduitBlock`, `ReiryokuNet`
    (conduit networks), `ReiryokuNode`
  - `SignalScramblerItem`
- **Changed code (15 files):**
  - `DateALiveMod`: the gamerules, blocks, items, block entities, entities, renderers, the HUD layer, the creative tab
  - `DateALiveConfig` (the `[dem]` section), `ConfigSplit` (`[dem]` goes in the server file), `ModAdvancements`
  - The power blocks' shared code (`PowerBlockEntity`, `PowerMachineBlock`, `PowerCapabilities`, `PowerScreen`): the three new
    windows, and a Base Core knowing who placed it
  - What raises Threat: `DatingAndSealingSystem` (sealing), `ReiryokuExtractorBlockEntity` (harvesting; and it joins conduits),
    `ShipCoreBlockEntity` (a wreck cleared)
  - `ReiryokuContainerBlockEntity` (a placed container joins conduits), `AstLaserEntity` (DEM's shots pass through DEM),
    `JournalService` (the stars in the journal), `KeybindHandler` (the stars' network message)
- **Resources (76 files):**
  - GeckoLib models and animations for the drop pod and both turrets, with their textures and glow masks
  - 64x64 skins for the Nibelcol, a ranked Adeptus, Ellen Mathers and Artemisia
  - 11 block and 4 item textures, and the dome's lattice
  - block states and models for the 5 blocks, models for the 11 items (two spawn eggs among them)
  - 5 loot tables and 7 crafting-table recipes
  - the pickaxe and iron-tool tags
  - six advancements: "Person of Interest", "Most Wanted", "Not Today, Westcott", "Under the Dome", "Outranked" and "The World's
    Strongest"
  - the language file, with 41 new lines (the gamerules' names and descriptions in the world options among them)

## Pictures

These are my mocks, not screenshots.

- `dem_raid.png`: a raid on a defended base: the Base Core under a Territory Shield's dome, beam and pulse turrets on conduits
  from a Reiryoku Container, a landed drop pod and its Bandersnatch striking the dome, a Nibelcol swarm, an Adeptus, another
  pod coming down. The boss bar, the stars and DEM's radio are drawn as the game draws them.
- `dem_windows_and_hud.png`: the Base Core's, the Territory Shield Generator's and a turret's windows, drawn from the screen's
  own layout code; the stars in each state; the boss bar; DEM's radio in chat.
- `dem_models.png`: the drop pod (falling, and open), both turrets, the Nibelcol, an Adeptus, Ellen Mathers and Artemisia, with a
  Bandersnatch for scale.
- `round24_textures.png`: the new textures and skins.

## Testing

- **New checks: 444**
  - **The rules (273):**
    - the stars at each line; the meter rising (fractions adding up), fading, and never past 0 or 100
    - harvesting with one to four Extractors at work; the raid schedule at each star; called off, won, held, breached, downed
    - the strike team at each star, the named Adepti's chance, the cap (the swarm cut first), the drop pods' loads
    - the Adepti's ranks; where a raid goes; how it ends, in every order things can happen in the same second
    - the core's strikes, mending and breach; the shield's upkeep, strength, regen, dome and pushes; the turrets' numbers
    - all 106 settings: each in the server file, its default the rules' default, each one read into its own place and only
      there, the switches, the display and the rewards
  - **The game's code and resources, read:** the registrations, the gamerules and their defaults, the hooks (sealing,
    harvesting, wrecks, DEM's lasers, the journal), the network message (game numbers only), and every resource (block states,
    models, textures, the GeckoLib models' bones and animations, the skins, loot, recipes, tags, advancements, the language file)
  - **On a stand-in world, with the real classes (171):**
    - who draws DEM's eye, each thing that raises Threat, the gamerules and settings that switch it off or hide it, fading
    - the Base Core: claiming, one each, its states, mending, saving
    - raids: the warning and countdown, the drop pod falling, crushing, opening and its crew joining, strikes on the core, a
      win and its rewards (growing with the stars), a four-star raid's three waves, a breach (offline, the Reiryoku taken, with
      and without `demRaidGriefing`), outposts, a stranger's Extractor, a raid in the field, being downed, calling it off, logging
      out, holding out
    - the Territory Shield: power, charging, its buttons, amplifiers, throwing DEM out (and who it lets stay), falling,
      rebooting, a raid striking its dome instead of the core
    - turrets: filling from containers, who they shoot and never shoot, the Territory bonus, walls, range, running dry, pulses;
      conduits and their rate; Nibelcol, Adepti and a named one withdrawing; the Signal Scrambler; saving
- **Planted bugs:** 129 deliberately planted bugs were all caught. The first run missed 4. One made no difference (a second
  check already keeps players from being thrown out), so I swapped it for one that does. The other 3 showed real gaps, so I
  added checks: a turret with `targetMonsters` off must still shoot DEM, someone else's Extractor isn't your outpost, and a drop
  pod doesn't crush DEM's own.
- **Older checks:** all 11,889 checks in 31 suites still pass. Two round-25 checks that each setting is in exactly one file now
  know the 106 new ones, and a round-24 check about lasers now knows that every DEM unit's shots pass through every DEM unit. I
  made my stand-in world more like the game (an entity's synced data starts at its defaults, moving up or down leaves the ground
  until it lands, health set through attributes counts, and turrets get a line of sight), and the older suites pass on it too.
- **Compiling:** everything compiles with no warnings against my stand-ins for Minecraft and NeoForge, and all 369 Java files
  in the finished project parse.
- **Problems the tests turned up, all fixed:**
  - the strike team couldn't reach a shield: the dome (radius 16) was beyond their strike range (14). They now aim at the dome.
  - the Pulse Turret's animation moved bones only the Beam Turret has
  - the Base Core's window had a line too long for it
  - a five-star team took a 300-integrity core in five seconds, so the core now has 1,200, the shield 1,500, and a push costs 2
- **Not run in game:** it still needs a real build.

## Things to check in game

1. As a spirit (or with a spirit sealed in you), seal a spirit: DEM's radio in chat, and one star at the top right. Open the Spirit
   Journal: "DEM 1★" in its header.
2. Try the same as a Wizard, and in creative: nothing.
3. `/demthreat <you> set 35` near a placed Base Core: the warning, the stars flashing and counting down, then the drop pod. Watch
   it fall and open. Fight the three Bandersnatch.
4. `/demthreat <you> set 75` and `/demthreat <you> raid`: the pods, then the Nibelcol swarm, then an Adeptus. Check the boss bar.
5. Stand 40 blocks off and let them strike the core: its window counts down. Let it be breached (in a test world): offline, and
   half the Reiryoku in a container beside it gone.
6. Build a Territory Shield Generator next to the core, power it, and raid again: the dome goes up, DEM bounce off it and strike it
   from outside. Knock it down: it reboots in 30 seconds. Try - and + in its window, and an amplifier.
7. A Beam Turret and a Pulse Turret with a Reiryoku Container in each, then on conduits from a placed container: they turn and fire
   at DEM, and never at you, a villager or your pet.
8. `/demthreat <you> set 95` and raid a few times: Ellen or Artemisia (a boss bar). Bring her down to 15%: she withdraws.
9. Beat a strike team: the salvage. Then lie low for a while: `/demthreat` shows it fading.
10. A Signal Scrambler: -20, then "DEM are wise to it" if you use another at once.
11. Fissure Extractors at work: Threat rises as they harvest. Away from your base, near an Extractor: the raid goes there.
12. `/gamerule demRaids false`, `demThreatVisible false`, `demNamedAdepti false`, `demThreat false`, and `demRaidGriefing true`:
    each does what it says.
13. Each GUI scale: the stars sit under any potion effect icons, and nothing in the three windows overlaps.
