package datealive;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * A crashed DEM ship, block by block, from a seed: a long armored hull nose-down in the ground, its side torn open (the way in),
 * a hole in its roof, the Ship Core in its hold with cargo crates along the walls, lights along the ceiling, engines at the
 * back, wreckage strewn around and the ground scorched. Positions are relative to where it came down (y 0: the first block of
 * air above the ground), the hull along +x (its nose); the world generation turns it one of four ways. Plain Java, so it can
 * be tested.
 */
public final class ShipLayout {
    private ShipLayout() {}

    public enum Kind { HULL, HULL_DARK, LIGHT, GLASS, FLOOR, AIR, CORE, CRATE, DEBRIS, SCORCH }

    public record Voxel(int x, int y, int z, Kind kind) {}

    /** The ship: its blocks, where its core is, its crates, and the way in. */
    public record Ship(List<Voxel> voxels, int[] core, List<int[]> crates, int[] breach, int length) {
        public Kind at(int x, int y, int z) {
            for (Voxel v : voxels) if (v.x == x && v.y == y && v.z == z) return v.kind;
            return null;
        }
    }

    /** How far from where it came down a ship's blocks can reach (the world generation keeps within this). */
    public static final int REACH = 15;

    public static Ship build(long seed, int length, int crates) {
        Random random = new Random(seed);
        int len = Math.max(11, Math.min(25, length)), half = len / 2;
        Map<Long, Voxel> cells = new HashMap<>();
        int[] core = null;
        List<int[]> crateSpots = new ArrayList<>();

        int breachX = -half + 3 + random.nextInt(Math.max(1, len - 9)), roofX = -half + 3 + random.nextInt(Math.max(1, len - 8));
        for (int x = -half; x <= half; x++) {
            int fromNose = half - x;
            int hw = fromNose == 0 ? 1 : fromNose <= 2 ? 2 : 3;
            int base = -1 - Math.round(2.0f * (x + half) / len);         // the tail at -1, the nose at -3: it dug in
            int top = base + (fromNose <= 1 ? 3 : 4);
            for (int z = -hw; z <= hw; z++) {
                for (int y = base; y <= top; y++) {
                    boolean edgeZ = Math.abs(z) == hw, edgeY = y == base || y == top;
                    if (edgeZ && edgeY && hw > 1) continue;               // the corners cut off: an eight-sided hull
                    boolean shell = edgeZ || edgeY || x == -half || x == half;
                    if (!shell) {
                        put(cells, x, y, z, Kind.AIR);
                        continue;
                    }
                    Kind k = Kind.HULL;
                    if (y == base) k = Kind.FLOOR;
                    if (x == -half) k = Kind.HULL_DARK;                                       // the engines
                    if (x == -half && Math.abs(z) == 1 && y == base + 2) k = Kind.LIGHT;      // their vents still glow
                    if (fromNose <= 2 && y >= base + 2 && y < top && (edgeZ || x == half)) k = Kind.GLASS;   // the viewport
                    if (y == top && Math.abs(z) <= 1 && Math.floorMod(x + half, 4) == 2 && fromNose > 2) k = Kind.LIGHT;
                    put(cells, x, y, z, k);
                }
            }
        }
        // the breach: the side torn open (the way in), three wide and three high, a little ragged
        int[] breach = {breachX, -1 - Math.round(2.0f * (breachX + half) / len) + 1, 3};
        for (int dx = -1; dx <= 1; dx++) {
            int x = breachX + dx, base = -1 - Math.round(2.0f * (x + half) / len);
            for (int y = base + 1; y <= base + 3; y++) {
                if (dx != 0 && y == base + 3 && random.nextBoolean()) continue;
                put(cells, x, y, 3, Kind.AIR);
            }
        }
        // the way down to it and back up: a trench outside the breach, a step at a time
        for (int dx = -1; dx <= 1; dx++) {
            int x = breachX + dx, base = -1 - Math.round(2.0f * (x + half) / len);
            for (int dz = 1; dz <= 3; dz++) {
                for (int y = base + dz; y <= 2; y++) put(cells, x, y, 3 + dz, Kind.AIR);
            }
        }
        // the roof torn: a few blocks gone
        for (int dx = 0; dx <= 1; dx++) for (int z = -1; z <= 1; z++) {
            int x = Math.min(half - 3, roofX + dx), base = -1 - Math.round(2.0f * (x + half) / len);
            if (random.nextInt(3) != 0) put(cells, x, base + 4, z, Kind.AIR);
        }
        // the core, in the hold's middle
        int cx = 0, cbase = -1 - Math.round(2.0f * (cx + half) / len);
        core = new int[]{cx, cbase + 1, 0};
        put(cells, cx, cbase + 1, 0, Kind.CORE);
        // the crates along the walls, away from the breach and the core
        List<int[]> spots = new ArrayList<>();
        for (int x = -half + 2; x <= half - 4; x++) {
            int base = -1 - Math.round(2.0f * (x + half) / len);
            for (int z : new int[]{-2, 2}) {
                if (Math.abs(x - breachX) <= 1 && z > 0) continue;
                if (Math.abs(x - cx) <= 1) continue;
                spots.add(new int[]{x, base + 1, z});
            }
        }
        java.util.Collections.shuffle(spots, random);
        for (int i = 0; i < Math.min(Math.max(0, crates), spots.size()); i++) {
            int[] s = spots.get(i);
            put(cells, s[0], s[1], s[2], Kind.CRATE);
            crateSpots.add(s);
        }
        // wreckage outside, and the ground scorched round it
        for (int i = 0; i < 10 + random.nextInt(6); i++) {
            int x = -half - 2 + random.nextInt(len + 4), z = (random.nextBoolean() ? 1 : -1) * (5 + random.nextInt(4));
            if (Math.abs(x) > REACH - 1) continue;
            if (!cells.containsKey(key(x, 0, z))) put(cells, x, 0, z, Kind.DEBRIS);
        }
        for (int x = -half - 3; x <= half + 3; x++) {
            for (int z = -7; z <= 7; z++) {
                double e = Math.pow(x / (half + 3.5), 2) + Math.pow(z / 7.5, 2);
                if (e > 1 || random.nextInt(4) == 0) continue;
                long k = key(x, -1, z);
                if (!cells.containsKey(k)) put(cells, x, -1, z, Kind.SCORCH);
            }
        }
        return new Ship(new ArrayList<>(cells.values()), core, crateSpots, breach, len);
    }

    static long key(int x, int y, int z) {
        return ((long) (x + 512) << 40) | ((long) (y + 512) << 20) | (z + 512);
    }

    static void put(Map<Long, Voxel> cells, int x, int y, int z, Kind k) {
        cells.put(key(x, y, z), new Voxel(x, y, z, k));
    }

    /** A position turned {@code quarters} quarter turns about the y axis: {x, z}. */
    public static int[] turn(int x, int z, int quarters) {
        return switch (Math.floorMod(quarters, 4)) {
            case 1 -> new int[]{-z, x};
            case 2 -> new int[]{-x, -z};
            case 3 -> new int[]{z, -x};
            default -> new int[]{x, z};
        };
    }

    /** Whether the core can be walked to from the breach's opening through the ship's air (the way in is open). */
    public static boolean reachable(Ship s) {
        Map<Long, Kind> m = new HashMap<>();
        for (Voxel v : s.voxels()) m.put(key(v.x, v.y, v.z), v.kind);
        java.util.ArrayDeque<int[]> todo = new java.util.ArrayDeque<>();
        java.util.Set<Long> seen = new java.util.HashSet<>();
        int[] start = {s.breach()[0], s.breach()[1], s.breach()[2]};
        todo.add(start);
        seen.add(key(start[0], start[1], start[2]));
        while (!todo.isEmpty()) {
            int[] p = todo.poll();
            for (int[] d : new int[][]{{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}}) {
                int x = p[0] + d[0], y = p[1] + d[1], z = p[2] + d[2];
                long k = key(x, y, z);
                if (!seen.add(k)) continue;
                Kind kind = m.get(k);
                if (x == s.core()[0] && y == s.core()[1] && z == s.core()[2]) return true;
                if (kind == Kind.AIR) todo.add(new int[]{x, y, z});
            }
        }
        return false;
    }
}
