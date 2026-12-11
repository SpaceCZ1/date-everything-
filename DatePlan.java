package datealive;

import java.util.UUID;

/**
 * One date in progress, and the date rules. Plain Java (DateService does the Minecraft side).
 *
 * You ask her out; she names a kind of place (DatePlace). She follows you, and you have timeLimitTicks to get there
 * together. Once you arrive, the next conversation with her is the date: it ignores the usual wait between talks and
 * earns a bonus if it goes well. Arrive and never talk, and the date quietly ends after a few minutes. Never arrive, and
 * she is disappointed (a small loss of affection).
 */
public final class DatePlan {

    public record Rules(int timeLimitTicks, int cooldownTicks, int bonus, int missPenalty, int minAffection) {
        public static final Rules DEFAULT = new Rules(15 * 1200, 20 * 1200, 10, 5, 11);
    }

    /** After arriving, how long she waits for the date talk (5 minutes). */
    public static final int TALK_WINDOW_TICKS = 6000;
    /** How close you both have to be to count as being there together. */
    public static final double TOGETHER_DISTANCE = 12.0;

    public enum Phase { GOING, ARRIVED, TALKING, DONE }

    /** What a check found. */
    public enum Event { NONE, ARRIVED, MISSED, LAPSED }

    public final UUID player;
    public final UUID spirit;
    public final DatePlace place;
    public final long startTick;
    private long deadline;
    private Phase phase = Phase.GOING;
    private int eventDelta;

    public DatePlan(UUID player, UUID spirit, DatePlace place, long startTick, Rules rules) {
        this.player = player;
        this.spirit = spirit;
        this.place = place;
        this.startTick = startTick;
        this.deadline = startTick + rules.timeLimitTicks();
    }

    public Phase phase() { return phase; }
    public long deadline() { return deadline; }
    public boolean arrived() { return phase == Phase.ARRIVED; }
    public long ticksLeft(long now) { return Math.max(0, deadline - now); }

    /**
     * Called every second while the date is on. together: you and she are close to each other; spot: where she is
     * (null if she is not loaded).
     */
    public Event check(long now, boolean together, WorldSpot spot) {
        if (phase == Phase.GOING) {
            if (together && place.matches(spot)) {
                phase = Phase.ARRIVED;
                deadline = now + TALK_WINDOW_TICKS;
                return Event.ARRIVED;
            }
            if (now >= deadline) {
                phase = Phase.DONE;
                return Event.MISSED;
            }
        } else if (phase == Phase.ARRIVED && now >= deadline) {
            phase = Phase.DONE;
            return Event.LAPSED;
        }
        return Event.NONE;
    }

    /** What date events did to the bonus so far (+ for done well, - for failed). */
    public int eventDelta() { return eventDelta; }

    /** A date event ended. */
    public void eventResult(boolean success, DateEvent.Rules rules) {
        eventDelta += success ? rules.bonus() : -rules.penalty();
    }

    /** The bonus the date talk would earn now (never below 0). */
    public int bonus(Rules rules) {
        return Math.max(0, rules.bonus() + eventDelta);
    }

    /** A date event takes time at the spot: she waits that much longer for the talk. */
    public void extend(long ticks) {
        if (phase == Phase.ARRIVED && ticks > 0) deadline += ticks;
    }

    /** The date talk started. */
    public void startTalk() {
        if (phase != Phase.ARRIVED) throw new IllegalStateException("not at the date spot yet");
        phase = Phase.TALKING;
    }

    /** The date talk ended. Returns the bonus she gives for it: none if she walked out or nothing was said. */
    public int finishTalk(boolean walkedOut, boolean saidSomething, Rules rules) {
        if (phase != Phase.TALKING) return 0;
        phase = Phase.DONE;
        return walkedOut || !saidSomething ? 0 : bonus(rules);
    }

    /** The talk window closed without a word: back to waiting at the spot. */
    public void talkCancelled() {
        if (phase == Phase.TALKING) phase = Phase.ARRIVED;
    }

    public void end() {
        phase = Phase.DONE;
    }

    /**
     * Why she says no to a date (null = yes).
     * @param lastDate when she last went on a date (0 = never)
     */
    public static String refusal(Rules rules, int affection, boolean sealed, boolean rogue, long lastDate, long now,
                                 boolean playerBusy, boolean spiritBusy) {
        if (rogue || affection < 0) return "She is far too upset to go anywhere with you.";
        if (!sealed && affection < rules.minAffection()) return "She doesn't know you well enough for a date yet.";
        if (spiritBusy) return "She is already on a date.";
        if (playerBusy) return "You are already on a date.";
        if (lastDate != 0 && now - lastDate < rules.cooldownTicks()) return "She wants a little time before the next date.";
        return null;
    }

    /** Ticks until she can be asked out again (0 = now). */
    public static long cooldownLeft(Rules rules, long lastDate, long now) {
        if (lastDate == 0) return 0;
        return Math.max(0, lastDate + rules.cooldownTicks() - now);
    }
}
