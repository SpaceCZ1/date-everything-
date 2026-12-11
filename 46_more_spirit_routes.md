# Date A Live: three more Spirit routes

Three more Spirits have stories of their own, written the same way as round 42's: five chapters, scenes with choices that
matter later, places to take her, things to bring her, and four endings.

- **Zafkiel: *Borrowed Time*.** Her great clock lets her turn time back, so she has never had to live with a moment she
  didn't like.
- **Raphael: *Two Winds*.** She and her twin sister have never been apart for a single day. **Her twin is in the story
  too**, under her own name (the twin name every Raphael Spirit already has), and speaks for herself.
- **Gabriel: *Encore*.** When she sings, everyone who hears her adores her, so she has never known if anyone really does.

They're new stories, not the anime's. Whoever holds the Angel lives it, under her own random name and personality. Six of
the ten Angels have a story now; Haniel, Metatron, Rasiel and Michael are still to come.

Everything else works as in round 42 (`docs/45_spirit_routes.md`): the **Her Story** button in the dating menu, chapters at
10, 30, 50, 70 and 90 affection, at least a day apart, and sealing that waits for the good ending.

## The stories

| | Borrowed Time (Zafkiel) | Two Winds (Raphael) | Encore (Gabriel) |
|---|---|---|---|
| 1 | *The Girl Who Counts*: outside at **midnight** | *A Race*: a **beach** | *The Audience*: a **village** |
| 2 | *A Clock That Keeps Its Own Time*: bring **a clock** | *Kites*: bring **3 paper** and **2 string** | *A Song Without Power*: bring **a note block** |
| 3 | *The Moment She Kept*: a **desert** | *The Storm*: out in a **thunderstorm** | *Somewhere Quiet*: a **forest** |
| 4 | *Things That Wilt*: bring **3 poppies** | *Apart*: bring **2 feathers** | *Her Own Voice*: bring **a jukebox** |
| 5 | *Tomorrow*: outside at **sunrise** | *One Wind*: a **mountain top** | *Encore*: **under the stars** |

The scores are the same as round 42's: the best answers add up to 16, 9 or more seals her, 0 to 8 is just friends, below that
she leaves, and -6 or below (or the betrayal in the last chapter) inverts her. Out of the 729 ways to answer each story,
between 1 in 6 and 1 in 9 reach the good ending first time. "Just friends" and an inverted Spirit brought back get the same
second chance as before.

What you say changes what she says. For example, if you envy Zafkiel's power in chapter 1, she says something else at
midnight.

## New places

| Place | Counts when |
|---|---|
| Outside at midnight | under the open sky, an hour either side of midnight (ticks 17000 to 19000) |
| Outside at sunrise | under the open sky, the hour around sunrise (ticks 23000 to 1000, across the turn of the day) |
| Out in a thunderstorm | thunder, and rain falling where you stand (not under a roof, and not just rain) |
| A beach, a desert, a forest | the same as for dates |

## Raphael's twin

- Her lines come with **her own name** over them on the scene screen. She's named in the story's lines and in some of your
  answers.
- With an AI set up, only **her sister's** lines (the Spirit's own) are said in her own words. The twin's lines stay as
  written, like Zadkiel's puppet.
- In the good ending they both say yes. Sealing seals the Spirit, as always.

## Also fixed

**A Demon King that has her own name** (Sandalphon, Zafkiel, Metatron and Rasiel take one when they invert) dropped out of
her story: her name changed, so her story couldn't be found. The dating menu showed no story button instead of "She's a Demon
King: bring her back first". Her story is now found through the Angel she'll be again, so that message shows, and the
rescue leaves her last chapter waiting, as for the others.

## The manual

**Her Story** still has six pages. *The stories* now names all six; "whoever holds that Angel lives it" moved to *Her
voice* to make room.

## Install

1. Copy `src/` over your project.
2. Run `gradlew build`.

No new settings. Spirits already in your world get their story the first time you press the button.

### What's in it

- **Changed code (4 files):**
  - `Routes`: the three new stories
  - `Route`: the twin as a speaker, and `{twin}` filled in
  - `RoutePlace`: midnight, sunrise, a thunderstorm, the beach, the desert, a forest
  - `RouteService`: the twin's name passed to the scene; a Demon King found in her Angel's story
- **Resources:** the manual's Her Story entry

## Testing

- **New checks: 4,316**
  - **Plain Java and the files (4,222):**
    - the three stories, found by their Angels; all six in order
    - their shape:
      - the same scores as round 42's
      - three answers per choice, the best first
      - the best answers chapter by chapter as in *Thaw*
      - the betrayal as the last chapter's worst answer
      - their endings
    - their places and gifts, step by step; every place used by some story
    - every way through each (729 each):
      - every ending reachable
      - the best seals her, the middle answers keep you friends, the worst inverts her
      - a betrayal at the end inverts her
      - "just friends" can be won the second time
    - the twin: filled in, speaking, only in Raphael's story and in every chapter of it
    - what your answers change: flags each set once, five memories, no anime names
    - the new places at their edges (an hour either side, across the turn of the day, under a roof, other dimensions)
    - the code read as text; the manual names all six
  - **With the real classes (94):**
    - Raphael's first scene: her twin speaking under her own name, named in the lines and an answer, on the screen
    - each new story played through to its good ending, at every new place and with every gift
    - *Encore*: just friends, then asked again and won
    - Zafkiel inverted:
      - she takes her Demon King name, and is still in her story
      - the menu says to bring her back
      - the rescue doesn't seal her, and her last chapter is lived again and won
    - her voice from a stand-in AI service on this machine: her lines replaced, her twin's kept
    - the manual's six pages
- **Planted bugs:** 41 deliberately planted bugs, all caught. They covered the twin, the new places, the three stories (who
  finds them, gifts, places, flags, scores, the betrayal, memories, names, hints, endings), the server side and the
  manual.
- **Older checks:** all 57,398 older checks in 69 suites pass. Two older test files were updated:
  - round 42's story checks now take in the new stories: their gifts and `{twin}`
  - round 42's live test uses Haniel for "no story yet", and its outings can reach the new places
- **Compiling:** the changed code compiles with no warnings against my stand-ins for Minecraft and NeoForge.
  All 476 Java files in the finished project parse.

### Known limits

- **Four Angels to go:** Haniel, Metatron, Rasiel and Michael.
- **The twin isn't a second Spirit.** She's in the story's lines, not in the world.
- **Midnight and sunrise last an hour of game time (50 seconds),** so the outing needs a little planning. Sleeping skips
  past midnight; sunrise comes right after you wake.

## Pictures

Six pictures. The screens and the manual are drawn from the real screens' own drawing, in a stand-in font. The scenes are
the ones the real server code sends. The charts run the mod's own rules.

| Picture | Shows |
|---|---|
| `routes2_1_scenes.png` | Raphael's twin speaking, the answers naming her, both replying; Gabriel's note block; Zafkiel at midnight after two different first answers |
| `routes2_2_chapter.png` | *Encore* chapter 2 played through: what each step says |
| `routes2_3_stories.png` | all six stories, chapter by chapter |
| `routes2_4_endings.png` | every way through the three new stories, by final score and ending |
| `routes2_5_time.png` | when the time-of-day places count, across a day |
| `routes2_6_manual.png` | the manual's last two pages |

## Things to check in game

1. A Raphael Spirit at 10 affection: Her Story. Her twin speaks under her own name. Take them to a beach.
2. A Zafkiel Spirit: meet her outside at midnight. Later, bring her a clock, then poppies, and watch the sunrise with her.
3. A Gabriel Spirit: walk through a village with her, then bring her a note block and a jukebox.
4. In a thunderstorm, Raphael's chapter 3 outing finishes; in plain rain it doesn't.
5. Betray Zafkiel at the end: the menu says "She's a Demon King: bring her back first". Rescue her and her last chapter
   waits.
