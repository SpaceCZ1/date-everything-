# Date A Live: AST squads, capture and camps, Fraxinus, spacequake warnings, Spirit Beds

## Install

1. Copy `src/` over your project. New files are added and changed files are replaced.
2. `en_us.json` is included (it has the two new Spirit Bed lines). If you edited yours, add just these two lines instead:
   `"block.datealive.spirit_bed": "Spirit Bed"` and `"item.datealive.spirit_bed": "Spirit Bed"`.
3. New resources for the Spirit Bed: blockstate, block and item models (vanilla textures, nothing to draw), a recipe, a loot table and
   `data/minecraft/tags/block/mineable/axe.json`.
4. Start the game once. `config/datealive-common.toml` gets the new settings below, and your settings are kept.

Changed files from earlier rounds: `AstSoldierEntity`, `SpiritEntity`, `SpacequakeEvents`, `DateALiveMod`, `KeybindHandler`,
`DatingAndSealingSystem`, `TalkService`, `SummonService`, `AstRaidService`, `AstAlert`, `SpiritLines`, `DateALiveConfig`, the
conversation window files and the Spirit Journal files.

## AST squads

Raid strike teams and the AST that drop on spacequakes now fight as a team.

| Role | What it does |
|---|---|
| Captain | Leads. Medium range. Calls for backup. |
| Sniper | Keeps far away and high up. A red aiming line and a tone 1 second before each shot. |
| Bombardier | A lock-on tone, then a volley of 3 missiles. Only fires while the target stands still, so keep moving. |
| Vanguard | Charges in with a blade. Turns on you for a few seconds if you hit the squad. |

- They circle the target in a slow ring and all shoot the same target.
- Badly hurt members (30% health) fall back to the Captain for 8 seconds. The Captain never does.
- When half of them are down and the Captain is alive, the Captain calls for backup once. 1 to 3 more arrive 10 seconds later.
- If the Captain dies, each member may panic and fly away.
- At AST alert 80% one member is an **Elite** (gold name), at 95% two. Elites have a Realizer shield that soaks 30 damage. It comes
  back once, at half strength, 15 seconds after it breaks.
- Radio chatter appears in speech bubbles over their heads ("Focus fire!", "Missiles away!", "The Captain's down!").
- No shot comes without its warning.

## Capture and the AST camp

(Setting `ast.capture`, on by default.)

1. When a raid's target drops to 30% health, the AST put a **containment field** on her. She can't move or be hurt. You get 10 seconds:
   hit her to break it (strength 40; your hits go into the field). The squad holds its ring and stops shooting while the field is up.
2. If the field closes, they take her to a **field camp 300 to 500 blocks away**. You get a radio intercept with the X and Z coordinates
   and the direction. The Spirit Journal shows "Held by the AST" and the camp's coordinates. She can't be summoned.
3. The camp is a cell of iron bars with an **AST Radar Array on the roof as the lock**, sea lanterns at the corners and 4 guards.
   The guards attack anyone who comes within 24 blocks, except players in creative mode. "Intruder at the perimeter!"
4. Break the lock (it needs a pickaxe). She is free: +10 affection, a shared memory, and she follows you.

A raid that ends this way counts as "captured" (alert −30). Camps and guards survive a restart.

## Ask Fraxinus

A **✦ Ask Fraxinus** button in the talk window's header. One hint per talk by default.

- **Scripted talks:** Fraxinus points at one of the three answers (it gets a ✦). Usually it's Reine, and she's right.
  25% of the time Kannazuki grabs the microphone, and his pick is the bad answer.
- **AI talks:** your AI reads the conversation so far and writes one short piece of advice, in Reine's voice, or in Kannazuki's
  terrible-advice voice. If the AI can't be reached, the crew still says a stock line.

## Spacequake warnings

- Everyone within 160 blocks of a coming spacequake gets a red countdown bar:
  `Spacequake in 0:23 · 85 m north-east`. Inside the 50-block blast zone it adds `· GET TO A SHELTER`.
- **Personal shelter:** stand within 6 blocks of your Spacequake Shelter block when it goes off, and the blast can't hurt you.
  (The shelter still stops the destruction when it's near the centre, as before.)
- The air tears with portal particles in the last 30 seconds.

## Spirit Bed

```
P A P      P = Pink Wool, A = Amethyst Shard
  B        B = any bed
```

Place it, then right-click it:

- **Who lives here:** pick one of your sealed spirits. She appears at the bed if she was far away. (She must be loaded: summon her first
  if she isn't.) "Move out" frees the bed.
- **Wander area:** − and + buttons, 4 to 32 blocks (default 12).
- **Her jobs here:** each of her 3 jobs, and whether her area allows it (green ✔ or red ✘ with the reason).
- **Send her home**, when she's out with you.

Put a **chest next to the bed** (touching it on any side; a barrel or anything with an inventory works too). Everything she makes goes
in there. When it's full she stops for 30 seconds, and a harvest that didn't fit drops by the bed.

Every spirit gets **3 random jobs**. She does every one her area allows, 2 minutes each in turn. Farming, guarding and animal care
really happen. The others are simulated: she works at a matching spot, and every 60 seconds (`home.workSeconds`) something lands in
the chest.

| Job | Her area needs | What she does |
|---|---|---|
| Farming | planted crops | Harvests ripe crops and replants them |
| Guarding | nothing | Goes after monsters in her area |
| Animal care | 2+ farm animals | Shears sheep (wool), collects eggs, breeds pairs (until there are 12 of a kind) |
| Cooking | a furnace, smoker or campfire | Cooks the raw meat, fish, potatoes and kelp in her chest |
| Fishing | 6+ water blocks | Fish, sometimes an ink sac, rarely a nautilus shell |
| Mining | 12+ blocks of open stone | Cobblestone, coal, raw iron, copper and gold, redstone, lapis, rarely a diamond |
| Woodcutting | 4+ logs | Logs of the trees there |
| Gathering | 4+ flowers, grass or berry bushes | Flowers, sweet berries, seeds |

- **At night she sleeps in her bed** and gets up at dawn.
- If she ends up far away (pushed, fell), she goes back.
- **Shift + right-click** on her cycles Follow → Stay → **Home** (she goes back to her bed). Spirits without a bed keep the old
  "Wandering" mode.
- Summoning her from the journal takes her out of bed. She follows you until you send her home.
- Breaking the bed moves her out.

### In the Spirit Journal

- A **Home** line: where her bed is, how far she wanders, and what she's doing right now ("Farming", "sleeping", "her chest is full"...).
- Her **3 jobs**, each with a box: click a job to switch it on or off for her.
- A **Send home** button while she's out with you.
- Spirits held by the AST show "Held by the AST" in red, and the camp's coordinates.

## New settings

```toml
[ast]
    capture = true            # weak raid targets can be trapped and taken to a camp

[fraxinus]
    enabled = true
    hintsPerTalk = 1          # 0 to 5
    wrongChance = 25          # percent of hints from Kannazuki (bad advice)

[home]
    workSeconds = 60          # one round of fishing, mining, woodcutting or gathering (10 to 1200)
```

## What was tested

- 1602 automated checks on this round (squad roles, positions, warnings, volleys, shields, regroup, backup, morale; the field, camp,
  guards, lock and restart; Fraxinus in scripted and AI talks with a fake AI server; countdown bars and shelter protection; the bed
  window, every job, the chest, sleeping, the journal buttons; all network messages). Earlier rounds' 534 checks still pass.
- 36 deliberate bugs were planted one at a time, and the tests caught every one.
- All 174 Java files parse, and all JSON files are valid.

It was compiled against stand-ins for Minecraft and NeoForge, not the real game. The things to look at in game are below.

## Things to check in game

1. **It builds:** `gradlew build`.
2. **Spirit Bed:** the model faces the way you place it (headboard away from you), and she actually lies down in it at night.
3. **Squad flight:** snipers keep far and high, the Vanguard closes in, and the red aiming line shows before a laser shot.
4. **Capture:** let a raid wear a sealed spirit down to 30%. Break the field once; next time let it close and use the coordinates to
   find the camp. Break the radar block on the roof.
5. **Spacequake:** the countdown bar shows and the direction is right. Stand by your shelter when it goes off.
6. **Fraxinus:** the ✦ button in a talk, in both a scripted and an AI talk.
7. **Jobs:** a bed with a chest, a small wheat farm and some water nearby. Check the chest after a few minutes.
