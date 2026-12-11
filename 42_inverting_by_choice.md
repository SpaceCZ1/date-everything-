# Date A Live: inverting by choice

A player Spirit can now invert on purpose. She becomes far stronger at once, and the power burns away until she dies,
unless someone reaches her first.

- **She picks it on the quick wheel** (a new fifth button, Invert), transformed, and confirms.
- **Her crystal turns into a Qlipha.** She deals more damage, takes less, gets more health and speed, and her skills are
  free and recharge twice as fast.
- **All of it fades** over 10 minutes. In the last 2 she's failing: her max health shrinks to one heart.
- **When the time runs out, she dies.** Dying while inverted, of that or anything else, loses her crystal: she comes back
  human.
- **An ally can reach her first.** They right-click each other and stay close for 10 seconds. She's brought back and stays a
  Spirit.

Every number is a setting, and `[inverse.qlipha] enabled = false` switches it off.

## Inverting

**Invert** is the fifth button in the quick wheel's hub, under Astral Dress. It's lit when she can invert:

- she's a Spirit by a crystal (not a Sealer, a Wizard or a human)
- she's transformed
- she isn't already a Demon King (a Qlipha crystal) or inverted
- her crystal isn't still recovering from the last time

Otherwise it's dim, and clicking it says why.

**The confirm** lists what happens, with the server's own numbers. Its Invert button stays locked for 2 seconds, so a click
meant for the wheel can't invert her. Not now or Escape closes it.

When she confirms:

- her health is filled to her new, higher max
- a dark burst goes off around her (particles and sound only: nothing nearby is hurt)
- every player is told: "Kurumi has inverted! Reach her within 10:00 (right-click her), or the Qlipha burns her out."
- the AST notice a Demon King nearby
- she gets the advancement **Into the Qlipha**

**Her Spirit stays hers.** She keeps her Angel, her skills and her Spirit Tree, at her own level. Sandalphon, Metatron, Rasiel
and Zafkiel wear their Demon King's dress (Nahemah's, Satan's, Beelzebub's, Lucifugus's) while it lasts. I didn't turn them
into the Demon King itself: the game keeps a Spirit Tree for each Spirit, so a level-40 Tohka would have become a level-1
Nahemah with two skills.

**While she's inverted:**

- she can't detransform
- nobody can date or seal her
- she can't start a Resonance Ritual
- the Purification Seal doesn't work on her (it needs her detransformed), so it's no way out

The HUD shows the time she has left at the top, with a bar that burns down. It's purple, then red once she's failing. The
wheel's button shows the time too ("Qlipha 7:05").

## What it gives, and how it fades

Everything fades in a straight line with the time left:

| | At the start | Halfway | At the end |
|---|---|---|---|
| Damage she deals (skills and blows) | +150% | +75% | none |
| Damage she takes | 40% less | 20% less | as usual |
| Max health | +100% | +50% | down to one heart (see below) |
| Speed | +30% | +15% | none |
| Skill cost | free | half | all of it |
| Recharge | half | three quarters | all of it |

**Failing:** in the last 20% of the time (2 minutes), her max health shrinks smoothly from her own down to a tenth of it:
one heart for a normal player. She's told once when it starts, and again at 30 seconds, and a heartbeat sounds every second.

## The end

When the time runs out, she dies. Her death message is "Kurumi burned out in despair".

- Nothing stops it: armor, shields, Resistance, enchantments or a Totem of Undying.
- If another mod cancels the blow anyway, the game kills her outright.

**Dying while inverted, however it happens, loses her crystal.** A Purification Seal does the same thing:

- she's human again
- all her Spirits go, a Resonance partner too
- everything a crystal gave her goes

She can take a new crystal later. Everyone is told ("Kurumi burned out. Her crystal is gone.").

**In creative**, she doesn't die. She's human again and her crystals come back, as with the Purification Seal.

**The clock only runs while she's online.** Logging out pauses it.

## Reaching her

1. One of them right-clicks the other: the inverted Spirit or her ally, either way round. A message tells the other one.
2. The other right-clicks back within 10 seconds. That takes the hand.
3. They stay within 4 blocks of each other for 10 seconds. Both see "Holding on: 5 / 10 s".

What breaks it:

- moving too far apart
- one of them leaving, dying, or going to another dimension
- either of them hitting the other

Then they reach out again. Anything else hitting her doesn't matter, so her friends can fight around them.

**Who can't:**

- two inverted Spirits can't pull each other back
- she can't take her own hand (both clicks must be from different people)
- an inverted Spirit playing alone has no one to reach her

**Zafkiel's Dalet:** another Spirit's Dalet bullet brings her back too. That counts as reaching her. Her own Dalet doesn't:
a Qlipha can't rewind itself.

**Brought back, she stays a Spirit**, and stays transformed:

- Weakness II and Slowness for a minute
- her Reiryoku empty
- her crystal can't invert again for an hour (game time)

Everyone is told, and whoever reached her gets the advancement **Take My Hand**.

## Settings

A new section in `datealive-server.toml`, inside `[inverse]`: `[inverse.qlipha]`.

| Setting | Default | What it does |
|---|---|---|
| `enabled` | true | Player Spirits can invert |
| `minutes` | 10 | How long it lasts (at least 1) |
| `damagePercent` | 150 | More damage she deals at the start |
| `guardPercent` | 40 | Less damage she takes at the start (at most 90) |
| `healthPercent` | 100 | More max health at the start |
| `speedPercent` | 30 | More speed at the start |
| `costPercent` | 0 | Her skills' cost at the start, in percent (0: free; 100: as usual) |
| `cooldownPercent` | 50 | Her skills' recharge at the start, in percent |
| `failingPercent` | 20 | The last part of the time when her max health shrinks (0: never) |
| `handSeconds` | 10 | How long the other one has to right-click back |
| `reachSeconds` | 10 | How long they must stay close |
| `reachRange` | 4 | How close (blocks) |
| `againMinutes` | 60 | After she's brought back: how long before she can invert again |
| `demonDress` | true | Sandalphon, Metatron, Rasiel and Zafkiel wear their Demon King's dress |
| `announce` | true | Every player is told when she inverts and how it ends |
| `alertAst` | true | The AST notice a Demon King nearby |

They're on the settings screen (All settings, Qlipha) and work with `/datealive config set`.

## The manual

- **A new entry, Inverting,** under Spirit Powers after Reiryoku and Overdraw. It has three pages: inverting, burning out,
  coming back. Its numbers are the server's, live.
- **The Demon Kings entry** points to it.

## Install

1. Copy `src/` over your project.
2. Run `gradlew build`.

Nothing changes until a Spirit presses Invert.

### What's in it

- **New code (4 files):**
  - `Qlipha`: the rules: the time, what it gives and how it fades, failing, costs, who may invert, the dress, reaching her,
    the confirm's words. Plain Java.
  - `QliphaService`: inverting, every second of it, burning out, dying while inverted, reaching her and bringing her back
  - `InvertScreen`: the confirm (client only)
  - `InvertPayload`: the confirm's message to the server
- **Changed code (10 files):**
  - `DateALiveConfig`: the `[inverse.qlipha]` settings
  - `DateALiveMod`: three attachments (how long, how much left, when she may invert again)
  - `SpiritProgress`: skills' cost and recharge while inverted
  - `SpiritFormEvents`: the Demon King's dress
  - `TransformPayload`: no detransforming while inverted
  - `AbilityExecutor`: another Spirit's Dalet bullet brings her back
  - `KeybindHandler`: the message
  - `WheelLayout`, `AbilityWheelScreen`: the fifth button
  - `ReiryokuHud`: the time left
- **Resources:**
  - the burnout's damage type and the tags that let nothing stop it (2 tag files changed, 5 new)
  - two advancements: Into the Qlipha (under Astral Dress) and Take My Hand (under Bring Her Back)
  - the language file: 18 new lines (the settings' names, the death message, the advancements)
  - the manual (one entry new, one changed)

## Testing

- **New checks: 2,220**
  - **Plain Java and the files (2,070):**
    - the time: at least a minute, no overflow, the meter, the clock
    - every bonus at the start, halfway and the end, and second by second that each only fades
    - failing: when it starts, no jump, the floor, one heart at the end
    - costs and recharge, and odd settings (negative, over 100, a recharge never under a tick)
    - every reason she can't invert, in order
    - the dress for each of the ten Spirits
    - reaching her: the hand's time to the tick, the range, how long, the hour after
    - the confirm's words with the defaults and other numbers
    - the settings: in `[inverse]`, in the server file only, read as their defaults, each with its comment and name
    - every hook read as text: costs, recharge, the dress, no detransforming, Dalet, the payload, dating, the ritual and the
      Purification Seal shut
    - the service read as text: inverting, the second-by-second tick, the burnout, deaths, reaching, the damage hook
    - the damage type and its tags (the game's kept), the advancements, the language file, the manual's entry
    - the hub at five screen sizes
  - **With the real classes (150):**
    - who may invert (a human, a Sealer, a Wizard, not transformed, a Qlipha crystal's Demon King, switched off,
      recovering), and nothing changing when she can't
    - inverting: the time, health, speed, the message, the advancement, her Spirit unchanged
    - the dress, with the setting on and off
    - fading second by second: half left, failing told once, the heartbeat, 30 seconds, the last second
    - skills free then dearer, recharge, paying with no Reiryoku and no overdraw
    - her damage and guard, the burnout untouched
    - no detransforming
    - burning out: the blow, kill() when nothing dies of it, her crystals and her Resonance partner lost, everyone told;
      creative with no death and her crystal back
    - killed another way while inverted (crystal lost), and a Spirit who isn't inverted dying (crystal kept)
    - reaching her: the off hand ignored, his own hand twice, too late, in time, 199 ticks then 200, brought back (Weakness,
      Reiryoku, the hour, the advancement)
    - the hand breaking: too far, a blow either way (and not a stranger's), him leaving, two inverted, a logout
    - Dalet's bringing back, her modifiers after a login, the settings, the payload
    - the wheel: lit, dim (not transformed, inverted, a Wizard), the time, the confirm opening
    - the confirm: locked 2 seconds, Invert, Not now, Escape, the dress line, and fitting the screen from 320x240 to
      1920x1080
    - the HUD: purple, red, its bar
    - the manual's entry: three pages, one for each part
- **Planted bugs:** 99 deliberately planted bugs, all caught. They covered the rules, the settings, inverting, fading,
  burning out and dying, reaching her, every hook, the wheel, the confirm, the HUD, the damage type, the tags, the
  advancements, the language file and the manual.
- **Older checks:** all 36,568 older checks in 61 suites pass. Four older test files were updated:
  - the round-17 wheel checks (two files) know the fifth button
  - the round-12 dress check knows the Demon King's dress
  - the settings-file split knows `[inverse.qlipha]`
- **Compiling:** the new and changed code compiles with no warnings against my stand-ins for Minecraft and NeoForge.
  All 457 Java files in the finished project parse.

### What I found while building it

- **The manual entry** ran to six pages: each part spilled onto the next. It's three now, and a check makes sure.
- **The confirm** would have been too tall for the smallest game window (320x240). The text is set tighter now, and a check
  tries five window sizes.
- **Her click on her ally** could have gone to the dating menu first ("True Spirits cannot seal others!"). The reaching
  handler now runs first and takes the click.
- **The old wheel checks** assumed four hub buttons, and the settings-file check didn't know the new section. Both are
  updated.

## Pictures

Four pictures, drawn from the real screens' own drawing. The letters are a stand-in font.

| Picture | Shows |
|---|---|
| `invert_1_wheel.png` | the quick wheel with Invert lit (the mouse on it), and inverted with the time left |
| `invert_2_confirm.png` | the confirm, just opened (locked) and ready |
| `invert_3_hud.png` | the HUD early on, and failing |
| `invert_4_manual.png` | the manual's new entry, all three pages |

## Things to check in game

1. As a Spirit, transform and open the quick wheel. Invert is the fifth button. Click it and read the confirm; Invert unlocks
   after 2 seconds.
2. Invert. Your health doubles and fills up, and the HUD shows "Qlipha 10:00". As Kurumi you should be wearing Lucifugus's
   dress.
3. Use a skill: free at first. Hit something: much harder.
4. Try to detransform: refused.
5. Set `inverse.qlipha.minutes` to 1 on the settings screen, invert, and wait. In the last 12 seconds your max health shrinks.
   At 0 you die ("burned out in despair") and respawn human. Try it holding a Totem of Undying: it shouldn't save you.
6. With a friend: invert, they right-click you, you right-click them back, and stay close for 10 seconds. You're brought back,
   still a Spirit, weak for a minute. Pressing Invert then says your crystal is recovering.
7. With two Kurumis: one inverts, the other shoots her with Dalet. She's brought back.
8. Log out while inverted and back in: the clock carries on from where it was.
