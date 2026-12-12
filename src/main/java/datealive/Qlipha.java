package datealive;

import java.util.ArrayList;
import java.util.List;

/**
 * Inverting by choice (docs/42): a player Spirit turns her own crystal into a Qlipha. The rules, in plain Java (QliphaService
 * does the Minecraft side).
 *
 * <ul>
 *   <li>She picks it on the quick wheel (and confirms), transformed. She's far stronger at once: more damage, less damage taken,
 *       more max health, speed, cheaper and faster skills.</li>
 *   <li>All of it fades with the time she has left. In the last part she's failing: her max health shrinks toward one heart.</li>
 *   <li>When it runs out she dies. Dying while inverted, of that or anything else, loses her crystal: she comes back human.</li>
 *   <li>An ally can reach her first: they right-click her, she right-clicks them back, and they stay close for a while. She's
 *       brought back and stays a Spirit, worn out, and her crystal needs time before it can invert again.</li>
 * </ul>
 */
public final class Qlipha {
    private Qlipha() {}

    /**
     * enabled: Spirits can invert; minutes: how long it lasts; damagePercent, guardPercent, healthPercent, speedPercent: what it
     * gives at the start (more damage dealt, less taken, more max health, more speed; all fading to nothing); costPercent,
     * cooldownPercent: skills' cost and recharge at the start (percent of their own, back to all of it at the end);
     * failingPercent: the last part of the time, when her max health shrinks; handSeconds: how long she has to take an ally's
     * hand; reachSeconds, reachRange: how long they must stay how close; againMinutes: after being brought back, how long
     * before her crystal can invert again; demonDress: the four with a Demon King of their own wear its dress; announce: every
     * player is told; alertAst: the AST notice a Demon King.
     */
    public record Rules(boolean enabled, int minutes, int damagePercent, int guardPercent, int healthPercent, int speedPercent,
                        int costPercent, int cooldownPercent, int failingPercent, int handSeconds, int reachSeconds, int reachRange,
                        int againMinutes, boolean demonDress, boolean announce, boolean alertAst) {
        public static final Rules DEFAULT = new Rules(true, 10, 150, 40, 100, 30, 0, 50, 20, 10, 10, 4, 60, true, true, true);
    }

    public static final int TICKS_PER_MINUTE = 1200;
    /** The least max health she's left with when the time runs out: a tenth of her own (1 heart of 10). */
    public static final double FLOOR = 0.1;
    /** At most this much less damage taken, whatever the setting. */
    public static final int MAX_GUARD = 90;

    // =================================================================================================================
    // TIME
    // =================================================================================================================

    /** How long it lasts (ticks; at least a minute). */
    public static int total(Rules r) {
        return Math.max(1, r.minutes()) * TICKS_PER_MINUTE;
    }

    /** How much of it is left: 1 at the start, 0 at the end. */
    public static double meter(int left, int total) {
        if (total <= 0 || left <= 0) return 0;
        return Math.min(1.0, left / (double) total);
    }

    /** "7:05": minutes and seconds (rounded up, so 0:00 is only shown at the very end). */
    public static String clock(long ticks) {
        long s = Math.max(0, (ticks + 19) / 20);
        return s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60;
    }

    /** Whether she's in the last part (failing). */
    public static boolean failing(double m, Rules r) {
        return clamp(m) * 100 < failingShare(r) * 100;
    }

    static double failingShare(Rules r) {
        return Math.min(100, Math.max(0, r.failingPercent())) / 100.0;
    }

    // =================================================================================================================
    // WHAT IT GIVES (fading with the meter)
    // =================================================================================================================

    /** What her damage is multiplied by (skills and blows). */
    public static double damage(double m, Rules r) {
        return 1 + Math.max(0, r.damagePercent()) / 100.0 * clamp(m);
    }

    /** What the damage she takes is multiplied by. */
    public static double guard(double m, Rules r) {
        return 1 - Math.min(MAX_GUARD, Math.max(0, r.guardPercent())) / 100.0 * clamp(m);
    }

    /** Her speed, as a share of her own added (ADD_MULTIPLIED_BASE). */
    public static double speed(double m, Rules r) {
        return Math.max(0, r.speedPercent()) / 100.0 * clamp(m);
    }

    /**
     * Her max health, as a share of her own added (ADD_MULTIPLIED_BASE): the bonus fading with the meter; once she's failing,
     * less and less, down to FLOOR of her own at the end. It never jumps: at the start of failing the loss is nothing.
     */
    public static double health(double m, Rules r) {
        m = clamp(m);
        double bonus = Math.max(0, r.healthPercent()) / 100.0 * m, f = failingShare(r);
        if (f <= 0 || m >= f) return bonus;
        return bonus - (1 - FLOOR) * (1 - m / f);
    }

    /** A skill's cost (with her efficiency and the difficulty already): costPercent of it at the start, all of it at the end. */
    public static int cost(int cost, double m, Rules r) {
        if (cost <= 0) return Math.max(0, cost);
        return (int) Math.round(cost * share(r.costPercent(), m));
    }

    /** A skill's recharge (ticks): cooldownPercent of it at the start, all of it at the end. Never under a tick. */
    public static int cooldown(int ticks, double m, Rules r) {
        if (ticks <= 0) return Math.max(0, ticks);
        return Math.max(1, (int) Math.round(ticks * share(r.cooldownPercent(), m)));
    }

    /** atStart percent at the start (m = 1), all of it (1) at the end (m = 0), in a straight line. */
    static double share(int atStart, double m) {
        m = clamp(m);
        return Math.max(0, atStart) / 100.0 * m + (1 - m);
    }

    static double clamp(double m) {
        return Double.isNaN(m) ? 0 : Math.max(0, Math.min(1, m));
    }

    // =================================================================================================================
    // WHO CAN
    // =================================================================================================================

    /**
     * Why she can't invert now (null: she can). spirit: her Spirit ("none": none); sealer: a Sealer (Shido's path); demonKing:
     * bound to a Qlipha crystal already; inverted: inverted now; againAt: the game time her crystal can invert again.
     */
    public static String refusal(Rules r, String spirit, boolean sealer, boolean demonKing, boolean inverted, boolean transformed,
                                 long now, long againAt) {
        if (!r.enabled()) return "Inverting is switched off on this server.";
        if (inverted) return "You've already inverted.";
        if (sealer) return "A Sealer has no crystal of their own to invert.";
        if (spirit == null || spirit.isEmpty() || spirit.equals("none")) return "Only a Spirit can invert.";
        if (demonKing) return "You're a Demon King already: your crystal is a Qlipha.";
        if (!transformed) return "Transform first.";
        if (now < againAt) return "Your crystal is still recovering (" + clock(againAt - now) + ").";
        return null;
    }

    /** The dress she wears: the four with a Demon King of their own wear its dress while inverted (if the setting says so). */
    public static String dress(String spirit, boolean inverted, Rules r) {
        if (!inverted || !r.demonDress()) return spirit;
        String demon = InverseRules.canonInverse(spirit);
        return demon == null ? spirit : demon;
    }

    // =================================================================================================================
    // REACHING HER
    // =================================================================================================================

    /** Whether an ally's hand is still held out (she can take it). */
    public static boolean handOpen(long now, long offeredAt, Rules r) {
        return now >= offeredAt && now - offeredAt <= Math.max(1, r.handSeconds()) * 20L;
    }

    /** Whether they're close enough (squared distance). */
    public static boolean close(double distanceSqr, Rules r) {
        double range = Math.max(1, r.reachRange());
        return distanceSqr <= range * range;
    }

    /** Ticks they must hold on. */
    public static int reachTicks(Rules r) {
        return Math.max(1, r.reachSeconds()) * 20;
    }

    /** How long after being brought back before her crystal can invert again (ticks). */
    public static long again(Rules r) {
        return Math.max(0, r.againMinutes()) * (long) TICKS_PER_MINUTE;
    }

    // =================================================================================================================
    // WORDS
    // =================================================================================================================

    /** The confirm screen: what happens, with this server's numbers. */
    public static List<String> warning(Rules r) {
        List<String> out = new ArrayList<>();
        out.add("Your crystal turns into a Qlipha, and you're far stronger at once:");
        List<String> gives = new ArrayList<>();
        if (r.damagePercent() > 0) gives.add("+" + r.damagePercent() + "% damage");
        if (r.guardPercent() > 0) gives.add(Math.min(MAX_GUARD, r.guardPercent()) + "% less damage taken");
        if (r.healthPercent() > 0) gives.add("+" + r.healthPercent() + "% max health");
        if (r.speedPercent() > 0) gives.add("+" + r.speedPercent() + "% speed");
        gives.add(r.costPercent() <= 0 ? "free skills" : r.costPercent() == 100 ? "skills at their usual cost" : "skills at " + r.costPercent() + "% of their cost");
        if (r.cooldownPercent() != 100) {
            gives.add(r.cooldownPercent() == 50 ? "recharging twice as fast" : "recharging in " + Math.max(0, r.cooldownPercent()) + "% of the time");
        }
        out.add(String.join(", ", gives) + ".");
        int failing = (int) Math.round(total(r) * failingShare(r));
        out.add("All of it fades over " + minutes(total(r)) + "." + (failing > 0 ? " In the last " + minutes(failing)
                + ", you're failing: your max health shrinks to one heart." : ""));
        out.add("When the time runs out, you die. Dying while inverted, that way or any other, loses your crystal: you come back human.");
        out.add("An ally can bring you back first: they right-click you, you right-click them back within " + Math.max(1, r.handSeconds())
                + " seconds, and you stay within " + Math.max(1, r.reachRange()) + " blocks for " + Math.max(1, r.reachSeconds())
                + " seconds. You stay a Spirit.");
        out.add("You can't detransform while inverted.");
        return out;
    }

    /** "10 minutes", "2 minutes", "1 minute 30 seconds", "45 seconds". */
    static String minutes(int ticks) {
        int s = Math.max(0, ticks / 20), m = s / 60, sec = s % 60;
        String min = m + " minute" + (m == 1 ? "" : "s"), secs = sec + " second" + (sec == 1 ? "" : "s");
        if (m == 0) return secs;
        return sec == 0 ? min : min + " " + secs;
    }

    /** The HUD's label. */
    public static String hud(int left, int total, Rules r) {
        return (failing(meter(left, total), r) ? "Failing " : "Qlipha ") + clock(left);
    }

    /** What every player is told when she inverts; k: how she's spoken of (docs/43: a Spirit transformed is "she" by default). */
    public static String announced(String name, PlayerGender.Kind k, Rules r) {
        return name + " has inverted! Reach " + k.object + " within " + clock(total(r)) + " (right-click " + k.object + "), or the Qlipha burns "
                + k.object + " out.";
    }
}
