package datealive;

/**
 * How each spirit weapon attacks and is held. Plain Java (no Minecraft), so it can be tested; the client classes draw it.
 *
 * <p>The melee weapons swing in a combo of three heavy attacks (a slash, a reverse slash, a slam), each in the same three
 * phases as Sandalphon's ({@link SandalphonPose#WIND_END}, {@link SandalphonPose#SWING_END}): heaved back, swung, brought back.
 * Sandalphon has its own two-handed hold in first person ({@link SandalphonPose}); the others are drawn as the game draws them
 * in your hand, moved through their attacks by {@link #firstPerson}. In third person every melee weapon is held with both
 * hands and swung by {@link #arms}.
 *
 * <p>Michael's Key is the odd one out: it's held like a lance, pointing ahead, and each attack is a thrust that turns at the end
 * like a key in a lock ({@link #KEY_SWINGS}, {@link #KEY_ARMS}). Raphael's lance is held and thrust the same way, with a
 * twist instead of a turn ({@link #LANCE_SWINGS}, {@link #LANCE_ARMS}); each thrust sends a spiral of wind ahead ({@link LanceWind}).
 */
public enum SpiritWeaponStyle {
    /** Sandalphon. */
    GREATSWORD(24, true, 0.55F),
    /** Camael's and Michael's halberds: the slowest, widest swings. */
    HALBERD(26, true, 0.5F),
    /** Nahemah, Sandalphon's dark twin. */
    DARK_SWORD(22, true, 0.6F),
    /** Michael's Key: held pointing ahead, thrust and turned like a key in a lock. Quicker and lighter. */
    KEY(20, true, 0.9F),
    /** Raphael's lance: held like the Key, thrust with a twist; each thrust sends a spiral of wind ahead. The quickest. */
    LANCE(18, true, 1.1F),
    /** Zafkiel's pistol: aimed and fired, it kicks. */
    PISTOL(0, false, 0F),
    /** Zafkiel's musket: aimed and fired, it kicks harder. */
    MUSKET(0, false, 0F);

    /** How long one attack takes (ticks); 0 for the guns. */
    public final int ticks;
    /** Swung in a combo (melee); the guns fire instead. */
    public final boolean melee;
    /** The pitch of its whoosh (lower = heavier). */
    public final float whooshPitch;

    SpiritWeaponStyle(int ticks, boolean melee, float whooshPitch) {
        this.ticks = ticks;
        this.melee = melee;
        this.whooshPitch = whooshPitch;
    }

    /** Attacks in a row make a combo of this many. */
    public static final int COMBO = SandalphonPose.COMBO;

    /** When the blow of attack {@code combo} lands (0..1 of the attack). */
    public double hitTime(int combo) {
        if (this == GREATSWORD) return SandalphonPose.hitTime(combo);
        // the others pass their hit key halfway through the swing (see firstPerson)
        double lo = 0, hi = 1;
        for (int i = 0; i < 60; i++) {
            double m = (lo + hi) / 2;
            if (SandalphonPose.swingEase(m) < 0.5) lo = m; else hi = m;
        }
        return SandalphonPose.WIND_END + (lo + hi) / 2 * (SandalphonPose.SWING_END - SandalphonPose.WIND_END);
    }

    /** When the swing itself starts (0..1 of the attack): the whoosh. */
    public static double swingStart() {
        return SandalphonPose.WIND_END;
    }

    // ============================================================================================================ first person
    /**
     * A movement of the weapon in your hand (view space: x right, y up, z toward you, in blocks; turns in degrees, about x, then
     * y, then z, around your hand).
     */
    public record Move(double dx, double dy, double dz, double rx, double ry, double rz) {
        public static final Move NONE = new Move(0, 0, 0, 0, 0, 0);

        Move plus(Move o) { return new Move(dx + o.dx, dy + o.dy, dz + o.dz, rx + o.rx, ry + o.ry, rz + o.rz); }
        Move times(double k) { return new Move(dx * k, dy * k, dz * k, rx * k, ry * k, rz * k); }
        static Move lerp(Move a, Move b, double k) { return a.plus(b.plus(a.times(-1)).times(k)); }
        /** Moved further (k > 1) or less, turned the same. */
        Move reach(double k) { return new Move(dx * k, dy * k, dz * k, rx, ry, rz); }
    }

    /** One melee attack in first person: wound up, the hit (halfway through the swing), the end of the follow-through. */
    record Swing(Move wind, Move hit, Move end) {}

    /** The three attacks of a melee weapon held as the game holds it (right hand; the left hand is the mirror image). */
    static final Swing[] HELD_SWINGS = {
            // slash: raised up to your right, cut across to the left
            new Swing(new Move(-0.10, 0.20, -0.04, -8, 0, -22), new Move(-0.30, 0.0, -0.15, -40, 0, 45), new Move(-0.40, -0.06, -0.10, -38, 0, 88)),
            // reverse slash: raised over to your left, cut back across to the right
            new Swing(new Move(-0.42, 0.16, -0.04, -8, 0, 48), new Move(-0.14, 0.0, -0.15, -40, 0, -20), new Move(0.0, -0.04, -0.10, -36, 0, -62)),
            // slam: raised high, brought straight down in front of you
            new Swing(new Move(-0.20, 0.28, -0.04, 0, 0, 12), new Move(-0.25, -0.02, -0.18, -45, 0, 10), new Move(-0.25, -0.18, -0.12, -70, 0, 10)),
    };

    /**
     * Michael's Key held in first person: laid along your view by its model, then aimed from your hand toward the crosshair
     * (tipped up and in). Its attacks are added to this.
     */
    static final Move KEY_REST = new Move(0, 0.02, 0, 12.5, 13.3, 0);

    /**
     * The Key's three attacks in first person: drawn back, thrust along where it points (the hit), then turned like a key in a
     * lock (about its own length, since its model lies along your view and the turn about z is applied first).
     * A thrust turned right (clockwise), a thrust turned left, and a deeper lunge with a half turn.
     */
    static final Swing[] KEY_SWINGS = {
            new Swing(new Move(0.03, -0.04, 0.12, 6, 0, 0), new Move(-0.08, 0.06, -0.30, -2, 0, 0), new Move(-0.08, 0.06, -0.30, -2, 0, -90)),
            new Swing(new Move(0.05, -0.02, 0.12, 4, -4, 0), new Move(-0.06, 0.08, -0.30, 0, 0, 0), new Move(-0.06, 0.08, -0.30, 0, 0, 90)),
            new Swing(new Move(0.06, -0.08, 0.16, 10, 6, 0), new Move(-0.10, 0.08, -0.42, -4, -2, 0), new Move(-0.10, 0.08, -0.42, -4, -2, -180)),
    };

    /**
     * The lance's three attacks in first person, from the same rest as the Key (aimed at the crosshair): a thrust with a twist,
     * a second thrust from a little lower twisting back, then a deep lunge that spins it half round.
     */
    static final Swing[] LANCE_SWINGS = {
            new Swing(new Move(0.03, -0.03, 0.14, 4, 0, 0), new Move(-0.08, 0.07, -0.32, -2, 0, 0), new Move(-0.08, 0.07, -0.32, -2, 0, -30)),
            new Swing(new Move(0.05, -0.08, 0.12, 9, -3, 0), new Move(-0.07, 0.05, -0.32, 1, 0, 0), new Move(-0.07, 0.05, -0.32, 1, 0, 30)),
            new Swing(new Move(0.06, -0.06, 0.18, 8, 5, 0), new Move(-0.11, 0.09, -0.46, -4, -2, 0), new Move(-0.11, 0.09, -0.46, -4, -2, -180)),
    };

    /** Held like a lance and thrust (Michael's Key, Raphael's lance), not swung. */
    public boolean thrusts() {
        return this == KEY || this == LANCE;
    }

    /** The swings of this weapon in first person. */
    Swing[] swings() {
        return this == KEY ? KEY_SWINGS : this == LANCE ? LANCE_SWINGS : HELD_SWINGS;
    }

    /** How much heavier each weapon swings in first person (a bigger reach for the halberds). */
    double reach() {
        return this == HALBERD ? 1.15 : this == DARK_SWORD ? 0.95 : 1.0;
    }

    /**
     * Where a melee weapon (not Sandalphon, which has its own hold) is moved in first person at {@code swing} (0..1, 0 = not
     * attacking) of attack {@code combo}, chained on from the attack before it at {@code chainedFrom} (0 = from rest).
     */
    public Move firstPerson(double swing, int combo, double chainedFrom) {
        swing = SandalphonPose.clamp01(swing);
        Move rest = thrusts() ? KEY_REST : Move.NONE;
        if (!(swing > 0 && swing < 1) && !(swing == 0 && chainedFrom > 0)) return rest;
        Swing[] sw = swings();
        if (thrusts()) {
            Move start = chainedFrom > 0 && chainedFrom < 1 ? keyAttack(Move.NONE, sw[Math.floorMod(combo - 1, COMBO)], chainedFrom) : Move.NONE;
            return rest.plus(keyAttack(start, sw[Math.floorMod(combo, COMBO)], swing));
        }
        Move start = chainedFrom > 0 && chainedFrom < 1 ? heldAttack(Move.NONE, sw[Math.floorMod(combo - 1, COMBO)], chainedFrom) : Move.NONE;
        return heldAttack(start, sw[Math.floorMod(combo, COMBO)], swing).reach(reach());
    }

    /**
     * The Key's phases: drawn back, then (the swing) thrust straight to the hit in its first half and turned in its second, so
     * it never turns the wrong way first; then brought back, turning back.
     */
    static Move keyAttack(Move start, Swing a, double s) {
        double w = SandalphonPose.WIND_END, e = SandalphonPose.SWING_END;
        if (s < w) return Move.lerp(start, a.wind, SandalphonPose.heavy(s / w));
        if (s < e) {
            double k = SandalphonPose.swingEase((s - w) / (e - w));
            return k < 0.5 ? Move.lerp(a.wind, a.hit, SandalphonPose.heavy(k / 0.5)) : Move.lerp(a.hit, a.end, SandalphonPose.heavy((k - 0.5) / 0.5));
        }
        return Move.lerp(a.end, Move.NONE, SandalphonPose.heavy((s - e) / (1 - e)));
    }

    /** The same phases as Sandalphon's attacks: heaved back, swung through the hit, brought back sinking a little. */
    static Move heldAttack(Move start, Swing a, double s) {
        if (s < SandalphonPose.WIND_END) return Move.lerp(start, a.wind, SandalphonPose.heavy(s / SandalphonPose.WIND_END));
        if (s < SandalphonPose.SWING_END) {
            double e = SandalphonPose.swingEase((s - SandalphonPose.WIND_END) / (SandalphonPose.SWING_END - SandalphonPose.WIND_END));
            return through(a.wind, a.hit, a.end, e);
        }
        double k = SandalphonPose.heavy((s - SandalphonPose.SWING_END) / (1 - SandalphonPose.SWING_END));
        Move back = Move.lerp(a.end, Move.NONE, k);
        return back.plus(new Move(0, -SandalphonPose.SETTLE_DROP * Math.sin(Math.PI * k), 0, 0, 0, 0));
    }

    /** The point at e (0..1) on a smooth curve from a to c that passes b halfway. */
    static Move through(Move a, Move b, Move c, double e) {
        Move ctrl = b.times(2).plus(a.plus(c).times(-0.5));
        return a.times((1 - e) * (1 - e)).plus(ctrl.times(2 * e * (1 - e))).plus(c.times(e * e));
    }

    /** Carried while sprinting: a melee weapon over the shoulder, a gun lowered and turned in. */
    public Move sprint() {
        if (thrusts()) return new Move(0.04, -0.08, 0.06, -20, -6, 0);                       // its tip lowered
        return melee ? new Move(0.02, -0.06, 0.04, -12, 0, 18) : new Move(-0.06, -0.10, 0.06, -22, 38, 8);
    }

    /** Breathing while held still (ticks with partial ticks). */
    public static Move breathe(double time) {
        return new Move(0.003 * Math.sin(time * 0.05), 0.005 * Math.sin(time * 0.10), 0, 0.6 * Math.sin(time * 0.07), 0, 0);
    }

    // ============================================================================================================ guns
    /**
     * Aiming down the sights (sneaking): the gun comes in toward the middle of the screen and up, its muzzle turned forward onto
     * the crosshair (so a flat gun picture, drawn pointing to the upper right like a sword, is seen along its barrel).
     */
    public Move aim() {
        return this == MUSKET ? new Move(-0.40, 0.16, 0.10, -75, -20, 6) : this == PISTOL ? new Move(-0.40, 0.14, 0.08, -68, -20, 6) : Move.NONE;
    }

    /** How far the view zooms while aiming (field of view multiplier). */
    public float aimZoom() {
        return this == MUSKET ? 0.72F : this == PISTOL ? 0.88F : 1F;
    }

    /** How long a shot's kick lasts (ticks). */
    public int recoilTicks() {
        return this == MUSKET ? 9 : this == PISTOL ? 5 : 0;
    }

    /** How far the camera kicks up with each shot (degrees). */
    public float cameraKick() {
        return this == MUSKET ? 3.5F : this == PISTOL ? 1.2F : 0F;
    }

    /**
     * The gun's kick at {@code t} ticks after a shot, {@code aim} (0..1) of the way into aiming: it snaps back at once, then
     * settles back over recoilTicks. From the hip the gun jumps up; aimed, its muzzle flips up.
     */
    public Move recoil(double t, double aim) {
        int n = recoilTicks();
        if (n == 0 || !(t >= 0) || t >= n) return Move.NONE;
        double k = t < 1 ? t : 1 - SandalphonPose.heavy((t - 1) / (n - 1));     // up in one tick, then back down gently
        Move hip = this == MUSKET ? new Move(0, 0.05, 0.06, -10, 0, 0) : new Move(0, 0.03, 0.04, -7, 0, 0);
        Move aimed = this == MUSKET ? new Move(0, 0.02, 0.06, 9, 0, 0) : new Move(0, 0.012, 0.035, 6, 0, 0);
        return Move.lerp(hip, aimed, SandalphonPose.clamp01(aim)).times(k);
    }

    /**
     * Third person: how far a shot kicks the arms up (radians) {@code t} ticks after it: at once, then settling back over
     * recoilTicks, like the gun in first person.
     */
    public double armKick(double t) {
        int n = recoilTicks();
        if (n == 0 || !(t >= 0) || t >= n) return 0;
        double k = t < 1 ? t : 1 - SandalphonPose.heavy((t - 1) / (n - 1));
        return (this == MUSKET ? 0.42 : 0.28) * k;
    }

    // ============================================================================================================ third person
    /** The arms of the player model (radians, like the game's: x raises an arm forward, y swings it in, z out to the side),
     *  and how far the body turns. */
    public record Arms(double rightX, double rightY, double rightZ, double leftX, double leftY, double leftZ, double bodyY) {
        static Arms lerp(Arms a, Arms b, double k) {
            return new Arms(a.rightX + (b.rightX - a.rightX) * k, a.rightY + (b.rightY - a.rightY) * k, a.rightZ + (b.rightZ - a.rightZ) * k,
                    a.leftX + (b.leftX - a.leftX) * k, a.leftY + (b.leftY - a.leftY) * k, a.leftZ + (b.leftZ - a.leftZ) * k, a.bodyY + (b.bodyY - a.bodyY) * k);
        }

        /** On a smooth curve from a to c that passes b halfway. */
        static Arms through(Arms a, Arms b, Arms c, double e) {
            Arms ctrl = lerp(lerp(a, c, 0.5), b, 2);
            return lerp(lerp(a, ctrl, e), lerp(ctrl, c, e), e);
        }

        /** The same pose for a left-handed player. */
        public Arms mirrored() {
            return new Arms(leftX, -leftY, -leftZ, rightX, -rightY, -rightZ, -bodyY);
        }
    }

    /** Held ready with both hands (like a crossbow), before your looking up or down is added. */
    public static final Arms HOLD = new Arms(-1.47, -0.30, 0, -1.50, 0.60, 0, 0);

    /**
     * Third person: wound up, the hit, the end, for each attack (right-handed). Worked out so the sword's grip and blade go where
     * the first-person swing does: the slash from over your right shoulder across to your left, the reverse slash back from over
     * your left shoulder, the slam from over your head down ahead of you; your other hand stays on the grip, your body turns into it.
     */
    static final Arms[][] ATTACK_ARMS = {
            {new Arms(-3.16, -0.68, -0.15, -2.24, 1.15, 0, 0.45), new Arms(-1.62, -0.37, 0.90, -1.26, 1.07, 0, 0), new Arms(-1.44, -0.73, 0.90, -0.92, 1.45, 0, -0.50)},
            {new Arms(-3.28, 0.57, 0.46, -2.27, 1.38, 0, -0.45), new Arms(-1.10, 0.12, -0.90, -1.28, 0.95, 0, 0), new Arms(-1.14, 0.58, -0.90, -0.93, 1.10, 0, 0.50)},
            {new Arms(-3.32, -0.02, 0.23, -2.30, 1.60, 0, 0), new Arms(-0.88, 0.16, -0.90, -1.14, 1.00, 0, 0), new Arms(-0.60, 0.64, -0.90, -0.90, 1.23, 0, 0)},
    };

    /**
     * Michael's Key in third person, held like a lance: the right hand on its grip, the key along that arm (its model is laid
     * along the arm), pointing ahead; the left hand back on its bow. Worked out so the left hand stays on the bow
     * (within a few pixels) through each attack.
     */
    public static final Arms KEY_HOLD = new Arms(-1.40, -0.12, 0, -1.662, 1.027, 0, 0);

    /**
     * The Key's attacks in third person: drawn back (the right shoulder back), the thrust (the right shoulder forward, the
     * arms straight ahead), then turned: the right arm, pointing ahead, rolls about its own length, and the key with it.
     */
    static final Arms[][] KEY_ARMS = {
            {new Arms(-1.20, -0.30, 0, -1.518, 1.375, 0, 0.40), new Arms(-1.52, 0.02, 0, -1.704, 0.858, 0, -0.30), new Arms(-1.52, 0.02, -1.57, -1.631, 0.986, 0, -0.30)},
            {new Arms(-1.20, -0.30, 0, -1.518, 1.375, 0, 0.40), new Arms(-1.52, 0.02, 0, -1.704, 0.858, 0, -0.30), new Arms(-1.52, 0.02, 1.57, -1.498, 0.809, 0, -0.30)},
            {new Arms(-1.10, -0.35, 0, -1.399, 1.528, 0, 0.50), new Arms(-1.45, 0.05, 0, -1.663, 0.762, 0, -0.45), new Arms(-1.45, 0.05, -1.57, -1.617, 0.864, 0, -0.45)},
    };

    /** The lance's attacks in third person: the Key's thrusts, twisting a little instead of turning, the lunge spinning it. */
    static final Arms[][] LANCE_ARMS = {
            {KEY_ARMS[0][0], KEY_ARMS[0][1], new Arms(-1.52, 0.02, -0.52, -1.631, 0.986, 0, -0.30)},
            {KEY_ARMS[1][0], KEY_ARMS[1][1], new Arms(-1.52, 0.02, 0.52, -1.498, 0.809, 0, -0.30)},
            {KEY_ARMS[2][0], KEY_ARMS[2][1], new Arms(-1.45, 0.05, -1.57, -1.617, 0.864, 0, -0.45)},
    };

    /** How this weapon is held ready in third person. */
    public static Arms hold(SpiritWeaponStyle s) {
        return s != null && s.thrusts() ? KEY_HOLD : HOLD;
    }

    /** The arms in third person with this weapon (the Key thrusts and turns, the rest swing). */
    public static Arms arms(SpiritWeaponStyle s, double swing, int combo, double chainedFrom) {
        if (s == null || !s.thrusts()) return arms(swing, combo, chainedFrom);
        swing = SandalphonPose.clamp01(swing);
        if (!(swing > 0 && swing < 1) && !(swing == 0 && chainedFrom > 0)) return KEY_HOLD;
        Arms[][] keys = s == LANCE ? LANCE_ARMS : KEY_ARMS;
        Arms start = chainedFrom > 0 && chainedFrom < 1 ? keyArms(KEY_HOLD, keys[Math.floorMod(combo - 1, COMBO)], chainedFrom) : KEY_HOLD;
        return keyArms(start, keys[Math.floorMod(combo, COMBO)], swing);
    }

    /** The Key's arms in the same phases as its first person ({@link #keyAttack}). */
    static Arms keyArms(Arms start, Arms[] k, double s) {
        double w = SandalphonPose.WIND_END, e = SandalphonPose.SWING_END;
        if (s < w) return Arms.lerp(start, k[0], SandalphonPose.heavy(s / w));
        if (s < e) {
            double x = SandalphonPose.swingEase((s - w) / (e - w));
            return x < 0.5 ? Arms.lerp(k[0], k[1], SandalphonPose.heavy(x / 0.5)) : Arms.lerp(k[1], k[2], SandalphonPose.heavy((x - 0.5) / 0.5));
        }
        return Arms.lerp(k[2], KEY_HOLD, SandalphonPose.heavy((s - e) / (1 - e)));
    }

    /**
     * The arms in third person at {@code swing} of attack {@code combo} (chained on from the one before at {@code chainedFrom}),
     * and how much your looking up and down still moves them (1 when just holding it, less in the middle of a swing).
     */
    public static Arms arms(double swing, int combo, double chainedFrom) {
        swing = SandalphonPose.clamp01(swing);
        if (!(swing > 0 && swing < 1) && !(swing == 0 && chainedFrom > 0)) return HOLD;
        Arms start = chainedFrom > 0 && chainedFrom < 1 ? armsAttack(HOLD, ATTACK_ARMS[Math.floorMod(combo - 1, COMBO)], chainedFrom) : HOLD;
        return armsAttack(start, ATTACK_ARMS[Math.floorMod(combo, COMBO)], swing);
    }

    /** Charging Sandalphon's slash (right-click held): the sword is raised into the slash's wind-up, over your right shoulder,
     *  as the charge builds (0..1). */
    public static Arms chargeArms(double charge) {
        return Arms.lerp(HOLD, ATTACK_ARMS[0][0], SandalphonPose.heavy(charge));
    }

    /** How much of your looking up and down is added to the arms (0..1): all of it while holding, little mid-swing. */
    public static double lookFollow(double swing) {
        if (!(swing > 0 && swing < 1)) return 1;
        double w = SandalphonPose.WIND_END, e = SandalphonPose.SWING_END;
        if (swing < w) return 1 - 0.7 * SandalphonPose.heavy(swing / w);
        if (swing < e) return 0.3;
        return 0.3 + 0.7 * SandalphonPose.heavy((swing - e) / (1 - e));
    }

    static Arms armsAttack(Arms start, Arms[] keys, double s) {
        if (s < SandalphonPose.WIND_END) return Arms.lerp(start, keys[0], SandalphonPose.heavy(s / SandalphonPose.WIND_END));
        if (s < SandalphonPose.SWING_END) {
            double e = SandalphonPose.swingEase((s - SandalphonPose.WIND_END) / (SandalphonPose.SWING_END - SandalphonPose.WIND_END));
            return Arms.through(keys[0], keys[1], keys[2], e);
        }
        return Arms.lerp(keys[2], HOLD, SandalphonPose.heavy((s - SandalphonPose.SWING_END) / (1 - SandalphonPose.SWING_END)));
    }
}
