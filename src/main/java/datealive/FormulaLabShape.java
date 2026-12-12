package datealive;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * The shape of the Formula Lab. Plain Java (no Minecraft classes), so it can be tested on its own.
 *
 * A 3x3x3 cube of Lab Casing. The console sits in the middle of the front face, on the middle layer, facing out. The middle
 * layer has a glass window in the middle of each other side, and the very middle is the empty research chamber:
 *
 *   bottom layer     middle layer     top layer
 *     C C C            C G C            C C C      (back)
 *     C C C            G . G            C C C
 *     C C C            C K C            C C C      (front)       C casing, G glass, . empty, K the console
 *
 * Positions are given relative to the console: right (-1..1), up (-1..1), back (0..2, 0 = the console's row).
 * Power can go into the console or any of its casings.
 */
public final class FormulaLabShape {
    private FormulaLabShape() {}

    /** What has to be at a spot. */
    public enum Need { CASING, GLASS, AIR }

    /** What a lookup found at a spot. */
    public enum Found { CASING, GLASS, AIR, OTHER }

    public record Spot(int right, int up, int back, Need need) {}

    /** Every spot except the console itself: 22 casings, 3 glass, 1 empty. */
    public static final List<Spot> SPOTS = build();

    public static final int CASINGS_NEEDED = 22, GLASS_NEEDED = 3;

    /** The four ways a console can face: (x, z) of its front. */
    public static final int[][] FRONTS = {{0, -1}, {0, 1}, {1, 0}, {-1, 0}};

    private static List<Spot> build() {
        List<Spot> out = new ArrayList<>();
        for (int up = -1; up <= 1; up++) {
            for (int back = 0; back <= 2; back++) {
                for (int right = -1; right <= 1; right++) {
                    if (right == 0 && up == 0 && back == 0) continue;                     // the console
                    Need need;
                    if (up != 0) need = Need.CASING;
                    else if (right == 0 && back == 1) need = Need.AIR;                     // the chamber
                    else if (right == 0 || back == 1) need = Need.GLASS;                   // a window in the middle of a side
                    else need = Need.CASING;                                               // the corners
                    out.add(new Spot(right, up, back, need));
                }
            }
        }
        return List.copyOf(out);
    }

    /**
     * The world offset (dx, dy, dz) of a spot, for a console whose front faces (frontX, frontZ): one of (0,-1) north,
     * (0,1) south, (1,0) east, (-1,0) west. The lab is built behind the console.
     */
    public static int[] offset(Spot s, int frontX, int frontZ) {
        int backX = -frontX, backZ = -frontZ;
        int rightX = -frontZ, rightZ = frontX;               // sideways; the shape is symmetric, so the side does not matter
        return new int[]{rightX * s.right() + backX * s.back(), s.up(), rightZ * s.right() + backZ * s.back()};
    }

    /** The chamber in the middle (where the formula is written), as a world offset. */
    public static int[] chamber(int frontX, int frontZ) {
        return new int[]{-frontX, 0, -frontZ};
    }

    /** The spots that are wrong (empty list = the lab is complete). */
    public static List<Spot> wrong(Function<Spot, Found> lookup) {
        List<Spot> out = new ArrayList<>();
        for (Spot s : SPOTS) {
            Found f = lookup.apply(s);
            boolean ok = switch (s.need()) {
                case CASING -> f == Found.CASING;
                case GLASS -> f == Found.GLASS;
                case AIR -> f == Found.AIR;
            };
            if (!ok) out.add(s);
        }
        return out;
    }

    /** "4 casings missing, 1 window missing, the chamber must be empty", in any combination. */
    public static String problem(List<Spot> wrong) {
        int casings = 0, glass = 0, air = 0;
        for (Spot s : wrong) {
            switch (s.need()) {
                case CASING -> casings++;
                case GLASS -> glass++;
                case AIR -> air++;
            }
        }
        List<String> parts = new ArrayList<>();
        if (casings > 0) parts.add(casings + (casings == 1 ? " Lab Casing missing" : " Lab Casings missing"));
        if (glass > 0) parts.add(glass + (glass == 1 ? " glass window missing" : " glass windows missing"));
        if (air > 0) parts.add("the chamber in the middle must be empty");
        return String.join(", ", parts);
    }

    /**
     * Where a console could be, seen from one of its casings: offsets (dx, dy, dz) from the casing to the console, and the
     * console's front (an index into FRONTS). Power put into a casing goes to the console found at one of these.
     */
    public static List<int[]> consolesNear() {
        Set<List<Integer>> seen = new LinkedHashSet<>();
        for (int f = 0; f < FRONTS.length; f++) {
            for (Spot s : SPOTS) {
                if (s.need() != Need.CASING) continue;
                int[] o = offset(s, FRONTS[f][0], FRONTS[f][1]);
                seen.add(List.of(-o[0], -o[1], -o[2], f));
            }
        }
        List<int[]> out = new ArrayList<>();
        for (List<Integer> l : seen) out.add(new int[]{l.get(0), l.get(1), l.get(2), l.get(3)});
        return List.copyOf(out);
    }

    /** Whether the casing at this offset from a console facing (frontX, frontZ) is one of its casings. */
    public static boolean isCasingOf(int dx, int dy, int dz, int frontX, int frontZ) {
        for (Spot s : SPOTS) {
            if (s.need() != Need.CASING) continue;
            int[] o = offset(s, frontX, frontZ);
            if (o[0] == dx && o[1] == dy && o[2] == dz) return true;
        }
        return false;
    }
}
