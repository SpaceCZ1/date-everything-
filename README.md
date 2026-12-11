# Date A Live: everything so far

This one zip holds the latest version of every file changed or added since the first review. It replaces all the earlier zips, so you
don't need any of them. If you already copied some of them in, that's fine: copy this over them.

## Install

1. Copy `src/` over your project. New files are added and changed files are replaced (457 Java files, 1368 resource files).
2. Delete the 4 files listed below.
3. Add this line to the `[[mods]]` section of your `neoforge.mods.toml` (in `src/main/resources/META-INF/`, or
   `src/main/templates/META-INF/` if you started from the NeoForge MDK), under `modId=...`:
   `enumExtensions="META-INF/enumextensions.json"`. It lets the heavy weapons' swing show in third person.
4. Add GeckoLib and Player Animation Library to `build.gradle` and `neoforge.mods.toml`. The lines to copy are in
   `docs/12_full_body_and_halvanhelev.md` under "Install". Put both library jars in your game's `mods` folder too.
5. Run `gradlew build`, then start the game once. The settings files are created in `config/` (or get the new settings), and anything
   you already set is kept: `datealive-server.toml` (the game's settings), `datealive-common.toml` (the AI's) and
   `datealive-client.toml` (your first-person view). See "All settings" below.
6. If you want AI conversations: in `config/datealive-common.toml`, set `provider` and paste your API key (see "AI conversations" below).

## What to delete

### From your project (`src/main/java/datealive/`)

| File | Why |
|---|---|
| `DialogueScreen.java` | The old one-question dialogue window. The conversation window replaced it. |
| `ProcessDialoguePayload.java` | Its network message. Talks now use `StartConversationPayload`, `ChatMessagePayload` and `FinishConversationPayload`. |
| `SpiritActiveAbilitiesHandler.java` | A second copy of the Zafkiel timeouts, flight, Gabriel's songs and the auto-dodge: every effect ran twice. `SpiritFormEvents` does it all now. |
| `SpiritDropsHandler.java` | Dropped a second, random crystal. Crystal drops are in `SpiritDeathHandler` only now. |

The zip contains these 4 as empty files that say "DELETE THIS FILE". Copying the zip over your project already makes them harmless,
and deleting them afterwards tidies up.

### From your resources (optional)

Gabriel's mic, Haniel's broom, Metatron's feathers and Rasiel's book are no longer items (round 13). Their item models in
`src/main/resources/assets/datealive/models/item/` (`gabriel_mic.json`, `haniel_broom.json`, `metatron_feather.json`,
`rasiel_book.json`) and their pictures in `textures/item/` aren't used any more and can be deleted. Keep
`textures/entity/haniel_broom.png` and `textures/entity/rasiel_book.png`: those are the new models.

Satan's feathers and Beelzebub's tome are no longer items either (round 14): `models/item/satan_feather.json`,
`models/item/beelzebub_tome.json` and their pictures in `textures/item/` can go. Keep `textures/entity/satan_cannon.png` and
`textures/entity/beelzebub_tome.png`. The seven weapons that got 3D models in round 14 use new textures, so their old flat
pictures (`textures/item/camael_halberd.png`, `michael_halberd.png`, `nahemah_sword.png`, `lucifugus_saber.png`,
`zafkiel_pistol.png`, `zafkiel_musket.png`, `raphael_lance.png`) can go too, if you have them.

### Old downloads

You can delete the earlier zips and loose files from these chats: `data_fixes.zip`, `date_a_live_ai_talks.zip`,
`date_a_live_dates_journal.zip`, `date_a_live_steel_ast_inverse.zip`, `date_a_live_squads_camps_beds.zip`,
`date_a_live_timers.zip`, `date_a_live_advancements_seal.zip`, `date_a_live_sandalphon_sword.zip`,
`date_a_live_charging_sandalphon.zip`, `date_a_live_sandalphon_two_handed.zip`,
`date_a_live_sandalphon_edge.zip`, `date_a_live_sandalphon_hands.zip`,
`date_a_live_sandalphon_heavy_swing.zip`, `date_a_live_sandalphon_slash_arc.zip`,
`date_a_live_sandalphon_better_combat.zip`, `date_a_live_sandalphon_heavier.zip`, `date_a_live_spirit_weapons.zip`, `date_a_live_full_body_halvanhelev.zip`,
`date_a_live_angels_zadkiel.zip`, `date_a_live_rest_of_weapons.zip`, `date_a_live_astral_dresses.zip`, `date_a_live_astral_dresses_2.zip`, `date_a_live_astral_dresses_3.zip`, `date_a_live_astral_dresses_4.zip`, `date_a_live_spirit_progression.zip`, `date_a_live_quick_wheel.zip`, `date_a_live_formula_research.zip`, `date_a_live_wizards.zip`, `date_a_live_spacequakes.zip`, `date_a_live_dem_ships.zip`,
`date_a_live_settings_files.zip`, `date_a_live_power.zip`, `date_a_live_dem_threat.zip`, `date_a_live_bunkers.zip`, `date_a_live_neural_augmentation.zip`, and any single `.java` files
from the first review. Everything in them is in this zip, in its latest version.

### One thing to check

Minecraft 1.21 only reads the folders `data/datealive/recipe/` and `data/datealive/loot_table/` (no "s"). If your own recipe for the
Spacequake Shelter is in a folder called `recipes`, move it into `recipe` and delete the empty `recipes` folder (and any old
`spirit_formula.json` in it: this zip has the Spirit Formula's recipe in `recipe/`, switched off unless the config says). Do the same for an old `loot_tables` folder: this zip already has a loot table for every block.

## What we did, round by round

### 1. The review: bug fixes

About 100 fixes, each marked with a `// FIX:` comment in the code. The main ones:

- **Broken features:** the mod had no creative tab; the AST Radar block was registered as a plain block; worn armour was invisible on
  spirits and AST soldiers; AST soldiers from tents and rituals floated around without gear or attacks; the colour codes in item names
  were damaged; Camael's fire overlay was never switched off.
- **Duplicate systems:** sealing was coded twice, the spirit abilities ran twice (double drain, double buffs), crystals dropped twice,
  and one network message was registered in two places.
- **Logic:** a Shido's power now comes only from the spirits he sealed, and the same spirit sealed twice counts once. Losing a spirit
  while offline is remembered. Only a player's hits cost affection. Shift+right-click no longer switches the mode twice. Clones fight
  for you and don't burn in daylight. The Zafkiel bullet hits the nearest target, and walls stop it.
- **Zafkiel's time rewind:** each dimension keeps its own history, and chests, barrels and machines are never rewound or emptied. A
  dead player's gear and things you threw away are never erased.
- **Security:** the server used to trust whatever the client sent (seal any entity, pick any ability, store any text). Every network
  message is now checked.
- **Lag and crashes:** craters are carved over several ticks instead of all at once, there is far less particle and data traffic, and
  leftovers from one singleplayer world no longer leak into the next.
- **Machines:** energy shows correctly in the screens, and breaking a machine drops what's inside.
- **Data:** loot tables for every block, and mining tags.

### 2. Talking to spirits

- A more natural **dialogue bank** (scripted lines for every spirit, personality and stage).
- **Full conversations**, like Warframe NPC chats. A talk has several questions with good, okay and bad answers. A really bad answer ends
  it at once and costs affection, and the window shows a result card at the end.
- **AI conversations:** with an AI provider set, you type what you want and she answers. The AI decides how much she liked it, within
  safe limits. Spirits get random names and personalities and remember notes about you.
  - Providers: Claude, ChatGPT, Gemini, or Ollama on your own computer. Scripted talks stay as the fallback.
  - The API key lives only in `config/datealive-common.toml` on the machine that runs the world, and is never sent to players. You can
    also use the `ANTHROPIC_API_KEY`, `OPENAI_API_KEY` or `GEMINI_API_KEY` environment variables.

### 3. Dates, speech bubbles, Spirit Journal

- **Dates:** ask her out from the dating menu. She names a place (a flower field, a beach, a village...). Take her there in time and talk
  to her there for a bonus.
- **Speech bubbles** over spirits' heads: gift reactions in her voice, and comments on the world (night, rain, a new biome, the Nether,
  low health...).
- **Spirit Journal** (on the quick wheel): every spirit you've met, with affection, talk history, gifts, dates, memories and where she is. Sealed spirits
  can be **summoned** from anywhere.

### 4. Steel, recipes, date events, AST raids, Demon Kings

- **Steel Blast Furnace:** a 3x3x3 brick multiblock that turns iron and coal into steel.
- **All the missing recipes** (Steel Block, Coal Generator, AST Fabricator, AST Radio, Crystal Radar, Resonance Core), loot tables and
  mining tags.
- **Date events** at the date spot: she wants something (a flower, something sweet...), monsters attack, she wants you to stay close,
  or she lost her ribbon. Handling it well raises the date bonus.
- **AST alert:** spirit activity raises it. At 70% a strike team comes after a sealed spirit near you. Win and you get steel.
- **Demon Kings:** every spirit can fall into despair and turn into a Demon King. Beat her, then reach her in a talk to bring her back.

### 5. AST squads, capture, Fraxinus, spacequakes, Spirit Beds

- **AST squads** with Captain, Sniper, Bombardier and Vanguard roles. They focus fire, circle the target, fall back when hurt, call
  for backup once and lose their nerve when the Captain dies. Every shot is warned first. Elites have Realizer shields.
- **Capture:** a weak raid target gets a containment field. Break it in 10 seconds, or she's taken to an AST camp 300-500 blocks away.
  A radio intercept gives you the coordinates. Break the lock on her cell to free her.
- **Ask Fraxinus:** a hint button in the talk window. It's usually Reine, who's right; sometimes Kannazuki, who isn't.
- **Spacequake warnings:** a countdown bar with time, distance and direction. Stand by your shelter and the blast can't hurt you.
- **Spirit Bed:** a home for a sealed spirit. You set her area (4-32 blocks), she does her 3 jobs there (farming, fishing, mining,
  cooking, guarding, animal care...) and puts what she makes in a chest by the bed. She sleeps there at night. Switch her jobs in the
  Journal.

### 6. Talk and gift timer settings

- `[talks] cooldownSeconds` and `[gifts] cooldownSeconds` set how long you wait before talking to the same spirit again, and
  before she takes another gift: `0` = no wait, otherwise seconds (default 600, the old 10 minutes). The dating menu and the
  "too early" messages show the time left.

### 7. Advancements, item search, Purification Seal, new speech bubbles

- **Advancements:** a Date A Live tab (L) with 21 advancements that walk a new player through the mod: talks, Fraxinus, gifts, dates,
  sealing, summoning, Spirit Beds, Demon Kings, AST raids, shields and camps, shelters, steel, crystals.
- **Favorite item search:** a search box in the "Choose your Favorite Item" window. Names or ids, several words must all match.
- **Purification Seal** (gold, amethyst, paper): gives up your Sephira crystal. In survival the crystal is lost and the seal is used up,
  but you can use another crystal later. In creative the crystal comes back. Detransform first.
- **New speech bubbles:** drawn on the screen like a comic at her head, so nothing cuts them off. Hidden behind walls, smaller when
  far away, and they fade out.
- **Fixes:** the Spirit Bed window's text wraps inside the window, and the window grows to fit it. The Journal's job lines wrap too.

### 8. Sandalphon's broadsword model

- Your cyan-inlay greatsword model is now the look of Broadsword - Sandalphon, with a glowing inlay and orb. The old
  `textures/item/sandalphon_sword.png` is no longer used.

### 9. Charging Sandalphon

- Hold right-click with Sandalphon: the cyan lines glow brighter, a chime plays at full charge (1 second), and the blade pulses.
  Let go then for an Energy Slash (normal cost and cooldown). Letting go early does nothing.
- Only someone who has Energy Slash can charge (a transformed Sandalphon spirit, or a Shido who sealed her).
- You can delete `claude/SandalphonSwordItem.java` and `claude/SandalphonClientEvents.java` from your Claude project's files: the
  versions in this zip replace them.

### 10. Sandalphon held with both hands

- First person, like Timeless and Classics Zero: your own two arms on the grip, and the sword breathes, rises when you switch
  to it, is raised while charging (shaking when full) and carried low while sprinting. The blade leans to the upper right,
  you see its edge, not its flat (except while charging, to show the glow), your fists hold the grip from the side, and it
  doesn't dip after attacks. Left-handed players get the mirror image.
- Attacks swing like Better Combat, in a combo: a slash from behind your right shoulder across to the left, a reverse slash
  back to the right, then a slam onto what you're looking at. Each is heavy (1.2 s): heaved back, slow to get going, fastest
  at the hit, edge first with your body turning into it, carried on by its weight, and brought back. Attack again as one
  finishes and the next flows on from there; after half a second's pause the combo starts over.
- Like Better Combat, the blow lands when the swing gets there, on what's under your crosshair then, and a click during a
  swing starts the next one as soon as it can (`[weapons] heavyAttacks`; first person only).
- Third person: both hands on it, blade raised at 45° (round 11 adds the swing).
- Your new 61-part greatsword model, with the charge glow remade to fit it.
- `[sandalphon] twoHandedFirstPerson = false` brings back the normal one-handed view.
- Don't add `GreatswordClientEvents.java` from the model zip (it looks for a `GREATSWORD` item that doesn't exist); its pose
  is in `SandalphonClientEvents.java` now.

### 11. Spirit weapons

- Weight: a whoosh as each swing starts, a thud and a small jolt of the view when a blow lands, and a cyan trail behind
  Sandalphon's blade.
- Third person (F5): your arms swing through the combo, your body turning into it, and other players see it too.
- Camael's and Michael's halberds (slower, longer reach) and Nahemah's sword (quicker) get the same heavy combo.
- Zafkiel's guns, like TaCZ: sneak to aim (the gun comes up to the crosshair and the view zooms), recoil that kicks the gun
  and your aim up, sway when you turn, a lowered gun while sprinting. Shooting no longer swipes the gun like a punch.
- The charged Energy Slash is a big glowing crescent that flies through everything for about 36 blocks, hits every creature
  it passes through, and cuts a path through the ground (`[sandalphon] breakTerrain`). The normal slash is a smaller crescent.
- Halvanhelev: the throne's pieces gather above you into a giant Sandalphon that comes down in front of you and tears a
  trench 34 blocks long.
- Needs the `enumExtensions` line from Install, step 3. `[sandalphon] heavyAttacks` moved to `[weapons] heavyAttacks`.

### 12. Full-body animations and the new Halvanhelev

- Needs two libraries, GeckoLib and Player Animation Library (Install, step 4).
- Third person (F5), and other players see it:
  - Your whole body moves: you step into each blow, lean into it and twist. Walking, only your upper body swings.
  - Charging Sandalphon raises it over your right shoulder, and letting go swings it down with a lunge.
  - Casting Halvanhelev, you hold the giant sword up and bring it down with it.
  - Zafkiel's guns are raised to aim when you sneak, and kick with each shot.
- Halvanhelev is a GeckoLib model: Sandalphon's throne rises behind you, shakes and bursts, and its pieces tumble up into the
  giant sword.

### 13. The angels in the skills, riding Zadkiel, Michael's Key

- Yoshino's puppet: right-click and it grows into Zadkiel, a giant frost rabbit you ride.
  - Left-click: a freezing claw.
  - Right-click: a cone of frost breath that also turns water to ice.
  - Hold jump: a big hop.
  - Riding costs Reiryoku each second. It vanishes when you sneak off or run out.
- Gabriel's organ rises behind you while a song plays, and blasts for Rondo, Solo and Symphony. Her mic is gone.
- Haniel's broom floats at your side for her skills. For Mirror Shield, its mirror becomes a shield before you.
- Rasiel's book floats open before you for her skills. Her broom and book are no longer weapons.
- Metatron: "Summon Cannons" toggles six floating cannons. They shoot hostile mobs by themselves, and Kadour, Artelif and Shemesh
  fire from them. Her feathers are gone.
- Michael's Key: a 3D key staff, held like a lance. It thrusts, then turns like a key in a lock, and leaves a golden keyhole on
  what it hits.
- All the new models are GeckoLib models of my own design.
- Fix: Halvanhelev now faces the way you cast it (it was always drawn facing south).

### 14. The rest of the weapons, flying cannons, the dark angels

- Metatron's cannons fly: they circle you and dart out in turn to shoot. Her skills fire from them, after which they gather
  behind you for 2 seconds.
- "Cannon Auto-Fire", a new wheel ability, turns their shooting by themselves on and off. It's on to start with.
- Satan: "Summon Dark Cannons", six dark cannons that act like Metatron's. Her skills fire from them. Her feathers are gone.
- Beelzebub: a dark book floats before you for Grimm Tale and Shadow Spawn. Her tome is gone.
- Raphael's lance: thrust like Michael's Key, and each thrust blows a spiral of wind that hurts and pushes back.
- Camael's halberd unfolds into a cannon for Megiddo, and the blast fires once it has.
- 3D models for Camael's and Michael's halberds, Nahemah's sword, Lucifugus's saber, Zafkiel's pistol and musket, and
  Raphael's lance.
- Fix: Michael's Key is held with both hands in third person (it wasn't switched on in round 13).

### 15. Astral dresses, and the cannons gather first

- Astral dresses: three designs each for Sandalphon, Zafkiel, Camael and Zadkiel, the first like her own and two new ones. They
  are GeckoLib models that move with you and cover you fully, with skirts that swing with your legs.
  - A picker opens the first time you transform as one of them. U opens it again any time.
  - Your pick is kept for each spirit. All three protect the same.
  - Spirits you meet wear the first. The other ten spirits follow in later rounds.
- The cannons now gather behind you before a skill fires from them, and fire as they arrive.
- Fix: Beelzebub and Lucifugus now get their dress when they transform.

### 16. Astral dresses, part 2

- Three astral dresses each for Raphael, Gabriel, Haniel and Metatron, the first like her own and two new ones, so eight
  spirits have their dresses made.
- Fix: on four of round 15's dresses, a few pieces rising from the head leaned forward. They sweep back now.

### 17. Astral dresses, part 3

- Three dresses each for Rasiel, Michael and Nahemah, the first like her own and two new ones, so eleven spirits have their
  dresses made. Satan, Beelzebub and Lucifugus come next.
- Nahemah's are demon dresses: her picker says "Nahemah's Demon Dress", and so does the message when you pick one. The other
  inverted spirits will get the same.
- Fix: on Zadkiel's El, the white lining of the hood and the frill inside the coat showed on the outside. They're inside now.

### 18. Astral dresses, part 4 (the last)

- Three demon dresses each for Satan, Beelzebub and Lucifugus, the first like her own and two new ones. All fourteen spirits
  now have their three dresses, 42 in all.

### 19. Spirit progression

- Each spirit power has its own level and Spirit Tree (on the quick wheel): a Resonance partner has a separate tree, and so does each
  spirit a Shido sealed. Using skills earns experience, and each level gives points.
- Spirits start with two skills each. The rest open in order with level and points, and the strongest needs level 30.
- Upgrades cover attack, defense, Reiryoku efficiency, casting speed, Reiryoku capacity and recovery, five ranks each.
- Reiryoku starts at 40% and grows with the level.
- The astral dress has tiers: basic, then middle at level 10 (adds the shoes), then high at 50 (adds the crown). A higher tier
  protects more, but the AST notice it more and it costs more Reiryoku to keep on.
- The dress wears out and tears. A torn dress gives a quarter of its armor while it mends, which takes time and Reiryoku.
- Reiryoku overdraw: casting without enough Reiryoku costs health and Spiritual Instability. Past 90%, small spacequake
  shockwaves go off around you, and can leave craters (never chests).
- Six gamerules switch it all, per world. `spiritProgression false` gives every spirit everything at once. The numbers are
  in the config's `[progression]` section.
- Operators get `/spirit info | level | xp | points | reset | calm`.
- Spirits from before this update start at level 1 (see `docs/19_spirit_progression.md` to keep things as they were).

### 20. One quick wheel

- Four keys instead of eight: **R** the quick wheel, **V** and **B** cast, **Left Alt** dodge.
- The quick wheel opens for everyone. Its hub has Transform / Detransform, the Journal, the Spirit Tree and the Astral Dress
  picker. Your skills are around it, as before.
- The other four keys are still in Controls, unbound. If T, J, U or K stay bound from before, click Reset next to them.
- The wheel fits every screen size, and messages say where things are on it ("quick wheel: Journal").

### 21. Formula research

- Spirit Formulas are researched now, not crafted. The old recipe is off; config `formulaCraftingRecipe` brings it back.
- Find a **Blank Formula** (village chests 10%, ruins 15%, old archives 25%) and a **Formula Blueprint** (2%, 5%, 12%; you keep it).
- Build a **Formula Lab**: a 3x3x3 cube of Lab Casing behind the Formula Lab Console, with three glass windows and an empty
  chamber in the middle. Power (Forge Energy, 100,000 FE a research) goes into the console or any casing.
- Put in the Blank Formula, the blueprint and the materials (4 diamonds, a spirit ore, 2 steel), press Research, and keep the
  Reiryoku needle inside the drifting band until the formula is written. A failure costs the materials; the Blank Formula and
  the blueprint come back. The server replays the minigame, so it can't be cheated.
- Four gamerules (`formulaResearch`, `formulaLoot`, `researchMinigame`, `researchDifficulty`) and a `[research]` config section.
  Details in `docs/21_formula_research.md`.

### 22. Wizards (Realizer Bandwidth), the Fabricator's add-ons, blueprints

- A **Realizer License** makes you a **Wizard**: you fight in a CR-Unit instead of with spirit powers (never both). The quick
  wheel's hub has **Loadout** and **Wizard Tree** for a Wizard, and your techniques go around it.
- **Realizer Bandwidth:** you run the smaller of what your CR-Unit can run (its pieces and Bandwidth Coils) and what you can
  handle (your level). Four kinds of module (Flight Thrusters, Territory Shielding, Weapon Overclock, Reiryoku Scanner), each
  in three tiers. You can't run every best module at once, so you build for a role.
- **Heat:** flying, the Territory and techniques heat the CR-Unit; shots heat each weapon. At the top it locks out until it
  cools.
- **The Wizard Tree:** 50 levels from fighting with Realizer weapons, six upgrades, and six techniques (Emergency Vent,
  Thruster Burst, Scanner Pulse, Territory Bind, Overdrive, Territory Crush). There's a HUD and a scanner compass.
- **The Fabricator** takes add-ons around its platform (Realizer Calibrator, Precision Forge, Mana Reactor, Assembly Arms).
  It has 31 recipes in three tiers: Mk I, II and III CR-Units, the modules, a Laser Blade, a Sniper Rifle and a Heavy Blaster.
  It has Fill and Clear buttons, and runs on power.
- Tier II and III need **Fabricator Blueprints**, researched in the Formula Lab (the arrows by its title pick the project).
- Six gamerules (`wizardProgression` false gives every Wizard everything but the gear) and the `[wizard]`, `[fabricator]` and
  `[research.blueprints]` config sections. Details in `docs/22_wizards.md`.

### 23. Spacequakes remade: fissures, Reiryoku, the ritual, DEM's CR-Units

- Rare **fissures** on the surface hold raw Reiryoku and refill each day. The Crystal Radar and a Wizard's scanner find them.
- A **Fissure Extractor** on a fissure, with 8 **Extractor Casings** round it, fills **Reiryoku Containers** on FE power.
- A **Blank Ritual** with 8 full containers around it, plus a Spirit Formula used on it, starts a spacequake there. The formula
  on its own does nothing now. The containers come back to you empty. Breaking the lit circle in time calls it off.
- Spacequakes: the crater, the spirits, the squad and the countdown come from the config. They sometimes leave a new fissure.
- Full containers go into the Fabricator's Mk II, Mk III and new **DEM CR-Units** (Mk II Vanargand, Mk III Pendragon). DEM
  units have more bandwidth and hit harder, but run hot. Fill swaps in full containers, and the empty ones stay in the grid.
- Three gamerules (`spacequakeRituals`, `fissureRecharge`, `spacequakeCraters`) and the `[reiryoku]`, `[fissures]`,
  `[extractor]`, `[ritual]`, `[spacequakes]` and `[wizard.dem]` config sections. Details in `docs/23_spacequakes.md`.

### 24. AST and DEM: crashed ships, the Bandersnatch, blueprints and prototypes

- Crashed **DEM ships** lie around the overworld (about one chunk in 360). Each is guarded by **Bandersnatch**, DEM's unmanned
  Wizard units (a new mob with its own model): lasers at range, a blade up close, a Territory that soaks up hits. Beat 2 waves
  and the ship's **cargo crates** open: damaged blueprints, DEM logbooks, Bandersnatch parts and supplies.
- A **Blueprint Restorer** (a console on 3x3 Restorer Frames, a Holo Emitter each side, FE power) mends a damaged blueprint:
  turn the circuit's tiles before the clock runs out. The score decides the blueprint's **quality**, Common to Legendary, and
  what the Fabricator makes with it gets a bonus (more armor, bandwidth or damage, or a second module).
- A modular **Prototype Workshop** (Workshop Plating, a controller, Assemblers, Analyzers, Capacitor Banks, a Fusion Forge, FE
  power) builds the players' own **weapons** and **CR-Unit modules** from 20 parts. 14 of them are researched from scratch:
  each hides a code that you work out with tests, helped by the clues in the logbooks.
- Six gamerules (`directBlueprints` true skips it all: finished blueprints and schematics in the crates) and the `[ships]`,
  `[cargo]`, `[bandersnatch]`, `[restorer]`, `[quality]` and `[prototypes]` config sections. Details in `docs/24_dem_ships.md`.

### 25. The settings in three files

- The game's settings are now in `config/datealive-server.toml`, which NeoForge sends to each player who joins, so everyone's
  windows and tooltips show the server's numbers. A world can have its own copy in its `serverconfig/` folder.
- The AI's settings, with the API keys, stay in `config/datealive-common.toml`, which is never sent anywhere. Each player's
  first-person view settings are in `config/datealive-client.toml`.
- Settings you'd changed in the old file are copied into the new ones the first time the game starts. Details in
  `docs/25_settings_files.md`.

### 26. Power: solar, geothermal, fuel cells, RTGs, pylons, relays and fusion

- **Solar Panels** and **geysers**: clusters of 2 to 5 vents deep underground (new chunks), found with the **Geo Probe**. Wild
  ones erupt. A **geothermal plant** on each vent (a turbine, 8 casings, up to 8 Heat Exchangers) makes steady power.
- A **battery bank** of any shape (Battery, Advanced and Quantum Cells, input and output ports), **cables** in three tiers, and
  our own **fluid pipes**, **tanks** and **Electric Pumps** for water.
- Mid game: a **High-Voltage Electrolyzer** fills **Pressurized Fuel Canisters** with hydrogen, a **Chemical Processor** makes
  hydrazine, and a modular **fuel cell stack** burns them. Too few Pressure Regulators and it ruptures.
- For outposts: **Military RTGs** (a sealed core from a DEM wreck's isotopes) give a small, steady output forever. They run
  **Territory Perimeter Pylons** (a wall monsters can't cross) and **Orbital Relays** (power without cables, on your own channel).
- End game: the 5x5x5 **fusion reactor**, burning deuterium and tritium (or hydrogen with Reiryoku, by config). Without coolant
  it melts down.
- Five gamerules (`powerFailures` false: ruptures and meltdowns become safe shutdowns) and the `[power]` server settings, 107 in
  all. Details in `docs/26_power.md`.

### 27. DEM Threat: a wanted level, raids, and base defense

- A hidden **DEM Threat** (0 to 100), shown as five stars at the top right and in the journal. Only spirits and Shidos build it:
  sealing spirits, harvesting fissures (more so with many Extractors at work), killing DEM's units and clearing their wrecks. It
  fades when you lie low, and a **Signal Scrambler** takes 20 off.
- From two stars, **strike teams**, warned of 30 seconds ahead on DEM's radio: Bandersnatch in **drop pods**, then a **Nibelcol**
  swarm, then ranked **Adepti** (3 to 10), and at five stars sometimes **Ellen Mathers** or **Artemisia**, who withdraw when beaten.
  They go for your **Base Core** (one per player), else a Fissure Extractor of yours, else you. Win for salvage; a breach takes
  the core offline and DEM take your stored Reiryoku.
- Defenses: the **Territory Shield Generator** (an FE-powered dome that throws DEM out and stops their shots, with Territory
  Amplifiers), and **Reiryoku Beam and Pulse Turrets** fed by **Reiryoku Conduits** from Extractors or containers.
- Five gamerules (`demRaidGriefing` off by default: a breached core doesn't blow up), the `[dem]` server settings (106 in all)
  and the `/demthreat` command. Details in `docs/27_dem_threat.md`.

### 28. Bunkers: the Spacequake Shelter, built big

- **Bunker Kits** (Small, Medium, Large) build Prefab-style structures around a Spacequake Shelter: right-click the ground, pick
  one of **eight designs** (underground, on the surface, one or two floors) in a picker with a floor-by-floor map, turn and move
  it, see a **ghost preview** in the world (what's in the way in red), and it's built all at once.
- The Shelter is now a **Shelter Core with HP**. A bunker's core protects everyone **inside the whole bunker**, turned as built;
  a lone Shelter still protects 6 blocks round. A spacequake's crater now **stops at a shelter's walls** instead of being called
  off (`wholeQuake` brings the old way back).
- Spacequakes, explosions (the walls hold, the core pays), mining its walls (slow, except for its owner) and DEM and AST raids
  (they lay siege to it) wear the HP down. Repairs: iron, steel or obsidian in its slot or by hand, FE, and a slow self-repair.
- Five gamerules (`bunkerKits`, `bunkerDamage`, `bunkerWalls`, `bunkerSieges`, `bunkerSelfRepair`), the `[bunkers]` server
  settings (33), and designs a data pack can add. Details in `docs/28_bunkers.md`.

### 29. DEM Neural Augmentation (the Wizard Path)

- **Eleven DEM bio-implants** for **eight body slots** (brain, eyes, heart, lungs, spine, arms, legs, skin), crafted from DEM parts
  and installed at a **Neural Surgery Station** (FE, a body diagram, 5 seconds of surgery). Licensed Wizards only.
- They raise the CR-Unit's **bandwidth cap**, slow **Neural Strain**, and add attack damage, speed, armor, safe falling and more;
  each has a **drawback** and a **load**. Past your **tolerance** (8, more with Wizard levels), strain builds faster and creeps up.
- **Neural Strain** is new: the CR-Unit's heat and techniques build it, rest drains it, sleep clears it. Migraines at 40%, blurred
  vision at 60%, weakness at 80%, a **blackout** at 100%. A strain row in the Wizard HUD; a violet vignette.
- Five gamerules (`neuralImplants`, `neuralStrain`, `strainDebuffs`, `strainBlackouts`, `implantDrawbacks`), the `[implants]`
  server settings (67), and `/implants`. Details in `docs/29_neural_augmentation.md`.

### 30. Non-combat Angel uses

- **38 uses**, three for every Angel and two for each Demon King's, on the **quick wheel** after the combat skills (marked ✧), in four
  groups: building & gathering, farming & time, travel & finding, helping people. Each costs Reiryoku and recharges; the first is
  there from spirit level 1, the others from 5 and 10.
- Fell trees, cut tunnels, raise throne steps, freeze bridges and lakes, smelt, heal, clear brush, grow crops, age animals, run
  furnaces ahead, ride the wind, gather drops, calm mobs, charm villagers, swap and mend blocks and tools, find ores, structures and
  where you died, light caves, scan, rise to the sky, open your ender chest, go home, cleanse.
- A Shido gets his sealed spirits' uses (half the cost, 60% the size); Haniel can use the one she's mimicking (20%).
- Blocks change only where you could build: spawn protection, bunkers and other mods' claims hold.
- Six gamerules (`angelUses`, `angelBlockEdits`, `angelBuilding`, `angelFarming`, `angelTravel`, `angelHelping`) and the
  `[angelUses]` server settings (235). Details in `docs/30_angel_uses.md`.

### 31. Orbit (part 1 of 3: the asteroid field, its ores, and getting there)

- An **orbit** dimension above the world: an **asteroid field** in endless night. Rocky asteroids (iron, copper), icy ones,
  **dense metallic** ones with **Exospheric Realizite** in their cores, and **hollow crystalline** ones lined with **Zero-G
  Monocrystal** (fragile: it shatters out of orbit). Very rarely, a Spacequake Fissure on top of one.
- An **Orbital Launch Pad** (a 5×5 of Launch Pads beside a **Launch Control** console) builds a **Ratatoskr Pod** (1 seat) or a
  **DEM Drop-Cruiser** (3 seats) from hull plating, Flight Thrusters III, heat shield tiles and an energy core, then charges and
  fuels it. You **fly it yourself** (jump climbs, sprint dives). Past height 400 it **burns Condensed Reiryoku Cells** (made in a
  **Reiryoku Condenser** from full Reiryoku Containers) and comes out in orbit right above; flying down out of the field takes you
  home. Everyone aboard goes too.
- Raw Realizite blasts into ingots; with steel and a circuit, **Adeptus-Grade Alloy** (for part 3).
- Three gamerules (`orbitTravel`, `shuttleFuel`, `shuttleDamage`) and the `[orbit]` server settings (55). Details in
  `docs/31_orbit.md`.

### 32. Orbit (part 2 of 3: living up there)

- **Vacuum:** in the open, the air bar runs out in about 15 seconds, then a heart a second through armour. Air comes from a
  **shuttle**, a **sealed room** kept by the new **Atmosphere Generator** (ice and FE; its window says where a room leaks), a
  **Territory Shield's dome**, a Wizard's own **Territory** (it costs strength and heat; allies within 3 blocks share it), or a
  transformed Spirit's **Astral Dress** (a Reiryoku every 5 seconds; a basic one only slows it, a torn one does nothing).
- **Low gravity:** a quarter of the gravity, half the fall damage, knockback 2.5 times as strong; drops and arrows drift.
- **Solar flares** every 20 to 40 minutes: a minute's yellow warning bar, then 30 seconds that burn anyone in the open. Rock
  shades you; domes, Territory and shuttles take it instead. Solar panels in orbit make 150% (300% in a flare).
- **Derelicts** in the field's empty cells: DEM satellites and wrecked cruisers, guarded by Bandersnatch remnants. Their cores
  drop **DEM Data Cores** (for part 3).
- Three gamerules (`orbitVacuum`, `orbitLowGravity`, `solarFlares`) and five new sections under `[orbit]` (39 settings). Details
  in `docs/32_orbit_survival.md`.

### 33. Orbit (part 3, first half: the custom CR-Unit)

- The **Zero-G Foundry** (works only in orbit, FE) makes the custom CR-Unit's **parts** from what you carry (Fabricate page):
  frame plating (Light, Balanced, Heavy), reactors (Standard, Overcharged, Monocrystal), thrusters (Vector, Burst, Cruise) and
  **Realizer Cores** (Lance, Aegis, Phantom, Graviton; each needs a **DEM Data Core**).
- On its **Custom Suit** page you design each piece on a turnable preview of yourself: the parts, and the look (visor, crest,
  shoulders, emblem, back, knees, skirt, heels, toes; main, trim and glow from the 16 dyes). **Build** makes a piece (a Wizard's
  only); **Restyle** puts a new look on what you wear, free. Everyone sees your design.
- The frame sets armour, toughness, footing, speed and Territory; the reactor bandwidth, heat and cooling; the thrusters flight
  speed and heat. A whole custom suit runs more bandwidth than a Mk III.
- The core gives the Wiring Suit one quick-wheel power: the **Lance** (a piercing beam), the **Aegis Dome** (stops mobs' shots,
  pushes enemies out), the **Phantom Blink** (12 blocks, a second untouchable), the **Graviton Well** (pulls, then slams).
- Two gamerules (`foundryAnywhere`, `corePowers`) and the `[customSuit]` server settings (82). Details in
  `docs/33_custom_cr_unit.md`.

### 34. Orbit (part 3, second half: Monocrystal cyberware)

- 23 new implants, made on the Zero-G Foundry's new **Implants** page (in orbit) and installed at the Neural Surgery Station.
- **The Monocrystal tier** (load 5, one a slot): Lattice Cortex, Monocrystal Optics (night vision), Crystal Heart, Vacuum Lungs
  (air lasts four times as long in orbit), Lattice Spine, Monocrystal Edge, Zero-G Legs (orbit's knockback leaves you be), Crystal
  Skin. Each has a drawback.
- **The special ones** (load 4, each needs a DEM Data Core): the Oracle Jack's **Neural Scan**, the Vector Legs' **Zero-G Dash**
  and the Resonance Heart's **Overpulse** on the quick wheel; the **Phase Skin** turns a killing blow aside every 5 minutes.
- **Refined:** any original implant plus Monocrystal: its good 1.5 times, its drawback halved, one more load.
- A gamerule (`implantPowers`) and the `[cyberware]` server settings (75). Details in `docs/34_monocrystal_cyberware.md`.

### 35. The Earth–orbit uplink

- **Uplink Array** (in orbit): the link. It needs no power, and it works whether its chunk is loaded or not.
- **Uplink Dish** (on Earth, under open sky, 2M FE): works while its owner has an array in orbit.
  - **Decrypt:** a DEM Data Core becomes a Fabricator Blueprint in 90 s: tier II, tier III or DEM, Uncommon to Legendary.
  - **Scan:** a map 128 blocks each way, coloured like a vanilla map, with spirits, DEM, wrecks, players and hostiles marked
    (hover a mark for what and where). 50k FE, every 30 s.
  - **Orbital strike:** click the map, Fire, Confirm. After a 3 s warning beam it hits within 6 blocks for 40 down to 10. It
    spares your pets and players that PvP protects, and breaks no blocks unless `orbitalStrikeCraters` is on. 1.5M FE, every
    5 minutes.
- Two gamerules (`orbitalStrikes`, `orbitalStrikeCraters`) and the `[uplink]` server settings (20). Details in
  `docs/35_orbital_uplink.md`.

### 36. The Moon (part 1)

- **Getting there:** fit an **Adeptus Lunar Booster** (made from orbit's materials) to a shuttle, then fly up past 300 in orbit.
  It burns its cells and the booster, and you land at a quarter of your orbit coordinates, told where the Ark lies. A
  **Ratatoskr Beacon** placed on the Moon means later trips need no booster and land above it. Climbing past 300 on the Moon
  takes you home to orbit, always.
- **The Moon:** pale regolith and dark maria over rock, craters, no ores and no metals. Always day under a black sky with stars,
  the sun and Earth. Low gravity (a fifth: jumps about 5.5 blocks high, slow falls) and no air, as in orbit.
- **Crashed DEM ships** with their guards and crates, and **DEM's Hidden Lunar Ark**: one huge base (a domed hall, two hangars,
  a spire with a red light) in one giant crater, 480 blocks from the middle. Its throne waits for round 34.
- Three gamerules (`moonTravel`, `moonLowGravity`, `moonVacuum`) and the `[moon]` server settings (29). Details in
  `docs/36_the_moon.md`.

### 37. Isaac Westcott, Demon King Sovereign (the Moon, part 2)

- **The boss:** Westcott rises from the Ark's throne when someone who hasn't beaten him comes within 7 blocks. Beelzebub in
  hand, he fights with pages at range, ink blades up close and blinks, in three phases, each quicker and with bigger waves of
  Nibelcol and corrupted Bandersnatches. With nobody left in his arena for 30 s, he goes back to his throne, whole.
- **Beelzebub's rewrites:** he counters the last kind of weapon that hurt him (blades, shots, spirit powers, explosions): it
  does 30%, and he changes how he fights (keeps away, closes in, drains Reiryoku, raises Nibelcol shields).
- **His fall:** everyone who hurt him gets a **Sovereign Crystal**, once per player. It crafts into the **Zero-Strain Adeptus
  Core** (Neural Strain never builds) or the **Omnipotent Sephira Catalyst** (no overdraw instability, and a **third
  Sub-Sephira slot** filled by a second Resonance Ritual).
- A gamerule (`westcottFight`), `/westcott` for operators and the `[westcott]` server settings (22). Details in
  `docs/37_isaac_westcott.md`.

### 38. Clean-up (memory, wasted work, dead code)

- **Fixed:** the custom CR-Unit icons' colours were never hooked up.
- **Memory:** AST captures and squads, spirits on their way, the progression caches, date events, raids, dates and chatter
  let go when the server stops (in single player they kept the old world in memory). Your game forgets the last world's DEM
  threat, Uplink scan and bunker preview when you leave it.
- **A possible freeze:** the cable and conduit networks' cache is kept to the server (the client shared it, from another thread).
- **Wasted work:** gravity's every-tick check no longer reads settings, the Moon's settings aren't read by reflection each time,
  air is only written when it changes, and Zafkiel's rewind only records while someone who can rewind is online.
- **Dead code:** 10 unused methods and a constant, unused imports in 6 files. Details in `docs/38_clean_up.md`.

### 39. The Ratatoskr Manual

- **An in-game guide to the whole mod:** 9 chapters, 65 entries, every item and block covered. You get it the first time you
  join (a setting), or craft it from a book, a redstone dust and a copper ingot. Sneak-use it at a mod block for that block's
  page.
- **Search, links, item pictures that open their page, and Back.** Recipes come from the game's own recipe list. Multiblocks show
  layer by layer with what they take, each checked against the game's own shape check. The server's settings appear as they
  are now, and keys as you've bound them.
- **Late-game pages stay locked** until their advancement is earned (a setting).
- **All the text is in data files** (`assets/datealive/manual/<language>/`), so resource packs can change it or translate it.
  The `[manual]` server settings (2). Details in `docs/39_ratatoskr_manual.md`.

### 40. Settings screen, difficulty presets and other mods

- **A settings screen** (`/datealive settings`): the difficulty, other mods, and every server setting by section with search.
  Operators (and a single-player host) change them by clicking or typing; the server checks, saves and sends each change to
  everyone. `/datealive config get|set|reset|find`, `/datealive difficulty`, `/datealive compat`. Works with Configured, and
  every setting has a readable name.
- **Difficulty presets** (Story, Normal, Hard, Nightmare): a layer on top of every other setting, with an adjustment of your own
  per category: enemy health and damage, skill costs, recharge, affection, experience, AST and DEM attention, space hazards.
- **Power scaling for any mod:** the AST, DEM and wild Spirits keep up with players other mods made stronger (their attributes,
  listed attributes, or a bridge). **Tensura: Reincarnated:** EP counts as power, this mod's creatures get EP, magicules pay for
  Reiryoku, True Demon Lords draw attention. No build changes: Tensura is found by name when it's there.
- **The manual's tenth chapter.** Fixed: the manual and six other windows drew their background twice a frame. Details in
  `docs/40_settings_difficulty_compat.md`.

### 41. Reiryoku as Tensura's magicules

- **With Tensura: Reincarnated, Reiryoku is Tensura's magicules:** 1 Reiryoku = 1,000 magicules, so a Spirit's 200 to 600
  Reiryoku are a Demon Lord's 200,000 to 600,000. Skills, drains, refills and the Astral Dress use them, and this mod's
  Reiryoku bar is hidden.
- **A Spirit raises her max magicules** by her Reiryoku (a permanent modifier on Tensura's max magicule, following her level
  and Capacity ranks; Shido gets his share). Purified, she loses it. Tensura's own regen refills them.
- **Tensura's menus say Reiryoku** (and RP for MP): a built-in resource pack, always on with Tensura.
- **Settings:** `reiryokuIsMagicules`, `spiritMagicules`, `ownRegen`; round 37's `magiculesPerReiryoku` (20) is
  `reiryokuToMagicules` (1,000) now, so a world from round 37 gets the new rate. Reiryoku, Spirit and Shido are capitalized in
  settings' names. Details in `docs/41_reiryoku_as_magicules.md`.

### 42. Inverting by choice

- **A player Spirit can invert on purpose:** the quick wheel's new fifth button, Invert, while transformed, with a confirm
  (locked for 2 seconds). Her crystal turns into a Qlipha: +150% damage, 40% less damage taken, +100% max health, +30% speed,
  free skills recharging twice as fast. She keeps her own Spirit and tree; the four with a Demon King wear its dress.
- **It all fades over 10 minutes.** In the last 2 her max health shrinks to one heart, then she dies. Dying while inverted,
  however it happens, loses her crystal: she comes back human (creative: no death, her crystal back). No detransforming.
- **An ally can reach her:** right-click each other (the second within 10 seconds), then stay within 4 blocks for 10
  seconds; another Spirit's Dalet works too. She stays a Spirit, worn out, and can't invert again for an hour.
- The HUD shows the time left; two advancements; a manual entry. The `[inverse.qlipha]` settings (16). Details in
  `docs/42_inverting_by_choice.md`.

### 43. Gender and body

- **Every player picks Male, Female or Other on their first join** (Other picks a feminine or masculine body too; a
  feminine body picks a chest size). `/datealive gender` changes it. The mod says he, she or they; the AI Spirits are told.
- **The model follows the body:** slim arms and a chest shape drawn from the player's own skin (leaning, bouncing a little,
  hidden under a chestplate) for a feminine body, wide arms for a masculine one. A Spirit transformed is a girl.
- **With the Female Gender Mod,** it draws the body, and its gender and this mod's stay the same, both ways. The Astral and
  Demon Dresses and the custom CR-Unit tell it not to draw over them.
- The `[gender]` server settings (4) and the `[body]` client settings (3); a manual entry. Details in
  `docs/43_gender_and_body.md`.

### 44. The natural shape

- **The chest shape is natural now:** two smooth, rounded shapes drawn from the player's own skin (the jacket layer over
  them), replacing round 40's box.
- **Eight sliders** on the gender screen's new Shape tab: Size, Separation, Height, Depth, Rotation, Bounce, Floppiness,
  Firmness. Saved and seen by everyone; with changing switched off, the gender is locked but the sliders aren't.
- **Jiggle physics** (walking, jumping, landing, turning, a hit, animations) and **gravity** (standing, crouching, swimming,
  lying down). Armor holds it, diamond still.
- **Over a chestplate** it's drawn in the armor's texture; **over an Astral Dress**, in the dress's own cloth. It follows the
  Player Animation Library's torso. `[body] overArmor` (true). Details in `docs/44_natural_shape.md`.

### 45. Spirit routes

- **Spirits have stories of their own:** five chapters each, opening at 10, 30, 50, 70 and 90 affection. A new **Her
  Story** button in the dating menu.
- **Three this round,** new stories rather than the anime's: Sandalphon's *The Empty Throne*, Zadkiel's *Thaw*, Camael's
  *Embers*. Whoever holds the Angel lives it, under her own name.
- **Each chapter:** scenes on their own screen with choices that matter later, an outing (she follows you somewhere) or a
  gift (bring her something).
- **Four endings:** sealed, just friends (ask her again), she leaves, or she inverts. Sealing waits for the good ending.
- **Her own voice:** with an AI set up, she says her lines in her own words. Details in `docs/45_spirit_routes.md`.

### 46. Three more Spirit routes

- **Zafkiel's *Borrowed Time*, Raphael's *Two Winds* and Gabriel's *Encore*:** six of the ten Angels have a story now.
- **Raphael's twin** is in her story, under her own name, and speaks for herself.
- **New places:** outside at midnight, outside at sunrise, out in a thunderstorm; the beach, the desert and a forest.
- **Fixed:** a Demon King with her own name (Sandalphon's, Zafkiel's, Metatron's, Rasiel's) stays in her story. Details in
  `docs/46_more_spirit_routes.md`.

### 47. Spirit routes for Haniel, Metatron and Rasiel

- **Haniel's *Mirror Image*, Metatron's *The Last Light* and Rasiel's *The Unwritten Page*:** nine of the ten Angels have a
  story now; Michael's is still to come.
- **New places:** outside at noon, deep underground, a jungle.
- **Fixed:** outings read right ("Take her out in the rain", not "to out in the rain"). Details in
  `docs/47_spirit_routes_haniel_metatron_rasiel.md`.

Each round's own notes are in `docs/`, with the recipes, tables and details. The notes from before round 25 say every setting is
in `config/datealive-common.toml`: now only the AI's are, and the "All settings" table below says which file has each. The notes from before round 20 name the old
keys: T (Transform), J (Journal), U (Astral Dress) and K (Spirit Tree). Those are all on the quick wheel now.

## All settings

Three files in `config/`. **server** = `datealive-server.toml`: the game's, sent to each player who joins (a world's own
`serverconfig/datealive-server.toml` overrides it). **common** = `datealive-common.toml`: the AI's, never sent anywhere.
**client** = `datealive-client.toml`: each player's own view.

| Section | File | Settings (default) |
|---|---|---|
| `[ai]` | common | `provider` (NONE), `fallbackToScripted` (true), `aiForReactions` (true) |
| `[ai.claude]` `[ai.chatgpt]` `[ai.gemini]` `[ai.ollama]` | common | `apiKey`, `model`, and `baseUrl` / `url` where they apply. Keep keys private. |
| `[ai.limits]` | common | `maxOutputTokens` (2048), `timeoutSeconds` (30), `messagesPerTalk` (6), `maxMessageLength` (200), `maxGainPerMessage` (8), `maxLossPerMessage` (12), `walkoutPenalty` (20), `maxGainPerTalk` (30) |
| `[talks]` | server | `cooldownSeconds` (600): wait before talking to the same spirit again, 0 = no wait |
| `[gifts]` | server | `cooldownSeconds` (600): wait before the same spirit takes another gift, 0 = no wait |
| `[comments]` | server | `enabled` (true), `cooldownSeconds` (120), `quietMinutes` (8) |
| `[dates]` | server | `timeLimitMinutes` (15), `cooldownMinutes` (20), `bonus` (10), `missPenalty` (5), `eventChance` (75), `eventBonus` (5), `eventPenalty` (3) |
| `[summon]` | server | `cooldownSeconds` (300) |
| `[ast]` | server | `raids` (true), `raidThreshold` (70), `decayPerMinute` (1), `raidCooldownMinutes` (20), `raidMinutes` (5), `capture` (true) |
| `[inverse]` | server | `everySpiritCanInvert` (true), `brokenSeconds` (60), `goodAnswersNeeded` (2). `[qlipha]`: a player Spirit inverting by choice: `enabled` (true), `minutes` (10), `damagePercent` (150), `guardPercent` (40), `healthPercent` (100), `speedPercent` (30), `costPercent` (0), `cooldownPercent` (50), `failingPercent` (20), `handSeconds` (10), `reachSeconds` (10), `reachRange` (4), `againMinutes` (60), `demonDress` (true), `announce` (true), `alertAst` (true). In `docs/42_inverting_by_choice.md`. |
| `[fraxinus]` | server | `enabled` (true), `hintsPerTalk` (1), `wrongChance` (25) |
| `[home]` | server | `workSeconds` (60) |
| `[sandalphon]` | client: `twoHandedFirstPerson`; server: `breakTerrain` | `twoHandedFirstPerson` (true): both hands in first person; `breakTerrain` (true): the charged slash and Halvanhelev cut the ground |
| `[weapons]` | client | `heavyAttacks` (true): hits land with the swing; `screenShake` (true): the small jolts; `cameraRecoil` (true): the guns kick your aim up |
| `[research]` | server; `formulaCraftingRecipe` in common | `formulaCraftingRecipe` (false), `energyCost` (100000), `energyCapacity` (200000), `maxEnergyInput` (2000), `materials` (4 diamonds, 1 spirit ore, 2 steel ingots), `formulasPerResearch` (1), `blueprintUses` (0 = forever), `failureLoses` (MATERIALS), `autoResearchSeconds` (60), `inputTimeoutSeconds` (15); `[research.minigame]` the game's numbers; `[research.loot]` the chests and chances. All in `docs/21_formula_research.md`. |
| `[wizard]` | server | `offMaxesUpgrades` (true), `resignKeepsProgress` (true); `[leveling]` `[tree]` `[bandwidth]` `[heat]` `[modules]` `[weapons]` `[techniques]`: every number of the Wizard rules. All are listed with their defaults in `docs/22_wizards.md`. `[dem]`: `damagePercent` (10), `coolingPercent` (75), and DEM's bandwidth in `[bandwidth]` (`docs/23_spacequakes.md`). |
| `[fabricator]` | server | `energyCapacity` (200000), `maxEnergyInput` (2000), `craftSecondsTier1/2/3` (60/80/120), `fePerTickTier1/2/3` (50/120/250), `armSpeedPercent` (25), `maxArms` (2), `freeBlueprints` (the tier I families), `blueprintUses` (0 = forever) |
| `[research.blueprints]` | server | each blueprint's materials, `tier1/2/3Energy`, `tier1/2/3Difficulty` |
| `[reiryoku]` | server | `containerCapacity` (1000), `suitReiryokuPerContainer` (1000) |
| `[fissures]` | server | `generate` (true), `rarity` (160), `capacityMin` (2000), `capacityMax` (4000), `rechargePerDay` (1000) |
| `[extractor]` | server | `perSecond` (50), `energyPerTick` (20), `energyCapacity` (20000), `maxEnergyInput` (1000) |
| `[ritual]` | server | `containers` (8), `reiryokuPerContainer` (1000), `clearRadius` (100), `cooldownMinutes` (60) |
| `[spacequakes]` | server | `countdownSeconds` (60), `craterRadius` (25), `astSquadSize` (4), `fissureChance` (25), `spirits` (all ten) |
| `[ships]` | server | `generate` (true), `rarity` (360), `minLength` (15), `maxLength` (23), `guardsPerWave` (3), `waves` (2), `guardRange` (24), `crates` (3) |
| `[cargo]` | server | `draws` (4), `blueprintWeight` (3), `logbookWeight` (4), `salvageWeight` (5), `suppliesWeight` (6), `damageMin` (20), `damageMax` (85), `families`, `supplies` |
| `[bandersnatch]` | server | `health` (40), `armor` (6), `laserDamage` (50), `bladeDamage` (70), `territory` (80), `territoryRegen` (20), `territoryDelay` (4), `fireTicks` (30), `keepAway` (9) |
| `[restorer]` | server | `energyCapacity` (100000), `maxEnergyInput` (2000), `energyPerTick` (80), `baseSeconds` (45), `secondsPerTenDamage` (8), `circuitWidth` (7), `circuitHeight` (5), `minScore` (50), `failureDamage` (15), `autoScore` (70) |
| `[quality]` | server | each quality's weight (50, 26, 14, 7, 3) and bonus (0, 5, 10, 17, 25), `scoreShift` (100) |
| `[prototypes]` | server | `damagePercent`, `cooldownPercent`, `heatPercent`, `effectPercent` (100); `[research]` the codes and tests; `[workshop]` the floor, power and build times; `[materials]` each part's cost. All in `docs/24_dem_ships.md`. |
| `[power]` | server | `explosionsBreakBlocks` (true); `[solar]` `[geysers]` `[geothermal]` `[battery]` `[cables]` `[fluids]` `[electrolyzer]` `[processor]` `[fuelCells]` `[rtg]` `[pylons]` `[relays]` `[fusion]`: every output, capacity, rate, cost, the geysers' worldgen and eruptions, fuel cell pressure, the reactor's fuel (`fuel`: DT, REIRYOKU or EITHER), heat and meltdown. All are listed with their defaults in `docs/26_power.md`. |
| `[dem]` | server | `[threat]` `[raids]` `[squads]` `[nibelcol]` `[adeptus]` `[base]` `[shield]` `[turrets]` `[conduits]` `[scrambler]`: what raises Threat and how much, the stars' lines, fading, where the stars show (`display`: HUD, JOURNAL or HIDDEN), the raids' cooldowns, targets and endings, the salvage (`rewards`), each strike team by stars, the units, the Base Core, the shield, the turrets and conduits. All are listed with their defaults in `docs/27_dem_threat.md`. |
| `[bunkers]` | server | `[build]` `[core]` `[damage]`: designs switched off, using up the kit, reach, how far it moves, what it replaces (`replaceHardness`, `clearFluids`, `skipBlocked`), building a few blocks a tick, shelters per player (3); a lone Shelter's radius (6) and HP, every shelter's HP, mending, FE repairs, `repairMaterials`, `wholeQuake` (false); what spacequakes, explosions, mining and raids cost. All are listed with their defaults in `docs/28_bunkers.md`. |
| `[implants]` | server | `[station]` `[strain]` `[tolerance]` `[list]`: who may have implants, the station's power and surgery; what builds Neural Strain, resting, the stages and the blackout; tolerance and overload; every implant's load and numbers. All are listed with their defaults in `docs/29_neural_augmentation.md`. |
| `[orbit]` | server | `[field]` `[ores]` `[travel]` `[pod]` `[cruiser]` `[pad]` `[condenser]`: the field's cells, density, sizes, heights and kinds; what's inside them and how rare fissures are; the heights you cross at and arrive at, falling to Earth, the scale; each shuttle's parts, hull, battery, cells, speed and FE; the console's and condenser's power and costs. All are listed with their defaults in `docs/31_orbit.md`. `[life]` `[atmosphere]` `[gravity]` `[flares]` `[derelicts]`: air, its damage, the dresses' and Territory's costs; the generator's power, reach, room size and ice; gravity, fall damage, jumps, knockback, drops; how often flares come, their warning, length, damage, cover, what they do to shuttles, suits and solar panels; how many derelicts and how many cruisers. Those are in `docs/32_orbit_survival.md`. |
| `[customSuit]` | server | `[suit]` `[foundry]` `[powers]`: each frame's armour, toughness, knockback, speed and Territory; each reactor's bandwidth, heat and cooling; each thrusters' flight speed and heat; the Foundry's power, times, plating per piece and what each part takes; each core power's heat, recharge, damage, reach and length. All are listed with their defaults in `docs/33_custom_cr_unit.md`. |
| `[cyberware]` | server | `[list]` `[implantMaterials]`: refining's share of the good and the drawback and its extra load; each new implant's load and numbers; the special powers' reach, strain and recharge; the Phase Skin's cooldown; the Foundry's time; what the Foundry takes for each. All are listed with their defaults in `docs/34_monocrystal_cyberware.md`. |
| `[uplink]` | server | `[blueprintQuality]`: the Uplink Dish's power; decrypting's time and FE; the scan's reach, FE and cooldown; a strike's FE, cooldown, warning, radius, damage, edge and crater; what a core can become, and the blueprints' quality weights. All are listed with their defaults in `docs/35_orbital_uplink.md`. |
| `[moon]` | server | `[moonTravel]` `[lowGravity]` `[land]` `[lunarArk]` `[crashedShips]`: the heights a shuttle leaves and arrives at, the landing's scale, whether the booster is used up; the Moon's gravity, fall damage, jump and knockback; the land's height, hills, craters and maria; the Ark's distance and its crater; the crashed ships. All are listed with their defaults in `docs/36_the_moon.md`. |
| `[difficulty]` | server | `preset` (NORMAL): STORY, NORMAL, HARD or NIGHTMARE; `enemyHealth`, `enemyDamage`, `skillCost`, `cooldowns`, `affection`, `experience`, `attention`, `hazards` (100): each category's own adjustment on top of the preset, in percent. |
| `[compat]` | server | `mode` (AUTO): OFF, AUTO or ALWAYS; `baselineHealth` (20), `baselineAttack` (7), `baselineArmor` (28): a power-1 player; `threshold` (150); `minPercent` (50), `maxPercent` (500); `scaleHealth` (true), `scaleDamage` (true); `range` (48); `extraAttributes` (none): other mods' attributes as `namespace:attribute=weight`. |
| `[gender]` | server | `askOnJoin` (true), `spiritsAreGirls` (true), `allowChange` (true), `femaleGenderMod` (true): keep the Female Gender Mod's gender in step. In `docs/43_gender_and_body.md`. |
| `[body]` | client | `chestShape` (true), `slimArms` (true), `bounce` (true): the physics; `overArmor` (true): the shape over chestplates and Astral Dresses. How players' bodies look to you (`docs/44_natural_shape.md`) |
| `[routes]` | server | `enabled` (true), `gateSealing` (true): sealing waits for her story's good ending; `daysBetween` (1), `chapterAffection` (3), `aiVoice` (true), `retryDays` (3), `canLeave` (true), `canInvert` (true). In `docs/45_spirit_routes.md`. |
| `[tensura]` | server | Used only with Tensura installed. `enabled` (true); `powerFromEP` (true), `epBaseline` (20000); `giveEP` (true) and each creature's EP; `reiryokuIsMagicules` (true): Reiryoku is Tensura's magicules; `reiryokuToMagicules` (1000): magicules per Reiryoku; `spiritMagicules` (true): a Spirit's Reiryoku raises her max magicules; `ownRegen` (false): this mod's regen fills them too; `magiculeBridge` (true): only with `reiryokuIsMagicules` off, magicules pay a Reiryoku shortfall; `demonLordAttention` (150). In `docs/40_settings_difficulty_compat.md` and `docs/41_reiryoku_as_magicules.md`. |
| `[manual]` | server | `giveOnFirstJoin` (true): a new player gets the Ratatoskr Manual; `lockEntries` (true): late-game pages stay locked until their advancement is earned. |
| `[westcott]` | server | Westcott's health and armour, his attacks' damage and pace, his waves by phase and their cap, how much the countered kind is cut and how often he rewrites, the Reiryoku he drains, where he wakes, his arena, and how long before he goes home. All are listed with their defaults in `docs/37_isaac_westcott.md`. |
| `[angelUses]` | server | `[general]` `[list]`: who pays what (a Shido, a mimic), AST alerts, what protects blocks, where drops land, the structures to seek; for each of the 38 uses: on or off, cost, recharge, level and its numbers. All are listed with their defaults in `docs/30_angel_uses.md`. |
| `[progression]` | server | `offMaxesUpgrades` (true); `[leveling]` `[tree]` `[dress]` `[overdraw]`: levels, experience, points, skill levels and costs, upgrade percents, the dress tiers, wear and mending, overdraw and instability. All are listed with their defaults in `docs/19_spirit_progression.md`. |

Gamerules, per world: `spiritProgression` (true), `spiritXpMultiplier` (100), `spiritOverdraw` (true), `astralDressDamage` (true),
`instabilityShockwaves` (true), `instabilityCraters` (true), `formulaResearch` (true), `formulaLoot` (true), `researchMinigame` (true),
`researchDifficulty` (100), `wizardProgression` (true), `wizardXpMultiplier` (100), `realizerHeat` (true), `wizardFlight` (true),
`realizerLicenses` (true), `fabricatorBlueprints` (true), `spacequakeRituals` (true), `fissureRecharge` (true), `spacequakeCraters` (true),
`demShips` (true), `shipGuards` (true), `directBlueprints` (false), `restoreMinigame` (true), `prototypeResearch` (true),
`blueprintQuality` (true), `powerFailures` (true), `geysers` (true), `geyserEruptions` (true), `perimeterPylons` (true),
`orbitalRelays` (true), `demThreat` (true), `demRaids` (true), `demThreatVisible` (true), `demNamedAdepti` (true),
`demRaidGriefing` (false), `bunkerKits` (true), `bunkerDamage` (true), `bunkerWalls` (true), `bunkerSieges` (true),
`bunkerSelfRepair` (true), `neuralImplants` (true), `neuralStrain` (true), `strainDebuffs` (true), `strainBlackouts` (true),
`implantDrawbacks` (true), `angelUses` (true), `angelBlockEdits` (true), `angelBuilding` (true), `angelFarming` (true),
`angelTravel` (true), `angelHelping` (true), `orbitTravel` (true), `shuttleFuel` (true), `shuttleDamage` (true),
`orbitVacuum` (true), `orbitLowGravity` (true), `solarFlares` (true), `foundryAnywhere` (false), `corePowers` (true), `implantPowers` (true), `orbitalStrikes` (true), `orbitalStrikeCraters` (false), `moonTravel` (true), `moonLowGravity` (true), `moonVacuum` (true), `westcottFight` (true), and the older
`maxServerSpirits` (1).

## Testing

- The automated test suites have 69,807 checks, and they all pass. In every round, deliberately planted bugs were caught by the tests.
- All 476 Java files in the finished project parse.
- Everything was compiled against stand-ins for Minecraft and NeoForge, not the real game, so it still needs a real build and a play test.
  The code from round 12 on was also compiled against the GeckoLib and Player Animation Library jars you sent. The Tensura bridge
  needs nothing of Tensura's to build; every method it looks up was checked against the Tensura 2.0.1.5 and ManasCore 4.0.0.2 jars.

## Things to check in game

1. `gradlew build` works.
2. A scripted talk, and an AI talk if you set a key.
3. A date: ask her out, go to the place, talk there.
4. The Spirit Journal (from the quick wheel, R), and summoning a sealed spirit.
5. The Steel Blast Furnace makes steel.
6. An AST raid at high alert: the squad roles, the capture field, the camp.
7. A Spirit Bed with a chest and a small farm: she works by day and sleeps at night.
8. A spacequake (from the ritual, items 64 to 67): the countdown bar, and your shelter.
9. The advancement tab, the favorite item search, and the Purification Seal.
10. Speech bubbles: they sit right above her head as you walk around her and look up and down.
11. Sandalphon in your hand (F5 too): if the angle is off, adjust the Display tab of `greatsword.json` in Blockbench.
12. Charging Sandalphon: the glow, the chime, and the slash at full charge.
13. Sandalphon in first person: both hands on the grip, the combo (slash, reverse slash, slam), hits landing with the swing,
    charging, sprinting.
14. F5 while attacking: both arms swing (needs the `enumExtensions` line). If you can, ask a friend to watch you swing.
15. The halberds and Nahemah's sword: the combo, the whoosh, the thud and the jolt.
16. Zafkiel's guns: sneak to aim, shoot, sprint, turn quickly.
17. A charged Energy Slash shot level, one shot downward, and one shot into a hill; then Halvanhelev on open ground.
18. F5 standing still, then walking: attack with Sandalphon. You should step into each blow; walking, only your upper body swings.
19. F5: charge and let go; cast Halvanhelev and watch the throne behind you; sneak and shoot with both guns.
20. If a friend can join: they see all of 18 and 19 on you.
21. Zadkiel: right-click with the puppet and ride. Hop, use the claw and the breath (over water too), then sneak off.
22. Gabriel: start a song (the organ rises behind you, F5), then cast Rondo.
23. Haniel: Fairy Tale, Kaleidoscope, and Mirror Shield on (F5).
24. Rasiel: Omniscience, Manifest, and Future Entry on (F5).
25. Metatron: Summon Cannons near zombies at night, then Kadour and Artelif with the cannons out.
26. Michael's Key: the three attacks in first person and F5, and the keyhole on a mob.
27. Halvanhelev facing north, then east: the throne rises behind you both times.
28. Metatron: Summon Cannons near zombies at night. They circle you and dart out to shoot. Cast Kadour, then turn Cannon
    Auto-Fire off and on.
29. Satan: Summon Dark Cannons, then Despair Ray. Beelzebub: Grimm Tale and Shadow Spawn (F5).
30. Raphael's lance: the three thrusts at a few mobs (the wind pushes them back), first person and F5.
31. Camael: Megiddo, first person and F5. The halberd unfolds, fires, and folds back.
32. Each of the other weapons in first person and F5. Michael's Key in F5: both hands on it.
33. Transform as Sandalphon, Zafkiel, Camael or Zadkiel: the dress picker opens. Pick one, F5 and walk around, then open the
    quick wheel (R), click Astral Dress and change it.
34. Metatron: with the cannons out, cast Kadour. They gather behind you, then it fires.
35. Beelzebub or Lucifugus: transform, and you get the dress.
36. Transform as Raphael, Gabriel, Haniel or Metatron, and pick a dress. Haniel's hat, and Metatron's halo and wings, in F5.
37. Transform as Rasiel, Michael or Nahemah, and pick a dress. Nahemah's picker says "Demon Dress".
38. The scholar's glasses (your eyes show through), the seer's ring and the empress's collar of rays, in F5.
39. Zadkiel's El: the hood is green outside and white inside.
40. Transform as Satan, Beelzebub or Lucifugus, and pick a dress. The picker says "Demon Dress".
41. Satan's crown of feathers and wings, and Lucifugus's crown of clock hands, in F5.
42. The Black Vanguard's visor: your eyes show through it.
43. Become a spirit: Lv 1 on the HUD, two starting skills on the quick wheel, and its Spirit Tree button opens the tree.
44. Use skills until you level, then learn a skill and buy an upgrade.
45. `/spirit level 10`, then `/spirit level 50`: the dress adds its shoes, then its crown.
46. Take hits until the dress tears, and watch it mend.
47. Run out of Reiryoku and cast anyway, past 90% instability. Then `/gamerule spiritProgression false`.
48. Press R with no spirit: only the hub, with the Journal lit.
49. As a spirit, transform from the quick wheel (the first time, pick your favorite item). Press R again: Detransform, and
    your skills around the hub. Bind with left and right click, cast with V and B.
50. The Spirit Tree and the dress picker from the hub.
51. Each GUI scale your window allows, and a small window: nothing on the wheel overlaps.
52. In Controls, T, J, U and K are free (click Reset if your old bindings stayed).
53. Build a Formula Lab with one casing missing and right-click the console: the spot is marked. Finish it.
54. Put a Coal Generator against any casing: the console's power bar rises.
55. Research with a Blank Formula, the blueprint and the materials, and win the minigame: a Spirit Formula.
56. Research again and let go of everything: the materials are lost, the Blank Formula and the blueprint come back.
57. Village chests (or `/loot`): about one in ten has a Blank Formula.
58. The crafting table no longer makes a Spirit Formula from diamonds and spirit ore.
59. Put a Realizer Calibrator beside the Fabricator, make a Realizer License and use it. A spirit or a Sealer can't.
60. In a Mk I CR-Unit, open the quick wheel's Loadout and put in Flight Thrusters I and Reiryoku Scanner I. After 5 seconds you fly.
61. Fly until the suit overheats: you drift down, and it comes back at 30%. Fire the rifle until it locks, then Emergency Vent.
62. Research the Mk II CR-Unit blueprint in the Formula Lab (the arrows by its title), add a Precision Forge, and make a Mk II piece.
63. `/gamerule wizardProgression false`: the Wizard Tree has everything, and so does the quick wheel.
64. In new chunks, find a fissure (purple light at night; the Crystal Radar points at it) and right-click it.
65. Put the Fissure Extractor on it, 8 casings round it, power into a casing, and empty containers in: a full one every 20 seconds.
66. A Blank Ritual with 8 full containers around it, and a Spirit Formula on it: a minute later, the spacequake. Watch from a shelter.
67. Start another and break the lit circle before it strikes: called off.
68. Research the DEM Mk II blueprint and make a DEM piece. Put a half-full container in the grid, then press Fill.
69. Wear a DEM Wiring Suit and fly: it heats up faster. DEM's armor in F5.
70. `/gamerule spacequakeCraters false`, `fissureRecharge false`, `spacequakeRituals false`: each does what it says.
71. Find a crashed DEM ship in new chunks. Walk up: the Bandersnatch launch at 24 blocks, and the crates stay locked.
72. Fight them (their Territory shell breaks and comes back), beat both waves, and open the crates.
73. Build a Blueprint Restorer, power it, and restore a damaged blueprint by turning the circuit's amber tiles.
74. Make a CR-Unit piece from a restored blueprint: its tooltip shows the quality and bonus.
75. Build a Prototype Workshop (plating, controller, an Assembler, an Analyzer), power it, and test a guess on a part.
76. Work a part out with a logbook's clues, then design and build a weapon, and fire it until it locks out.
77. Build a module prototype and put it in your suit's Loadout: a pink star on the HUD.
78. `/gamerule directBlueprints true`: a new wreck's crates hold finished blueprints and Prototype Schematics.
79. `/gamerule restoreMinigame false`, `prototypeResearch false`, `shipGuards false`, `blueprintQuality false`: each does what it says.
80. Start the game once: `config/` gets `datealive-server.toml` and `datealive-client.toml`, with the settings you'd changed.
81. On a test server, change `[prototypes] damagePercent` in its server file and join from another computer: the Workshop and the
    tooltips show the server's numbers.
82. Find a geyser cluster with the Geo Probe, watch a wild vent erupt, and build a geothermal plant on the next one: right-click
    the turbine to see what's missing, then add Heat Exchangers.
83. A battery bank in an odd shape with an input and an output port (sneak-right-click to switch), cabled to a Formula Lab or
    Fabricator: its power bar rises.
84. An Electric Pump on water, pipes to a Fluid Tank and an Electrolyzer: fill Hydrogen Canisters, then Hydrazine in the
    Chemical Processor.
85. A fuel cell stack with too few regulators on hydrazine: the pressure warning, then (in a test world) the rupture. Again
    with `/gamerule powerFailures false`: it shuts down.
86. Isotope capsules from a cleared wreck's Ship Core, an RTG, and four pylons around it: a zombie can't cross the wall.
87. Two Orbital Relays far apart on one channel, one sending and one receiving: the power arrives.
88. The fusion reactor: one block wrong (the window counts it), then whole, charged, cooled and fuelled: Ignite. Cut the water
    and watch the warning, then the meltdown or the scram.
89. `/gamerule geysers false`, `geyserEruptions false`, `perimeterPylons false`, `orbitalRelays false`: each does what it says.
90. As a spirit or a Shido, seal a spirit: DEM's radio in chat, one star at the top right, "DEM 1★" in the journal. As a Wizard: nothing.
91. Place a Base Core, then `/demthreat <you> set 35`: the warning, the countdown, a drop pod falling and opening, three
    Bandersnatch. Then `set 75` and `/demthreat <you> raid`: the Nibelcol swarm and an Adeptus follow.
92. A Territory Shield Generator over the core, powered: DEM bounce off the dome and strike it from outside. It falls and reboots.
93. Beam and Pulse Turrets on Reiryoku Conduits from a container: they turn and fire at DEM, never at you, villagers or pets.
94. At five stars, raid until Ellen or Artemisia comes, and bring her down to 15%: she withdraws.
95. Let a raid breach the core (in a test world): it goes offline and half the nearby Reiryoku is gone. Then try a Signal Scrambler.
96. `/gamerule demRaids false`, `demThreatVisible false`, `demNamedAdepti false`, `demThreat false`, `demRaidGriefing true`: each does
    what it says.
97. Break any Spacequake Shelter placed before round 28 and place it again: it's a Shelter Core now (its window, its HP).
98. A Small Bunker Kit on grass: the picker. Flip floors, turn it, move it, Preview (a chest in the way shows red), then Build.
99. Build each design (a Large kit, in creative): doors, ladders, stairs and beds face the right way.
100. Inside a bunker, a spacequake next to it: the crater stops at the walls, you're unhurt, the core loses 300 HP.
101. TNT against a bunker: the walls hold, the core pays. Repair it with iron in its slot, by hand (sneak for many) and with FE.
102. `/demthreat <you> set 35` inside a bunker: DEM gather round it and strike its core. Then each `bunker...` gamerule off.
103. As a Wizard, craft and power a Neural Surgery Station; put a Cortex Overclock in its brain slot and Operate: 5 seconds, a heart,
     10% strain, "Augmented". Your bandwidth is 3 higher.
104. Click one of your implants (faded in its slot): a red X. Operate: it comes back out in the slot.
105. Fly, fire and cast: the HUD's strain climbs; stop and it drains; sleep and it's gone.
106. `/implants <you> strain 65`: slowness and the violet vignette. `strain 100`: a blackout; you fall slowly; you come to at 75%.
107. Install past your tolerance: the window's load turns red and strain creeps up.
108. Each of `neuralImplants`, `neuralStrain`, `strainDebuffs`, `strainBlackouts`, `implantDrawbacks` off: it does what it says.
109. As Tohka, transformed: the quick wheel shows ✧ Lumber Cleave after her skills. Point at it (its tooltip), bind it, cast it at a
     tree: the tree falls, its logs at your feet.
110. As Yoshino: Ice Bridge across a river; 2 minutes later it melts and the water's back.
111. As Nia, underground: Seek Ore lists the ores near you in chat. As Origami: Light Orbs in a dark cave.
112. Near spawn (spawn protection) or in a claimed chunk: nothing changes. Each `angel...` gamerule off: it does what it says.
113. Fly to orbit and step out: the air bar runs down, then a heart a second. In an Atmosphere Generator's sealed room (packed ice,
     FE): you breathe. Open its door: within 2 seconds its window says where the leak is.
114. Up there, as a transformed Spirit in a high-tier Dress, then a basic one; as a Wizard with Territory Shielding: each holds
     the air (or slows it) as `docs/32_orbit_survival.md` says.
115. Jump, fall, hit a mob, throw an item: all of it floatier, and knockback much stronger.
116. Wait for the yellow bar (or set `[orbit.flares]` `minMinutes` and `maxMinutes` to 1), then stand in the open during the red
     one, and behind rock.
117. In new chunks of the field, find a derelict satellite or cruiser: Bandersnatch wake near its core; beaten, the crates open,
     the core drops DEM Data Cores.
118. `/gamerule orbitVacuum false`, `orbitLowGravity false`, `solarFlares false`: each does what it says.
119. Craft a Zero-G Foundry and power it in orbit (on Earth it says it only works in orbit). Make a part on its Fabricate page.
120. On its Custom Suit page, step through every option and colour on each piece and watch the preview; drag it round.
121. Build and wear all four pieces (the core needs a DEM Data Core): One of a Kind; your colours on the model and the icons; the
     lights glow; another player sees your design. Restyle: everything custom you wear changes.
122. Use each core's power from the quick wheel: the Lance through a line of mobs, the Aegis against skeletons, the Phantom
     down a corridor, the Graviton on a group.
123. `/gamerule corePowers false` and `/gamerule foundryAnywhere true`: each does what it says.
124. On the Zero-G Foundry's Implants page, step through the 23 and hover a name for its tooltip. Make a Refined Cortex Overclock
     from an Overclock, and an Oracle Jack.
125. Install one of the Monocrystal tier at the Surgery Station: "Crystal Clear". Monocrystal Optics: night vision; Vacuum Lungs:
     your air in orbit's vacuum lasts four times as long; Zero-G Legs: a mob's hit in orbit doesn't send you flying.
126. Use Neural Scan, Zero-G Dash (straight up, then fall) and Overpulse (overheat first) from the quick wheel.
127. With a Phase Skin, take a killing blow (not the void): one heart left, and "Not Today".
128. `/gamerule implantPowers false`: the three powers and the Phase Skin stop working.
129. Place an Uplink Array in orbit ("Eye in the Sky"); on Earth, an Uplink Dish under open sky, powered: Ready. Roof it over: the
     status says so.
130. Decrypt a DEM Data Core in the dish: after 90 s, a blueprint, Uncommon or better.
131. Scan near a village or a wreck: the map's colours, the marks, a mark's tooltip.
132. Aim at a mob, Fire, Confirm: the beam, the warning, the hit; your pet beside it unhurt.
133. `/gamerule orbitalStrikeCraters true`, strike some dirt: a crater. `/gamerule orbitalStrikes false`: Fire says strikes are off.
134. Fit an Adeptus Lunar Booster to a shuttle and fly up past 300 in orbit: the Moon, and where the Ark lies.
135. On the Moon: the black sky with Earth, the big jumps, the air bar running down.
136. Place a Ratatoskr Beacon, go back to orbit, then fly up again with no booster: you land above the beacon.
137. Follow the red light on the spire to the Ark, walk in through the gate, clear the hangars' guards.
138. Walk up to the Ark's throne: Westcott rises. Hit him with one weapon, then another: Beelzebub rewrites him each time.
139. Bring him down with a friend: a Sovereign Crystal each. Craft one into the Zero-Strain Core, the other into the Catalyst.
140. With the Catalyst bound, do a second Resonance Ritual with a new crystal: "Three Angels".
141. Make a custom CR-Unit in the Foundry: its icons show your colours.
142. Quit a world to the title screen and open another: nothing from the last one carried over.
143. Join a new world: you get the Ratatoskr Manual. Search it, follow a link, click an item, press Backspace.
144. Sneak-use the manual at one of the mod's blocks: its page opens. Change a setting and see the page's number follow.
145. As an operator, `/datealive settings`: pick Hard and summon an AST soldier: 150% health. Change the enemy health adjustment: it follows at once.
146. As a player who isn't an operator: the settings screen opens, but nothing can be changed.
147. With Configured (or Mods, Date A Live, Config): the three files, with readable names.
148. With Tensura: `/datealive compat` shows Tensura on, with your EP and magicules.
149. The manual has ten chapters, and its pages (and the Bunker Kit screen) are sharp, not blurred behind themselves.
150. With Tensura, as Kurumi: Tensura's main menu says Reiryoku (and RP), her max is about 160,000 more at level 1, and this mod's bar is gone.
151. Use a skill: her Reiryoku in Tensura's menu drops by the cost times 1,000. Purify her: her max drops back.
152. With Tensura: how long Tensura's own regen takes to refill 160,000. Too slow: turn on `ownRegen` or lower `reiryokuToMagicules`.
153. In a world from round 37: `serverconfig/datealive-server.toml` has `reiryokuToMagicules = 1000`, and no `magiculesPerReiryoku`.
154. As a transformed Spirit, the quick wheel's fifth button, Invert: the confirm unlocks after 2 seconds. Inverted, the HUD shows "Qlipha 10:00"; as Kurumi, Lucifugus's dress.
155. Inverted: skills free at first, blows much harder, no detransforming. With `inverse.qlipha.minutes` at 1: failing in the last 12 seconds, then "burned out in despair", respawned human (a Totem doesn't save you).
156. With a friend: right-click each other, stay close for 10 seconds: brought back, still a Spirit, weak for a minute; Invert says the crystal is recovering.
157. Join a new world: "Who are you?". Pick Female, drag the slider, Done. In F5: slim arms and a chest shape in your skin's shirt; it bounces when you jump and hides under a chestplate.
158. `/datealive gender`: Other, Masculine: wide arms, no chest. As a Male Spirit, transform: slim arms and a chest while it lasts.
159. With the Female Gender Mod: a choice here shows in its menu and back; transformed it shows Female. An Astral Dress gets no shape drawn over it.
160. `/datealive gender`, Female, the Shape tab: drag each slider and watch your model. In F5, jump, land and turn: it moves; Bounce, Floppiness and Firmness change how.
161. Lie in a bed, swim, crouch: it settles differently. In leather it moves less, in diamond not at all; it's drawn in the armor's texture.
162. As a Spirit, transformed: the shape in your Astral Dress's own cloth. Swing Sandalphon: it follows the torso.
163. Raise an NPC Sandalphon, Zadkiel or Camael to 10 affection: dating menu, Her Story. Read the scene, answer, take her where she asks (she follows), bring her what she asks for.
164. Finish a chapter: +3 affection and Once Upon a Time; the next waits for more affection and a day. Sealing at 100 affection waits for her story.
165. Play a story to the good ending (SEAL SPIRIT opens), another to just friends (ask again after 3 days), one with the betrayal at the end (she inverts; rescue her and her last chapter waits).
166. A Raphael Spirit: Her Story. Her twin speaks under her own name. Take them to a beach; later, out in a thunderstorm.
167. A Zafkiel Spirit: meet her at midnight, bring her a clock and poppies, watch the sunrise. A Gabriel Spirit: a village, a note block, a forest, a jukebox, the stars.
168. Betray Zafkiel at the end: "She's a Demon King: bring her back first". Rescue her: her last chapter waits.
169. A Haniel Spirit: Her Story. Ask her real face, take her to a village; later glass, a jungle, a painting, a flower field.
170. A Metatron Spirit: outside at noon, 8 torches, deep underground (y 40 or lower, under rock), a white bed, the sunrise. A Rasiel Spirit: the water, a book and quill, the rain, ink, the stars.
171. Betray Metatron at the end: she inverts as Satan and the menu says to bring her back; rescue her and her last chapter waits.
