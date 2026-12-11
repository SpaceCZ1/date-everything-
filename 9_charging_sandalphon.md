# Date A Live: charging Sandalphon

Hold right-click with Sandalphon to charge it. The cyan lines on the blade glow brighter while you charge, and when it's fully
charged (1 second) a chime plays and the blade pulses white. Let go then, and an Energy Slash flies.

This is the hold-to-charge `SandalphonSwordItem` from your project, checked and wired into the mod, with the glow it was made for.

## Install

Copy `src/` over your project. This needs the greatsword model from `date_a_live_sandalphon_sword.zip` (it's also in
`date_a_live_everything.zip`).

| File | What changed |
|---|---|
| `SandalphonSwordItem.java` | **New** (from your project, improved, see below) |
| `SandalphonClientEvents.java` | **New** (from your project): lets the model read the charge |
| `SandalphonCharge.java` | **New**: the charging rules (how long, when it fires, who may), tested on their own |
| `DateALiveMod.java` | Sandalphon's sword is now a `SandalphonSwordItem` (same damage, still unbreakable) |
| `models/item/sandalphon_sword.json` | **Replaces** last round's one-line file: same model, plus the 3 glow steps |
| `models/item/sandalphon_sword_charge_1/2/3.json` | **New**: the greatsword with a brighter inlay |
| `textures/item/greatsword_inlay_charge_1/2/3.png` (+ `.mcmeta`) | **New**: the brighter lines; step 3 is a slow pulse |

You can delete `claude/SandalphonSwordItem.java` and `claude/SandalphonClientEvents.java` from your Claude project's files:
the versions here replace them.

## How it plays

- **Who:** anyone who has Energy Slash right now: a transformed Sandalphon spirit (or one with Sandalphon as her Resonance
  partner), or a Shido who sealed Sandalphon. It's the same rule the ability keys use. Anyone else gets a short message instead:
  "Transform first..." or "Only Sandalphon's spirit...".
- **Charging:** main hand only. You walk slowly while charging, like drawing a bow. Switching items cancels it.
- **Letting go:** before 1 second, nothing happens and it costs nothing. At full charge you get a normal Energy Slash: same
  Reiryoku cost, same cooldown, same "not enough Reiryoku" message. Holding longer keeps it charged.
- **The AST notice it,** like using an ability key, but only when a slash really goes off.
- The Energy Slash ability key still works as before.
- Other players see your sword glow too, and the hotbar icon glows while you charge.

## What I changed from the project version

- Only someone who has Energy Slash can charge. Before, anyone holding the sword could charge, and the slash didn't check
  who was using it (the ability keys do).
- Letting go after you detransformed mid-charge does nothing.
- The AST alert goes up for a charged slash, the same as for the ability key.
- The glow models it expected didn't exist yet, so I made them: 3 steps, and the glow stays on the blade.

## Testing

- 147 new checks pass: the charging rules, who may charge, the charge and release ticks, the cooldown, Reiryoku, the AST alert,
  the client and server sides, the model steps (order, thresholds, files), and the glow textures (the lines keep their shape,
  each step is brighter, and the glow never floats off the blade). All earlier suites (2,414 checks) still pass.
- 33 deliberately planted bugs were all caught: charging from the off hand or on cooldown, letting go early still firing, a
  human charging, the AST alert going up for nothing, the steps in the wrong order, a dimmer step, glow off the blade, and more.
- It was compiled against stand-ins for Minecraft and NeoForge, not the real game.

## Check in game

1. Hold right-click as a transformed Sandalphon spirit: the lines brighten, the chime plays, and at full charge the blade pulses.
2. Let go early (nothing), then at full charge (Energy Slash).
3. As a human: a short message, and no charge.
