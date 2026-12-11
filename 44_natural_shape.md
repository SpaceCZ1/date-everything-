# Date A Live: the natural shape

The chest shape from round 40 was a single box. Now it's natural: two smooth, rounded shapes, still drawn from the player's
own skin. It moves with the body and settles with gravity.

- **Eight sliders** on a new Shape tab, drawn like the Female Gender Mod's: Size, Separation, Height, Depth, Rotation, Bounce,
  Floppiness and Firmness.
- **Jiggle physics.** It reacts to walking, jumping, landing, turning, getting hit and the mod's animations. The Bounce,
  Floppiness and Firmness sliders set how much.
- **Gravity.** It settles a little standing, hangs forward swimming, and lies flatter on her back.
- **Over armor too.** It's drawn in a chestplate's own texture and moves less the heavier the armor is. Over an Astral Dress
  it's drawn in the dress's own cloth.
- **It follows animations.** When the Player Animation Library bends or twists the torso, the shape goes with it and the
  movement pushes its physics.

The pixels stay the skin's own size: a normal skin has 8x12 pixels for the whole torso front. The shape is smooth; the
texture on it is the skin's.

## The shape

Each side is a curved surface, 10 by 10 small faces:

- **egg-shaped:** fullest a little below the middle, with a gentle slope above and a round underside
- **joined to the chest:** its edges sit just inside the torso, so no seam shows
- **textured from the front:** each point shows the skin pixel behind it, so the shirt carries on over it, and the jacket
  layer goes over that
- **smoothly shaded:** every corner has its own normal

Only the shape moves. Its edges stay on the body, so it never comes loose.

## The sliders

All go from 0 to 100. Size starts at 50 (it's round 40's size, so nothing you chose is lost); the rest start at their
defaults.

| Slider | Default | What it does |
|---|---|---|
| Size | 50 | Bigger: wider, taller and deeper |
| Separation | 30 | The gap between them (up to 2.4 pixels); further apart, each points a little outward (up to 14°) |
| Height | 50 (shown as 0) | Up or down the chest, about a pixel each way (shown -50 to +50) |
| Depth | 50 | How far it stands out, without changing its size on the chest |
| Rotation | 35 (11°) | Lifts it, up to 30° |
| Bounce | 50 | How hard movement pushes it (0: no jiggle) |
| Floppiness | 50 | How long it keeps swinging |
| Firmness | 50 | How strongly it springs back, and how little gravity settles it |

**Reset** puts them back. Your model on the left shows every change as you drag; move the mouse to turn it.

The sliders are saved with you, kept through death and sent to everyone, so other players see your shape. With changing
switched off on the server, your gender and body stay locked ("The server keeps your choice."), but the sliders are still
yours to move. `/datealive gender` now always opens the screen.

## Jiggle physics

Each player has three springs: down, sideways and out. Every tick, for every player you can see, they get pushed by:

| What happens | What it does |
|---|---|
| A jump or a landing | Pressed down, then it swings back |
| Falling | It floats up a little |
| Walking | A gentle bob with each step |
| Turning | Sways the other way, then back |
| Speeding up or stopping | Pressed in, or swings out |
| Getting hit | A jolt down and in |
| An animation bending or twisting the torso | The same push the movement would give |

Each spring has a limit (1.2 pixels down, 0.8 sideways, 0.7 out), so it never flies off. It always comes to rest, usually
within two or three seconds, and within 20 at the very loosest settings.

**Armor holds it.** Under a chestplate it moves less the heavier the armor is:

| Chest | How freely it moves |
|---|---|
| Bare | fully |
| An Astral Dress | 85% |
| Leather | about 45% |
| Chainmail or gold | about 25% |
| Iron | under 20% |
| Diamond or netherite | not at all |
| The custom CR-Unit suit | not at all (it's rigid: flat) |

**Gravity**, by her pose. It eases from one pose to the next:

| Pose | What gravity does |
|---|---|
| Standing | Settles a little lower |
| Crouching | A little forward |
| Swimming or flying | Hangs out from the body |
| Lying in a bed | Flatter, and further apart |

Softer (low Firmness) and bigger settles more. Armor holds it.

## What it's drawn in

| On her chest | The shape |
|---|---|
| Nothing (or an elytra) | Her skin, and her jacket layer over it |
| A chestplate | Its own armor texture, a pixel out from the body; dyed leather dyed |
| An Astral Dress | The dress's own cloth: the texture of the dress's chest face |
| The custom CR-Unit suit | None: it's a rigid suit |

**The Astral Dresses:** for each of the 42 dress designs, the build looked up the face of its GeckoLib body that covers the
chest, and which tile of the dress's texture that face shows. The shape is drawn in that tile, so it looks like the same
cloth. It's drawn by this mod over the GeckoLib dress, not added to the GeckoLib model itself.

### With the Female Gender Mod

- It draws its own shape on the skin and over armor, so this mod draws neither of those.
- Over the Astral Dresses it's told to draw nothing (round 40), so this mod draws its shape there, with your sliders.
- Your sliders are also what players without it see.
- The Female Gender Mod's own sliders are set in its own menu.

The Shape tab says so when it's installed.

## Animations

The shape is placed on the torso as the game and the Player Animation Library leave it each frame. When an animation (a
Sandalphon swing, say) bends or twists the torso, the shape follows. The bend or twist also pushes its physics: a push as
it happens, nothing while it's held.

## Settings

`[body]` in `datealive-client.toml` has one new setting. The others are unchanged.

| Setting | Default | What it does |
|---|---|---|
| `chestShape` | true | A feminine body has the shape |
| `slimArms` | true | Feminine: slim arms; masculine: wide arms |
| `bounce` | true | The physics (off: it holds still; gravity still settles it) |
| `overArmor` | true | **New:** the shape over chestplates and Astral Dresses (off: flat under them) |

These are each player's own: they change how players look to you.

## The manual

**You: Gender and Body** has four pages now: choosing, your model (the sliders), moving (physics, gravity, armor and dresses),
and the Female Gender Mod.

## Install

1. Copy `src/` over your project.
2. Run `gradlew build`.

Round 40's chest size carries over. The other sliders start at their defaults.

### What's in it

- **New code (2 files):**
  - `BodyShape`: the shape in plain Java:
    - the sliders
    - the surface and its texture places
    - what's drawn over what
    - how freely it moves under each covering
    - gravity and the physics
  - `DressChests`: each Astral Dress design's chest face. It's generated from the dresses' models by `tools/make_dress_chests41.py` (run it again if a dress model changes).
- **Changed code (8 files):**
  - `BodyRender`: drawing the new shape (skin, jacket, armor, dresses), and the physics and gravity each tick
  - `GenderScreen`: the You and Shape tabs, the sliders, Reset, the locked gender
  - `GenderService`: keeping the sliders; with changing off, the sliders still move; the command always opens the screen
  - `SetGenderPayload`: the sliders in the message
  - `GenderClient`: a change from the Female Gender Mod's menu keeps the sliders
  - `PlayerGender`: round 40's box and its bounce removed (`BodyShape` replaces them)
  - `DateALiveConfig`: `[body] overArmor`
  - `DateALiveMod`: the sliders' attachment
- **Resources:**
  - the language file: 1 new line (`overArmor`'s name)
  - the manual: the entry now has four pages

## Testing

- **New checks: 5,367**
  - **Plain Java and the files (4,544):**
    - the sliders: kept, read back, clamped, unreadable parts at their defaults; their labels fit the smallest window
    - each side's measurements for every slider: within the chest and on the torso, bigger growing every way
    - the profile: zero at its edges, smooth from the top, fullest below the middle, round underneath
    - the surface for the skin, the jacket, armor and a dress at several shapes:
      - every face turned the way the game expects
      - unit normals, never into the body
      - the texture inside its rectangle
      - the edges tucked in, the tip out by its depth
    - the skin pixel behind each point; the jacket over the skin, armor further out, a dress over the skin
    - motion and gravity: the edges stay put, the rest moves the right way
    - what's drawn for every covering and setting
    - how freely it moves under each covering; gravity in every pose and its bounds
    - the physics:
      - a landing, falling, a turn each way, a hit, speeding up, an animation, walking
      - each slider's effect
      - every slider's extremes with every kind of push (324 runs): never past the limits, always resting within 20 seconds
      - 100 seconds of jumping about at the loosest
    - every dress design's chest face against its model (42), and its texture there
    - the code read as text: the covering order, layers and dye, the render types, the physics' inputs, the poses, the
      server, the message, the screen
    - the setting, the language file, the manual's entry
  - **With the real classes (823):**
    - the server keeping the sliders: cleaned up; with changing off, still hers; the Female Gender Mod's menu keeps them
    - the drawing, corner by corner:
      - her skin's shape and the jacket's
      - a diamond chestplate's
      - leather's two layers, dyed and undyed
      - two Astral Dress designs' cloth, inside their tile
      - nothing for the rigid suit, her skin's under an elytra and under a dress piece that isn't shown
      - the settings, the Female Gender Mod, invisibility
      - the screen's preview on you only
    - the physics as the game drives it:
      - a jump and a landing, drawn where it swung to
      - the bounce setting, turning, a hit
      - an animation's bend, held bent and settling
      - walking, diamond holding it still
      - forgetting players out of sight
    - gravity: lying down eased in and flatter, swimming, crouching
    - the Shape tab:
      - only for a feminine body
      - its sliders, dragging each end, a click, letting go, Reset, Done
      - back to You for a masculine body
      - locked with changing off
      - with the Female Gender Mod
      - everything inside the panel and nothing overlapping, at 320x240 and 427x240
    - the manual's entry: four pages
- **Planted bugs:** 129 deliberately planted bugs, all caught. They covered the sliders, the surface and its texture,
  what's drawn over what, the physics and gravity, the dresses' faces, the drawing and its inputs, the server, the message,
  the screen, the setting, the language file and the manual.
- **Older checks:** all 41,388 older checks in 65 suites pass. Three older test files were updated:
  - round 40's checks of the box and its bounce were removed (the new shape's are this round's)
  - round 40's screen checks follow the size slider to the Shape tab, and the command now opens the screen with changing off
  - the settings-file check knows `overArmor`
- **Compiling:** the new and changed code compiles with no warnings against my stand-ins for Minecraft and NeoForge.
  All 467 Java files in the finished project parse.

### What I found while building it

- **The first profile came to a point** from the side, like a cone. It's egg-shaped now: round underneath, a gentle slope
  above.
- **At the round underside, the normals faced the wrong way**, so it would have been lit as if it faced up. They're worked
  out the same way round everywhere now, and a check compares every face with its normals.
- **A landing pushed it up instead of down**, and hard enough to hit its limit every time. Both are fixed, and a check
  makes sure a landing presses it down.
- **The planted bugs found five gaps in my own checks** (a rotation that tilted down, sides swaying apart, a dress's wrong
  tile, the screen's preview ignored, a held bend that kept pushing). Each has a check now.

### Known limits

- **The skin's pixels are big.** On a big shape, the shirt's pixels stretch over the curve.
- **A bow or ribbon on a dress's chest** (Zafkiel's, say) can sit under the shape. The shape is drawn in the dress's main
  cloth.
- **Armor trims** aren't drawn on the shape, only the armor itself.
- **The Female Gender Mod's own sliders** aren't linked to these: each has its own.

## Pictures

Six pictures:

- The screens and the manual are drawn from the real screens' own drawing, in a stand-in font.
- The models are drawn here with the mod's own shape, on a skin I painted.
- The armor texture is painted here; the dress textures are the mod's own.
- The chart plots the mod's physics tick by tick.

| Picture | Shows |
|---|---|
| `shape_1_screen.png` | the You and Shape tabs, the sliders moved, locked with changing off, and with the Female Gender Mod |
| `shape_2_sliders.png` | each slider at both ends, from three-quarters and the side |
| `shape_3_moving.png` | a landing frame by frame, and the springs over 6 seconds of a jump, a turn and a hit, bare and in leather |
| `shape_4_gravity.png` | standing, crouching, swimming and lying on her back |
| `shape_5_covered.png` | bare, a chestplate, and three Astral Dresses |
| `shape_6_manual.png` | the manual's entry, all four pages |

## Things to check in game

1. `/datealive gender`, Female, then the Shape tab. Drag each slider and watch your model; Reset; Done.
2. F5: walk, jump, land, turn sharply. Turn Bounce up, then Floppiness, then Firmness, and compare.
3. Take a hit: a jolt. Swim, crouch, lie in a bed: it settles differently.
4. Wear leather (dye it), then iron, then diamond: the shape in the armor's texture, moving less and then not at all.
5. As a Spirit, transform: the shape in your Astral Dress's cloth.
6. Swing Sandalphon: the shape follows the torso.
7. With the Female Gender Mod: its shape on your skin, this mod's over your Astral Dress.
8. In your client settings, turn `overArmor` off: flat under armor and dresses.
