# Date A Live: Spirit routes

Spirits now have **stories of their own**: five chapters each, unlocked as her affection grows. Each chapter has a scene
or two, somewhere to take her or something to bring her, and choices that change what comes later. Its ending decides
whether she can be sealed.

- **Three stories this round:** Sandalphon's *The Empty Throne*, Zadkiel's *Thaw* and Camael's *Embers*. They're new
  stories, not the anime's. Whoever holds that Angel lives it, under her own random name and personality.
- **A new "Her Story" button** in the dating menu, between dates and sealing.
- **Scenes** on their own screen: her lines one at a time, then your answers.
- **Outings** (take her somewhere: she follows you) and **gifts** (bring her something: right-click her holding it).
- **Four endings:** sealed, just friends, she leaves, or she inverts into a Demon King.
- **Sealing waits for the good ending.** Spirits without a story yet seal at 100 affection, as before.
- **Her own voice:** with an AI set up, she says her written lines in her own words and personality.

## How a story goes

1. Her first chapter opens at **10 affection**. Open the dating menu and press **Her Story**.
2. A chapter is three to five steps:
   - **a scene:** her lines, then (usually) your answers. Click, Space or Enter for the next line; click an answer or
     press 1-3.
   - **an outing:** "Take her to a village". She follows you (like on a date). It's done when you're both there, within 8
     blocks of each other.
   - **a gift:** "Bring her 3 bread". Right-click her holding enough of it (it's used up, except in creative).
3. Each finished chapter adds **+3 affection**, a memory she keeps and a journal update. The first one earns **Once Upon a Time**.
4. The next chapter opens at **30, 50, 70 and 90 affection**, at least **a Minecraft day** after the last.
5. After chapter 5, her story ends.

If you close a scene with Escape, **Continue Her Story** shows it again. Logging out calls off an outing, but her story
keeps its place.

Her story is with **the first player who starts it**. For anyone else the button says "Her story is with someone else".
She can't start or continue it while she's rogue, a Demon King or sealed already.

## The stories

| Spirit | Story | Places | Gifts |
|---|---|---|---|
| Sandalphon | *The Empty Throne*: she arrived with a sword in her hand, and the world has fought her ever since | a village, a mountain top, under the stars | 3 bread, a shield |
| Zadkiel | *Thaw*: snow follows her, so she lets a little puppet do her talking | snow, the rain, a flower field | a campfire, 2 white wool and 2 string |
| Camael | *Embers*: things burn when she's angry, so she's always the one in charge | the waterside, the Nether, high up at sunset | 4 cookies, an oak sapling |

The places are the dates' places, plus two new ones: **the Nether** and **high up at sunset** (y 100 or higher, under the
open sky, as the sun sets).

**Your answers matter.** Every chapter has a choice. Each answer counts for or against you, and some set something she
remembers: a later line changes ("You said so yourself"), and a later chapter may start differently. In Zadkiel's story her
puppet has its own name and lines.

## Endings

At the end of chapter 5 your answers add up to a score (from -16 to 16):

| Score | Ending | What happens |
|---|---|---|
| 9 or more | **Sealed** | She trusts you with her power: affection 100, **Happily Ever After**, and SEAL SPIRIT opens |
| 0 to 8 | **Just friends** | Ask her again in 3 days: her last chapter again |
| -1 to -5 | **She leaves** | Her last words, then she rises into the sky and is gone for good |
| -6 or less | **She inverts** | Into a Demon King |

**Betraying her** (one answer in each last chapter) inverts her even with a middling score. Only if she already trusts
you enough to be sealed does she forgive it.

**Second chances:**

- **Just friends:** after 3 days, **Ask Her Again** plays her last chapter again. It starts from where it began, but
  never so low that your best answers can't win her.
- **She inverted:** rescue her the usual way (beat her, then reach her). Because her own story broke her, she's brought
  back but **not sealed**. Her last chapter waits for you to live it again, with the same second chance. Your betrayal
  last time isn't counted this time.
- A Demon King who fell some other way is still purified and sealed by sealing, as before.

Out of every 729 ways to answer each story, between 1 in 6 and 1 in 9 reach the good ending first time.

## Her voice

With an AI provider set up (the `[ai]` settings), each scene is sent to it once: who she is, her personality and power,
the story and chapter, what she remembers with you and where you are. She says her lines again in her own words, keeping
their meaning and every name.

- Only **her** lines change. The narration, her puppet's lines and your answers stay as written.
- While it answers, "..." shows over her head, and the button says "She's gathering her thoughts...".
- If the answer isn't exactly one usable line per line (the wrong count, an empty line, actions in asterisks, too long),
  or the AI can't be reached, the **written lines** are used. Nothing is lost.
- No AI: the written lines, at once.

## The dating menu

| Button | When |
|---|---|
| **Her Story** | a chapter is open (hover: which one) |
| **Continue Her Story** | a chapter is under way (hover: what's next) |
| **Ask Her Again** | after "just friends", once the wait is over |
| greyed, with why | "Chapter 2 at 30 affection", "Chapter 3 in 1 day", "Her story is with someone else", "Her story is told" |

**SEAL SPIRIT** opens when the server would seal her. At 100 affection with her story unfinished it stays locked; hovering
it says "Her story isn't finished".

## Settings

A new `[routes]` section in `datealive-server.toml`. It's synced to players; there's nothing secret in it.

| Setting | Default | What it does |
|---|---|---|
| `enabled` | true | The stories are on (off: no Her Story button; sealing needs only 100 affection) |
| `gateSealing` | true | A Spirit with a story can only be sealed after its good ending |
| `daysBetween` | 1 | Minecraft days between one chapter and the next |
| `chapterAffection` | 3 | Affection each finished chapter adds |
| `aiVoice` | true | With an AI set up, she says her lines in her own words |
| `retryDays` | 3 | Days after "just friends" before you can ask her again |
| `canLeave` | true | A bad enough ending makes her leave (off: just friends instead) |
| `canInvert` | true | Betraying her makes her invert (off: she leaves instead) |

They're in the in-game settings screen and `/datealive config` like the others.

## The manual

A new entry in Spirits, **Her Story**, between Dates and Sealing. Six pages: how it starts, chapters, endings, the other
endings, the stories and her voice. The settings show their current values.

## Install

1. Copy `src/` over your project.
2. Run `gradlew build`.

Existing Spirits get their story the first time you press the button. Nothing else changes for them.

### What's in it

- **New code (9 files):**
  - `Route`: the rules in plain Java:
    - a story's parts
    - where she is in it, kept on her as one line
    - what the menu says
    - sealing's gate
    - moving on, the endings and the second chances
  - `Routes`: the three stories
  - `RoutePlace`: where an outing goes (the dates' places, the Nether, high up at sunset)
  - `RoutePrompts`: her voice: the AI's instructions, and checking its answer
  - `RouteService`: the server side: the button, scenes, outings, gifts, chapters, endings, her voice
  - `SceneScreen`: the scene screen
  - `OpenScenePayload`, `SceneChoicePayload`, `StoryPayload`: the messages. They carry only game data, and every list and
    line is limited.
- **Changed code (9 files):**
  - `DatingMainScreen`: the Her Story button; sealing as the server says
  - `OpenDatingMenuPayload`, `KeybindHandler`: her story's state in the menu's message; the new messages registered
  - `DatingAndSealingSystem`: the menu's story state; sealing waits for her story
  - `DateFollowGoal`: she follows you on an outing
  - `InverseService`: brought back, her last chapter waits
  - `ModAdvancements`: the two new advancements
  - `DateALiveConfig`, `ConfigSplit`: `[routes]`
- **Resources:**
  - the language file: 12 new lines (8 settings' names, 2 advancements)
  - two advancements:
    - **Once Upon a Time**: finish a chapter
    - **Happily Ever After**: reach a good ending (a challenge)
  - the manual: the new entry

## Testing

- **New checks: 6,572**
  - **Plain Java and the files (5,898):**
    - the settings: in the server's file only, in order, each with its note
    - every story's shape:
      - five chapters at rising affection
      - a choice in each, with a good answer and a bad one
      - real places and items
      - every flag a line asks about set before it
      - every ending written
      - the best answers adding up to 16
      - the betrayal in the last chapter
      - only known names to fill in, no anime names, everything short enough for its message and button
    - every way through each story (729 each): all four endings reachable; the best seals her, the worst inverts her,
      a betrayal at the end inverts her
    - every "just friends" and every inverting given a second chance can be won
    - the state kept on her, read back, and anything unreadable
    - what the menu says in every case; sealing's gate; beginning, answering, moving on; the settings softening endings
    - the places; the AI's instructions and every kind of bad answer refused
    - the code read as text: the service, sealing, the menu, the messages, the screens, the follow goal, purifying
    - the language file, the advancements and the manual's entry
  - **With the real classes (674):**
    - the button: who may, when, too far, rogue, sealed, stories off
    - chapter 1 step by step:
      - the scene sent, with her name and every name filled in
      - answers only from her partner, for the scene she's at, and only answers that exist
      - the outing: somewhere else, too far apart, then there together
      - affection, her memory and the advancement
    - the day's wait; gifts (empty-handed, the wrong thing, someone else's, not enough, enough, creative)
    - each ending played in full:
      - sealed, and sealing opens
      - just friends, then asking again
      - she leaves, and goes after her last words
      - she inverts; brought back, her last chapter again, won this time
      - she can't invert, so she leaves
    - the settings; logging out
    - her voice from a stand-in AI service on this machine:
      - her lines replaced, the rest as written
      - asked once
      - four bad answers, voice off, logged out meanwhile, the service down
    - the messages, there and back, and their limits
    - the scene screen:
      - line by line; the answers wrapped; keys
      - what's sent, once; the last words send nothing
      - the scene that waits; Escape; a long scene
      - everything inside the panel and nothing overlapping at 320x240
    - the dating menu's buttons, the reasons, sealing, the old menu; the manual's six pages
- **Planted bugs:** 163 deliberately planted bugs, all caught. They covered the rules, the menu, sealing's gate, moving
  through a story, the endings, the second chances, the places, the stories themselves, her voice, the server side, the
  scene screen, the dating menu, the messages, the settings, the language file, the advancements and the manual.
- **Older checks:** all 46,774 older checks in 67 suites pass. One older test was updated: the settings-file check
  knows the new `[routes]` section.
- **Compiling:** the new and changed code compiles with no warnings against my stand-ins for Minecraft and NeoForge.
  All 476 Java files in the finished project parse.

### What I found while building it

- **"Ask her again" could never win.** Her last chapter's best answers add only +4 or +5, so from a low start "just
  friends" was forever. The same was true after rescuing her from inverting, and the old betrayal would have inverted her
  again. A second chance now always starts high enough to win, and forgets what you said in that chapter last time.
- **Rescuing a betrayed Spirit sealed her.** Rescuing a Demon King seals her when it can, so a betrayal would have ended
  in sealing. If her own story broke her, the rescue now brings her back unsealed and her last chapter waits.
- **Ollama answers with a JSON object, not a list.** The AI is now asked for `{"lines": [...]}`, and either form is
  read.
- **An answer with nothing after it** let the next scene replace the screen at once. It now waits for "Click to go on".
- **The sealed state's label** ("Her story: she trusts you with her power") was cut off on the button. It's "Her story is
  told" now.

### Known limits

- **Three Angels so far.** The other seven (Zafkiel, Raphael, Gabriel, Haniel, Metatron, Rasiel, Michael) come in later
  rounds.
- **One player per story** at a time: the first to start it.
- **She leaves for good** in the "she leaves" ending; she isn't found again.
- **The AI voices her lines only.** Your answers and what they lead to are always the written ones.
- **The scene screen's text** is wrapped by the game's font; the pictures use a stand-in font, so lines break a little
  differently in game.

## Pictures

Six pictures. The screens and the manual are drawn from the real screens' own drawing, in a stand-in font. The scenes are
the ones the real server code sends, and the chart runs the mod's own ending rules.

| Picture | Shows |
|---|---|
| `stories_1_menu.png` | the dating menu: a chapter open, one under way, waiting (sealing locked, and why), the good ending |
| `stories_2_scene.png` | a scene: the first line, the next, your answers, after answering, Zadkiel's puppet, the smallest window |
| `stories_3_chapter.png` | chapter 1 played through: what each step says |
| `stories_4_stories.png` | the three stories, chapter by chapter, with their steps |
| `stories_5_endings.png` | every way through each story, by final score and ending |
| `stories_6_manual.png` | the manual's entry, all six pages |

## Things to check in game

1. Find Sandalphon, Zadkiel or Camael (an NPC Spirit) and raise her affection to 10. Dating menu: **Her Story**.
2. Read the scene (click, Space), answer it. Take her where she asks: she follows. Arriving shows hearts and the next
   scene.
3. Bring her the gift: right-click her holding too few, then enough.
4. Finish chapter 1: +3 affection, "Chapter 1 complete", the advancement. The button now waits for 30 affection and a
   day.
5. With an AI set up: "..." over her head, then her lines in her own words.
6. Play one story to the good ending: SEAL SPIRIT opens. Try another with middling answers (just friends, ask again after
   3 days) and one with the betrayal at the end.
7. In the settings, turn `gateSealing` off: sealing at 100 affection again.
