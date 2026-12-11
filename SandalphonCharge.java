package datealive;

/**
 * The rules of charging Sandalphon (hold right-click, let go at full charge for an Energy Slash). Plain Java, so it can be
 * tested on its own; {@link SandalphonSwordItem} asks it, and the sword's model reads the charge to make the blade glow.
 */
public final class SandalphonCharge {
    private SandalphonCharge() {}

    /** Ticks of holding right-click until the blade is fully charged (20 = 1 second). */
    public static final int FULL_CHARGE_TICKS = 20;
    /** How long right-click can be held (like a bow: as long as you like). */
    public static final int USE_DURATION = 72000;
    /** The ability a full charge lets loose. */
    public static final String ABILITY = "Energy Slash";
    /** The item property the model reads ("datealive:charge" in sandalphon_sword.json). */
    public static final String PROPERTY = "charge";

    public static final String TRANSFORM_FIRST = "§7Transform first to charge an Energy Slash.";
    public static final String NOT_SANDALPHON = "§7Only Sandalphon's spirit can charge an Energy Slash.";

    /** How many ticks right-click has been held, from the use duration and the ticks left. */
    public static int heldTicks(int useDuration, int ticksLeft) {
        return Math.max(0, useDuration - ticksLeft);
    }

    /** 0 = idle, rising to 1 (full) while right-click is held. */
    public static float charge(int heldTicks) {
        return Math.min(1.0F, Math.max(0, heldTicks) / (float) FULL_CHARGE_TICKS);
    }

    /** The charge between ticks (held ticks plus the partial tick), for smooth movement. */
    public static float chargeSmooth(double heldTicks) {
        return (float) Math.min(1.0, Math.max(0.0, heldTicks) / FULL_CHARGE_TICKS);
    }

    /** The tick the blade becomes fully charged (a chime plays once). */
    public static boolean justFull(int heldTicks) {
        return heldTicks == FULL_CHARGE_TICKS;
    }

    /** Letting go now fires the slash (only at full charge; letting go early does nothing). */
    public static boolean fires(int heldTicks) {
        return heldTicks >= FULL_CHARGE_TICKS;
    }

    /**
     * Why this player can't charge, or null when she can. Charging needs Energy Slash right now, the same rule as the
     * ability keys: a transformed Sandalphon spirit (or one with Sandalphon as her Resonance partner), or a Shido who sealed
     * Sandalphon.
     *
     * @param spiritUser    transformed, or a Shido
     * @param hasEnergySlash Energy Slash is one of her abilities
     */
    public static String refusal(boolean spiritUser, boolean hasEnergySlash) {
        if (!hasEnergySlash) return NOT_SANDALPHON;
        if (!spiritUser) return TRANSFORM_FIRST;
        return null;
    }
}
