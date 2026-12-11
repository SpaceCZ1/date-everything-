# Date A Live: Spirit routes for Haniel, Metatron and Rasiel

Three more Spirits have stories of their own, written the same way as before: five chapters, scenes with choices that matter
later, places to take her, things to bring her, and four endings.

- **Haniel: *Mirror Image*.** She can become anyone she likes, so nobody has seen her own face in a very long time.
- **Metatron: *The Last Light*.** She watches the world from high above on wings of light, and has never once come down to
  stand in it.
- **Rasiel: *The Unwritten Page*.** Her book holds everything that has ever happened, so nothing has surprised her in years.

They're new stories, not the anime's. Whoever holds the Angel lives it, under her own random name and personality. Nine of
the ten Angels have a story now; only Michael's is still to come.

Everything else works as in rounds 42 and 43 (`docs/45_spirit_routes.md`, `docs/46_more_spirit_routes.md`): the **Her
Story** button in the dating menu, chapters at 10, 30, 50, 70 and 90 affection, at least a day apart, and sealing that
waits for the good ending.

## The stories

| | Mirror Image (Haniel) | The Last Light (Metatron) | The Unwritten Page (Rasiel) |
|---|---|---|---|
| 1 | *A Stranger Who Knows You*: a **village** | *Watched*: outside at **noon** | *Already Read*: **by the water** |
| 2 | *The Mirror*: bring **2 glass** | *Lights That Aren't Mine*: bring **8 torches** | *A Blank Book*: bring **a book and quill** |
| 3 | *Camouflage*: a **jungle** | *Where Light Doesn't Reach*: **deep underground** | *The Rain She Didn't Read*: out in the **rain** |
| 4 | *A Portrait*: bring **a painting** | *A Place to Land*: bring **a white bed** | *Ink*: bring **3 ink sacs** |
| 5 | *Just Me*: a **field of flowers** | *First Light*: outside at **sunrise** | *The Last Line*: **under the stars** |

The scores are the same as before: the best answers add up to 16, and 9 or more seals her. 0 to 8 is just friends, and below
that she leaves. At -6 or below, or after the betrayal in the last chapter, she inverts. Out of the 729 ways to answer each
story, between 1 in 6 and 1 in 9 reach the good ending first time. "Just friends" and an inverted Spirit brought back get the
same second chance as before.

What you say changes what she says. For example, if you ask Haniel what she really looks like, she brings it up again in the
village. If you promise Rasiel something she hasn't read yet, she remembers it at the water.

**When they invert:** Metatron becomes Satan and Rasiel becomes Beelzebub. They stay in their own stories under the new
name (round 43's fix), so the menu says to bring her back. Rescue her and her last chapter waits.

## New places

| Place | Counts when |
|---|---|
| Outside at noon | under the open sky, an hour either side of noon (ticks 5000 to 7000), and not raining |
| Deep underground | in the overworld, at y 40 or lower, with no sky overhead (not a pit open to the sky) |
| A jungle | the same as for dates |

## Also fixed

**"Take her to out in the rain."** When the place started with "out", "outside", "under", "deep" or "somewhere", the menu
and the action bar read wrong. Now they say "Take her out in the rain", "Take Yume deep underground", "Take her under a
clear night sky", and still "Take her to a village".

## The manual

**Her Story** still has six pages. *The stories* now names all nine. "Other Spirits seal at 100 affection, as before" moved
to *Her voice* to make room.

## Install

1. Copy `src/` over your project.
2. Run `gradlew build`.

No new settings. Spirits already in your world get their story the first time you press the button.

### What's in it

- **Changed code (4 files):**
  - `Routes`: the three new stories
  - `RoutePlace`: noon, deep underground, a jungle
  - `Route`: how an outing is said ("to a village", "out in the rain")
  - `RouteService`: the action bar says it the same way
- **Resources:** the manual's Her Story entry

## Testing

- **New checks: 4,216**
  - **Plain Java and the files (4,126):**
    - the three stories, found by their Angels; nine in all
    - their shape: the same scores, three answers per choice with the best first, the betrayal last
    - their places and gifts, step by step; every place used by some story
    - every way through each (729 each):
      - every ending reachable
      - the best seals her, the middle answers keep you friends, the worst inverts her
      - a betrayal at the end inverts her
      - "just friends" can be won the second time
    - what your answers change: Haniel's village, Rasiel's water; flags each set once; five memories; no anime names
    - only her lines and the narration (no twin, no puppet)
    - how every outing in all nine stories is said
    - the new places at their edges: an hour either side, rain, indoors, y 40 and 41, a pit open to the sky, the Nether, the End
    - the code read as text; the manual names all nine
  - **With the real classes (90):**
    - the new outings:
      - noon: not in the morning, not in the rain
      - deep underground: not in a pit open to the sky, not at y 45
      - a jungle, not a forest
    - each new story played through to its good ending, every gift given
    - Metatron, Rasiel and Haniel inverted:
      - as Satan, as Beelzebub, as herself
      - still in their stories; the rescue doesn't seal them
      - their last chapters won the second time
    - the manual's six pages
- **Planted bugs:** 37 deliberately planted bugs, all caught. They covered the way an outing is said, the new places, the
  three stories (who finds them, gifts, places, flags, scores, the betrayal, memories, names, hints, endings) and the manual.
- **Older checks:** all 65,591 older checks in 71 suites pass. Three older test files were updated:
  - round 42's and 43's story checks take in the new stories and their gifts
  - "no story yet" is now Michael
  - round 42's live outings can reach the new places, and its "nowhere in particular" is morning rather than noon (noon is a
    place now)
- **Compiling:** the changed code compiles with no warnings against my stand-ins for Minecraft and NeoForge.
  All 476 Java files in the finished project parse.

### Known limits

- **Michael's story is the last one to come.**
- **Noon and the other times of day last an hour of game time (50 seconds).**
- **"Deep underground"** only looks at depth and the sky, so any covered spot at y 40 or lower counts, including a basement
  that deep.

## Pictures

Six pictures. The screens and the manual are drawn from the real screens' own drawing, in a stand-in font. The scenes are
the ones the real server code sends. The charts run the mod's own rules.

| Picture | Shows |
|---|---|
| `routes3_1_scenes.png` | Haniel's first scene; Rasiel's blank book; Haniel in the village after two different first answers; Metatron in the dark |
| `routes3_2_chapter.png` | *The Last Light* chapter 3 played through: what each step says |
| `routes3_3_stories.png` | all nine stories, chapter by chapter |
| `routes3_4_endings.png` | every way through the three new stories, by final score and ending |
| `routes3_5_time.png` | when the time-of-day places count, across a day (noon is new) |
| `routes3_6_manual.png` | the manual's last two pages |

## Things to check in game

1. A Haniel Spirit at 10 affection: Her Story. Ask what she really looks like, then take her to a village.
2. A Metatron Spirit: stand outside with her at noon, bring her torches, then go down a mine below y 40.
3. A Rasiel Spirit: take her to the water, bring her a book and quill, then stand in the rain together.
4. Outings that start with "out", "under" or "deep": the action bar reads "Take *her name* out in the rain" and so on.
5. Betray Metatron at the end: she inverts as Satan, and the menu says to bring her back. Rescue her: her last chapter
   waits.
