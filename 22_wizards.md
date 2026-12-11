# Date A Live: Wizards (Realizer Bandwidth), the Fabricator's add-ons, blueprints

A player who'd rather fight like the AST than with a spirit's power can take a **Realizer License** and become a **Wizard**.
A Wizard wears a **CR-Unit**, slots **modules** into its Wiring Suit, and builds for a role, because no CR-Unit can run every
module at its best. Wizards level up, learn **techniques** and buy **upgrades** in their own **Wizard Tree**. CR-Units and
Realizer weapons **heat up**, and lock out at the top until they've cooled.

The **CR-Unit Fabricator** became a multiblock with **add-ons**. Better gear needs better add-ons and a **Fabricator Blueprint**,
researched in the Formula Lab.

Everything can be set per world (gamerules) and per server (config). With `wizardProgression` off, every Wizard has every
level's bandwidth, every upgrade and every technique at once. The gear still has to be made.

## Becoming a Wizard

1. Build a Fabricator (below) with a **Realizer Calibrator** next to it, and make a **Realizer License**.
2. Use the License (right-click). You're a Wizard. The "Licensed Wizard" advancement is granted.

**One or the other.** A Wizard can't use spirit powers, and a spirit user can't be a Wizard:

- A player with a Sephira crystal's power, a Resonance partner's power, or sealed spirits can't use a License. The game says why.
- A Wizard can't use a Sephira crystal or seal a spirit.
- To switch, resign: **Wizard Tree, Resign** (it asks twice). Your level and tree are kept for a later License (config
  `resignKeepsProgress`).

**The AST don't raid Wizards**: a licensed Wizard is one of theirs.

Operators have `/wizard info | license | resign | level <n> | xp <n> | points <n> | reset | cool`.

## The quick wheel, for a Wizard

The same keys as before. For a Wizard:

- **R** opens the quick wheel. The hub has **Loadout** (instead of Transform) and **Wizard Tree** (instead of the Spirit
  Tree).
- Your known techniques are around the hub. Bind them with left and right click, and cast with **V** and **B**, as a spirit
  does.
- If you've bound the Transform key, it opens the Loadout. A bound Spirit Tree key opens the Wizard Tree.

## Realizer Bandwidth and the loadout

Every module costs bandwidth. You run the **smaller** of two numbers:

- **What your CR-Unit can run:**
  - its Wiring Suit (the chest piece): Mk I 8, Mk II 12, Mk III 16
  - plus each other piece you wear: Mk I +1, Mk II +2, Mk III +3
  - plus **Bandwidth Coils**: +2 each, two per Wiring Suit
- **What you can handle:** 6 at level 1, then one more every two levels, plus a Realizer Capacity upgrade. That's 10 at
  level 10, 15 at level 20, 20 at level 30, 25 at level 40 and 30 at level 50.

A full Mk I runs 15, a full Mk II 22, a full Mk III 29. You outgrow Mk I around level 19 and Mk II around level 33. After that,
better gear is what holds you back, and the game says so when it happens.

**The Loadout window** (quick wheel: Loadout) shows the Wiring Suit you're wearing:

- Four sockets: Flight, Territory, Overclock and Scanner, one module each. Each shows its cost.
- A coil slot. A coil you put in becomes part of the suit for good.
- A bandwidth bar.
- A line saying what's wrong (overloaded, overheated, recalibrating) or where the numbers come from.

A module only goes in if the loadout still fits. Swapping counts only the difference. Taking one out gives it back. The
modules stay on the suit, so you can hand a configured suit to a friend. After any change, the modules are off for 5 seconds
while the Realizer recalibrates.

If you take off a piece or the coils no longer fit, the loadout can end up over what you run. Then it's **overloaded**, and
nothing runs until you fix it.

### Modules

| Module | I | II | III | Cost (I/II/III) |
|---|---|---|---|---|
| **Flight Thrusters** | fly (speed 5, like creative), 15 heat/s | speed 7, 12 heat/s | speed 9, 10 heat/s | 4 / 7 / 10 |
| **Territory Shielding** | absorbs 6 damage, back 0.5/s | 10, 1.0/s | 16, 1.5/s | 5 / 8 / 11 |
| **Weapon Overclock** | +15% damage, -10% cooldown, +20% heat | +30%, -20%, +35% | +45%, -30%, +50% | 3 / 6 / 9 |
| **Reiryoku Scanner** | spirits within 24 blocks | 40 blocks, and players and AST | 64 blocks, and every hostile mob | 2 / 3 / 5 |

All four at tier III cost 35, more than any CR-Unit runs, so you build for a role. For example, on a full Mk III (29):

- **Glass cannon:** Overclock III, Scanner III, Flight III and Territory I.
- **Tank:** Territory III, Flight III, Overclock II and Scanner I.

Neither has room for the other's best module.

- **Territory** takes damage for you, until it's down. It comes back after 5 seconds without a hit. Absorbing damage heats the
  suit. It doesn't stop the void, `/kill`, starving or drowning.
- **The scanner** draws a compass strip at the top of your screen: what's ahead as a mark, with the nearest one's distance,
  and what's behind as arrows. Pink is spirits, white players, blue AST and Wizards, red hostile mobs. A spirit player
  shows as a spirit only while her power is out.

## Heat

- A CR-Unit holds 100 heat. It sheds 16 a second, or half that while working hard (flying, or right after heat was added).
- Flying, the Territory absorbing damage, and techniques add heat.
- **At 100 the suit locks out:**
  - every module stops
  - the flight cuts out, and you drift down with slow falling until you land
  - only Emergency Vent works
  - it runs again once it's down to 30%
- **Weapons** have their own heat (shown as a bar on the item). They lock out at 100 and fire again at 40%:

| Weapon | Damage | Shots | Heat per shot | Cools per second |
|---|---|---|---|---|
| CR-Unit Laser Rifle | 6 | 2 a second | 14 | 18 |
| Anti-Spirit Missile Launcher | a 2.5 blast | every 3 s | 40 | 8 |
| Laser Blade | 9 (a sword) | a sword's | 12 per hit | 12 |
| CR-Unit Sniper Rifle (new) | 14 | every 1.5 s | 30 | 12 |
| Heavy Blaster (new) | 20, plus a burst that breaks no blocks | every 2.5 s | 45 | 10 |

Fired as fast as it goes, the rifle manages about 19 shots in a row (ten seconds) before it locks out, or 7 with Overclock III. Heat Sinks
ranks make it shed heat faster. Firepower ranks and Overclock raise the damage. The missile's blast grows more slowly, and never
past double.

Creative players don't heat up. Gamerule `realizerHeat` false turns heat off. AST soldiers' guns don't heat, because their
AI paces them.

## Levels and the Wizard Tree

- **Experience comes from:**
  - Realizer weapon damage to hostile mobs and to spirits in their power: 2 per point
  - a kill: 10
  - a spirit brought down: 60
  - each technique: 6
  - each point the Territory absorbs: 1
- **Levels:** 80 XP to level 2, then 30 more for each level after it. Level 50 is the top, at 39,200 XP in all.
- **Points:** one each level, and an extra one every fifth level. That's 59 by level 50: enough for everything, with 18 over.
- **The Wizard Tree** (quick wheel: Wizard Tree) shows:
  - your level, experience and points
  - a bandwidth line: what you handle, what your suit runs, and what you're running
  - Upgrades: five ranks each, 1 point a rank
  - Techniques, each learned once with points

| Upgrade | Per rank |
|---|---|
| Realizer Capacity | +1 bandwidth |
| Heat Sinks | +8% cooling (suit and weapons) |
| Heat Tolerance | +8% heat the suit holds |
| Territory | +10% shield strength |
| Firepower | +6% Realizer weapon damage |
| Thrusters | +6% flight speed |

| Technique | Level | Points | Heat | Recharge | Needs | Does |
|---|---|---|---|---|---|---|
| Emergency Vent | 1 (known) | 0 | 0 | 30 s | nothing | dumps half the suit's top heat (and the weapons' in your hands); modules off 2 s. Works while locked out. |
| Thruster Burst | 8 | 1 | 12 | 4 s | Flight | a dash where you look |
| Scanner Pulse | 14 | 2 | 10 | 20 s | Scanner | everything within 48 blocks glows for 8 s |
| Territory Bind | 19 | 2 | 25 | 25 s | Territory | holds everything within 6 blocks for 3 s |
| Overdrive | 25 | 3 | 0, then 40 | 60 s | Overclock | 8 s of weapons that make no heat and hit 25% harder; then the suit takes 40 heat |
| Territory Crush | 30 | 3 | 45 | 45 s | Territory | 10 damage to everything within 5 blocks, thrown back |

**The HUD** (bottom right, Wizards only) shows:

- your level and points, with an experience bar
- the Territory
- your modules: lit while they run, dim while they don't
- bandwidth used and run
- heat, with a mark where a locked suit comes back

## The CR-Unit Fabricator

**The multiblock:**

- The Fabricator stands on a **3x3 platform**: iron blocks, with redstone blocks in the corners. This is the same platform as before.
- **Add-ons** go on any of the 8 spots around it, on the platform.
- Right-click the Fabricator. If the platform is wrong, it says what's missing and marks the spots. The window opens anyway.

| Add-on | Recipe (crafting table) | Lets it make |
|---|---|---|
| **Realizer Calibrator** | steel, a Realizer Circuit, quartz, a comparator, a redstone block | Realizer gear: the License, modules, coils |
| **Precision Forge** | steel blocks, blaze rods, a blast furnace | tier II and III gear |
| **Mana Reactor** | steel blocks, diamonds, Realizer Circuits, spirit ore | tier III gear (with the Forge) |
| **Assembly Arm** | steel, a piston, iron, redstone | each makes crafts 25% faster, for the same power. Two count. |

The add-ons need an iron pickaxe. Two new parts are made on the crafting table: the **Realizer Circuit** (2 from redstone, gold,
quartz and steel) and the **Blank Schematic** (2 from paper, lapis and steel).

**The window:**

- The 9x9 grid, with a faint picture of what each slot needs.
- The arrows: ‹ › step through the 31 recipes, « » a family at a time.
- The recipe's family and tier, which add-ons it needs (green or red), whether its blueprint is in, its time and power.
- The blueprint slot and the output.
- **Craft**, **Fill** and **Clear**. Fill lays the pattern from your inventory and says what's still missing. Clear gives the
  grid back.
- A status line, in the order you'd fix things.
- The power bar.
- The add-ons it can see.

**A craft:**

- It uses its power tick by tick, and waits while there's too little. A tier III craft uses 600,000 FE in all, more than the
  200,000 the Fabricator holds, so keep power flowing in.
- It stops if the platform breaks, or an add-on, the blueprint or anything in the grid is taken away. Nothing is used up
  then: one of each item goes only when the craft finishes.
- Making tier III gear grants "Cutting Edge".

**31 recipes in 10 families.** The old laser rifle, missile launcher and CR-Unit patterns are kept.

| Family | Tier | Add-ons | Blueprint | Recipes |
|---|---|---|---|---|
| Mk I CR-Unit | I | — | no | Headgear, Wiring Suit, Leg Guards, Thruster Boots (60 s) |
| Basic Weapons | I | — | no | Laser Rifle, Missile Launcher, Laser Blade (new) |
| Realizer License | I | Calibrator | no | Realizer License |
| Tier I Modules | I | Calibrator | no | Bandwidth Coil, Flight / Territory / Overclock / Scanner I (30 s) |
| Mk II CR-Unit | II | Forge | yes | the four Mk II Assault pieces (80 s) |
| Sniper Rifle | II | Forge | yes | CR-Unit Sniper Rifle |
| Tier II Modules | II | Calibrator, Forge | yes | the four tier II modules (40 s) |
| Mk III CR-Unit | III | Forge, Reactor | yes (needs Mk II's) | the four Mk III Elite pieces (120 s) |
| Heavy Blaster | III | Forge, Reactor | yes (needs the Sniper's) | Heavy Blaster |
| Tier III Modules | III | Calibrator, Forge, Reactor | yes (needs tier II's) | the four tier III modules (60 s) |

**The CR-Unit tiers:**

- **Mk I:** the CR-Unit as before. A full set is 30 armor with 4 toughness, already better than netherite.
- **Mk II Assault** (blue): 32 armor, 5 toughness, a little knockback resistance.
- **Mk III Elite** (purple): 36 armor, 6 toughness, more knockback resistance.

All of them are unbreakable. What sets the tiers apart is mostly their bandwidth.

Each piece's tooltip shows its tier and bandwidth. The Wiring Suit's shows its loadout.

## Blueprints: researched in the Formula Lab

- The Formula Lab's window has arrows next to its title. They pick a project: the Spirit Formula as before, or one of the
  six **Fabricator Blueprints** (Mk II and Mk III CR-Units, the Sniper Rifle, the Heavy Blaster, and the tier II and tier III modules).
- A blueprint is researched on a **Blank Schematic**, with its own materials, power and minigame:
  - tier II: 100,000 FE, difficulty 110%
  - tier III: 160,000 FE, difficulty 140%
- **Tier III** blueprints need the tier II blueprint they build on in the lab's blueprint slot. It comes back when the
  research ends.
- A blueprint goes in the Fabricator's blueprint slot. It never wears out, unless config `blueprintUses` says otherwise.
- The first one grants "Drawn in Light".

| Blueprint | Materials |
|---|---|
| Mk II CR-Unit | 8 steel ingots, 4 diamonds, 4 redstone, 2 gold ingots |
| Tier II Modules | 4 diamonds, 8 redstone, 4 quartz, 2 ender pearls |
| Sniper Rifle | 8 steel ingots, 2 diamonds, a spyglass, 4 redstone |
| Mk III CR-Unit | 2 netherite ingots, 4 diamonds, 2 spirit ore, 8 steel ingots |
| Tier III Modules | a netherite ingot, 4 diamonds, 2 spirit ore, 4 amethyst shards |
| Heavy Blaster | 2 netherite ingots, 4 diamonds, 2 spirit ore, 4 TNT |

Gamerule `fabricatorBlueprints` false: nothing needs a blueprint, and the lab offers only the Spirit Formula.

## Settings

**Gamerules** (per world):

| Gamerule | Default | What it does |
|---|---|---|
| `wizardProgression` | true | false: every Wizard has the top level's bandwidth, every technique, and (config `offMaxesUpgrades`) every upgrade at once. The CR-Unit and modules still have to be made. |
| `wizardXpMultiplier` | 100 | Wizard experience, in percent |
| `realizerHeat` | true | false: no heat, no lockouts |
| `wizardFlight` | true | false: Flight Thrusters don't fly (Thruster Burst still works) |
| `realizerLicenses` | true | false: Licenses can't be used |
| `fabricatorBlueprints` | true | false: no Fabricator recipe needs a blueprint |

**Config** (`config/datealive-common.toml`). Each setting has its comment in the file.

`[wizard]`: `offMaxesUpgrades` (true), `resignKeepsProgress` (true).

| Section | Settings (defaults) |
|---|---|
| `[wizard.leveling]` | `maxLevel` 50, `xpBase` 80, `xpPerLevel` 30, `xpPerDamage` 2, `xpPerKill` 10, `xpPerSpiritKill` 60, `xpPerTechnique` 6, `xpPerAbsorbed` 1, `xpInCreative` false, `pointsPerLevel` 1, `bonusPointEvery` 5 |
| `[wizard.tree]` | `startingTechniques` 1, `firstTechniqueLevel` 8, `lastTechniqueLevel` 30, `techniqueCostMin` 1, `techniqueCostMax` 3, `maxRank` 5, `rankCost` 1, `capacityPerRank` 1, `coolingPerRank` 8, `tolerancePerRank` 8, `territoryPerRank` 10, `firepowerPerRank` 6, `mobilityPerRank` 6 |
| `[wizard.bandwidth]` | `baseCapacity` 6, `capacityPerLevelTenths` 5, `mk1/2/3SuitBandwidth` 8/12/16, `mk1/2/3PieceBandwidth` 1/2/3, `mk1/2/3MaxCoils` 2/2/2, `coilBandwidth` 2, `flightCostI/II/III` 4/7/10, `territoryCost…` 5/8/11, `overclockCost…` 3/6/9, `scannerCost…` 2/3/5, `recalibrateSeconds` 5 |
| `[wizard.heat]` | `maxHeat` 100, `coolPerSecond` 16, `activeCoolingPercent` 50, `coolDelayTicks` 20, `resumePercent` 30, `flightHeatI/II/III` 15/12/10, `territoryHeatPerDamage` 4, `lockoutSlowFall` true, `weaponResumePercent` 40 |
| `[wizard.modules]` | `flightSpeedI/II/III` 5/7/9, `territoryShield…` 6/10/16, `territoryRegenTenths…` 5/10/15, `territoryDelaySeconds` 5, `overclockDamage…` 15/30/45, `overclockCooldown…` 10/20/30, `overclockHeat…` 20/35/50, `scannerRange…` 24/40/64 |
| `[wizard.weapons]` | for `rifle`, `missile`, `sniper`, `blaster`: `…Damage` in tenths (60, 25, 140, 200) and `…CooldownTicks` (10, 60, 30, 50); for those and `blade`: `…Heat` (14, 40, 30, 45, 12) and `…CoolingPerSecond` (18, 8, 12, 10, 12) |
| `[wizard.techniques]` | `…Heat` and `…CooldownSeconds` for `vent`, `burst`, `pulse`, `bind`, `overdrive`, `crush` (heat 0/12/10/25/0/45, recharge 30/4/20/25/60/45); `ventPercent` 50, `ventSeconds` 2, `burstPower` 22, `pulseRadius` 48, `pulseSeconds` 8, `bindRadius` 6, `bindSeconds` 3, `overdriveSeconds` 8, `overdriveDamagePercent` 25, `overdriveAfterHeat` 40, `crushRadius` 5, `crushDamage` 10 |
| `[fabricator]` | `energyCapacity` 200000, `maxEnergyInput` 2000, `craftSecondsTier1/2/3` 60/80/120, `fePerTickTier1/2/3` 50/120/250, `armSpeedPercent` 25, `maxArms` 2, `freeBlueprints` (mk1_suit, basic_weapons, license, modules_1), `blueprintUses` 0 (= forever) |
| `[research.blueprints]` | `<family>Materials` for each family (the table above; up to 4 kinds, tags allowed), `tier1/2/3Energy` 60000/100000/160000, `tier1/2/3Difficulty` 80/110/140 |

To make a family need no blueprint, add it to `freeBlueprints`. Removing the tier I families from it makes those need
blueprints too, and the lab then offers them.

## Install

1. Copy `src/` over your project.
2. Run `gradlew build`.

There's nothing to delete. Existing worlds keep working:

- A Fabricator that was crafting when you updated stops on its first tick, with nothing used up.
- The old CR-Unit pieces are the Mk I pieces.

### What's in it

- **New code (23 files):**
  - Plain Java, testable on its own:
    - `Wizards`: the rules and the arithmetic
    - `WizardTree`: levels, points, ranks and techniques
    - `Loadout`: the modules and coils on a suit
    - `Heat`: the suit's and the weapons' heat
    - `FabricatorRecipes`: the 31 recipes, time and power, the status
    - `FabricatorShape`: the platform and the add-ons
    - `ResearchProjects`: what the lab can research
  - The game:
    - `WizardProgress`: who's a Wizard, experience, the tree's requests, `/wizard`
    - `WizardSuit`: bandwidth, heat, flight, Territory, the scanner, weapon heat
    - `WizardTechniques`
  - Items and blocks: `RealizerLicenseItem`, `RealizerModuleItem`, `FabricatorBlueprintItem`, `LaserBladeItem`, `InfoItem` and
    `FabricatorAddonBlock`.
  - The screens: `WizardLoadoutMenu`, `WizardLoadoutScreen`, `WizardTreeScreen` and `WizardHud`.
  - Three network messages: `WizardRulesPayload`, `WizardActionPayload` and `ScannerPayload`. They carry only the game's
    numbers, never the config, and each has a size limit.
- **Changed code (24 files):**
  - `DateALiveMod`: the gamerules, items, add-ons, armor materials, attachments, the window and the HUD
  - `DateALiveConfig`: `[wizard]`, `[fabricator]` and `[research.blueprints]`
  - the Fabricator: `AstFabricatorBlock`, `AstFabricatorBlockEntity`, `AstFabricatorMenu`, `AstFabricatorScreen` and
    `FabricatorCraftPayload`
  - the weapons: `AstWeaponItem`, `AstLaserEntity` and `AstMissileEntity` (damage and blast set by the weapon that fires them)
  - `CrUnitArmorItem`: the three tiers
  - the Formula Lab: `FormulaLabConsoleBlock`, `FormulaLabConsoleBlockEntity`, `FormulaLabMenu`, `FormulaLabScreen` and
    `FormulaResearch`
  - spirits and Wizards kept apart: `SephiraCrystalItem`, `DatingAndSealingSystem` and `AstRaidService`
  - the quick wheel and the keys: `AbilityWheelScreen`, `ExecuteAbilityPayload`, `SelectAbilityPayload` and `KeybindHandler`
  - `ModAdvancements`
- **Resources (93 files):**
  - textures and models for 28 items (the twelve modules, a coil, the License, a circuit, a schematic, a blueprint, three
    weapons and the eight Mk II and Mk III pieces)
  - the four add-on blocks
  - armor textures for Mk II and Mk III
  - six crafting-table recipes
  - pickaxe tags
  - three advancements: "Licensed Wizard", "Drawn in Light" and "Cutting Edge"
  - 54 new lines in the language file, including the gamerules' names and descriptions in the world options

## Pictures

These are my mocks, not screenshots.

- `wizard_screens.png`:
  - the Loadout window, with a socket's tooltip
  - the Wizard Tree
  - the HUD while flying, with the scanner's compass and weapon heat bars
  - an overheated suit
- `fabricator.png`: the Fabricator's window, and the multiblock with its add-ons, using the mod's textures.
- `realizer_textures.png`: the new items, and the Mk II and Mk III armor.

## Testing

- **New checks: 1,493**
  - **The rules:**
    - bandwidth from levels and gear
    - "can't max everything", and the glass-cannon and tank builds
    - when each CR-Unit is outgrown
    - heat: how long each thruster flies, how long a lockout lasts, how many shots each weapon fires before it locks
    - the tree's costs and levels, and that level 50 buys everything
    - all 31 recipes, the old patterns kept, time and power with the arms
    - the platform, the add-ons and the projects
    - every message's round trip and limits
  - **The game's code, read:**
    - the registrations: gamerules, items, attachments (a Wizard's level and License survive death, heat doesn't)
    - the config's keys
    - spirits and Wizards kept apart
    - the network's safety
    - every screen's text fitting where it's drawn, at GUI scale 2 too
    - the resources
  - **On a stand-in world, with the real classes:**
    - the License, and who may hold one
    - the rules each player's game is told
    - the tree's requests
    - the Loadout window, clicked as the game clicks, including how NeoForge probes slots
    - flying, heat, lockout, slow falling, and every gamerule
    - the Territory
    - every weapon's damage, heat and lockout
    - all six techniques
    - the scanner
    - experience
    - the Fabricator, from no platform to tier III, with power cut, everything that stops a craft, arms, blueprint wear,
      saving mid-craft and its buttons
    - blueprint research, including tier III giving the tier II blueprint back
    - the HUD, the Loadout window, the Wizard Tree, the Fabricator's window and the quick wheel
- **Planted bugs:** 96 deliberately planted bugs were all caught.
- **Older checks:** all the earlier suites still pass (8,694 checks in all). Three older checks that looked for exact text in
  code this round extended (the cast keys, the quick wheel's skills, the advancement list) were widened to allow the additions.
- **Compiling:** everything compiles cleanly against my stand-ins for Minecraft and NeoForge.
- **Problems the mocks and tests turned up, all fixed:**
  - the Clear button's text didn't fit (it would have scrolled)
  - the grid's hints were too strong a blue
  - the Territory upgrade's line ran under its + button in the default window
  - two family names were too long for the panel
- **Not run in game:** it still needs a real build.

## Things to check in game

1. Make a Realizer Calibrator and a Realizer Circuit, build the Fabricator's platform, and put the Calibrator next to it.
   Make a Realizer License and use it.
2. As a spirit (or a Sealer), try to use a License: it's refused, and says why. As a Wizard, try a Sephira crystal: refused too.
3. Make a Mk I CR-Unit (Fill lays the pattern for you), put it on, and open the quick wheel. Loadout: put in Flight Thrusters I
   and Reiryoku Scanner I. After 5 seconds, double-tap jump: you fly.
4. Fly until the suit overheats. You drift down. It comes back at 30%.
5. Fire the laser rifle until it locks out (watch its bar). Then use Emergency Vent.
6. Fight with Realizer weapons until you level (`/wizard level 8` saves time). Learn Thruster Burst, bind it, and cast it with V.
7. Add a Precision Forge. Research the Mk II CR-Unit blueprint in a Formula Lab (the arrows by its title), then make the Mk II
   Wiring Suit with the blueprint in the Fabricator.
8. Add a Mana Reactor and two Assembly Arms. Research the Mk III blueprint (with the Mk II one in the lab), and make a Mk III
   piece with power flowing in.
9. Check the Mk II and Mk III armor in F5.
10. `/gamerule wizardProgression false`: the Wizard Tree says everything is unlocked, and the quick wheel has all six techniques.
11. `/gamerule realizerHeat false`, `wizardFlight false`, `fabricatorBlueprints false`, `realizerLicenses false`: each does what
    it says.
12. Scanner III with a spirit, a zombie and a friend around: the compass shows each, nearest first.
