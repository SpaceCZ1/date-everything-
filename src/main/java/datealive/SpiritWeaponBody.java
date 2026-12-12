package datealive;

/**
 * The whole player in third person while using the heavy spirit weapons: the arms ({@link SpiritWeaponStyle#arms} and the
 * ones below), and also the legs (a stance, a step into each blow), the body leaning into it, and everything above the hips
 * moved with that lean so it stays joined at the waist. Plain Java (no Minecraft): {@link SpiritWeaponAnimations} turns it
 * into the Player Animation Library's animations, and the tests check it.
 *
 * <p>Model space, as the game's player model: pixels, x to the player's left, y down, z toward their back; turns in radians,
 * the way the game turns a model part (x first, then y, then z). A part's shift is from where it usually is.
 */
public final class SpiritWeaponBody {
    private SpiritWeaponBody() {}

    /** One part of the player: its turn (radians) and how far it's moved from its usual place (pixels). */
    public record Part(double xRot, double yRot, double zRot, double x, double y, double z) {}

    /** The whole player. The head's turn is left alone (it's where you look); only its place moves. */
    public record Pose(Part torso, Part head, Part rightArm, Part leftArm, Part rightLeg, Part leftLeg) {}

    /**
     * How the lower body stands: how far the body leans forward from the hips (radians, back is negative), each leg swung
     * forward or back (radians like the game's legs: back is positive), and both feet set apart (radians, out to the sides).
     */
    public record Stance(double lean, double rightLeg, double leftLeg, double spread) {
        public static final Stance REST = new Stance(0, 0, 0, 0);

        static Stance lerp(Stance a, Stance b, double k) {
            return new Stance(a.lean + (b.lean - a.lean) * k, a.rightLeg + (b.rightLeg - a.rightLeg) * k,
                    a.leftLeg + (b.leftLeg - a.leftLeg) * k, a.spread + (b.spread - a.spread) * k);
        }

        Stance times(double k) {
            return new Stance(lean * k, rightLeg * k, leftLeg * k, spread * k);
        }

        /** On a smooth curve from a to c that passes b halfway (like the arms). */
        static Stance through(Stance a, Stance b, Stance c, double e) {
            Stance ctrl = lerp(lerp(a, c, 0.5), b, 2);
            return lerp(lerp(a, ctrl, e), lerp(ctrl, c, e), e);
        }
    }

    // ================================================================================================================ attacks
    /**
     * The stance through each attack (right-handed): wound up, the hit, the end, like {@link SpiritWeaponStyle#ATTACK_ARMS}.
     * The slash: weight back on the right foot with the sword over your right shoulder, then a step onto the left foot as it
     * cuts across. The reverse slash: the other way, stepping onto the right foot. The slam: up tall with your feet apart, then
     * down into a deep lunge as it comes down.
     */
    static final Stance[][] ATTACK_STANCE = {
            {new Stance(-0.06, 0.30, -0.10, 0.10), new Stance(0.16, 0.32, -0.36, 0.08), new Stance(0.12, 0.28, -0.32, 0.08)},
            {new Stance(-0.05, -0.12, 0.28, 0.10), new Stance(0.14, -0.34, 0.30, 0.08), new Stance(0.10, -0.30, 0.26, 0.08)},
            {new Stance(-0.14, 0.08, -0.08, 0.16), new Stance(0.26, 0.36, -0.40, 0.12), new Stance(0.22, 0.34, -0.38, 0.12)},
    };

    /**
     * Michael's Key: the weight back on the right foot as it's drawn back, then a lunge onto the left foot with the thrust,
     * held while it turns. The third is the deeper lunge.
     */
    static final Stance[][] KEY_STANCE = {
            {new Stance(-0.06, 0.24, -0.06, 0.08), new Stance(0.18, 0.34, -0.40, 0.08), new Stance(0.18, 0.34, -0.40, 0.08)},
            {new Stance(-0.06, 0.24, -0.06, 0.08), new Stance(0.18, 0.34, -0.40, 0.08), new Stance(0.18, 0.34, -0.40, 0.08)},
            {new Stance(-0.10, 0.30, -0.04, 0.10), new Stance(0.28, 0.44, -0.52, 0.10), new Stance(0.28, 0.44, -0.52, 0.10)},
    };

    /** How big each weapon's stance is: the halberds' widest, Nahemah's lightest. */
    static double weight(SpiritWeaponStyle s) {
        return s == SpiritWeaponStyle.HALBERD ? 1.15 : s == SpiritWeaponStyle.DARK_SWORD ? 0.85 : 1.0;
    }

    /** The stance at {@code swing} (0..1) of attack {@code combo} with this weapon, in the same phases as the arms. */
    public static Stance stance(SpiritWeaponStyle s, int combo, double swing) {
        swing = SandalphonPose.clamp01(swing);
        if (!(swing > 0 && swing < 1)) return Stance.REST;
        Stance[] k = (s.thrusts() ? KEY_STANCE : ATTACK_STANCE)[Math.floorMod(combo, SpiritWeaponStyle.COMBO)];
        return phases(Stance.REST, k, swing).times(weight(s));
    }

    /** Wound up, swung through the hit to the end, brought back to rest: Sandalphon's phases. */
    static Stance phases(Stance start, Stance[] k, double s) {
        double w = SandalphonPose.WIND_END, e = SandalphonPose.SWING_END;
        if (s < w) return Stance.lerp(start, k[0], SandalphonPose.heavy(s / w));
        if (s < e) return Stance.through(k[0], k[1], k[2], SandalphonPose.swingEase((s - w) / (e - w)));
        return Stance.lerp(k[2], Stance.REST, SandalphonPose.heavy((s - e) / (1 - e)));
    }

    /** The whole player at {@code swing} of attack {@code combo} with this weapon (started from rest). */
    public static Pose attack(SpiritWeaponStyle s, int combo, double swing) {
        return pose(SpiritWeaponStyle.arms(s, swing, combo, 0), stance(s, combo, swing));
    }

    // ================================================================================================================ charged slash
    /** Letting the charged slash go takes this long (ticks): the slash's swing from where it's wound up (the charging pose). */
    public static final int RELEASE_TICKS = (int) Math.round((1 - SandalphonPose.WIND_END) * SpiritWeaponStyle.GREATSWORD.ticks);

    /** Charging: the slash's wind-up, held, weight back on the right foot. Letting go: a deep lunge onto the left foot. */
    static final Stance CHARGE_STANCE = new Stance(-0.10, 0.34, -0.16, 0.10);
    static final Stance[] RELEASE_STANCE = {CHARGE_STANCE, new Stance(0.28, 0.42, -0.48, 0.10), new Stance(0.22, 0.40, -0.44, 0.10)};

    /** How far through the slash letting go is after {@code t} ticks: from the end of its wind-up to its end. */
    public static double releaseSwing(double t) {
        double k = SandalphonPose.clamp01(t / RELEASE_TICKS);
        return SandalphonPose.WIND_END + (1 - SandalphonPose.WIND_END) * k;
    }

    /** The arms {@code t} ticks after letting a charged slash go (0 = the charging pose; then the slash, then held ready). */
    public static SpiritWeaponStyle.Arms releaseArms(double t) {
        if (!(t > 0)) return SpiritWeaponStyle.chargeArms(1);
        if (t >= RELEASE_TICKS) return SpiritWeaponStyle.HOLD;
        return SpiritWeaponStyle.armsAttack(SpiritWeaponStyle.HOLD, SpiritWeaponStyle.ATTACK_ARMS[0], releaseSwing(t));
    }

    /** The whole player {@code t} ticks after letting a charged slash go. */
    public static Pose release(double t) {
        Stance st;
        if (!(t > 0)) st = CHARGE_STANCE;
        else if (t >= RELEASE_TICKS) st = Stance.REST;
        else {
            Stance[] k = RELEASE_STANCE;
            double s = releaseSwing(t), w = SandalphonPose.WIND_END, e = SandalphonPose.SWING_END;
            st = s < e ? Stance.through(k[0], k[1], k[2], SandalphonPose.swingEase((s - w) / (e - w)))
                    : Stance.lerp(k[2], Stance.REST, SandalphonPose.heavy((s - e) / (1 - e)));
        }
        return pose(releaseArms(t), st);
    }

    // ================================================================================================================ Halvanhelev
    /**
     * Casting Halvanhelev, both hands on the grip and the blade along the giant sword above you: {degrees from straight up
     * (forward positive), right arm x, y, z, left arm x, y, z}, every 10 degrees. Worked out like {@link SpiritWeaponStyle#ATTACK_ARMS}
     * (the grip goes round your shoulders a little ahead of the blade, the other hand stays on the grip).
     */
    static final double[][] CAST_ARMS = {
            {-20, -2.654, -0.362, 0.156, -2.148, 1.165, 0},
            {-10, -2.487, -0.400, 0.088, -2.068, 1.083, 0},
            {0, -2.315, -0.426, 0.011, -1.980, 1.019, 0},
            {10, -2.141, -0.438, -0.073, -1.885, 0.970, 0},
            {20, -1.966, -0.435, -0.160, -1.787, 0.935, 0},
            {30, -1.792, -0.416, -0.248, -1.686, 0.914, 0},
            {40, -1.624, -0.382, -0.334, -1.585, 0.904, 0},
            {50, -1.461, -0.334, -0.416, -1.483, 0.907, 0},
            {60, -1.307, -0.271, -0.491, -1.383, 0.920, 0},
            {70, -1.161, -0.194, -0.560, -1.286, 0.945, 0},
            {80, -1.025, -0.103, -0.620, -1.194, 0.981, 0},
            {90, -0.899, 0.002, -0.672, -1.107, 1.029, 0},
            {100, -0.782, 0.119, -0.714, -1.028, 1.089, 0},
            {110, -0.674, 0.248, -0.746, -0.958, 1.160, 0},
            {120, -0.572, 0.389, -0.766, -0.898, 1.242, 0},
    };

    /** The arms held up along a sword pointing {@code angle} degrees from straight up (forward positive). */
    static SpiritWeaponStyle.Arms castArmsAt(double angle) {
        double[][] t = CAST_ARMS;
        double a = Math.max(t[0][0], Math.min(t[t.length - 1][0], angle));
        int i = Math.min(t.length - 2, (int) Math.floor((a - t[0][0]) / 10));
        double k = (a - t[i][0]) / (t[i + 1][0] - t[i][0]);
        double[] p = t[i], q = t[i + 1];
        double[] r = new double[6];
        for (int j = 0; j < 6; j++) r[j] = p[j + 1] + (q[j + 1] - p[j + 1]) * k;
        return new SpiritWeaponStyle.Arms(r[0], r[1], r[2], r[3], r[4], r[5], 0);
    }

    /** The cast takes this long (ticks): reaching up as the throne breaks apart, holding the giant sword, the blow, and back. */
    public static final int CAST_RAISE = 14, CAST_RETURN = 14;
    public static final int CAST_TICKS = Halvanhelev.FADE_START + CAST_RETURN;

    /** The arms {@code t} ticks into casting Halvanhelev: they follow the giant sword (it's swung with your own swing). */
    public static SpiritWeaponStyle.Arms castArms(double t) {
        if (!(t > 0) || t >= CAST_TICKS) return SpiritWeaponStyle.HOLD;
        SpiritWeaponStyle.Arms held = castArmsAt(Halvanhelev.swordAngle(Math.min(t, Halvanhelev.IMPACT)));
        if (t < CAST_RAISE) return SpiritWeaponStyle.Arms.lerp(SpiritWeaponStyle.HOLD, held, SandalphonPose.heavy(t / CAST_RAISE));
        if (t < Halvanhelev.FADE_START) return held;
        return SpiritWeaponStyle.Arms.lerp(held, SpiritWeaponStyle.HOLD, SandalphonPose.heavy((t - Halvanhelev.FADE_START) / CAST_RETURN));
    }

    /** Casting: braced with your feet apart looking up, leaning back with the sword, then a deep lunge as it comes down. */
    static final Stance CAST_UP = new Stance(-0.08, 0.06, -0.06, 0.15);
    static final Stance CAST_BACK = new Stance(-0.16, 0.12, -0.10, 0.15);
    static final Stance CAST_STRIKE = new Stance(0.30, 0.38, -0.44, 0.12);

    /** The stance {@code t} ticks into casting Halvanhelev. */
    public static Stance castStance(double t) {
        if (!(t > 0) || t >= CAST_TICKS) return Stance.REST;
        if (t < CAST_RAISE) return Stance.lerp(Stance.REST, CAST_UP, SandalphonPose.heavy(t / CAST_RAISE));
        if (t < Halvanhelev.GROW_END) return CAST_UP;
        if (t < Halvanhelev.SWING_START) return Stance.lerp(CAST_UP, CAST_BACK, SandalphonPose.heavy((t - Halvanhelev.GROW_END) / (double) (Halvanhelev.SWING_START - Halvanhelev.GROW_END)));
        if (t < Halvanhelev.IMPACT) return Stance.lerp(CAST_BACK, CAST_STRIKE, SandalphonPose.swingEase((t - Halvanhelev.SWING_START) / (double) (Halvanhelev.IMPACT - Halvanhelev.SWING_START)));
        if (t < Halvanhelev.FADE_START) {
            // the blow lands: a jolt down into the lunge, settling back
            double j = (t - Halvanhelev.IMPACT) / 6.0;
            return j < 1 ? Stance.lerp(CAST_STRIKE, new Stance(CAST_STRIKE.lean + 0.06, CAST_STRIKE.rightLeg, CAST_STRIKE.leftLeg, CAST_STRIKE.spread), Math.sin(Math.PI * j)) : CAST_STRIKE;
        }
        return Stance.lerp(CAST_STRIKE, Stance.REST, SandalphonPose.heavy((t - Halvanhelev.FADE_START) / CAST_RETURN));
    }

    /** The whole player {@code t} ticks into casting Halvanhelev. */
    public static Pose cast(double t) {
        return pose(castArms(t), castStance(t));
    }

    // ================================================================================================================ the body
    /** The legs turn this much with the body's twist. */
    static final double LEG_TWIST = 0.25;

    /**
     * The whole player from its arms (with the body's twist) and stance. Everything is lowered until the lower foot touches the
     * ground (straight legs set apart or swung reach less far down), the body leans forward from the hips, and the head and shoulders
     * move with the top of the body, so nothing comes apart.
     */
    public static Pose pose(SpiritWeaponStyle.Arms a, Stance st) {
        double b = a.bodyY(), lean = st.lean(), twist = LEG_TWIST * b;
        double drop = 12 - Math.max(footDown(st.rightLeg(), twist, st.spread()), footDown(st.leftLeg(), twist, -st.spread()));
        double sl = Math.sin(lean), cl = Math.cos(lean), sb = Math.sin(b), cb = Math.cos(b);
        // the top of the body (the neck) moves so the hips stay where they were (lowered with the legs)
        double nx = -12 * sl * sb, ny = drop + 12 - 12 * cl, nz = -12 * sl * cb;
        Part torso = new Part(lean, b, 0, nx, ny, nz);
        Part head = new Part(0, 0, 0, nx, ny, nz);
        Part rightArm = new Part(a.rightX(), a.rightY() + b, a.rightZ(), nx + shoulderX(-5, b, sl) + 5, ny + 2 * cl - 2, nz + shoulderZ(-5, b, sl));
        Part leftArm = new Part(a.leftX(), a.leftY() + b, a.leftZ(), nx + shoulderX(5, b, sl) - 5, ny + 2 * cl - 2, nz + shoulderZ(5, b, sl));
        Part rightLeg = new Part(st.rightLeg(), twist, st.spread(), 0, drop, 0);
        Part leftLeg = new Part(st.leftLeg(), twist, -st.spread(), 0, drop, 0);
        return new Pose(torso, head, rightArm, leftArm, rightLeg, leftLeg);
    }

    /** How far down a leg (12 long) reaches from the hip once turned like a model part (x, then y, then z). */
    static double footDown(double xRot, double yRot, double zRot) {
        return 12 * (Math.sin(xRot) * Math.sin(yRot) * Math.sin(zRot) + Math.cos(xRot) * Math.cos(zRot));
    }

    /** Where a shoulder (x = -5 right, 5 left; 2 below the neck) is once the body twists by b and leans (sin of the lean). */
    static double shoulderX(double x, double b, double sinLean) {
        return x * Math.cos(b) + 2 * sinLean * Math.sin(b);
    }

    static double shoulderZ(double x, double b, double sinLean) {
        return -x * Math.sin(b) + 2 * sinLean * Math.cos(b);
    }
}
