package datealive;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Orbit (docs/31), part 1: the asteroid field above the world, its ores, and getting there. Plain Java, no Minecraft: where the
 * asteroids are and what each block of one is, the shuttles (their designs, parts, fuel and battery, how they fly), crossing
 * into orbit and back, the Orbital Launch Pad's shape and its console, and the Reiryoku Condenser.
 *
 * <p>The field is cut into cubic cells; a cell may hold one asteroid, wholly inside it, so a chunk only has to ask the cells it
 * touches. Everything about an asteroid comes from the world's seed and its cell, so the same world always has the same field.
 */
public final class Orbit {
    private Orbit() {}

    // ================================================================================================================ the field
    public enum Kind {
        ROCKY("Rocky"), ICY("Icy"), METALLIC("Dense metallic"), CRYSTALLINE("Crystalline");
        public final String title;
        Kind(String title) { this.title = title; }
    }

    /** What a block of an asteroid is. */
    public enum Mat { AIR, ROCK, DENSE, PACKED_ICE, BLUE_ICE, REALIZITE, IRON, COPPER, CLUSTER }

    /**
     * The field: cell size, the share of cells with an asteroid (percent), asteroid radii, the heights it spans, how rough
     * their surfaces are (percent), and how often each kind comes (weights).
     */
    public record FieldRules(int cell, int densityPercent, int minRadius, int maxRadius, int minY, int maxY, int roughnessPercent,
                             int rockyWeight, int icyWeight, int metallicWeight, int crystallineWeight) {
        public static final FieldRules DEFAULT = new FieldRules(40, 35, 4, 14, 24, 240, 25, 50, 20, 20, 10);
    }

    /**
     * What's in them: a metallic asteroid's core (percent of its radius) and how much of it is Exospheric Realizite, iron and
     * copper in rocky (and metallic) ones, how thickly Zero-G Monocrystal lines a crystalline one's hollow, and how rarely an
     * asteroid has a Spacequake Fissure on it (per thousand).
     */
    public record OreRules(int corePercent, int realizitePercent, int ironPercent, int copperPercent, int clusterPercent, int fissurePerMille) {
        public static final OreRules DEFAULT = new OreRules(45, 30, 3, 4, 30, 15);
    }

    /** One asteroid: its centre, radii, kind, seed, and whether it carries a fissure. */
    public record Asteroid(int x, int y, int z, int rx, int ry, int rz, Kind kind, long seed, boolean fissure) {}

    static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    static long hash(long seed, long a, long b, long c) {
        return mix(seed ^ mix(a * 0x9E3779B97F4A7C15L ^ mix(b * 0xC2B2AE3D27D4EB4FL ^ mix(c * 0x165667B19E3779F9L))));
    }

    /** A number from 0 to n-1 from a hash. */
    static int pick(long h, int n) {
        return n <= 0 ? 0 : (int) Math.floorMod(h, (long) n);
    }

    /** The cell a coordinate is in. */
    public static int cellOf(int v, int cell) {
        return Math.floorDiv(v, cell);
    }

    /** The asteroid in cell (gx, gy, gz), or null: its centre and radii inside its cell (its rough surface may reach a few blocks past), between minY and maxY. */
    public static Asteroid asteroid(long seed, int gx, int gy, int gz, FieldRules f, OreRules o) {
        int cell = Math.max(8, f.cell());
        int y0 = gy * cell, y1 = y0 + cell - 1;
        if (y0 < f.minY() || y1 > f.maxY()) return null;
        long h = hash(seed, gx, gy, gz);
        if (pick(h, 100) >= f.densityPercent()) return null;
        int maxR = Math.max(2, Math.min(f.maxRadius(), cell / 2 - 3)), minR = Math.max(2, Math.min(f.minRadius(), maxR));
        long h2 = mix(h + 1);
        int r = minR + pick(h2, maxR - minR + 1);
        int rx = Math.max(2, r * (70 + pick(mix(h + 2), 61)) / 100), ry = Math.max(2, r * (70 + pick(mix(h + 3), 61)) / 100),
                rz = Math.max(2, r * (70 + pick(mix(h + 4), 61)) / 100);
        rx = Math.min(rx, cell / 2 - 3); ry = Math.min(ry, cell / 2 - 3); rz = Math.min(rz, cell / 2 - 3);
        int x = gx * cell + rx + 2 + pick(mix(h + 5), Math.max(1, cell - 2 * rx - 4));
        int y = y0 + ry + 2 + pick(mix(h + 6), Math.max(1, cell - 2 * ry - 4));
        int z = gz * cell + rz + 2 + pick(mix(h + 7), Math.max(1, cell - 2 * rz - 4));
        Kind kind = kind(pick(mix(h + 8), Math.max(1, f.rockyWeight() + f.icyWeight() + f.metallicWeight() + f.crystallineWeight())), f);
        boolean fissure = (kind == Kind.ROCKY || kind == Kind.METALLIC) && pick(mix(h + 9), 1000) < o.fissurePerMille();
        return new Asteroid(x, y, z, rx, ry, rz, kind, mix(h + 10), fissure);
    }

    static Kind kind(int roll, FieldRules f) {
        if ((roll -= f.rockyWeight()) < 0) return Kind.ROCKY;
        if ((roll -= f.icyWeight()) < 0) return Kind.ICY;
        if ((roll -= f.metallicWeight()) < 0) return Kind.METALLIC;
        return f.crystallineWeight() > 0 ? Kind.CRYSTALLINE : Kind.ROCKY;
    }

    /** How far past its radii an asteroid's rough surface can reach, in blocks. */
    public static int reach(FieldRules f) {
        return (int) Math.ceil(Math.max(2, f.maxRadius()) * Math.max(0, f.roughnessPercent()) / 100.0) + 1;
    }

    /** Every asteroid that can reach into x0..x1, z0..z1 (a chunk), all the field's height. */
    public static List<Asteroid> near(long seed, int x0, int x1, int z0, int z1, FieldRules f, OreRules o) {
        List<Asteroid> out = new ArrayList<>();
        int cell = Math.max(8, f.cell()), pad = reach(f);
        for (int gx = cellOf(x0 - pad, cell); gx <= cellOf(x1 + pad, cell); gx++) {
            for (int gz = cellOf(z0 - pad, cell); gz <= cellOf(z1 + pad, cell); gz++) {
                for (int gy = cellOf(f.minY(), cell); gy <= cellOf(f.maxY(), cell); gy++) {
                    Asteroid a = asteroid(seed, gx, gy, gz, f, o);
                    if (a != null) out.add(a);
                }
            }
        }
        return out;
    }

    /** Smooth value noise in -1..1 (a 4-block lattice). */
    public static double noise(long seed, double x, double y, double z) {
        double s = 4.0;
        x /= s; y /= s; z /= s;
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y), iz = (int) Math.floor(z);
        double fx = smooth(x - ix), fy = smooth(y - iy), fz = smooth(z - iz);
        double v = 0;
        for (int dx = 0; dx <= 1; dx++) for (int dy = 0; dy <= 1; dy++) for (int dz = 0; dz <= 1; dz++) {
            double w = (dx == 1 ? fx : 1 - fx) * (dy == 1 ? fy : 1 - fy) * (dz == 1 ? fz : 1 - fz);
            v += w * (pick(hash(seed, ix + dx, iy + dy, iz + dz), 2001) / 1000.0 - 1.0);
        }
        return v;
    }

    static double smooth(double t) { return t * t * (3 - 2 * t); }

    /** How deep in it (x, y, z) is: 0 at the centre, 1 at its (rough) surface; 1 or more: outside. */
    public static double depth(Asteroid a, int x, int y, int z, FieldRules f) {
        double dx = (x - a.x()) / (double) a.rx(), dy = (y - a.y()) / (double) a.ry(), dz = (z - a.z()) / (double) a.rz();
        double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        return d - noise(a.seed(), x, y, z) * f.roughnessPercent() / 100.0 * Math.min(1.0, d);
    }

    /** What block (x, y, z) of this asteroid is. */
    public static Mat at(Asteroid a, int x, int y, int z, FieldRules f, OreRules o) {
        double d = depth(a, x, y, z, f);
        if (d >= 1.0) return Mat.AIR;
        int roll = pick(hash(a.seed(), x, y, z), 100);
        return switch (a.kind()) {
            case ROCKY -> roll < o.ironPercent() ? Mat.IRON : roll < o.ironPercent() + o.copperPercent() ? Mat.COPPER : Mat.ROCK;
            case ICY -> d > 0.6 ? Mat.PACKED_ICE : Mat.BLUE_ICE;
            case METALLIC -> d < o.corePercent() / 100.0 ? (roll < o.realizitePercent() ? Mat.REALIZITE : Mat.DENSE)
                    : roll < o.ironPercent() ? Mat.IRON : Mat.DENSE;
            case CRYSTALLINE -> d >= HOLLOW ? Mat.ROCK : roll < o.clusterPercent() && onShell(a, x, y, z, f) ? Mat.CLUSTER : Mat.AIR;
        };
    }

    /** Whether a spot in a crystalline asteroid's hollow is right against its shell (the rock behind it, as a cluster grows). */
    static boolean onShell(Asteroid a, int x, int y, int z, FieldRules f) {
        int[] d = clusterFacing(a, x, y, z);
        double behind = depth(a, x - d[0], y - d[1], z - d[2], f);
        return behind >= HOLLOW && behind < 1.0;
    }

    /** How much of a crystalline asteroid is hollow (of its radius). */
    public static final double HOLLOW = 0.6;

    /** Which way a Monocrystal cluster at (x, y, z) grows: toward the hollow's centre, along its strongest axis. {dx, dy, dz} */
    public static int[] clusterFacing(Asteroid a, int x, int y, int z) {
        int dx = a.x() - x, dy = a.y() - y, dz = a.z() - z;
        int ax = Math.abs(dx), ay = Math.abs(dy), az = Math.abs(dz);
        if (ay >= ax && ay >= az) return new int[]{0, dy >= 0 ? 1 : -1, 0};
        if (ax >= az) return new int[]{dx >= 0 ? 1 : -1, 0, 0};
        return new int[]{0, 0, dz >= 0 ? 1 : -1};
    }

    /** Where its fissure sits: on top of its centre column (the first block above its highest solid one), or null. */
    public static int[] fissureAt(Asteroid a, FieldRules f, OreRules o) {
        if (!a.fissure()) return null;
        for (int y = a.y() + a.ry() + 3; y >= a.y() - a.ry(); y--) {
            if (at(a, a.x(), y, a.z(), f, o) != Mat.AIR) return new int[]{a.x(), y + 1, a.z()};
        }
        return null;
    }

    // ================================================================================================================ getting there
    /**
     * Crossing: the height a shuttle crosses into orbit at, where it comes out in orbit, how low in orbit it falls back to the
     * world, where it comes out above the world, whether anyone falling out of the field falls to Earth (else the void), and
     * the x/z scale between them (percent; 100: right above where you left).
     */
    public record TravelRules(int launchAltitude, int arrivalY, int reentryY, int returnY, boolean fallToEarth, int scalePercent) {
        public static final TravelRules DEFAULT = new TravelRules(400, 260, 8, 340, true, 100);
    }

    public enum Cross { NONE, TO_ORBIT, TO_EARTH }

    /** Whether something at height y crosses (into orbit from the overworld, back to Earth from orbit). */
    public static Cross crossing(boolean overworld, boolean orbit, double y, TravelRules t) {
        if (overworld && y >= t.launchAltitude()) return Cross.TO_ORBIT;
        if (orbit && y < t.reentryY()) return Cross.TO_EARTH;
        return Cross.NONE;
    }

    /** Where x or z comes out on the other side (up into orbit: times the scale; down: divided by it). */
    public static double across(double v, boolean up, TravelRules t) {
        double s = Math.max(1, t.scalePercent()) / 100.0;
        return up ? v * s : v / s;
    }

    // ================================================================================================================ shuttles
    public enum Design {
        POD("Ratatoskr Pod", 1, 1), CRUISER("DEM Drop-Cruiser", 3, 3);
        public final String title;
        public final int seats, cargoRows;
        Design(String title, int seats, int cargoRows) {
            this.title = title;
            this.seats = seats;
            this.cargoRows = cargoRows;
        }
        public String id() { return name().toLowerCase(Locale.ROOT); }
        public static Design of(int i) { return i >= 0 && i < values().length ? values()[i] : POD; }
    }

    /**
     * A design: the parts it's built from (hull plating, Flight Thrusters III, heat shield tiles; and always one energy core),
     * its hull, its battery (FE), how many Condensed Reiryoku Cells it carries and how many breaking orbit burns, its top speed
     * and how quickly it gets there (percent of a block a tick), and FE a tick while flown and at full thrust.
     */
    public record DesignRules(int hull, int thrusters, int shields, int hullHp, int battery, int cellCapacity, int orbitCells, int speedPercent,
                              int accelPercent, int idleFe, int thrustFe) {
        public static final DesignRules POD = new DesignRules(8, 2, 2, 60, 200_000, 2, 1, 120, 8, 10, 60);
        public static final DesignRules CRUISER = new DesignRules(20, 4, 4, 140, 500_000, 4, 2, 85, 5, 20, 140);
    }

    public static DesignRules rules(Design d, DesignRules pod, DesignRules cruiser) {
        return d == Design.CRUISER ? cruiser : pod;
    }

    /** What a pad's console holds for a design. */
    public record Parts(int hull, int thrusters, int core, int shields) {}

    /** What's still missing to build it, in words, or null when it can be built. */
    public static String missing(Parts have, DesignRules r) {
        List<String> out = new ArrayList<>();
        if (have.hull() < r.hull()) out.add((r.hull() - have.hull()) + " plating");
        if (have.thrusters() < r.thrusters()) out.add((r.thrusters() - have.thrusters()) + (r.thrusters() - have.thrusters() == 1 ? " thruster" : " thrusters"));
        if (have.core() < 1) out.add("a core");
        if (have.shields() < r.shields()) out.add((r.shields() - have.shields()) + (r.shields() - have.shields() == 1 ? " shield tile" : " shield tiles"));
        return out.isEmpty() ? null : String.join(", ", out);
    }

    /** How it flies: its velocity a tick on, from the pilot's input (forward and sideways -1..1, up 1 / down -1), facing yaw. */
    public record Vel(double x, double y, double z) {
        public double length() { return Math.sqrt(x * x + y * y + z * z); }
    }

    /** Unpowered, it sinks this fast at most (blocks a tick), and drifts to a stop. */
    public static final double SINK = 0.25;

    public static Vel fly(Vel v, double forward, double strafe, int vertical, float yawDeg, boolean powered, DesignRules r) {
        if (!powered) {
            double y = Math.max(-SINK, v.y() * 0.98 - 0.02);
            return new Vel(v.x() * 0.9, y, v.z() * 0.9);
        }
        double max = r.speedPercent() / 100.0, a = Math.max(1, r.accelPercent()) / 100.0;
        double f = clamp(forward), s = clamp(strafe);
        double len = Math.sqrt(f * f + s * s);
        if (len > 1) { f /= len; s /= len; }
        double yaw = Math.toRadians(yawDeg), sin = Math.sin(yaw), cos = Math.cos(yaw);
        double tx = (-sin * f + cos * s) * max, tz = (cos * f + sin * s) * max, ty = Math.signum(vertical) * max * 0.6;
        return new Vel(v.x() + (tx - v.x()) * a, v.y() + (ty - v.y()) * a, v.z() + (tz - v.z()) * a);
    }

    static double clamp(double v) { return Math.max(-1, Math.min(1, v)); }

    /** FE a tick it burns flying at this speed (idle, plus thrust by how near its top speed it is). */
    public static int fePerTick(double speed, DesignRules r) {
        double max = Math.max(0.01, r.speedPercent() / 100.0);
        return r.idleFe() + (int) Math.round(r.thrustFe() * Math.min(1.0, speed / max));
    }

    // ================================================================================================================ the launch pad
    /** The pad's size: a square this wide beside its console. */
    public static final int PAD = 5;

    @FunctionalInterface
    public interface At {
        boolean test(int x, int z);
    }

    /**
     * Which side of the console its pad is on: {dx, dz} toward it (the 5×5 square starts right beside the console, centred on
     * its row), or null when no side has a whole pad. {@code pad}: whether (x, z) from the console is pad plating.
     */
    public static int[] padSide(At pad) {
        int[][] sides = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
        for (int[] d : sides) {
            boolean whole = true;
            for (int along = 1; along <= PAD && whole; along++) {
                for (int across = -PAD / 2; across <= PAD / 2 && whole; across++) {
                    int x = d[0] * along + (d[1] != 0 ? across : 0), z = d[1] * along + (d[0] != 0 ? across : 0);
                    if (!pad.test(x, z)) whole = false;
                }
            }
            if (whole) return d;
        }
        return null;
    }

    /** The pad's centre, from the console: {dx, dz}. */
    public static int[] padCentre(int[] side) {
        return new int[]{side[0] * (PAD / 2 + 1), side[1] * (PAD / 2 + 1)};
    }

    /**
     * The console: its FE store and intake, what building a shuttle costs, how fast it charges a docked one, and whether anyone
     * may board a shuttle (false: only its owner).
     */
    public record PadRules(int capacity, int maxInput, int assembleFe, int chargePerTick, boolean anyoneBoards) {
        public static final PadRules DEFAULT = new PadRules(2_000_000, 20_000, 200_000, 5_000, true);
    }

    /** The console's window: its slots, buttons and lines. */
    public static final class Console {
        private Console() {}

        public static final int HULL = 0, THRUSTER_0 = 1, CORE = 5, SHIELDS = 6, CELLS = 7, EMPTIES = 8, SLOTS = 9;
        public static final int DESIGN = 0, BUILD = 1;
        /** Slots: {x, y} for each, in order. */
        public static final int[][] AT = {{8, 18}, {32, 18}, {50, 18}, {68, 18}, {86, 18}, {110, 18}, {128, 18}, {8, 40}, {26, 40}};
        public static final int DESIGN_X = 48, DESIGN_Y = 41, DESIGN_W = 86, BUILD_X = 136, BUILD_Y = 41, BUILD_W = 32, BUTTON_H = 14;

        public enum Status {
            NO_PAD("Build a 5x5 Launch Pad beside it"),
            BLOCKED("Something is on the pad"),
            NEEDS("Needs parts (see above)"),
            READY("Ready: press Build"),
            NO_POWER("Not enough power"),
            DOCKED("Docked: charging and fuelling"),
            FULL("Docked: fuelled and charged");

            public final String text;
            Status(String text) { this.text = text; }
        }

        /** Where its lines start, and how many at most (under the power bar, above the status). */
        public static final int LINES_Y = 78, LINE_H = 12, MAX_LINES = 3, LINE_W = 160;

        /** Its lines under the power bar: the design, and what it still needs (wrapped) or the docked shuttle's state. */
        public static List<String> lines(Design d, String missing, boolean docked, int batteryPercent, int cells, int cellCap) {
            List<String> out = new ArrayList<>();
            out.add(d.title + " (" + d.seats + (d.seats == 1 ? " seat)" : " seats)"));
            if (docked) out.add("Docked: battery " + batteryPercent + "%, cells " + cells + "/" + cellCap);
            else if (missing == null) out.add("All its parts are here");
            else out.addAll(wrapParts("Needs " + missing, LINE_W));
            return out.size() > MAX_LINES ? new ArrayList<>(out.subList(0, MAX_LINES)) : out;
        }

        public static String slotHint(int slot) {
            return switch (slot) {
                case HULL -> "Shuttle Hull Plating";
                case CORE -> "A Shuttle Energy Core";
                case SHIELDS -> "Heat Shield Tiles";
                case CELLS -> "Condensed Reiryoku Cells (fuel)";
                case EMPTIES -> "Spent cells come out here";
                default -> slot >= THRUSTER_0 && slot < THRUSTER_0 + 4 ? "Flight Thrusters III" : null;
            };
        }
    }

    // ================================================================================================================ the Reiryoku Condenser
    /** The condenser: its FE store and intake, Reiryoku in a cell, FE a cell costs, and seconds a cell takes. */
    public record CondenserRules(int capacity, int maxInput, int reiryokuPerCell, int fePerCell, int seconds) {
        public static final CondenserRules DEFAULT = new CondenserRules(200_000, 2_000, 2_000, 40_000, 10);
    }

    public static final class Condenser {
        private Condenser() {}

        public static final int CONTAINERS = 0, EMPTY_CELLS = 1, OUT = 2, EMPTIED = 3, SLOTS = 4;
        public static final int[][] AT = {{8, 20}, {8, 42}, {152, 20}, {152, 42}};

        public enum Status {
            IDLE("Add full Reiryoku Containers and empty cells"),
            NO_CELL("Add an empty Reiryoku Cell"),
            NO_REIRYOKU("Add full Reiryoku Containers"),
            NO_POWER("Not enough power"),
            FULL("Take the cells out"),
            WORKING("Condensing");

            public final String text;
            Status(String text) { this.text = text; }
        }

        /** How much Reiryoku it holds at most: two cells' worth. */
        public static int buffer(CondenserRules r) {
            return Math.max(1, r.reiryokuPerCell()) * 2;
        }

        /** FE a tick while it works. */
        public static int fePerTick(CondenserRules r) {
            return (int) Math.ceil(r.fePerCell() / (double) Math.max(1, r.seconds() * 20));
        }

        /** Its state: what stops it, or that it can work. */
        public static Status status(int reiryoku, boolean cell, boolean room, int energy, CondenserRules r) {
            if (!room) return Status.FULL;
            if (reiryoku < r.reiryokuPerCell() && !cell) return Status.IDLE;
            if (reiryoku < r.reiryokuPerCell()) return Status.NO_REIRYOKU;
            if (!cell) return Status.NO_CELL;
            if (energy < fePerTick(r)) return Status.NO_POWER;
            return Status.WORKING;
        }
    }

    /** Words for a shuttle's state, for its pilot (above the hotbar). */
    public static String gauge(int batteryPercent, int cells, int cellCap, int altitude, boolean overworld, TravelRules t) {
        return "Battery " + batteryPercent + "% · Cells " + cells + "/" + cellCap + " · Alt " + altitude + (overworld ? " (orbit at " + t.launchAltitude() + ")" : "");
    }

    /** How wide text is in Minecraft's font, in pixels (the plain font's widths). */
    public static int width(String s) {
        int w = 0;
        for (char ch : s.replaceAll("§.", "").toCharArray()) {
            if ("i!.,:;|'".indexOf(ch) >= 0) w += 2;
            else if ("l`".indexOf(ch) >= 0) w += 3;
            else if ("tI []()\"*".indexOf(ch) >= 0) w += 4;
            else if ("fk<>{}".indexOf(ch) >= 0) w += 5;
            else if ("@~".indexOf(ch) >= 0) w += 7;
            else w += 6;
        }
        return w;
    }

    /** Text broken into lines no wider than max (a word wider than that gets a line of its own). */
    public static List<String> wrap(String text, int max) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String next = line.length() == 0 ? word : line + " " + word;
            if (line.length() > 0 && width(next) > max) {
                out.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(next);
            }
        }
        if (line.length() > 0) out.add(line.toString());
        return out;
    }

    /** A list ("a, b, c") broken into lines no wider than max, between its parts (a part wider than that: by words). */
    public static List<String> wrapParts(String list, int max) {
        List<String> out = new ArrayList<>();
        String line = "";
        String[] parts = list.split(", ");
        for (int i = 0; i < parts.length; i++) {
            String part = parts[i] + (i < parts.length - 1 ? "," : "");
            String next = line.isEmpty() ? part : line + " " + part;
            if (!line.isEmpty() && width(next) > max) {
                out.add(line);
                line = part;
            } else {
                line = next;
            }
        }
        if (!line.isEmpty()) out.add(line);
        List<String> fit = new ArrayList<>();
        for (String l : out) fit.addAll(width(l) > max ? wrap(l, max) : List.of(l));
        return fit;
    }

    public static int percent(long a, long b) {
        return b <= 0 ? 0 : (int) Math.max(0, Math.min(100, a * 100 / b));
    }
}
