package datealive;

/**
 * Notices moments worth a comment from a spirit following the player: night falls, rain starts, a new biome, a new
 * dimension, low health, a big kill, or a long quiet. One per player. Plain Java, so it can be tested.
 *
 * It only reports moments; SpiritChatter decides whether a spirit is near enough to speak, and the cooldown keeps her
 * from talking too often. The first look at the world only remembers it (no comment on logging in).
 */
public final class CommentTracker {

    public enum Moment {
        NIGHTFALL("night is falling"),
        SUNRISE("the sun is rising after the night"),
        RAIN("it just started raining"),
        THUNDER("a thunderstorm just started"),
        NEW_BIOME("you just walked into a new kind of place"),
        NETHER("you both just stepped through a portal into the Nether"),
        END("you both just arrived in the End"),
        HOME("you are back in the normal world after another dimension"),
        LOW_HEALTH("the player is badly hurt"),
        BIG_KILL("the player just defeated a dangerous creature"),
        QUIET("it has been quiet for a while; make small talk");

        /** What happened, for the AI. */
        public final String description;

        Moment(String description) {
            this.description = description;
        }
    }

    /** A spirit stays quiet for at least this long after any comment, whatever the config says. */
    public static final int MIN_COOLDOWN_TICKS = 400;
    /** How long a new biome has to last before it counts (walking along a border should not chatter). */
    public static final int BIOME_SETTLE_TICKS = 200;

    private boolean primed;
    private String dimension = "", biome = "", pendingBiome = "";
    private long pendingSince;
    private boolean night, raining, thundering, lowHealth;
    private long lastComment = Long.MIN_VALUE / 2, lastActivity;
    private Moment queued;
    private String queuedDetail = "";

    /**
     * Looks at where the player is now. Returns the most interesting moment since the last look, or null.
     * healthFraction: current health / max health.
     */
    public Moment observe(long now, WorldSpot spot, float healthFraction) {
        if (!primed) {
            primed = true;
            dimension = spot.dimension();
            biome = spot.biome();
            pendingBiome = biome;
            night = spot.night();
            raining = spot.rainingHere();
            thundering = spot.thundering() && spot.rainingHere();
            lowHealth = healthFraction < 0.3f;
            lastActivity = now;
            return null;
        }
        Moment found = null;

        boolean nowLow = healthFraction < 0.3f;
        if (nowLow && !lowHealth) found = pick(found, Moment.LOW_HEALTH);
        lowHealth = nowLow;

        if (!spot.dimension().equals(dimension)) {
            found = pick(found, spot.nether() ? Moment.NETHER : spot.end() ? Moment.END : Moment.HOME);
            dimension = spot.dimension();
            biome = spot.biome();
            pendingBiome = biome;
        }

        boolean nowThunder = spot.thundering() && spot.rainingHere();
        if (nowThunder && !thundering) found = pick(found, Moment.THUNDER);
        thundering = nowThunder;

        boolean nowRain = spot.rainingHere();
        if (nowRain && !raining) found = pick(found, Moment.RAIN);
        raining = nowRain;

        boolean nowNight = spot.night();
        if (spot.overworld() && nowNight != night) found = pick(found, nowNight ? Moment.NIGHTFALL : Moment.SUNRISE);
        night = nowNight;

        if (!spot.biome().equals(pendingBiome)) {
            pendingBiome = spot.biome();
            pendingSince = now;
        } else if (!pendingBiome.equals(biome) && now - pendingSince >= BIOME_SETTLE_TICKS) {
            biome = pendingBiome;
            found = pick(found, Moment.NEW_BIOME);
        }

        if (queued != null) {
            found = pick(found, queued);
            queued = null;
        }
        return found;
    }

    /** Something happened that was not seen by observe (a big kill). It is reported on the next look. */
    public void queue(Moment moment, String detail) {
        queued = moment;
        queuedDetail = detail == null ? "" : detail;
    }

    public String queuedDetail() {
        return queuedDetail;
    }

    /** May a spirit speak now? cooldownTicks from the config (never less than MIN_COOLDOWN_TICKS). */
    public boolean ready(long now, int cooldownTicks) {
        return now - lastComment >= Math.max(MIN_COOLDOWN_TICKS, cooldownTicks);
    }

    /** Nothing has been said for quietTicks: time for small talk. */
    public boolean quiet(long now, int quietTicks) {
        return now - Math.max(lastComment, lastActivity) >= quietTicks;
    }

    /** A spirit just spoke (or the player talked with one). */
    public void spoke(long now) {
        lastComment = now;
        lastActivity = now;
    }

    /** The more important of two moments (dimension changes and danger first, small talk last). */
    static Moment pick(Moment a, Moment b) {
        if (a == null) return b;
        return rank(b) < rank(a) ? b : a;
    }

    private static int rank(Moment m) {
        return switch (m) {
            case NETHER, END, HOME -> 0;
            case LOW_HEALTH -> 1;
            case BIG_KILL -> 2;
            case THUNDER -> 3;
            case RAIN -> 4;
            case NIGHTFALL, SUNRISE -> 5;
            case NEW_BIOME -> 6;
            case QUIET -> 7;
        };
    }
}
