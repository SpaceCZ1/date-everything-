package datealive;

/**
 * How much attention one player has drawn from the AST (0-100). Plain Java, so it can be tested on its own.
 *
 * Spirit activity raises it: transforming, using spirit powers, sealing a spirit, being near a spacequake or a Demon
 * King, killing AST soldiers. It goes down a little every minute. At the raid threshold the AST send a strike team
 * after your sealed spirits; how the raid ends lowers it again.
 */
public final class AstAlert {
    public static final int MAX = 100;
    /** The first warning: the AST have noticed you. */
    public static final int WATCH = 40;
    /** Spirit powers count once per use, but at most this much per minute. */
    public static final int ABILITY_CAP_PER_MINUTE = 6;

    public enum Cause {
        TRANSFORM(4), ABILITY(1), SEAL(10), SPACEQUAKE(15), DEMON_KING(20), AST_KILLED(3);

        public final int amount;

        Cause(int amount) { this.amount = amount; }
    }

    /** What a raid can end with, and how much alert it takes away. */
    public enum Outcome {
        WON(40), ESCAPED(15), LOST(30), CALLED_OFF(10), CAPTURED(30);

        public final int drop;

        Outcome(int drop) { this.drop = drop; }
    }

    /** enabled: raids happen at all; raidThreshold: alert that sends a team; raidCooldownTicks: least time between raids. */
    public record Rules(boolean enabled, int raidThreshold, int decayPerMinute, int raidCooldownTicks, int raidTicks) {
        public static final Rules DEFAULT = new Rules(true, 70, 1, 20 * 1200, 5 * 1200);
    }

    private int level;
    private long lastRaid;
    private long abilityMinute = -1;
    private int abilityThisMinute;
    /** What a scaled raise left over (1 ability use at 60% raises nothing, the next ones add up). Not saved. */
    private double carry;

    public AstAlert() {}

    public AstAlert(int level, long lastRaid) {
        this.level = clamp(level);
        this.lastRaid = lastRaid;
    }

    public int level() { return level; }
    public long lastRaid() { return lastRaid; }

    /**
     * Raises the alert. Returns the line it crossed (WATCH or the raid threshold), or 0 if it crossed none:
     * the caller warns the player once per crossing.
     */
    public int raise(Cause cause, long now, Rules rules) {
        return raise(cause, now, rules, 1.0);
    }

    /** The same, scaled (her astral dress's tier: a basic dress is harder to notice, a high one easier). */
    public int raise(Cause cause, long now, Rules rules, double scale) {
        if (cause == Cause.ABILITY) {
            long minute = now / 1200;
            if (minute != abilityMinute) {
                abilityMinute = minute;
                abilityThisMinute = 0;
            }
            if (abilityThisMinute >= ABILITY_CAP_PER_MINUTE) return 0;
            abilityThisMinute++;
        }
        double scaled = cause.amount * Math.max(0.0, scale) + carry;
        int amount = (int) Math.floor(scaled + 1e-9);
        carry = Math.max(0.0, scaled - amount);
        int before = level;
        level = clamp(level + amount);
        if (before < rules.raidThreshold() && level >= rules.raidThreshold()) return rules.raidThreshold();
        if (before < WATCH && level >= WATCH) return WATCH;
        return 0;
    }

    /** Once a minute. */
    public void decay(Rules rules) {
        level = clamp(level - rules.decayPerMinute());
    }

    /** High enough, and the last raid was long enough ago. */
    public boolean raidDue(long now, Rules rules) {
        return rules.enabled() && level >= rules.raidThreshold() && (lastRaid == 0 || now - lastRaid >= rules.raidCooldownTicks());
    }

    public void raidStarted(long now) {
        lastRaid = Math.max(1, now);
    }

    public void raidEnded(Outcome outcome) {
        level = clamp(level - outcome.drop);
    }

    /** How many soldiers come: 2 at the threshold, one more for every 10 above it, at most 6. */
    public static int squadSize(int level, Rules rules) {
        return Math.max(2, Math.min(6, 2 + (level - rules.raidThreshold()) / 10));
    }

    /** "calm", "watched", "hunted": for the journal. */
    public static String label(int level, Rules rules) {
        if (level >= rules.raidThreshold()) return "hunted";
        if (level >= WATCH) return "watched";
        return "calm";
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(MAX, v));
    }
}
