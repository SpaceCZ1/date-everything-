# Date A Live: clean-up (memory, wasted work, dead code)

No new features this round. I went through the whole project: the everything zip's code and resources, plus the 19 files of
yours that it doesn't include. I looked for:

- anything nothing uses
- memory that stays taken after you leave a world
- work done every tick that doesn't need doing
- event handlers that never run

Overall it was in good shape:

- An earlier round's lag fixes had already dealt with most per-tick work.
- Every resource is used.
- Apart from the four "DELETE THIS FILE" stubs, every class is used.

Here's what I found and fixed.

## A bug: the custom CR-Unit icons had no colours

The handler that colours the custom CR-Unit pieces' icons (round 30) was written, but nothing ever hooked it up. In game, the
helmet, suit, leggings and boots icons showed their plain grey layers instead of your chosen colours. **It's hooked up now.**
I also checked every other event handler in the project (161 of them). All the others run.

## Memory kept after leaving a world

In single player, leaving a world doesn't restart the game. Anything still holding on to the old world keeps it in memory: its
chunks, its entities, everything. Some of it could even act on the next world you open. Each of these now lets go when the
server stops:

| What | What it held |
|---|---|
| AST capture fields | the old world itself |
| AST squads | the old world itself |
| Spirits still on their way (summons) | the old world itself |
| Spirit progression's and Wizard progression's caches | the old server, and so every world in it, until you opened another |
| Date events | a date event could carry on in the next world you open |
| AST raids, dates, spirit chatter | small, but never cleared |

Your game also forgets the world it left:

- the DEM threat on your HUD
- the last Uplink scan
- a bunker preview's spot

Before, the next world or server showed the old ones until it sent its own.

## A possible freeze: the cable networks

The power cable and Reiryoku conduit networks are worked out once and kept in a cache. Your game's own copy of the world (the
client) and the server both used that same cache. In single player they run on different threads, so placing or breaking a
cable while the server was working out power could corrupt it, which can freeze the game.

Now only the server keeps that cache, one thread at a time. The client works a network out when it needs one and never stores it.

## Wasted work

- **Low gravity:**
  - The low-gravity check runs for every entity, every tick, in every dimension. It used to read its settings every time,
    including on Earth where gravity is normal.
  - Now it only looks them up when they matter: twice a second for living things, and only for things in the air.
- **The Moon's settings:**
  - Every `[moon]` and `[westcott]` section was read through Java reflection each time. On the Moon that happened for every
    entity, every tick.
  - Each section's reader is now worked out once. A changed setting is still seen at once.
- **Air:**
  - In orbit and on the Moon, your air was written every tick even when it didn't change, and each write is sent to your game.
  - It's only written when it changes now.
- **Zafkiel's time rewind:**
  - It recorded the position and health of every living thing on the server every second. It also recorded every broken or
    placed block, every explosion and every mob's death (with all its data), even when nobody could ever rewind.
  - Now it records only while someone who can use Yud Bet is online:
    - a Spirit with Zafkiel (her own, or as a Resonance partner)
    - a Shido who sealed her
    - a Haniel mimicking her
  - When the last of them leaves, the history is let go.
  - A broken chest's or machine's spilled items are still protected either way.

## Dead code taken out

- 10 methods and a constant nothing used:
  - `AstFabricatorBlockEntity.cycleBlueprint`
  - `ConversationEngine.displayName`
  - `ConversationService.Finished.happened`
  - `DatePlace.byName`
  - `DatingAndSealingSystem.getPurifiedIdentity`
  - `PowerEnergy.resize`
  - `RestorePuzzle.rightCount`
  - `SpiritDeathHandler.getInverse`
  - `SpiritEntity.isSunSensitive`
  - `ZafkielTimeEngine.recordManualBlockChange`
  - `SpacequakeWarning.SHELTER_RANGE`
- Unused imports in 6 files.
- Four comments in `DateALiveConfig` that had lost their methods (the methods had moved): removed, or merged into the right one.

## Install

1. Copy `src/` over your project.
2. Run `gradlew build`.

Nothing in your settings changes.

### Files you can delete

Copying never deletes anything. These four files have been stubs marked "DELETE THIS FILE" for a while, and nothing uses them
(a check confirms it):

- `DialogueScreen.java`
- `ProcessDialoguePayload.java`
- `SpiritActiveAbilitiesHandler.java`
- `SpiritDropsHandler.java`

### Two small things in your own files

These two files are yours only: the zips don't include them, so I didn't change them. Each has one unused import you can delete:

- `AstRadioItem.java`: `import net.minecraft.core.BlockPos;`
- `SpiritCombatGoal.java`: `import net.minecraft.world.entity.EquipmentSlot;`

### What's in it

- **New code (1 file):** `ClientSession` (your game forgetting the world it left; client only).
- **Changed code (30 files):**
  - `DateALiveMod`: the icon colours hooked up
  - `AstCaptureService`, `AstSquadService`, `SummonService`, `DateEventService`, `AstRaidService`, `DateService`, `SpiritChatter`,
    `SpiritProgress`, `WizardProgress`: let go when the server stops
  - `PowerGrid`, `ReiryokuNet`: the server's cache only
  - `OrbitLifeService`: gravity and air
  - `DateALiveConfig`: the settings' readers
  - `ZafkielTimeEngine`, `TemporalDropHandler`: recording only while someone can rewind
  - the dead code and imports: `AstFabricatorBlockEntity`, `ConversationEngine`, `ConversationService`, `DatePlace`,
    `DatingAndSealingSystem`, `PowerEnergy`, `RestorePuzzle`, `SpiritDeathHandler`, `SpiritEntity`, `SpacequakeWarning`,
    `AstSoldierEntity`, `BossAbilityExecutor`, `CoalGeneratorMenu`, `ZafkielGunItem`
- **No resources** changed.

## Left as they are

These cost a little, but changing them isn't worth the risk without seeing it in game:

- The Moon's sky draws its 1,600 stars fresh each frame. Vanilla builds its own stars once. It's a fraction of a millisecond, and
  I can't look at the sky here to check a change.
- A Spirit in a fight looks for projectiles within 5 blocks every tick, so she can dodge them. That's a small search, and she
  needs it every tick to dodge in time.

## Testing

- **New checks: 101**
  - **Read as text, across the whole project (55):**
    - every event handler is hooked up (including those with a priority)
    - no unused imports
    - no comment left without its method
    - nothing refers to what was taken out, and nothing uses the four stubs
    - each service's server-stop hook clears what it kept
    - the networks' cache is kept to the server
    - no settings read in gravity's every-tick check
    - air is written in one place
    - the rewind's recorder is gated
    - the client reset
    - the settings' readers give the same rules as before, see a changed setting at once, read each section through its reader
      (made only once), and fall back to the defaults for a broken value
  - **With the real classes (46):**
    - each service's map, filled and then cleared by the server stopping
    - the caches letting go of the old server, and working for the next
    - the client's world never touching the server's networks, for power and for Reiryoku
    - 100 things ticking on Earth without one setting read, and low gravity the same as before where it's low
    - air written each time it changes, and only then
    - the time rewind recording only while someone who can rewind is online (Kurumi, a Shido who sealed her, a Haniel
      mimicking her), letting go when the last one leaves or logs out, and protecting a chest's spill either way
    - your game's reset
- **Planted bugs:** 71 deliberately planted bugs (each fix undone or broken in turn, an event handler unhooked, an unused
  import, a removed method or a leftover comment brought back). The first full run missed 3. I added checks for all 3 (drops on Earth still falling normally, the rewind's
  history after a server stop when there was some, and logging out with something to forget), and they're all caught now.
- **Older checks:** all 15,142 checks in 53 suites still pass, unchanged.
- **Compiling:** the changed code compiles with no warnings against my stand-ins for Minecraft and NeoForge. That includes the time
  rewind and its drops, which compile here for the first time. A few files are mostly outside my stand-ins
  (`BossAbilityExecutor`, `CoalGeneratorMenu`, `SpiritDeathHandler`, `ZafkielGunItem`, and the stand-in-backed `DateALiveMod`,
  `AstSoldierEntity`, `SpiritEntity`, `DatingAndSealingSystem`). For those, I compiled your version and mine side by side:
  mine adds no new errors. All 433 Java files in the finished project parse.

## Things to check in game

1. Make a custom CR-Unit in the Foundry: its icons show your colours.
2. Play a world, quit to the title screen, open another: no DEM threat or Uplink scan carried over, nothing from the last world
   acting in this one.
3. On the Moon and in orbit, everything behaves as before: gravity, air, drops floating down.
4. With a Zafkiel player online, Yud Bet rewinds as before. Without one, nothing is recorded (you won't notice, except less work for the server).
