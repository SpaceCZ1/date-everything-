# Date A Live: Isaac Westcott, Demon King Sovereign (the Moon, part 2)

The throne in DEM's Hidden Lunar Ark is empty no longer:

- **Isaac Westcott** rises from it when someone who hasn't beaten him comes near, with **Beelzebub** in his hand.
- He fights with a **storm of black pages** at range, **ink blades** up close and **blinks**. He calls waves of **Nibelcol**
  and **corrupted Bandersnatches**, more with each phase.
- **Beelzebub rewrites him** to counter the last kind of weapon that hurt him: blades, shots, spirit powers or explosions. He
  says so each time, and changes how he fights.
- His fall gives **everyone who hurt him** a **Sovereign Crystal**, once per player. It crafts into one of the two ultimate
  unlocks:
  - the **Zero-Strain Adeptus Core**: Neural Strain never builds in you again.
  - the **Omnipotent Sephira Catalyst**: overdraw no longer causes Spiritual Instability, and a **third Sub-Sephira slot** opens.

## Waking him

- He wakes when a player who **hasn't beaten him** comes **within 7 blocks of the throne** (not in creative or spectator mode).
  He rises with a sound and a line, goes after that player, and that player gets "The Demon King Sovereign".
- His **boss bar** shows for everyone near him.
- Players who have beaten him can still come and fight beside their friends, but he won't wake for them alone.
- **If everyone leaves his arena or dies,** he waits 30 seconds, then closes Beelzebub and goes back to his throne. His
  summons go with him. The next time someone comes near, he rises again **at full health**.
- His **arena** reaches 40 blocks from the throne (the hall is 30). He lets go of anyone beyond it, and never blinks out of it.
- Only one of him at a time: if two ever end up at the throne (say, a chunk still loading), the one further along stays.
- There's also a **spawn egg**. A Westcott from it guards the place he appears, with the same fight and rewards.

## The fight

His health is split into **three phases**. Each one is announced, starts with a wave, and makes him quicker:

| Phase | Health | Pages (8 damage) | Blades (14) | Blinks | A wave every | Each wave |
|---|---|---|---|---|---|---|
| I: "Show me what you've learned." | 800 to 534 | every 2.0s | 1.5s | 8s | 22s | 3 Nibelcol |
| II: "Beelzebub, read them for me." | to 267 | 1.6s | 1.2s | 6.4s | 17.6s | 4 Nibelcol, 1 corrupted Bandersnatch |
| III: "Then let the Demon King end this." | the rest | 1.2s | 0.9s | 4.8s | 13.2s | 6 Nibelcol, 2 corrupted Bandersnatches |

- **Pages** are magic, fired along a line to his target. A wall in the way stops them.
- **Blades** hit within 3.5 blocks.
- **His summons:** never more than 14 at once. Corrupted Bandersnatches are named so and stronger (Strength and Resistance).
  His summons drop nothing, and they all go when he falls or goes home.
- He has 800 health and 12 armour, and doesn't burn.

### Beelzebub's rewrites

When a new kind of weapon hurts him, Beelzebub **rewrites** him against it, at most once every 3 seconds. The kind he's
countering does only **30%** of its damage; every other kind does full damage. So switching weapons is how you win.

| Weapon | What counts | While he counters it |
|---|---|---|
| **Blades and fists** | a blow struck in person | keeps his distance (blinks away when you get close), throws you back when you hit him |
| **Arrows and shots** | arrows, tridents, fireballs, any projectile | closes in (blinks to you from afar) |
| **Spirit powers and magic** | magic, fire or frost sent by someone | each hit drains 40 Reiryoku from whoever cast it |
| **Explosions** | any explosion | two Nibelcol rise to shield him at the rewrite |

Falls, the void and the like aren't weapons: they do full damage and change nothing.

## His fall

- **Everyone who hurt him** gets a **Sovereign Crystal** straight into their inventory (dropped at their feet if it's full),
  and "Checkmate". They count as having beaten him. Whoever already had beaten him gets nothing more.
- A player who hurt him but **left the game** before he fell gets nothing and hasn't used up their win: they can fight him
  again.
- Everyone on the server hears that the Demon King Sovereign has fallen.
- After that he won't rise for them again. An operator can change that with `/westcott forget <player>`.

## The Sovereign Crystal and its two gifts

The crystal does nothing by itself. Craft it into **one** of the two (shapeless):

| Gift | Recipe | Use it to bind it to you, for good |
|---|---|---|
| **Zero-Strain Adeptus Core** | Sovereign Crystal + Realizer Circuit + Monocrystal Shard | Neural Strain never builds in you again: no strain debuffs, no blackouts. Your strain is cleared at once. Implants keep their own drawbacks. |
| **Omnipotent Sephira Catalyst** | Sovereign Crystal + Spirit Ore + Amethyst Shard | Overdraw no longer causes Spiritual Instability (you're told "the Catalyst holds"). It still costs health. A third Sub-Sephira slot opens. |

- A gift is used up when you bind it (not in creative). You can't bind the same one twice, so a spare can go to a friend.
- Since each win gives one crystal, getting both means beating him with **two different players**. That makes it a real
  choice.
- Bound gifts stay through death. A Purification Seal leaves the Catalyst bound.

### The third Sub-Sephira slot

With the Catalyst bound, a True Spirit who already has a Resonance partner can do the **Resonance Ritual again** with a
different crystal. Winning it fills the third slot ("Three Angels").

- The third Angel counts **just like the second**: half its stats and Reiryoku, its skill tree, its skills and its Angel uses.
  Metatron's and Zafkiel's passive effects work from the third slot too.
- Everything else stays the same as before: Inverse Spirits and Shidos can't do Resonance, and the crystal must be one you don't
  already hold. Without the Catalyst, the altar says "Your body cannot handle a third crystal!" as before, and a fourth is never
  possible.
- If something changes during the trial (for example, the slot is no longer free), the crystal is handed back.
- A **Purification Seal** clears all three slots (in creative it hands back all three crystals, as before).

## Advancements

| Advancement | How |
|---|---|
| **The Demon King Sovereign** (after The Hidden Ark) | wake Isaac Westcott on his throne |
| **Checkmate** (challenge) | bring him down and take a Sovereign Crystal |
| **Nothing Left to Strain** (goal) | bind a Zero-Strain Adeptus Core |
| **Omnipotence** (goal) | bind an Omnipotent Sephira Catalyst |
| **Three Angels** (challenge) | fill a third Sub-Sephira slot |

## Settings

### Gamerule

| Gamerule | Default | What it does |
|---|---|---|
| `westcottFight` | true | false: he never wakes (one already up keeps fighting) |

### Command (operators)

- `/westcott forget <player>`: the player can face him again (and earn another crystal).
- `/westcott gifts <player>`: whether the player has beaten him, which gifts are bound, and their third Sephira.

### `[westcott]` in `config/datealive-server.toml` (22 settings)

The server file is sent to every player's game, so nothing secret belongs in it. It has none. Damage is in tenths (80 = 8
health = 4 hearts). Times are in ticks unless they say seconds (20 ticks = 1 second).

| Setting | Default | |
|---|---|---|
| `health`, `armor` | 800, 12 | |
| `pageDamage`, `bladeDamage` | 80, 140 | tenths |
| `pageTicks`, `bladeTicks`, `blinkTicks` | 40, 30, 160 | in phase I (80% in II, 60% in III; never under 5) |
| `blinkRange` | 10 | how far a blink away takes him |
| `waveSeconds` | 22 | in phase I (quicker in II and III) |
| `nibelcol1`, `nibelcol2`, `nibelcol3` | 3, 4, 6 | Nibelcol in each wave, by phase |
| `bandersnatch1`, `bandersnatch2`, `bandersnatch3` | 0, 1, 2 | corrupted Bandersnatches in each wave |
| `maxSummons` | 14 | his summons up at once, at most |
| `counterPercent` | 70 | how much less the countered kind does (100: none at all) |
| `rewriteTicks` | 60 | the least time between rewrites |
| `drainReiryoku` | 40 | drained per spirit-power hit while he counters them |
| `wakeRange` | 7 | |
| `arenaRange` | 40 | |
| `resetSeconds` | 30 | with nobody to fight, before he goes home |

## Install

1. Copy `src/` over your project (the Java files and the resources).
2. Run `gradlew build`, then start the game once: `config/datealive-server.toml` gets the `[westcott]` section.

There's nothing to delete. The language file is replaced with a version that keeps every old line and adds the new ones.

### What's in it

- **New code (6 files):**
  - `Westcott` (plain Java, testable on its own): his numbers, phases, waves, rewrites, who his fall rewards, the gifts and the
    third slot
  - `WestcottEntity`: him and his fight
  - `WestcottService`: waking him, his fall, binding the gifts, `/westcott`
  - `WestcottData`: who has beaten him, saved with the world
  - `SovereignItem`: the crystal and the two gifts
  - `WestcottRenderer`: his look
- **Changed code (16 files):**
  - `DateALiveMod`: his type, the items, the third slot and the gifts, the gamerule
  - `DateALiveConfig`, `ConfigSplit`: `[westcott]`, in the server file
  - `ModAdvancements`: 5 advancements
  - `NeuralService`: the Zero-Strain Core
  - `SpiritProgress`, `Progression`: the Catalyst's overdraw, and the third slot's skill tree
  - `SpiritStats`, `SpiritAbilities`, `AngelUseService`, `WizardProgress`, `SpiritFormEvents`, `TemporalDropHandler`: the
    third slot counted like the second
  - `ResonanceCoreBlock`, `ResonanceRitualEvents`: the second ritual and the third slot
  - `PurificationSealItem`: clears the third slot too
- **Resources (18 files):**
  - his skin; the crystal's, the gifts' and Beelzebub's looks; his spawn egg
  - the two recipes, 5 advancements, the language file (18 new lines)

`ResonanceCoreBlock` wasn't in the everything zip before (it was only in your own project). It is now, with this round's
change.

## Testing

- **New checks: 258**
  - **The rules (147):**
    - his numbers; his phases at the thirds and how they quicken him (never under 5 ticks)
    - his waves by phase, capped (Bandersnatches first), even with broken settings
    - which damage is which kind, when he rewrites, what he resists and by how much (and at the extremes)
    - how he fights while countering each kind
    - who his fall rewards, and when he wakes
    - the gifts (their bits, binding, refusing twice, what each one changes, and only that)
    - the third slot (every refusal, the Catalyst's slot, never a fourth), her partners, a Spirit's three powers
    - all 22 settings (in the server file, each read into its own place and only there)
    - the resources (his skin: wide arms, hair and suit; the items; the spawn egg; recipes; advancements; the language), and
      the code's hooks read as text, including the four files only the everything zip has
  - **On a stand-in Moon, with the real classes (111):**
    - waking him: only within 7, only every half second, once, not with the gamerule off, not for creative, spectators,
      players who beat him, or on Earth; for a friend who hasn't
    - his look: Beelzebub, named, 800 health, kept, kept to his arena, his bar (and who sees it), a spawn egg's Westcott
    - Beelzebub's rewrites: each kind told apart, 30% for the countered kind, too soon to rewrite, thrown back, Reiryoku
      drained (never below none), Nibelcol shields; who hurt him counted as what he took
    - his phases announced once, each with a wave
    - his attacks: pages (and a wall stopping them), blades, blinking away and in, staying in his arena, quicker in phase III;
      letting go of players out of his arena or in creative
    - waves: marked, kept, after his target, corrupted Bandersnatches, the cap, the fallen not counted
    - going home after 30 seconds alone (and not while someone keeps coming back), rising whole; the setting
    - only one of him at a throne
    - his fall: crystals for everyone who hurt him, not for who beat him before, not for who left; wins, advancements, the
      broadcast; summons gone; he won't rise for them again, unless forgotten; full pockets
    - his summons' drops
    - the Core and the Catalyst bound, used up (kept in creative), refused twice; strain and overdraw with and without them
    - the third slot in stats, the skill tree and spirit powers
    - saving him and who's beaten him (a broken entry skipped)
    - the settings changing him
- **Planted bugs:** 194 deliberately planted bugs (each number, rule, rewrite, attack, wave, refusal, hook, setting and
  resource broken in turn). The first full run missed 10. I added checks for 8 of them:
  health at exactly a third, a broken summon count with a small cap, Westcott fighting away from his throne, saving who's
  beaten him and a broken save entry, his idle timer, who hears him, the settings' notes, and Metatron from the third slot.
  The other 2 couldn't change anything, so I replaced them with ones that can. They're all caught now.
- **Older checks:** all 14,884 checks in 51 suites still pass. Three older suites got small updates for this round:
  the part-1 settings check knows `[westcott]`, the skills check reads the partners loop, and the Moon's checks allow a section
  and advancements after theirs.
- **Compiling:** everything compiles with no warnings against my stand-ins for Minecraft and NeoForge, including the altar,
  the ritual and the seal; all 432 Java files in the finished project parse.
- **Found along the way:**
  - A blink could have put him inside a wall. He now only blinks where he fits.
  - He re-planned his path every tick. It's a few times a second now.
  - His summons weren't saved with him, so a server restart mid-fight would have left them behind after his fall. They're saved now.

## Things to check in game

1. Walk up to the empty throne in the Ark: he rises, Beelzebub in hand, and his bar shows. Step away past 40 blocks and wait
   30 seconds: he goes back to his throne.
2. Hit him with a sword, then keep hitting him with it: he says "blades slide off", keeps his distance and throws you back.
   Switch to a bow: full damage until he rewrites again ("He comes for you"), and he blinks in.
3. Use spirit powers on him twice: the second drains your Reiryoku. Blow him up: two Nibelcol appear.
4. Bring him to two thirds and one third: each phase is announced, with bigger waves (corrupted Bandersnatches in II and III).
5. Beat him with a friend: you each get a Sovereign Crystal. He won't rise for either of you again.
6. Craft and use the Zero-Strain Core with implants that strain you: the strain bar stays empty.
7. Craft and use the Catalyst, then overdraw: health goes, no instability. Do a second Resonance Ritual with a new crystal:
   "Three Angels", and the third Angel's skills appear.

## Pictures

- `westcott.png`: Westcott on his throne (from his skin and Beelzebub's texture), his bar, and what his fall leaves.
- `westcott_fight.png`: the hall from above, his three phases and his four rewrites, from his own numbers.
- `sovereign_gifts.png`: the Sovereign Crystal, the two gifts and the third slot.

They're my mock-ups, not screenshots.
