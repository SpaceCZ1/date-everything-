# Date A Live: one quick wheel

The mod used eight keys. Now it uses four, and everything else is on the quick wheel.

| Key | What it does |
|---|---|
| **R** | The quick wheel |
| **V** | Cast the skill bound to V |
| **B** | Cast the skill bound to B |
| **Left Alt** | Dodge |

Alt + mouse wheel still changes your power, as before.

## The quick wheel (R)

It now opens for everyone, not only when you're transformed. Press R again, or Esc, to close it.

**The hub** sits in the middle of the wheel. It has four buttons, top to bottom:

- **Transform / Detransform.** The first time, you pick your favorite item first, as before.
  - A Shido's button is dim, because he draws power through his Corridors.
  - Someone with no spirit is told "Only a spirit can transform."
- **Journal:** the Spirit Journal. It's lit for everyone.
- **Spirit Tree.**
- **Astral Dress:** the dress picker. For a Demon King the button says "Demon Dress".

A button that has nothing for you is dim. Clicking it tells you why, like "Only a spirit has an astral dress to change."

**The ring** around the hub holds your skills, when you're transformed or a Shido. It works as before:

- Left click binds a skill to V, right click binds it to B, and the summons cast at once.
- Scroll the mouse wheel for more pages.
- Long names are shortened with "…" so they never cover the hub. Point at one to see it whole.

**Screen size.** The wheel fits every GUI scale. On a small screen the ring shrinks, names level with the hub move out beside
it, and two long names never cross. With no skills, the ring says what would put some there:

- "Transform to use your skills here."
- or, with no spirit, "Become a spirit, or seal one, to have skills here."

## The four old keys

- **Still in Controls, unbound.** Transform, Spirit Journal, Astral Dress and Spirit Tree are still in Controls, under
  "Date A Live Mod". Bind any of them if you want a shortcut, and it works as before.
- **Your old bindings may stay.** Minecraft saves bindings in `options.txt`, so T, J, U and K may still be bound in your game.
  To free one, click **Reset** next to it in Controls.
- **Messages.** The messages that named a key now say where it is on the wheel. For example: "Detransform first (quick wheel:
  Detransform), then use the seal." The same goes for:
  - the Sephira crystal
  - the Spirit Bed's hint
  - the level-up message
  - the dress picker, which says "Change it any time from the quick wheel (R)."
- **Controls names.** The quick wheel's name in Controls says what's on it. The four old keys say "(also on the quick wheel)".

## Install

1. Copy `src/` over your project.
2. Run `gradlew build`.

There's nothing to delete. There are no new libraries, no new network messages and no config changes.

### What's in it

- **New code:** `WheelLayout.java`. It decides where everything on the wheel goes, at any screen size. It's plain Java, so it
  can be tested at every size.
- **Changed code:**
  - `AbilityWheelScreen.java`: the hub, the ring around it, the new hints
  - `KeybindHandler.java`:
    - the four keys unbound
    - R opens the wheel for anyone
    - Transform is one method that the wheel and the key share
  - Messages: `AstralDressScreen.java`, `CrystalRelease.java`, `SephiraCrystalItem.java`, `SpiritBedScreen.java`,
    `SpiritProgress.java`
  - A comment in `SpiritTreeScreen.java`
- **Resources:** `lang/en_us.json` (the names in Controls).

## Picture

`quick_wheel.png` is my own mock, not a screenshot. It uses the wheel's real colours and the positions `WheelLayout`
gives at GUI scale 3 on 1280x720. It shows two wheels:

- a transformed Zafkiel, with skills on V and B and the pointer on Gimel
- someone with no spirit yet

## Testing

- **New checks:** 1,100 new checks.
  - `WheelLayout`, at 18 screen sizes, with 1 to 8 skills and names of every length:
    - names stay on the screen, clear of the hub and of each other
    - each hub button is exactly where it's drawn
    - pointing towards a skill picks that skill
    - nothing on the ring is picked over the hub
    - the hint lines fit
  - The wheel itself, run on a stand-in game with the real key code:
    - what it shows a spirit, a spirit who isn't transformed, a Shido, someone with no spirit, and a Demon King
    - every click: binding to V and B, each hub button, the dim buttons, clicks between buttons
    - pages and scrolling
    - closing with R and Esc
    - the default keys, R opening it for anyone, and the four old keys still working when bound
  - The code read for the rest: the keys, every network message registered as before, and no message naming T, J, U or K.
- **Planted bugs:** 47 deliberately planted bugs were all caught.
- **Older checks:** all the earlier suites still pass.
- **Compiling:** every changed file compiles cleanly against my stand-ins for Minecraft. That now includes the real
  `KeybindHandler`, which I couldn't compile before.
- **Not run in game:** it still needs a real build.

## Things to check in game

1. Press R with no spirit. You should see only the hub, with the Journal lit. Open the Journal from it.
2. As a spirit who isn't transformed, press R and click Transform. The first time, the favorite item picker comes up. Press R
   again: the button now says Detransform, and your skills are around it.
3. Bind a skill with a left click and one with a right click, then cast them with V and B.
4. Open the Spirit Tree and the dress picker from the hub.
5. Try each GUI scale your window allows, and a small window. Nothing should overlap.
6. In Controls, T, J, U and K should be free. If your old bindings stayed, click Reset.
