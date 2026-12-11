# Date A Live: orbit (part 3, second half: Monocrystal cyberware)

Twenty-three new implants, all made in the **Zero-G Foundry** (on its new **Implants** page, in orbit) and installed at the
**Neural Surgery Station** as usual. There are three kinds:

- **The Monocrystal tier:** eight new implants, one for each body slot. They're strong, with load 5 and a drawback each.
- **The special ones:** four implants with a power of their own. Three put a power on your **quick wheel** (Neural Scan, Zero-G
  Dash, Overpulse), and the Phase Skin turns a killing blow aside.
- **Refined:** any of the eleven original implants, refined with Monocrystal. Its good is 1.5 times as strong and its drawback is
  halved, for one more point of load.

The Earth–orbit uplink comes next round.

A gamerule (`implantPowers`) and a new `[cyberware]` section in the server settings (75 settings) change all of it.

## Making them: the Foundry's Implants page

- The Zero-G Foundry's window has a third tab, **Implants**. Pick one of the 23 with the arrows. The window lists what it takes
  (green if you have enough, with how many you have), and hovering its name shows its tooltip. **Make** starts it.
- It works like a part: only in orbit (or anywhere with `foundryAnywhere`), the materials come out of your inventory, and it
  takes **45 seconds** at 400 FE a tick (360,000 FE). Then the implant comes out in the Foundry's slot.

| Implant | Takes |
|---|---|
| Any of the Monocrystal tier | 6 Monocrystal Shards, 2 Nibelcol Fragments, 2 Realizer Circuits, an Adeptus-Grade Alloy, and: |
| · Lattice Cortex | an Adeptus Insignia |
| · Monocrystal Optics | an Eye of Ender |
| · Crystal Heart | a Condensed Reiryoku Cell |
| · Vacuum Lungs | 2 Phantom Membranes |
| · Lattice Spine | 2 Realizite Ingots |
| · Monocrystal Edge | a Netherite Scrap |
| · Zero-G Legs | Vector Thrusters (a Foundry part) |
| · Crystal Skin | 2 Bandersnatch Plating |
| Any of the special ones | a **DEM Data Core**, 8 Monocrystal Shards, 2 Realizer Circuits, and: |
| · Oracle Jack | a Spyglass |
| · Vector Legs | Burst Thrusters (a Foundry part) |
| · Resonance Heart | a Quantum Battery Cell |
| · Phase Skin | a Totem of Undying |
| A refined one | **the original implant**, 4 Monocrystal Shards, a Realizer Circuit |

Every list can be changed in `[cyberware.implantMaterials]`.

## Load

Your tolerance is 8, plus 1 for every 10 Wizard levels (13 at level 50), and going over it costs strain as before. The new
implants are heavy:

| Kind | Load |
|---|---|
| The Monocrystal tier | 5 each |
| The special ones | 4 each |
| A refined one | its original's, plus 1 |

So a Wizard can carry two or three of the new ones, and a whole Monocrystal body is a lot of overload. The station's panel shows
the load as always.

## The Monocrystal tier

| Slot | Implant | Good | Drawback |
|---|---|---|---|
| Brain | **Lattice Cortex** | +5 Realizer bandwidth; techniques, core powers and implant powers recharge 25% faster | techniques strain you 25% more |
| Eyes | **Monocrystal Optics** | +25% Realizer weapon damage; double Reiryoku Scanner range; **night vision** | explosions **and solar flares** blind you for 3 s |
| Heart | **Crystal Heart** | +4 max health (2 hearts); strain builds 20% slower | fire hurts you 50% more |
| Lungs | **Vacuum Lungs** | in orbit's vacuum your air goes at **25% of the speed** (a basic dress's share on top); flight makes 25% less heat | strain drains 20% slower |
| Spine | **Lattice Spine** | +4 Realizer bandwidth; Loadout changes need no recalibrating | strain builds 15% faster |
| Arms | **Monocrystal Edge** | +35% attack damage, +15% attack speed | each melee hit: +0.75% strain |
| Legs | **Zero-G Legs** | +20% speed; 10 more blocks of safe falling; **orbit's low gravity doesn't throw you further** | −15% flight speed |
| Skin | **Crystal Skin** | +6 armour, +3 toughness; projectiles do 25% less | −8% speed |

Night vision isn't a drawback, so it stays on when `implantDrawbacks` is off. It goes away in a blackout, like the rest.

## The special ones

| Slot | Implant | What it does | Cost |
|---|---|---|---|
| Brain | **Oracle Jack** | **◇ Neural Scan** (quick wheel): everything living within 32 blocks of you glows for 10 s, through walls. You're told how many. | +4% strain; 30 s to recharge |
| Legs | **Vector Legs** | **◇ Zero-G Dash** (quick wheel): a dash of about 8 blocks where you look, even in mid-air or straight up. Falls don't hurt for 3 s after. | +2% strain; 4 s |
| Heart | **Resonance Heart** | **◇ Overpulse** (quick wheel): vents **all** your suit's heat at once, and it works even when you're overheated and locked out | half the heat it vents becomes strain (80 heat: +40%); 60 s |
| Skin | **Phase Skin** | a hit that would kill you leaves you at one heart instead, untouchable for 2 s. Not the void, not `/kill`. | +25% strain; once every 5 minutes |

- The powers are on your quick wheel in violet, next to your techniques. They don't use the suit's heat.
- They're refused when gamerule `implantPowers` is off, in a blackout, while your implants are offline after one, or while
  recharging. A Cortex Overclock or Lattice Cortex can't be in the same slot as the Oracle Jack, but either one speeds up the
  dash and the Overpulse.

## Refined implants

A refined implant works exactly like its original, with every good number 1.5 times as big and every drawback halved (rounded
down). It has one more point of load and is named "Refined …". Some examples:

| Refined | Good | Drawback |
|---|---|---|
| Cortex Overclock | +4 bandwidth, 22% faster recharge | techniques strain you 25% more |
| Adrenal Stabilizer | strain builds 22% slower; Speed and Resistance last 9 s | −1 max health |
| Direct-Link Optics | +22% weapon damage, +75% scanner range | explosions blind you for 1 s |
| Kinetic Legs | +22% speed, 9 more blocks of safe falling | −5% flight speed |

Refining takes the original implant itself, so you'll want a spare.

## Advancements

| Advancement | How |
|---|---|
| **Crystal Clear** (after Augmented) | have a new implant installed: one of the tier, a special one or a refined one |
| **Lattice Body** (challenge) | all eight slots with new implants |
| **Not Today** (goal) | live through a killing blow with a Phase Skin |

## Also fixed

The creative tab now gives custom CR-Unit pieces with their default design set, so their armour matches their tooltip. Before,
a piece from the creative tab had no design on it.

## Settings

### Gamerule

| Gamerule | Default | What it does |
|---|---|---|
| `implantPowers` | true | false: Neural Scan, Zero-G Dash, Overpulse and the Phase Skin's save don't work |

The older implant gamerules (`neuralImplants`, `implantDrawbacks` and the rest) work on the new implants too.

### `[cyberware]` in `config/datealive-server.toml`

The server file is sent to every player's game, so nothing secret belongs in it. It has none.

| Section | Settings (defaults) |
|---|---|
| `[cyberware.list]` (52) | refining: `refinedBenefitPercent` 150, `refinedDrawbackPercent` 50, `refinedExtraLoad` 1 |
| | Lattice Cortex: `latticeLoad` 5, `latticeBandwidth` 5, `latticeRechargePercent` 25, `latticeStrainPercent` 25 |
| | Monocrystal Optics: `monoOpticsLoad` 5, `monoOpticsDamagePercent` 25, `monoOpticsScannerPercent` 100, `monoOpticsBlindSeconds` 3 |
| | Crystal Heart: `heartLoad` 5, `heartHealth` 4, `heartStrainPercent` 20, `heartFirePercent` 50 |
| | Vacuum Lungs: `vacuumLungsLoad` 5, `vacuumAirPercent` 25, `vacuumHeatPercent` 25, `vacuumDrainPercent` 20 |
| | Lattice Spine: `latticeSpineLoad` 5, `latticeSpineBandwidth` 4, `latticeSpineStrainPercent` 15 |
| | Monocrystal Edge: `edgeLoad` 5, `edgeDamagePercent` 35, `edgeSpeedPercent` 15, `edgeMeleeStrain` 75 (hundredths of a percent) |
| | Zero-G Legs: `zeroGLoad` 5, `zeroGSpeedPercent` 20, `zeroGSafeFall` 10, `zeroGFlightPercent` 15 |
| | Crystal Skin: `crystalSkinLoad` 5, `crystalSkinArmor` 6, `crystalSkinToughness` 3, `crystalSkinProjectilePercent` 25, `crystalSkinSlowPercent` 8 |
| | Oracle Jack: `oracleLoad` 4, `oracleRadius` 32, `oracleSeconds` 10, `oracleStrain` 400, `oracleRecharge` 30 |
| | Vector Legs: `vectorLoad` 4, `vectorDistance` 8, `vectorStrain` 200, `vectorRecharge` 4 |
| | Resonance Heart: `resonanceLoad` 4, `resonanceStrainPercent` 50, `resonanceRecharge` 60 |
| | Phase Skin: `phaseLoad` 4, `phaseCooldown` 300, `phaseUntouchableTicks` 40, `phaseStrain` 2500 |
| | the Foundry: `foundrySeconds` 45 |
| `[cyberware.implantMaterials]` (23 lists) | one per implant (`latticeCortex` … `phaseSkin`, `refinedCortexOverclock` … `refinedSubdermalWeave`): `"count item_id"` lines, as in the table above |

Strain is in hundredths of a percent (400 is 4%). The originals' own numbers stay under `[implants]`.

## Install

1. Copy `src/` over your project (the Java files and the resources).
2. Run `gradlew build`, then start the game once: `config/datealive-server.toml` gets the `[cyberware]` section.

There's nothing to delete. The language file is replaced with a version that keeps every old line and adds the new ones.

### What's in it

- **New code (1 file):** `ImplantPowers`: the three quick-wheel powers (their refusals, strain and recharge) and the Phase Skin.
- **Changed code (15 files):**
  - `Implants` (plain Java, testable on its own): the new implants and their kinds, their numbers (`MonoRules`), loads, what
    each does (refined ones scaled), what they do beyond the old numbers (night vision, fire, projectiles, the vacuum's air,
    orbit's knockback, flares), the powers' numbers, tooltips, what the Foundry takes for each, the Implants page's line
  - `NeuralService` (night vision, fire and projectiles, blinding, the Adrenal Stabilizer's seconds, the advancements, the
    items), `OrbitLife` and `OrbitLifeService` (the Lungs' air, the Legs' footing, the flares' light), `SurgeryStationBlockEntity`
    (its load line)
  - `FoundryBlockEntity`, `FoundryLayout`, `FoundryScreen`, `FoundryActionPayload`: the Implants page and its job
  - `WizardTechniques` (the powers on the quick wheel), `AbilityWheelScreen` (in violet)
  - `DateALiveMod` (23 items, the gamerule, the creative tab's custom pieces), `DateALiveConfig` (the section), `ConfigSplit`
    (in the server file), `ModAdvancements` (3 advancements)
- **Resources (50 files):** 23 item models and textures (made from the originals' icons: the tier recut in crystal, the
  special ones in violet with a diamond, a refined one its original with a shard set in), 3 advancements, the language file
  (31 new lines).

## Testing

- **New checks: 191**
  - **The rules (113):**
    - the kinds: 11 originals, 8 of the tier (one a slot), 4 special, 11 refined (each its original's slot and name, working
      as it); ids read back; the three powers by name; what the Foundry makes, in order
    - loads: the tier 5, the special ones 4, refined one more; each from its own setting; a body's load
    - what each does: every refined original's numbers (1.5 times, halved, from the settings), each of the tier's, drawbacks
      off, offline, the special ones changing nothing; the extras (night vision, blinding, fire, projectiles, the vacuum's air,
      footing, the Phase Skin, the powers); the powers' strain and recharge, the Phase Skin's cooldown, the Overpulse's strain,
      the dash's speed
    - the tooltips (every new one: slot, load, kind, a good and a cost; exact lines for some), what each takes (all 23 different)
    - Vacuum Lungs' air (a quarter as fast; a basic dress's share on top; no difference where there's air)
    - the window: three tabs apart, "Implants" fits, its click; each name, line and list of materials in its place
    - all 75 settings: in the server file, defaults matching, each read into its own place and only there
    - the resources (each item named, modelled and drawn; a refined one's picture its original's; the advancements and
      language), and the code's hooks read as text
  - **On a stand-in world, with the real classes (78):**
    - in her: bandwidth from the Lattice Cortex and Spine and a refined Overclock; armour, toughness, health, attack damage and
      speed; night vision (kept up, not a drawback, off with implants off or when she's no longer a Wizard)
    - hits: fire, projectiles, explosions (the new Optics 3 s, a refined original 1 s), a refined Adrenal Stabilizer's seconds
    - in orbit: the Lungs' air, the Legs' footing, a flare's light
    - the quick wheel: listed, cast, each refusal; Neural Scan (32 blocks round, not her, 10 s, 4%, the settings), Zero-G Dash
      (where she looks, sent to her, falls only, 3 s, faster with a Lattice Cortex), Overpulse (even locked, all heat, half as
      strain), the Phase Skin (one heart, 2 s untouchable, 25%, 5 minutes, never the void, the gamerules)
    - surgery: each slot takes its own; "Crystal Clear" for a new one, not an original; "Lattice Body" only when all eight are
      new; the load line
    - the Foundry's Implants page: materials checked and taken, 45 s, out it comes, the button, the settings, Earth
- **Planted bugs:** 166 deliberately planted bugs (each kind, load, number, extra, power, tooltip, material, hook, setting and
  resource broken in turn) were all caught. The first run missed 4; I added checks for them and ran them all again.
- **Older checks:** all 14,279 checks in 45 suites still pass. Three older checks were updated for this round: the part-1
  settings check knows [cyberware], the implant round's checks look at the original eleven, and the custom CR-Unit's checks
  allow a section after [customSuit].
- **Compiling:** everything compiles with no warnings against my stand-ins for Minecraft and NeoForge; all 411 Java files in
  the finished project parse.
- **Found along the way:** the Implants page's line under a refined implant's name ran out of the window; it now just says
  "an original, refined" (the name already says which).

## Things to check in game

1. On the Foundry's Implants page, step through all 23 and hover a name. Make a Refined Cortex Overclock (from an Overclock) and
   an Oracle Jack.
2. Install one of the tier at the Surgery Station: "Crystal Clear". Monocrystal Optics: night vision. Vacuum Lungs in orbit's
   vacuum: the air bar goes four times as slowly. Zero-G Legs in orbit: a zombie's hit doesn't send you flying.
3. Neural Scan in a cave; Zero-G Dash straight up, then fall; Overpulse after overheating.
4. With a Phase Skin, let something kill you: one heart, "Not Today". Again at once: you die.
5. `/gamerule implantPowers false`: the three powers and the save stop.

## Pictures

- `monocrystal_implants.png`: all 23 icons with their tooltips' own lines.
- `foundry_implants.png`: the Foundry's Implants page (an Oracle Jack with its tooltip; a refine waiting while another job runs).

They're my mock-ups, not screenshots. The tooltips' lines come from the real code.
