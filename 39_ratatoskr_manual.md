# Date A Live: the Ratatoskr Manual

An in-game guide to the whole mod: a book with 9 chapters and 65 entries, about 7,800 words on 229 pages. Everything it says
comes from the mod as it is now: recipes come from the game's own recipe list, numbers from the server's settings, keys from
your own key bindings.

The settings screen for operators, the difficulty presets and the compatibility layer (Tensura and others) are next round.

## Getting it

- **The first time you join a world**, you get one. That's a setting (`giveOnFirstJoin`, on by default). It's noted on the
  player, so dying, logging out or losing it doesn't give a second one.
- **Craft another:** a book, a redstone dust and a copper ingot (shapeless).
- **Use it** to open it. **Sneak and use it** while looking at one of the mod's blocks, and it opens that block's page.

## What's in it

| Chapter | Entries |
|---|---|
| Getting Started | the manual itself, the keys and the quick wheel, the three ways to play and the first steps |
| Spirits & Dating | meeting a Spirit, talking, gifts, dates, sealing, the Journal, the Spirit Bed, Demon Kings |
| Spirit Powers | Sephira crystals, transforming, Reiryoku and overdraw, the Spirit Tree, astral dresses, Angel weapons, the fourteen Angels, Angel uses, Resonance, the Purification Seal |
| Wizards & CR-Units | becoming a Wizard, CR-Units and bandwidth, loadout and heat, the Wizard Tree, Realizer weapons, the Fabricator, blueprints, the Restorer, the Prototype Workshop, implants, the custom CR-Unit, Monocrystal cyberware |
| AST & DEM | the AST (raids, squads, capture, the radio), DEM wrecks, DEM Threat and the Base Core, base defense, Isaac Westcott |
| Quakes & Bunkers | fissures, the Fissure Extractor, the spacequake ritual, surviving a spacequake, the Shelter, bunker kits |
| Machines & Power | Spirit Ore, the Steel Blast Furnace, the Coal Generator, the Formula Lab, cables and batteries, pipes and pumps, solar and geothermal, fuel cells, RTGs, pylons and relays, the fusion reactor |
| Space | getting to orbit, the asteroid field, living in orbit, derelicts, the Uplink, the Moon, the Lunar Ark |
| Settings & Commands | the three settings files, every gamerule, the operator commands, AI conversations |

Every item and block in the mod has a page (309 of them; the spawn eggs and Westcott's own book aside). A check makes sure of
it, so a new item without a page fails the tests.

## How it works

- **Contents and search:** the first page lists the chapters, with how many of each chapter's pages you can read. The search
  box looks through titles first, then the names of the items a page is about, then the words. Every word you type must match.
- **Links:** underlined words go to another page. Clicking an item picture opens the page about that item (its tooltip says
  where). **Back** (or Backspace) goes back where you were, through everything you followed.
- **Turning pages:** the arrows, the arrow keys, Page Up and Page Down, or the mouse wheel.
- **Recipes:** read from the game's own recipe list, so a data pack that changes a recipe changes the page too. Ingredients
  with several options cycle through them. A recipe the game doesn't have says so instead of breaking.
- **Multiblocks:** layer by layer (arrows to step through), with a count of what it takes. Every one in the book was checked
  against the shape the game itself checks for:
  - Steel Blast Furnace, Formula Lab, Fabricator platform and add-ons
  - fusion reactor, Prototype Workshop, Fissure Extractor
  - spacequake ritual circle, launch pad, geothermal plant
  - Resonance altar, Blueprint Restorer
- **Live numbers (in gold):** 126 of the server's settings appear in the text as they are now. If you change
  `timeLimitMinutes` to 30, the Dates page says 30. Switches show as on or off.
- **Your keys:** key names in the text are your own bindings, so a rebound key shows its new key.
- **Locked pages:** 9 late-game entries show as **???** until you earn the advancement they need, with a hint (Reach orbit,
  Build a shuttle, Land on the Moon). They don't show up in searches either, and links to them are greyed. Operators can switch
  locks off (`lockEntries`).
- **It remembers where you were** when you close it. Leaving a world sends it back to the contents.
- **It doesn't pause the game.**
- **Long titles:** a title that doesn't fit its row or page (in another language, say) is drawn a little smaller, and cut only
  if even that isn't enough.

### Settings

A new `[manual]` section in `datealive-server.toml`:

| Setting | Default | What it does |
|---|---|---|
| `giveOnFirstJoin` | true | a new player gets the manual |
| `lockEntries` | true | late-game pages stay locked until their advancement is earned |

## Writing and translating pages

All the text is in data files, not in the code:

- `assets/datealive/manual/<language>/book.json`: the chapters, in order
- `assets/datealive/manual/<language>/entries/<id>.json`: one file per entry

A resource pack can change them, add entries or add a language. A language without its own pages uses the English ones. Pressing
F3+T (reloading resources) reads them again.

Any mistakes in a pack are written to the game's log, starting with "Ratatoskr Manual". For example: an entry no chapter lists, a
link to an entry that isn't there, or a multiblock with a character not in its key. The rest of the book still works.

An entry looks like this:

```json
{
  "title": "Steel Blast Furnace",
  "icon": "datealive:steel_blast_furnace",
  "unlock": "datealive:moon_landing",
  "hint": "Land on the Moon.",
  "covers": ["datealive:steel_blast_furnace", "datealive:steel_ingot"],
  "pages": [
    {"type": "text", "title": "Making steel", "text": "..."},
    {"type": "recipe", "id": "datealive:steel_block", "text": "..."},
    {"type": "items", "title": "The crystals", "items": ["datealive:crystal_sandalphon"]},
    {"type": "multiblock", "title": "The furnace", "layers": [["BBB", "B.B"]], "key": {"B": "minecraft:bricks", ".": "minecraft:air"}},
    {"type": "picture", "texture": "datealive:textures/gui/manual/x.png", "width": 128, "height": 64}
  ]
}
```

- `unlock` and `hint` are only for locked entries.
- `covers` lists the items the entry is about. Their pictures open it, and so does sneak-using the manual at their blocks.
- A multiblock's layers go bottom first. In each layer, rows run from the back to the front (nearest you), each row left to
  right.

In the text:

| Write | You get |
|---|---|
| `**bold**`, `//italic//`, `##gold##` | bold, italic, gold |
| a blank line | a new paragraph |
| `[[fusion]]` or `[[fusion\|the reactor]]` | a link to the entry `fusion` |
| `{cfg:dates.timeLimitMinutes}` | that server setting's value now (`/20` after the path divides it) |
| `{key:datealive.dodge}` | the key bound to Dodge |
| `{item:datealive:steel_ingot}` | the item's name, in the player's language |

I wrote the English pages from the docs of every earlier round, plus the code where the docs didn't say.

## Install

1. Copy `src/` over your project.
2. Run `gradlew build`.

The new `[manual]` settings are added with their defaults. Nothing else in your settings changes.

### One recipe from your own files

The Spacequake Shelter's page shows its recipe from the game. That recipe is in your own project's resources (it isn't in the
zips), so it shows as long as yours is there. The check that every recipe page has a recipe counts it as present.

### What's in it

- **New code (6 files):**
  - `ManualBook`: the book's reader, its text marks, locks, search and paging. Plain Java, so it's tested without the game.
  - `ManualItem`: the item
  - `ManualService`: the first-join gift, and opening the book with what you've earned (server)
  - `OpenManualPayload`: server to player
  - `ManualClient`: loading the book for your language, and where you were (client only)
  - `ManualScreen`: the book (client only)
- **Changed code (5 files):**
  - `DateALiveMod`: the item, the "already given" flag on the player, reloading with resource packs
  - `DateALiveConfig`, `ConfigSplit`: the `[manual]` settings, in the server file
  - `KeybindHandler`: the payload
  - `ClientSession`: forgetting your place in the book when you leave a world
- **Resources:**
  - the book: `book.json` and 65 entries
  - the manual's item texture (my own design: a navy field book with Ratatoskr's cyan edge and a gold clasp) and model
  - its recipe
  - one language line

## Testing

- **New checks: 16,492**
  - **Plain Java (9,890):**
    - the reader with good and broken books: every mistake named, and the rest still read
    - every text mark, including unclosed and nested ones
    - numbers and switches as shown
    - locks, search order and limits, paging, going back
  - **The book as shipped:**
    - it reads without a problem
    - every link, item, recipe, setting, key and unlock it names is real
    - every item has exactly one page
    - all 11 multiblocks match the game's own shape checks (the Resonance altar's pillar spots are read from its block's code)
    - every title, word, item page and multiblock fits its page in Minecraft's font
    - the code around it, read as text, including that the book never reads the common (secret) settings file
  - **With the real classes (6,602):**
    - the item asking the server, and the server answering with only the mod's finished advancements
    - the first-join gift: once, the setting respected
    - the payload, capped
    - loading for a language, the English fallback, a broken pack's mistakes in the log, reloading
    - opening where you were, or at the block you're looking at (unless its page is locked)
    - every page of every entry drawn on screen, everything inside its page
    - links (locked ones greyed and dead), item clicks and tooltips, Back, the keys, searching, recipes from the game's list,
      a multiblock's layers, titles drawn smaller or cut, live settings, and the Restorer's shape against the console's own
      spots
- **Planted bugs:** 93 deliberately planted bugs: in the reader, marks, locks, search, the server side, the payload,
  loading, the screen and the settings, and 27 in the book's own pages and pictures (a broken link, a wrong setting, a
  misplaced block in each multiblock, a missing page). The first full run missed 2:
  - Letting the manual open at a locked block's page. The screen already refused it, but then it opened at the contents instead
    of where you were. A check for that catches it now.
  - A planted "word too wide for a page" that turned out to fit exactly (128 pixels). A longer one is caught.

  All 93 are caught now.
- **Older checks:** all 15,243 checks in 55 suites still pass. The settings-file split's checks learned about the `[manual]`
  section, and last round's whole-project checks (every handler hooked up, no unused imports, no stray comments) now cover this
  round's code too.
- **Compiling:** the new and changed code compiles with no warnings against my stand-ins for Minecraft and NeoForge.
  All 439 Java files in the finished project parse.

### What the tests found while I built it

- The contents page couldn't fit nine chapters. Rows now close up to fit, and a list too long for the page scrolls.
- Long titles ran into the next page, so they're drawn smaller now.
- An items page showed at most 8 items, and two of mine had more. They're split over more pages now.
- The tallest multiblocks didn't fit under the entry's title. Their blocks are drawn a little smaller there now (the fusion
  reactor at 12 pixels instead of 14).
- The lock icon was a character Minecraft's font may not have. It's drawn now.

## Pictures

Four pictures of the screen. They're drawn from the real screen's own drawing (every box, word, item and tooltip where the game
puts them), using the mod's item textures. Two things look different from the game:

- the letters are a stand-in font
- items whose textures are in your own project (the crystals, steel, the Spirit Bed and others) show as plain tiles

| Picture | Shows |
|---|---|
| `manual_1_contents.png` | the contents, and a chapter with a locked entry's hint |
| `manual_2_furnace.png` | the Steel Blast Furnace layer by layer, and the Fabricator's recipe with an item's tooltip |
| `manual_3_text.png` | live settings in gold, and links |
| `manual_4_search.png` | a search, and the Fabricator's platform and add-ons |

## Things to check in game

1. Join a new world: you get the manual. Die, rejoin: no second copy.
2. Open it, try the search ("steel", "fusion"), click a link, click an item picture, press Backspace.
3. Sneak-use it at a Fusion Controller (or any of the mod's blocks): its page opens.
4. Change `timeLimitMinutes` in `datealive-server.toml` and reopen the Dates page: the number follows.
5. Rebind Dodge and look at Keys and the Quick Wheel: it shows your key.
6. In a new world, open the Space chapter: most of it is ???. Reach orbit, and it opens.
7. Check the recipes and multiblocks against what you build. The multiblocks are tested against the game's checks; the
   recipes come from the game, so they can't be out of date.
8. With a resource pack that changes `assets/datealive/manual/en_us`, press F3+T: the book follows.
