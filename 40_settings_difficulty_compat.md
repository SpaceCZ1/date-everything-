# Date A Live: settings screen, difficulty presets and other mods

This round adds three things:

- **A settings screen for operators.** It has a matching command and works with Configured.
- **Difficulty presets.** They sit on top of your settings and change none of them.
- **A compatibility layer.** It keeps the AST, DEM and the Spirits a match for players that other mods made stronger. It works
  with any mod's attributes, has a deeper bridge for Tensura: Reincarnated, and lets add-ons plug in their own.

The manual gets a tenth chapter about all of this.

## The settings screen

**/datealive settings** opens it for anyone. Only operators can change anything, and so can the host of a single-player world
(no cheats needed). Everyone else sees every value but can't change it.

- **Difficulty:** the four presets as buttons. For each of the eight categories it shows the preset's share, your own
  adjustment, and what that comes to. Harder shares are red; easier ones are green.
- **Other mods:** what the server found, on the left:
  - power scaling
  - the listed attributes, and any line that can't be read
  - each bridge (Tensura on, or not installed)
  - each player's power and what enemies get against her

  On the right are the `[compat]` and `[tensura]` settings.
- **All settings:** every server setting (1,292), by section, with a search box. Search matches names first, then comments.

How to change a value:

- Click a switch to flip it, or a choice to move to the next one.
- Click anything else to type a new value in place. Enter saves and Escape cancels. Numbers can have separators
  (`1,000` or `1_000`).
- **↺** puts a setting back to its default. Changed settings show in gold.
- Hover a setting to see its comment, default, range and path.

What happens when you change one:

1. The server checks the value: its kind, its range, and what the setting's spec allows (a list of Spirits, say).
2. It saves the value to the server file. That's the world's `serverconfig/datealive-server.toml`.
3. Every player gets the change at once. Enemies already in the world change to match.
4. If the value is wrong, you get a message saying why, and nothing changes.

The screen and the command only ever touch the server file, never `datealive-common.toml` with the AI's keys.

### Commands

| Command | Who | What |
|---|---|---|
| `/datealive settings` | anyone | the screen |
| `/datealive config get <setting>` | operators | its value, default, range and comment |
| `/datealive config set <setting> <value>` | operators | changes it (the same checks as the screen) |
| `/datealive config reset <setting>` | operators | back to its default |
| `/datealive config find <words>` | operators | settings whose name or comment has every word (up to 20) |
| `/datealive difficulty` | operators | the preset and each category's share |
| `/datealive difficulty <preset>` | operators | story, normal, hard or nightmare |
| `/datealive compat` | operators | what the Other mods tab shows |

Setting names tab-complete (`difficulty.preset`, `ast.raidThreshold`, ...).

### With Configured, and NeoForge's own screen

- **With Configured installed,** its screen lists all three settings files, as it does for every mod.
- **Without it,** the Config button in the Mods list opens NeoForge's own settings screen. This mod registers that screen only
  when Configured isn't there, so the two never get in each other's way.
- **Names:** every setting and section has a readable name in the language file (1,086 of them, as
  `datealive.configuration.<name>`). Both screens look right: "Raid threshold", not `raidThreshold`.

Both of those screens show your own computer's files, including `datealive-common.toml` with your AI key. They never send it
anywhere, but keep it in mind if you stream.

## Difficulty presets

A preset is a layer on top: no other setting changes. Each category gets the preset's share of whatever its own settings
say. Normal changes nothing.

| Category | Story | Normal | Hard | Nightmare | What it covers |
|---|---|---|---|---|---|
| Enemy health | 70% | 100% | 150% | 250% | AST soldiers, Bandersnatch, Nibelcol, DEM Adepti, Isaac Westcott, Spirits not sealed to anyone, Demon Kings |
| Enemy damage | 60% | 100% | 140% | 200% | what those deal to players |
| Skill costs | 75% | 100% | 115% | 130% | the Reiryoku a Spirit's skills cost |
| Recharge times | 75% | 100% | 110% | 125% | how long a Spirit's skills take to recharge |
| Affection gained | 150% | 100% | 85% | 70% | talks (written and AI), gifts, dates, a raid won. Losses stay as they are. |
| Experience | 150% | 100% | 85% | 70% | Spirit and Wizard experience |
| AST & DEM attention | 60% | 100% | 130% | 170% | how fast the AST alert and DEM Threat rise |
| Space hazards | 50% | 100% | 140% | 200% | vacuum and solar flare damage |

- **Your adjustments:** each category also has an adjustment of its own, in percent. For example, Hard with an enemy health
  adjustment of 80 gives enemies 120% health. The result always stays between 10% and 1000%.
- **Never zero:** a gain stays at least 1, and a cost or time never drops to nothing.
- **Enemy health** is set as the enemy appears. An enemy already in the world changes at once when the settings change (on the
  screen, by command, in the file, or in Configured), and stays as hurt as it was. A Spirit sealed to someone is no enemy, so
  sealing her takes the difficulty's health off.

## Power scaling (any mod)

Other mods can make a player far stronger than this mod expects: a demon lord, gear from a magic mod, big attribute boosts.
Power scaling keeps this mod's enemies a match.

**Power** compares a player with one in full diamond holding a diamond sword, who counts as 1. It looks at two things:

- **what she deals:** her attack damage
- **what she can take:** her health, with her armor and armor toughness

Other mods count in three ways:

- through those same attributes, which most gear and buffs change
- through the attributes listed in `extraAttributes`
- through their own bridges (Tensura's EP)

| Mode | Enemies |
|---|---|
| **Auto** (default) | stronger only against players past `threshold` (150%), by how far past. Without such mods, nothing changes. |
| **Always** | by her power both ways, from `minPercent` (50%) to `maxPercent` (500%) |
| **Off** | never scaled |

- **Health:** an enemy gets it when it appears, measured against the strongest player within 48 blocks. It keeps it after
  that, even when its chunk loads again.
- **Damage:** measured against the player it hits.
- **Both:** the preset's share applies on top.

**Any mod's attributes:** list them in `[compat] extraAttributes` as `namespace:attribute=weight`. Each point of the attribute
adds the weight to her multiplier. For example, `examplemod:max_mana=0.001` makes 1,000 mana twice as strong. Players without
the attribute are skipped, and a line that can't be read shows in `/datealive compat`.

## Tensura: Reincarnated

This only does anything when Tensura is installed. You can switch it off with `[tensura] enabled`.

- **EP is power:** a player's max EP past 20,000 (`epBaseline`) counts toward her power, by the square root of how far past.
  Four times the EP makes her twice as strong.
- **EP for this mod's creatures:** they get EP when they appear, so Tensura counts them like its own monsters. Each one gets it
  once, and it's saved on the creature.

  | Creature | EP |
  |---|---|
  | Nibelcol | 2,000 |
  | AST soldier | 3,000 |
  | Bandersnatch | 6,000 |
  | Adeptus | 40,000 |
  | Spirit | 250,000 |
  | Demon King | 600,000 |
  | Westcott | 1,500,000 |

- **Magicules for Reiryoku:** a Spirit or Shido short of Reiryoku pays the rest with magicules (20 for each Reiryoku) before
  overdrawing. The overdraw only covers what's still missing.
- **True Demon Lords and True Heroes** draw the AST's and DEM's attention 150% as fast.

**No build changes:** the bridge finds Tensura's classes by name when Tensura is there, so your `build.gradle` doesn't need
Tensura. It was written for Tensura 2.0.1.5 and ManasCore 4.0.0.2. A test checks that every method it uses is in those jars
(read with javap, never run).

If a later Tensura changes those methods, the bridge doesn't install, says so once in the log, and the game goes on without
it. If Tensura ever throws an error mid-game, the bridge switches itself off the same way.

## For other mods and add-ons

A mod with a power of its own can plug in:

```java
Compat.register(new Compat.PowerSource() {
    public String id() { return "mymod"; }
    public String name() { return "My Mod"; }
    public double multiplier(LivingEntity e) { return 1 + MyMod.mana(e) / 1000.0; }   // how much stronger (1: no different)
    public int cover(Player p, int shortBy) { return MyMod.payReiryoku(p, shortBy); }  // pay a Reiryoku shortfall
    public double attention(Player p) { return MyMod.isVillain(p) ? 1.5 : 1.0; }      // AST and DEM attention
});
```

Every method is optional. There's also:

- `coverable` (how much it *could* pay)
- `appeared` (one of this mod's creatures appeared)
- `describe` (lines for `/datealive compat`)

A source that throws is switched off and logged once. A source registered again with the same id replaces the old one.

## Settings

Three new sections in `datealive-server.toml`:

**`[difficulty]`**

| Setting | Default | What it does |
|---|---|---|
| `preset` | NORMAL | STORY, NORMAL, HARD or NIGHTMARE |
| `enemyHealth`, `enemyDamage`, `skillCost`, `cooldowns`, `affection`, `experience`, `attention`, `hazards` | 100 | each category's own adjustment on top of the preset, in percent |

**`[compat]`**

| Setting | Default | What it does |
|---|---|---|
| `mode` | AUTO | OFF, AUTO or ALWAYS |
| `baselineHealth`, `baselineAttack`, `baselineArmor` | 20, 7, 28 | a power-1 player (vanilla full diamond and a diamond sword) |
| `threshold` | 150 | on Auto: the power (percent) past which enemies scale |
| `minPercent`, `maxPercent` | 50, 500 | how far enemies can go (a maximum under 100 reads as 100) |
| `scaleHealth`, `scaleDamage` | true, true | which of the two scale with power |
| `range` | 48 | how near a player must be when an enemy appears |
| `extraAttributes` | (none) | other mods' attributes, as `namespace:attribute=weight` |

**`[tensura]`** (used only with Tensura installed)

| Setting | Default | What it does |
|---|---|---|
| `enabled` | true | false: this mod ignores Tensura |
| `powerFromEP`, `epBaseline` | true, 20000 | max EP counts toward power, past this |
| `giveEP` | true | this mod's creatures get EP when they appear |
| `astEP`, `bandersnatchEP`, `nibelcolEP`, `adeptusEP`, `spiritEP`, `demonKingEP`, `westcottEP` | as above | their EP |
| `magiculeBridge`, `magiculesPerReiryoku` | true, 20 | magicules pay for a Reiryoku shortfall |
| `demonLordAttention` | 150 | a True Demon Lord's or True Hero's attention (percent) |

## The manual

- **A tenth chapter, Difficulty & Mods,** with five entries: Difficulty Presets, Power Scaling, Tensura: Reincarnated, Other
  Mods, and The Settings Screen. The current preset, the scaling and Tensura's numbers show live, in gold.
- **The Settings & Commands chapter** points to them, and lists `/datealive`.
- **The book is a little taller** (216 pixels instead of 204), so all ten chapters fit the contents page and each page holds
  16 lines. It still fits the smallest game window.

## Fixed along the way

- **The manual drew the blurred background twice a frame.** That was my mistake last round: it called `renderBackground` and
  then `super.render`, which draws it again in 1.21. At the least, that blurs and darkens the book itself. The note in
  `ConversationScreen` from an earlier round says it crashes the game. It's drawn once now.
  - The Bunker Kit screen did the same, and is fixed the same way.
  - Four machine screens drew their background twice too: the AST Fabricator, the Reiryoku Extractor, the Blueprint Restorer
    and the Prototype Workshop. That's an old 1.20 habit, and it only darkened them twice. They're fixed as well.
  - A check over the whole project now catches any window that does this.

## Install

1. Copy `src/` over your project.
2. Run `gradlew build`. Nothing else is needed, including for Tensura.

The new `[difficulty]`, `[compat]` and `[tensura]` settings are added with their defaults. With the defaults, nothing in your
game changes:

- the preset is Normal
- Auto scaling only starts past 150% power
- the Tensura settings do nothing without Tensura

### What's in it

- **New code (13 files):**
  - `Difficulty`: the presets, categories and limits. Plain Java, so it's tested without the game.
  - `PowerScale`: power, how enemies scale, other mods' attributes, EP and magicules. Plain Java.
  - `ConfigEdit`: the settings as the screen and command read them: kinds, typed values, names, search. Plain Java.
  - `DifficultyService`: enemy health and damage, space hazards, updating enemies when the settings change
  - `Compat`: power from every mod, the bridges, `/datealive compat`'s lines
  - `TensuraBridge`: Tensura (found by name, only when installed)
  - `SettingsIndex`: every server setting, read from the server file's own spec
  - `SettingsService`: checking, saving and sending a change; who may; the command
  - `OpenSettingsPayload`, `SetSettingPayload`, `SettingChangedPayload`: the network messages
  - `SettingsClient`: the client's side, and the Mods list's Config button (client only)
  - `SettingsScreen`: the screen (client only)
- **Changed code (20 files):**
  - `DateALiveMod`: the reload listener, the bridges, the Config button
  - `DateALiveConfig`, `ConfigSplit`: the three new sections, in the server file
  - `KeybindHandler`: the three messages
  - the hooks:
    - `SpiritProgress`: skill costs, recharge, experience, magicules before overdraw
    - `WizardProgress`: experience
    - `AstRaidService`, `DemRaidService`: attention, and affection for a raid won
    - `DateService`, `TalkService`, `ConversationService`, `ProcessGiftPayload`: affection
    - `DatingAndSealingSystem`: sealing takes the difficulty's health off
  - `ManualBook`: a choice shown in words ("Hard")
  - `ManualScreen`: the taller book; the background drawn once
  - `BunkerScreen`, `AstFabricatorScreen`, `ReiryokuExtractorScreen`, `RestorerScreen`, `WorkshopScreen`: the background drawn
    once
- **Resources:**
  - the manual's pages (book.json and all 70 entries: 5 new, 2 changed)
  - the language file (1,093 new lines: a name for every setting and section, and the files' titles)

## Testing

- **New checks: 2,270**
  - **Plain Java (1,994):**
    - every preset's share for every category
    - adjustments, the 10% and 1000% limits, gains, costs and times
    - power: a vanilla player is 1, then attack, health and armor
    - each mode, and odd settings (a maximum under 100, a threshold of 0)
    - other mods' attributes and the lines that can't be read
    - EP and magicules
    - every kind of setting typed in, and what's wrong with a bad one
    - how values are shown and edited (and read back the same)
    - names, search
    - the three new sections, in the server file only
    - the language file: a name for every one of the 1,086 settings and sections, and no old line changed
    - the manual's new pages against the code's own numbers
    - every hook in the game, read as text
    - the payloads and who may change what
    - that the screen and command never touch the common file
    - Tensura only behind its bridge, and every method the bridge looks up checked against Tensura 2.0.1.5's jar
    - no window drawing its background twice
  - **The whole book through every round-36 check:** this round's book, with its tenth chapter, passes all 10,753 of last
    round's checks on the shipped book:
    - it reads cleanly
    - every link, item, recipe, setting and key is real
    - every item has its page
    - everything fits
  - **With the real classes (276):**
    - every server setting read from the spec, with its comment and range
    - a change checked, saved, sent to everyone, enemies updated, logged
    - refused for a player; allowed for an operator and a single-player host
    - the payloads, capped
    - the command's output
    - every kind of enemy, and what isn't one
    - health set as they appear, kept on load, kept as hurt as they were, never below 1
    - a sealed Spirit cleared
    - the strongest player near, spectators, range, each mode
    - damage to players only, by whoever caused it
    - space hazards
    - a settings reload on the server's thread
    - skill costs, recharge, affection and paying with another mod's power
    - sources replaced, broken ones switched off once
    - **the real Tensura bridge on a pretend Tensura:**
      - EP as power
      - magicules paying (and saved)
      - titles
      - EP given once
      - its switches
      - a Tensura without these classes
      - one that throws
    - **the screen:**
      - drawn once a frame, everything inside it
      - each tab, presets clicked
      - every kind of value changed by clicking or typing, wrong values refused before they're sent
      - Escape, scrolling, search, tooltips
      - someone who can only look
      - changes coming in (and not twice in single player)
    - the Config button with and without Configured
    - the manual's ten chapters on its contents
- **Planted bugs:** 140 deliberately planted bugs, all caught. They covered:
  - the presets, power, typed values and names
  - the settings files and the language file
  - enemy health and damage, the sources and the Tensura bridge
  - the index, service, payloads and screen
  - every hook in the game, the windows' backgrounds
  - the manual's new pages
- **Older checks:** all 31,743 checks in 57 suites still pass. Three older test files needed updating:
  - the settings-file split's checks learned the three new sections
  - last round's book checks take a chapter list, so they can check this round's book
  - two layout checks follow the taller book
- **Compiling:** the new and changed code compiles with no warnings against my stand-ins for Minecraft and NeoForge, with
  nothing of Tensura's on the class path. All 452 Java files in the finished project parse.

### What the tests and pictures found while I built it

- The All settings tab opened with Difficulty, Compat and Tensura off the bottom of the section list (they're the last
  sections). The list now scrolls to the open section.
- On Auto, a `maxPercent` under 100 would have made enemies *weaker* against strong players. It's read as 100 now.
- Tensura's EP settings were capped at a million, but Tensura's numbers run far higher. They're open now.
- My comment on `extraAttributes` said "twice as strong" for a weight that made it three times. The example is right now.
- Paying with magicules: the overdraw check counted the whole shortfall, not just what was still missing after the magicules.
  Fixed.
- A tooltip used a method only my stand-in text has, so it wouldn't have compiled in the real game. It uses the game's own
  tooltip drawing now, and a check makes sure.
- I first compiled the Tensura bridge against the Tensura jars. That would have made your build need Tensura too. It finds
  Tensura by name now. That also let the live tests run the real bridge on a pretend Tensura instead of only reading it.

## Pictures

Five pictures. They're drawn from the real screens' own drawing (every box, word and tooltip where the game puts them). The
letters are a stand-in font. The Other mods picture is the real bridge on the tests' pretend Tensura, with made-up numbers.

| Picture | Shows |
|---|---|
| `settings_1_difficulty.png` | Hard with two adjustments, and a row's tooltip |
| `settings_2_other_mods.png` | what the server found with Tensura installed, and the compat settings |
| `settings_3_all.png` | the `[tensura]` section with a tooltip, and a number being edited in place |
| `settings_4_search.png` | searching "raid", and what a player who isn't an operator sees |
| `manual_5_compat.png` | the manual's contents with ten chapters, the new chapter, and its first page |

## Things to check in game

1. As an operator, run `/datealive settings`. Pick Hard, then `/summon datealive:ast_soldier`. Its health should be 150% of
   before; `/data get entity` on it shows the `datealive:difficulty_health` modifier.
2. Set the enemy health adjustment to 80 and watch the soldier's health follow at once (120%).
3. As a player who isn't an operator: the screen opens, but nothing changes.
4. Edit `difficulty.preset` in `serverconfig/datealive-server.toml` while the world runs. Enemies follow (NeoForge reloads
   the file).
5. With Configured installed, its screen lists the three files with readable names. Without it, use Mods, then Date A Live,
   then Config.
6. Give yourself strength, for example `/attribute @s minecraft:generic.attack_damage base set 21` and
   `/attribute @s minecraft:generic.max_health base set 60` with diamond armor. `/datealive compat` should show power 3.0× and
   enemies 200%. A soldier summoned next to you has twice the health.
7. With Tensura:
   - `/datealive compat` says "Tensura: Reincarnated: on", with your EP and magicules.
   - An AST soldier has 3,000 EP in Tensura's own view.
   - As a Spirit, run out of Reiryoku and use a skill: magicules pay before health does.
   - As a True Demon Lord, the AST alert rises faster.
8. Open the manual: ten chapters on the contents. Difficulty Presets shows the current preset.
9. Open the manual and the Bunker Kit screen: the book and the window are sharp, not blurred behind themselves.
