# Date A Live: astral dresses, and the cannons gather first

This round:

- Metatron's and Satan's cannons now gather behind you before a skill fires from them.
- Astral dresses: three designs each for Sandalphon, Zafkiel, Camael and Zadkiel, and a picker to choose one. The other
  spirits follow in later rounds.
- A fix: Beelzebub and Lucifugus never got their dress when they transformed.

## 1. The cannons gather first

- **When you cast Kadour, Artelif or Shemesh** with the cannons out (or Despair Ray or Extirpation with Satan's), the cannons
  first fly into the arc behind your shoulders. The skill fires from there as they arrive: a third of a second later at most.
- **Cannons out on a dart** are pulled back in as they gather.
- **If they're gathered already** (you cast a skill in the last 2 seconds), the next one fires at once.
- **Aim:** it's aimed where you look when it fires.
- **Pressing it again** while they're on their way does nothing extra.
- **A skill that's still recharging** says so at once, as before, and the cannons don't move.
- **Without the cannons out**, the skills fire from you as before.

## 2. Astral dresses

Your spirit's dress (the crown, top, bottom and shoes you wear while transformed) is now a 3D outfit, in one of three designs.
All three protect exactly as the dress did before.

### Picking one

- **The first time you transform** as one of these four spirits, the picker opens.
  - It shows your three choices side by side, each one on you, turning to follow your mouse, with its name and a line about it.
  - Click "Wear this". If you close it without picking, you wear the first.
- **Press U** ("Astral Dress" in Controls) any time to open it again, transformed or not. If you're transformed, a new pick
  shows at once, with a chime and a sparkle.
- **Your pick is kept** for each spirit, through death and when you leave the world.
- **Spirits you meet** wear the first design, like her own.
- **The piece names** now give the design, for example "Astral Dress: Throne Guard (Crown)".

### The designs

"Like her own" means her colours and the kind of outfit she wears, in shapes of my own, not a copy of the anime's. The other two
are new.

**Sandalphon**

1. **Adonai Melek** (like her own): violet plate edged in gold over a dark gown, plated shoulders and gauntlets, plates over the
   thighs and a long skirt of pale light. A gold circlet with a jewel and small wings.
2. **Throne Guard:** silver plate under an indigo tabard, a half cape, mail sleeves, greaves with gold knee guards. A circlet
   with feathered silver wings.
3. **Starlit Gown:** a ball gown going from night blue to violet, scattered with gold stars, starry puffed sleeves, long gloves.
   A slim tiara and a star in the hair.

**Zafkiel**

1. **Elohim** (like her own): a crimson laced corset on a black gothic dress, frilled tiers with a crimson hem and white lace,
   puffed sleeves, lace gloves. A headdress with crimson bows, and a small gold clock at the throat.
2. **Clockwork Duelist:** a charcoal tailcoat with brass buttons, burgundy lapels and gear epaulettes, a cream shirt and cravat,
   pinstriped trousers, tall boots. A little top hat with a gear on its band.
3. **Silver Hour:** a white and silver dress with a laced bodice, bell sleeves and a lace collar, a black ribbon with a clock
   buckle, and a band of clock numerals round the hem. A silver crescent in the hair.

**Camael**

1. **Elohim Gibor** (like her own): a white robe wrapped with crimson edges, a black sash, wide sleeves hanging open and burning
   at the ends, a short skirt with a flame hem. Two flame horns.
2. **Ember General:** crimson plates laced with gold, broad shoulder guards, plated skirt, gauntlets and greaves. A gold circlet
   with a flame plume.
3. **Phoenix Dancer:** a gold feathered bodice and a red sash, a skirt with a feathered hem, a train of long feathers behind,
   feather armlets with ribbons. A fan of feathers crowning her head.

**Zadkiel**

1. **El** (like her own): a green hooded coat with rabbit ears, open over a white frilled dress, fluffy white cuffs, a snowflake
   clasp, green boots trimmed with white fur.
2. **Frost Princess:** an ice-blue gown fading to white with snowflakes, a lace overskirt, crystals rising from her shoulders,
   long white gloves. A crystal snowflake tiara.
3. **Winter Walk:** a pale blue cable-knit sweater, a long striped red scarf, a pleated navy skirt, cream leg warmers,
   fur-topped boots, red mittens. Fluffy earmuffs.

### How they work

- **They move with you.** Each one is a GeckoLib armor model. Its parts move with your head, body, arms and legs. This works on
  spirits and in your inventory screen too.
- **Skirts hang from each leg**, so they swing as you walk instead of your legs poking through.
- **They cover you fully**, body, arms and legs, so your skin's own clothes don't show through.
- **Slim-armed skins** (like Alex): the sleeves are made for the wider arm, so they're a pixel wider on the outside. Vanilla
  armor does the same.
- **The other ten spirits** keep the plain look until their turn. For now that looks like diamond armor.

## 3. A fix: Beelzebub's and Lucifugus's dresses

The code that dresses you when you transform, and the code that keeps the dress on, each listed twelve spirits and missed
Beelzebub and Lucifugus. So they got no dress at all. Both now use one list of all fourteen. Those two get the plain look for
now.

## Install

1. Copy `src/` over your project. Nothing new in `build.gradle` or `neoforge.mods.toml`: GeckoLib from before is all this needs.
2. Run `gradlew build`.

- **A new key:** "Astral Dress", U by default. If U is taken in your setup, change it in Controls.
- Nothing is removed, and there are no new settings.

### New files

- **Code:**
  - `AstralDresses`: the designs, their names, your picks, the file names
  - `AstralDressRenderer`: draws them with GeckoLib
  - `AstralDressScreen`: the picker
  - `ChooseDressPayload`, `OpenDressPickerPayload`: the two network messages
- **Resources** under `assets/datealive/`:
  - twelve models, `geo/armor/<spirit>_<0, 1 or 2>.geo.json`
  - their textures, `textures/armor/`
  - `animations/armor/astral_dress.animation.json` (GeckoLib asks for one; the dresses have no animations of their own)
  - `lang/en_us.json` (the key's name)

### Changed files

- **The dresses:** `AstralDressItem` (now a GeckoLib item that carries its design), `TransformPayload`, `SpiritFormEvents`,
  `DateALiveMod` (your saved picks), `KeybindHandler` (the key and the two messages).
- **The cannons:** `Angels`, `AngelEntity`, `MetatronCannons`, `AbilityExecutor`.

## Pictures

These are my own rough renders, not screenshots. They put each dress on a plain player the way GeckoLib does.

- `astral_dresses.png`: all twelve dresses, from the front, and from behind while walking.
- `dress_picker.png`: a mock of the picker. In the game the panels are dark behind you.
- `cannons_gather_first.gif`: the cannons circling and darting out. Then a skill gathers them and fires from the arc, the next
  one fires at once, and then they go back to circling.

## Tweaking

- **The designs' names and lines:** `AstralDresses.java`.
- **How quickly the cannons gather:** `FORM_IN` in `Angels.java`.

## Your own dresses

You can open any `geo/armor/*.geo.json` in Blockbench with the GeckoLib plugin, as an armor model, and reshape or repaint it. Its
texture is 128 × 128. Two rules:

1. **Keep the eight bones** and where they turn from: `armorHead`, `armorBody`, `armorRightArm`, `armorLeftArm`,
   `armorRightLeg`, `armorLeftLeg`, `armorRightBoot`, `armorLeftBoot`.
2. **Put each part on the right bone:**
   - the crown shows `armorHead`
   - the top shows `armorBody` and the arms
   - the bottom shows the legs (and the skirt, which hangs from them)
   - the shoes show the boots

## Testing

- **New checks:** 331 new checks. They cover:
  - **The cannons:**
    - which skills wait for them
    - that a skill fires on the tick they arrive
    - that a dart is pulled in without a jump
    - the wiring
  - **Your picks:** they're kept per spirit, and bad entries are ignored.
  - **The designs:** their names, and that the first keeps her dress's name.
  - **Every model:**
    - its eight bones are where GeckoLib moves them, and every piece is on its own part of the body
    - its faces are inside its texture, and the texture is the right size and painted
    - left and right match
    - it covers the body, arms and legs completely
    - anything on the head sits outside the hair
  - **The wiring:** transforming, keeping the dress on, the picker, the key, the messages, and the Beelzebub and Lucifugus fix.
- **Planted bugs:** 70 deliberately planted bugs were all caught. The first run missed three. One was a planted bug placed
  wrongly. The other two showed real gaps in my checks, which are now fixed.
- **Older checks:** all the earlier suites still pass, 4,516 checks in all.
- **Compiling:**
  - The new code was compiled against the GeckoLib jar you sent, and against stand-ins for Minecraft and NeoForge.
  - `TransformPayload` and `SpiritFormEvents` are too tied to the game to compile here, so I checked them by reading.
  - I couldn't run the game here, so how it looks and feels still needs a real build.

## Things to check in game

1. **Transform** as Sandalphon, Zafkiel, Camael or Zadkiel: the picker opens. Try each design, then press F5 and walk around.
2. **Press U** to change it. Transformed, it changes at once.
3. **In F5:** run, sneak, swing a weapon, and look up and down. The crown should follow your head.
4. **Your inventory:** the dress shows on your model there too, and the pieces are named for the design.
5. **Meet one of those spirits:** she wears her first dress.
6. **Beelzebub or Lucifugus:** transform. You now get the (plain) dress.
7. **Metatron:**
   1. With the cannons out, cast Kadour. They gather, then it fires.
   2. Cast again within 2 seconds. It fires at once.
8. **With a friend:** if a friend can join, check that they see your dress.
