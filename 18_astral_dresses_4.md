# Date A Live: astral dresses, part 4 (the last)

This round: three demon dresses each for Satan, Beelzebub and Lucifugus. With these, all fourteen spirits have their three
dresses, 42 in all.

They work like the others:

- The picker opens the first time you transform as one of these spirits.
- U opens it again any time.
- Your pick is kept for each spirit.
- All three protect the same.
- Spirits you meet wear the first.

They're inverted spirits like Nahemah, so their picker says "Demon Dress", and so does the message when you pick one.

As before, "like her own" means her colours and the kind of outfit she wears, in shapes of my own, not a copy of the anime's.

## The designs

**Satan**

1. **Satan** (like her own): Metatron's white gown gone dark. A black gown with a high collar edged in dark silver, black
   crystal feathers at the shoulders, long sleeves with flared lace cuffs, a black lace hem. Small black wings, a dark circlet
   with a violet crystal, and a crown of black feathers fanned behind her head.
2. **Black Vanguard:** battle gear for a dark wizard. A black suit lined with red light, gunmetal plates on the chest,
   shoulders, forearms, thighs and shins, two thrusters on her back that glow underneath. A visor of red lines over her eyes
   (you can see her eyes through it) and ear pieces with fins swept back.
3. **Ash Raven:** a charcoal coat with silver buttons, a high collar and a mantle of black feathers over the shoulders, with
   long feathers hanging from it. A tail of feathers behind, black gloves, tall boots, two black feathers swept back from each
   temple.

**Beelzebub**

1. **Beelzebub** (like her own): Rasiel's robe turned. A black habit with teal runes down the front, a pale collar and cuffs
   with ink running down them, a pale hem stained with ink. A black veil over her head and down her back, and a crown of ink:
   five black spires tipped with teal.
2. **Briar Rose:** a dark green gown fading to black, wound with thorny briars. Long black sleeves, red roses at the waist and
   on the shoulders, and a crown of thorns with three roses.
3. **Page Wraith:** a gown of torn pages written in ink, with a black corset laced in parchment. Loose pages hang from her
   sleeves, the hem is torn, and two quills each side are swept back in her hair.

**Lucifugus**

1. **Lucifugus** (like her own): Zafkiel's gothic dress turned. Black and bone-white frills edged in gold, a laced corset, a
   black clock at the throat, white lace gloves, a hem of the hours. A headdress with a black clock, and a crown of clock hands,
   long and short, fanned out behind her head.
2. **Spider Lily:** a black kimono patterned with red spider lilies, a white under-collar crossing at the front, a wide crimson
   obi with a bow behind, long hanging sleeves, white socks and sandals. Two gold hairpins crossed behind her head, and a lily
   at each temple with red beads hanging from it.
3. **Falling Sands:** an hourglass of a gown. Black falling to bronze with gold sand pouring down it, great puffed shoulders, a
   narrow gold waist, a skirt that widens to the hem, long black gloves. An hourglass at her throat and another on her gold
   circlet.

## Install

1. Copy `src/` over your project.
2. Run `gradlew build`.

Nothing new in `build.gradle` or `neoforge.mods.toml`, no new settings, and nothing to delete.

### What's in it

- **Code:** `AstralDresses.java`, which now lists the last three spirits' designs. Nothing else changed: last round already
  made the picker and the message say "Demon Dress" for them.
- **Resources** under `assets/datealive/`: nine new models in `geo/armor/` (`satan_0` to `lucifugus_2`) and their textures in
  `textures/armor/`.

## Pictures

These are my own rough renders, not screenshots, with each dress put on a plain player the way GeckoLib does.

- `astral_dresses_4.png`: the nine new dresses, from the front, and from behind while walking.
- `dress_picker_lucifugus.png`: a mock of the picker for Lucifugus. In the game the panels are dark behind you.

## Testing

- **New checks:** 208 new checks.
  - Every model check from the earlier rounds now covers all 42 dresses: bones, textures, left and right matching, full
    coverage of the body, arms and legs, nothing hidden in the hair, and what rises from the head sweeping back.
  - New: these three come last, every spirit with dress pieces now has her designs, each first design keeps her dress's
    name, and they're demon dresses.
  - The pieces:
    - Satan's crown of feathers stands behind her face, leaning out and back; her wings spread both ways
    - the visor: lines of light you see through; the thrusters glow underneath
    - the raven's long feathers flare out from her shoulders, and her tail is torn into points
    - the veil, the five upright spires tipped with teal, and the ink running down the cuffs
    - the roses (three on the crown, one on each shoulder, one at the waist) and the thorns on the crown
    - the loose pages blow outward, the pages have writing, the hem is torn
    - the crown of clock hands, long and short, fanned behind and leaning back, and the two black clocks
    - the kimono's hanging sleeves, the obi's bow, the crossed hairpins, the lilies with their beads, the crossing collar
    - the skirt widening to the hem, the two hourglasses, the sand thickening as it falls
- **Planted bugs:** 48 deliberately planted bugs were all caught. One of my first tries didn't actually change anything (the
  model file already stored that turn the way I "broke" it); I fixed it and it was caught too.
- **Older checks:** all the earlier suites still pass, 5,169 checks in all.
- **Not run in game:** I couldn't run the game here, so how they look and feel still needs a real build.

## Things to check in game

1. Transform as Satan, Beelzebub or Lucifugus: the picker opens and says "Demon Dress". Try each design, and walk around in F5.
2. Satan's crown and wings, and Lucifugus's crown of clock hands: look around them in F5.
3. The Black Vanguard's visor: your eyes show through it.
