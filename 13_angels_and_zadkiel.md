# Date A Live: the angels in the skills, riding Zadkiel, and Michael's Key

This round gives five Angels a body of their own. Every model, texture and animation is my own design, not a copy of the
anime's. You can swap in your own later, see "Your own models" below.

- Yoshino's puppet grows into a giant frost rabbit you ride.
- Gabriel's organ, Haniel's broom and Rasiel's book appear when their skills are used, instead of being held.
- Metatron gets floating cannons.
- Michael's Key gets a 3D model and a thrust that turns like a key in a lock.

## 1. Zadkiel: the frost rabbit you ride

- **Summon it:** use "Summon Yoshinon" as before, then right-click with the puppet. Zadkiel appears and you're on its back.
- **Steer it** like a horse. Hold jump for a big hop: the jump bar fills, and a full bar clears a few blocks.
- **Left-click: a claw swipe** across about 4 blocks ahead of it. What it hits is frozen (the game's freezing) and slowed.
- **Right-click: a cone of frost breath** where you look, 8 blocks long, for one second. It freezes and hurts what it touches.
  Water it blows over turns to ice, and fire goes out.
- **Water freezes under its feet**, so it can walk across lakes.
- **It costs Reiryoku.** Halved for Shido.

  | Action | Cost | At power 4 |
  |---|---|---|
  | Calling it | 15 × power | 60 |
  | Each second you ride | 1 × power | 4 |
  | A swipe | 2 × power | 8 |
  | A breath | 8 × power | 32 |

- **It vanishes when:**
  - you get off (sneak),
  - your Reiryoku runs out,
  - you stop being a spirit,
  - or it's beaten (it has 120 health).
- **It can't be hurt by** falling, freezing or you.
- **The puppet in your hand** is a 3D frost-rabbit hand puppet.

## 2. Gabriel's organ

Her mic is gone. Her organ appears in her songs instead:

- **March, Requiem or Fantasia:** an arc of nine silver pipes rises behind you. The pipes pulse while the song plays and
  sink away when it stops.
- **Rondo, Solo or Symphony:** the organ blasts. The pipes surge and a ring of sound bursts out. If no song is playing, the
  organ appears just for the blast.

## 3. Haniel's broom

Her broom is no longer a weapon. It floats at your right when her skills use it:

- **Fairy Tale:** it sweeps.
- **Kaleidoscope or Thousand-Pen:** the round mirror at its head spins and flashes as you copy or change.
- **Mirror Shield on:** the mirror leaves the broom and floats before your chest, grown into a turning shield. It flashes
  each time you dodge a hit.

## 4. Rasiel's book

Her book is no longer a weapon either. It floats open before you at chest height, with a rune circle round your feet:

- **Omniscience:** its pages turn.
- **Manifest or Future Scribe:** it writes, glowing.
- **Future Entry on:** it stays open, and writes each time you dodge a hit.

The book faces where you look. In first person you only see it while it writes, so it doesn't block your view. In F5 you
always see it.

## 5. Metatron's cannons

"Summon Feathers" is now **"Summon Cannons"**, a toggle. The wheel shows it as [ON].

- **What appears:** six feather-shaped cannons of white crystal and gold, floating in an arc behind your shoulders.
- **They fire by themselves** at hostile mobs within 20 blocks that they can see, and at anything attacking you. They never
  shoot you, other players, your pets, or a wild spirit you could still date.
  - They take turns, so one shot every quarter second.
  - Each one turns to aim, kicks back, and a beam of light hits.
  - Each shot does 3 × power damage. Once Satan is purified they hit 10% harder (this bonus used to be on the feathers).
- **Her skills fire from them** while they're out:
  - Kadour's beams come from the cannons.
  - All of them fire along Artelif.
  - They fire on each place Shemesh strikes.
- **Cost:** 10 × power to call them (40 at power 4), then 1 × power each second, halved for Shido.
- **They fade when** you run out or stop being a spirit. Use "Summon Cannons" again to send them away.

## 6. Michael's Key

- **The model:** a long golden key staff, about as long as Sandalphon. It has a diamond bow ring with a star gem, a grip, a
  shaft with glowing bands, and the key's teeth near the tip.
- **How you hold it:** pointed ahead like a lance, from your hand toward the crosshair.
- **Each attack:**
  1. It's drawn back.
  2. It's thrust straight out (the blow lands here).
  3. It turns like a key in a lock, about its own length, so the tip stays put.
- **The combo:** a thrust that turns right, one that turns left, then a deeper lunge with a half turn.
- **In third person:** your right hand is on the grip and your left on the bow. You lunge onto your left foot with the
  thrust, and your arm turns the key.
- **On a hit:** a golden keyhole flashes on what it hits, facing you. It turns open with a click and fades.

## 7. A fix: Halvanhelev always faced south

GeckoLib draws an entity that isn't a mob as if it faced south. So the throne and the giant sword were drawn facing south
whichever way you cast it, even though the blow and the trench went where you faced. Now they're drawn facing the way you
cast it. Last round's tests worked the turn out themselves and missed that GeckoLib leaves it out. They now check the code
that does it.

## Install

1. Copy `src/` over your project. Nothing new in `build.gradle` or `neoforge.mods.toml`; GeckoLib from last round is all
   this needs.
2. `michael_key.json` and `yoshinon_puppet.json` in `models/item/` are replaced with the new 3D models.
3. Run `gradlew build`.

### What's removed

- **The four items** `gabriel_mic`, `haniel_broom`, `metatron_feather` and `rasiel_book`, and the abilities "Summon Mic",
  "Summon Broom" and "Summon Book".
  - If someone still has one of these items in an old world, it disappears when the world loads.
  - Wild spirits of those four no longer hold a weapon.
- **Files you can delete** (in `src/main/resources/assets/datealive/`):
  - `models/item/gabriel_mic.json`, `haniel_broom.json`, `metatron_feather.json`, `rasiel_book.json`
  - their textures in `textures/item/`
  - **Don't delete** `textures/entity/haniel_broom.png` or `textures/entity/rasiel_book.png`: those are the new models.

### New files

- **The rabbit:** `ZadkielEntity`, `ZadkielRide` (its numbers), `ZadkielRenderer`, `ZadkielPuppetItem`,
  `ZadkielActionPayload`, `ZadkielClient`.
- **The angels:** `Angels` (where each floats and what it plays), `AngelEntity`, `AngelModel`, `AngelRenderer`,
  `MetatronCannons`.
- **Resources** under `assets/datealive/`:
  - six models (`geo/entity/`): zadkiel, gabriel_organ, haniel_broom, rasiel_book, metatron_cannon, michael_keyhole
  - their textures (`textures/entity/`) and animations (`animations/entity/`)
  - seven item textures (`textures/item/michael_key_*`, `zadkiel_puppet_*`)
  - `lang/en_us.json`

### Changed files

`DateALiveMod`, `KeybindHandler`, `SpiritAbilities`, `AbilityExecutor`, `AbilityWheelScreen`, `SpiritEntity`,
`SpiritCombatEvents`, `SpiritFormEvents`, `HanielMagicSystem`, `SpiritWeapons`, `SpiritWeaponStyle`, `SpiritWeaponBody`,
`SpiritWeaponAnimations`, `SpiritWeaponThirdPerson`, `HalvanhelevRenderer`.

No new settings.

## Pictures

These are my own rough renders, not screenshots. They place each model the way the mod does and draw it the way GeckoLib
does.

- `zadkiel_ride.gif`: the rabbit appearing, the ride, a hop, the claw, the frost breath, vanishing.
- `angels_in_skills.png`: the organ, the broom, the book, the cannons and the keyhole, in their skills.
- `cannons_fire.gif`: the cannons tracking a mob and firing in turn.
- `michael_key.png`: the Key in first person (held, drawn back, thrust, turned, the lunge), in third person, and the icons.

## Tweaking

- **The rabbit:** everything is in `ZadkielRide.java`: costs, damage, reach, the breath's cone, the jump.
- **Where the angels float, and the cannons' numbers:** in `Angels.java`. The cannons' numbers are range, rate, damage and
  cost.
- **The Key's moves:** `KEY_REST`, `KEY_SWINGS` (first person) and `KEY_HOLD`, `KEY_ARMS` (third person) in
  `SpiritWeaponStyle.java`, and `KEY_STANCE` in `SpiritWeaponBody.java`.

## Your own models

You can open any `.geo.json` and its texture in Blockbench (GeckoLib's plugin) and repaint or reshape it. Keep the bone
names, because the animations and the code use them: `aim` on the cannon, `head` and `jaw` on the rabbit, `mirror` on the
broom. The item models are ordinary JSON models.

## Testing

- **New checks:** 226 new checks. They cover:
  - every angel's files: its animations exist, are as long as the code thinks, and loop where they should
  - where each angel floats
  - which animation plays when
  - that a cannon's muzzle points exactly where it aims, whichever way it faces
  - that the cannons take turns
  - the rabbit's claw, breath cone, jump, costs and seat
  - the Key's aim at the crosshair: it's thrust along its length and turns only after the blow, without moving its tip; it
    turns about its own length in third person too
  - that every spirit's every ability still does something
  - the glue in the mod's files
- **Planted bugs:** 83 deliberately planted bugs were all caught.
- **Older checks:** all the earlier suites still pass. The round-9 body checks now cover the Key too.
- **Compiling:**
  - The new code was compiled against the GeckoLib jar you sent, and against stand-ins for Minecraft and NeoForge.
  - I couldn't run the game here. How it looks and feels, and the Minecraft method names I used, still need a real build.

## Things to check in game

1. **Zadkiel:**
   1. Summon the puppet, right-click, and ride.
   2. Hold jump and hop.
   3. Left-click a mob, then right-click over water and at mobs.
   4. Sneak to get off: it should vanish.
2. **Gabriel:** start March (the organ rises behind you, F5), cast Rondo (it blasts), stop the song.
3. **Haniel:** Fairy Tale, Kaleidoscope, and Mirror Shield on (F5 to see the mirror before you).
4. **Rasiel:** Omniscience, Manifest, and Future Entry on (F5).
5. **Metatron:**
   1. Summon Cannons near some zombies at night.
   2. Cast Kadour and Artelif with the cannons out.
   3. Use Summon Cannons again to send them away.
6. **Michael's Key:** first person and F5, the three attacks, the keyhole on a mob.
7. **Halvanhelev:** cast it facing north, then east. The throne should rise behind you both times.
8. **With a friend:** if a friend can join, check that they see the rabbit, the angels and the keyhole.
