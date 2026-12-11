package datealive;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleSupplier;

/**
 * Capture by the AST, and the camp where they hold her. Plain Java (AstCaptureService and AstCampService do the rest).
 *
 * When a raid's target is weak, the AST trap her in a containment field. Hit the field (hitting her hits the field) to
 * break it before it finishes. If it finishes, they carry her off to a small guarded camp 300-500 blocks away. Break the
 * containment lock on top of her cell to free her.
 */
public final class AstCapture {
    private AstCapture() {}

    /** Below this part of her health, the AST try to capture her. */
    public static final float WEAK = 0.3F;
    public static final float FIELD_HP = 40.0F;
    public static final int FIELD_TICKS = 200;
    public static final int CAMP_MIN = 300, CAMP_MAX = 500;
    /** Camp guards attack anyone who comes this close. */
    public static final double GUARD_RANGE = 24.0;

    public static boolean weak(float health, float maxHealth) {
        return maxHealth > 0 && health <= maxHealth * WEAK;
    }

    /** The containment field around her. */
    public static final class Field {
        private float hp = FIELD_HP;
        private final long until;

        public Field(long now) { this.until = now + FIELD_TICKS; }

        public float hp() { return hp; }
        public long until() { return until; }
        public boolean broken() { return hp <= 0; }

        /** The player hit it. Returns true if this broke it. */
        public boolean hit(float amount) {
            if (hp <= 0) return false;
            hp = Math.max(0, hp - Math.max(0, amount));
            return hp <= 0;
        }

        /** Time is up and it still stands: she is taken. */
        public boolean done(long now) {
            return hp > 0 && now >= until;
        }

        public int secondsLeft(long now) {
            return (int) Math.max(0, (until - now + 19) / 20);
        }
    }

    /** Where the camp goes: 300-500 blocks away from (x, z) in a random direction. Returns {x, z}. */
    public static int[] campSpot(double x, double z, DoubleSupplier random) {
        double angle = random.getAsDouble() * Math.PI * 2;
        double dist = CAMP_MIN + random.getAsDouble() * (CAMP_MAX - CAMP_MIN);
        return new int[]{(int) Math.floor(x + Math.cos(angle) * dist), (int) Math.floor(z + Math.sin(angle) * dist)};
    }

    // =================================================================================================================
    // THE CAMP
    // =================================================================================================================

    public enum Piece { AIR, FLOOR, BARS, LOCK, LIGHT }

    public record Part(int dx, int dy, int dz, Piece piece) {}

    /**
     * The camp, relative to where she stands (0, 0, 0): a 9x9 floor, a cleared space above it, a 3x3 cell of iron bars
     * around her with the containment lock on top, and lights in the corners.
     */
    public static final List<Part> LAYOUT = build();

    private static List<Part> build() {
        List<Part> out = new ArrayList<>();
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                out.add(new Part(dx, -1, dz, Piece.FLOOR));
                for (int dy = 0; dy <= 3; dy++) {
                    boolean ring = Math.max(Math.abs(dx), Math.abs(dz)) == 1;
                    boolean inside = dx == 0 && dz == 0;
                    Piece p;
                    if ((ring || inside) && dy == 2) p = inside ? Piece.LOCK : Piece.BARS;
                    else if (ring && dy <= 1) p = Piece.BARS;
                    else if (Math.abs(dx) == 4 && Math.abs(dz) == 4 && dy == 0) p = Piece.LIGHT;
                    else p = Piece.AIR;
                    out.add(new Part(dx, dy, dz, p));
                }
            }
        }
        return List.copyOf(out);
    }

    /** Where the lock sits, relative to her. */
    public static final int[] LOCK = {0, 2, 0};
}
