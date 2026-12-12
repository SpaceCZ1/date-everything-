package datealive;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * The shape of the Steel Blast Furnace. Plain Java (no Minecraft classes), so it can be tested on its own.
 *
 * A 3x3x3 cube of bricks. The controller sits in the middle of the front face, on the middle layer, facing out.
 * Behind it the middle of the cube is hollow, and so is the middle of the top (the chimney):
 *
 *   bottom layer     middle layer     top layer
 *     B B B            B B B            B B B      (back)
 *     B B B            B . B            B . B
 *     B B B            B C B            B B B      (front)
 *
 * Positions are given relative to the controller: right (-1..1), up (-1..1), back (0..2, 0 = the controller's row).
 */
public final class SteelFurnaceShape {
    private SteelFurnaceShape() {}

    /** What has to be at a spot. */
    public enum Need { BRICKS, AIR }

    /** What a lookup found at a spot. */
    public enum Found { BRICKS, AIR, OTHER }

    public record Spot(int right, int up, int back, Need need) {}

    /** Every spot except the controller itself: 24 bricks and 2 air. */
    public static final List<Spot> SPOTS = build();

    public static final int BRICKS_NEEDED = 24;

    private static List<Spot> build() {
        List<Spot> out = new ArrayList<>();
        for (int up = -1; up <= 1; up++) {
            for (int back = 0; back <= 2; back++) {
                for (int right = -1; right <= 1; right++) {
                    if (right == 0 && up == 0 && back == 0) continue;               // the controller
                    boolean hollow = right == 0 && back == 1 && up >= 0;            // the inside and the chimney
                    out.add(new Spot(right, up, back, hollow ? Need.AIR : Need.BRICKS));
                }
            }
        }
        return List.copyOf(out);
    }

    /**
     * The world offset (dx, dy, dz) of a spot, for a controller whose front faces (frontX, frontZ): one of (0,-1) north,
     * (0,1) south, (1,0) east, (-1,0) west. The furnace is built behind the controller.
     */
    public static int[] offset(Spot s, int frontX, int frontZ) {
        int backX = -frontX, backZ = -frontZ;
        int rightX = -frontZ, rightZ = frontX;               // sideways; the shape is symmetric, so the side does not matter
        return new int[]{rightX * s.right() + backX * s.back(), s.up(), rightZ * s.right() + backZ * s.back()};
    }

    /** The spots that are wrong (empty list = the furnace is complete). */
    public static List<Spot> wrong(Function<Spot, Found> lookup) {
        List<Spot> out = new ArrayList<>();
        for (Spot s : SPOTS) {
            Found f = lookup.apply(s);
            boolean ok = s.need() == Need.BRICKS ? f == Found.BRICKS : f == Found.AIR;
            if (!ok) out.add(s);
        }
        return out;
    }

    /** "4 bricks missing", "the middle must be empty", or both. */
    public static String problem(List<Spot> wrong) {
        int bricks = 0, air = 0;
        for (Spot s : wrong) {
            if (s.need() == Need.BRICKS) bricks++;
            else air++;
        }
        List<String> parts = new ArrayList<>();
        if (bricks > 0) parts.add(bricks + (bricks == 1 ? " brick block missing" : " brick blocks missing"));
        if (air > 0) parts.add("the inside and the chimney must be empty");
        return String.join(", ", parts);
    }
}
