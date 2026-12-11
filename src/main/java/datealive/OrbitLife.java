package datealive;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Living in orbit (docs/32), the rules: plain Java, so they can be tested. Air and vacuum (what keeps you breathing, and in what
 * order: a shuttle, a sealed room, a Territory Shield's dome, a Wizard's own Territory, an Astral Dress), the Atmosphere
 * Generator's room (found by filling the air from the machine out, a leak or a room too big), low gravity, solar flares (when
 * they come, which way, who they reach), and the derelicts in the field (where they are, a satellite's blocks, a wrecked
 * cruiser's place).
 */
public final class OrbitLife {
    private OrbitLife() {}

    // ================================================================================================================ air
    /**
     * Vacuum: whether there is any, air (ticks, as the game's own air bar: 300 is full), how fast it goes and comes back, the
     * damage once it's gone (every second), the basic dress's drain (percent of the open vacuum's), what a dress costs (Reiryoku
     * every few seconds), what a Wizard's Territory gives up holding the air in (tenths of a point of its strength a second, and
     * heat), and how close an ally must be to share it.
     */
    public record LifeRules(boolean vacuum, int maxAir, int drainPerTick, int refillPerTick, float damage, int basicDressPercent,
                            int dressReiryoku, int dressEverySeconds, int territoryPerSecond, int territoryHeat, int territoryShare) {
        public static final LifeRules DEFAULT = new LifeRules(true, 300, 1, 5, 2.0F, 34, 1, 5, 6, 1, 3);
    }

    /** What keeps someone breathing, best first: the free ones before the ones that cost. */
    public enum Source {
        NONE("§cVacuum: no air"), CREATIVE(""), SHUTTLE("§bThe shuttle's cabin holds air"), ROOM("§bA sealed room: air"),
        DOME("§bThe Territory Shield holds the air in"), TERRITORY("§bYour Territory holds the air in"),
        ALLY_TERRITORY("§bAn ally's Territory holds the air in"), DRESS("§dYour Astral Dress keeps the vacuum out"),
        BASIC_DRESS("§dYour basic dress only slows the vacuum");

        public final String text;
        Source(String text) { this.text = text; }

        /** Whether it keeps all the air in (false: none, or only slows it). */
        public boolean sealed() { return this != NONE && this != BASIC_DRESS; }
    }

    /** What someone has around them (dressTier: -1 none, else Progression.Tier's ordinal; torn: it's torn). */
    public record Around(boolean creative, boolean shuttle, boolean room, boolean dome, boolean territory, boolean allyTerritory,
                         int dressTier, boolean torn, boolean reiryoku) {}

    /** What keeps them breathing now (no vacuum in the rules, or not in orbit: CREATIVE, as if they needn't worry). */
    public static Source source(boolean inOrbit, Around a, LifeRules r) {
        if (!inOrbit || !r.vacuum() || a.creative()) return Source.CREATIVE;
        if (a.shuttle()) return Source.SHUTTLE;
        if (a.room()) return Source.ROOM;
        if (a.dome()) return Source.DOME;
        if (a.territory()) return Source.TERRITORY;
        if (a.allyTerritory()) return Source.ALLY_TERRITORY;
        if (a.dressTier() >= 0 && !a.torn() && a.reiryoku()) return a.dressTier() == 0 ? Source.BASIC_DRESS : Source.DRESS;
        return Source.NONE;
    }

    /** Air a tick on. */
    public static int nextAir(int air, Source s, LifeRules r) {
        int max = Math.max(1, r.maxAir());
        if (s.sealed() || s == Source.CREATIVE) return Math.min(max, Math.max(0, air) + Math.max(1, r.refillPerTick()));
        int drain = Math.max(0, r.drainPerTick());
        return Math.max(0, air - drain);
    }

    /** Air a tick on with the basic dress: the drain slowed to its percent (a tick's share kept by the game time). */
    public static int nextAir(int air, Source s, LifeRules r, long gameTime) {
        if (s != Source.BASIC_DRESS) return nextAir(air, s, r);
        int pct = Math.max(0, Math.min(100, r.basicDressPercent()));
        // drain on pct of the ticks, spread evenly
        boolean drains = (gameTime * pct) / 100 != ((gameTime - 1) * pct) / 100;
        return drains ? Math.max(0, air - Math.max(0, r.drainPerTick())) : air;
    }

    /**
     * Air a tick on, with Vacuum Lungs (docs/34): where the air runs down (no air, or a basic dress), it goes at {@code lungsPercent}
     * of its speed, on top of the dress's share.
     */
    public static int nextAir(int air, Source s, LifeRules r, long gameTime, int lungsPercent) {
        if (lungsPercent >= 100 || s.sealed() || s == Source.CREATIVE || (s != Source.NONE && s != Source.BASIC_DRESS)) return nextAir(air, s, r, gameTime);
        int pct = Math.max(0, Math.min(100, lungsPercent)) * (s == Source.BASIC_DRESS ? Math.max(0, Math.min(100, r.basicDressPercent())) : 100) / 100;
        boolean drains = (gameTime * pct) / 100 != ((gameTime - 1) * pct) / 100;
        return drains ? Math.max(0, air - Math.max(0, r.drainPerTick())) : air;
    }

    /** Whether the vacuum hurts now: no air left, once a second. */
    public static boolean hurts(int air, long gameTime) {
        return air <= 0 && gameTime % 20 == 0;
    }

    /** Whether a dress takes its Reiryoku now. */
    public static boolean dressPays(Source s, long gameTime, LifeRules r) {
        return (s == Source.DRESS || s == Source.BASIC_DRESS) && gameTime % (20L * Math.max(1, r.dressEverySeconds())) == 0;
    }

    // ================================================================================================================ the Atmosphere Generator
    /**
     * The Atmosphere Generator: its FE store and intake, the room it fills (the most blocks, and how far from it), FE a tick (a
     * base, and per 100 blocks), what ice gives (a block of ice keeps this many blocks breathable for this many seconds; packed
     * ice nine times as long, blue ice 81), and whether it works outside orbit too (it has no need to).
     */
    public record AtmosphereRules(int capacity, int maxInput, int maxVolume, int radius, int baseFe, int fePer100, int roomPerIce, int secondsPerIce) {
        public static final AtmosphereRules DEFAULT = new AtmosphereRules(200_000, 2_000, 2048, 16, 20, 10, 100, 300);
    }

    @FunctionalInterface
    public interface Open {
        /** Whether air passes through (x, y, z) (relative to the generator): an empty block, or one with no collision. */
        boolean test(int x, int y, int z);
    }

    /** A room: its blocks (relative, packed), whether it's sealed, and where it leaks (the hole the air gets out by, {x, y, z}) or null. */
    public record Room(Set<Long> cells, boolean sealed, int[] leak, boolean tooBig) {
        public int volume() { return cells.size(); }
        public boolean contains(int x, int y, int z) { return cells.contains(pack(x, y, z)); }
    }

    public static long pack(int x, int y, int z) {
        return ((long) (x & 0x1FFFFF) << 42) | ((long) (y & 0x1FFFFF) << 21) | (z & 0x1FFFFF);
    }

    public static int[] unpack(long v) {
        return new int[]{(int) (v << 1 >> 43), (int) (v << 22 >> 43), (int) (v << 43 >> 43)};
    }

    /** The most blocks it looks through for a way out before it calls a room too big. */
    public static final int SEARCH = 32_768;

    /** The room around a generator (at 0, 0, 0): the air from its six sides out. A leak: the air reaches past its radius (the leak:
     * the hole it got out by). */
    public static Room room(Open open, AtmosphereRules r) {
        Map<Long, Long> from = new HashMap<>();             // each block of air: the one it was reached from (0: the generator)
        ArrayDeque<int[]> todo = new ArrayDeque<>();
        for (int[] d : SIDES) if (open.test(d[0], d[1], d[2]) && from.putIfAbsent(pack(d[0], d[1], d[2]), ORIGIN) == null) todo.add(d);
        int rad = Math.max(1, r.radius()), max = Math.max(1, r.maxVolume());
        while (!todo.isEmpty()) {
            int[] c = todo.poll();
            // reaching the edge is a leak even past the most it can fill, so open space says "leak", not "too big"
            if (Math.abs(c[0]) >= rad || Math.abs(c[1]) >= rad || Math.abs(c[2]) >= rad) return new Room(Set.of(), false, hole(open, from, c), false);
            if (from.size() > Math.max(max, SEARCH)) return new Room(Set.of(), false, null, true);   // (it stops looking somewhere)
            long here = pack(c[0], c[1], c[2]);
            for (int[] d : SIDES) {
                int x = c[0] + d[0], y = c[1] + d[1], z = c[2] + d[2];
                if (x == 0 && y == 0 && z == 0) continue;
                if (open.test(x, y, z) && from.putIfAbsent(pack(x, y, z), here) == null) todo.add(new int[]{x, y, z});
            }
        }
        if (from.size() > max) return new Room(Set.of(), false, null, true);
        return new Room(new HashSet<>(from.keySet()), !from.isEmpty(), null, false);
    }

    static final int[][] SIDES = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
    static final long ORIGIN = pack(0, 0, 0);

    /**
     * The hole the air got out by: back along its way from where it reached open space, the first block of it with a block
     * beside it (a gap in a wall has wall all round it; out in space there's nothing). None on its way: where it got out to.
     */
    static int[] hole(Open open, Map<Long, Long> from, int[] out) {
        long at = pack(out[0], out[1], out[2]);
        while (at != ORIGIN) {
            int[] c = unpack(at);
            for (int[] d : SIDES) {
                int x = c[0] + d[0], y = c[1] + d[1], z = c[2] + d[2];
                if (!(x == 0 && y == 0 && z == 0) && !open.test(x, y, z)) return c;
            }
            Long back = from.get(at);
            if (back == null) break;
            at = back;
        }
        return out;
    }

    /** Where a leak is, in words, from the generator: "3 east, 1 up, 12 north of it" (here: "right by it"). */
    public static String leakWords(int x, int y, int z) {
        List<String> w = new ArrayList<>();
        if (x != 0) w.add(Math.abs(x) + (x > 0 ? " east" : " west"));
        if (y != 0) w.add(Math.abs(y) + (y > 0 ? " up" : " down"));
        if (z != 0) w.add(Math.abs(z) + (z > 0 ? " south" : " north"));
        return w.isEmpty() ? "right by it" : String.join(", ", w) + " of it";
    }

    /** FE a tick to keep a room this big breathable. */
    public static int fePerTick(int volume, AtmosphereRules r) {
        return volume <= 0 ? 0 : r.baseFe() + (int) Math.ceil(volume * (double) r.fePer100() / 100.0);
    }

    /** What a block of ice is worth: block-seconds of air (ice 1, packed 9, blue 81 times the rules'). */
    public static long iceWorth(int iceLevel, AtmosphereRules r) {
        long one = (long) Math.max(1, r.roomPerIce()) * Math.max(1, r.secondsPerIce());
        return switch (iceLevel) {
            case 1 -> one;
            case 2 -> one * 9;
            case 3 -> one * 81;
            default -> 0;
        };
    }

    /** How long (seconds) the air it has (block-seconds) keeps a room this big. */
    public static long lasts(long air, int volume) {
        return volume <= 0 ? 0 : air / volume;
    }

    public enum AirStatus {
        NOT_NEEDED("Not needed here: there's air (orbit has none)"), NO_ROOM("No room: open air must touch it"),
        LEAK("Leaking: seal the room"), TOO_BIG("The room is too big for it"), NO_ICE("Add ice (packed or blue lasts longer)"),
        NO_POWER("Not enough power"), SEALED("Sealed: the room has air");

        public final String text;
        AirStatus(String text) { this.text = text; }
    }

    /** Its state: what stops it, or that the room has air. */
    public static AirStatus airStatus(boolean needed, Room room, long air, boolean ice, int energy, AtmosphereRules r) {
        if (!needed) return AirStatus.NOT_NEEDED;
        if (room != null && room.tooBig()) return AirStatus.TOO_BIG;
        if (room == null || (room.cells().isEmpty() && room.leak() == null)) return AirStatus.NO_ROOM;
        if (!room.sealed()) return AirStatus.LEAK;
        if (air < room.volume() && !ice) return AirStatus.NO_ICE;
        if (energy < fePerTick(room.volume(), r)) return AirStatus.NO_POWER;
        return AirStatus.SEALED;
    }

    // ================================================================================================================ low gravity
    /** Low gravity: whether there is, gravity (percent), fall damage (percent), jump strength (percent), knockback (percent), and for projectiles and dropped things (percent of their gravity). */
    public record GravityRules(boolean lowGravity, int gravityPercent, int fallDamagePercent, int jumpPercent, int knockbackPercent, int thingsPercent) {
        public static final GravityRules DEFAULT = new GravityRules(true, 25, 50, 75, 250, 30);
    }

    /** An attribute modifier's amount (multiplying the total): percent 25 → -0.75. */
    public static double modifier(int percent) {
        return Math.max(0, percent) / 100.0 - 1.0;
    }

    /** How high a jump goes (blocks), roughly, with these rules (a normal one: 1.25). */
    public static double jumpHeight(GravityRules g) {
        double v = 0.42 * Math.max(0, g.jumpPercent()) / 100.0, grav = 0.08 * Math.max(1, g.gravityPercent()) / 100.0;
        double y = 0, h = 0;
        for (int i = 0; i < 400 && v > 0; i++) {
            y += v;
            h = Math.max(h, y);
            v = (v - grav) * 0.98;
        }
        return h;
    }

    /** What a thing's gravity is given back each tick (blocks a tick), so it falls at its percent. */
    public static double lift(double gravity, GravityRules g) {
        return gravity * (1.0 - Math.max(0, Math.min(100, g.thingsPercent())) / 100.0);
    }

    // ================================================================================================================ solar flares
    /**
     * Solar flares: whether there are, the gap between them (minutes, from min to max), the warning before one (seconds), how
     * long one lasts (seconds), its damage (every two seconds) to anyone it reaches, how far rock must be to shade you (blocks),
     * the FE it drains from an exposed shuttle a second, a Wizard's heat a second, and solar panels in orbit (percent of their
     * noon, and during a flare).
     */
    public record FlareRules(boolean flares, int minMinutes, int maxMinutes, int warningSeconds, int flareSeconds, float damage, int shadeRange,
                             int shuttleDrain, int heat, int solarPercent, int flareSolarPercent) {
        public static final FlareRules DEFAULT = new FlareRules(true, 20, 40, 60, 30, 3.0F, 48, 10_000, 4, 150, 300);
    }

    public enum Phase { CALM, WARNING, FLARE }

    /** Where in the flares a moment is: the phase, ticks to the next change, which flare, and the way to the sun (unit vector). */
    public record Flare(Phase phase, long ticksLeft, int number, double[] dir) {}

    static long gap(long seed, int k, FlareRules r) {
        int lo = Math.max(1, Math.min(r.minMinutes(), r.maxMinutes())), hi = Math.max(lo, r.maxMinutes());
        return (lo + Orbit.pick(Orbit.hash(seed, k, 7, 31), hi - lo + 1)) * 1200L;
    }

    /** When flare k starts (ticks from the world's start): the gaps before it added up. */
    public static long start(long seed, int k, FlareRules r) {
        long t = 0;
        for (int i = 0; i <= k; i++) t += gap(seed, i, r);
        return t;
    }

    /** The way to the sun for flare k: any way round, 15 to 60 degrees up. */
    public static double[] direction(long seed, int k) {
        double yaw = Math.toRadians(Orbit.pick(Orbit.hash(seed, k, 11, 3), 360)), pitch = Math.toRadians(15 + Orbit.pick(Orbit.hash(seed, k, 13, 5), 46));
        return new double[]{Math.cos(yaw) * Math.cos(pitch), Math.sin(pitch), Math.sin(yaw) * Math.cos(pitch)};
    }

    /** Where the flares stand at a moment. */
    public static Flare flare(long seed, long gameTime, FlareRules r) {
        if (!r.flares()) return new Flare(Phase.CALM, Long.MAX_VALUE, -1, null);
        long warn = Math.max(0, r.warningSeconds()) * 20L, len = Math.max(1, r.flareSeconds()) * 20L;
        long s = 0;
        for (int k = 0; k < 1_000_000; k++) {
            s += gap(seed, k, r);
            if (gameTime < s - warn) return new Flare(Phase.CALM, s - warn - gameTime, k, direction(seed, k));
            if (gameTime < s) return new Flare(Phase.WARNING, s - gameTime, k, direction(seed, k));
            if (gameTime < s + len) return new Flare(Phase.FLARE, s + len - gameTime, k, direction(seed, k));
        }
        return new Flare(Phase.CALM, Long.MAX_VALUE, -1, null);
    }

    @FunctionalInterface
    public interface Solid {
        boolean test(int x, int y, int z);
    }

    /** Whether someone at (x, y, z) has the sun on them: nothing solid along the way to it, as far as the shade range. */
    public static boolean exposed(Solid solid, double x, double y, double z, double[] dir, int range) {
        if (dir == null) return false;
        int bx = (int) Math.floor(x), by = (int) Math.floor(y), bz = (int) Math.floor(z);
        for (double t = 0.5; t <= range; t += 0.5) {
            int cx = (int) Math.floor(x + dir[0] * t), cy = (int) Math.floor(y + dir[1] * t), cz = (int) Math.floor(z + dir[2] * t);
            if (cx == bx && cy == by && cz == bz) continue;
            if (solid.test(cx, cy, cz)) return false;
        }
        return true;
    }

    /** The boss bar's words: the countdown, or the flare. */
    public static String bar(Flare f) {
        long s = (f.ticksLeft() + 19) / 20;
        String clock = s / 60 + ":" + String.format(Locale.ROOT, "%02d", s % 60);
        return switch (f.phase()) {
            case WARNING -> "☀ Solar flare in " + clock + ": get behind rock or indoors";
            case FLARE -> "☀ SOLAR FLARE: stay in cover (" + clock + ")";
            default -> "";
        };
    }

    /** A solar panel in orbit: its noon output times the rules' percent (a flare's percent while one burns). */
    public static int orbitSolar(int peak, boolean flaring, FlareRules r) {
        return Math.max(0, peak) * Math.max(0, flaring ? r.flareSolarPercent() : r.solarPercent()) / 100;
    }

    // ================================================================================================================ derelicts
    /** Derelicts: whether new chunks get them, how many of the field's empty cells have one (per thousand), and how many of those are wrecked cruisers (percent). */
    public record DerelictRules(boolean generate, int perMille, int cruiserPercent) {
        public static final DerelictRules DEFAULT = new DerelictRules(true, 25, 35);
    }

    public enum DerelictKind { SATELLITE, CRUISER }

    /** A derelict: where it is (its middle), which kind, its seed, and its turn (quarters). */
    public record Derelict(int x, int y, int z, DerelictKind kind, long seed, int quarters) {}

    /** The derelict in cell (gx, gy, gz), or null: only in a cell with no asteroid. */
    public static Derelict derelict(long seed, int gx, int gy, int gz, Orbit.FieldRules f, Orbit.OreRules o, DerelictRules d) {
        if (!d.generate() || d.perMille() <= 0 || Orbit.asteroid(seed, gx, gy, gz, f, o) != null) return null;
        int cell = Math.max(8, f.cell());
        int y0 = gy * cell, y1 = y0 + cell - 1;
        if (y0 < f.minY() || y1 > f.maxY() || cell < 32) return null;
        long h = Orbit.hash(seed ^ 0x0DE7E11C7L, gx, gy, gz);
        if (Orbit.pick(h, 1000) >= d.perMille()) return null;
        DerelictKind kind = Orbit.pick(Orbit.mix(h + 1), 100) < d.cruiserPercent() ? DerelictKind.CRUISER : DerelictKind.SATELLITE;
        int c = cell / 2;
        return new Derelict(gx * cell + c, y0 + c, gz * cell + c, kind, Orbit.mix(h + 2), Orbit.pick(Orbit.mix(h + 3), 4));
    }

    /** Every derelict that can reach into x0..x1, z0..z1 (a chunk), all the field's height. */
    public static List<Derelict> near(long seed, int x0, int x1, int z0, int z1, Orbit.FieldRules f, Orbit.OreRules o, DerelictRules d) {
        List<Derelict> out = new ArrayList<>();
        int cell = Math.max(8, f.cell()), pad = ShipLayout.REACH + 2;
        for (int gx = Orbit.cellOf(x0 - pad, cell); gx <= Orbit.cellOf(x1 + pad, cell); gx++)
            for (int gz = Orbit.cellOf(z0 - pad, cell); gz <= Orbit.cellOf(z1 + pad, cell); gz++)
                for (int gy = Orbit.cellOf(f.minY(), cell); gy <= Orbit.cellOf(f.maxY(), cell); gy++) {
                    Derelict de = derelict(seed, gx, gy, gz, f, o, d);
                    if (de != null) out.add(de);
                }
        return out;
    }

    /** A satellite's parts. */
    public enum Part { HULL, HULL_DARK, LIGHT, PANEL, STRUT, CORE, CRATE, ANTENNA }

    public record Voxel(int x, int y, int z, Part part) {}

    /**
     * A derelict DEM satellite, around its middle: a 5×5×5 bus of hull with its core inside and a crate on top, two long wings
     * of solar panels on struts (some broken away), and an antenna. Along x before its turn.
     */
    public static List<Voxel> satellite(long seed) {
        java.util.Random rnd = new java.util.Random(seed);
        List<Voxel> out = new ArrayList<>();
        for (int x = -2; x <= 2; x++) for (int y = -2; y <= 2; y++) for (int z = -2; z <= 2; z++) {
            boolean shell = Math.abs(x) == 2 || Math.abs(y) == 2 || Math.abs(z) == 2;
            if (!shell) continue;
            boolean edge = (Math.abs(x) == 2 ? 1 : 0) + (Math.abs(y) == 2 ? 1 : 0) + (Math.abs(z) == 2 ? 1 : 0) >= 2;
            Part p = edge ? Part.HULL_DARK : (y == 0 && Math.abs(z) == 2 && x == 0) ? Part.LIGHT : Part.HULL;
            if (!edge && rnd.nextInt(9) == 0) continue;                 // a hole or two: meteor hits
            out.add(new Voxel(x, y, z, p));
        }
        out.add(new Voxel(0, 0, 0, Part.CORE));
        out.add(new Voxel(0, 3, 0, Part.CRATE));
        for (int y = 3; y <= 6; y++) out.add(new Voxel(0, y, 1, Part.ANTENNA));
        for (int side = -1; side <= 1; side += 2) {
            for (int x = 3; x <= 4; x++) out.add(new Voxel(side * x, 0, 0, Part.STRUT));
            int len = 6 + rnd.nextInt(4), broken = rnd.nextInt(3) == 0 ? 3 + rnd.nextInt(len - 3) : len;
            for (int x = 5; x < 5 + Math.min(len, broken); x++)
                for (int z = -1; z <= 1; z++) if (rnd.nextInt(10) != 0) out.add(new Voxel(side * x, 0, z, Part.PANEL));
        }
        return out;
    }

    /** (x, z) turned a number of quarters about the middle. */
    public static int[] turn(int x, int z, int quarters) {
        return switch (Math.floorMod(quarters, 4)) {
            case 1 -> new int[]{-z, x};
            case 2 -> new int[]{-x, -z};
            case 3 -> new int[]{z, -x};
            default -> new int[]{x, z};
        };
    }

    /** A wrecked cruiser's length (blocks) from its seed, within the ships' rules. */
    public static int cruiserLength(long seed, int minLength, int maxLength) {
        int lo = Math.min(25, Math.max(11, Math.min(minLength, maxLength))), hi = Math.min(25, Math.max(lo, Math.max(minLength, maxLength)));
        return lo + Orbit.pick(Orbit.mix(seed + 5), hi - lo + 1);
    }
}
