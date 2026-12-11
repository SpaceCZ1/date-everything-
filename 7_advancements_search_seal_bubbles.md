# Date A Live: advancements, item search, Purification Seal, new speech bubbles, bed window fix

## Install

1. Copy `src/` over your project. New files are added and changed files are replaced.
2. `en_us.json` is included: it has the Purification Seal and all advancement texts.
3. New resources: 21 advancement files, the Purification Seal's recipe, model and texture.

## Advancements

A new **Date A Live** tab in the advancements screen (L). It walks a new player through everything the mod has:

```
Date A Live
├── Hello, Spirit (talk to a spirit)
│   ├── Smooth Talker (a talk with only good answers)
│   ├── Ratatoskr Is Listening (ask Fraxinus)
│   ├── It's a Date! (take her to her place and talk there)
│   │   └── Saved the Date (handle a date surprise)
│   └── Sealed with a Kiss (seal a spirit)
│       ├── Come to Me (summon her from the Journal)
│       ├── Home Sweet Home (give her a Spirit Bed)
│       └── Bring Her Back (rescue a Demon King)              challenge
├── A Little Something (give a gift)
│   └── Just What She Wanted (her favorite gift)
├── Strike Team Down (win against an AST raid)
│   ├── Shield Breaker (break an Elite's Realizer shield)
│   └── Not On My Watch (break a containment field)
│       └── Jailbreak (free a spirit from an AST camp)       challenge
├── Duck and Cover (your Spacequake Shelter saves you)
├── Forged in Fire (get a steel ingot)
└── Angel Within (use a Sephira crystal)
    ├── Astral Dress (transform)
    └── Human Again (use a Purification Seal)
```

Jailbreak goes to the spirit's owner and to whoever broke the lock. Shield Breaker goes to the player who landed the hit.

## Favorite item search

The "Choose your Favorite Item" window has a search box at the top. Type part of a name (`cake`) or an id
(`minecraft:`, `datealive:crystal`); with several words, all must match. It's not case sensitive. The mouse wheel turns the
pages, and the page line shows how many items match.

## Purification Seal: giving up a Sephira crystal

```
G A G      G = Gold Ingot
A P A      A = Amethyst Shard
G A G      P = Paper
```

Use it (right-click) to give up your Sephira crystal and become human again:

- **Survival:** the crystal is lost for good, and the seal is used up. You can use another crystal later, like anyone.
- **Creative:** the crystal comes back to your inventory, and the seal stays.
- You have to detransform first (T). A Shido (who seals spirits) has no crystal to give up.
- Everything the crystal gave goes: abilities, songs, flight, stat bonuses, Reiryoku. A Resonance second spirit goes too.
  The next crystal asks for a favorite item again.

## New speech bubbles

The old bubbles were drawn like name tags, inside the world, so blocks, name tags and other things could cut parts of them off.
The new ones are drawn on the screen like a comic:

- A white bubble with a pink border (blue for AST radio lines), the speaker's name on top, and a small tail pointing at her head.
- Nothing can hide part of them. They're smaller when she's farther away, and they fade out at the end.
- Hidden when she's behind a wall, more than 32 blocks away, or off screen, and when you press F1.
- The hotbar and chat stay on top of them.

## Bed window fix

All text in the Spirit Bed window now wraps inside the window, and the window grows to fit it (up to the screen's height). Long
names are cut with "...". A long list of spirits scrolls, and the window says so. The job lines in the Spirit Journal wrap too,
and you can click any line of a job to switch it.

## Testing

- 360 new checks pass: every advancement file (parents, texts, icons, triggers), granting them, the projection maths for the
  bubbles, the bed window's text staying inside the panel (on small and tall screens), the search, and the seal's rules. The
  bubble drawing test and all earlier suites (2,054 checks) pass too.
- 24 deliberately planted bugs were all caught by the tests: the camera turned the wrong way, bubbles seen through walls or
  growing with distance, the bed window too short, a case-sensitive search, the wrong player getting Shield Breaker or Jailbreak,
  the seal working while transformed, and more.
- It was compiled against stand-ins for Minecraft and NeoForge, not the real game.

## Things to check in game

1. The advancement tab shows up, and "Hello, Spirit" pops up after your first talk.
2. The bubbles sit right above her head when you walk around her and look up and down (they follow the real camera maths, but
   this is the part I couldn't see).
3. The bed window with a long spirit name and three jobs.
4. The search box: click it, type `cake`.
5. The Purification Seal in survival and creative.
