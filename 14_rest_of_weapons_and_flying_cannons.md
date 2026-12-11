# Date A Live: the rest of the weapons, flying cannons, and the dark angels

This round:

- Metatron's cannons fly around you and shoot by themselves. A new wheel ability, "Cannon Auto-Fire", turns that on and off.
- Satan gets dark cannons and Beelzebub a dark book, the way Metatron and Rasiel got theirs. Their held items are gone.
- Raphael's lance is thrust like Michael's Key, and each thrust blows a spiral of wind.
- Camael's halberd unfolds into a cannon for Megiddo.
- The other weapons get 3D models: Camael's and Michael's halberds, Nahemah's sword, Lucifugus's saber, Zafkiel's pistol and
  musket, and Raphael's lance.
- A fix: since last round, Michael's Key wasn't held with both hands in third person.

As before, every model, texture and animation is my own design, not a copy of the anime's.

## 1. Metatron's cannons fly

While "Summon Cannons" is on and no skill is using them:

- **They circle you** about 2 blocks out, weaving between your waist and above your head. A full circle takes about 7 seconds.
- **They shoot by themselves.** Each cannon in turn darts out toward a target, fires as it arrives, holds there a moment, and
  flies back into the circle.
  - A dart goes about half the way to the target: at most 5 blocks, and never closer than 2 blocks to it.
  - One cannon sets off every quarter second, so each fires every 1.5 seconds.
  - The targets haven't changed: hostile mobs within 20 blocks that the cannon can see, and anything attacking you. Never
    you, other players, your pets, or a wild spirit you could still date.
  - Nor has the damage: 3 × power a shot, 10% more once Satan is purified.
- **Their noses point** where they fly, or at what they're shooting.

When you cast Kadour, Artelif or Shemesh, the cannons fire it at once from wherever they are. Then they fly into the arc
behind your shoulders (in a third of a second) and stay there, so your next skills fire from the arc. 2 seconds after your
last skill, they go back to circling.

### Cannon Auto-Fire (a new wheel ability)

- **It's on to start with.** Turn it off and the cannons keep circling, but fire only with your skills.
- **The wheel shows it [ON].** It stays as you set it when you die or leave the world.
- **It works for Satan's dark cannons too.**
- Wild spirits fighting you don't use it.

Metatron's and Satan's wheels have one more slot now, so their abilities after the cannons move along by one. Beelzebub's
has one fewer.

## 2. Satan's dark cannons

- **"Summon Dark Feathers" is now "Summon Dark Cannons"**, a toggle ([ON] in the wheel).
- **What appears:** six cannons like Metatron's, black and crimson with a violet glow. They fire violet beams (dragon's
  breath).
- **How they act:** they circle, dart and shoot the same way, and Auto-Fire works for them too.
- **Cost:** the same as Metatron's: 10 × power to call them (40 at power 4), then 1 × power each second, halved for Shido.
- **Her skills fire from them:** they fire along Despair Ray, and on everything Extirpation strikes. Then they gather behind
  you, like Metatron's.

## 3. Beelzebub's dark book

- **"Summon Dark Tome" is gone.** Instead, her dark book floats open before you like Rasiel's: black and crimson, with a red
  rune circle round your feet.
- **Grimm Tale** opens it, its pages turning.
- **Shadow Spawn** makes it write.

## 4. Raphael's lance

- **The model:** a long silver-and-green lance with a guard, four glowing fins where the head meets the shaft, and a long
  narrowing point with a glowing groove.
- **How you hold it:** like Michael's Key, pointed ahead at the crosshair, and with both hands in third person.
- **The combo** (a little quicker than the Key):
  1. a thrust that twists right,
  2. a second thrust, from a little lower, that twists back,
  3. a deep lunge that spins it half round.
- **The wind:** as each thrust lands, a spiral of wind blows from just ahead of you out to 7 blocks.
  - It hits whatever is within about a block of its line, for 2 × power (half for Shido), and throws it back.
  - It costs nothing.
  - It comes with every thrust, whether or not the lance hits anything.
  - It doesn't hit you, your pets or your team. Other players only if PvP is on.

## 5. Camael's cannon form

- **Megiddo:** the halberd's blade splits into two fins and its head opens into a glowing barrel (in about a third of a
  second). The blast fires as it finishes, where you're looking then. It stays a cannon for a second, then folds back.
- **In your hand:**
  - in first person, the cannon points from your hand at the crosshair;
  - in third person, it lies along your arm.
- **If you switch away from the halberd** before it has unfolded, there's no blast. The Reiryoku is still spent.

## 6. The new models

All are made of ordinary blocks, so they need nothing extra. Each one fits how the mod already moves that weapon:

- **The heavy weapons** sit in your hand where the swings expect them: in third person exactly where Sandalphon does, and in
  first person where a sword's picture does. So the arms and the swings line up.
  - **Camael's halberd:** crimson and gold, with a crescent axe blade with a glowing edge, a back spike and a top spike.
  - **Michael's awoken halberd:** white and gold. Its blade is a key's bit with notched teeth, and it has a ring like a key's bow
    at the socket.
  - **Nahemah's dark sword:** a broad black greatsword with a crimson glow down the middle, a swept guard and a gem.
  - **Lucifugus's saber:** a curved black and crimson saber with a ring guard and a knuckle bow. It swings like Nahemah's sword.
    It's held with both hands in third person, like the others.
- **Zafkiel's pistol and musket:** black and brass flintlocks, each with a clock face on its lock, and the musket has a wooden
  stock. In first person each barrel lies along the line the existing aim and kick were made for. In third person each gun
  lies along your arm.

## 7. A fix: Michael's Key in third person

Last round's Key had its two-handed third-person arms worked out but never switched on. The mod's list of two-handed weapons
didn't include it, so in F5 it was held like an ordinary item. It's in the list now, with the lance and the saber. Last
round's tests checked the arms but not that list. They check the list now.

## Install

1. Copy `src/` over your project. Nothing new in `build.gradle` or `neoforge.mods.toml`.
2. These item models in `models/item/` are replaced with the new 3D ones: `camael_halberd`, `michael_halberd`, `nahemah_sword`,
   `lucifugus_saber`, `zafkiel_pistol`, `zafkiel_musket`, `raphael_lance`. Two are new: `camael_halberd_unfolding` and
   `camael_cannon`.
3. Run `gradlew build`.

### What's removed

- **The items** `satan_feather` and `beelzebub_tome`, and the abilities "Summon Dark Feathers" and "Summon Dark Tome".
  - If someone still has one of them in an old world, it disappears when the world loads.
  - Spirits no longer hold them, inverted ones included.
- **Files you can delete** (in `src/main/resources/assets/datealive/`):
  - `models/item/satan_feather.json` and `models/item/beelzebub_tome.json`, and their textures in `textures/item/`
  - the old flat textures of the seven replaced items (for example `textures/item/camael_halberd.png`), if you have them.
    Nothing uses them now.
  - **Don't delete** `textures/entity/beelzebub_tome.png` or `textures/entity/satan_cannon.png`: those are the new models.

### New files

- **Code:** `RaphaelLance` (the wind), `LanceWind` (its numbers), `CamaelCannon` (unfolding and the delayed blast),
  `CannonForm` (its timing).
- **Resources** under `assets/datealive/`:
  - two models (`geo/entity/`), with their textures and animations: `satan_cannon`, `beelzebub_tome`
  - nine item models (`models/item/`) and 27 item textures (`textures/item/`)
  - `lang/en_us.json`

### Changed files

`Angels`, `AngelEntity`, `AngelModel`, `AngelRenderer`, `MetatronCannons`, `AbilityExecutor`, `AbilityWheelScreen`,
`SpiritAbilities`, `DateALiveMod`, `SpiritEntity`, `SpiritDeathHandler`, `BossCombatManagerGoal`, `SpiritCombatEvents`,
`SpiritWeaponSwingPayload`, `SandalphonClientEvents`, `SpiritWeapons`, `SpiritWeaponStyle`, `SpiritWeaponBody`,
`SpiritWeaponAnimations`.

No new settings.

## Pictures

These are my own rough renders, not screenshots. They place each model the way the mod does and draw it the way the game does.

- `flying_cannons.gif`: the cannons circling and darting out to shoot a mob in turn, then a skill gathering them behind you,
  then circling again.
- `dark_angels.png`: Satan's dark cannons, and Beelzebub's dark book reading and writing.
- `weapon_models.png`: each weapon in first person (with the halberd mid-slash, the cannon form, the guns at the hip and aimed, and
  the lance's thrust), in third person, and as icons.

## Tweaking

- **The flying:** in `Angels.java`:
  - `CIRCLE_RADIUS` and `CIRCLE_SPEED`
  - `DART_OUT`, `DART_HOLD`, `DART_BACK` (ticks), and `DART_SHARE`, `DART_MAX`, `DART_GAP` (how far a dart goes)
  - `FORM_IN`, `FORM_OUT`, `FORM_HOLD` (gathering for a skill)
  - the cannons' range, rate, damage and cost, as before
- **The wind:** in `LanceWind.java`: reach, width, damage, push.
- **The lance's moves:** `LANCE_SWINGS` (first person) and `LANCE_ARMS` (third person) in `SpiritWeaponStyle.java`.
- **The cannon form's timing:** `UNFOLD`, `HOLD`, `FOLD` in `CannonForm.java`.

## Your own models

The item models are ordinary JSON models: open them in Blockbench as "Java Block/Item" models and reshape or repaint. If you
change the length of a weapon, keep its grip where it is (Sandalphon's grip for the heavy weapons), or the swings won't line
up with your hands. The dark cannon needs its `aim` and `muzzle` bones, like Metatron's.

## Testing

- **New checks:** 196 new checks. They cover:
  - the cannons' flight:
    - they circle at the right height and spacing
    - a dart goes part way, fires as it arrives and is back before that cannon's next turn
    - a skill gathers them behind you and lets them go again
    - they never jump, through a dart, a skill and back
    - their noses lead the way they fly
  - the dark forms: their files, timings and the cannon's aim bone
  - the lance:
    - its thrusts go along its length, and twist only after the blow, the same way in third person as in first
    - its body animations
    - where the wind reaches and what it catches
  - Megiddo: the halberd's cannon form and when it fires
  - every new item model: the game can load it, the left hand mirrors the right, it's held where the existing swings and aim
    expect
  - the glue in the mod's files, including the Key fix
- **Planted bugs:** 119 deliberately planted bugs were all caught.
- **Older checks:** all the earlier suites still pass (4,185 checks in all). The round-9 body checks now cover the lance too.
- **Compiling:**
  - The new code was compiled against the GeckoLib jar you sent, and against stand-ins for Minecraft and NeoForge.
  - I couldn't run the game here. How it looks and feels, and the Minecraft method names I used, still need a real build.

## Things to check in game

1. **Metatron:**
   1. Summon Cannons near some zombies at night. They should circle, and dart out in turn to shoot.
   2. Cast Kadour: they fire, gather behind you, and fly back out after a couple of seconds.
   3. Turn Cannon Auto-Fire off: they keep circling but stop shooting. Turn it back on.
2. **Satan:** Summon Dark Cannons, then Despair Ray and Extirpation.
3. **Beelzebub:** Grimm Tale and Shadow Spawn (F5 to see the book before you).
4. **Raphael:** the three thrusts at a few mobs, in first person and F5. The wind should push them back.
5. **Camael:** Megiddo, in first person and F5. The halberd should unfold, fire, and fold back.
6. **The other weapons:** hold each one in first person and F5 and swing or aim it. Check it sits in your hands.
7. **Michael's Key in F5:** both hands on it now.
