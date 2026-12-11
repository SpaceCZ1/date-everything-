# Date A Live: astral dresses, part 2

This round: three astral dresses each for Raphael, Gabriel, Haniel and Metatron. That makes eight spirits with their dresses
made. Rasiel, Michael, Nahemah, Satan, Beelzebub and Lucifugus are still to come.

They work exactly like last round's:

- The picker opens the first time you transform as one of these spirits.
- U opens it again any time.
- Your pick is kept for each spirit.
- All three protect the same.
- Spirits you meet wear the first.

As before, "like her own" means her colours and the kind of outfit she wears, in shapes of my own, not a copy of the anime's.

## The designs

**Raphael**

1. **Eloah** (like her own): deep purple bound with crossing straps and silver buckles, a short cape that the wind lifts, orange
   cuffs and hem, belted boots. A silver band with teal wind fins sweeping back from her temples.
2. **Sky Courier:** a brown flight jacket with a fur collar and a brass zip, a long white scarf streaming behind her, olive
   trousers with a thigh pocket, laced boots. Flying goggles pushed up on her forehead.
3. **Gale Dancer:** a white and teal dress with waves at the hem and a silver sash, long ribbons blown out from her wrists and
   streaming from her waist. A silver circlet with feathered plumes.

**Gabriel**

1. **Shaddai El Chai** (like her own): a lavender and white idol's gown edged in gold, a big bow at the chest, striped puffed
   sleeves and long gloves, frilled tiers. A gold tiara with a pink jewel, and a music-note hairpin.
2. **Encore Rocker:** a black leather jacket over a red top, with silver studs along its edges and cuffs. A red tartan skirt,
   dark leggings and buckled boots. A red headband with a gold star.
3. **Opera Diva:** a wine-red gown worked with gold and a laced bodice, a cream ruff at the neck, gold puffed shoulders and
   cream gloves. A narrow skirt that flares out at the hem. A little hat with a gold feather.

**Haniel**

1. **YHVH Tzabaoth** (like her own): a witch's outfit. A tall green hat with an orange band, its tip bent back. A teal cape, a
   green dress with orange trim and a frilled cream collar, striped stockings, boots with pointed toes.
2. **Mirror Masquerade:** a harlequin dress of purple and teal diamonds, a silver ruff and ruffled cuffs. A silver half mask (you
   can see her eyes through it) and a purple plume.
3. **Forest Sprite:** a dress of layered leaves with a leafy hem, vine sleeves, little leaf wings on her back, bark boots. A
   crown of flowers.

**Metatron**

1. **Ehyeh** (like her own): a white and silver gown with a high collar, pale crystal feathers at the shoulders, long sleeves
   with flared cuffs, a lace hem. A sheer veil from her head down her back, and a slim circlet with a crystal.
2. **Seraph Armor:** white plate edged in gold, broad shoulders, a plated skirt. Wings of white and gold feathers spread from
   her back, and a gold halo floats above her head.
3. **Sky Cadet:** a navy uniform with silver buttons and a white collar, a red tie, a short cape, a pleated skirt, white
   stockings and black boots. A navy beret with a silver badge.

## A small fix to last round's dresses

On four of them, a few pieces that should sweep up and back leaned a little forward instead:

- the wings on the Throne Guard's circlet
- Elohim Gibor's flame horns
- the Ember General's flame plume
- the Phoenix Dancer's crest

I had a turn the wrong way round for pieces that point up rather than hang down. They sweep back now, and a new check makes sure
nothing that rises from the head leans over the face, on every dress.

## Install

1. Copy `src/` over your project.
2. Run `gradlew build`.

Nothing new in `build.gradle` or `neoforge.mods.toml`, no new settings, and nothing to delete.

### What's in it

- **Code:** `AstralDresses.java`, which now lists the four new spirits' designs. No other code changed: the picker, the
  saving and the drawing from last round handle them.
- **Resources** under `assets/datealive/`:
  - twelve new models in `geo/armor/` (`raphael_0` to `metatron_2`) and their textures in `textures/armor/`
  - four of last round's models, with the fix: `sandalphon_1`, `camael_0`, `camael_1`, `camael_2` (their textures didn't change)

## Pictures

These are my own rough renders, not screenshots, with each dress put on a plain player the way GeckoLib does.

- `astral_dresses_2.png`: the twelve new dresses, from the front, and from behind while walking.
- `dress_picker_haniel.png`: a mock of the picker for Haniel. In the game the panels are dark behind you.

## Testing

- **New checks:** 253 new checks.
  - Last round's model checks now go over every spirit with designs, so all 24 models are checked:
    - the bones are where GeckoLib moves them, and every piece is on its own part of the body
    - the textures are right
    - left and right match
    - the body, arms and legs are covered completely
    - nothing hides in the hair
  - New: these four come next, each first design keeps her dress's name, and all 24 names are different.
  - The particular pieces:
    - the witch's hat is tall, bent back and wide-brimmed
    - the halo is a ring above the head
    - the wings spread out on both sides and lean back, and so do the sprite's leaf wings
    - you can see her eyes through the mask
    - the goggles sit on the forehead
    - the diva's hem flares
    - the dancer's ribbons hang flat and blow outward
    - on every dress, what rises from the head sweeps back
- **Planted bugs:** 28 deliberately planted bugs were all caught. Two of the first tries were planted bugs that didn't actually
  change anything; I fixed those.
- **Older checks:** all the earlier suites still pass, 4,769 checks in all.
- **Not run in game:** I couldn't run the game here, so how they look and feel still needs a real build.

## Things to check in game

1. Transform as Raphael, Gabriel, Haniel or Metatron: the picker opens. Try each design, and walk around in F5.
2. Haniel's hat, and Metatron's halo and wings: look up, down and around in F5.
3. The masquerade: your eyes show through the mask.
4. One of last round's dresses with the fix (Camael's first, say): the horns sweep back.
