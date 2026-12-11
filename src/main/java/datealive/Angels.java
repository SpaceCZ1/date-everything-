package datealive;

/**
 * The angels that now appear in the spirits' skills instead of being held as weapons (GeckoLib models drawn by
 * {@link AngelRenderer}, the entity is {@link AngelEntity}): Gabriel's organ, Haniel's broom, Rasiel's book, Metatron's
 * floating cannons, the golden keyhole Michael's Key leaves on what it hits, and the dark forms: Satan's dark cannons and
 * Beelzebub's dark book. Where each one floats around its spirit (the cannons fly: they circle you, dart out to shoot and
 * gather behind you for a skill), which of its animations it plays when, and how a cannon aims. Plain Java (no Minecraft),
 * so it can be tested.
 */
public final class Angels {
    private Angels() {}

    /** Which way an angel faces: the way your body faces, the way you look, or its own way (the keyhole). */
    public enum Anchor { BODY, HEAD, FIXED }

    /** Something an angel does: its animation and how long it lasts (ticks). */
    public record Action(String name, int ticks) {}

    /**
     * Each angel: its model, textures and animations ({@code geo/entity/<id>.geo.json} and so on), which way it faces, how big
     * it's drawn, how long it takes to appear and to vanish (ticks), how long it stays after it last did something when nothing
     * keeps it out (ticks), its animation while it's just there, its animation while a toggle keeps it out, and what it can do.
     */
    public enum Kind {
        /** Gabriel's organ: an arc of pipes behind you. Out while a song plays; blasts for Rondo, Solo and Symphony. */
        ORGAN("gabriel_organ", Anchor.BODY, 1.0F, 16, 10, 50, "play", "play", new Action("blast", 16)),
        /** Haniel's broom, a round mirror at its head, beside you. Sweeps for Fairy Tale, shines when she copies or changes
         *  shape, and guards in front of you while Mirror Shield is on. */
        BROOM("haniel_broom", Anchor.BODY, 0.65F, 12, 10, 50, "idle", "guard", new Action("sweep", 20), new Action("shine", 20)),
        /** Rasiel's book, open before you with a rune circle round your feet. Reads (pages turning) for Omniscience and while
         *  Future Entry is on, writes for Manifest and Future Scribe. */
        BOOK("rasiel_book", Anchor.HEAD, 0.7F, 16, 12, 60, "read", "read", new Action("write", 20)),
        /** One of Metatron's cannons, out while "Summon Cannons" is on: circling you, darting out to shoot, gathering into an
         *  arc behind your shoulders for her skills ({@link #cannonAt}). */
        CANNON("metatron_cannon", Anchor.BODY, 1.0F, 12, 8, 0, "idle", "idle", new Action("fire", 8)),
        /** One of Satan's dark cannons (Metatron's dark form): flies and fires the same way, in black and crimson. */
        DARK_CANNON("satan_cannon", Anchor.BODY, 1.0F, 12, 8, 0, "idle", "idle", new Action("fire", 8)),
        /** Beelzebub's dark book (Rasiel's dark form): floats open before you, writing for Grimm Tale and Shadow Spawn. */
        DARK_BOOK("beelzebub_tome", Anchor.HEAD, 0.7F, 16, 12, 60, "read", "read", new Action("write", 20)),
        /** The keyhole Michael's Key leaves on what it hits: a golden lock that turns open and fades. */
        KEYHOLE("michael_keyhole", Anchor.FIXED, 0.7F, 0, 0, 0, "unlock", "unlock");

        public final String id;
        public final Anchor anchor;
        public final float scale;
        public final int appearTicks, vanishTicks, linger;
        public final String idle, held;
        final Action[] actions;

        Kind(String id, Anchor anchor, float scale, int appearTicks, int vanishTicks, int linger, String idle, String held, Action... actions) {
            this.id = id;
            this.anchor = anchor;
            this.scale = scale;
            this.appearTicks = appearTicks;
            this.vanishTicks = vanishTicks;
            this.linger = linger;
            this.idle = idle;
            this.held = held;
            this.actions = actions;
        }

        /** Its action with this name (-1 if it has none). */
        public int action(String name) {
            for (int i = 0; i < actions.length; i++) if (actions[i].name.equals(name)) return i;
            return -1;
        }

        public Action action(int i) {
            return i >= 0 && i < actions.length ? actions[i] : null;
        }

        public int actionCount() {
            return actions.length;
        }

        /** Its animation called {@code name}, as named in its animation file. */
        public String animation(String name) {
            return "animation." + id + "." + name;
        }

        /** Whether its animation {@code name} loops (the rest play once; vanishing holds its last frame). */
        public boolean loops(String name) {
            return this != KEYHOLE && (name.equals(idle) || name.equals(held));
        }

        /** Metatron's cannons and Satan's dark ones fly and fire ({@link MetatronCannons}). */
        public boolean cannon() {
            return this == CANNON || this == DARK_CANNON;
        }

        public static Kind of(int ordinal) {
            Kind[] all = values();
            return ordinal >= 0 && ordinal < all.length ? all[ordinal] : ORGAN;
        }
    }

    /** The keyhole lasts this long (ticks): its unlock animation. */
    public static final int KEYHOLE_TICKS = 20;
    /** How many cannons Metatron calls. */
    public static final int CANNONS = 6;

    // ================================================================================================================ placement
    /**
     * Where an angel floats, from your feet, in blocks: {to your right, up, ahead} (turned with you: {@link Halvanhelev#toWorld}).
     * The organ, the book and the keyhole are built around their origin; the broom stands at your right; the cannons float in an
     * arc behind your shoulders ({@code slot} of {@code count}), bobbing gently ({@code time} in ticks).
     */
    public static double[] offset(Kind k, int slot, int count, double time) {
        switch (k) {
            case BROOM:
                return new double[]{0.95, 0.8, 0.2};
            case CANNON:
            case DARK_CANNON: {
                double a = Math.toRadians(count <= 1 ? 0 : -70 + 140.0 * slot / (count - 1));
                double bob = 0.08 * Math.sin(time * 0.08 + slot * 1.3);
                return new double[]{1.45 * Math.sin(a), 1.45 + 1.0 * Math.cos(a) + bob, -0.6};
            }
            default:
                return new double[]{0, 0, 0};
        }
    }

    /** Where an angel is, relative to your feet, in world space, for someone facing {@code yawDeg}. */
    public static double[] place(Kind k, int slot, int count, double time, double yawDeg) {
        return Halvanhelev.toWorld(offset(k, slot, count, time), yawDeg);
    }

    // ================================================================================================================ animation
    /**
     * The animation an angel plays (its short name): vanishing, then an action in progress, then still appearing, else its
     * loop: {@code held} while a toggle keeps it out, else {@code idle}. Ages are in ticks: {@code age} since it appeared,
     * {@code vanishAge} since it began to vanish (negative: it isn't), {@code actionAge} since {@code action} began. An action
     * beats appearing, so one called up just for an action does it at once (the renderer pops it in, {@link #popIn}).
     */
    public static String animation(Kind k, double age, double vanishAge, int action, double actionAge, boolean held) {
        if (vanishAge >= 0) return k == Kind.KEYHOLE ? k.idle : "vanish";
        Action a = k.action(action);
        if (a != null && actionAge >= 0 && actionAge < a.ticks) return a.name;
        if (age < k.appearTicks) return "appear";
        return held ? k.held : k.idle;
    }

    /** A quick pop in over the first few ticks (on top of its appear animation), 0..1. */
    public static float popIn(double age) {
        double k = Math.max(0, Math.min(1, age / 4.0));
        return (float) (k * k * (3 - 2 * k));
    }

    // ================================================================================================================ cannons
    /**
     * The turn of a cannon's aim bone (radians: {about x, about y}) that points its muzzle along the world direction
     * (dx, dy, dz), for a cannon drawn facing {@code yawDeg}. The model's muzzle points to its -z; GeckoLib draws it turned
     * by 180 - yaw about the vertical, and a bone turned about y, then x.
     */
    public static float[] aim(double dx, double dy, double dz, double yawDeg) {
        double r = Math.toRadians(yawDeg - 180);
        double c = Math.cos(r), s = Math.sin(r);
        double mx = c * dx + s * dz, my = dy, mz = -s * dx + c * dz;
        double len = Math.sqrt(mx * mx + my * my + mz * mz);
        if (!(len > 1e-9)) return new float[]{0, 0};
        return new float[]{(float) Math.asin(Math.max(-1, Math.min(1, my / len))), (float) Math.atan2(-mx, -mz)};
    }

    // ================================================================================================================ flying cannons
    /** Circling: how far from you (blocks), and how fast (radians a tick). */
    public static final double CIRCLE_RADIUS = 2.0, CIRCLE_SPEED = 0.045;
    /** Gathering behind you for a skill (ticks to fly in), and flying back out to circle after it (ticks). */
    public static final int FORM_IN = 6, FORM_OUT = 10;
    /** A skill keeps them gathered this long (ticks). */
    public static final int FORM_HOLD = 40;
    /** A dart: flying out (ticks, it fires as it arrives), holding there, flying back. */
    public static final int DART_OUT = 8, DART_HOLD = 3, DART_BACK = 10;
    /** How far a cannon darts toward what it shoots: this much of the way, at most this far, stopping this short (blocks). */
    public static final double DART_SHARE = 0.45, DART_MAX = 5, DART_GAP = 2;

    static double smooth(double k) {
        k = Math.max(0, Math.min(1, k));
        return k * k * (3 - 2 * k);
    }

    /**
     * Circling you (from your feet, world space: it doesn't turn when you do): each cannon its own place round the circle,
     * swinging a little in and out and weaving up and down, at {@code t} (game ticks).
     */
    public static double[] circle(int slot, int count, double t) {
        double a = t * CIRCLE_SPEED + slot * 2 * Math.PI / Math.max(1, count);
        double r = CIRCLE_RADIUS + 0.25 * Math.sin(t * 0.07 + slot * 2.1);
        return new double[]{r * Math.cos(a), 1.6 + 0.55 * Math.sin(t * 0.06 + slot * 1.7), r * Math.sin(a)};
    }

    /** How gathered behind you (0 circling .. 1 in the arc): flying in over FORM_IN ticks from {@code from}, and back out over
     *  FORM_OUT ticks from {@code until}. */
    public static double formation(double now, double from, double until) {
        if (!(now >= from)) return 0;
        double in = smooth((now - from) / FORM_IN);
        if (now <= until) return in;
        double startOut = Math.min(1, Math.max(0, (until - from) / FORM_IN));
        return smooth(startOut) * (1 - smooth((now - until) / FORM_OUT));
    }

    /** How far out on a dart (0..1) for a shot at {@code fireAt}: out by the shot, a moment there, then back. */
    public static double dart(double now, double fireAt) {
        double s = now - fireAt;
        if (s < -DART_OUT || s > DART_HOLD + DART_BACK) return 0;
        if (s <= 0) return smooth((s + DART_OUT) / DART_OUT);
        if (s <= DART_HOLD) return 1;
        return 1 - smooth((s - DART_HOLD) / DART_BACK);
    }

    /** Where a dart takes a cannon from {@code base} toward {@code target}: part of the way, not too far, never too close. */
    public static double[] dartPoint(double[] base, double[] target) {
        double dx = target[0] - base[0], dy = target[1] - base[1], dz = target[2] - base[2];
        double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (!(d > 1e-9)) return base.clone();
        double go = Math.max(0, Math.min(Math.min(d * DART_SHARE, DART_MAX), d - DART_GAP));
        return new double[]{base[0] + dx / d * go, base[1] + dy / d * go, base[2] + dz / d * go};
    }

    /**
     * Where cannon {@code slot} is at {@code now} (game ticks), from your feet, world space: circling, or gathered in the arc
     * behind your shoulders (facing {@code yawDeg}) while a skill uses them, and darted out toward {@code target} (from your feet;
     * null: none) for a shot at {@code fireAt}. Gathering pulls a dart back in with it, so a gathered cannon is in the arc.
     */
    public static double[] cannonAt(int slot, int count, double now, double yawDeg, double formFrom, double formUntil, double fireAt, double[] target) {
        double[] c = circle(slot, count, now), a = place(Kind.CANNON, slot, count, now, yawDeg);
        double f = formation(now, formFrom, formUntil);
        double[] p = {c[0] + (a[0] - c[0]) * f, c[1] + (a[1] - c[1]) * f, c[2] + (a[2] - c[2]) * f};
        double k = target == null ? 0 : dart(now, fireAt) * (1 - f);
        if (k <= 0) return p;
        double[] q = dartPoint(p, target);
        return new double[]{p[0] + (q[0] - p[0]) * k, p[1] + (q[1] - p[1]) * k, p[2] + (q[2] - p[2]) * k};
    }

    /** When to start gathering ({@code from}) so a cannon now {@code current} of the way gathered carries on smoothly from there. */
    public static double gatherFrom(double now, double current) {
        double lo = 0, hi = 1, f = Math.max(0, Math.min(1, current));
        for (int i = 0; i < 40; i++) {
            double m = (lo + hi) / 2;
            if (smooth(m) < f) lo = m; else hi = m;
        }
        return now - (lo + hi) / 2 * FORM_IN;
    }

    /** How long until a cannon gathering since {@code formFrom} is all the way into the arc (ticks; 0 if it is). */
    public static int gatherWait(double now, double formFrom) {
        return (int) Math.max(0, Math.ceil(formFrom + FORM_IN - now - 1e-9));
    }

    /**
     * The skills that fire from the cannons, and whose cannons they are (null: not one of them). Cast while the cannons are out,
     * such a skill waits for them to gather behind you, and fires as they arrive ({@link MetatronCannons#waitForCannons}).
     */
    public static Kind cannonSkill(String ability) {
        if (ability == null) return null;
        switch (ability) {
            case "Kadour": case "Artelif": case "Shemesh": return Kind.CANNON;
            case "Despair Ray": case "Extirpation": return Kind.DARK_CANNON;
            default: return null;
        }
    }

    /** Which way a cannon flies at {@code now} (a unit vector; its nose points this way while it has nothing to aim at). */
    public static double[] heading(int slot, int count, double now, double yawDeg, double formFrom, double formUntil, double fireAt, double[] target) {
        double[] a = cannonAt(slot, count, now - 0.5, yawDeg, formFrom, formUntil, fireAt, target);
        double[] b = cannonAt(slot, count, now + 0.5, yawDeg, formFrom, formUntil, fireAt, target);
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], l = Math.sqrt(dx * dx + dy * dy + dz * dz);
        return l > 1e-9 ? new double[]{dx / l, dy / l, dz / l} : new double[]{0, 0, 1};
    }

    /** How far away a cannon looks for something to shoot (blocks). */
    public static final double CANNON_RANGE = 20;
    /** How often each cannon fires (ticks); they take turns. */
    public static final int CANNON_EVERY = 30;

    /** Whether cannon {@code slot} sets off on a dart this tick (they take turns, five ticks apart; it fires DART_OUT later). */
    public static boolean fires(long gameTime, int slot) {
        return Math.floorMod(gameTime + slot * 5L, CANNON_EVERY) == 0;
    }

    /** Which of the targets (nearest first) cannon {@code slot} shoots: they spread out over them. */
    public static int pick(int slot, int targets) {
        return targets <= 0 ? -1 : Math.floorMod(slot, targets);
    }

    /** One cannon's shot (times the power), weaker for Shido. (Once Satan was purified it's 10% stronger: SpiritCombatEvents.) */
    public static float cannonDamage(int power, boolean shido) {
        float d = 3.0F * Math.max(1, power);
        return shido ? d * 0.6F : d;
    }

    /** Reiryoku: calling the cannons, then keeping them out (per second). Halved for Shido (at least 1). */
    public static int cannonCost(int power, boolean shido) {
        return shido ? Math.max(1, 5 * power) : 10 * Math.max(1, power);
    }

    public static int cannonDrain(int power, boolean shido) {
        int d = Math.max(1, power);
        return shido ? Math.max(1, d / 2) : d;
    }
}
