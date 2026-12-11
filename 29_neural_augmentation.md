# Date A Live: DEM Neural Augmentation (the Wizard Path)

Licensed Wizards can now have **DEM bio-implants** put in their bodies, Cyberware-style: **eleven implants** for **eight body
slots** (brain, eyes, heart, lungs, spine, arms, legs, skin), crafted from DEM parts and installed at a **Neural Surgery Station**.
They raise your CR-Unit's **bandwidth cap**, slow **Neural Strain**, and add attack damage, speed, armor and more. Each one also
has a **drawback**, and each has a **load**: go past your **tolerance** and strain builds faster and creeps up on its own.

**Neural Strain** is new. It's a meter that builds while you use your CR-Unit: the heat from flying, your Territory and Realizer
weapons, and each technique. It drains when you rest and clears when you sleep. As it climbs you get migraines, then blurred vision
and slowness, then weakness; at 100% you **black out** for a few seconds, then come to at 75% with your implants rebooting.

Five gamerules and a new `[implants]` section of the server settings (67 settings) change all of it.

## How it goes

1. **Get a Realizer License** (the Wizard Path, as before). Only a licensed Wizard's body takes implants.
2. **Craft a Neural Surgery Station** and give it power (FE, by cable). Craft some implants.
3. **Open the station.** Its window shows a body with eight slots. Put each implant in its slot. Your own implants show faded in
   their slots; **click one** to mark it to come out (a red X; click again to unmark).
4. **Operate:** 5 seconds of surgery (stay within 4 blocks). Each change costs 10,000 FE and a heart, never leaving you below one.
   Each implant put in adds 10% strain. What comes out, or what you swapped out, comes back in its slot.
5. Your strain shows in the **Wizard HUD**, coloured by stage. Rest to drain it, sleep to clear it.

## The implants

Every implant counts its **load** toward your tolerance. A drawback is marked with a minus.

| Implant | Slot | Load | Does | Drawback |
|---|---|---|---|---|
| **Cortex Overclock** | Brain | 4 | +3 Realizer bandwidth; techniques recharge 15% faster | − techniques strain you 50% more |
| **Synaptic Dampener** | Brain | 3 | strain builds 30% slower | − 10% attack speed |
| **Direct-Link Optics** | Eyes | 3 | +15% Realizer weapon damage; +50% Reiryoku Scanner range | − explosions blind you for 3 s |
| **Adrenal Stabilizer** | Heart | 3 | strain builds 15% slower; a hit that leaves you under 30% health: Speed II and Resistance for 6 s (once a minute) | − one heart less |
| **Reinforced Lungs** | Lungs | 2 | flight makes 15% less heat; more air underwater | − strain drains 20% slower |
| **Direct Spinal Interface** | Spine | 4 | +2 Realizer bandwidth; loadout changes need no recalibrating | − blackouts last 50% longer |
| **Neural Shunt** | Spine | 3 | strain drains 50% faster | − 1 Realizer bandwidth |
| **Myomer Arm Fibers** | Arms | 3 | +20% attack damage, +10% attack speed | − each melee hit adds 0.5% strain |
| **Realizer Grip** | Arms | 2 | Realizer weapons heat 20% slower | − 10% attack speed |
| **Kinetic Legs** | Legs | 3 | +15% speed; 6 more blocks of safe falling | − 10% flight speed |
| **Subdermal Weave** | Skin | 2 | +4 armor, +2 toughness | − 5% speed |

**Tolerance** is 8, plus one for every 10 Wizard levels (13 at level 50). A full body loads 21 to 24, so you have to choose.
Each point past your tolerance makes strain build 15% faster and adds 0.1% strain a second. The station's window and `/implants`
show your load (red when you're over).

The bandwidth bonus counts only with a CR-Unit on. Implants are **kept when you die**; strain is cleared.

## Neural Strain

| What | Strain |
|---|---|
| Heat your suit or weapons take | 0.03% a point (flying with Flight Thrusters I: about 0.45% a second; a rifle shot: 0.42%) |
| A technique | 3% (4.5% with a Cortex Overclock) |
| A melee hit with Myomer Arm Fibers | 0.5% |
| Each implant put in | 10% |
| Each point of load past your tolerance | 0.1% a second, and everything else 15% more |

Your buildup (Dampener, Adrenal Stabilizer, overload) scales all of it, never below 10% of normal. It **drains 1% a second** once
8 seconds pass without new strain, and **sleeping clears it**. Creative players and non-Wizards never strain.

| Strain | What happens |
|---|---|
| 40% | **migraines:** nausea every 30 seconds |
| 60% | **blurred vision:** slowness, darkness now and then, a violet vignette at the screen's edges |
| 80% | **neural overload:** weakness and mining fatigue too; the vignette closes in |
| 100% | **blackout** for 6 s: you can't see or move, your suit's modules are off, you fall slowly. You come to at 75%, and your implants stay offline for 20 s. "Too Much Signal" |

## Settings

**Gamerules** (per world, all on by default):

| Gamerule | Off |
|---|---|
| `neuralImplants` | implants do nothing, and the station won't operate |
| `neuralStrain` | no strain at all (and any there is goes) |
| `strainDebuffs` | strain has no effects (the blackout still comes) |
| `strainBlackouts` | no blackouts: strain stops just short of 100% |
| `implantDrawbacks` | implants only help |

**Config** (`config/datealive-server.toml`, or a world's `serverconfig/datealive-server.toml`). Each setting has its comment in
the file.

| Section | Settings (defaults) |
|---|---|
| `[implants.station]` | `enabled` true, `wizardsOnly` true, `capacity` 100000, `maxInput` 2000, `fePerImplant` 10000, `surgerySeconds` 5, `surgeryDamage` 2 (half-hearts a change), `surgeryStrain` 10 (percent an implant), `reach` 4 |
| `[implants.strain]` | `perHeat` 3, `perTechnique` 300, `perMeleeHit` 50 (all hundredths of a percent), `restDelaySeconds` 8, `drainPerSecond` 100, `sleepClears` true, `headachePercent` 40, `blurPercent` 60, `heavyPercent` 80, `blackoutSeconds` 6, `blackoutAfterPercent` 75, `implantsOffSeconds` 20, `resetOnDeath` true |
| `[implants.tolerance]` | `base` 8, `levelsPerPoint` 10, `overloadGainPercent` 15, `overloadStrainPerSecond` 10 |
| `[implants.list]` | every implant's load and every number in the table above (41), for example `cortexLoad` 4, `cortexBandwidth` 3, `cortexStrainPercent` 50, `weaveArmor` 4 |

NeoForge sends this file to each player who joins, so tooltips and the station's window show the server's numbers. It holds no keys.

**Command:** `/implants` shows your strain, load and implants. Operators: `/implants <player>` with `strain <0-100>`,
`install <implant>`, `remove <slot|all>` (the implant isn't given back) and `clear` (strain and blackout).

### Recipes (crafting table)

| Item | Recipe |
|---|---|
| **Neural Surgery Station** | 3 cyan wool over 2 steel ingots and a Realizer Circuit, over 2 steel ingots and an iron block |
| **Each implant** | a Realizer Circuit between 2 Nibelcol Fragments, with one part above and one below (below) |

| Implant | Above | Below |
|---|---|---|
| Cortex Overclock | Adeptus Insignia | gold ingot |
| Synaptic Dampener | lapis lazuli | prismarine crystals |
| Direct-Link Optics | eye of ender | glass |
| Adrenal Stabilizer | blaze powder | glistering melon slice |
| Reinforced Lungs | phantom membrane | iron bars |
| Direct Spinal Interface | Adeptus Insignia | bone |
| Neural Shunt | amethyst shard | copper ingot |
| Myomer Arm Fibers | slime ball | steel ingot |
| Realizer Grip | Bandersnatch Plating | steel ingot |
| Kinetic Legs | piston | steel ingot |
| Subdermal Weave | Bandersnatch Plating | leather |

The DEM parts come from fighting DEM (docs/27). The station needs an iron pickaxe.

## Install

1. Copy `src/` over your project (the Java files and the resources).
2. Run `gradlew build`, then start the game once: `config/datealive-server.toml` gets the new `[implants]` section.

There's nothing to delete. The language file and the two block tags are replaced with versions that have the new lines.

- **Every Wizard now has strain,** with or without implants, because it comes from using the CR-Unit. The defaults are gentle (a
  long fight takes you to the first stage or two; resting brings it down), but it changes how existing Wizards play. To leave
  Wizards as they were and keep only the implants, set `/gamerule neuralStrain false`.
- The HUD's strain row shows once there's any strain or you have an implant.

### What's in it

- **New code (5 files):**
  - `Implants`: plain Java, testable on its own (the body, the implants, tolerance and overload, strain and its stages, surgery
    plans, the station's layout, the tooltips)
  - `NeuralService` (strain, the blackout, the stage effects, implant attributes, hits, death, surgery, `/implants`),
    `SurgeryStationBlockEntity`, `ImplantItem`, `NeuralHud` (the vignette and blackout; client)
- **Changed code (10 files):**
  - `DateALiveMod`: the gamerules, the station and its block entity, the implants, four player attachments, the HUD layer
  - `DateALiveConfig` (the `[implants]` section), `ConfigSplit` (it goes in the server file), `ModAdvancements`
  - `WizardSuit`: bandwidth, heat to strain (suit, flight, weapons), the Grip, the Optics, the Lungs, the Legs, instant recalibration
  - `WizardTechniques`: strain, the Cortex's faster recharge, none in a blackout
  - `WizardHud` (the strain row), `PowerBlockEntity`, `PowerScreen` (the station's window), `PowerCapabilities` (cables reach it)
- **Resources (50 files):**
  - the station's block states (four ways, lit while it operates), two models, item model, loot, and five textures
  - eleven implant item models and textures; twelve crafting-table recipes; the pickaxe and iron-tool tags
  - three advancements: "Augmented" (your first implant), "Full Conversion" (all eight slots) and "Too Much Signal" (a blackout)
  - the language file, with 28 new lines (the gamerules' names and descriptions among them)

## Pictures

These are my mocks, not screenshots.

- `surgery_station.png`: the station's window while staging and while operating (its text and numbers from the real code), its
  block, and three implant tooltips.
- `neural_strain.png`: the screen at 18%, 65%, 92% and in a blackout: the HUD's strain row and the vignette.
- `round26_textures.png`: the new textures.

## Testing

- **New checks: 238**
  - **The rules (142):**
    - the body and the implants written and read back; load and tolerance
    - what each implant does and costs; drawbacks off; offline; overload; the floors and caps
    - strain from heat, techniques and anything else; resting; the stages; the blackout's length; waking; the vignette
    - surgery plans (in, out, swaps, marks, what she already has), their cost, every refusal, damage that never kills
    - the station's window: slots, figure and panel apart; every line and status fitting; the tooltips
    - all 67 settings: in the server file, defaults matching, each read into its own place and only there
    - every resource, and the code's registrations and hooks
  - **On a stand-in world, with the real classes (96):**
    - surgery: staging, operating, the time, the cost (FE, a heart, strain), swaps, taking out, marks, someone else's marks, full
      conversion, a patient at 1.5 hearts; every refusal; walking away; the implant taken out mid-surgery
    - strain from suit heat, techniques (with and without the Cortex's drawback), the Dampener, melee hits, non-Wizards and
      creative; resting, the Shunt, sleep, overload, levelling up
    - the stages and their effects; the blackout (its effects, the suit, the implants going dark, coming to, the reboot, the Spinal
      Interface); every gamerule
    - each implant in the game: attributes, the adrenaline (and its cooldown), the Optics' blindness, bandwidth with a suit on,
      instant recalibration, the Realizer Grip on a real shot
    - death, the command, the HUD rows
- **Planted bugs:** 123 deliberately planted bugs (each rule, cost, stage, gamerule, setting and hook broken in turn) were all caught. The first run missed 4 and one patch didn't apply; I added checks for those and ran them again.
- **Older checks:** all 12,797 checks in 35 suites still pass. A few now know the new section and hooks (a round-21 text
  check on the suit, the settings-file check, the window list).
- **Compiling:** everything compiles with no warnings against my stand-ins for Minecraft and NeoForge, and all 387 Java
  files in the finished project parse.
- **Problems the tests turned up, all fixed:**
  - a status and a refusal message were too long for their space
  - the strain vignette and blackout were drawn over the Wizard HUD, hiding its BLACKOUT row; they're drawn under it now
- **Not run in game:** it still needs a real build.

## Things to check in game

1. Craft a station, power it, put a Cortex Overclock in the brain slot, Operate: 5 seconds, a heart, 10% strain, "Augmented".
2. Click your implant in its slot: a red X. Operate: it comes back out in the slot.
3. With a Cortex Overclock and Spinal Interface, your bandwidth is 5 higher (the loadout screen's limit).
4. Fly, fire and cast: the HUD's strain climbs. Stop: it drains after 8 seconds. Sleep: gone.
5. `/implants <you> strain 65`: slowness and the violet vignette. `strain 100`: a blackout; you fall slowly; you come to at 75%.
6. Install more than your tolerance: the window's load turns red and strain creeps up.
7. Each gamerule off: it does what it says.
8. Each GUI scale: the station's window and the HUD row fit.
