# Date A Live: spirit progression

Spirits now grow into their power:

- You start with a few skills and earn the rest by using them.
- Each level gives points for a skill tree.
- Your Reiryoku and your astral dress grow with your level.
- The dress can tear.
- In a pinch you can overdraw Reiryoku you don't have, at a cost.

Everything can be tuned in the config. Each part can be switched off per world with a gamerule. With progression off, a new
spirit gets everything at once.

## How it plays

**Levels.** Each spirit power you have levels on its own:

- your own spirit
- a Resonance partner (a separate tree)
- each spirit a Shido sealed

Using a skill gives its spirit's tree experience: 4 for the use, plus 1 for every Reiryoku it costs. Songs, auto-dodges,
cannons and Zadkiel's ride give experience for the Reiryoku they drain. Levels go up to 60. Level 10 takes about 1,400
experience and level 50 about 32,000. Each level gives a point, and every fifth level gives one more (71 points by level 60).

**The Spirit Tree (K).** It has one tab for each of your powers. Each tab shows the level, the experience, the points, and:

- **Upgrades:** six branches with five ranks each, a point a rank.
  - Attack: +6% damage a rank
  - Defense: -5% damage taken a rank
  - Reiryoku Efficiency: -6% Reiryoku per skill a rank
  - Casting Speed: -6% recharge time a rank
  - Reiryoku Capacity: +8% max Reiryoku a rank
  - Reiryoku Recovery: +15% faster recovery a rank
- **Skills:** each spirit starts with two (her weapon and a first skill). The rest open in order. Each needs a higher level
  than the one before, and her strongest needs level 30. They cost 1 to 3 points (the table is below).

Attack, Defense, Capacity and Recovery count the way your powers already count: your own spirit fully, a Resonance partner
half, and each sealed spirit a quarter. Efficiency and Casting Speed come from the tree the skill belongs to.

**Reiryoku.** At level 1 you have 40% of your spirit's Reiryoku. It grows with your level to all of it at level 50, and
Capacity adds to that.

**The astral dress** has three tiers:

| Tier | From | Shows | Armor | AST notice | Upkeep | Can take |
|---|---|---|---|---|---|---|
| Basic | level 1 | the dress itself | 60% | 60% | 3 Reiryoku/min | 60 damage |
| Middle | level 10 | + the shoes | 100% | 100% | 8 Reiryoku/min | 100 damage |
| High | level 50 | + the crown, hat or halo | 140% | 150% | 15 Reiryoku/min | 160 damage |

- **Armor** is a percent of the dress's current armor.
- **AST notice** is a percent of the alert your transforming and skills raise.
- **Upkeep** is paid while you're transformed.

Damage wears the dress down. Without a hit for 8 seconds it mends a point a second, for free. If it runs out, the dress
**tears**: it's back to the dress itself, with a quarter of its armor. It mends in 60 seconds for 2 Reiryoku a second, and
waits while you have too little. The tier shows on the HUD and in the tree.

**Reiryoku overdraw.** With too little Reiryoku you can still cast a skill:

- All your Reiryoku goes, plus half a heart of health for every 10 you were short.
- Each Reiryoku short adds 0.5% **Spiritual Instability** (a status effect).
- It's refused if it would leave you under two hearts, or if you're at 100% instability.

Instability fades 1% a second, starting 5 seconds after the last overdraw, and is gone after death. **From 90%**, every
second there's a 1-in-5 chance of a small spacequake shockwave around you:

- It throws back and hurts everything within 4 blocks (4 damage), and you a little (1).
- It leaves a small crater, only where mobGriefing is on.
- The crater breaks stone and softer. It never touches chests, furnaces or anything else holding things, liquids or spacequake shelters.

Only skills you cast overdraw. Songs, dodges, cannons and the ride just stop when you run out, as before.

**The HUD** shows your level and points, your instability when you have any, and your dress's condition, above the Reiryoku bar.

## Every spirit's skills

The second column is what she starts with. After that, each skill shows (level needed, points).

| Spirit | Starts with | Then |
|---|---|---|
| Sandalphon | Summon Sword, Energy Slash | Halvanhelev (Final Sword) (30, 3) |
| Zafkiel | Summon Pistol, Aleph (1) | Summon Musket (4, 1), Bet (2) (6, 1), Gimel (3) (8, 1), Dalet (4) (10, 2), Hei (5) (12, 2), Vav (6) (14, 2), Zayin (7) (16, 2), Het (8) (18, 2), Tet (9) (20, 2), Yud (10) (22, 2), Yud Aleph (11) (24, 3), Yud Bet (12) (26, 3), Shadow Realm (28, 3), City of Devouring Time (30, 3) |
| Camael | Summon Halberd, Camael (Fireball) | Flame Pillar (16, 2), Megiddo (Cannon) (30, 3) |
| Zadkiel | Summon Yoshinon, Frost Wave | Ice Dome (16, 2), Zadkiel (Blizzard) (30, 3) |
| Raphael | Summon Lance, Wind Dash | Hurricane (16, 2), El Shiryon (30, 3) |
| Gabriel | March, Solo | Rondo (9, 2), Requiem (16, 2), Symphony (23, 3), Fantasia (30, 3) |
| Michael | Summon Key, Lataib (Teleport) | Segva (Seal) (7, 1), Lataib (Redirect) (11, 2), Lataib (Meteor) (16, 2), Jerez (Decompose) (21, 2), Shifuru (Awaken) (25, 3), Zodiac Beam (30, 3) |
| Metatron | Summon Cannons (with Cannon Auto-Fire), Shemesh | Magen (Shield) (9, 2), Mal'akh (16, 2), Kadour (23, 3), Artelif (30, 3) |
| Rasiel | Omniscience (Reveal), Manifest (Draw) | Future Entry (Dodge) (16, 2), Future Scribe (30, 3) |
| Haniel | Thousand-Pen (Morph), Mirror Shield (Dodge) | Kaleidoscope (Mimic) (16, 2), Fairy Tale (Banish) (30, 3) |
| Nahemah | Summon Dark Sword, Dark Energy | Paverschlev (30, 3) |
| Satan | Summon Dark Cannons (with Cannon Auto-Fire), Despair Ray | Extirpation (30, 3) |
| Beelzebub | Grimm Tale (Wither), Shadow Spawn | nothing more: her points all go to upgrades |
| Lucifugus | Summon Saber, Leo (Arie) | Cancer (Sartan) (6, 1), Libra (Moznaim) (9, 2), Scorpio (Akrab) (13, 2), Virgo (Betulah) (16, 2), Gemini (Teomim) (20, 2), Taurus (Shawl) (23, 3), Aquarius (D'li) (27, 3), Sagittarius (Keshet) (30, 3) |

The order is my guess at weakest to strongest. It lives in `Progression.java` (ORDER) if you want it different. Once Haniel
has learned Kaleidoscope, she can mimic all of the other spirit's skills (at 20%, as before), and their experience counts
for her.

## Switching things off: gamerules (per world)

| Gamerule | Default | |
|---|---|---|
| `spiritProgression` | true | false: every spirit has every skill, the high dress, full Reiryoku and every upgrade at once |
| `spiritXpMultiplier` | 100 | percent experience: 200 levels twice as fast, 0 never |
| `spiritOverdraw` | true | casting without enough Reiryoku |
| `astralDressDamage` | true | the dress wearing out and tearing |
| `instabilityShockwaves` | true | the shockwaves past 90% |
| `instabilityCraters` | true | their craters (mobGriefing must be on too) |

For example, `/gamerule spiritProgression false`. Players' games pick up a change within 5 seconds.

## The numbers: config

The numbers are in `config/datealive-common.toml`, in a new `[progression]` section with four parts:

- `leveling`: max level, the experience curve, experience per use and per Reiryoku, points, starting Reiryoku, and whether
  creative earns experience.
- `tree`: starting skills, the first and last skill levels, skill costs, ranks, and each upgrade's percent.
- `dress`: the tier levels, and each tier's armor, AST notice, upkeep and integrity. Also how fast it wears, torn armor,
  and mending.
- `overdraw`: health per Reiryoku, the minimum health, instability gain and fading, and the shockwaves' threshold, chance,
  reach, damage and crater size and hardness.

`offMaxesUpgrades` (true) decides whether `spiritProgression false` also maxes the upgrades. Set it to false to play
exactly as before this round.

## Commands (operators)

- `/spirit info`: your trees, dress and instability
- `/spirit level <n> [spirit]`: set a tree's level (its points are recounted)
- `/spirit xp <n> [spirit]` and `/spirit points <n> [spirit]`: give experience or points
- `/spirit reset [spirit]`: back to level 1
- `/spirit calm`: clear instability and mend the dress

Without a spirit name, they act on your first power. For example, `/spirit level 50` shows you the high dress at once.

## Players who are spirits already

After this update they start at level 1 in each tree, with their first two skills, and their Reiryoku drops to 40% of what
it was. To keep everything as it was, use `/gamerule spiritProgression false` and set `offMaxesUpgrades = false`. To move
someone along, use `/spirit level`.

## Install

1. Copy `src/` over your project.
2. Run `gradlew build`.

No new libraries, and nothing to change in `build.gradle` or `neoforge.mods.toml`. The new config section is added the first
time the game starts. The K key is in Controls, under "Date A Live Mod".

### What's in it

- **New code:**
  - `Progression.java`: the rules and arithmetic
  - `SpiritTree.java`: one power's tree
  - `SpiritProgress.java`: all of it in the game, plus `/spirit`
  - `SpiritTreeScreen.java`
  - `ProgressRulesPayload.java`: the numbers players' games need, never the config itself, which holds your API keys
  - `SpiritTreeActionPayload.java`
  - `SpiritualInstabilityEffect.java`
- **Changed code:**
  - `AbilityExecutor.java`: all 37 skills that use Reiryoku now pay through one place, and every recharge goes through it too
  - `SpiritAbilities.java`: only the skills you know
  - `SpiritStats.java`: Reiryoku by level
  - `SpiritFormEvents.java`: songs, dodges, recovery, and the dress tier
  - `MetatronCannons.java`, `ZadkielEntity.java`, `ZafkielGunItem.java`: their Reiryoku through the same place
  - `AstralDressItem.java` and `AstralDressRenderer.java`: armor and shown pieces by tier
  - `AstAlert.java` and `AstRaidService.java`: the dress's AST notice
  - `ReiryokuHud.java`, `KeybindHandler.java` (key K and the two payloads), `DateALiveMod.java` (gamerules, saved data, the
    effect), `DateALiveConfig.java`
- **Resources:** `lang/en_us.json` (the key, the effect, the gamerules) and `textures/mob_effect/spiritual_instability.png`.

## Pictures

These are my own mocks, not screenshots.

- `spirit_tree_mock.png`: the Spirit Tree for a level 12 Zafkiel with a Resonance partner.
- `dress_tiers.png`: two dresses at the basic, middle and high tiers. A torn dress looks like basic.

## Testing

- **New checks:** 267 new checks.
  - The rules and the arithmetic:
    - every skill of every spirit is in its order once
    - levels and costs rise
    - the experience curve and points
    - learning and upgrading, and their limits
    - the tiers and what they show
    - overdraw and instability
    - whose tree a skill belongs to
    - the rules as numbers for the players and back
  - The wiring, read from the code:
    - every skill pays by its own name
    - recharges go through the progression code
    - the six gamerules and their defaults, the saved data, the payloads, the K key, the renderer, and every config number
  - New this time, the progression code itself played through on stand-in players:
    - overdrawing (health, instability, refusals)
    - experience going to the right tree for a Shido, a Resonance pair and Haniel
    - level-ups, learning and upgrades
    - damage up and down
    - the dress tearing, mending, waiting for Reiryoku, and its upkeep
    - shockwaves only past 90%
    - the AST notice by tier
    - the config and gamerules reaching the rules, and players being told
- **Planted bugs:** 59 deliberately planted bugs were all caught. Two first slipped through because my tests were too weak
  (a tree without points to spend, a Shido with no spirit of her own); I made those tests stronger.
- **Older checks:** all the earlier suites still pass, 5,437 checks in all.
- **Compiling:** the new files and most of the changed ones compile cleanly against my stand-ins for Minecraft. As in earlier
  rounds, six of the biggest files can't be compiled here: AbilityExecutor, DateALiveMod, SpiritFormEvents, SpiritAbilities,
  KeybindHandler and ZafkielGunItem. Their changes are small and mechanical and were checked by reading. If the build shows
  an error, send it to me.
- **Not run in game:** how it feels, and the balance, still need a real build.

## Things to check in game

1. Become a spirit: the HUD shows Lv 1 and your Reiryoku is lower. The ability wheel has your two starting skills. Press K.
2. Use skills and watch the experience grow. At level 2 or more, learn a skill and buy an upgrade.
3. `/spirit level 10`, then `/spirit level 50`: the shoes appear, then the crown.
4. Take hits until the dress tears, and watch it mend.
5. Run out of Reiryoku and cast anyway. Keep going past 90% instability (in a test world: craters).
6. `/gamerule spiritProgression false`: everything at once.
