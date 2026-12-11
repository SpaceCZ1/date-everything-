package datealive;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Power, as numbers: solar panels and the sun, geysers and the geothermal plants built on them, the battery bank, cables and
 * pipes (how a network shares what goes into it), the electrolyzer and the chemical processor, fuel cell stacks and their
 * pressure, the military RTG, the perimeter pylons' links, the orbital relays, and the fusion reactor (its shape, its burn,
 * its heat). Plain Java, so it can be tested. The config's [power] sections fill the rules.
 */
public final class Power {
    private Power() {}

    static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    static long key(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF);
    }

    // =================================================================================================================
    // SOLAR
    // =================================================================================================================

    /**
     * @param basicPeak a Solar Panel's FE/t at noon under a clear sky
     * @param advancedPeak an Advanced Solar Panel's
     * @param rainPercent what's left of it in the rain
     * @param thunderPercent ...and in a thunderstorm
     * @param basicCapacity power a Solar Panel holds
     * @param advancedCapacity ...and an Advanced one
     */
    public record SolarRules(int basicPeak, int advancedPeak, int rainPercent, int thunderPercent, int basicCapacity, int advancedCapacity) {
        public static final SolarRules DEFAULT = new SolarRules(16, 64, 40, 15, 16_000, 64_000);
    }

    /** How high the sun is, 0 to 1000, at a time of day (0: sunrise, 6000: noon, 12000: sunset; none at night). */
    public static int sun(long dayTime) {
        long t = Math.floorMod(dayTime, 24000L);
        if (t >= 12000) return 0;
        return (int) Math.round(1000 * Math.sin(Math.PI * t / 12000.0));
    }

    /** A panel's FE/t: none without a sky over it or a sun in the dimension. */
    public static int solar(int peak, long dayTime, boolean sunDimension, boolean seesSky, boolean raining, boolean thundering, SolarRules r) {
        if (!sunDimension || !seesSky || peak <= 0) return 0;
        int weather = thundering ? r.thunderPercent() : raining ? r.rainPercent() : 100;
        return (int) ((long) peak * sun(dayTime) * clamp(weather, 0, 100) / 100_000L);
    }

    // =================================================================================================================
    // GEYSERS AND GEOTHERMAL
    // =================================================================================================================

    /**
     * @param generate whether new chunks get geysers
     * @param rarity one cluster in this many chunks, on average
     * @param minVents the fewest vents in a cluster
     * @param maxVents the most
     * @param spread how far from the cluster's middle a vent can be, in blocks
     * @param minY the lowest a cluster's middle can be
     * @param maxY the highest
     * @param heatMin the coolest a vent can be, in percent
     * @param heatMax the hottest
     * @param lithium lithium deposits around each vent (at most)
     * @param eruptMinSeconds the shortest wait between a wild vent's eruptions
     * @param eruptMaxSeconds the longest
     * @param eruptSeconds how long an eruption lasts
     * @param eruptHeight how high its steam reaches, in blocks
     * @param eruptDamage what it does a second to anyone in it, in tenths of a point (20: a heart)
     */
    public record GeyserRules(boolean generate, int rarity, int minVents, int maxVents, int spread, int minY, int maxY, int heatMin, int heatMax, int lithium,
                              int eruptMinSeconds, int eruptMaxSeconds, int eruptSeconds, int eruptHeight, int eruptDamage) {
        public static final GeyserRules DEFAULT = new GeyserRules(true, 48, 2, 5, 10, -40, 10, 60, 100, 6, 120, 300, 6, 8, 20);

        public int vents(int random) {
            int lo = clamp(Math.min(minVents, maxVents), 1, 12), hi = clamp(Math.max(minVents, maxVents), lo, 12);
            return lo + Math.floorMod(random, hi - lo + 1);
        }
    }

    /** No two vents of a cluster closer than this (so each has room for its plant). */
    public static final int VENT_GAP = 4;

    /**
     * A cluster's vents, from its seed: {dx, dy, dz} each, relative to the cluster's middle (the first at the middle), at least
     * VENT_GAP apart, within its spread, a little above or below each other. (A vent's heat comes from where it is.)
     */
    public static List<int[]> cluster(long seed, GeyserRules r) {
        Random random = new Random(seed);
        int want = r.vents(random.nextInt(1000)), spread = clamp(r.spread(), VENT_GAP, 12);
        List<int[]> out = new ArrayList<>();
        out.add(new int[]{0, 0, 0});
        for (int tries = 0; out.size() < want && tries < 200; tries++) {
            int dx = random.nextInt(spread * 2 + 1) - spread, dz = random.nextInt(spread * 2 + 1) - spread, dy = random.nextInt(5) - 2;
            if (dx * dx + dz * dz > spread * spread) continue;
            boolean far = true;
            for (int[] v : out) if (Math.abs(v[0] - dx) < VENT_GAP && Math.abs(v[2] - dz) < VENT_GAP) far = false;
            if (far) out.add(new int[]{dx, dy, dz});
        }
        return out;
    }

    /** Ticks until a wild vent's next eruption. */
    public static int eruptionWait(long random, GeyserRules r) {
        int lo = Math.max(10, Math.min(r.eruptMinSeconds(), r.eruptMaxSeconds())), hi = Math.max(lo, Math.max(r.eruptMinSeconds(), r.eruptMaxSeconds()));
        return (lo + (int) Math.floorMod(random, (long) (hi - lo + 1))) * 20;
    }

    /** The 8 spots around a vent (x, z), at its height: a plant's Geothermal Casings; above them, its Heat Exchangers. */
    public static final int[][] RING = {{-1, -1}, {0, -1}, {1, -1}, {-1, 0}, {1, 0}, {-1, 1}, {0, 1}, {1, 1}};

    /**
     * @param baseOutput a plant's FE/t on a vent at 100% heat, with no Heat Exchangers
     * @param exchangerPercent what each Heat Exchanger adds
     * @param capacity power a turbine holds
     * @param pushRate the most it sends on each tick
     */
    public record GeothermalRules(int baseOutput, int exchangerPercent, int capacity, int pushRate) {
        public static final GeothermalRules DEFAULT = new GeothermalRules(90, 12, 200_000, 2_000);
    }

    /** A plant's FE/t: none with casings missing or no vent; more with a hotter vent and more exchangers (8 at most). */
    public static int geothermal(int heat, int missingCasings, int exchangers, GeothermalRules r) {
        if (missingCasings > 0 || heat <= 0) return 0;
        int ex = clamp(exchangers, 0, RING.length);
        return (int) Math.round(Math.max(0, r.baseOutput()) * clamp(heat, 0, 100) / 100.0 * (1 + ex * Math.max(0, r.exchangerPercent()) / 100.0));
    }

    public enum GeoStatus {
        NO_VENT, CASINGS, RUNNING, FULL;

        public String text(int missing) {
            return switch (this) {
                case NO_VENT -> "It has to stand on a geyser vent";
                case CASINGS -> missing + " Geothermal Casing" + (missing == 1 ? "" : "s") + " missing";
                case RUNNING -> "Running";
                case FULL -> "Full: nothing is taking the power";
            };
        }
    }

    public static GeoStatus geoStatus(boolean vent, int missing, int stored, int capacity) {
        if (!vent) return GeoStatus.NO_VENT;
        if (missing > 0) return GeoStatus.CASINGS;
        return stored >= capacity ? GeoStatus.FULL : GeoStatus.RUNNING;
    }

    // =================================================================================================================
    // CLUSTERS: blocks joined face to face (the battery bank, the fuel cell stack)
    // =================================================================================================================

    /** The positions joined to {@code start} face to face through blocks that pass {@code member} ({x, y, z} each), at most {@code max}. */
    public static List<int[]> joined(int[] start, Predicate<int[]> member, int max) {
        List<int[]> out = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        java.util.ArrayDeque<int[]> queue = new java.util.ArrayDeque<>();
        int[][] dirs = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        seen.add(key(start[0], start[1], start[2]));
        for (int[] d : dirs) queue.add(new int[]{start[0] + d[0], start[1] + d[1], start[2] + d[2]});
        while (!queue.isEmpty() && out.size() < max) {
            int[] p = queue.poll();
            if (!seen.add(key(p[0], p[1], p[2])) || !member.test(p)) continue;
            out.add(p);
            for (int[] d : dirs) queue.add(new int[]{p[0] + d[0], p[1] + d[1], p[2] + d[2]});
        }
        return out;
    }

    // =================================================================================================================
    // THE BATTERY BANK
    // =================================================================================================================

    /**
     * @param basicCell FE a Battery Cell holds
     * @param advancedCell ...an Advanced one
     * @param quantumCell ...a Quantum one
     * @param portRate the most FE a Battery Port moves on each tick
     * @param maxBlocks the most cells and ports one controller takes in
     */
    public record BatteryRules(long basicCell, long advancedCell, long quantumCell, int portRate, int maxBlocks) {
        public static final BatteryRules DEFAULT = new BatteryRules(1_000_000L, 8_000_000L, 64_000_000L, 16_000, 512);
    }

    public static long batteryCapacity(int basic, int advanced, int quantum, BatteryRules r) {
        return Math.max(0, basic) * Math.max(0, r.basicCell()) + Math.max(0, advanced) * Math.max(0, r.advancedCell()) + Math.max(0, quantum) * Math.max(0, r.quantumCell());
    }

    /** "12.5M FE", "640k FE", "900 FE". */
    public static String fe(long fe) {
        if (fe >= 1_000_000_000L) return trim(fe / 1_000_000_000.0) + "G FE";
        if (fe >= 1_000_000L) return trim(fe / 1_000_000.0) + "M FE";
        if (fe >= 10_000L) return trim(fe / 1_000.0) + "k FE";
        return fe + " FE";
    }

    static String trim(double v) {
        String s = String.format(Locale.ROOT, v >= 100 ? "%.0f" : "%.1f", v);
        return s.endsWith(".0") ? s.substring(0, s.length() - 2) : s;
    }

    // =================================================================================================================
    // CABLES AND PIPES
    // =================================================================================================================

    /**
     * @param copper a Copper Cable network's FE a tick
     * @param gold a Gold Cable's
     * @param superconductor a Superconducting Cable's
     * @param pipe a Fluid Pipe network's mB a tick
     * @param reinforcedPipe a Reinforced Fluid Pipe's
     * @param maxNetwork the most cables (or pipes) in one network
     */
    public record CableRules(int copper, int gold, int superconductor, int pipe, int reinforcedPipe, int maxNetwork) {
        public static final CableRules DEFAULT = new CableRules(1_000, 8_000, 64_000, 1_000, 8_000, 4_096);

        public int rate(Line line) {
            return Math.max(0, switch (line) {
                case COPPER -> copper;
                case GOLD -> gold;
                case SUPERCONDUCTOR -> superconductor;
                case PIPE -> pipe;
                case REINFORCED_PIPE -> reinforcedPipe;
            });
        }
    }

    /** A kind of cable or pipe. Cables join cables and pipes join pipes, any tier with any tier. */
    public enum Line {
        COPPER(false), GOLD(false), SUPERCONDUCTOR(false), PIPE(true), REINFORCED_PIPE(true);

        public final boolean fluid;

        Line(boolean fluid) {
            this.fluid = fluid;
        }

        public boolean joins(Line other) {
            return other != null && other.fluid == fluid;
        }
    }

    /** What a network moves a tick: its slowest line's rate (mixing tiers makes a bottleneck). */
    public static int networkRate(List<Line> lines, CableRules r) {
        int rate = Integer.MAX_VALUE;
        for (Line l : lines) rate = Math.min(rate, r.rate(l));
        return lines.isEmpty() ? 0 : rate;
    }

    /**
     * Shares {@code amount} among receivers that want {@code wants[i]} at most: as evenly as it goes (the ones that want less are
     * filled, the rest split what's left, the last of them taking any odd unit), never more than in all.
     */
    public static int[] share(int amount, int[] wants) {
        int n = wants.length;
        int[] out = new int[n];
        if (n == 0 || amount <= 0) return out;
        Integer[] order = new Integer[n];
        for (int i = 0; i < n; i++) order[i] = i;
        Arrays.sort(order, Comparator.comparingInt(i -> Math.max(0, wants[i])));
        long left = amount;
        int open = n;
        for (int k = 0; k < n; k++) {
            int i = order[k];
            long fair = left / open;
            int give = (int) Math.min(Math.max(0, wants[i]), fair);
            out[i] = give;
            left -= give;
            open--;
        }
        return out;
    }

    // =================================================================================================================
    // FLUIDS: the tank and the pump
    // =================================================================================================================

    /**
     * @param tankCapacity mB a Fluid Tank holds
     * @param pumpPerTick mB an Electric Pump draws a tick
     * @param pumpFePerTick the power it uses a tick
     * @param infiniteWater true: it never uses up a water source block
     * @param pumpBuffer mB it holds
     * @param pumpCapacity power it holds
     */
    public record FluidRules(int tankCapacity, int pumpPerTick, int pumpFePerTick, boolean infiniteWater, int pumpBuffer, int pumpCapacity) {
        public static final FluidRules DEFAULT = new FluidRules(32_000, 50, 20, true, 4_000, 10_000);
    }

    // =================================================================================================================
    // THE ELECTROLYZER AND THE CHEMICAL PROCESSOR
    // =================================================================================================================

    /**
     * @param waterTank mB of water it holds
     * @param capacity power it holds
     * @param maxInput the most it takes in a tick
     * @param fePerTick what it uses a tick while working
     * @param hydrogenWater mB of water a Hydrogen Canister takes
     * @param hydrogenEnergy FE it takes
     * @param deuteriumWater mB of water a Deuterium Canister takes (heavy water is rare)
     * @param deuteriumEnergy FE it takes
     */
    public record ElectrolyzerRules(int waterTank, int capacity, int maxInput, int fePerTick, int hydrogenWater, int hydrogenEnergy, int deuteriumWater, int deuteriumEnergy) {
        public static final ElectrolyzerRules DEFAULT = new ElectrolyzerRules(16_000, 200_000, 4_000, 400, 2_000, 60_000, 20_000, 200_000);
    }

    /**
     * @param waterTank mB of water it holds
     * @param capacity power it holds
     * @param maxInput the most it takes in a tick
     * @param fePerTick what it uses a tick while working
     * @param hydrazineHydrogen Hydrogen Canisters a Hydrazine Canister takes
     * @param hydrazineWater mB of water it takes
     * @param hydrazineEnergy FE it takes
     * @param hydrazineCatalyst what else it takes ("count item_id" lines)
     * @param tritiumEnergy FE a Tritium Canister takes (from an empty canister)
     * @param tritiumInput what else it takes
     */
    public record ProcessorRules(int waterTank, int capacity, int maxInput, int fePerTick, int hydrazineHydrogen, int hydrazineWater, int hydrazineEnergy,
                                 List<String> hydrazineCatalyst, int tritiumEnergy, List<String> tritiumInput) {
        public static final ProcessorRules DEFAULT = new ProcessorRules(8_000, 200_000, 4_000, 300, 2, 1_000, 60_000, List.of("1 minecraft:redstone"),
                150_000, List.of("1 datealive:lithium_crystal"));
    }

    /** What the chemical processor makes. */
    public enum Recipe { HYDRAZINE, TRITIUM }

    /** What the electrolyzer makes. */
    public enum Gas { HYDROGEN, DEUTERIUM }

    /** Ticks a job of {@code energy} FE takes at {@code fePerTick}. */
    public static int jobTicks(int energy, int fePerTick) {
        if (energy <= 0) return 1;
        return (int) Math.max(1, (energy + (long) Math.max(1, fePerTick) - 1) / Math.max(1, fePerTick));
    }

    public enum MachineStatus {
        NO_WATER, NO_CANISTER, NO_INPUT, OUTPUT_FULL, NO_POWER, WORKING, READY;

        public String text() {
            return switch (this) {
                case NO_WATER -> "Not enough water";
                case NO_CANISTER -> "Put in an empty canister";
                case NO_INPUT -> "Missing an ingredient";
                case OUTPUT_FULL -> "Take out what it made";
                case NO_POWER -> "Not enough power";
                case WORKING -> "Working";
                case READY -> "Ready";
            };
        }
    }

    /** What's in the way, in the order to fix it. */
    public static MachineStatus machineStatus(boolean water, boolean canister, boolean inputs, boolean outputRoom, int stored, int fePerTick, boolean working) {
        if (!water) return MachineStatus.NO_WATER;
        if (!canister) return MachineStatus.NO_CANISTER;
        if (!inputs) return MachineStatus.NO_INPUT;
        if (!outputRoom) return MachineStatus.OUTPUT_FULL;
        if (stored < Math.max(1, fePerTick)) return MachineStatus.NO_POWER;
        return working ? MachineStatus.WORKING : MachineStatus.READY;
    }

    /** "count item_id" lines, summed by item (lines that don't read are skipped). */
    public static Map<String, Integer> items(List<String> lines) {
        Map<String, Integer> out = new java.util.LinkedHashMap<>();
        if (lines == null) return out;
        for (String line : lines) {
            String[] s = line == null ? new String[0] : line.trim().split("\\s+", 2);
            if (s.length != 2 || s[1].isBlank()) continue;
            try {
                int n = Integer.parseInt(s[0]);
                if (n > 0) out.merge(s[1].trim(), n, Integer::sum);
            } catch (NumberFormatException ignored) {
            }
        }
        return out;
    }

    // =================================================================================================================
    // FUEL CELL STACKS
    // =================================================================================================================

    public enum Fuel { HYDROGEN, HYDRAZINE }

    /**
     * @param hydrogenPerCell FE/t each Fuel Cell makes on hydrogen
     * @param hydrazinePerCell ...on hydrazine
     * @param hydrogenEnergy FE in a Hydrogen Canister
     * @param hydrazineEnergy FE in a Hydrazine Canister
     * @param hydrogenPerRegulator Fuel Cells a Pressure Regulator keeps safe on hydrogen
     * @param hydrazinePerRegulator ...on hydrazine (it runs hotter)
     * @param pressureRise tenths of a percent the pressure climbs a second for each cell past what the regulators handle
     * @param pressureFall tenths of a percent it falls a second while they keep up
     * @param capacity power a stack's controller holds
     * @param maxCells the most cells a stack takes
     * @param ruptureBase a rupture's explosion, in tenths
     * @param rupturePerCell what each cell adds to it, in tenths
     * @param ruptureMax the biggest it gets, in tenths
     */
    public record FuelCellRules(int hydrogenPerCell, int hydrazinePerCell, int hydrogenEnergy, int hydrazineEnergy, int hydrogenPerRegulator, int hydrazinePerRegulator,
                                int pressureRise, int pressureFall, int capacity, int maxCells, int ruptureBase, int rupturePerCell, int ruptureMax) {
        public static final FuelCellRules DEFAULT = new FuelCellRules(40, 80, 120_000, 540_000, 4, 2, 20, 50, 100_000, 64, 20, 3, 80);

        public int perCell(Fuel f) {
            return Math.max(0, f == Fuel.HYDRAZINE ? hydrazinePerCell : hydrogenPerCell);
        }

        public int energy(Fuel f) {
            return Math.max(1, f == Fuel.HYDRAZINE ? hydrazineEnergy : hydrogenEnergy);
        }

        public int perRegulator(Fuel f) {
            return Math.max(0, f == Fuel.HYDRAZINE ? hydrazinePerRegulator : hydrogenPerRegulator);
        }
    }

    /** Pressure is kept in tenths of a percent: 1000 is 100%. */
    public static final int PRESSURE_MAX = 1000, PRESSURE_WARN = 750, PRESSURE_RESTART = 500;

    /** The pressure a second later, with {@code cells} running on {@code fuel} and {@code regulators} venting it. */
    public static int pressure(int now, int cells, int regulators, Fuel fuel, boolean running, FuelCellRules r) {
        int handled = Math.max(0, regulators) * r.perRegulator(fuel);
        int excess = running ? Math.max(0, cells) - handled : 0;
        int next = excess > 0 ? now + excess * Math.max(0, r.pressureRise()) : now - Math.max(0, r.pressureFall());
        return clamp(next, 0, PRESSURE_MAX);
    }

    /** A rupture's explosion. */
    public static float rupturePower(int cells, FuelCellRules r) {
        return Math.min(Math.max(0, r.ruptureMax()), Math.max(0, r.ruptureBase()) + Math.max(0, cells) * Math.max(0, r.rupturePerCell())) / 10.0F;
    }

    public enum CellStatus {
        NO_CELLS, OFF, NO_FUEL, SHUT_DOWN, WARNING, RUNNING, FULL;

        public String text() {
            return switch (this) {
                case NO_CELLS -> "No Fuel Cells joined to it";
                case OFF -> "Off";
                case NO_FUEL -> "Out of fuel";
                case SHUT_DOWN -> "Shut down: too much pressure";
                case WARNING -> "Pressure rising: add regulators!";
                case RUNNING -> "Running";
                case FULL -> "Full: nothing is taking the power";
            };
        }
    }

    public static CellStatus cellStatus(int cells, boolean on, boolean fuel, boolean shutDown, int pressure, int stored, int capacity) {
        if (cells <= 0) return CellStatus.NO_CELLS;
        if (shutDown) return CellStatus.SHUT_DOWN;
        if (!on) return CellStatus.OFF;
        if (!fuel) return CellStatus.NO_FUEL;
        if (stored >= capacity) return CellStatus.FULL;
        return pressure >= PRESSURE_WARN ? CellStatus.WARNING : CellStatus.RUNNING;
    }

    // =================================================================================================================
    // THE MILITARY RTG
    // =================================================================================================================

    /**
     * @param output its FE/t, always
     * @param capacity power it holds
     * @param pushRate the most it sends on each tick
     * @param coreLifeHours how long a core lasts, in hours of play (0: forever)
     */
    public record RtgRules(int output, int capacity, int pushRate, int coreLifeHours) {
        public static final RtgRules DEFAULT = new RtgRules(30, 20_000, 1_000, 0);
    }

    // =================================================================================================================
    // PERIMETER PYLONS
    // =================================================================================================================

    /**
     * @param fePerTick what a pylon uses a tick while its Territory is up
     * @param linkRange how far apart two pylons can link, in blocks
     * @param maxLinks the most links a pylon makes (2: a ring)
     * @param repelRadius how close to a pylon an enemy may come
     * @param height how high the wall between two pylons reaches
     * @param capacity power a pylon holds
     * @param damage what the wall does to an enemy that meets it, in tenths of a point (20: a heart)
     */
    public record PylonRules(int fePerTick, int linkRange, int maxLinks, int repelRadius, int height, int capacity, int damage) {
        public static final PylonRules DEFAULT = new PylonRules(12, 24, 2, 3, 6, 10_000, 20);
    }

    /**
     * The links among pylons ({x, y, z} each): the closest pairs first, each pylon in at most maxLinks, no pair farther apart
     * than linkRange (across the ground) or 8 up or down. Pairs of indices, the lower first.
     */
    public static List<int[]> links(List<int[]> pylons, PylonRules r) {
        List<int[]> pairs = new ArrayList<>();
        long range2 = (long) r.linkRange() * r.linkRange();
        for (int i = 0; i < pylons.size(); i++) {
            for (int j = i + 1; j < pylons.size(); j++) {
                int[] a = pylons.get(i), b = pylons.get(j);
                long dx = a[0] - b[0], dz = a[2] - b[2];
                if (dx * dx + dz * dz <= range2 && dx * dx + dz * dz > 0 && Math.abs(a[1] - b[1]) <= 8) pairs.add(new int[]{i, j});
            }
        }
        pairs.sort(Comparator.<int[]>comparingLong(p -> {
            int[] a = pylons.get(p[0]), b = pylons.get(p[1]);
            return (long) (a[0] - b[0]) * (a[0] - b[0]) + (long) (a[2] - b[2]) * (a[2] - b[2]);
        }).thenComparingInt(p -> p[0]).thenComparingInt(p -> p[1]));
        int[] count = new int[pylons.size()];
        List<int[]> out = new ArrayList<>();
        for (int[] p : pairs) {
            if (count[p[0]] >= r.maxLinks() || count[p[1]] >= r.maxLinks()) continue;
            count[p[0]]++;
            count[p[1]]++;
            out.add(p);
        }
        return out;
    }

    /** Which side of the line from a to b a point is on (x and z): positive, negative, or 0 on it. */
    public static double side(double ax, double az, double bx, double bz, double px, double pz) {
        return (bx - ax) * (pz - az) - (bz - az) * (px - ax);
    }

    /** Whether a move from (x0, z0) to (x1, z1) crosses the link from a to b. */
    public static boolean crosses(double x0, double z0, double x1, double z1, double ax, double az, double bx, double bz) {
        double s0 = side(ax, az, bx, bz, x0, z0), s1 = side(ax, az, bx, bz, x1, z1);
        if (s0 == 0 && s1 == 0) return false;
        if ((s0 > 0 && s1 > 0) || (s0 < 0 && s1 < 0)) return false;
        double t0 = side(x0, z0, x1, z1, ax, az), t1 = side(x0, z0, x1, z1, bx, bz);
        return !((t0 > 0 && t1 > 0) || (t0 < 0 && t1 < 0));
    }

    /** How far a point is from the link a-b (x and z). */
    public static double distance(double ax, double az, double bx, double bz, double px, double pz) {
        double dx = bx - ax, dz = bz - az, len2 = dx * dx + dz * dz;
        double t = len2 == 0 ? 0 : Math.max(0, Math.min(1, ((px - ax) * dx + (pz - az) * dz) / len2));
        double cx = ax + t * dx, cz = az + t * dz;
        return Math.sqrt((px - cx) * (px - cx) + (pz - cz) * (pz - cz));
    }

    // =================================================================================================================
    // ORBITAL RELAYS
    // =================================================================================================================

    /**
     * @param upkeep what a sending relay uses a tick to keep its uplink (a receiver needs only the sky)
     * @param maxTransfer the most a sending relay sends a tick
     * @param lossPercent what's lost on the way
     * @param crossDimension whether relays reach other dimensions
     * @param capacity power a relay holds
     * @param channels channels to choose from (0 to this, less one)
     */
    public record RelayRules(int upkeep, int maxTransfer, int lossPercent, boolean crossDimension, int capacity, int channels) {
        public static final RelayRules DEFAULT = new RelayRules(8, 4_000, 10, false, 40_000, 100);
    }

    /** What arrives of {@code sent}. */
    public static int afterLoss(int sent, RelayRules r) {
        return (int) ((long) Math.max(0, sent) * (100 - clamp(r.lossPercent(), 0, 100)) / 100);
    }

    public static int channel(int c, RelayRules r) {
        int n = Math.max(1, r.channels());
        return Math.floorMod(c, n);
    }

    public enum RelayStatus {
        NO_SKY, NO_POWER, NO_PARTNER, LINKED, OFF;

        public String text() {
            return switch (this) {
                case NO_SKY -> "No view of the sky: no uplink";
                case NO_POWER -> "Not enough power for the uplink";
                case NO_PARTNER -> "No relay on the other end";
                case LINKED -> "Linked";
                case OFF -> "Relays are off in this world";
            };
        }
    }

    // =================================================================================================================
    // THE FUSION REACTOR
    // =================================================================================================================

    /** What it burns: deuterium and tritium; hydrogen with Reiryoku (full Reiryoku Containers); or either. */
    public enum FusionFuel { DT, REIRYOKU, EITHER }

    /**
     * @param fuel what it burns
     * @param ignitionEnergy FE it takes to light the plasma (all of it stored first)
     * @param capacity power it holds
     * @param output FE/t it makes while burning
     * @param coilUpkeep what its magnetic coils use a tick from that
     * @param heatupTicks how long lighting it takes
     * @param burnTicksDT how long a deuterium and a tritium canister burn
     * @param burnTicksReiryoku how long a hydrogen canister and a full Reiryoku Container burn
     * @param coolantPerTick the most water it takes a tick to cool down, in mB
     * @param heatPerTick heat the burn adds a tick
     * @param coolingPerMb heat each mB of water takes away
     * @param maxHeat the heat it melts down at
     * @param warnPercent the heat it warns at, in percent of maxHeat
     * @param explosionPower a meltdown's explosion, in tenths
     * @param fire whether a meltdown sets fires
     * @param pushRate the most its Power Ports send a tick
     */
    public record FusionRules(FusionFuel fuel, int ignitionEnergy, int capacity, int output, int coilUpkeep, int heatupTicks, int burnTicksDT, int burnTicksReiryoku,
                              int coolantPerTick, int heatPerTick, int coolingPerMb, int maxHeat, int warnPercent, int explosionPower, boolean fire, int pushRate) {
        public static final FusionRules DEFAULT = new FusionRules(FusionFuel.DT, 10_000_000, 20_000_000, 8_000, 1_000, 600, 12_000, 6_000, 40, 50, 2, 60_000, 80, 120,
                true, 32_000);

        public boolean dt() {
            return fuel != FusionFuel.REIRYOKU;
        }

        public boolean reiryoku() {
            return fuel != FusionFuel.DT;
        }
    }

    /** A reactor block's part. */
    public enum Part { NONE, CASING, GLASS, COIL, CONTROLLER, COOLANT_PORT, POWER_PORT, AIR }

    public interface PartLookup {
        /** The part at x, y, z, relative to the reactor's middle (each -2 to 2). */
        Part at(int x, int y, int z);
    }

    /**
     * A 5x5x5 reactor checked: its edges and corners all casing; its faces casing, glass, ports or the controller (one); at least a
     * coolant and a power port; inside, 26 magnetic coils around an empty middle. The wrong spots, relative to the middle.
     */
    public record FusionShape(List<int[]> wrong, int controllers, int coolantPorts, int powerPorts) {
        public boolean ok() {
            return wrong.isEmpty() && controllers == 1 && coolantPorts > 0 && powerPorts > 0;
        }

        public String problem() {
            if (!wrong.isEmpty()) return wrong.size() + " block" + (wrong.size() == 1 ? " is" : "s are") + " wrong";
            if (controllers != 1) return "One controller per reactor";
            if (coolantPorts == 0) return "It needs a Coolant Port";
            if (powerPorts == 0) return "It needs a Power Port";
            return "Complete";
        }
    }

    public static FusionShape fusionShape(PartLookup l) {
        List<int[]> wrong = new ArrayList<>();
        int controllers = 0, coolant = 0, power = 0;
        for (int x = -2; x <= 2; x++) {
            for (int y = -2; y <= 2; y++) {
                for (int z = -2; z <= 2; z++) {
                    Part p = l.at(x, y, z);
                    int outer = (Math.abs(x) == 2 ? 1 : 0) + (Math.abs(y) == 2 ? 1 : 0) + (Math.abs(z) == 2 ? 1 : 0);
                    boolean ok;
                    if (outer >= 2) ok = p == Part.CASING;                                                      // edges and corners
                    else if (outer == 1) {
                        ok = p == Part.CASING || p == Part.GLASS || p == Part.CONTROLLER || p == Part.COOLANT_PORT || p == Part.POWER_PORT;
                        if (p == Part.CONTROLLER) controllers++;
                        if (p == Part.COOLANT_PORT) coolant++;
                        if (p == Part.POWER_PORT) power++;
                    } else if (x == 0 && y == 0 && z == 0) ok = p == Part.AIR;                                   // the plasma chamber
                    else ok = p == Part.COIL;
                    if (!ok) wrong.add(new int[]{x, y, z});
                }
            }
        }
        return new FusionShape(wrong, controllers, coolant, power);
    }

    public enum Phase { OFF, HEATING, BURNING, SCRAM }

    public enum FusionEvent { NONE, IGNITED, FIZZLED, OUT_OF_FUEL, WARNING, SCRAM, MELTDOWN, COOLED }

    /**
     * A reactor's state.
     * @param phase off, lighting, burning, or scrammed (shut down hot, cooling off)
     * @param heatup ticks of lighting done
     * @param burnLeft ticks the fuel in the chamber still burns
     * @param heat its heat (0 to maxHeat)
     * @param stored its power
     */
    public record FusionState(Phase phase, int heatup, int burnLeft, int heat, int stored) {
        public static final FusionState COLD = new FusionState(Phase.OFF, 0, 0, 0, 0);

        public int heatPercent(FusionRules r) {
            return (int) Math.min(100, (long) heat * 100 / Math.max(1, r.maxHeat()));
        }
    }

    /**
     * A tick of the reactor.
     * @param fuelReady whether a burn's worth of fuel can go into the chamber (it's taken then: tookFuel)
     * @param water mB of water at its coolant ports
     * @param failures gamerule powerFailures: a meltdown explodes (else it scrams)
     */
    public record FusionTick(FusionState state, FusionEvent event, boolean tookFuel, int waterUsed, int made) {}

    public static FusionTick fusionTick(FusionState s, boolean shapeOk, boolean fuelReady, int fuelBurnTicks, int water, boolean failures, int capacity, FusionRules r) {
        int cap = Math.max(1, capacity);
        int stored = clamp(s.stored(), 0, cap), heat = Math.max(0, s.heat());
        switch (s.phase()) {
            case OFF, SCRAM -> {
                int cooled = Math.max(0, heat - 10);
                FusionEvent ev = s.phase() == Phase.SCRAM && cooled == 0 ? FusionEvent.COOLED : FusionEvent.NONE;
                return new FusionTick(new FusionState(cooled == 0 ? Phase.OFF : s.phase(), 0, 0, cooled, stored), ev, false, 0, 0);
            }
            case HEATING -> {
                int per = (int) Math.max(1, (long) r.ignitionEnergy() / Math.max(1, r.heatupTicks()));
                if (!shapeOk || stored < per) return new FusionTick(new FusionState(Phase.OFF, 0, 0, heat, stored), FusionEvent.FIZZLED, false, 0, 0);
                stored -= per;
                int done = s.heatup() + 1;
                if (done < Math.max(1, r.heatupTicks())) return new FusionTick(new FusionState(Phase.HEATING, done, 0, heat, stored), FusionEvent.NONE, false, 0, 0);
                if (!fuelReady) return new FusionTick(new FusionState(Phase.OFF, 0, 0, heat, stored), FusionEvent.FIZZLED, false, 0, 0);
                return new FusionTick(new FusionState(Phase.BURNING, 0, Math.max(1, fuelBurnTicks), heat, stored), FusionEvent.IGNITED, true, 0, 0);
            }
            default -> {
                if (!shapeOk) return new FusionTick(new FusionState(Phase.SCRAM, 0, 0, heat, stored), FusionEvent.SCRAM, false, 0, 0);
                boolean took = false;
                int left = s.burnLeft();
                if (left <= 0) {
                    if (!fuelReady) return new FusionTick(new FusionState(Phase.OFF, 0, 0, heat, stored), FusionEvent.OUT_OF_FUEL, false, 0, 0);
                    left = Math.max(1, fuelBurnTicks);
                    took = true;
                }
                left--;
                int made = Math.max(0, r.output() - Math.max(0, r.coilUpkeep()));
                stored = (int) Math.min(cap, (long) stored + made);
                heat += Math.max(0, r.heatPerTick());
                int per = Math.max(1, r.coolingPerMb());
                int want = (heat + per - 1) / per;
                int used = Math.min(Math.min(Math.max(0, water), Math.max(0, r.coolantPerTick())), want);
                heat = Math.max(0, heat - used * per);
                int warnAt = (int) ((long) r.maxHeat() * clamp(r.warnPercent(), 0, 100) / 100);
                if (heat >= r.maxHeat()) {
                    if (failures) return new FusionTick(new FusionState(Phase.OFF, 0, 0, 0, 0), FusionEvent.MELTDOWN, took, used, made);
                    return new FusionTick(new FusionState(Phase.SCRAM, 0, 0, heat, stored), FusionEvent.SCRAM, took, used, made);
                }
                FusionEvent ev = heat >= warnAt && s.heat() < warnAt ? FusionEvent.WARNING : FusionEvent.NONE;       // it just got that hot
                return new FusionTick(new FusionState(Phase.BURNING, 0, left, heat, stored), ev, took, used, made);
            }
        }
    }

    public enum FusionStatus {
        INCOMPLETE, NO_COOLANT, NO_FUEL, CHARGING, READY, HEATING, BURNING, OVERHEATING, SCRAM;

        public String text() {
            return switch (this) {
                case INCOMPLETE -> "The reactor isn't complete";
                case NO_COOLANT -> "No water at its Coolant Ports";
                case NO_FUEL -> "No fuel";
                case CHARGING -> "Charging for ignition";
                case READY -> "Ready to ignite";
                case HEATING -> "Heating the plasma...";
                case BURNING -> "Burning";
                case OVERHEATING -> "Overheating: more coolant!";
                case SCRAM -> "Scrammed: cooling down";
            };
        }
    }

    public static FusionStatus fusionStatus(boolean shapeOk, Phase phase, boolean water, boolean fuel, int stored, int heat, FusionRules r) {
        if (!shapeOk) return FusionStatus.INCOMPLETE;
        if (phase == Phase.SCRAM) return FusionStatus.SCRAM;
        if (phase == Phase.HEATING) return FusionStatus.HEATING;
        if (phase == Phase.BURNING) return (long) heat * 100 >= (long) r.maxHeat() * clamp(r.warnPercent(), 0, 100) ? FusionStatus.OVERHEATING : FusionStatus.BURNING;
        if (!water) return FusionStatus.NO_COOLANT;
        if (!fuel) return FusionStatus.NO_FUEL;
        return stored >= r.ignitionEnergy() ? FusionStatus.READY : FusionStatus.CHARGING;
    }

    /** What lights it: the shape whole, coolant, fuel, and all the ignition energy stored. */
    public static boolean canIgnite(boolean shapeOk, boolean water, boolean fuel, int stored, Phase phase, FusionRules r) {
        return shapeOk && water && fuel && stored >= r.ignitionEnergy() && phase == Phase.OFF;
    }

    /** A value as a percent of its most (0 to 100). */
    public static int percent(long value, long max) {
        return max <= 0 ? 0 : (int) Math.min(100, Math.max(0, value * 100 / max));
    }
}
