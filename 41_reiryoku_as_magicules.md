# Date A Live: Reiryoku as Tensura's magicules

With Tensura: Reincarnated installed, this mod's Reiryoku stops being an energy of its own. It becomes Tensura's magicules:

- **One energy.** Skills, drains, refills and the Astral Dress all use Tensura's magicules. This mod's Reiryoku bar is hidden.
- **1 Reiryoku = 1,000 magicules.** Spirits are Demon Lord tier, as in the story.
- **A Spirit raises her max magicules** by her Reiryoku. Purified, she loses it again.
- **Tensura refills them,** with its own regen.
- **Tensura's menus say Reiryoku** where they said Magicule, and RP instead of MP.

Without Tensura nothing changes. Every part has a setting, and `reiryokuIsMagicules = false` puts everything back the way
round 37 had it.

## The rate: 1 Reiryoku = 1,000 magicules

You asked for more than 1:20 because Spirits are that strong in the story. At 1,000, a Spirit's 200 to 600 Reiryoku come to
200,000 to 600,000 magicules. Tensura's own Demon Lord race has 200,000 to 500,000, so a Spirit stands with them.

A Spirit's Reiryoku grows with her level, so her magicules grow too:

| Kurumi (400 Reiryoku) | Reiryoku | Magicules she gets |
|---|---|---|
| Level 1 (40%, `startReiryokuPercent`) | 160 | 160,000 |
| Level 50 (all of it, `fullReiryokuLevel`) | 400 | 400,000 |
| Level 50 with all 5 Capacity ranks (+40%) | 560 | 560,000 |

**A correction:** in my last message I said Kurumi starts around 400,000. That's wrong. She starts at 160,000 and reaches
400,000 at level 50, as above.

The other Spirits, at level 50: Tohka 200,000, Kotori, Yamai and Origami 250,000, Yoshino, Natsumi and Mukuro 300,000, Miku
350,000, Nia 500,000. The Demon Kings go up to Inverse Nia's 600,000.

Skill costs scale the same way. A skill that costs 20 Reiryoku costs 20,000 magicules.

The rate is the `reiryokuToMagicules` setting, so you can change it at any time.

## How it works

**Her max.** The magicules a Spirit gets are a permanent attribute modifier on Tensura's own `tensura:max_magicule`, named
`datealive:spirit_reiryoku`.

- It's added on top of what Tensura gives her, so her race, skills and training still count.
- It follows her Reiryoku once a second: a level up, a Capacity rank, a Spirit sealed.
- It comes off when she's purified, or when the setting is off.
- Shido gets his share of each Spirit he sealed (a quarter of hers), the same as his Reiryoku.

**Her magicules.** Everything that used Reiryoku now goes through one class (`ReiryokuPool`):

- **Skills and overdraw:** a skill's cost comes out of her magicules. When she's short, she overdraws with her health the same
  as before.
- **The Astral Dress:** its upkeep and repairs.
- **Camael's healing:** 5 Reiryoku (5,000 magicules) for each heal.
- **Drains:** Westcott's drain, and the Astral Dress keeping her alive in orbit, now take magicules.
- **Refills:** a full refill fills her magicules to her max. That's sealing (Shido's), the Resonance Ritual, a Sephira
  Crystal, Michael's Shifuru and creative mode.
- **Purification:** her max drops back, and any magicules over Tensura's own max are lost.

**Refilling.** Only Tensura refills her magicules (you picked that). This mod's own regen is off, and `ownRegen` turns it back
on next to Tensura's (each tick of it then gives 1,000 magicules).

**The bar.** This mod's Reiryoku bar is hidden, because Tensura shows the magicules itself.

**Power scaling.** A player's max EP still counts toward her power for the AST and DEM (round 37), but the magicules her
Spirit gave her don't. That's this mod's own power, so enemies aren't made stronger by it twice. In Tensura's own eyes, though,
she has a Demon Lord's EP.

**If Tensura fails.** If anything of Tensura's throws an error, the mod switches back to its own Reiryoku, says so once in the
log, and `/datealive compat` shows it.

**What `/datealive compat` and the Other mods tab show:** "Reiryoku: magicules (Tensura: Reincarnated), 1 Reiryoku = 1,000".

## Tensura's menus say Reiryoku

A built-in resource pack renames Magicule to Reiryoku in Tensura's text:

- Tensura's main menu ("Reiryoku: 105,060/160,060"), its commands, gamerules, skill descriptions, attribute names, effects
  (Reiryoku Regeneration, Reiryoku Poison), enchantments and death messages.
- Tensura's short name for it, MP, becomes RP.
- 59 lines in American English and 60 in British English. Tensura 2.0.1.5 ships only those two languages.

It's built from Tensura 2.0.1.5's own lines (read from its jar as data), with only the word changed. The pack is always on
when Tensura is installed, as you picked, and it sits on top of the other packs. It's in `resourcepacks/tensura_reiryoku`
inside the mod.

Two things to know:

- **It's always on, even with `reiryokuIsMagicules` off.** Resource packs load on your computer before the server's settings
  arrive, so the pack can't follow the setting. With the setting off, Tensura's menus still say Reiryoku.
- **A later Tensura** with new lines that say Magicule keeps those lines as they are until the pack is rebuilt.

## Renamed: the rate's setting

Round 37's `magiculesPerReiryoku` (20) is now `reiryokuToMagicules` (1,000).

The setting means something else now, and a server file from round 37 already has `magiculesPerReiryoku = 20` written in it.
NeoForge keeps a value that's already in the file, so that world would have stayed at 20: Kurumi would have had 3,200
magicules. Under the new name, every file gets 1,000, and NeoForge drops the old line.

The magicule bridge from round 37 uses the same rate, but it only runs when `reiryokuIsMagicules` is off. Paying a 10-Reiryoku
shortfall then costs 10,000 magicules, not 200. To get round 37's cheaper bridge back, set the rate to 20.

## Settings

The `[tensura]` section of `datealive-server.toml` has four new settings, and one renamed:

| Setting | Default | What it does |
|---|---|---|
| `reiryokuIsMagicules` | true | Reiryoku is Tensura's magicules. false: this mod keeps its own Reiryoku, as in round 37. |
| `reiryokuToMagicules` | 1000 | How many magicules 1 Reiryoku is. Also the bridge's rate. (Round 37's `magiculesPerReiryoku`.) |
| `spiritMagicules` | true | A Spirit's Reiryoku raises her max magicules by as much. false: her magicules are Tensura's alone. |
| `ownRegen` | false | This mod's Reiryoku regen fills the magicules too, on top of Tensura's. |
| `magiculeBridge` | true | Only when `reiryokuIsMagicules` is off: magicules pay a Reiryoku shortfall before overdrawing. |

They're on the settings screen (All settings, Tensura) and work with `/datealive config set`.

**Names:** Reiryoku, Spirit, Shido, Westcott, Angel, Tensura and Sephira are now capitalized in settings' names everywhere:
"Drain Reiryoku", "XP per Spirit kill". Eleven older names changed only in that.

## The manual

- **The Tensura: Reincarnated entry is rewritten** in four pages: Reiryoku as magicules, a Spirit's magicules, EP and power,
  and this mod's creatures. Its numbers show live, in gold.
- **The Reiryoku entry** points to it.

## Install

1. Copy `src/` over your project.
2. Run `gradlew build`. Nothing of Tensura's is needed to build, as before.

Without Tensura, nothing in your game changes.

### What's in it

- **New code (1 file):** `ReiryokuPool`: where Reiryoku is read and changed, this mod's own or another mod's energy; a
  Spirit's max magicules; the rename pack.
- **Changed code (17 files):**
  - `Compat`: another mod's energy as Reiryoku (`Compat.Pool`), switched off if it fails
  - `TensuraBridge`: Tensura's magicules as Reiryoku, and her max as an attribute modifier
  - `PowerScale`: the rate's arithmetic; the new settings
  - `DateALiveConfig`: the new settings and the renamed one
  - `ConfigEdit`: names capitalized
  - `DateALiveMod`: adds the rename pack
  - `ReiryokuHud`: the bar hidden
  - `SpiritProgress`, `SpiritFormEvents`, `SpiritStats`: costs, overdraw, the Astral Dress, regen, Camael's healing, her max
  - `AbilityExecutor`, `DatingAndSealingSystem`, `ResonanceRitualEvents`, `SephiraCrystalItem`: refills
  - `PurificationSealItem`: purification
  - `OrbitLifeService`, `WestcottEntity`: drains
- **Resources:**
  - the rename pack (`resourcepacks/tensura_reiryoku`: `pack.mcmeta` and two language files)
  - the manual (two entries changed)
  - the language file (four new names, one gone, eleven capitalized)

## Testing

- **New checks: 2,498**
  - **Plain Java and the files (2,439):**
    - the rate both ways, for every rate and amount: whole Reiryoku read back exactly, a change taking only the difference,
      never below zero, no overflow, nonsense amounts
    - the settings: defaults, order, comments, and round 37's name gone from the spec and the language file
    - names capitalized, acronyms kept
    - nothing reads or changes Reiryoku but `ReiryokuPool`, and every place that did goes through it
    - the bridge: the pool only when on, the modifier, the power exclusion, the old bridge only when off
    - every method the bridge looks up, against Tensura 2.0.1.5's jar (read with javap, never run)
    - the rename pack against Tensura's own English lines: every line with Magicule in it and nothing else, only the word
      changed, MP to RP, pack format 34
    - the manual's entry against the settings, and the language file
  - **With the real classes (59), the real bridge on a pretend Tensura:**
    - her own Reiryoku without Tensura, and with the setting off
    - skills, drains and refills using magicules, and purification taking her Spirit's away
    - her max following her Reiryoku, Shido's share, the modifier coming off
    - each setting, the rate changed while she plays
    - power without the Spirit's magicules
    - a Tensura that throws: back to this mod's Reiryoku, once
    - the bar hidden, the pack added only with Tensura and only for the client
- **Planted bugs:** 63 deliberately planted bugs, all caught. They covered the rate, the names, the settings, the pool and each
  place that uses it, the bridge, the bar, the rename pack and the manual.
- **Older checks:** all 34,022 older checks in 59 suites pass. Round 37's tests were updated for the new rate and settings.
- **Compiling:** the new and changed code compiles against my stand-ins for Minecraft and NeoForge, with nothing of Tensura's
  on the class path. All 453 Java files in the finished project parse.

### What the tests and pictures found while I built it

- **The rate's old name.** A world that ran round 37 would have kept 20 magicules per Reiryoku. The setting is renamed, as
  above.
- **The manual's Tensura entry** ran to seven pages. It's four now.
- **Capitalized names:** my first pass only added the new names, so the older names kept their small letters in the language
  file. They're updated now.
- **A comment** ended up above the wrong line when I added the names list. A project-wide check caught it.

## Pictures

Three pictures, drawn from the real screens' own drawing. The letters are a stand-in font. They show the real bridge on the
tests' pretend Tensura, so the numbers are made up.

| Picture | Shows |
|---|---|
| `tensura_1_settings.png` | the `[tensura]` section on the settings screen, hovering the rate |
| `tensura_2_compat.png` | the Other mods tab: Reiryoku as magicules, and Kurumi's 160,000 extra |
| `tensura_3_manual.png` | the manual's rewritten Tensura entry, all four pages |

## Things to check in game

1. With Tensura, become Kurumi. Tensura's main menu should say Reiryoku (and RP), and her max should be about 160,000 more
   than before. This mod's Reiryoku bar is gone.
2. Use a skill. Tensura's Reiryoku drops by the skill's cost times 1,000.
3. **Refill speed:** Tensura refills magicules by the area you're in. Check how long 160,000 takes. If it's too slow, turn on
   `ownRegen`, or lower `reiryokuToMagicules`.
4. Purify her (Purification Seal). Her max drops back.
5. Run `/datealive compat`. It shows "Reiryoku: magicules (Tensura: Reincarnated), 1 Reiryoku = 1,000".
6. In a world from round 37, `serverconfig/datealive-server.toml` should now have `reiryokuToMagicules = 1000` and no
   `magiculesPerReiryoku`.
7. Set `reiryokuIsMagicules` to false on the settings screen. Her max goes back to Tensura's own and this mod's bar comes back.
