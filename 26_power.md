# Date A Live: power (solar, geothermal, fuel cells, RTGs, pylons, relays and fusion)

Power for everything the mod runs on FE: the Formula Lab, the Fabricator, the Restorer, the Workshop, the Fissure Extractor.
It comes in steps, from early game to end game:

- **Early: solar and geothermal.** Solar panels on the roof. Underground, **geysers**: clusters of vents (two to five in one
  place) where you build a **geothermal plant** on each vent. A **battery bank** of any shape stores it, and **cables** carry it.
- **Mid game: fuel cells.** Pump water through **fluid pipes** into a **High-Voltage Electrolyzer** (run on your solar or
  geothermal power) to fill **Pressurized Fuel Canisters** with hydrogen. A **Chemical Processor** turns hydrogen into hydrazine,
  a denser fuel. Slot the canisters into a modular **fuel cell stack**. Too few pressure regulators and it ruptures.
- **Mid game, for outposts: Military RTGs.** A sealed core from a crashed DEM ship's isotopes gives a small, steady output
  forever, with no fuel, pipes or heat. Not enough for a base, but just right for **Territory Perimeter Pylons** (a wall
  monsters can't cross) and **Orbital Relays** (power without cables, through DEM's old satellites).
- **End game: the fusion reactor.** A 5x5x5 multiblock that burns deuterium and tritium (or hydrogen with Reiryoku, by config)
  for a huge output, and melts down if it runs out of coolant.

Five gamerules switch the dangerous or world-changing parts off, and the new `[power]` section of the server settings has
107 settings: every number below.

## How it goes

1. **Solar Panels** on a roof for your first power. Cables to the machines.
2. **Find geysers.** Make a **Geo Probe** and right-click it: it hears the nearest vent within 128 blocks and says which way,
   how far, how deep and how hot it is. You can also hear them hiss in caves.
3. **Build a geothermal plant** on each vent of the cluster, and a **battery bank** beside them.
4. **Pump water** into an **Electrolyzer** and fill canisters with hydrogen. Build a **fuel cell stack** and feed it.
5. **Loot isotope capsules** from DEM wrecks (the Ship Core drops 1 or 2) and make **Sealed RTG Cores**. Put RTGs at your
   outposts to run **pylons** around them, and send power home (or out) with **Orbital Relays**.
6. **Build the fusion reactor:** a Chemical Processor makes Tritium from lithium (found by the geysers), the Electrolyzer makes
   Deuterium from a lot of water, and the reactor needs 10 million FE stored to light.

## Solar

| Block | Output at noon | Holds |
|---|---|---|
| **Solar Panel** | 16 FE/t | 16,000 FE |
| **Advanced Solar Panel** | 64 FE/t | 64,000 FE |

- The output follows the sun: the most at noon, less in the morning and evening, none at night.
- 40% of it in the rain, 15% in a thunderstorm.
- None under a roof (it needs the sky right above it), and none in a dimension without a sun (the Nether, the End).
- It sends its power to the blocks and cables around it.

## Geysers and geothermal plants

**Geysers** are clusters of 2 to 5 **Geyser Vents** deep underground (between y -40 and 10, always at least 8 blocks under the
surface), about one cluster in 48 chunks of the overworld. They only appear in new chunks.

- Each vent sits in a small steaming hollow, with basalt and magma around it, and **Lithium Deposits** in the walls. The vents
  of a cluster are at least 4 blocks apart, so each has room for its own plant.
- Each vent has a heat, 60% to 100%, set when the world made it. Hotter vents make more power. Right-click one to see its heat.
- Vents can't be broken.
- A **wild** vent (no turbine on it) erupts every 2 to 5 minutes: for 6 seconds, a column of scalding steam 8 blocks high
  throws whoever stands in it upward and does 1 heart a second. It hisses and seeps steam, so you can find it by ear.
- **Lithium Deposits** drop 1 to 3 Lithium Crystals (more with Fortune), or themselves with Silk Touch. They're iron-pickaxe
  ore.

**A geothermal plant**, on one vent:

```
   above the casings:   E E E        E = Heat Exchanger (0 to 8, optional)
                        E T E        T = Geothermal Turbine, on the vent
                        E E E
   at the vent's level: C C C        C = Geothermal Casing (all 8)
                        C V C        V = the Geyser Vent
                        C C C
```

- Put the **Geothermal Turbine** on the vent, the 8 **Geothermal Casings** around the vent at its level, and up to 8 **Heat
  Exchangers** on top of the casings, around the turbine.
- A plant makes 90 FE/t on a 100% vent. Each Heat Exchanger adds 12%, so a full plant on a 100% vent makes 176 FE/t. A 60%
  vent makes 60% of that.
- It makes power steadily, day and night. It holds 200,000 FE and sends up to 2,000 FE a tick to the blocks around the turbine
  and through the casings' outer faces, so cables can plug into the casings too.
- The turbine caps the vent: no more eruptions.
- Right-click the turbine for its window: the vent's heat, the output, the casings missing, the exchangers.

## The battery bank

A **Battery Controller**, and **Battery Cells** and **Battery Ports** joined to it face to face, in any shape (up to 512 blocks).

| Cell | Holds |
|---|---|
| **Battery Cell** | 1,000,000 FE |
| **Advanced Battery Cell** | 8,000,000 FE |
| **Quantum Battery Cell** | 64,000,000 FE |

- Power goes in through **input ports** (blue) and out through **output ports** (orange), up to 16,000 FE a tick each.
  Sneak-right-click a port to switch it. Right-click a port or the controller for the bank's window.
- The window shows what it holds and what came in and went out in the last tick.
- Breaking the controller loses what's stored. Taking cells away loses what no longer fits.
- One controller per bank: two joined controllers both stop and say so.

## Cables and pipes

| Cable or pipe | Moves a tick |
|---|---|
| **Copper Cable** | 1,000 FE |
| **Gold Cable** | 8,000 FE |
| **Superconducting Cable** | 64,000 FE |
| **Fluid Pipe** | 1,000 mB |
| **Reinforced Fluid Pipe** | 8,000 mB |

- Joined cables make a network. What goes in is shared fairly among everything the network touches that takes power.
- A network moves its slowest line's rate, so mixing tiers makes a bottleneck.
- Cables join cables, and pipes join pipes, any tier with any tier. A cable shows an arm toward each block it connects to.
- The pipes carry water (and any other fluid) the same way.

## Water: tanks and pumps

- **Electric Pump:** put it next to (or on) water. On power (20 FE/t) it draws 50 mB a tick and pushes it into the pipes, tanks
  and machines around it. By default it never uses up the source (`infiniteWater`). It glows while it pumps.
- **Fluid Tank:** holds 32,000 mB. Its glass shows how full it is. Buckets fill and empty it; right-click with an empty hand
  to see what's inside. Machines on its pipes draw from it.
- Every machine that takes water also takes it from a bucket, a pump or a tank beside it.

## Fuel canisters

| Canister | Made in | From | Used in |
|---|---|---|---|
| **Empty Fuel Canister** (2) | crafting table | an iron ingot, 4 steel ingots | the Electrolyzer, the Processor |
| **Pressurized Hydrogen Canister** | High-Voltage Electrolyzer | an empty canister, 2,000 mB water, 60,000 FE | fuel cells (120,000 FE); fusion with Reiryoku |
| **Pressurized Hydrazine Canister** | Chemical Processor | 2 Hydrogen Canisters, 1,000 mB water, a redstone, 60,000 FE (one empty canister back) | fuel cells (540,000 FE, twice the output) |
| **Deuterium Canister** | High-Voltage Electrolyzer | an empty canister, 20,000 mB water, 200,000 FE | fusion |
| **Tritium Canister** | Chemical Processor | an empty canister, a Lithium Crystal, 150,000 FE | fusion |

- **High-Voltage Electrolyzer:** water in (16,000 mB tank), power in (400 FE/t while it works), empty canisters in. The button
  switches between Hydrogen and Deuterium (the job underway finishes as it started).
- **Chemical Processor:** the same, at 300 FE/t, with a catalyst slot. The button switches between Hydrazine and Tritium.
- Both show their water, power and progress, and say what's missing. Hover an empty slot to see what goes in it.
- Spent canisters always come back empty, to be filled again.

## Fuel cell stacks

A **Fuel Cell Controller**, and **Fuel Cells** and **Pressure Regulators** joined to it face to face (any shape, up to 64 cells).

- Put Hydrogen or Hydrazine Canisters in the controller and press **Start**.
- Each cell makes 40 FE/t on hydrogen, 80 FE/t on hydrazine.
- **Pressure:** each Pressure Regulator keeps 4 cells safe on hydrogen, or 2 on hydrazine (it runs hotter). With more cells
  than that, the pressure climbs 2% a second for each cell too many. With enough regulators it falls 5% a second.
- At 75% the window warns: "Pressure rising: add regulators!". At 100% the stack **ruptures**: an explosion that grows with the
  stack (from half a TNT up to twice a TNT's). With `powerFailures` off it shuts itself down instead, and can be started again
  once the pressure is back under 50%.
- Spent canisters come out in its spent slots.

## The Military RTG

- Craft a **Sealed RTG Core** from an **Isotope Capsule** (from a crashed DEM ship's Ship Core), 4 Bandersnatch Plating and 4
  steel ingots, then seal it in a **Military RTG**.
- It makes 30 FE/t, always, from the moment it's placed: no fuel, no pipes, no heat, no off switch. It holds 20,000 FE.
- That runs two perimeter pylons, or a relay's uplink with power to spare. It's not meant to run a base.
- `coreLifeHours` (0 by default: forever) makes cores run down. A broken RTG keeps what's left of its core, and its tooltip says
  how much.

## Territory Perimeter Pylons

- A powered pylon raises a **Territory**: it links to the nearest powered pylons within 24 blocks (2 links each, so a ring of
  them closes), and a crackling wall 6 blocks high stands between linked pylons.
- A monster that tries to cross the wall is thrown back and hurt (1 heart). No monster gets within 3 blocks of a pylon either.
- Players, animals and villagers pass freely.
- Each pylon uses 12 FE/t while it's up. Right-click for its status: up or down, its links, its power.
- Gamerule `perimeterPylons` false: they stay down.

## Orbital Relays

- Power through DEM's old satellites, without cables. Each relay needs a view of the sky.
- Set a relay to **Sending** or **Receiving**, and pick its channel (0 to 99) with the buttons in its window.
- A sending relay beams what it gets (up to 4,000 FE a tick), less 10% on the way, to the receiving relays on the same channel.
  They share it and pass it on to the blocks around them.
- Channels are your own: only your relays share them, and only you can change your relay's channel.
- A sending relay uses 8 FE/t for its uplink. Receivers need only the sky.
- The relays only reach each other while their chunks are loaded. Other dimensions only with `crossDimension`.
- Gamerule `orbitalRelays` false: they're off.

## The fusion reactor

A 5x5x5 cube:

- **Edges and corners:** Reactor Casing.
- **The faces' middles (3x3 on each side):** Reactor Casing, Reactor Glass, Reactor Coolant Ports, Reactor Power Ports and the
  Fusion Reactor Controller (exactly one). At least one Coolant Port and one Power Port.
- **Inside:** 26 Magnetic Coils around an empty middle, the plasma chamber.

The controller's window says what's wrong. To run it:

1. **Charge it:** power into a Power Port until it holds the 10,000,000 FE ignition energy (it holds 20,000,000).
2. **Coolant:** water into a Coolant Port (one Electric Pump is enough).
3. **Fuel:** a Deuterium and a Tritium Canister (or, with `fuel` set to REIRYOKU or EITHER, a Hydrogen Canister and a full
   Reiryoku Container).
4. **Ignite.** It spends the ignition energy over 30 seconds heating the plasma, then burns.

- Burning, it makes 8,000 FE/t, less 1,000 for its coils: 7,000 FE/t, sent out through its Power Ports (up to 32,000 a tick).
- A Deuterium and Tritium pair burns for 10 minutes; Hydrogen and Reiryoku for 5. It loads the next fuel by itself, and goes
  out safely when there's none.
- **Heat:** the burn heats it, and water cools it (up to 40 mB a tick, 25 keeps it even). Without water it climbs; at 80% it sounds
  a warning and tells its owner (if they are near). At 100% it **melts down**: a big explosion (three times a TNT's) that sets
  fires. With `powerFailures` off it **scrams** instead: it shuts down and cools off.
- **Shut down** puts it out at once.

## Settings

**Gamerules** (per world):

| Gamerule | Default | What it does |
|---|---|---|
| `powerFailures` | true | false: fuel cell stacks shut down instead of rupturing, and reactors scram instead of melting down |
| `geysers` | true | false: no geysers in new chunks |
| `geyserEruptions` | true | false: wild geysers don't erupt |
| `perimeterPylons` | true | false: pylons stay down |
| `orbitalRelays` | true | false: relays are off |

**Config** (`config/datealive-server.toml`, or a world's own `serverconfig/datealive-server.toml`). Each setting has its comment
in the file. Damage is in tenths (20 = a heart), explosions in tenths of a TNT's 40.

| Section | Settings (defaults) |
|---|---|
| `[power]` | `explosionsBreakBlocks` true: whether a rupture's or a meltdown's explosion breaks blocks |
| `[power.solar]` | `basicPeak` 16, `advancedPeak` 64, `rainPercent` 40, `thunderPercent` 15, `basicCapacity` 16000, `advancedCapacity` 64000 |
| `[power.geysers]` | `generate` true, `rarity` 48, `minVents` 2, `maxVents` 5, `spread` 10, `minY` -40, `maxY` 10, `heatMin` 60, `heatMax` 100, `lithium` 6, `eruptMinSeconds` 120, `eruptMaxSeconds` 300, `eruptSeconds` 6, `eruptHeight` 8, `eruptDamage` 20 |
| `[power.geothermal]` | `baseOutput` 90, `exchangerPercent` 12, `capacity` 200000, `push` 2000 |
| `[power.battery]` | `basicCell` 1000000, `advancedCell` 8000000, `quantumCell` 64000000, `portRate` 16000, `maxBlocks` 512 |
| `[power.cables]` | `copper` 1000, `gold` 8000, `superconductor` 64000, `pipe` 1000, `reinforcedPipe` 8000, `maxNetwork` 4096 |
| `[power.fluids]` | `tankCapacity` 32000, `pumpPerTick` 50, `pumpEnergyPerTick` 20, `infiniteWater` true, `pumpBuffer` 4000, `pumpCapacity` 10000 |
| `[power.electrolyzer]` | `waterTank` 16000, `capacity` 200000, `maxEnergyInput` 4000, `energyPerTick` 400, `hydrogenWater` 2000, `hydrogenEnergy` 60000, `deuteriumWater` 20000, `deuteriumEnergy` 200000 |
| `[power.processor]` | `waterTank` 8000, `capacity` 200000, `maxEnergyInput` 4000, `energyPerTick` 300, `hydrazineHydrogen` 2, `hydrazineWater` 1000, `hydrazineEnergy` 60000, `hydrazineCatalyst` ("1 minecraft:redstone"), `tritiumEnergy` 150000, `tritiumInput` ("1 datealive:lithium_crystal") |
| `[power.fuelCells]` | `hydrogenPerCell` 40, `hydrazinePerCell` 80, `hydrogenEnergy` 120000, `hydrazineEnergy` 540000, `hydrogenPerRegulator` 4, `hydrazinePerRegulator` 2, `pressureRise` 20, `pressureFall` 50 (tenths of a percent a second), `capacity` 100000, `maxCells` 64, `ruptureBase` 20, `rupturePerCell` 3, `ruptureMax` 80 |
| `[power.rtg]` | `output` 30, `capacity` 20000, `push` 1000, `coreLifeHours` 0 (forever) |
| `[power.pylons]` | `energyPerTick` 12, `linkRange` 24, `maxLinks` 2, `repelRadius` 3, `height` 6, `capacity` 10000, `damage` 20 |
| `[power.relays]` | `upkeep` 8, `maxTransfer` 4000, `lossPercent` 10, `crossDimension` false, `capacity` 40000, `channels` 100 |
| `[power.fusion]` | `fuel` DT (or REIRYOKU, or EITHER), `ignitionEnergy` 10000000, `capacity` 20000000, `output` 8000, `coilUpkeep` 1000, `heatupSeconds` 30, `burnSecondsDT` 600, `burnSecondsReiryoku` 300, `coolantPerTick` 40, `heatPerTick` 50, `coolingPerMb` 2, `maxHeat` 60000, `warnPercent` 80, `explosionPower` 120, `fire` true, `push` 32000 |

NeoForge sends this file to each player who joins, so the windows and tooltips show the server's numbers.

### Recipes (crafting table)

| Block or item | Recipe |
|---|---|
| **Solar Panel** | 3 glass, 2 lapis lazuli, a redstone, 2 steel ingots, a copper ingot |
| **Advanced Solar Panel** | 4 Solar Panels, 2 gold ingots, 2 diamonds, a Realizer Circuit |
| **Geo Probe** | 4 steel ingots, a compass, a redstone, an iron ingot |
| **Geothermal Turbine** | 4 steel ingots, an iron block, 2 pistons, a furnace, a redstone block |
| **Geothermal Casing** (4) | 4 steel ingots, 4 copper ingots, a terracotta |
| **Heat Exchanger** (2) | 4 copper ingots, 4 iron bars, a steel ingot |
| **Battery Controller** | 5 steel ingots, a comparator, 2 redstone, a gold ingot |
| **Battery Cell** | 4 steel ingots, 4 redstone, a copper block |
| **Advanced Battery Cell** | 4 gold ingots, 2 lapis blocks, 2 diamonds, a Battery Cell |
| **Quantum Battery Cell** | 4 ender eyes, 2 netherite scrap, 2 Advanced Battery Cells, a Realizer Circuit |
| **Battery Port** | 4 steel ingots, 2 copper ingots, 2 redstone, an iron ingot |
| **Copper Cable** (6) | 3 copper ingots, 6 dried kelp |
| **Gold Cable** (6) | 3 gold ingots, 2 redstone, 4 dried kelp |
| **Superconducting Cable** (4) | 4 Gold Cables, 4 packed ice, a Realizer Circuit |
| **Fluid Pipe** (8) | 6 copper ingots, 3 glass |
| **Reinforced Fluid Pipe** (3) | 3 Fluid Pipes, 6 steel ingots |
| **Fluid Tank** | 4 steel ingots, 4 glass |
| **Electric Pump** | 4 steel ingots, a bucket, 3 Fluid Pipes, a copper block |
| **Empty Fuel Canister** (2) | an iron ingot, 4 steel ingots |
| **High-Voltage Electrolyzer** | 5 steel ingots, glass, 2 copper blocks, a cauldron, a redstone block |
| **Chemical Processor** | 5 steel ingots, glass, 2 brewing stands, a redstone block, a cauldron |
| **Fuel Cell Controller** | 5 steel ingots, a Realizer Circuit, 2 glass, a quartz block, a redstone block |
| **Fuel Cell** (2) | 4 steel ingots, 2 quartz, 2 gold ingots, a lapis lazuli |
| **Pressure Regulator** | 4 steel ingots, 2 iron bars, 2 iron ingots, a piston |
| **Sealed RTG Core** | an Isotope Capsule, 4 Bandersnatch Plating, 4 steel ingots |
| **Military RTG** | a Sealed RTG Core, 4 steel ingots, 4 iron bars |
| **Territory Perimeter Pylon** (2) | an amethyst shard, 2 quartz, 4 steel ingots, a redstone block |
| **Orbital Relay** | 3 white concrete, 4 steel ingots, an ender eye, a Realizer Circuit |
| **Fusion Reactor Controller** | 4 Realizer Circuits, 2 diamond blocks, 2 steel blocks, a nether star |
| **Reactor Casing** (8) | 4 steel ingots, 4 obsidian |
| **Reactor Glass** (4) | 4 steel ingots, 4 glass |
| **Magnetic Coil** (2) | 4 copper ingots, 4 redstone, an iron ingot |
| **Reactor Coolant Port** | a Fluid Pipe over a Reactor Casing |
| **Reactor Power Port** | a Gold Cable over a Reactor Casing |

A full reactor takes 98 outer blocks (casings, glass, ports and the controller) and 26 coils.

## Install

1. Copy `src/` over your project (the Java files and the resources).
2. Run `gradlew build`, then start the game once: `config/datealive-server.toml` gets the new `[power]` section.

There's nothing to delete. The language file, the two block tags and the Ship Core's loot table are replaced with versions
that have the new lines. Existing worlds keep working:

- Geysers only appear in new chunks. In a world you already explored, go somewhere new (the Geo Probe helps).
- Ship Cores you break from now on drop isotope capsules.
- Your machines' power works as before; everything new can plug into them.

### What's in it

- **New code (30 files):**
  - Plain Java, testable on its own: `Power` (every rule: the sun, geysers, plants, banks, networks, canisters, fuel cell
    pressure, pylon links, relays, the reactor's shape and burn)
  - Shared machine code: `PowerBlockEntity`, `PowerMachineBlock`, `PowerEnergy` (FE storage), `PowerMenu` and `PowerScreen`
    (one window for every machine), `PowerCapabilities` (what plugs into what), `PowerIndex` (where the pylons and relays are)
  - Cables and pipes: `CableBlock` and `PowerGrid` (the networks)
  - Solar and geothermal: `SolarPanelBlockEntity`, `GeyserVentBlockEntity`, `GeyserFeature` (world generation),
    `GeothermalTurbineBlockEntity`, `GeoProbeItem`
  - Storage: `BatteryControllerBlockEntity`, `BatteryPortBlock`, `FluidTankBlock`, `FluidTankBlockEntity`, `PumpBlockEntity`
  - Fuel: `CanisterItem`, `FillOnlyTank`, `ElectrolyzerBlockEntity`, `ChemicalProcessorBlockEntity`,
    `FuelCellControllerBlockEntity`
  - Outposts: `RtgBlockEntity`, `RtgItem`, `PylonBlockEntity`, `RelayBlockEntity`
  - Fusion: `FusionControllerBlockEntity`
- **Changed code (4 files):**
  - `DateALiveMod`: the gamerules, blocks, items, block entities, the window, the world generation feature, the capabilities,
    the creative tab
  - `DateALiveConfig`: the `[power]` section
  - `ConfigSplit` (`[power]` goes in the server file) and `ModAdvancements`
- **Resources (275 files):**
  - 60 block and 9 item textures
  - block states and models for the 33 blocks, models for the 42 items
  - 33 loot tables (the Ship Core's now has isotope capsules) and 34 crafting-table recipes
  - the pickaxe and iron-tool tags
  - eight advancements: "Tapping the Earth", "Charged Up", "Bottled Lightning", "Clean Burn", "Half-Life", "Hold the Line",
    "Uplink Established" and "A Star in a Bottle"
  - world generation (the geyser feature, where it's placed, and the biome modifier that puts it in the overworld)
  - the language file, with 101 new lines (the gamerules' names and descriptions in the world options among them)

## Pictures

These are my mocks, not screenshots.

- `geyser_cave.png`: a geyser cluster as the world makes it, cut open and drawn in 3D with the mod's textures: a geothermal
  plant on one vent, the other still wild and erupting, and lithium in the walls.
- `fusion_reactor.png`: the reactor cut open while it burns (the coils and the plasma chamber), with its ports, a pump and a
  battery bank.
- `outpost_and_base.png`: an outpost (an RTG running two linked pylons and their wall) and a base (solar, a pump on water, a
  tank, the Electrolyzer, the Processor, a fuel cell stack and an Orbital Relay, joined by cables and pipes).
- `power_windows.png`: the six windows (the geothermal plant, the battery bank, the Electrolyzer, the fuel cell stack, the relay
  and the fusion reactor), drawn from the screen's own layout code.
- `round23_textures.png`: the new textures.

## Testing

- **New checks: 1,832**
  - **The rules (1,627):**
    - the sun through the day, rain and storms, roofs and sunless dimensions
    - geyser clusters from 500 seeds: the vent count, the gaps between vents, the spread; eruption waits
    - a plant's output by heat, casings and exchangers; the battery bank's capacity; fair sharing on a network, the slowest line
    - the electrolyzer's and processor's jobs, costs and what's in the way; catalyst lines that don't read
    - fuel cell pressure on both fuels, the rupture's size, every status
    - pylon links (the closest pairs, at most two each, rings that close) and crossing a wall
    - relay channels and the loss
    - the reactor's shape (every wrong spot, the ports, one controller), lighting, burning, running out, heat, the warning,
      the meltdown and the scram
    - all 107 settings: each in the server file with its default, range and comment, and each one reaching its rule
  - **The game's code, read:** the registrations, the gamerules, the capabilities, the advancements, and every resource (block
    states, models, textures, loot, recipes, tags, advancements, world generation, the language file)
  - **On a stand-in world, with the real classes (205):**
    - solar panels through a day; cables and pipes joining, sharing and being cut
    - a geyser cluster generated, a wild vent erupting, a plant built block by block and capping it
    - a battery bank in an odd shape, ports switched, cells taken away
    - pumps, tanks, buckets, the Electrolyzer and the Processor making every canister
    - a fuel cell stack running, warning, rupturing, and shutting down with `powerFailures` off
    - an RTG (and its core's life kept when it's broken), pylons raising their wall and throwing a monster back, relays on
      channels, owners and the sky
    - the fusion reactor from an empty frame to a burn, Reiryoku fuel, the meltdown and the scram
    - the windows: every bar and line fits, nothing overlaps, every empty slot says what goes in
    - the Geo Probe, and saving and loading every block
- **Planted bugs:** 191 deliberately planted bugs were all caught. The first run missed 12, so I added checks for them. One
  planted bug stopped the code compiling, so I rewrote it to one that compiles, and the tests catch that too.
- **Older checks:** all 10,056 checks in 29 suites still pass. The round-25 check that each setting is in exactly one file now
  knows the 107 new ones.
- **Compiling:** everything compiles cleanly against my stand-ins for Minecraft and NeoForge, and all 348 Java files in the
  finished project parse.
- **Problems the tests turned up, all fixed:**
  - a receiving relay could never come online (it was asked to pay the uplink's upkeep too)
  - a generator gave all its power to its first neighbour instead of sharing it
  - the geothermal plant only sent power from the turbine, not through its casings
  - the fuel cell's button, the battery bank's In/Out line, the reactor's power bar and two status lines didn't fit their
    windows
  - breaking a machine tried to drop its empty slots
- **Not run in game:** it still needs a real build.

## Things to check in game

1. In new chunks, go down to y 0 or so and right-click a Geo Probe: it points to a vent. Find the cluster. Stand near a wild
   vent until it erupts.
2. Build a geothermal plant with one casing missing and right-click the turbine: "1 Geothermal Casing missing". Finish it, then
   add Heat Exchangers and watch the output rise.
3. Solar Panels at noon, in the rain, at night, and under a roof.
4. Build a battery bank in an odd shape with an input and an output port. Sneak-right-click a port to switch it.
5. Cables from the plant to the bank and from the bank to a Formula Lab or Fabricator: the machine's power bar rises.
6. An Electric Pump on water, pipes to a Fluid Tank: the tank's glass fills. Then pipes to an Electrolyzer.
7. Fill Hydrogen Canisters, then Hydrazine in the Chemical Processor.
8. A fuel cell stack with 8 cells and 2 regulators on hydrogen: it runs. Switch to hydrazine: the pressure climbs and the
   window warns. In a test world, let it rupture. Then `/gamerule powerFailures false` and do it again: it shuts down.
9. Break a Ship Core in a cleared wreck: isotope capsules. Make an RTG Core and an RTG.
10. Four pylons in a square around an RTG or two, with cables: the wall goes up. Watch a zombie at night try to cross.
11. Two Orbital Relays far apart on the same channel, one sending, one receiving: power arrives at the other end.
12. A friend's relay on the same channel doesn't get your power.
13. Build the fusion reactor with one block wrong: the window says how many. Finish it, charge it, give it water and D-T fuel,
    and Ignite.
14. Cut its water while it burns: the warning, then the meltdown (in a test world), or the scram with `powerFailures` false.
15. Set `[power.fusion] fuel` to REIRYOKU and burn a Hydrogen Canister with a full Reiryoku Container.
16. Each GUI scale: nothing in the power windows overlaps.
17. `/gamerule geysers false`, `geyserEruptions false`, `perimeterPylons false`, `orbitalRelays false`: each does what it says.
