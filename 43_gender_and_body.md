# Date A Live: gender and body

Every player now says who they are, and the mod and their model go by it. It works with the Female Gender Mod, and without
it too.

- **On your first join you pick Male, Female or Other.** Other picks a feminine or masculine body too. Change it later with
  `/datealive gender`.
- **The mod speaks of you that way:** he, she or they in its messages. The AI Spirits are told who they're talking to.
- **Your model follows your body.** A feminine body gets slim arms and a chest shape drawn from your own skin, at the size
  you pick, bouncing a little. A masculine body gets wide arms. This works whatever your skin was drawn for.
- **A Spirit transformed is a girl** while it lasts (a server setting).
- **With the Female Gender Mod installed,** it draws your body instead. Its gender and this mod's stay the same, both ways.
- **Armor:** I checked this mod's armor against the Female Gender Mod. Two kinds of chestplate came out wrong; they're fixed.

## Choosing

**On your first join** a screen asks "Who are you?":

- **Male**, **Female** or **Other**
- for Other, a **body**: Feminine or Masculine
- for a feminine body, a **chest size** slider from 0 to 100 (50 to start)

Your model on the left shows each choice as you make it. **Done** stays dark until you pick. **Later** closes the screen;
you're asked again next time you join.

The game goes on behind the screen. On a server it opens as you arrive, so it doesn't pause anything.

**`/datealive gender`** opens it again. If the server has switched changing off, the command says so, and only someone who
hasn't chosen yet gets the screen.

The server checks everything it's sent:

- anything other than the three is refused
- Male always gets a masculine body, Female a feminine one
- the size is kept between 0 and 100

Your choice is saved with you, kept through death, and sent to everyone, so other players see your model.

## How the mod speaks of you

| You chose | The mod says | The AI is told |
|---|---|---|
| Male | he, him, his | "Shido is a man (he/him)." |
| Female | she, her, her | "Kurumi is a woman (she/her)." |
| Other | they, them, their | "Ai is neither a man nor a woman: use they/them." |
| nothing yet | they, them, their | nothing |

**A Spirit transformed is "she"** while it lasts (with `spiritsAreGirls` on, the default). A Sealer using a sealed Spirit's
power is still himself.

Where it shows:

- the Qlipha's messages from round 39. Only a transformed Spirit inverts, so by default they say "her". With
  `spiritsAreGirls` off they go by the choice: "Shido has inverted! Reach him within 10:00 (right-click him)...", "Ai burned
  out. Their crystal is gone."
- the line each AI Spirit gets about you, in a talk and in her passing comments

## Your model

Without the Female Gender Mod, this mod changes the player model itself.

**A feminine body:**

- **Slim arms.** If the skin was drawn for wide arms, the slim-armed model draws you instead. This works in first person
  too. A skin drawn for the other width shows a seam of a pixel or so on the arms.
- **A chest shape:** a box on the chest, drawn from your own skin. Its front shows your skin's chest, where it sits, so the
  shirt carries on over it. If your skin has a jacket layer, the jacket goes over it too.
- **The size** sets how deep (1 to 3.5 pixels), how tall (3.5 to 5) and how much it leans forward (10° to 30°).
- **A little bounce** when you jump, land or fall, bigger for a bigger size. It moves a pixel or so at most and settles
  within a few seconds.

The chest shape is hidden under any chestplate (armor goes over it flat), and when you're invisible.

**A masculine body** gets wide arms, whatever the skin says.

**Nothing chosen:** your skin's own model, as before. A Spirit transformed is a girl even then.

Each player's own client file has three switches, under `[body]`: `chestShape`, `slimArms`, `bounce`. They change only how
players look to you.

## The Female Gender Mod

Wildfire's Female Gender Mod (`wildfire_gender`). I read its 3.2.2 jar's class
listing (with `javap`) and built against the names in it. Nothing of it is needed to build this mod.

**With it installed, it draws your body**, and this mod doesn't draw its own chest shape. Slim and wide arms still come from
this mod.

**Its gender and this mod's stay the same**, both ways (`femaleGenderMod`, on):

| Here | There |
|---|---|
| Male | MALE |
| Female | FEMALE |
| Other, feminine body | OTHER |
| Other, masculine body | MALE (its OTHER always has a chest) |
| a Spirit transformed | FEMALE, for the time being |

- **You choose here:** it's told, and keeps it in its own file.
- **You change it in its own menu:** this mod takes it. If changing is switched off on the server, yours is put back.
- **You transform:** it shows Female until you detransform. Its file keeps yours.
- **You join, and it shows something else:** yours wins.

Your client checks once a second.

**The size slider** still counts with the Female Gender Mod: it's the size players without the mod see. The screen says so.
The Female Gender Mod's own size is set in its menu.

**If it ever throws an error** (a different version, say), this mod's side switches itself off, says so once in the log,
and carries on.

`/datealive compat` shows whether it's installed.

## Armor with the Female Gender Mod

I checked what it does with armor:

- It draws its chest shape over every chestplate, in that armor material's texture.
- A chestplate can tell it otherwise through its armor capability. Without that, a chestplate gets its defaults.

| This mod's chestplate | What it is | Before | Now |
|---|---|---|---|
| Astral Dresses (all ten Spirits) and Demon Dresses | GeckoLib models, material diamond or netherite | its shape over the dress, in diamond or netherite | nothing over it: the dress keeps its own shape |
| The custom CR-Unit suit | a GeckoLib model, material CR-Unit Mk III | its shape in the Mk III suit's texture, not this suit's look | nothing over it |
| CR-Unit (iron), Mk II and Mk III; DEM Mk II and Mk III | plain armor with their own textures | its shape in the suit's own texture | the same: that's right as it is |

So the Astral and Demon Dresses and the custom CR-Unit now tell it:

- the model already covers the chest, so it draws nothing over it
- it holds still
- armor stands don't copy anything

Without the Female Gender Mod, none of this runs.

## Settings

**A new section in `datealive-server.toml`: `[gender]`.**

| Setting | Default | What it does |
|---|---|---|
| `askOnJoin` | true | A player who hasn't chosen is asked when they join |
| `spiritsAreGirls` | true | A Spirit transformed is a girl: "she", a feminine body, Female in the Female Gender Mod |
| `allowChange` | true | Players can change their choice later (`/datealive gender`, or the Female Gender Mod's menu) |
| `femaleGenderMod` | true | With the Female Gender Mod: its gender and this mod's stay the same |

**And in `datealive-client.toml`: `[body]`.**

| Setting | Default | What it does |
|---|---|---|
| `chestShape` | true | A feminine body has a chest shape |
| `slimArms` | true | Feminine: slim arms; masculine: wide arms, whatever the skin says |
| `bounce` | true | The chest shape bounces a little |

Both are on the settings screen and work with `/datealive config set`.

## The manual

**A new entry, You: Gender and Body,** in Getting Started after the keys. It has three pages: choosing, your model, and the
Female Gender Mod. Its settings show the server's values, live.

## Install

1. Copy `src/` over your project.
2. Run `gradlew build`.

Players are asked on their next join. Nothing else changes until they choose.

### What's in it

- **New code (8 files):**
  - `PlayerGender`: the rules in plain Java:
    - the choices and the words for each
    - the body
    - what the Female Gender Mod is told, and when
    - the AI's line
    - the chest box, its lean and its bounce
  - `GenderService`: choosing (checked), the first join, `/datealive gender`, how the mod speaks of you
  - `GenderScreen`: the screen (client only)
  - `BodyRender`: the chest shape, slim and wide arms, the bounce (client only)
  - `GenderClient`: keeping the Female Gender Mod in step (client only)
  - `FgmBridge`: the Female Gender Mod, looked up by name: armor, reading and setting its gender
  - `SetGenderPayload`, `OpenGenderPayload`: the two messages
- **Changed code (9 files):**
  - `DateALiveConfig`, `ConfigSplit`: the `[gender]` and `[body]` settings
  - `DateALiveMod`: three attachments (gender, body, size), saved, kept through death, synced
  - `Qlipha`, `QliphaService`: he, she or they in the messages
  - `TalkService`, `SpiritChatter`: the AI's line about you
  - `Compat`: the Female Gender Mod in `/datealive compat`
  - `KeybindHandler`: the messages
- **Resources:**
  - the language file: 9 new lines (the settings' names)
  - the manual: one new entry

## Testing

- **New checks: 3,188**
  - **Plain Java and the files (2,639):**
    - the three choices, their words, and nonsense refused
    - the body for each choice, and a Spirit's girlhood (with the setting on and off)
    - what the Female Gender Mod is told for every choice, and its three back
    - what to do each second, every case, then a whole made-up session: choosing, transforming, its menu, its menu while a
      Spirit
    - the AI's line, and the Qlipha's words for he, she and they
    - the chest box: its six faces at three sizes, with and without the jacket:
      - each facing out the way the game's cubes do
      - its skin inside your skin's chest
      - the front where your chest is
      - the jacket over it
    - the lean (the top back edge stays put; the normals turn) and the bounce (still, settling, never past its limit)
    - when the chest is drawn and which arms, for every reason
    - the settings: in the right file, read as their defaults, each with its comment and name
    - the code read as text: the attachments, the checks, the messages, the screen, the drawing, the AI prompts
    - the bridge against the Female Gender Mod's own jar: every class, method and field it looks up
    - the language file and the manual's entry
  - **With the real classes (549):**
    - choosing: nonsense refused, the body and size cleaned up, changing switched off (the first choice still allowed)
    - the first join, the command, and the message
    - the Qlipha's broadcast for a he, a she and a they, with `spiritsAreGirls` on and off; a Sealer
    - the Female Gender Mod, as stand-ins made from its listing:
      - not installed: nothing
      - installed: the armor capability on the right chestplates only, and its five answers
      - reading and setting a gender (kept in its file only when it should be)
      - switching itself off when it throws
    - keeping it in step, look by look:
      - choosing
      - transforming and detransforming
      - its menu, and its menu while a Spirit
      - changing switched off
      - the setting off
      - once a second
    - the drawing, vertex by vertex:
      - the layer on both models
      - the corners where they should be, from her skin, untinted
      - the jacket shown or hidden
      - a bigger size
      - not drawn under a chestplate, invisible, Male, nothing chosen, Other masculine, a Spirit with the setting off, your
        own setting off, or with the Female Gender Mod
      - the screen's preview on you only
    - the arms: the other model draws her once (never twice), each way round; nothing chosen; a Spirit; the setting off;
      first person, each hand
    - the bounce: a drop, drawn where it swung, the setting off, settling, forgetting players out of sight
    - the screen at the smallest window (320x240) and at 427x240:
      - everything inside the panel, and no two texts overlapping
      - Done, the slider (both ends, in between, letting go)
      - Other's body, Cancel, Escape
      - starting from the Female Gender Mod's choice
    - the manual's entry: three pages
- **Planted bugs:** 121 deliberately planted bugs, all caught. They covered:
  - the rules and the Female Gender Mod's mapping
  - every case of keeping it in step
  - the chest box, its skin, its lean and its bounce
  - the settings
  - choosing on the server, the messages, the bridge, the drawing, the arms, the screen
  - the AI and Qlipha words
  - the language file and the manual
- **Older checks:** all 38,805 older checks in 63 suites pass. Four older test files were updated:
  - the settings-file check knows `[gender]` and `[body]`
  - the round-37 split check reads the longer server list
  - the manual's icon check knows the armor stand
  - the round-39 Qlipha message check passes "she"
- **Compiling:** the new and changed code compiles with no warnings against my stand-ins for Minecraft and NeoForge.
  All 465 Java files in the finished project parse.

### What I found while building it

- **The custom CR-Unit** isn't missing an armor texture, as I first thought: it's made of the Mk III suit's material. The
  Female Gender Mod would draw its shape in the Mk III suit's look, which isn't this suit's. It's covered now, like the
  dresses.
- **The screen:** "Change it later with /datealive gender." overlapped the Gender label. The rows start lower now, and a
  check makes sure no two texts on it overlap.
- **Choosing Other in the Female Gender Mod's menu** came back to it as a "new" choice a second later and was saved again.
  That was harmless, but it's fixed, and a check makes sure.
- **The lean check** looked only at corners that stayed at the top, so it couldn't fail. A planted bug showed it; it follows
  each corner now.
- **With the Female Gender Mod,** the size slider still matters (players without it see that size). The screen says so.

## Pictures

Four pictures. The screens are drawn from the real screens' own drawing, in a stand-in font. The models are drawn here from
the mod's own chest shape, on a skin I painted.

| Picture | Shows |
|---|---|
| `gender_1_screen.png` | the screen: the first join, Female with the slider, Other with a body, and with the Female Gender Mod |
| `gender_2_model.png` | masculine, and feminine at sizes 0, 50 and 100, from the front and the side |
| `gender_3_armor.png` | what the Female Gender Mod drew over this mod's chestplates, and what it draws now (illustrations) |
| `gender_4_manual.png` | the manual's new entry, all three pages |

## Things to check in game

1. Join a world: the screen asks who you are. Click Female: your model on the left changes. Drag the slider, then Done.
2. Press F5: slim arms and a chest shape in your skin's shirt. Jump: it bounces a little. Put on a chestplate: it's gone.
3. `/datealive gender`: pick Other, then Masculine. Wide arms, no chest.
4. Pick Male, become a Spirit and transform: slim arms and a chest while it lasts. Invert: the message says "her".
5. In your client settings, turn `slimArms` off: your skin's own arms.
6. With the Female Gender Mod: your choice here shows in its menu, and a change there comes here. Transform: it shows
   Female; detransform: yours again.
7. With the Female Gender Mod, put on an Astral Dress: no chest shape over it. Put on a CR-Unit: its shape, in the suit's
   texture.
8. Talk to a Spirit as Other: she uses "they".
