package datealive;

/**
 * Riding Zadkiel, the giant frost rabbit Yoshino's puppet becomes ({@link ZadkielEntity}): what it costs, how hard and how far
 * it hits, and which things its claw and its frost breath reach. Plain Java (no Minecraft), so it can be tested.
 *
 * <p>Places are local to the rabbit, in blocks, as in {@link Halvanhelev#toLocal}: {to its right, up, ahead}.
 */
public final class ZadkielRide {
    private ZadkielRide() {}

    /** Where you sit: the height of the seat on its back (blocks above its feet, as the game counts a passenger's place). */
    public static final float SEAT = 2.05F;
    /** Its size (blocks). */
    public static final float WIDTH = 2.0F, HEIGHT = 2.3F;

    // ================================================================================================================ Reiryoku
    /** Calling it (right-click with the puppet), keeping it (each second you ride), a swipe, a breath. Halved for Shido. */
    public static int summonCost(int power, boolean shido) {
        return halved(15 * Math.max(1, power), shido);
    }

    public static int drain(int power, boolean shido) {
        return halved(Math.max(1, power), shido);
    }

    public static int clawCost(int power, boolean shido) {
        return halved(2 * Math.max(1, power), shido);
    }

    public static int breathCost(int power, boolean shido) {
        return halved(8 * Math.max(1, power), shido);
    }

    static int halved(int cost, boolean shido) {
        return shido ? Math.max(1, cost / 2) : cost;
    }

    /** It vanishes if no one rides it for this long (ticks): getting off sends it away. */
    public static final int UNRIDDEN_TICKS = 30;
    /** Vanishing takes this long (ticks): its animation. */
    public static final int VANISH_TICKS = 10;

    // ================================================================================================================ the claw
    /** The claw: how often (ticks; its animation is 12), how far it reaches, how wide (degrees either side), when it lands. */
    public static final int CLAW_COOLDOWN = 12;
    public static final double CLAW_REACH = 4.5, CLAW_HALF_ANGLE = 60;
    public static final int CLAW_HIT_TICK = 6;

    /** The swipe's damage (times the power), weaker for Shido. */
    public static float clawDamage(int power, boolean shido) {
        float d = 6.0F * Math.max(1, power);
        return shido ? d * 0.5F : d;
    }

    /** How long what it hits is frozen (ticks of the game's freezing) and slowed (ticks). */
    public static final int CLAW_FREEZE = 140, CLAW_SLOW = 60;

    /** Whether something at {@code p} (local to the rabbit, its feet) is in the swipe: ahead within reach, in the arc, at body height. */
    public static boolean clawHits(double[] p) {
        double flat = Math.hypot(p[0], p[2]);
        if (flat > CLAW_REACH + 0.5 || p[1] < -1.5 || p[1] > HEIGHT + 1.0) return false;
        if (flat < 1.2) return true;                                         // right under its paws
        return Math.toDegrees(Math.atan2(Math.abs(p[0]), p[2])) <= CLAW_HALF_ANGLE;
    }

    // ================================================================================================================ the breath
    /** The breath: how often (ticks), how long it blows (ticks), how far, how wide (degrees either side), how often it hurts. */
    public static final int BREATH_COOLDOWN = 40, BREATH_TICKS = 20, BREATH_HURT_EVERY = 4;
    public static final double BREATH_RANGE = 8, BREATH_HALF_ANGLE = 32;
    /** Its mouth, local to the rabbit: up and ahead (blocks). */
    public static final double[] MOUTH = {0, 2.0, 1.6};

    /** Each puff of the breath (every BREATH_HURT_EVERY ticks, times the power), weaker for Shido. */
    public static float breathDamage(int power, boolean shido) {
        float d = 1.5F * Math.max(1, power);
        return shido ? d * 0.5F : d;
    }

    /** How much freezing each puff adds (ticks of the game's freezing; past 140 the game starts to hurt it too). */
    public static final int BREATH_FREEZE = 30;

    /**
     * Whether something at offset (dx, dy, dz) from the mouth is in the cone of breath blown along the unit direction
     * (lx, ly, lz): within range and within the cone's angle (a little wider close up, so it can't slip past the mouth).
     */
    public static boolean inBreath(double dx, double dy, double dz, double lx, double ly, double lz) {
        double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (d > BREATH_RANGE) return false;
        if (d < 1.0) return true;
        double along = (dx * lx + dy * ly + dz * lz) / d;
        double cone = BREATH_HALF_ANGLE + 20 * Math.max(0, 1 - d / 3);
        return along >= Math.cos(Math.toRadians(cone));
    }

    // ================================================================================================================ moving
    /** A hop: how high it jumps for a jump bar filled to {@code scale} (0..1), as the horse's jump works. */
    public static double jumpPower(float scale) {
        float s = Math.max(0, Math.min(1, scale));
        return 0.55 + 0.55 * s;
    }

    /** The jump bar, from how long you held jump (the game's 0..100) to 0..1, as for a horse. */
    public static float jumpScale(int jumpPower) {
        if (jumpPower <= 0) return 0;
        return jumpPower >= 90 ? 1.0F : 0.4F + 0.4F * jumpPower / 90.0F;
    }

    /** What you're asking it to do from the saddle. */
    public enum Action { CLAW, BREATH }
}
