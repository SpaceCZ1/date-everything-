# Date A Live: dates, speech bubbles, Spirit Journal

## Install

1. Copy everything in `src/` over your project (same folders). New files are added and changed files are replaced.
2. `en_us.json` gets one new line: `"key.datealive.journal": "Spirit Journal"`. Use the file from this zip, or add that line to yours.
3. If they are still in your project, delete `DialogueScreen.java` and `ProcessDialoguePayload.java` (left over from the AI talks round).
4. Start the game once. `config/datealive-common.toml` gets the new sections below. Your settings (and your API key) are kept.

## What's new

### Dates
- The dating menu has an **Ask on a Date** button. She has to like you a little first (affection above 10).
- She names a kind of place: a beach, a flower field, a forest, a mountain top, somewhere snowy, a village, by the water, a desert, a lush cave, a jungle, under the stars (at night) or a walk in the rain. Her personality makes some places more likely.
- She follows you. If you get too far ahead she catches up (only in the same dimension).
- Get there together (within 12 blocks of each other) before time runs out. Hearts and a chime tell you that you made it.
- Talk to her there. That talk skips the usual wait and earns a **bonus** (+10) unless she walks out. With AI on, she knows where you are and that it's a date.
- If you never get there, she's disappointed (-5).

### Speech bubbles
- Her lines appear as a bubble over her head, a few lines long, for a few seconds.
- **Gift reactions:** she says something about the gift that fits how much she liked it.
- **World comments:** sealed spirits that follow you (and your date) comment on nightfall, sunrise, rain, thunder, a new biome, the Nether, the End, coming back from another dimension, low health and big kills. After a long quiet stretch she makes small talk. She keeps quiet during talks.
- With AI on, she writes these lines herself in her own voice. Without AI, or if the AI fails, she uses written lines.

### Spirit Journal (press **J**)
- Lists every spirit you've met (up to 128): sealed to you first, gone ones last.
- For each spirit it shows her name, personality and power, her status (wild, sealed, rogue, demon king, gone) and her affection. It also shows where she was last seen, the day you met, your talk record (good, okay, bad, walkouts), gifts and the one she loves, dates and the last place, and what she remembers about you (from AI talks).
- **Summon** (sealed to you only): she teleports to you, from anywhere and any dimension. Each spirit has a cooldown (5 min). If she's in an unloaded area the game loads it briefly to fetch her. If she can't be found, no cooldown is used.

## Config (`config/datealive-common.toml`)

```toml
[ai]
aiForReactions = true      # AI also writes bubble lines (gifts, comments, dates, summons). false = written lines, fewer AI requests

[comments]
enabled = true
cooldownSeconds = 120      # at least this long between two comments
quietMinutes = 8           # small talk after this long without a word

[dates]
timeLimitMinutes = 15
cooldownMinutes = 20       # before the same spirit can be asked out again
bonus = 10
missPenalty = 5

[summon]
cooldownSeconds = 300
```

With AI on, each bubble line is one small request. Comments come at most once every 2 minutes, so they add little. To save requests, set `aiForReactions = false`.

## Worth checking in game (not testable outside Minecraft)
- The bubble text should read left to right and face you. If it shows mirrored, tell me.
- Summon her from far away and from another dimension.
- Try a date at night ("under the stars") and in rain.
