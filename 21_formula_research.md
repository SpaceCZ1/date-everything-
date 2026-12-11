# Date A Live: formula research

Spirit Formulas are no longer crafted. They're researched:

1. Find a **Blank Formula** in a chest in a village, a ruin or an old archive.
2. Find a **Formula Blueprint** the same way. It's rarer.
3. Build a **Formula Lab** and give it power.
4. Put in the Blank Formula, the blueprint and the materials, then press **Research**.
5. Play the minigame: keep the Reiryoku steady until the formula is written.

The old recipe (8 diamonds around spirit ore) is off. A config switch can turn it back on.

## The Formula Lab

It's a 3x3x3 cube of **Lab Casing** with the **Formula Lab Console** in the middle of its front face. The console faces you, and
the lab goes behind it. The middle layer has a glass window in the middle of each other side, and the very middle of the cube is
an empty chamber.

```
  bottom layer     middle layer     top layer
    C C C            C G C            C C C      (back)
    C C C            G . G            C C C
    C C C            C K C            C C C      (front)
  C Lab Casing (22)   G any glass (3)   . empty   K the console
```

- **Recipes:**
  - 4 Lab Casing from 4 steel ingots, 4 iron ingots and a redstone:

    ```
    S I S
    I R I
    S I S
    ```

  - The console from steel, a glass pane, redstone, a comparator and a Lab Casing:

    ```
    S G S
    R C R
    S X S
    ```

  Both need an iron pickaxe or better.
- **Building it:** right-click the console. If anything is wrong, it says what (for example "4 Lab Casings missing") and marks
  the wrong spots with particles, like the Steel Blast Furnace.
- **Power:** it runs on Forge Energy, so the Coal Generator works, and so do other mods' cables. Power can go into the console
  or into any casing, while the lab is whole. One research needs 100,000 FE stored before it starts. It uses that power up
  evenly as the minigame runs, and a quick win leaves some over. The console holds 200,000 FE and takes up to 2,000 FE a tick.
- **The window:**
  - Slots for the Blank Formula, the blueprint, four materials and the finished formula. Empty slots show a faint picture of
    what goes there.
  - A power bar, with a yellow line at what one research needs.
  - What's in the way, in the order you'd fix it: the lab, the Blank Formula, the blueprint, the materials, the output, the
    power.
  - The materials list, each one green when it's there and red when it isn't.
  - Hoppers can put things in and take the finished formulas out.
- **Materials** (by default): 4 diamonds, 1 spirit ore and 2 steel ingots.
- **While it researches:** the console's screen lights up, and glyphs drift down into the chamber.

## The minigame

A gauge, a moving band and a needle:

- Hold **Space** or the **left mouse button** to raise the Reiryoku. Let go to lower it.
- Keep the needle inside the band. While it's inside, the formula fills in. Outside, it slips back.
- Two seconds in a row outside the band costs a heart of stability. You have four.
- The band drifts, rests, and narrows as the formula takes shape.
- The research's power runs down like a timer: two minutes at the most.
- Most researches take about half a minute.
- **Esc** asks before it lets you leave, because leaving gives the research up.

When it ends, the window shows how it went:

- **Success:** a Spirit Formula appears in the output slot. The blueprint goes back in its slot, and the "Written in Reiryoku"
  advancement is granted.
- **Failure:** the materials and the power the research used are lost. The Blank Formula and the blueprint go back in the
  lab, ready for another try.

**Fair play in multiplayer.** The server plays the same game from what your client sends, and decides on its own. A modified
client can't claim a win it didn't play, and it can't send a win faster than it could have been played.

**One researcher per lab.** Only the player who started a research can play it. A research fails when:

- that player gives up or logs out
- the server hears nothing from them for 15 seconds
- the lab breaks
- the console is broken
- the world closes mid-game

## Where to find them

| Chests | Blank Formula | Formula Blueprint |
|---|---|---|
| Villages (every village chest) | 10% | 2% |
| Ruins: desert and jungle temples, igloos, ruined portals, shipwrecks, buried treasure, ocean ruins, pillager outposts, dungeons, mineshafts | 15% | 5% |
| Old archives: strongholds, woodland mansions, ancient cities, end cities, trial chamber vaults | 25% | 12% |

The blueprint is kept after a research, so you only need one.

## Settings

**Gamerules** (per world):

- `formulaResearch` (true): the labs work.
- `formulaLoot` (true): chests can hold Blank Formulas and blueprints.
- `researchMinigame` (true): when false, a research just takes time and always succeeds.
- `researchDifficulty` (100): 50 is easy, 200 hard, 300 expert. It ranges from 25 to 300.

**Config** `[research]`:

| Setting | Default | What it does |
|---|---|---|
| `formulaCraftingRecipe` | false | the old recipe works too |
| `energyCost` | 100000 | FE one research needs |
| `energyCapacity` | 200000 | FE the console stores |
| `maxEnergyInput` | 2000 | FE per tick the console takes in |
| `materials` | `"4 minecraft:diamond"`, `"1 datealive:spirit_ore"`, `"2 datealive:steel_ingot"` | up to 4 kinds. A tag works too, like `"2 #c:ingots/iron"`. |
| `formulasPerResearch` | 1 | formulas a success makes |
| `blueprintUses` | 0 | researches a blueprint lasts. 0 means forever. |
| `failureLoses` | MATERIALS | what a failure costs: NOTHING, MATERIALS, MATERIALS_AND_BLANK or EVERYTHING |
| `autoResearchSeconds` | 60 | how long a research takes when the minigame gamerule is off |
| `inputTimeoutSeconds` | 15 | how long the server waits to hear from a player before the research counts as given up |

**`[research.minigame]`**, in ticks (20 = a second), on a 0-1000 gauge:

| Setting | Default |
|---|---|
| `goalTicks` | 500 |
| `timeLimitTicks` | 2400 |
| `hearts` | 4 |
| `ticksOutsidePerHeart` | 40 |
| `progressLossPercent` | 50 |
| `bandWidth` | 180 |
| `bandShrinkPercent` | 30 |
| `bandSpeed` | 6 |
| `bandRestMin` | 10 |
| `bandRestMax` | 40 |
| `needleLift` | 1 |
| `needleFall` | 1 |
| `needleMaxSpeed` | 16 |

**`[research.loot]`**: for each group (`village`, `ruins`, `archives`):

- `…Tables`: the loot tables. A name ending in `*` covers everything that starts with it, and an empty list turns the group off.
- `…BlankChance` and `…BlueprintChance`, in percent.

## Install

1. Copy `src/` over your project.
2. Run `gradlew build`.

There's nothing to delete. This replaces your `data/datealive/recipe/spirit_formula.json` with the same recipe plus a condition,
so it only loads when `formulaCraftingRecipe` is true.

### What's in it

- **New code (20 files):**
  - Plain Java, testable on its own:
    - `FormulaWave`: the minigame
    - `WaveSession`: the server's replay of it
    - `WaveRecorder`: the player's side
    - `FormulaLabShape`: the lab's shape
    - `ResearchMaterials`, `ResearchLoot` and `FormulaResearch`: the materials, the loot and the rules
  - The blocks and items: `FormulaLabConsoleBlock`, `FormulaLabConsoleBlockEntity`, `BlankFormulaItem` and
    `FormulaBlueprintItem`.
  - The screens: `FormulaLabMenu`, `FormulaLabScreen`, `FormulaWaveScreen` and `FormulaLabClient`.
  - Three network messages: `WaveStartPayload`, `WaveInputPayload` and `WaveResultPayload`.
  - `ResearchLootModifier`: puts the items in chests.
  - `ConfigCondition`: the switch on the old recipe.
- **Changed code:**
  - `DateALiveMod`: the blocks, items, gamerules, power and the loot modifier
  - `DateALiveConfig`: `[research]`
  - `KeybindHandler`: the three messages
  - `ModAdvancements`
- **Resources:**
  - textures and models for both blocks and both items, with block states and loot tables
  - the two recipes, plus the conditional `spirit_formula.json`
  - pickaxe tags
  - the loot modifier files
  - two advancements: "An Unwritten Formula" (find a Blank Formula) and "Written in Reiryoku" (research a formula)
  - 16 new lines in the language file

## Pictures

These are my mocks, not screenshots.

- `formula_lab.png`: the lab built, with the mod's new textures, and its three layers.
- `formula_research_screens.png`: the console's window and the minigame. Both use the screens' own sizes and colours, at
  GUI scale 2.

## Testing

- **New checks:** 662 new checks.
  - The minigame:
    - every rule (the needle, hearts, power, progress, the narrowing band, difficulty)
    - it plays the same from the same seed
    - test players: one who reacts a quarter-second late wins at difficulty 100 in about half a minute; 200 is harder,
      300 is harder still but winnable; never pressing, holding the button down and mashing all lose
  - The server's replay:
    - it matches the player's game in 60 played games
    - it refuses gaps, jumbles, too much at once and anything faster than real time
  - The lab:
    - its shape for every facing
    - finding the console from each casing
    - the materials, the loot groups and chances
    - the status order, and that every line fits the window
  - On a stand-in world, with the real console and screens:
    - building it
    - power through every casing
    - the window and its button
    - a win, a loss, every `failureLoses` choice, cheats, quitting, silence, logging out, a breaking lab and console
    - the research on its own
    - saving and loading mid-research
    - blueprint wear
    - hoppers
    - the loot rates
    - the recipe switch
    - the minigame screen played to the end, and its result
- **Planted bugs:** 77 deliberately planted bugs were all caught.
- **Older checks:** all the earlier suites still pass.
- **Compiling:**
  - Everything new compiles cleanly against my stand-ins for Minecraft and NeoForge.
  - `DateALiveMod` is checked by reading it, as before.
  - The mocks turned up one real problem, which is fixed: the window's materials list ran under the button.
- **Not run in game:** it still needs a real build.

## Things to check in game

1. Craft the casings and the console, build the lab, and right-click with one casing missing. It should be marked.
2. Put a Coal Generator against any casing. The console's power should rise.
3. Fill it and press Research. Play the minigame and win: a Spirit Formula, and the blueprint back.
4. Try again and let go of everything. You should lose the materials and get the Blank Formula and the blueprint back.
5. Press Esc mid-game. It should ask first.
6. Open village chests with `/loot` or by exploring. A Blank Formula shows up about one chest in ten.
7. `/gamerule researchMinigame false`: a research now just takes a minute.
8. The crafting table should no longer make a Spirit Formula from diamonds and spirit ore.
