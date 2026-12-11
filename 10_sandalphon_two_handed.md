# Date A Live: Sandalphon held like in Timeless and Classics Zero

In first person you now see your own two arms holding Sandalphon, and the sword moves by itself:

- **Ready stance:** held low just right of the middle, the blade rising to the upper right with its edge toward you (a little
  of the glow shows). It breathes a little, and the crosshair stays clear. Your fists close around the grip from the side, so
  the blade comes out of the side of your fist, like vanilla items, never out of the end of your arm.
- **Switching to it:** it rises up from below. It doesn't dip after every attack like vanilla items do while the attack
  recharges, because the slash is the attack animation.
- **Attacking:** like Better Combat, a combo of three heavy attacks, each taking 1.2 seconds (vanilla's swing is 0.3):
  1. a **slash**: drawn back behind your right shoulder, it cuts across in front of you and a little down, ending low on the left;
  2. a **reverse slash**: drawn back behind your left shoulder, it cuts back across to the right;
  3. a **slam**: raised over your head, it comes straight down onto what you're looking at.

  Each one is heaved back slowly and hangs for a moment, then gets going slowly and is fastest at the hit, edge first in one
  clean arc, with your body turning into it, so your arms keep coming up from just below your hands. The heavy blade trails
  your hands and then catches up, its weight carries it on well past the hit, the end of the swing stays in view, and it is
  lifted back slowly, sinking as it settles. The swing passes close to your eye, like a real one, so you see the edge most of
  the way.

  Attacking again in the last quarter of an attack goes straight into the next one, from wherever the sword is. After half a
  second's pause, the combo starts over with the slash. A charged Energy Slash counts as an attack too.

  **Hits land with the swing**, like Better Combat: a click starts the swing, and the blow lands when the blade gets there
  (about 0.6 s later, 0.7 for the slam), on whatever is under your crosshair then. A click during a swing starts the next
  attack as soon as it can. Your arm swings for other players as the blow lands, and blocks are mined as usual. So you hit at
  most about once every 0.9 s, always at full strength. This is only in first person with the two-handed view; in F5, or with
  `heavyAttacks = false`, hits land on the click like vanilla.
- **Charging** (hold right-click): raised to your right shoulder and turned so you see the glow building; once full it shakes
  slightly. Let go and it swings (the next attack of the combo, and everyone sees you swing).
- **Sprinting:** carried low on the right, pointing ahead, edge first.
- **Left-handed** players (Options > Skin Customization > Main Hand) get the mirror image. Slim (Alex) arms work too.
- Your off hand is hidden while you hold it (both hands are on the sword).

In third person (F5) players hold it with both hands, blade raised at 45°. This is the two-handed pose from your
`GreatswordClientEvents.java`, moved onto Sandalphon.

`sandalphon_first_person.gif` shows the movement, `sandalphon_poses.png` shows each pose, and `sandalphon_combo.gif` and
`sandalphon_combo_frames.png` show the attacks. All are my own rough renders of the model and plain arms, not game
screenshots. In game your arms have your skin.

Your new model is in too: the 61-part version with no flicker, a solid tip and a thicker blade. The charge glow was remade to fit it.

## Install

Copy `src/` over your project.

| File | What changed |
|---|---|
| `SandalphonPose.java` | **New**: the poses and movement (plain maths, all the numbers to tweak are at the top) |
| `SandalphonFirstPerson.java` | **New**: draws the sword and your arms in first person |
| `SandalphonClientEvents.java` | Now also gives the two-handed pose in third person |
| `SandalphonSwordItem.java` | A charged slash swings the sword; a smooth charge value for the movement |
| `SandalphonCharge.java` | The smooth charge |
| `DateALiveConfig.java` | New `[sandalphon]` section |
| `DateALiveMod.java` | Same as last round (Sandalphon is the charging sword) |
| `models/item/greatsword.json`, `textures/item/greatsword.png` | Your new model and texture |
| `textures/item/greatsword_inlay_charge_1/2/3.png` | The charge glow, remade for the new blade |

**Don't add `GreatswordClientEvents.java`** from the model zip, and delete it if you already did. It looks for a `GREATSWORD`
item that doesn't exist, so the mod wouldn't build. Its two-handed pose is now in `SandalphonClientEvents.java`. You can also
delete `claude/GreatswordClientEvents.java` from your Claude project's files.

## Turning it off

In `config/datealive-common.toml`:

```toml
[sandalphon]
    twoHandedFirstPerson = true   # false = the normal one-handed view
    heavyAttacks = true           # false = hits land the moment you click, like vanilla
```

Each player's own config. `twoHandedFirstPerson` only changes what you see; `heavyAttacks` also changes when your hits land.

## Tweaking

All the poses are at the top of `SandalphonPose.java`. Each pose is: where your main hand is (`grip`: right, up, toward you,
in blocks), where the blade points, and how much of the flat you see in degrees (0 = the edge, 90 = the flat with the glow).
`SWORD_SCALE` is the sword's size, and `MAIN_SHOULDER`/`OFF_SHOULDER` are where the arms come from.

The attacks are the `ATTACKS` table: for each one, where your hands are and where the blade points when it's wound up, at the
hit and at the end, and how far the blade turns in all. `WIND_END` and `SWING_END` time the phases, `SWING_SHAPE` how the swing
speeds up, `WRIST_LAG` how far the blade trails your hands and `SETTLE_DROP` how far it sinks. In `SandalphonFirstPerson.java`,
`SLASH_TICKS` is an attack's length (24 = 1.2 s) and `COMBO_PAUSE_TICKS` how long you can wait before the combo starts over. If something looks off in game, tell me what and I'll adjust it.

## Testing

- 338 new checks pass:
  - Both hands stay exactly on the grip in 1,000+ combinations of switching, each attack, charging, sprinting, left-handed and slim arms.
  - The arms come up from below, toward you, and never show their ends.
  - The crosshair stays clear (measured on the real model).
  - Each attack is smooth, with no jumps and no jolts in its speed. It starts and ends in the ready stance, hangs at the top of
    its wind-up, is slow to get going and fastest around the middle of the swing, is carried on by its weight, comes back
    slower than it swung (no whip), and sinks as it settles.
  - The edge leads all through each swing. The slashes are drawn back on opposite sides and cross much of the screen, the slam
    lands on the crosshair, the follow-through stays in view, and the arms come up from below the hands.
  - The blade trails the hands and catches up, and the hands pass the hit point as the blade does.
  - An attack takes 24 ticks, starts on any swing of your main arm with Sandalphon, and isn't restarted by fast clicking.
  - Hits land with the swing: once, exactly when the blade reaches its hit, on what's under the crosshair then; a miss restarts
    the recharge like vanilla; blocks are mined as usual; clicks during a swing start the next attack as soon as it can without
    piling up; no blow lands after putting the sword away or respawning; vanilla's instant hit in third person, with other
    items, or with the setting off.
  - The combo cycles slash, reverse slash, slam; starts over after a pause or a respawn; and isn't moved on by early clicks. An
    attack that follows on starts exactly where the last one was, and nothing stays chained once it's over.
  - Charging raises the sword, and it shakes only when full.
  - The fists hold the grip from the side: forearm to blade stays between 55° and 100° while holding it (15° to 165° while
    swinging, as the wrists turn), the blade on the thumb side.
  - You see the edge when holding, attacking and sprinting (under 30° of the flat in a swing), and the glow while charging.
    The sword looks the same front and back (checked on the model and every glow texture), which the swings rely on.
  - It rises when it appears, even at a few frames per second, and doesn't dip after attacks.
  - Left-handed is an exact mirror.
  - Drawing: the normal hands are hidden, the sword is drawn with the charge glow, both arms with your skin and sleeves. The player
    model's arm poses are put back afterwards so third person isn't disturbed.
  - The third-person pose, the swing on release, and the config switch.
- 122 deliberately planted bugs were all caught.
- All earlier suites pass, with the glow tests rerun against the new model (2,561 checks).
- It was compiled against stand-ins for Minecraft and NeoForge, not the real game. How it looks in game is the part to check.

## Check in game

1. Hold Sandalphon in first person: the ready stance, the hands on the grip, and your arms with your skin.
2. Attack: the slash. Attack again as each swing ends: reverse slash, slam, slash again. Hit a mob: the hit should land as
   the blade gets there. Hold right-click: the sword rises and glows; let go: the next attack.
3. Sprint, and switch items back and forth.
4. Press F5: both hands on it.
