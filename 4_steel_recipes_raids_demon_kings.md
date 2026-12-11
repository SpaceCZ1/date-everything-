# Date A Live: steel furnace, recipes, date events, AST raids, Demon Kings

## Install

1. Copy `src/` over your project. New files are added and changed files are replaced.
2. `en_us.json` gets two new lines (the Steel Blast Furnace block and item). Use the zip's file, or add these two lines:
   `"block.datealive.steel_blast_furnace": "Steel Blast Furnace"` and `"item.datealive.steel_blast_furnace": "Steel Blast Furnace"`.
3. The zip also adds recipes, loot tables and mining tags under `src/main/resources/data/`. If you already have some of these files:
   - Your `pickaxe.json` and `needs_diamond_tool.json` are replaced. The new ones still include `spirit_ore`, plus every other mod block.
   - The loot tables only make each block drop itself. If yours do something special, keep yours.
4. Start the game once. `config/datealive-common.toml` gets the new sections below, and your settings are kept.

## Steel Blast Furnace

Craft the controller from bricks, iron and a vanilla blast furnace:

```
B I B      B = Bricks (block)
I F I      I = Iron Ingot
B B B      F = Blast Furnace
```

Place the controller facing you. Then build a 3x3x3 cube of **bricks** behind it, with the controller in the middle of the front face:

```
bottom layer     middle layer     top layer
  B B B            B B B            B B B     (back)
  B B B            B . B            B . B
  B B B            B C B            B B B     (front)
```

`.` must stay empty: the inside, and the chimney hole on top.

- Right-click the controller to open it. If something is wrong, the bad spots are marked with particles (angry faces where a brick is missing, smoke where something blocks the inside).
- **1 iron ingot + 1 coal or charcoal = 1 steel ingot** (15 seconds).
- Fuel: coal, charcoal or a block of coal. One piece of coal is enough for 5 ingots.
- While it burns, the controller glows, fire burns inside and smoke rises from the chimney.
- Hoppers can fill it. Coal goes into the coal slot first, then the fuel slot. Hoppers can only pull steel out.
- Steel is only made here. There is no plain furnace recipe for it.

## New recipes

| Item | Made from |
|---|---|
| Steel Block | 9 steel ingots (and back to 9 ingots) |
| Coal Generator | 7 steel ingots, a furnace, redstone |
| AST Fabricator | 5 steel blocks, a diamond, 2 redstone blocks, a crafting table |
| AST Radio | 5 steel ingots, redstone, a lightning rod |
| Crystal Radar | 4 steel ingots, 3 glass panes, a compass, an amethyst shard |
| Resonance Core | 4 amethyst blocks, 4 diamonds, spirit ore |

The AST Radar block stays loot from AST tents. The mining tags also fix an old bug: in the files you shared, only spirit ore was marked as a pickaxe block, so steel blocks and the machines dropped nothing when mined.

## Date events

Most dates (75%), a few seconds after you arrive, something happens. You have to deal with it before the date talk:

- **A wish:** she would love something sweet, a flower, something warm to eat, or something shiny. Right-click her holding it.
- **Monsters:** 3 or 4 show up (4 at night). Beat them all.
- **Stay a while:** she wants to watch the stars, listen to the rain, and so on. Stay within 6 blocks of her for 45 seconds.
- **Her lost ribbon:** it lies somewhere nearby and glows through walls. Pick it up and give it back.

Doing it well adds +5 to the date bonus, and she keeps it as a memory. Failing takes 3 off. The action bar shows the task and the time left. Her memories appear in the Spirit Journal, and her AI remembers them in later talks. Winning against an AST raid and being brought back from despair also become memories.

## The AST hunt your spirits

The Spirit Journal (J) shows your **AST alert** at the top. It rises when you:

- transform (+4)
- use spirit powers (+1, at most +6 a minute)
- seal a spirit (+10)
- are near a spacequake (+15)
- are near a Demon King appearing (+20)
- kill AST soldiers (+3)

It drops by 1 every minute. At 40% the AST notice you (a radio message).

At 70%, if one of your sealed spirits is near you in the Overworld, they warn you over the radio. 30 seconds later, a strike team of 2 to 6 AST wizards drops on her. A boss bar shows how many are left.

- **Beat them all:** she is grateful (+5 affection and a memory), you salvage 2 to 4 steel, and the alert falls by 40.
- **Hold out 5 minutes:** they give up and fly off. The alert falls by 15.
- **She falls:** despair takes her and she becomes a Demon King.

There are at least 20 minutes between raids.

## Demon Kings (inverse spirits)

- **Every spirit can now fall into despair.** It happens when she dies while sealed to you, when you die in front of her, or when her affection drops to -50. Sandalphon, Metatron, Rasiel and Zafkiel still turn into their own inverse forms. Every other spirit keeps her angel but becomes a Demon King: 50% more health and damage, a dark aura, and Darkness on everyone near her while she fights.
- She won't listen while she rages. Beat her: she doesn't die the first time. She kneels, broken, for 60 seconds.
- **Talk to her then** (right-click, Talk). This is the rescue talk. With AI on, she knows why she fell. With 2 or more good answers (more good than bad), and as long as she doesn't walk out, you reach her: she comes back to herself and is sealed to you again.
- If your words fail, she gets up and fights. Beat her again and try once more. If you strike her while she kneels, she dies for good (and may drop her crystal).
- Zafkiel's time reversal and the old way (raise her affection to 100 and seal her) also bring back every Demon King now. Before, sealing could only purify Nahemah and Satan, not Beelzebub or Lucifugus.

## Config (`config/datealive-common.toml`)

```toml
[dates]
eventChance = 75          # percent of dates with an event
eventBonus = 5
eventPenalty = 3

[ast]
raids = true
raidThreshold = 70
decayPerMinute = 1
raidCooldownMinutes = 20
raidMinutes = 5

[inverse]
everySpiritCanInvert = true   # false = only the four with a canon inverse form
brokenSeconds = 60
goodAnswersNeeded = 2
```

## Worth checking in game

These can't be tested outside Minecraft:

- The furnace controller's model (it uses the vanilla blast furnace textures) and that its front faces you when placed.
- A beaten Demon King kneeling (the crouch pose).
- The AST strike team dropping from the sky.
