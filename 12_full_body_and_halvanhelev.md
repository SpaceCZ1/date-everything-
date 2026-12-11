# Date A Live: full-body animations and the new Halvanhelev

This round uses the two libraries you sent:
- **Player Animation Library** moves your whole body in third person.
- **GeckoLib** turns Halvanhelev into a real animated model.

First person stays as it was.

## 1. Your whole body in third person (F5)

Other players see all of this too.

- **The three heavy attacks:**
  - The **slash** puts your weight on your right foot while the sword is over your right shoulder, then steps onto your left foot as it cuts across.
  - The **reverse slash** steps onto your right foot.
  - The **slam** has you stand tall and lean back with your feet apart, then drop into a deep lunge as the sword comes down.
  - Your body leans into each blow and twists with it.
  - The halberds take the widest stance and Nahemah's sword the lightest.
  - An attack that follows straight on from the last one blends into it.
- **Walking, jumping or riding:** your legs keep walking and only your upper body swings.
- **Sneaking, swimming or flying with an elytra:** only your arms swing, as before.
- **Charging Sandalphon** (holding right-click) raises the sword over your right shoulder as the charge builds. When you let go, you swing it down with a deep lunge.
- **Casting Halvanhelev:**
  1. You reach up as the throne rises behind you.
  2. You hold the giant sword up and lean back with it.
  3. You bring it down with a lunge.
  4. You stand back up as it fades.
- **Zafkiel's guns:** sneak to aim.
  - The musket is shouldered like a crossbow, with your other hand under the barrel.
  - The pistol is held out in both hands.
  - Each shot kicks your arms up, even when you fire from the hip.
- **Left-handed players** get the mirror image of all of this.

## 2. Halvanhelev as a GeckoLib model

- **The throne:** Sandalphon's throne rises out of the ground behind you. It's gold and violet, with:
  - a cushioned seat
  - a tall back with a crest and a glowing gem that turns
  - arms, front posts and a step
- **It bursts:** the throne shakes, then bursts with a crash.
- **The sword forms:** its ten pieces are thrown up into the air, tumble, and merge above you into the giant glowing Sandalphon.
- **The rest is as before:** it leans back and comes down ahead of you, and the trench tears open. Everything now happens 2 ticks later than before.

## Install

### 1. Add both libraries to `build.gradle`

```gradle
repositories {
    maven {
        name = "GeckoLib"
        url = "https://dl.cloudsmith.io/public/geckolib3/geckolib/maven/"
        content { includeGroup("software.bernie.geckolib") }
    }
    maven {
        name = "Player Animation Library"
        url = "https://repo.redlance.org/public"
    }
}

dependencies {
    implementation "software.bernie.geckolib:geckolib-neoforge-1.21.1:4.9.4"
    implementation "com.zigythebird.playeranim:PlayerAnimationLibNeo:1.1.6+mc.1.21.1"
}
```

If you already have a `repositories { }` or `dependencies { }` block, put these lines inside the one you have.

**If Gradle can't find one of them:**
1. Make a `libs` folder next to `build.gradle`.
2. Put the jar you sent me in it.
3. Use `implementation files("libs/<the jar's file name>")` instead of that line.

### 2. Add both to `neoforge.mods.toml`

Put this at the end of the file:

```toml
[[dependencies.datealive]]
    modId="geckolib"
    type="required"
    versionRange="[4.9,)"
    ordering="NONE"
    side="BOTH"

[[dependencies.datealive]]
    modId="player_animation_library"
    type="required"
    versionRange="[1.1,)"
    ordering="NONE"
    side="CLIENT"
```

The `enumExtensions="META-INF/enumextensions.json"` line from last round has to stay.

### 3. Copy the files and build

1. Copy `src/` over your project. `HalvanhelevRenderer.java` replaces the old one (same name).
2. Run `gradlew build`.
3. Put both library jars in your game's `mods` folder, next to the mod.

GeckoLib 4.9.4 needs NeoForge 21.1.150 or newer.

**If the animation library fails:** if it can't set itself up, the game still runs with the arm swings only, and the log says so once.

### New files

- `SpiritWeaponBody`: the stances, leans and steps.
- `SpiritWeaponAnimations`: turns those into the library's animations when the game starts.
- `FullBodyAnimations` and `PalFullBodyAnimations`: play them for you and everyone around you.
- `HalvanhelevModel`, plus three new resources under `assets/datealive/`:
  - `geo/entity/halvanhelev.geo.json`
  - `textures/entity/halvanhelev.png`
  - `animations/entity/halvanhelev.animation.json`

### Changed files

- `SpiritWeaponThirdPerson`, `SpiritWeaponStyle`, `SpiritWeaponAttacks`, `SpiritWeaponRemote`, `SpiritWeaponFirstPerson`
- `SpiritWeaponSwingSyncPayload`, `SandalphonClientEvents`, `SandalphonSwordItem`, `ZafkielGunItem`
- `Halvanhelev`, `HalvanhelevEntity`, `HalvanhelevRenderer`, `HalvanhelevClient`

No new settings.

## Pictures

These are my own rough renders, not screenshots. Each one works the game's own way through the animation file the mod makes, and through how GeckoLib places the model.

- `full_body_attacks.gif`: the combo from the front and from behind.
- `halvanhelev_cast.gif`: the whole cast: the throne, the sword forming, the blow.
- `charge_and_guns.png`: charging and letting go, and the musket and pistol aimed and kicking. The guns are plain stand-ins,
  since I don't have their models.

## Tweaking

- **The stances** are in `SpiritWeaponBody.java`:
  - `ATTACK_STANCE`: how far you lean and step in each attack.
  - `weight`: how big each weapon's stance is.
  - `CHARGE_STANCE` and `RELEASE_STANCE`: the charged slash.
  - `CAST_...`: Halvanhelev.
  - Each animation follows whatever you change here.
- **Blending:** `BLEND_IN` and `CHAIN_FADE` in `SpiritWeaponAnimations.java` set how long the blends take.
- **The throne:** `PIECE_SIZE` and `PIECE_HOME` in `Halvanhelev.java` are each piece's size and place. If you change a size, the cube in `halvanhelev.geo.json` has to match (in pixels, 16 per block).

## Testing

- **New checks:** 401 new checks cover:
  - The stances.
  - That your hips, shoulders and head stay joined and a foot stays on the ground in every pose.
  - The animation file, tick by tick.
  - That its arms match the arm pose (so blending is seamless).
  - The messages to and from other players.
  - Charging, letting go and casting.
  - The guns' aim and kick.
  - The throne's timeline.
  - That GeckoLib draws each piece and the sword where the timeline says.
  - The model, texture and animation files.
- **Planted bugs:** 119 deliberately planted bugs were all caught.
- **Older checks:** all the earlier test suites still pass. That makes 3,733 checks in all.
- **Compiling:**
  - The new code was compiled against the two jars you sent: the animation code against the Player Animation Library, and Halvanhelev's entity, model and renderer against GeckoLib.
  - The rest was compiled against stand-ins for Minecraft and NeoForge.
  - Neither library was run here, so how it looks and feels in game is what's left to check.

## Things to check in game

1. **F5, standing still:** attack with Sandalphon. You should step into each blow. Then attack while walking.
2. **F5, charged slash:** hold right-click with Sandalphon, then let go.
3. **F5, Halvanhelev:** watch the throne behind you.
4. **F5, the guns:** sneak with the musket and the pistol, and shoot.
5. **Friends:** if a friend can join, check that they see all of the above on you.
6. **Left-handed:** in Options → Skin Customization, set Main Hand to Left, and look at it once.
