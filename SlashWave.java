package datealive;

/**
 * The shape of an Energy Slash: a glowing crescent that flies away from the sword, wide across the way the sword swung, its
 * middle bulging ahead of its tips. A charged one is twice the size, flies through the ground and cuts a trench along its way
 * (through anything in front of it, and a furrow into the ground below it).
 * Plain maths (no Minecraft), shared by the entity (the cut) and its renderer (the crescent).
 */
public final class SlashWave {
    private SlashWave() {}

    /** How long a charged slash keeps flying through things (ticks). At 3 blocks a tick that's 36 blocks. */
    public static final int CHARGED_LIFETIME = 12;
    /** The cut reaches this much above the glow (blocks), so what it leaves is tall enough to walk along. */
    static final double CUT_EXTRA_HEIGHT = 0.7;
    /** ...and this much below it, so even flying level from your eyes it carves a furrow into the ground under it. */
    static final double CUT_EXTRA_DEPTH = 1.6;
    /** How far the middle of the crescent is ahead of its tips, as a part of its half-width. */
    static final double BULGE = 0.35;

    /** The wave's directions: where it flies, across it (the way the sword swung, turned by the roll) and its height. */
    public record Frame(double[] forward, double[] right, double[] up) {}

    /**
     * The frame of a wave flying along {@code motion}, turned {@code rollDeg} degrees about that line (0 = level, the crescent
     * lies across the horizon; positive tips its right side up).
     */
    public static Frame frame(double[] motion, double rollDeg) {
        double[] f = norm(motion);
        if (len(motion) < 1e-9) f = new double[]{0, 0, 1};
        double[] right = cross(f, new double[]{0, 1, 0});
        if (len(right) < 1e-6) right = new double[]{1, 0, 0};       // flying straight up or down: any side will do
        right = norm(right);
        double[] up = norm(cross(right, f));
        double a = Math.toRadians(rollDeg), c = Math.cos(a), s = Math.sin(a);
        double[] r2 = add(scale(right, c), scale(up, s)), u2 = add(scale(up, c), scale(right, -s));
        return new Frame(f, r2, u2);
    }

    /** Half the crescent's width (blocks). */
    public static double halfWidth(boolean charged) {
        return charged ? 3.0 : 1.6;
    }

    /** Half the crescent's height in the middle (blocks); it thins to its tips. */
    public static double halfHeight(boolean charged) {
        return charged ? 1.0 : 0.55;
    }

    /** How far the crescent's middle line is ahead of its centre at {@code across} (-1 at one tip .. 1 at the other). */
    static double bulge(double across, boolean charged) {
        return BULGE * halfWidth(charged) * (0.5 - across * across);
    }

    /**
     * The crescent as a strip of {@code panels} panels, relative to the entity: for each of panels + 1 steps across it, the
     * point on its top edge and the point on its bottom edge ({x, y, z, u, v}, u across the texture, v = 0 at the top).
     */
    public static double[][] strip(Frame f, boolean charged, int panels) {
        double hw = halfWidth(charged), hh = halfHeight(charged);
        double[][] out = new double[2 * (panels + 1)][];
        for (int i = 0; i <= panels; i++) {
            double u = (double) i / panels, across = 2 * u - 1;
            double[] mid = add(scale(f.right, across * hw), scale(f.forward, bulge(across, charged)));
            for (int side = 0; side < 2; side++) {
                double[] p = add(mid, scale(f.up, side == 0 ? hh : -hh));
                out[2 * i + side] = new double[]{p[0], p[1], p[2], u, side};
            }
        }
        return out;
    }

    /**
     * Whether a block whose middle is at {@code rel} from the wave's centre is cut this tick: inside the crescent's outline
     * (an ellipse across the way it flies, reaching a little above the glow and well below it), along {@code depth} blocks of
     * its way (centred).
     */
    public static boolean cuts(Frame f, boolean charged, double[] rel, double depth) {
        double a = dot(rel, f.right), b = dot(rel, f.up), c = dot(rel, f.forward);
        double hw = halfWidth(charged), hh = halfHeight(charged) + (b >= 0 ? CUT_EXTRA_HEIGHT : CUT_EXTRA_DEPTH);
        double across = a / hw;
        if (across * across + (b / hh) * (b / hh) > 1) return false;
        return Math.abs(c - bulge(Math.max(-1, Math.min(1, across)), charged)) <= depth / 2;
    }

    /** The radius of the ball around the wave's centre that holds everything {@link #cuts} could cut. */
    public static int reach(boolean charged, double depth) {
        double hw = halfWidth(charged), hh = halfHeight(charged) + Math.max(CUT_EXTRA_HEIGHT, CUT_EXTRA_DEPTH);
        return (int) Math.ceil(Math.sqrt(hw * hw + hh * hh + Math.pow(depth / 2 + BULGE * hw, 2)) + 0.9);
    }

    static double dot(double[] a, double[] b) { return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]; }
    static double len(double[] a) { return Math.sqrt(dot(a, a)); }
    static double[] norm(double[] a) { double l = len(a); return l < 1e-12 ? new double[]{0, 0, 1} : scale(a, 1 / l); }
    static double[] scale(double[] a, double k) { return new double[]{a[0] * k, a[1] * k, a[2] * k}; }
    static double[] add(double[] a, double[] b) { return new double[]{a[0] + b[0], a[1] + b[1], a[2] + b[2]}; }
    static double[] cross(double[] a, double[] b) { return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]}; }
}
