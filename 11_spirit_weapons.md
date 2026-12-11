# Date A Live: spirit weapons

This round covers points 1 to 4 from the list. The spirits (point 5) are left for later, as you asked.

## 1. Weight

- **Whoosh:** each swing makes a low whoosh as it starts. The halberds sound deepest and Nahemah's sword sounds highest.
- **Thud:** a blow that lands hits with a heavy thud.
- **Screen shake:** your view gives a small jolt when a blow lands. It jolts harder when you let go of a charged slash, and
  harder again when Halvanhelev strikes near you. Misses don't shake.
- **Trail:** a cyan streak follows Sandalphon's blade through each swing, brightest where the blade moves fastest, and fades
  behind it.

## 2. The swing in third person (F5), and for other players

- **Your arms follow the combo:**
  - The slash starts with both hands up over your right shoulder and sweeps across to your left.
  - The reverse slash starts over your left shoulder and sweeps back to your right.
  - The slam lifts the sword straight up and brings it down in front of you.
  - Your body turns into each swing, your other hand stays on the grip, and between swings you hold it ready in front of you.
  - Left-handed players get the mirror image.
- **Other players see it:** when you attack, your game tells the server which attack it is, and the server passes that on to
  everyone near you, so they see the same swing and hear the whoosh. The server checks that you're really holding a heavy
  weapon and ignores floods of messages.
- **Same for all the swung weapons:** this works for Sandalphon and also for the halberds and Nahemah's sword.

## 3. The other spirit weapons

- **Camael's and Michael's halberds and Nahemah's sword:**
  - They get the same heavy combo as Sandalphon: slash, reverse slash, slam.
  - Each blow lands with its swing, with the whoosh, thud and shake.
  - The halberds are slowest (1.3 seconds an attack) and reach a bit further. Nahemah's is quickest (1.1 seconds).
  - In first person they move through the swing instead of vanilla's quick swipe.
  - In third person they use the two-handed swing above.
- **Zafkiel's pistol and musket, like TaCZ:**
  - **Aim:** sneak to aim. The gun comes up toward the middle of your screen with its muzzle on the crosshair, and your view
    zooms in a little (more with the musket).
  - **Recoil:** each shot kicks the gun back and up, then it settles. Your aim also jumps up a little, by about 3.5° for the
    musket and about 1° for the pistol, a bit less while aiming.
  - **Sway:** the gun lags a little behind when you turn, then settles.
  - **Sprint:** while sprinting the gun is lowered and turned in, and you can't aim.
  - **Breathing:** when you stand still, the gun moves gently.
  - Shooting no longer swipes the gun like a punch.

## 4. Sandalphon's finishers

- **The charged Energy Slash is now a big glowing crescent:**
  - It's 6 blocks wide and tilted like a diagonal cut, with a fainter glow around it.
  - It flies straight for about 36 blocks, through the ground and through everything in its way.
  - It hits every creature its crescent passes through, each one once, for 1.5 times the damage.
  - **It destroys terrain:** it cuts a path tall enough to walk along through hills, trees and walls. Even when you shoot it
    level, it carves a furrow into the ground under it. Look down when you let go and it digs a deep trench.
  - The normal Energy Slash is now a smaller crescent too. As before, it stops at the first thing it hits.
- **Halvanhelev is now a giant sword:**
  1. Ten pieces of the throne (gold, amethyst and purpur blocks) tumble in from all around you.
  2. They gather above your head and become a glowing Sandalphon over 10 blocks long.
  3. It leans back for a moment, then comes down in front of you. Its tip hits the ground about 11 blocks ahead.
  4. Everything along its line takes the blow: 24 damage times your power level, but not you.
  5. A trench 6 blocks wide tears away from the blow, out to 34 blocks.
  6. The sword fades out. The whole thing takes about 5 seconds.

**What doesn't break:** neither attack breaks chests or anything else that holds items, machines, unbreakable blocks (like
bedrock), water or lava. The digging is spread over several ticks so the server doesn't stall. Turn it off with
`[sandalphon] breakTerrain = false`, and the attacks still hit everything as usual.

## Install

1. Copy `src/` over your project. Two files are new versions of yours, `EnergySlashEntity.java` and
   `EnergySlashRenderer.java`. The others are new or changed as listed below.
2. **Add one line to your `neoforge.mods.toml`.** It's in `src/main/resources/META-INF/`, or in
   `src/main/templates/META-INF/` if you started from the NeoForge MDK. Put the line inside the `[[mods]]` section, under
   `modId=...`:

   ```toml
   enumExtensions="META-INF/enumextensions.json"
   ```

   This lets the mod add its own arm pose for the third-person swing. If the line is missing, nothing crashes: other
   players just see you hold the weapon in the crossbow pose without the swing, and the log says so once.
3. Run `gradlew build` and start the game once to write the new settings.

New files:
- `SpiritWeaponStyle`, `SpiritWeapons`, `SpiritWeaponAttacks`, `SpiritWeaponFirstPerson`, `SpiritWeaponThirdPerson`,
  `SpiritWeaponRemote`
- `SpiritWeaponSwingPayload`, `SpiritWeaponSwingSyncPayload`, `ScreenShake`
- `SlashWave`, `Halvanhelev`, `HalvanhelevEntity`, `HalvanhelevRenderer`, `HalvanhelevClient`
- `META-INF/enumextensions.json`, `textures/entity/energy_slash.png`, `textures/effect/slash_trail.png`

Changed files:
- `SandalphonPose`, `SandalphonFirstPerson`, `SandalphonSwordItem`, `SandalphonClientEvents`, `SandalphonCharge`
- `AbilityExecutor`, `DateALiveMod`, `DateALiveConfig`, `KeybindHandler`
- `EnergySlashEntity`, `EnergySlashRenderer`
- `lang/en_us.json`: a name for Halvanhelev

This zip replaces `date_a_live_sandalphon_heavier.zip`. `date_a_live_everything.zip` has everything in one.

## Settings (`config/datealive-common.toml`)

```toml
[sandalphon]
    twoHandedFirstPerson = true
    breakTerrain = true      # the charged slash and Halvanhelev cut the ground

[weapons]
    heavyAttacks = true      # hits land with the swing (moved here from [sandalphon]; it now covers all heavy weapons)
    screenShake = true       # the small jolts
    cameraRecoil = true      # the guns kick your aim up
```

If you had turned `heavyAttacks` off before, set it again under `[weapons]`.

## Pictures

These are my own rough renders, not screenshots.
- `spirit_weapons_first_person.gif`: Sandalphon's combo in first person, with the trail.
- `spirit_weapons_third_person.gif`: the third-person swing seen from behind (like F5) and from the front.
- `charged_slash_terrain.png`: the crescent in flight, the furrow it leaves when shot level, and the trench when shot
  downward.
- `halvanhelev.png`: Halvanhelev from the side, tick by tick, from the pieces gathering to the trench.
- `other_weapons_first_person.png`: a halberd's combo and the musket's hip, aim and kick. I don't have your textures for
  these weapons, so they're drawn with plain stand-in pictures.

## About your weapon models

- The halberds, Nahemah's sword and the guns use their normal item pictures. In third person the arms swing them with
  both hands, but the weapon itself is held in your right hand the usual way.
- Aiming is tuned for a gun picture drawn pointing to the upper right, like a sword. If yours points another way and looks
  odd when aiming, send me the texture or the model.
- If you have Blockbench models of these weapons, send them too. Then I can fit the grips and holds like I did for
  Sandalphon.

## Tweaking

- In `SpiritWeaponStyle.java`:
  - The numbers at the top (`HALBERD(26, ...)` and so on) are each weapon's attack length in ticks and its whoosh pitch.
  - `HELD_SWINGS`: how the halberds and Nahemah move in first person.
  - `ATTACK_ARMS`: the third-person arms.
  - `aim()`, `aimZoom()`, `recoil()`, `cameraKick()`: the guns.
- `HIT_SHAKE` and `CHARGED_SHAKE` in `SpiritWeaponAttacks.java`, and `SHAKE` in `HalvanhelevEntity.java`: how hard the view
  jolts.
- In `SlashWave.java`: the crescent's size (`halfWidth`, `halfHeight`), how far it flies (`CHARGED_LIFETIME`), and how deep it
  cuts below itself (`CUT_EXTRA_DEPTH`).
- In `Halvanhelev.java`: the timeline in ticks, the sword's size (`SCALE`), and the trench (`TRENCH_...`).

## Testing

- 430 new checks cover:
  - Every weapon's timing, and each swing going the right way.
  - The third-person swing, worked through the game's own transforms, so the blade really goes from your right shoulder to
    your left.
  - The guns' aim, recoil, sway and zoom.
  - The crescent's shape and the ground it cuts, with no gaps between ticks.
  - The Halvanhelev timeline, who it hits, and the trench.
  - The shake, the network messages and their checks, the trail, and the settings.
  - The new pictures and the `enumextensions.json` file.
- Reviewing and testing found three bugs, now fixed:
  - The aim jittered while fully aimed.
  - Switching to a gun that was still cooling down kicked your view.
  - A gun shot swiped the gun.
- 143 deliberately planted bugs were all caught.
- All the test suites together have 3,332 checks, and they all pass. All 197 Java files in the finished project parse.
- Everything was compiled against stand-ins for Minecraft and NeoForge, not the real game. How it looks and feels in game
  is what's left to check.

## Things to check in game

1. The `enumExtensions` line, then F5: the swing with both arms. If you can, ask a friend to watch you swing.
2. Hitting a mob with Sandalphon, a halberd and Nahemah's sword: the whoosh, the thud and the small shake.
3. The guns: sneak to aim, shoot, sprint, and turn quickly.
4. A charged slash shot level across open ground, one shot downward, and one shot into a hill.
5. Halvanhelev on open ground. Then try it again with `breakTerrain = false`.
