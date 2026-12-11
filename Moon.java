package datealive;

import java.util.ArrayList;
import java.util.List;

/**
 * The Moon (docs/36), as plain numbers: getting there and back (the Adeptus Lunar Booster, Ratatoskr Beacons), its low gravity,
 * its land (pale regolith over rock, dark maria, impact craters; no ores, no metals), the crashed DEM ships on it, and DEM's
 * Hidden Lunar Ark: one huge base in one giant crater, the only one on the Moon. No Minecraft here: LunarSurfaceGenerator and
 * MoonService put it into the world.
 */
public final class Moon {
    private Moon() {}

    // ================================================================================================================ getting there
    /**
     * Travel: the height a shuttle in orbit leaves for the Moon at, the height it comes out at on the Moon, the height on the Moon
     * it leaves for orbit at, the height it comes out at in orbit, the x/z scale from orbit to the Moon (percent), how far from
     * the Moon's middle a landing may be, and whether the booster is used up on the way.
     */
    public record TravelRules(int leaveOrbitY, int arrivalY, int returnY, int orbitArrivalY, int scalePercent, int maxLanding, boolean boosterUsedUp) {
        public static final TravelRules DEFAULT = new TravelRules(300, 180, 300, 240, 25, 4000, true);
    }

    public enum Cross { NONE, TO_MOON, TO_ORBIT }

    /** Whether a shuttle at height y crosses (from orbit to the Moon, or back). */
    public static Cross crossing(boolean orbit, boolean moon, double y, TravelRules t) {
        if (orbit && y >= t.leaveOrbitY()) return Cross.TO_MOON;
        if (moon && y >= t.returnY()) return Cross.TO_ORBIT;
        return Cross.NONE;
    }

    /** Why a shuttle can't go to the Moon (null: it can): the gamerule, then a beacon there or a booster on board. */
    public static String tripRefusal(boolean travelOn, boolean beacon, boolean booster) {
        if (!travelOn) return "Travel to the Moon is off in this world";
        if (!beacon && !booster) return "The Moon is out of reach: install an Adeptus Lunar Booster, or place a Ratatoskr Beacon there first";
        return null;
    }

    /** Whether this trip uses the booster up: only when there's no beacon to fly to, and the settings say it's used up. */
    public static boolean burnsBooster(boolean beacon, boolean booster, TravelRules t) {
        return !beacon && booster && t.boosterUsedUp();
    }

    /** Where a shuttle leaving orbit at (x, z) lands on the Moon (no beacon): scaled, kept within maxLanding of the middle. */
    public static double landing(double v, TravelRules t) {
        double s = Math.max(1, t.scalePercent()) / 100.0, m = Math.max(0, t.maxLanding());
        return Math.max(-m, Math.min(m, v * s));
    }

    /** Where a shuttle leaving the Moon at x or z comes out in orbit. */
    public static double toOrbit(double v, TravelRules t) {
        return v / (Math.max(1, t.scalePercent()) / 100.0);
    }

    static final String[] COMPASS = {"north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west"};

    /** The compass direction of (dx, dz) (north is -z, east +x). */
    public static String compass(double dx, double dz) {
        double a = Math.toDegrees(Math.atan2(dx, -dz));
        return COMPASS[Math.floorMod((int) Math.round(a / 45.0), 8)];
    }

    /** What a pilot is told landing: where the Ark is from here. */
    public static String arrival(double dx, double dz) {
        long d = Math.round(Math.sqrt(dx * dx + dz * dz));
        if (d <= 60) return "§f✦ The Moon. §7DEM's Ark is right below you.";
        return "§f✦ The Moon. §7DEM's Ark lies " + d + " blocks " + compass(dx, dz) + ".";
    }

    // ================================================================================================================ low gravity
    /** The Moon's gravity: on, 20% of Earth's; falls hurt a quarter as much; jumps a little stronger (about 5.5 blocks high); knockback 1.5 times; things fall at 20%. */
    public static final OrbitLife.GravityRules GRAVITY = new OrbitLife.GravityRules(true, 20, 25, 115, 150, 20);

    // ================================================================================================================ the land
    /**
     * The land: its height, the hills' height, the craters' cell size, the chance (percent) a cell has a crater, the craters'
     * smallest and largest radius, and how much of the Moon is dark maria (percent, roughly).
     */
    public record TerrainRules(int baseY, int hillsHeight, int craterCell, int craterChancePercent, int craterMinRadius, int craterMaxRadius, int marePercent) {
        public static final TerrainRules DEFAULT = new TerrainRules(64, 5, 64, 60, 5, 28, 35);
    }

    /** The Ark: how far from the Moon's middle, its crater's radius and depth. */
    public record ArkRules(int distance, int craterRadius, int craterDepth) {
        public static final ArkRules DEFAULT = new ArkRules(480, 90, 24);
    }

    public record Crater(int x, int z, int radius) {}

    /** The crater in cell (gx, gz), or null. */
    public static Crater crater(long seed, int gx, int gz, TerrainRules t) {
        int cell = Math.max(16, t.craterCell());
        long h = Orbit.hash(seed, gx, 77, gz);
        if (Orbit.pick(h, 100) >= Math.max(0, Math.min(100, t.craterChancePercent()))) return null;
        int lo = Math.max(2, Math.min(t.craterMinRadius(), t.craterMaxRadius())), hi = Math.max(lo, t.craterMaxRadius());
        // small ones often, big ones seldom: the smaller of two rolls
        int r = lo + Math.min(Orbit.pick(Orbit.hash(h, 1, 0, 0), hi - lo + 1), Orbit.pick(Orbit.hash(h, 2, 0, 0), hi - lo + 1));
        int x = gx * cell + Orbit.pick(Orbit.hash(h, 3, 0, 0), cell), z = gz * cell + Orbit.pick(Orbit.hash(h, 4, 0, 0), cell);
        return new Crater(x, z, r);
    }

    /** How deep a crater of radius r is, and how high its rim. */
    public static double depthOf(int r) { return Math.min(14, r * 0.4); }
    public static double rimOf(int r) { return Math.min(4, r * 0.12); }

    /** A crater's effect on the height, at distance d from its middle: a bowl, a raised rim, nothing past 1.5 radii. */
    public static double craterProfile(double d, int r) {
        if (r <= 0) return 0;
        double q = d / r, depth = depthOf(r), rim = rimOf(r);
        if (q < 1) return -depth * (1 - q * q) + rim * q * q * q * q;
        if (q < 1.5) {
            double k = 1 - (q - 1) / 0.5;
            return rim * k * k;
        }
        return 0;
    }

    public record Spot(int x, int z, int quarters) {}

    /** Where the Ark is in this world: arkRules.distance from the middle, in a direction of its seed's, and which way its gate faces. */
    public static Spot ark(long seed, ArkRules a) {
        long h = Orbit.hash(seed, 4040, 4040, 4040);
        double angle = Orbit.pick(h, 3600) / 3600.0 * Math.PI * 2;
        int d = Math.max(0, a.distance());
        return new Spot((int) Math.round(Math.cos(angle) * d), (int) Math.round(Math.sin(angle) * d), Orbit.pick(Orbit.hash(h, 9, 9, 9), 4));
    }

    /** The Ark's crater floor's height. */
    public static int arkFloor(TerrainRules t, ArkRules a) {
        return t.baseY() - Math.max(0, a.craterDepth());
    }

    static double smooth(double v) {
        v = Math.max(0, Math.min(1, v));
        return v * v * (3 - 2 * v);
    }

    /** The land's height at (x, z): the top solid block's y. */
    public static int height(long seed, int x, int z, TerrainRules t, ArkRules a) {
        double h = t.baseY() + t.hillsHeight() * Orbit.noise(seed, x / 16.0, 0, z / 16.0) + 0.8 * Orbit.noise(seed + 1, x / 1.5, 0, z / 1.5);
        Spot ark = ark(seed, a);
        int ar = Math.max(1, a.craterRadius());
        double ad = Math.hypot(x - ark.x(), z - ark.z());
        int cell = Math.max(16, t.craterCell()), reach = (int) Math.ceil(Math.max(2, t.craterMaxRadius()) * 1.5) + 1;
        for (int gx = Math.floorDiv(x - reach, cell); gx <= Math.floorDiv(x + reach, cell); gx++) {
            for (int gz = Math.floorDiv(z - reach, cell); gz <= Math.floorDiv(z + reach, cell); gz++) {
                Crater c = crater(seed, gx, gz, t);
                if (c == null || Math.hypot(c.x() - ark.x(), c.z() - ark.z()) < ar * 1.5 + c.radius()) continue;   // none on the Ark's crater
                h += craterProfile(Math.hypot(x - c.x(), z - c.z()), c.radius());
            }
        }
        return (int) Math.round(arkShape(ad / ar, h, arkFloor(t, a), Math.min(8, ar * 0.08)));
    }

    /**
     * The Ark's crater at q (the distance from its middle over its radius), on land that would be {@code natural} high: a flat
     * floor out to 0.7, a steep wall up to the land around plus a rim by 1, the rim falling away by 1.4, then the land as it is.
     */
    public static double arkShape(double q, double natural, double floor, double rim) {
        if (q < 0.7) return floor;
        if (q < 1.0) return floor + (natural + rim - floor) * smooth((q - 0.7) / 0.3);
        if (q < 1.4) return natural + rim * (1 - (q - 1) / 0.4) * (1 - (q - 1) / 0.4);
        return natural;
    }

    /** Whether (x, z) is dark mare. */
    public static boolean mare(long seed, int x, int z, TerrainRules t) {
        return Orbit.noise(seed + 7, x / 40.0, 0, z / 40.0) > 1 - 2 * Math.max(0, Math.min(100, t.marePercent())) / 100.0;
    }

    public enum Mat { AIR, REGOLITH, MARE, ROCK, BEDROCK }

    /** The block at height y in a column whose top is {@code top}: regolith (or mare) three deep, rock under it, bedrock at the bottom. */
    public static Mat column(int y, int top, boolean mare, int minY) {
        if (y <= minY) return Mat.BEDROCK;
        if (y > top) return Mat.AIR;
        if (y > top - 3) return mare ? Mat.MARE : Mat.REGOLITH;
        return Mat.ROCK;
    }

    // ================================================================================================================ crashed ships
    /** Crashed ships: their cell, the chance one has a ship (percent), their length, crates, and how far from the Ark's crater they keep. */
    public record WreckRules(int cell, int chancePercent, int minLength, int maxLength, int crates, int clearOfArk) {
        public static final WreckRules DEFAULT = new WreckRules(192, 50, 13, 25, 3, 60);
    }

    public record Wreck(int x, int z, int quarters, int length, long seed) {}

    /** The wreck in cell (gx, gz), or null. */
    public static Wreck wreck(long seed, int gx, int gz, WreckRules w, ArkRules a) {
        int cell = Math.max(48, w.cell());
        long h = Orbit.hash(seed, gx, 991, gz);
        if (Orbit.pick(h, 100) >= Math.max(0, Math.min(100, w.chancePercent()))) return null;
        int margin = ShipLayout.REACH + 1;
        int x = gx * cell + margin + Orbit.pick(Orbit.hash(h, 1, 1, 1), Math.max(1, cell - 2 * margin));
        int z = gz * cell + margin + Orbit.pick(Orbit.hash(h, 2, 2, 2), Math.max(1, cell - 2 * margin));
        Spot ark = ark(seed, a);
        if (Math.hypot(x - ark.x(), z - ark.z()) < a.craterRadius() * 1.4 + Math.max(0, w.clearOfArk())) return null;
        int lo = Math.max(11, Math.min(w.minLength(), w.maxLength())), hi = Math.max(lo, Math.min(25, w.maxLength()));
        return new Wreck(x, z, Orbit.pick(Orbit.hash(h, 3, 3, 3), 4), lo + Orbit.pick(Orbit.hash(h, 4, 4, 4), hi - lo + 1), Orbit.hash(h, 5, 5, 5));
    }

    /** The wrecks whose blocks may reach into x0..x1, z0..z1. */
    public static List<Wreck> wrecks(long seed, int x0, int x1, int z0, int z1, WreckRules w, ArkRules a) {
        int cell = Math.max(48, w.cell()), r = ShipLayout.REACH + 1;
        List<Wreck> out = new ArrayList<>();
        for (int gx = Math.floorDiv(x0 - r, cell); gx <= Math.floorDiv(x1 + r, cell); gx++)
            for (int gz = Math.floorDiv(z0 - r, cell); gz <= Math.floorDiv(z1 + r, cell); gz++) {
                Wreck k = wreck(seed, gx, gz, w, a);
                if (k != null && k.x() + r >= x0 && k.x() - r <= x1 && k.z() + r >= z0 && k.z() - r <= z1) out.add(k);
            }
        return out;
    }

    // ================================================================================================================ the sky
    /** The Moon's sky (MoonClient draws it): where the sun and Earth hang (degrees round from north, and up from the horizon), their size, the stars. */
    public static final class Sky {
        private Sky() {}

        public static final float SUN_YAW = 70.0F, SUN_HEIGHT = 58.0F, SUN_SIZE = 26.0F;
        public static final float EARTH_YAW = 200.0F, EARTH_HEIGHT = 38.0F, EARTH_SIZE = 16.0F;
        public static final int STAR_COUNT = 1600;

        /**
         * {@code n} stars, each a little square 100 blocks out facing the middle: its four corners (x, y, z each) and its
         * brightness (the 13th number, 0.45 to 1).
         */
        public static float[][] stars(long seed, int n) {
            java.util.Random r = new java.util.Random(seed);
            float[][] out = new float[Math.max(0, n)][];
            for (int i = 0; i < out.length; i++) {
                double x, y, z, l;
                do {
                    x = r.nextDouble() * 2 - 1;
                    y = r.nextDouble() * 2 - 1;
                    z = r.nextDouble() * 2 - 1;
                    l = x * x + y * y + z * z;
                } while (l < 0.01 || l > 1);
                l = Math.sqrt(l);
                x /= l; y /= l; z /= l;
                double size = 0.15 + r.nextDouble() * 0.15;
                // two directions across it: u (level, unless it's straight up or down), v (u x d), turned by a random angle
                double ux = -z, uy = 0, uz = x, ul = Math.sqrt(ux * ux + uz * uz);
                if (ul < 1e-6) { ux = 1; uz = 0; ul = 1; }
                ux /= ul; uz /= ul;
                double vx = uy * z - uz * y, vy = uz * x - ux * z, vz = ux * y - uy * x;
                double a = r.nextDouble() * Math.PI * 2, c = Math.cos(a), s = Math.sin(a);
                double ax = ux * c + vx * s, ay = uy * c + vy * s, az = uz * c + vz * s, bx = vx * c - ux * s, by = vy * c - uy * s, bz = vz * c - uz * s;
                float[] q = new float[13];
                double[][] k = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
                for (int j = 0; j < 4; j++) {
                    q[j * 3] = (float) (x * 100 + (ax * k[j][0] + bx * k[j][1]) * size);
                    q[j * 3 + 1] = (float) (y * 100 + (ay * k[j][0] + by * k[j][1]) * size);
                    q[j * 3 + 2] = (float) (z * 100 + (az * k[j][0] + bz * k[j][1]) * size);
                }
                q[12] = (float) (0.45 + r.nextDouble() * 0.55);
                out[i] = q;
            }
            return out;
        }
    }

    // ================================================================================================================ the Ark
    /**
     * DEM's Hidden Lunar Ark, in its own coordinates: (0, 0, 0) is the middle of its hall's floor, its gate faces +z (south) before
     * it's turned. A dome 30 blocks round and 24 high, shelled in DEM hull with bands of light; a dais with a throne at its middle;
     * eight pillars; a hangar on each side (crates, and a DEM core that calls the guards); a spire with a light at its top, the one
     * thing that shows above the crater's rim.
     */
    public static final class Ark {
        private Ark() {}

        public enum Part { NONE, AIR, HULL, HULL_DARK, LIGHT, DECK, CRATE, CORE }

        public static final int R = 30, H = 24, SHELL = 2, HANGAR = 22, HANGAR_HALF = 8, HANGAR_H = 12, SPIRE = 36, PILLAR_R = 20, DAIS = 6;
        /** How far its blocks reach from its middle (x/z), and their lowest and highest y. */
        public static final int REACH = R + HANGAR + 2, LOW = -3, HIGH = H + SPIRE;
        /** Where the boss's throne is (round 34): in front of the throne's back, on the dais. */
        public static final int[] THRONE = {0, 3, -3};

        static double dome(double x, double y, double z, double r, double h) {
            return (x * x + z * z) / (r * r) + (y * y) / (h * h);
        }

        /** What's at (x, y, z) of the Ark (NONE: the land's own block stays). */
        public static Part at(int x, int y, int z) {
            if (y < LOW || y > HIGH || Math.abs(x) > REACH || Math.abs(z) > REACH) return Part.NONE;
            int ax = Math.abs(x), az = Math.abs(z);
            // the spire: from the dome's top up, a light at its tip, a ring of arms near the top
            if (y >= H - 1 && y <= HIGH) {
                if (ax <= 1 && az <= 1) return y >= HIGH - 1 ? Part.LIGHT : Part.HULL;
                if (y == HIGH - 6 && ((ax <= 4 && az == 0) || (az <= 4 && ax == 0))) return ax == 4 || az == 4 ? Part.LIGHT : Part.HULL_DARK;
                if (y > H) return Part.NONE;
            }
            // the hangars: east and west of the hall
            if (ax >= R - 4 && ax <= R + HANGAR && az <= HANGAR_HALF && y >= -1 && y <= HANGAR_H) {
                Part p = hangar(x, y, z);
                if (p != null) return p;
            }
            if (y < 0) return x * x + z * z <= R * R ? Part.HULL_DARK : Part.NONE;        // the foundation
            double outer = dome(x, y, z, R, H), inner = dome(x, y, z, R - SHELL, H - SHELL);
            if (outer > 1) return Part.NONE;
            if (y == 0) return Part.DECK;
            if (inner > 1) {                                              // the shell: hull outside, dark hull inside with bands of light
                if (z > 0 && ax <= 3 && y <= 7) return Part.AIR;          // the gate (south): a tall opening through it, framed in light
                if (z > 0 && ((ax == 4 && y <= 8) || (ax <= 4 && y == 8))) return Part.LIGHT;
                double outerInner = dome(x, y, z, R - 1, H - 1);
                if (outerInner > 1) return Part.HULL;
                if (y % 6 == 0 && Math.floorMod((int) Math.floor(Math.atan2(z, ax) / (Math.PI / 8)), 2) == 0) return Part.LIGHT;
                return Part.HULL_DARK;
            }
            // inside the hall
            int rr = x * x + z * z;
            if (ax <= 1 && z == -4 && y >= 2 && y <= 6) return y == 6 ? Part.LIGHT : Part.HULL_DARK;   // the throne: its back
            if (ax <= 1 && z == -3 && y == 2) return Part.HULL_DARK;                             // its seat
            if (rr <= DAIS * DAIS && y == 1) return Part.HULL;                                   // the dais
            if (rr <= (DAIS - 2) * (DAIS - 2) && y == 2) return Part.LIGHT;
            for (int k = 0; k < 8; k++) {                                                        // the pillars
                double a = Math.PI / 4 * k;
                int px = (int) Math.round(Math.cos(a) * PILLAR_R), pz = (int) Math.round(Math.sin(a) * PILLAR_R);
                if (Math.abs(x - px) <= 1 && Math.abs(z - pz) <= 1) return y % 5 == 0 ? Part.LIGHT : Part.HULL_DARK;
            }
            for (int k = 0; k < 4; k++) {                                                        // a crate by every other pillar
                double a = Math.PI / 4 * (2 * k + 1);
                int cx = (int) Math.round(Math.cos(a) * (PILLAR_R - 3)), cz = (int) Math.round(Math.sin(a) * (PILLAR_R - 3));
                if (x == cx && z == cz && y == 1) return Part.CRATE;
            }
            return Part.AIR;
        }

        /** A hangar's part at (x, y, z) (null: not the hangar's). */
        static Part hangar(int x, int y, int z) {
            int ax = Math.abs(x), az = Math.abs(z), far = R + HANGAR;
            if (y == -1) return Part.HULL_DARK;
            if (y == 0) return Part.DECK;
            boolean wall = ax == far || az == HANGAR_HALF || y == HANGAR_H;
            if (ax < R - 3 && !wall) return null;                         // where it meets the hall: the hall's own
            if (wall) {
                if (y == HANGAR_H && az == 0 && ax % 4 == 0) return Part.LIGHT;
                if (az == HANGAR_HALF && y == 6 && ax % 6 == 0) return Part.LIGHT;
                return Part.HULL;
            }
            if (ax == far - 3 && az == 0 && y == 1) return Part.CORE;      // its core, at the far end
            if (y == 1 && (az == HANGAR_HALF - 1) && (ax == R + 6 || ax == R + 12)) return Part.CRATE;
            return Part.AIR;                                              // inside, and the way through the hall's shell
        }

        /** (x, z) in the Ark's own coordinates, from an offset from its middle in the world. */
        public static int[] local(int dx, int dz, int quarters) {
            return ShipLayout.turn(dx, dz, 4 - Math.floorMod(quarters, 4));
        }

        /** Whether (dx, dy, dz) from the Ark's middle (the world's way round; dy from its floor) is inside its hall. */
        public static boolean inside(double dx, double dy, double dz) {
            return dy >= 0 && dy <= H && dome(dx, dy, dz, R, H) <= 1;
        }
    }
}
