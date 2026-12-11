# Date A Live: the settings in three files

Until now every setting was in one file, `config/datealive-common.toml`. NeoForge never sends that file to players, so on a
multiplayer server each player's game read its own copy. If the server's copy was changed, players' windows and tooltips
could show numbers the server doesn't use (the Workshop's materials and stats, a blueprint's quality bonus, how full a Reiryoku
Container looks, how many uses a blueprint has left).

Now the game's settings are in a **server config**. NeoForge sends it to every player who joins, so everyone sees the server's
numbers. It can also be set per world.

## The three files

| File | What's in it | Who uses it |
|---|---|---|
| `config/datealive-server.toml` | Every game setting: `[talks]`, `[gifts]`, `[comments]`, `[dates]`, `[summon]`, `[ast]`, `[inverse]`, `[fraxinus]`, `[home]`, `[sandalphon]` breakTerrain, `[progression]`, `[research]`, `[fabricator]`, `[wizard]`, `[reiryoku]`, `[fissures]`, `[extractor]`, `[ritual]`, `[spacequakes]`, `[ships]`, `[cargo]`, `[bandersnatch]`, `[restorer]`, `[quality]`, `[prototypes]` | The world. Sent to each player who joins. |
| `config/datealive-common.toml` | `[ai]` and everything under it (which AI, the API keys, models, limits), and `[research]` formulaCraftingRecipe | Only the machine that runs the world. Never sent to anyone. |
| `config/datealive-client.toml` | `[sandalphon]` twoHandedFirstPerson, `[weapons]` heavyAttacks, screenShake, cameraRecoil | Each player, for their own view. |

- **Per world:** a copy at `saves/<world>/serverconfig/datealive-server.toml` (on a server, `world/serverconfig/`) overrides
  the shared file for that world only. Without one, every world uses `config/datealive-server.toml`.
- **The API keys stay private.** They're in the common file, which is never sent. Nothing secret is in the server file, since
  every player gets a copy of it.
- **Why the recipe switch stays in the common file:** recipes are read before a world opens, and the server file only loads
  with the world.
- **The four first-person settings** are each player's choice, so a server can't change how your game looks.
- Edit the server file with the world closed (or the server stopped), so the players get the new numbers when they join.

## Your old settings

Nothing to do. The first time the game starts with this update, the settings in your old `datealive-common.toml` are copied
into the new server and client files, before NeoForge loads them. The game log says "Date A Live: copied your settings from
datealive-common.toml into ...". After that, NeoForge tidies the old file, so it only keeps the AI's settings and the recipe
switch.

- The copy only happens when a new file doesn't exist yet, so it never overwrites one.
- It never copies the `[ai]` sections, or any line that looks like an API key, into the new files.
- A dedicated server only gets the server file.

## Install

1. Copy `src/` over your project, after the earlier zips (or just use the everything zip).
2. Run `gradlew build`.

### What's in it

- **New code:** `ConfigSplit`, which copies the old settings into the new files once. It's plain Java and only reads text.
- **Changed code:**
  - `DateALiveConfig`: one builder for each file, the settings moved to theirs
  - `DateALiveMod`: registers the three files, after the copy

No resources changed. No setting was renamed, added or removed, and no default changed.

## Testing

- **New checks: 40.**
  - **The files:** each of the 412 settings is in exactly one of the three files, and none is lost or added. The common
    file has only the AI's settings and the recipe switch, the client file only the four view settings, and the server file has
    no keys, URLs, models or providers.
  - **The copy:**
    - every table of the server file, from an old file holding all 412 settings
    - nested tables, a list across several lines, Windows line ends
    - never the AI's tables however they're written, never a key line even one pasted under another table, no comments
    - written once, never over an existing file, nothing when there's nothing to copy, no client file on a server
    - it never throws
  - **The code:** the mod copies first, then registers the three files.
- **Planted bugs:** 24 planted bugs were all caught. The first run missed one (a key line pasted under a game table), so I
  added a check for it.
- **Older checks:** all 10,057 checks in 29 suites pass. Five older checks looked for game settings in the common file. They
  now look in the server file.
- **Compiling:** everything compiles cleanly against my stand-ins, and all 318 Java files in the finished project parse.
- **Not run in game:** it still needs a real build.

## Things to check in game

1. Start the game once. The log says it copied your settings. `config/` now has `datealive-server.toml` and
   `datealive-client.toml`, and `datealive-common.toml` keeps only `[ai]` and `[research]` formulaCraftingRecipe.
2. Change `[prototypes] damagePercent` in the server file on a test server, and join from another computer. The Workshop and
   the weapon's tooltip show the server's numbers.
3. Put a `serverconfig/datealive-server.toml` with `[ships] rarity = 20` in one world's folder. Only that world gets more wrecks.
4. Set `[weapons] screenShake = false` in your client file. Only your view stops shaking.
