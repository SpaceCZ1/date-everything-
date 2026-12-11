package datealive;

/**
 * Heat arithmetic for Wiring Suits and Realizer weapons (plain Java). All of it in Wizards.UNIT units (hundredths of a point).
 *
 * A suit is worked tick by tick (WizardSuit): what flying, the Territory and techniques add, less what it sheds, which is less
 * while it's working hard. At its top it locks out until it has cooled to the resume point.
 *
 * A weapon only changes when it's fired: it keeps the heat it had at its last shot and the time of that shot, and how far it
 * has cooled since is worked out when it's needed (so a weapon in a chest cools too, and nothing ticks).
 */
public final class Heat {
    private Heat() {}

    /** A suit's heat and whether it's locked out. */
    public record Suit(int heat, boolean locked) {}

    /**
     * The suit after {@code ticks} ticks.
     * @param gain units added in those ticks
     * @param coolPerTick units it sheds a tick (already less if it's working hard)
     * @param max its top: reaching it locks it out
     * @param resumePercent a locked suit unlocks once it's down to this share of its top
     */
    public static Suit step(int heat, boolean locked, int gain, int ticks, int coolPerTick, int max, int resumePercent) {
        long h = (long) heat + Math.max(0, gain) - (long) Math.max(0, coolPerTick) * Math.max(0, ticks);
        int now = (int) Math.max(0, Math.min(max, h));
        if (now >= max) return new Suit(max, true);
        if (locked && now > resumeAt(max, resumePercent)) return new Suit(now, true);
        return new Suit(now, false);
    }

    /** Where a locked suit (or weapon) with this top unlocks. */
    public static int resumeAt(int max, int resumePercent) {
        return (int) ((long) max * Math.max(0, Math.min(100, resumePercent)) / 100);
    }

    /** Percent of its top (for the screen). */
    public static int percent(int heat, int max) {
        return max <= 0 ? 0 : (int) Math.min(100, (long) Math.max(0, heat) * 100 / max);
    }

    /** A weapon's heat as of its last shot ({@code at}, game time) and whether it was locked out then. */
    public record Gun(int heat, long at, boolean locked) {
        public static final Gun COLD = new Gun(0, 0, false);

        /** Its heat at game time {@code time}, having shed {@code coolPerTick} a tick since its last shot. */
        public int now(long time, int coolPerTick) {
            long since = Math.max(0, time - at);
            long shed = since * Math.max(0, coolPerTick);
            return (int) Math.max(0, heat - Math.min(shed, (long) Integer.MAX_VALUE));
        }

        /** Whether it's still locked out at that time. */
        public boolean lockedAt(long time, int coolPerTick, int max, int resumePercent) {
            return locked && now(time, coolPerTick) > resumeAt(max, resumePercent);
        }

        /** A shot (or a blade's hit) adding {@code add}: the weapon after it, or null if it's locked out and can't fire. */
        public Gun fire(long time, int coolPerTick, int add, int max, int resumePercent) {
            if (lockedAt(time, coolPerTick, max, resumePercent)) return null;
            long h = (long) now(time, coolPerTick) + Math.max(0, add);
            return h >= max ? new Gun(max, time, true) : new Gun((int) h, time, false);
        }

        /** The heat it has lost to a vent: {@code share} percent of the top, now. */
        public Gun vent(long time, int coolPerTick, int max, int share) {
            int h = Math.max(0, now(time, coolPerTick) - (int) ((long) max * share / 100));
            return new Gun(h, time, locked && h > 0);
        }
    }
}
