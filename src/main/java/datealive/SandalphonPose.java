package datealive;

/**
 * How Sandalphon is held in first person, like a gun in Timeless and Classics Zero: both of your arms on the grip, and the
 * sword moves by itself: breathing when idle, lowered when you switch to it, raised over your shoulder while charging (shaking
 * when full), carried low while sprinting. Attacks swing like in Better Combat: wound up behind your shoulder, cut across in
 * one wide arc, edge first, with your body turning into it, and attacks in a row make a combo (a slash, a reverse slash, a slam
 * from above). Each swing passes close to your eye, the way a real one does, so you see the edge.
 * Plain maths (no Minecraft), so it can be tested and previewed; {@link SandalphonFirstPerson} draws it.
 *
 * <p>View space: x right, y up, z toward you (the camera looks down -z), in blocks; hands are drawn with a 70° field of view.
 * The sword's own space is the item's: model pixel p is at (p - 8) / 16. An arm's own space is the player model's arm with its
 * pose zeroed: pixels / 16, the shoulder end at y = -2/16 and the hand end at y = 10/16.
 *
 * <p>Every pose only says where the main hand holds the grip, which way the blade points and how much of its flat (the side
 * with the glowing lines) you see: 0° = you look at its edge, 90° = at the flat. The blade is turned that way toward your eye
 * wherever it is, and the arms are worked out from the grip, so the hands stay on it in every frame.
 */
public final class SandalphonPose {
    private SandalphonPose() {}

    /** Where a part is drawn: view = translate(t) * rotate(q) * scale(s) * local. */
    public record Place(double tx, double ty, double tz, double qx, double qy, double qz, double qw, double sx, double sy, double sz) {
        /** A local point in view space. */
        public double[] apply(double x, double y, double z) {
            double[] r = rotate(qx, qy, qz, qw, x * sx, y * sy, z * sz);
            return new double[]{r[0] + tx, r[1] + ty, r[2] + tz};
        }

        /** The same placement, mirrored left to right (for left-handed players). */
        public Place mirrored() {
            return new Place(-tx, ty, tz, qx, -qy, -qz, qw, sx, sy, sz);
        }
    }

    /** One frame: the sword, the arm on the upper grip (your main arm) and the arm on the lower grip. */
    public record Frame(Place sword, Place mainArm, Place offArm) {}

    // ------------------------------------------------------------------------------------------------------------ the sword
    /** How big the sword is drawn (1 = its real 3-block size). */
    public static final double SWORD_SCALE = 0.50;
    /** Where the hands hold the grip, in model pixels (the grip runs from y -14.6 to -6.7, centred on x = z = 8). */
    public static final double MAIN_GRIP_Y = -8.2, OFF_GRIP_Y = -13.6;

    /** The middle of the blade (model pixels), where "how much of the flat you see" is measured. */
    static final double BLADE_MIDDLE_Y = 14.5;

    /**
     * A held pose (view space): the main hand's grip point, the blade's direction (pommel to tip), and how much of the flat you
     * see, in degrees (0 = its edge toward you, 90 = the flat toward you).
     */
    record Pose(double[] grip, double[] blade, double show, double[] face, double swinging) {
        /** A held pose: the flat faces the way {@code show} says, not swinging. Attacks also say which way the flat faces
         *  ({@code face}, so the edge leads) and how far into a swing it is ({@code swinging}, 0..1). */
        Pose(double[] grip, double[] blade, double show) {
            this(grip, blade, show, null, 0);
        }
    }

    /** Ready stance: held low just right of the middle, the blade rising to the upper right, its edge toward you (a little of
     *  the glow showing). */
    static final Pose IDLE = new Pose(v(0.18, -0.42, -0.88), v(0.30, 0.92, -0.28), 18);
    /** Charging: raised to the right shoulder, the blade standing up and leaning back, turned to show the glow building. */
    static final Pose CHARGED = new Pose(v(0.42, -0.27, -0.98), v(0.10, 1.0, 0.45), 55);
    /** Sprinting: carried low on the right, the blade pointing ahead and a little to the left, edge first. */
    static final Pose SPRINT = new Pose(v(0.32, -0.58, -0.75), v(-0.02, 0.30, -0.95), 20);

    // ------------------------------------------------------------------------------------------------------------ the attacks
    /** Attacks in a row make a combo of this many: a slash from right to left, a reverse slash back from left to right, a slam. */
    public static final int COMBO = 3;

    /**
     * One attack (view space). Wound up: where your hands are and which way the blade points. The hit, in the middle of the
     * swing: where your hands pass and which way the blade points. The blade turns from the wind-up through the hit by
     * {@code sweep} degrees in all, about one axis, so it cuts one clean arc; your hands pass the hit point on their way to
     * {@code endGrip}, where the follow-through ends.
     */
    record Attack(double[] windGrip, double[] windBlade, double[] hitGrip, double[] hitBlade, double[] endGrip, double sweep) {}

    static final Attack[] ATTACKS = {
            // slash: wound up behind your right shoulder, cut across in front of you and a little down, ending on your left
            new Attack(v(0.50, -0.10, -0.70), toward(20, -25), v(0.08, -0.40, -0.92), toward(40, 60), v(-0.42, -0.30, -0.84), 195),
            // reverse slash: wound up behind your left shoulder, cut back across to the right
            new Attack(v(-0.45, -0.10, -0.72), toward(160, -25), v(-0.02, -0.40, -0.92), toward(140, 60), v(0.46, -0.32, -0.82), 195),
            // slam: raised over your head, brought straight down in front of you onto what you're looking at
            new Attack(v(0.36, 0.12, -0.85), toward(85, -45), v(0.12, -0.36, -0.95), toward(90, 60), v(0.10, -0.40, -0.98), 120),
    };
    /** How far the heavy blade trails behind your hands (0..0.3): it lags as the swing gets going and catches up at the end. */
    static final double WRIST_LAG = 0.16;
    /** An attack's phases (0..1): the wind-up ends at WIND_END (a slow heave, then a hang at the top), the swing at SWING_END
     *  (it gets going slowly, is fastest around the hit, then its weight carries it on), then it comes back to rest. */
    static final double WIND_END = 0.32, SWING_END = 0.66;
    /** Below 1, the swing reaches full speed a little before its middle, so its weight carries it on over a longer follow-through. */
    static final double SWING_SHAPE = 0.9;
    /** How far the sword sinks on its way back to rest (blocks): its weight. */
    static final double SETTLE_DROP = 0.06;

    // ------------------------------------------------------------------------------------------------------------ the arms
    /** Where the arms come from (behind you, off screen): your main shoulder and the other one. */
    static final double[] MAIN_SHOULDER = v(0.48, -0.87, -0.03), OFF_SHOULDER = v(-0.22, -1.03, 0.0);
    /** The arms are drawn longer than they are, so they reach off screen (like in gun mods). */
    public static final double ARM_STRETCH = 1.6;
    /** The arms are drawn a bit thinner, so both fists fit on the grip. */
    public static final double ARM_WIDTH = 0.85;
    /** The point of the hand that closes around the grip (arm pixels; the hand end is at y = 10): the middle of the fist. */
    public static final double HAND_Y = 8.0;
    /** The angle between forearm and blade stays in this range (degrees), so the fist holds the grip from the side. */
    static final double MIN_GRIP_ANGLE = 55, MAX_GRIP_ANGLE = 100;
    /** While swinging, your wrists turn freely with the blow: the forearm-to-blade angle may be anywhere in this range. */
    static final double SWING_MIN_GRIP_ANGLE = 15, SWING_MAX_GRIP_ANGLE = 165;
    /** While swinging, your body turns with your hands, so your arms come up from just below them wherever they are (these
     *  are the shoulders' places with your hands at x = 0): the main arm from a little to the right, the other from a little
     *  to the left. */
    static final double[] SWING_MAIN_SHOULDER = v(0.22, -1.0, 0.0), SWING_OFF_SHOULDER = v(-0.10, -1.05, 0.0);

    // ------------------------------------------------------------------------------------------------------------ motion
    /** How far switching to the sword lowers it (equip 1 = all the way down). */
    static final double EQUIP_DROP = 0.75;

    /**
     * One frame.
     *
     * @param equip      0 = in your hands, 1 = lowered (switching items)
     * @param swing      the attack animation, 0..1 (0 = not swinging)
     * @param charge     the charge, 0..1 (1 = full)
     * @param time       ticks (with partial ticks) for the breathing and the shake
     * @param sprint     0..1, how much the sprint pose is blended in
     * @param leftHanded the main hand is the left one (everything is mirrored)
     * @param slim       slim (3-pixel) arms
     */
    public static Frame frame(double equip, double swing, double charge, double time, double sprint, boolean leftHanded, boolean slim) {
        return frame(equip, swing, 0, 0, charge, time, sprint, leftHanded, slim);
    }

    /**
     * One frame of attack number {@code combo} in the combo (0 = slash, 1 = reverse slash, 2 = slam; it repeats). If it followed
     * straight on from the attack before it, {@code chainedFrom} is how far through that one was (its wind-up starts from
     * there, so nothing jumps); 0 = it started from rest. See the other frame().
     */
    public static Frame frame(double equip, double swing, int combo, double chainedFrom, double charge, double time, double sprint,
                              boolean leftHanded, boolean slim) {
        equip = clamp01(equip);
        swing = clamp01(swing);
        chainedFrom = clamp01(chainedFrom);
        charge = clamp01(charge);
        sprint = clamp01(sprint);
        double raise = smooth(charge);

        Pose pose = blend(IDLE, SPRINT, smooth(sprint) * (1 - raise));
        pose = blend(pose, CHARGED, raise);
        if (swing > 0 && swing < 1 || swing == 0 && chainedFrom > 0) {      // (a chained attack is already under way at 0)
            Pose start = chainedFrom > 0 && chainedFrom < 1 ? attack(pose, pose, ATTACKS[Math.floorMod(combo - 1, COMBO)], chainedFrom) : pose;
            pose = attack(pose, start, ATTACKS[Math.floorMod(combo, COMBO)], swing);
        }

        double[] grip = pose.grip.clone();
        double[] blade = pose.blade.clone();
        // breathing
        grip[1] += 0.006 * Math.sin(time * 0.10);
        grip[0] += 0.003 * Math.sin(time * 0.05);
        blade[0] += 0.012 * Math.sin(time * 0.07);
        // a full charge makes the sword shake
        if (charge >= 1) {
            grip[0] += 0.0035 * Math.sin(time * 2.9);
            grip[1] += 0.0035 * Math.sin(time * 3.7 + 1.0);
        }
        // switching to it: rises from below
        double drop = smooth(equip);
        grip[1] -= EQUIP_DROP * drop;
        grip[2] += 0.10 * drop;
        blade = add(blade, v(0.0, -0.6 * drop, -0.6 * drop));

        double[][] r = basis(blade, pose.face != null ? pose.face : facing(grip, blade, pose.show));
        double s = SWORD_SCALE;
        double[] mainLocal = v(0, (MAIN_GRIP_Y - 8) / 16, 0), offLocal = v(0, (OFF_GRIP_Y - 8) / 16, 0);
        double[] t = sub(grip, mul(r, scale(mainLocal, s)));
        Place sword = place(t, r, s, s, s);
        double[] offGrip = add(t, mul(r, scale(offLocal, s)));

        // right-handed arms: the main arm is the right one (cube x -3..1, or -2..1 slim), the other the left (-1..3, or -1..2)
        // (while swinging, your shoulders follow your hands)
        double w = pose.swinging;
        double minAngle = MIN_GRIP_ANGLE + (SWING_MIN_GRIP_ANGLE - MIN_GRIP_ANGLE) * w, maxAngle = MAX_GRIP_ANGLE + (SWING_MAX_GRIP_ANGLE - MAX_GRIP_ANGLE) * w;
        double[] follow = v(grip[0], 0, 0);
        Place mainArm = arm(grip, lerp(MAIN_SHOULDER, add(SWING_MAIN_SHOULDER, follow), w), blade, slim ? -0.5 : -1.0, minAngle, maxAngle);
        Place offArm = arm(offGrip, lerp(OFF_SHOULDER, add(SWING_OFF_SHOULDER, follow), w), blade, slim ? 0.5 : 1.0, minAngle, maxAngle);
        Frame f = new Frame(sword, mainArm, offArm);
        return leftHanded ? new Frame(sword.mirrored(), mainArm.mirrored(), offArm.mirrored()) : f;
    }

    /** The glowing trail behind the blade: how many steps back it reaches, and how far apart they are (parts of the attack). */
    static final int TRAIL_STEPS = 12;
    static final double TRAIL_STEP = 0.012;
    /** Where the trail runs along the blade (model pixels): from here out to near the tip. */
    static final double TRAIL_INNER_Y = 4, TRAIL_TIP_Y = 31;
    /** The blade's tip moving this fast (blocks per whole attack) or faster leaves a full-bright trail; slower, a fainter one. */
    static final double TRAIL_FULL_SPEED = 9;

    /**
     * The glowing trail behind the blade while it swings: for each step back in time, the point near the tip, the point further
     * in (view space) and how bright the trail is there (0..1, fading with age, and with speed so it only streaks when the
     * blade is moving fast). Empty outside the swing. Same arguments as {@link #frame}, the breathing held still.
     */
    public static java.util.List<double[][]> trail(double equip, double swing, int combo, double chainedFrom, double charge, double time,
                                                   double sprint, boolean leftHanded, boolean slim) {
        java.util.List<double[][]> out = new java.util.ArrayList<>();
        if (!(swing >= WIND_END && swing <= SWING_END + 0.1)) return out;
        double[] lastTip = null;
        for (int j = 0; j <= TRAIL_STEPS; j++) {
            double s = swing - j * TRAIL_STEP;
            if (s < WIND_END) break;
            Frame f = frame(equip, s, combo, chainedFrom, charge, time, sprint, leftHanded, slim);
            double[] tip = swordPoint(f, 8, TRAIL_TIP_Y, 8), inner = swordPoint(f, 8, TRAIL_INNER_Y, 8);
            double speed = lastTip == null ? 0 : len(sub(lastTip, tip)) / TRAIL_STEP;
            out.add(new double[][]{tip, inner, {1 - (double) j / TRAIL_STEPS, speed}});
            lastTip = tip;
        }
        // brightness: fading with age, and with how fast the blade moved there (the first step takes the speed of the next)
        for (int j = 0; j < out.size(); j++) {
            double speed = out.get(Math.min(j + 1, out.size() - 1))[2][1];
            double[] b = out.get(j)[2];
            b[0] = b[0] * Math.min(1, speed / TRAIL_FULL_SPEED);
        }
        return out;
    }

    /** The world-space point of a sword pixel in this frame (for tests and the preview). */
    public static double[] swordPoint(Frame f, double px, double py, double pz) {
        return f.sword().apply((px - 8) / 16, (py - 8) / 16, (pz - 8) / 16);
    }

    /**
     * Which way the front flat faces for a blade held here: turned {@code show} degrees from edge-on toward your eye
     * (0 = the flat is side-on and you see the edge, 90 = the flat faces you).
     */
    static double[] facing(double[] grip, double[] blade, double show) {
        double[] b = norm(blade);
        double[] middle = add(grip, scale(b, (BLADE_MIDDLE_Y - MAIN_GRIP_Y) / 16 * SWORD_SCALE));
        double[] toEye = norm(scale(middle, -1));                         // your eye is at (0, 0, 0)
        double[] across = sub(toEye, scale(b, dot(toEye, b)));            // the line of sight, across the blade
        if (len(across) < 1e-6) across = sub(v(0, 0, 1), scale(b, b[2])); // pointing straight at you: any side will do
        across = norm(across);
        double[] side = norm(cross(b, across));                           // across the blade and across the line of sight
        double a = Math.toRadians(show);
        return add(scale(side, Math.cos(a)), scale(across, Math.sin(a)));
    }

    // ------------------------------------------------------------------------------------------------------------ internals
    /**
     * An attack: heaved back from {@code start} (slowly, then it hangs for a moment), swung (it gets going slowly, then its weight
     * carries it on), and brought back to {@code rest} (sinking a little). Each phase starts and ends gently, so the speed never
     * jumps, and slowly, because the sword is heavy.
     */
    static Pose attack(Pose rest, Pose start, Attack a, double s) {
        Pose wind = swingPose(a, 0, start);
        if (s < WIND_END) return mix(start, wind, heavy(s / WIND_END));
        if (s < SWING_END) return swingPose(a, swingEase((s - WIND_END) / (SWING_END - WIND_END)), start);
        double k = heavy((s - SWING_END) / (1 - SWING_END));
        Pose back = mix(swingPose(a, 1, start), rest, k);
        return new Pose(add(back.grip, v(0, -SETTLE_DROP * Math.sin(Math.PI * k), 0)), back.blade, back.show, back.face, back.swinging);
    }

    /**
     * The sword at point {@code e} (0..1) of the swing itself: the hands on a curve from the wind-up through the hit to the
     * end, the blade turning about one axis and trailing the hands a little (it catches up by the end), its edge leading (the
     * flat lies across the way it moves; whichever flat is nearer the way it faced in {@code start}).
     */
    static Pose swingPose(Attack a, double e, Pose start) {
        double[] axis = swingAxis(a);
        double[] blade = norm(turn(axis, a.sweep * bladeEase(e), norm(a.windBlade)));
        double[] face = flatAcross(blade, axis);
        // the flat that's nearer the way it faced as the attack began, so winding up never turns it over
        double[] startFace = start.face != null ? start.face : facing(start.grip, start.blade, start.show);
        double turnOver = shown(a.windGrip, a.windBlade, flatAcross(norm(a.windBlade), axis)) - shown(start.grip, start.blade, startFace);
        if (Math.abs(turnOver - 360 * Math.round(turnOver / 360)) > 90) face = scale(face, -1);
        double[] grip = through(a.windGrip, a.hitGrip, a.endGrip, angle(a.windBlade, a.hitBlade) / a.sweep, e);
        return new Pose(grip, blade, 0, face, 1);
    }

    /** How far through the swing itself at u (0..1): it gets going slowly, is fastest a little before the middle, and slows
     *  down over a long follow-through. */
    static double swingEase(double u) {
        return heavy(Math.pow(clamp01(u), SWING_SHAPE));
    }

    /** How far the blade has turned when your hands are {@code e} of the way through the swing (it trails them, then catches up). */
    static double bladeEase(double e) {
        return e - WRIST_LAG * Math.sin(Math.PI * e);
    }

    /**
     * When the blow of attack {@code combo} lands (0..1 of the attack): the moment the blade passes the hit, so a hit can be
     * timed with the swing.
     */
    public static double hitTime(int combo) {
        Attack a = ATTACKS[Math.floorMod(combo, COMBO)];
        double target = angle(a.windBlade, a.hitBlade) / a.sweep, lo = 0, hi = 1;
        for (int i = 0; i < 60; i++) {
            double m = (lo + hi) / 2;
            if (bladeEase(swingEase(m)) < target) lo = m; else hi = m;
        }
        return WIND_END + (lo + hi) / 2 * (SWING_END - WIND_END);
    }

    /** The axis the blade turns about in this attack (from the wind-up toward the hit). */
    static double[] swingAxis(Attack a) {
        return norm(cross(norm(a.windBlade), norm(a.hitBlade)));
    }

    /** The point at t (0..1) on a smooth curve from p0 to p2 that passes p1 at {@code t1}. */
    static double[] through(double[] p0, double[] p1, double[] p2, double t1, double t) {
        double[] c = scale(sub(sub(p1, scale(p0, (1 - t1) * (1 - t1))), scale(p2, t1 * t1)), 1 / (2 * t1 * (1 - t1)));
        return add(add(scale(p0, (1 - t) * (1 - t)), scale(c, 2 * t * (1 - t))), scale(p2, t * t));
    }

    /**
     * Part way (k) from one pose to another: the hands straight there, the blade turning evenly, and the flat turning evenly
     * from as much of it as you see in one to as much as you see in the other, the short way, so a sword going from edge-on to
     * edge-on stays edge-on. (Front and back of the blade are alike, so it may come out turned over, which looks the same.)
     */
    static Pose mix(Pose p, Pose q, double k) {
        double[] fp = p.face != null ? p.face : facing(p.grip, p.blade, p.show), fq = q.face != null ? q.face : facing(q.grip, q.blade, q.show);
        double sp = shown(p.grip, p.blade, fp), turn = shown(q.grip, q.blade, fq) - sp;
        turn -= 180 * Math.round(turn / 180);                              // the short way, front and back alike
        double[] grip = lerp(p.grip, q.grip, k), blade = slerp(norm(p.blade), norm(q.blade), k);
        return new Pose(grip, blade, p.show + (q.show - p.show) * k, facing(grip, blade, sp + turn * k), p.swinging + (q.swinging - p.swinging) * k);
    }

    /** How far this flat is turned from edge-on toward your eye (degrees, signed): the opposite of {@link #facing}. */
    static double shown(double[] grip, double[] blade, double[] face) {
        double[] side = facing(grip, blade, 0), across = facing(grip, blade, 90);
        return Math.toDegrees(Math.atan2(dot(face, across), dot(face, side)));
    }

    /** The flat lying across this axis (the edge leads the way the sword moves about it). */
    static double[] flatAcross(double[] blade, double[] axis) {
        double[] f = sub(axis, scale(blade, dot(axis, blade)));
        return len(f) < 1e-6 ? v(0, 0, 1) : norm(f);
    }

    /** A direction by where it points on the screen (degrees: 0 = right, 90 = up, 180 = left) and how far it leans away from
     *  you (degrees; negative = toward you). */
    static double[] toward(double screenDeg, double leanDeg) {
        double a = Math.toRadians(screenDeg), l = Math.toRadians(leanDeg);
        return v(Math.cos(a) * Math.cos(l), Math.sin(a) * Math.cos(l), -Math.sin(l));
    }

    /** The angle between two directions (degrees). */
    static double angle(double[] a, double[] b) {
        return Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, dot(norm(a), norm(b))))));
    }

    /** p turned {@code deg} degrees about the unit axis (right-handed). */
    static double[] turn(double[] axis, double deg, double[] p) {
        double a = Math.toRadians(deg), c = Math.cos(a), sn = Math.sin(a);
        double[] k = norm(axis);
        return add(add(scale(p, c), scale(cross(k, p), sn)), scale(k, dot(k, p) * (1 - c)));
    }

    /** Evenly from direction a to direction b (unit vectors). */
    static double[] slerp(double[] a, double[] b, double k) {
        double c = Math.max(-1, Math.min(1, dot(a, b))), th = Math.acos(c);
        if (th < 1e-4) return norm(lerp(a, b, k));
        if (Math.PI - th < 1e-3) {                                          // opposite: turn about any perpendicular
            double[] perp = norm(cross(a, Math.abs(a[0]) < 0.9 ? v(1, 0, 0) : v(0, 1, 0)));
            return turn(perp, Math.toDegrees(Math.PI * k), a);
        }
        double sn = Math.sin(th);
        return norm(add(scale(a, Math.sin((1 - k) * th) / sn), scale(b, Math.sin(k * th) / sn)));
    }

    /**
     * An arm reaching to a grip point from its shoulder. The forearm crosses the grip like a fist closed around a handle (the
     * grip runs through the fist from the thumb to the little finger), so the blade comes out of the side of the fist, never
     * out of its end: the angle between forearm and blade is kept between MIN_GRIP_ANGLE and MAX_GRIP_ANGLE, turning the arm
     * as little as needed. The thumb side is toward the blade.
     */
    static Place arm(double[] grip, double[] shoulder, double[] blade, double centreX, double minAngle, double maxAngle) {
        double[] b = norm(blade);
        double[] y = norm(sub(grip, shoulder));                     // local +y runs from the shoulder to the hand
        double c = dot(y, b);
        double lo = Math.cos(Math.toRadians(maxAngle)), hi = Math.cos(Math.toRadians(minAngle));
        if (c < lo || c > hi) {
            double[] across = sub(y, scale(b, c));
            if (len(across) < 1e-6) across = sub(v(0, -1, 0), scale(b, -b[1]));
            if (len(across) < 1e-6) across = sub(v(1, 0, 0), scale(b, b[0]));
            double k = Math.max(lo, Math.min(hi, c));
            y = norm(add(scale(b, k), scale(norm(across), Math.sqrt(1 - k * k))));
        }
        double[] thumb = sub(norm(blade), scale(y, dot(norm(blade), y)));
        if (len(thumb) < 1e-6) thumb = sub(v(0, 1, 0), scale(y, y[1]));
        double[] z = scale(norm(thumb), -1);                        // the arm's front (-z) is the thumb side
        double[] x = cross(y, z);
        double[][] r = {x, y, z};
        double[] hand = v(centreX / 16, HAND_Y / 16, 0);
        double[] t = sub(grip, mul(r, v(hand[0] * ARM_WIDTH, hand[1] * ARM_STRETCH, hand[2] * ARM_WIDTH)));
        return place(t, r, ARM_WIDTH, ARM_STRETCH, ARM_WIDTH);
    }

    /** An orthonormal basis: local +y along the blade, local +z (the front flat) toward the face direction. */
    static double[][] basis(double[] blade, double[] face) {
        double[] y = norm(blade);
        double[] z = sub(face, scale(y, dot(face, y)));
        if (len(z) < 1e-6) z = sub(v(0, 0, 1), scale(y, y[2]));
        z = norm(z);
        double[] x = cross(y, z);
        return new double[][]{x, y, z};
    }

    static Pose blend(Pose a, Pose b, double k) {
        if (k <= 0) return a;
        if (k >= 1) return b;
        return new Pose(lerp(a.grip, b.grip, k), norm(lerp(norm(a.blade), norm(b.blade), k)), a.show + (b.show - a.show) * k);
    }


    /** A placement from a rotation given as its three axes (the columns). */
    static Place place(double[] t, double[][] axes, double sx, double sy, double sz) {
        double[] q = quaternion(axes[0], axes[1], axes[2]);
        return new Place(t[0], t[1], t[2], q[0], q[1], q[2], q[3], sx, sy, sz);
    }

    /** Rotation matrix (columns x, y, z) to a unit quaternion (x, y, z, w). */
    static double[] quaternion(double[] cx, double[] cy, double[] cz) {
        double m00 = cx[0], m10 = cx[1], m20 = cx[2], m01 = cy[0], m11 = cy[1], m21 = cy[2], m02 = cz[0], m12 = cz[1], m22 = cz[2];
        double tr = m00 + m11 + m22, x, y, z, w;
        if (tr > 0) {
            double s = Math.sqrt(tr + 1.0) * 2;
            w = 0.25 * s; x = (m21 - m12) / s; y = (m02 - m20) / s; z = (m10 - m01) / s;
        } else if (m00 > m11 && m00 > m22) {
            double s = Math.sqrt(1.0 + m00 - m11 - m22) * 2;
            w = (m21 - m12) / s; x = 0.25 * s; y = (m01 + m10) / s; z = (m02 + m20) / s;
        } else if (m11 > m22) {
            double s = Math.sqrt(1.0 + m11 - m00 - m22) * 2;
            w = (m02 - m20) / s; x = (m01 + m10) / s; y = 0.25 * s; z = (m12 + m21) / s;
        } else {
            double s = Math.sqrt(1.0 + m22 - m00 - m11) * 2;
            w = (m10 - m01) / s; x = (m02 + m20) / s; y = (m12 + m21) / s; z = 0.25 * s;
        }
        double n = Math.sqrt(x * x + y * y + z * z + w * w);
        return new double[]{x / n, y / n, z / n, w / n};
    }

    /** Rotates (x, y, z) by the unit quaternion (qx, qy, qz, qw). */
    static double[] rotate(double qx, double qy, double qz, double qw, double x, double y, double z) {
        double tx = 2 * (qy * z - qz * y), ty = 2 * (qz * x - qx * z), tz = 2 * (qx * y - qy * x);
        return new double[]{x + qw * tx + (qy * tz - qz * ty), y + qw * ty + (qz * tx - qx * tz), z + qw * tz + (qx * ty - qy * tx)};
    }

    static double smooth(double x) { x = clamp01(x); return x * x * (3 - 2 * x); }
    /** Like smooth(), but slower to get going and to stop: a heavy thing moving. */
    static double heavy(double x) { x = clamp01(x); return x * x * x * (x * (6 * x - 15) + 10); }
    static float heavyF(float x) { return (float) heavy(x); }
    static double clamp01(double x) { return Double.isNaN(x) ? 0 : Math.max(0, Math.min(1, x)); }
    static double[] v(double x, double y, double z) { return new double[]{x, y, z}; }
    static double[] add(double[] a, double[] b) { return v(a[0] + b[0], a[1] + b[1], a[2] + b[2]); }
    static double[] sub(double[] a, double[] b) { return v(a[0] - b[0], a[1] - b[1], a[2] - b[2]); }
    static double[] scale(double[] a, double k) { return v(a[0] * k, a[1] * k, a[2] * k); }
    static double dot(double[] a, double[] b) { return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]; }
    static double len(double[] a) { return Math.sqrt(dot(a, a)); }
    static double[] norm(double[] a) { double l = len(a); return l < 1e-12 ? v(0, 1, 0) : scale(a, 1 / l); }
    static double[] cross(double[] a, double[] b) { return v(a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]); }
    static double[] lerp(double[] a, double[] b, double k) { return v(a[0] + (b[0] - a[0]) * k, a[1] + (b[1] - a[1]) * k, a[2] + (b[2] - a[2]) * k); }
    /** The rotation with these axes (columns) applied to p. */
    static double[] mul(double[][] axes, double[] p) {
        return v(axes[0][0] * p[0] + axes[1][0] * p[1] + axes[2][0] * p[2],
                axes[0][1] * p[0] + axes[1][1] * p[1] + axes[2][1] * p[2],
                axes[0][2] * p[0] + axes[1][2] * p[1] + axes[2][2] * p[2]);
    }
}
