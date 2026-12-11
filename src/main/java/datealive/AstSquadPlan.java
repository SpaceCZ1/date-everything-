package datealive;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;

/**
 * How an AST squad fights as a team. Plain Java (AstSquadService and AstSquadGoal do the Minecraft side).
 *
 * Roles: a Captain gives the orders, Snipers keep their distance, Bombardiers fire missile volleys at a target that
 * stands still, the Vanguard rushes in with a laser blade. They all focus one target and spread out in a circle around
 * it. Badly hurt members pull back to regroup. The Captain calls for backup once when the squad is losing. If the
 * Captain falls, the others may panic and flee. Elite wizards carry a Realizer territory (a shield).
 */
public final class AstSquadPlan {
    private AstSquadPlan() {}

    public enum Role {
        //            name         distance  fire ticks  warning ticks  health
        CAPTAIN("AST Captain", 12.0, 30, 15, 60),
        SNIPER("AST Sniper", 18.0, 40, 20, 40),
        BOMBARDIER("AST Bombardier", 14.0, 80, 30, 40),
        VANGUARD("AST Vanguard", 1.8, 20, 0, 50);

        public final String title;
        /** How far from the target it likes to fight. */
        public final double distance;
        /** Ticks between shots (or blade swings). */
        public final int fireTicks;
        /** Ticks of warning before a shot: a red aim line for snipers, a lock-on tone for bombardiers. */
        public final int warningTicks;
        public final int health;

        Role(String title, double distance, int fireTicks, int warningTicks, int health) {
            this.title = title;
            this.distance = distance;
            this.fireTicks = fireTicks;
            this.warningTicks = warningTicks;
            this.health = health;
        }

        public static Role of(String name) {
            for (Role r : values()) if (r.name().equals(name)) return r;
            return SNIPER;
        }
    }

    /** Below this part of their health, members pull back to regroup. */
    public static final float REGROUP_HEALTH = 0.3F;
    public static final int REGROUP_TICKS = 160;
    /** Chance each member flees when the Captain falls. */
    public static final int FLEE_CHANCE = 50;
    /** A bombardier only fires at a target that moved less than this in the last second. */
    public static final double STILL_DISTANCE = 1.5;
    /** Least ticks between two radio lines from the same squad. */
    public static final int CHATTER_TICKS = 70;
    /** The Realizer territory of elite members. */
    public static final float SHIELD_HP = 30.0F;
    public static final int SHIELD_RECHARGE_TICKS = 300;

    /**
     * Roles for a squad of n: one Captain, one Vanguard from 3 members on, the rest split between Snipers and
     * Bombardiers (about 2 to 1).
     */
    public static List<Role> roles(int n, IntUnaryOperator rnd) {
        List<Role> out = new ArrayList<>();
        if (n <= 0) return out;
        out.add(Role.CAPTAIN);
        if (n >= 3) out.add(Role.VANGUARD);
        while (out.size() < n) out.add(rnd.applyAsInt(3) == 0 ? Role.BOMBARDIER : Role.SNIPER);
        return out;
    }

    /** How many elite members (with a shield) a squad gets: the Captain from alert 80, one more at 95. */
    public static int elites(int alert) {
        return alert >= 95 ? 2 : alert >= 80 ? 1 : 0;
    }

    /**
     * Where member number `slot` of `count` should be, around a target at (tx, ty, tz). The ring turns slowly over time
     * (they circle), snipers fly higher than the rest. Returns {x, y, z}.
     */
    public static double[] position(int slot, int count, Role role, double tx, double ty, double tz, long time) {
        if (role == Role.VANGUARD) return new double[]{tx, ty, tz};
        double turn = (time % 2400) / 2400.0 * Math.PI * 2;                 // a full circle every two minutes
        double angle = turn + slot * (Math.PI * 2 / Math.max(1, count));
        double height = role == Role.SNIPER ? 8.0 : role == Role.BOMBARDIER ? 6.0 : 4.0;
        return new double[]{tx + Math.cos(angle) * role.distance, ty + height, tz + Math.sin(angle) * role.distance};
    }

    /** Where a hurt member regroups: next to the Captain, or straight away from the target if there is none. */
    public static double[] regroupPoint(double mx, double mz, double tx, double tz, double[] captain) {
        if (captain != null) return new double[]{captain[0], captain[1] + 2, captain[2]};
        double dx = mx - tx, dz = mz - tz, len = Math.max(0.001, Math.sqrt(dx * dx + dz * dz));
        return new double[]{tx + dx / len * 28, Double.NaN, tz + dz / len * 28};
    }

    /** The Captain calls for backup once, when half the squad is down. */
    public static boolean callBackup(int alive, int original, boolean called, boolean captainAlive) {
        return !called && captainAlive && original >= 2 && alive * 2 <= original && alive > 0;
    }

    /** How many come as backup. */
    public static int backupSize(int original) {
        return Math.max(1, Math.min(3, original / 2));
    }

    // =================================================================================================================
    // REALIZER TERRITORY (SHIELD)
    // =================================================================================================================

    public static final class Shield {
        private float hp;
        private long brokenAt = -1;
        private boolean recharged;

        public Shield(float hp) { this.hp = hp; }

        public float hp() { return hp; }
        public boolean up() { return hp > 0; }

        /** Takes a hit. Returns the damage that gets through to the wizard. */
        public float absorb(float amount, long now) {
            if (hp <= 0) return amount;
            float taken = Math.min(hp, amount);
            hp -= taken;
            if (hp <= 0) brokenAt = now;
            return amount - taken;
        }

        /** It comes back once, at half strength, a while after breaking. Returns true at the moment it comes back. */
        public boolean tick(long now) {
            if (hp > 0 || recharged || brokenAt < 0 || now - brokenAt < SHIELD_RECHARGE_TICKS) return false;
            recharged = true;
            hp = SHIELD_HP / 2;
            return true;
        }
    }

    // =================================================================================================================
    // RADIO CHATTER
    // =================================================================================================================

    public enum Call { ENGAGE, FOCUS, AIM, MISSILES, CHARGE, HIT, REGROUP, BACKUP, CAPTAIN_DOWN, SHIELD_UP, SHIELD_DOWN, CAPTURE, INTRUDER }

    public static final Map<Call, List<String>> LINES = Map.ofEntries(
            Map.entry(Call.ENGAGE, List.of("Target sighted! Surround her!", "All units, engage!", "Spread out, box her in!")),
            Map.entry(Call.FOCUS, List.of("Focus fire!", "Everyone on the same target!", "Don't let up!")),
            Map.entry(Call.AIM, List.of("Target locked.", "I've got the shot...", "Hold still...")),
            Map.entry(Call.MISSILES, List.of("Missiles away!", "Lock on! Firing!", "Fox two!")),
            Map.entry(Call.CHARGE, List.of("Moving in!", "Blade out, I'm going in!", "Close the distance!")),
            Map.entry(Call.HIT, List.of("I'm hit!", "Taking damage!", "Argh!")),
            Map.entry(Call.REGROUP, List.of("Falling back to regroup!", "Pulling back!", "Cover me, I need a moment!")),
            Map.entry(Call.BACKUP, List.of("We're losing people! Requesting backup!", "HQ, send reinforcements now!", "Backup, now!")),
            Map.entry(Call.CAPTAIN_DOWN, List.of("The Captain's down!", "Captain! ...Retreat, retreat!", "We lost the Captain!")),
            Map.entry(Call.SHIELD_UP, List.of("Territory up!", "Realizer territory, deploy!", "Shield's up!")),
            Map.entry(Call.SHIELD_DOWN, List.of("My territory's breaking!", "Shield down!", "I've lost my territory!")),
            Map.entry(Call.CAPTURE, List.of("She's weak! Containment field, now!", "Deploying containment!", "Got her! Hold the field!")),
            Map.entry(Call.INTRUDER, List.of("Intruder at the perimeter!", "Hostile approaching the camp!", "Someone's here! Weapons up!")));

    public static String line(Call call, IntUnaryOperator rnd) {
        List<String> lines = LINES.get(call);
        return lines.get(rnd.applyAsInt(lines.size()));
    }
}
