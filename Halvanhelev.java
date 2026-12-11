package datealive;

/**
 * Halvanhelev, Sandalphon's final sword, as a timeline. Sandalphon's throne rises out of the ground behind you, shakes and
 * bursts apart, and its pieces fly up and merge above you into a giant sword; it rises, leans back for a moment, then comes down in front of you, and the blow tears a trench
 * away from it through everything in its way; then it fades. Plain maths (no Minecraft): the entity runs it, the renderer draws it.
 *
 * <p>Local space: x to your right, y up, z ahead (the way you faced when you called it), in blocks, from where you stood.
 */
public final class Halvanhelev {
    private Halvanhelev() {}

    /** How many throne pieces there are. */
    public static final int PIECES = 10;
    /** Sandalphon's throne rises out of the ground behind you until RISE_TICKS, shakes, and bursts apart at BURST... */
    public static final int RISE_TICKS = 10, BURST = 16;
    /** ...and its pieces fly up to the sword's grip, all there by GATHER_TICKS... */
    public static final int GATHER_TICKS = 34;
    /** ...while the sword grows from GROW_START to GROW_END. */
    public static final int GROW_START = 28, GROW_END = 40;
    /** It leans back from GROW_END, comes down from SWING_START, and hits at IMPACT. */
    public static final int SWING_START = 46, IMPACT = 58;
    /** It fades from FADE_START and is gone at LIFETIME. */
    public static final int FADE_START = 78, LIFETIME = 98;
    /** How big the sword is (1 = Sandalphon's own 3-block size). */
    public static final double SCALE = 4.0;
    /** Where its grip is (the point it swings about): above your head and a little ahead, so its hilt isn't in your face. */
    public static final double[] PIVOT = {0, 4.0, 1.5};
    /** The blade, grip to tip (blocks): Sandalphon's model runs 40.2 pixels from the grip to the tip. */
    public static final double BLADE = 40.2 / 16 * SCALE;
    /** How far it leans back before coming down, and where it stops (degrees from straight up, forward positive): its tip
     *  comes down onto the ground about 11 blocks ahead. */
    public static final double LEAN_BACK = -18, STRIKE = 112;
    /** The trench: from START to LENGTH blocks ahead, this wide (radius) and this flat (y squash, more = flatter). */
    public static final double TRENCH_START = 4, TRENCH_LENGTH = 34, TRENCH_STEP = 2;
    public static final int TRENCH_RADIUS = 3;
    public static final double TRENCH_FLAT = 1.6;
    /** The trench tears outward from the blow: this many of its holes each tick, nearest first. */
    public static final int TRENCH_PER_TICK = 2;
    /** Everything within this distance of the trench's line is hit. */
    public static final double HIT_WIDTH = 3.5;

    /** The middle of the throne: behind you, on the ground. */
    public static final double[] THRONE = {0, 0, -2.6};
    /**
     * The throne's pieces: {width, height, depth} (blocks) and where each sits in the throne {right, up, ahead} (from where you
     * stood): the seat's cushion and base, the two halves of its back, the crest on top, the arms, the front posts, the step.
     */
    public static final double[][] PIECE_SIZE = {
            {1.5, 0.25, 1.3}, {1.7, 0.85, 1.5}, {0.85, 2.0, 0.3}, {0.85, 2.0, 0.3}, {1.3, 0.55, 0.3},
            {0.28, 0.35, 1.3}, {0.28, 0.35, 1.3}, {0.3, 0.9, 0.3}, {0.3, 0.9, 0.3}, {2.4, 0.25, 2.2}};
    public static final double[][] PIECE_HOME = {
            {0, 1.25, -2.55}, {0, 0.70, -2.55}, {-0.43, 2.25, -3.2}, {0.43, 2.25, -3.2}, {0, 3.5, -3.2},
            {-0.98, 1.45, -2.5}, {0.98, 1.45, -2.5}, {-0.98, 0.75, -1.95}, {0.98, 0.75, -1.95}, {0, 0.125, -2.5}};
    /** Where the pieces end up: in the sword, a little above its grip. */
    public static final double[] GATHER_POINT = {PIVOT[0], PIVOT[1] + 1.2, PIVOT[2]};
    /** How deep the throne starts under the ground (blocks): all of it, crest and all. And how hard it shakes (blocks). */
    static final double SUNK = 4.0, SHAKE = 0.07;

    /** When throne piece {@code i} breaks off and starts flying (they go one after another). */
    public static int pieceStart(int i) {
        return BURST + i % 4;
    }

    /** How far piece {@code i} has flown at tick {@code t} (0 = still in the throne, 1 = at the sword), eased. */
    static double flight(int i, double t) {
        double s = pieceStart(i);
        return t <= s ? 0 : t >= GATHER_TICKS ? 1 : SandalphonPose.heavy((t - s) / (GATHER_TICKS - s));
    }

    /**
     * Where throne piece {@code i} is at tick {@code t}: rising with the throne out of the ground, shaking as it's about to
     * burst, then thrown out and up and on a curve to the sword.
     */
    public static double[] piece(int i, double t) {
        double[] h = PIECE_HOME[i];
        double start = pieceStart(i);
        if (t < start) {
            double rise = SUNK * (1 - SandalphonPose.heavy(t / RISE_TICKS));
            // shaking harder until it bursts, stilled just as each piece breaks off (so it flies from where it was)
            double shake = t > RISE_TICKS ? SHAKE * Math.min(1, (t - RISE_TICKS) / (BURST - RISE_TICKS)) * Math.min(1, start - t) : 0;
            return new double[]{h[0] + shake * Math.sin(t * 2.7 + i * 1.3), h[1] - rise + shake * Math.sin(t * 3.1 + i * 2.1), h[2] + shake * Math.sin(t * 2.3 + i * 0.7)};
        }
        // out from the middle of the throne (pieces in its middle go out to the sides in turn) and up, then to the sword
        double ox = h[0] - THRONE[0], oz = h[2] - THRONE[2], len = Math.hypot(ox, oz);
        if (len < 0.3) {
            double a = Math.toRadians(i * 360.0 / PIECES + 30);
            ox = Math.sin(a);
            oz = Math.cos(a);
            len = 1;
        }
        double[] c = {h[0] + ox / len * 2.4, h[1] + 2.6, h[2] + oz / len * 2.4};
        double k = flight(i, t);
        double[] p = new double[3];
        for (int j = 0; j < 3; j++) p[j] = (1 - k) * (1 - k) * h[j] + 2 * k * (1 - k) * c[j] + k * k * GATHER_POINT[j];
        return p;
    }

    /** How big throne piece {@code i} is (0..1 of its size in the throne): whole, shrinking into the sword as it gets there. */
    public static double pieceScale(int i, double t) {
        if (t >= GATHER_TICKS) return 0;
        double s = pieceStart(i);
        double along = t <= s ? 0 : (t - s) / (GATHER_TICKS - s);
        return 1 - SandalphonPose.heavy((along - 0.6) / 0.4);
    }

    /** How a throne piece is turned (degrees): still in the throne, tumbling once it's thrown. */
    public static double pieceSpin(int i, double t) {
        double s = pieceStart(i);
        return t <= s ? 0 : ((t - s) * (14 + 3 * (i % 4))) % 360;
    }

    /** How big the sword is at tick t (0..1 of SCALE): it grows as the pieces arrive, and fades at the end. */
    public static double swordSize(double t) {
        if (t < GROW_START || t >= LIFETIME) return 0;
        double grow = SandalphonPose.heavy((t - GROW_START) / (GROW_END - GROW_START));
        double fade = t < FADE_START ? 1 : 1 - SandalphonPose.heavy((t - FADE_START) / (LIFETIME - FADE_START));
        return grow * fade;
    }

    /** Which way the sword points at tick t: degrees from straight up, toward ahead (it leans back, then comes down). */
    public static double swordAngle(double t) {
        if (t < GROW_END) return 0;
        if (t < SWING_START) return LEAN_BACK * SandalphonPose.heavy((t - GROW_END) / (SWING_START - GROW_END));
        if (t < IMPACT) return LEAN_BACK + (STRIKE - LEAN_BACK) * SandalphonPose.swingEase((t - SWING_START) / (double) (IMPACT - SWING_START));
        return STRIKE;
    }

    /**
     * A point of the timeline (blocks: right, up, ahead) as a GeckoLib bone's position (pixels), for {@link HalvanhelevModel}:
     * the model faces ahead along its -z with its right at +x, and GeckoLib draws a bone's x position the other way round.
     */
    public static float[] bonePosition(double[] p) {
        return new float[]{(float) (-p[0] * 16), (float) (p[1] * 16), (float) (-p[2] * 16)};
    }

    /** How the sword's bone is turned at tick {@code t} (radians about x): from straight up toward ahead (the model's -z). */
    public static float swordTurn(double t) {
        return (float) -Math.toRadians(swordAngle(t));
    }

    /** The tip of the sword at tick t (local space). */
    public static double[] tip(double t) {
        double a = Math.toRadians(swordAngle(t));
        return new double[]{PIVOT[0], PIVOT[1] + Math.cos(a) * BLADE, PIVOT[2] + Math.sin(a) * BLADE};
    }

    /** The middles of the holes that make the trench (local space), nearest first. */
    public static double[][] trench() {
        int n = (int) Math.floor((TRENCH_LENGTH - TRENCH_START) / TRENCH_STEP) + 1;
        double[][] out = new double[n][];
        for (int i = 0; i < n; i++) out[i] = new double[]{0, -1, TRENCH_START + i * TRENCH_STEP};
        return out;
    }

    /** The tick hole {@code i} of the trench (nearest first) is torn open: the blow's shockwave racing away from the sword. */
    public static int trenchTick(int i) {
        return IMPACT + i / TRENCH_PER_TICK;
    }

    /** Whether something at {@code p} (local space) is in the blow: ahead, along the trench, near its line. */
    public static boolean hits(double[] p) {
        if (p[2] < 1 || p[2] > TRENCH_LENGTH + HIT_WIDTH) return false;
        return Math.hypot(p[0], Math.max(0, p[1] - 3)) <= HIT_WIDTH && p[1] > -HIT_WIDTH;
    }

    /** A point from world space (relative to where you stood) to local space, for someone who faced {@code yawDeg}. */
    public static double[] toLocal(double dx, double dy, double dz, double yawDeg) {
        double y = Math.toRadians(yawDeg), fx = -Math.sin(y), fz = Math.cos(y);    // ahead, as the game counts yaw
        return new double[]{-(dx * fz - dz * fx), dy, dx * fx + dz * fz};
    }

    /** A point from local space to world space (relative to where you stood). */
    public static double[] toWorld(double[] p, double yawDeg) {
        double y = Math.toRadians(yawDeg), fx = -Math.sin(y), fz = Math.cos(y);
        double rx = -fz, rz = fx;                                                  // to your right
        return new double[]{p[0] * rx + p[2] * fx, p[1], p[0] * rz + p[2] * fz};
    }
}
