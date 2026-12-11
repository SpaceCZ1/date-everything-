# Date A Live: astral dresses, part 3

This round: three dresses each for Rasiel, Michael and Nahemah. That makes eleven spirits with their dresses made. Satan,
Beelzebub and Lucifugus come next.

They work like the others:

- The picker opens the first time you transform as one of these spirits.
- U opens it again any time.
- Your pick is kept for each spirit.
- All three protect the same.
- Spirits you meet wear the first.

As before, "like her own" means her colours and the kind of outfit she wears, in shapes of my own, not a copy of the anime's.

## Demon dresses

Nahemah is an inverted spirit, and her dress pieces are already called "Demon Dress". So the picker now says "Nahemah's Demon
Dress", and the message when you pick one says "Demon Dress: ...". Satan, Beelzebub and Lucifugus will get the same next round.
Every other spirit still says "Astral Dress".

## The designs

**Rasiel**

1. **YHVH** (like her own): a navy robe with a wide white collar and a gold clasp, long sleeves with white cuffs, a long
   skirt with a band of runes, a navy hood lined in white.
2. **Ink Scholar:** a dark green scholar's gown over a white blouse with a red ribbon tie, a pleated charcoal skirt, knee
   socks and loafers. Round glasses (you can see her eyes through them) and a graduate's cap with a gold tassel.
3. **Starchart Seer:** a midnight robe charted with stars, wide sleeves edged in silver, a silver astrolabe at her throat. A
   silver circlet, and a ring tilted about her head like a planet's.

**Michael**

1. **El Shaddai** (like her own): a white robe starred with gold, long trailing sleeves hemmed in gold, a gold sash with a
   keyhole buckle, a starry hem. Two golden keys pinned in her hair.
2. **Keybearer Knight:** a navy coat closed with key-shaped buckles, a brass chain across the chest, brass shoulder plates and
   gauntlets, navy trousers and brass greaves. A brass circlet with a keyhole jewel.
3. **Zodiac Empress:** a violet-black gown worked with golden zodiac wheels, a radiant collar of gold rays behind her neck,
   gold armlets and long violet gloves, a star tiara.

**Nahemah**

1. **Nahemah** (like her own): black plate split by glowing violet seams, spiked shoulders, gauntlets and greaves, a skirt of
   shadow with a torn hem. A dark circlet with two horns sweeping back.
2. **Shadow Queen:** a black gown laced with crimson, a high collar of spikes behind her neck, a long black cape edged in
   crimson, a dark crown.
3. **Night Reaver:** a long black coat, hood up, violet light along its seams, a torn hem.

## A fix to Zadkiel's first dress

Each face of a piece has its own picture, and the pictures for the right and left faces were swapped: what should face out
faced in. On almost every dress both sides look the same, so nothing showed. On Zadkiel's **El** it did: the white lining of
her hood and the white frill inside her coat were on the outside. That's fixed, and only that one model changed (its texture
didn't). A new check makes sure hoods show their colour outside and their lining inside.

## Install

1. Copy `src/` over your project.
2. Run `gradlew build`.

Nothing new in `build.gradle` or `neoforge.mods.toml`, no new settings, and nothing to delete.

### What's in it

- **Code:**
  - `AstralDresses.java`: the three new spirits' designs, and which spirits have demon dresses.
  - `AstralDressScreen.java`: the picker's title says "Demon Dress" for them.
  - `ChooseDressPayload.java`: so does the message when you pick one.
- **Resources** under `assets/datealive/`:
  - nine new models in `geo/armor/` (`rasiel_0` to `nahemah_2`) and their textures in `textures/armor/`
  - `geo/armor/zadkiel_0.geo.json`, with the fix

## Pictures

These are my own rough renders, not screenshots, with each dress put on a plain player the way GeckoLib does.

- `astral_dresses_3.png`: the nine new dresses, from the front, and from behind while walking.
- `dress_picker_nahemah.png`: a mock of the picker for Nahemah. In the game the panels are dark behind you.

## Testing

- **New checks:** 192 new checks.
  - Every model check from the last two rounds now covers all 33 dresses: bones, textures, left and right matching, full
    coverage of the body, arms and legs, nothing hidden in the hair, and what rises from the head sweeping back.
  - New: these three come next, each first design keeps her dress's name, and all 33 names are different.
  - "Demon Dress" for exactly the inverted spirits, in the picker and in the message.
  - The pieces:
    - the hoods: their colour outside, their lining inside (Rasiel's, the reaver's, and Zadkiel's El)
    - El's coat: green outside, the white frill inside
    - the glasses: in front of her eyes, see-through lenses, a bridge
    - the cap: a flat board and a tassel
    - the seer's ring: around her head, tilted
    - the radiant collars: rays fanned out behind the neck, clear of the head
    - Michael's two keys, Nahemah's spikes and horns, and her glowing seams
    - the torn hems: torn into uneven points
- **Planted bugs:** 37 deliberately planted bugs were all caught. Two of the first tries didn't compile because I had put them
  in the wrong place in the file; I fixed those and they were caught too.
- **Older checks:** all the earlier suites still pass, 4,961 checks in all.
- **Not run in game:** I couldn't run the game here, so how they look and feel still needs a real build.

## Things to check in game

1. Transform as Rasiel, Michael or Nahemah: the picker opens. Nahemah's says "Demon Dress". Try each design, and walk around in
   F5.
2. The scholar's glasses: your eyes show through them. The seer's ring and the empress's collar: look around them in F5.
3. Zadkiel's El: the hood is green outside and white inside, and the coat is green outside.
