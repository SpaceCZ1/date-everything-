package datealive;

/**
 * Formula research's minigame: keep the Reiryoku needle inside the drifting band until the formula is written.
 *
 * Plain Java, and deterministic: the same seed, rules and inputs always play out the same way. The player's game plays it and
 * sends what the player did (which ticks the button went down or up); the server plays the same inputs through its own copy
 * (WaveSession) and decides. A modified game can't just claim a win.
 *
 * The gauge runs from 0 to 1000. Each tick:
 *  - holding the button pushes the needle up (lift), letting go lets it fall (fall); it stops at either end;
 *  - the band drifts towards a spot picked from the seed, rests there a moment, then picks another;
 *  - inside the band, progress grows; outside, it shrinks, and every {@code heartTicks} ticks in a row outside cost a heart;
 *  - the band narrows as the formula takes shape (by {@code shrinkPercent} at the end).
 * Full progress: success. No hearts left, or the research's power (the time limit) gone: failure.
 */
public final class FormulaWave {
    public static final int GAUGE = 1000;
    /** Progress counts in hundredths of a tick: a tick inside the band is 100. */
    public static final int GAIN = 100;

    public enum Outcome { PLAYING, WON, NO_HEARTS, NO_POWER }

    /** What happened in one step (for the screen's sounds). */
    public static final int ENTERED = 1, LEFT = 2, HEART_LOST = 4, ENDED = 8;

    /**
     * The game's numbers. Times are in ticks, positions in gauge units (0..1000).
     * @param goal ticks inside the band it takes to finish
     * @param timeLimit ticks before the research's power runs out
     * @param hearts mistakes allowed
     * @param heartTicks ticks in a row outside the band that cost a heart
     * @param lossPercent progress lost per tick outside, in percent of a tick inside
     * @param bandWidth the band's width at the start
     * @param shrinkPercent how much narrower it is at the end
     * @param bandSpeed the most the band moves in a tick
     * @param restMin the shortest rest between moves
     * @param restMax the longest
     * @param lift the needle's push up per tick while holding
     * @param fall its fall per tick while not
     * @param maxSpeed the needle's top speed
     */
    public record Rules(int goal, int timeLimit, int hearts, int heartTicks, int lossPercent, int bandWidth, int shrinkPercent,
                        int bandSpeed, int restMin, int restMax, int lift, int fall, int maxSpeed) {
        public static final Rules DEFAULT = new Rules(500, 2400, 4, 40, 50, 180, 30, 6, 10, 40, 1, 1, 16);
        public static final int COUNT = 13;
        public static final int MIN_DIFFICULTY = 25, MAX_DIFFICULTY = 300;

        /** Every number within what the game can play (whatever a config or a message says). */
        public Rules sane() {
            int lo = clamp(restMin, 0, 400);
            return new Rules(clamp(goal, 20, 72000), clamp(timeLimit, 40, 72000), clamp(hearts, 1, 20), clamp(heartTicks, 1, 1200),
                    clamp(lossPercent, 0, 1000), clamp(bandWidth, 40, 900), clamp(shrinkPercent, 0, 90), clamp(bandSpeed, 1, 100),
                    lo, clamp(restMax, lo, 400), clamp(lift, 1, 50), clamp(fall, 1, 50), clamp(maxSpeed, 2, 200));
        }

        /**
         * Harder (above 100) or easier (below): the band moves faster and rests less, and it's narrower (by the square root, so
         * 200 is hard but fair and 300 is for experts).
         */
        public Rules withDifficulty(int percent) {
            int d = clamp(percent, MIN_DIFFICULTY, MAX_DIFFICULTY);
            if (d == 100) return sane();
            return new Rules(goal, timeLimit, hearts, heartTicks, lossPercent, (int) Math.round(bandWidth * Math.sqrt(100.0 / d)), shrinkPercent,
                    Math.max(1, (int) Math.round(bandSpeed * d / 100.0)), (int) Math.round(restMin * 100.0 / d),
                    (int) Math.round(restMax * 100.0 / d), lift, fall, maxSpeed).sane();
        }

        /** As numbers for the player's game (only the game's numbers: never anything else from the config). */
        public int[] encode() {
            return new int[]{goal, timeLimit, hearts, heartTicks, lossPercent, bandWidth, shrinkPercent, bandSpeed, restMin, restMax, lift, fall, maxSpeed};
        }

        public static Rules decode(int[] v) {
            if (v == null || v.length != COUNT) return DEFAULT;
            return new Rules(v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], v[8], v[9], v[10], v[11], v[12]).sane();
        }
    }

    static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    // ================================================================================================================ the state
    private final Rules rules;
    private long seed;
    private int tick, needle = GAUGE / 2, speed, band = GAUGE / 2, target = GAUGE / 2, rest = 20, progress, hearts, outsideRun;
    private boolean inside = true;
    private Outcome outcome = Outcome.PLAYING;

    public FormulaWave(long seed, Rules rules) {
        this.rules = rules.sane();
        this.seed = seed;
        this.hearts = this.rules.hearts();
    }

    public Rules rules() { return rules; }
    public int tick() { return tick; }
    public int needle() { return needle; }
    public int speed() { return speed; }
    public int band() { return band; }
    public int progress() { return progress; }
    public int hearts() { return hearts; }
    public boolean inside() { return inside; }
    public Outcome outcome() { return outcome; }
    public boolean over() { return outcome != Outcome.PLAYING; }

    /** The band's width now: it narrows as the progress grows. */
    public int width() {
        long goalUnits = (long) rules.goal() * GAIN;
        long shrink = (long) rules.bandWidth() * rules.shrinkPercent() * Math.min(progress, goalUnits) / (100L * goalUnits);
        return (int) Math.max(20, rules.bandWidth() - shrink);
    }

    public int progressPercent() {
        return (int) Math.min(100, (long) progress * 100 / ((long) rules.goal() * GAIN));
    }

    /** The research's power left, in percent: it runs down with the time limit. */
    public int powerPercent() {
        return Math.max(0, 100 - (int) ((long) tick * 100 / rules.timeLimit()));
    }

    /** Ticks outside in a row towards the next lost heart (for the screen's warning). */
    public int outsideRun() { return outsideRun; }

    /** One tick. Returns what happened (ENTERED, LEFT, HEART_LOST, ENDED, together). Nothing happens once it's over. */
    public int step(boolean holding) {
        if (over()) return 0;
        int events = 0;
        tick++;

        // the needle
        speed = clamp(speed + (holding ? rules.lift() : -rules.fall()), -rules.maxSpeed(), rules.maxSpeed());
        needle += speed;
        if (needle <= 0) { needle = 0; if (speed < 0) speed = 0; }
        if (needle >= GAUGE) { needle = GAUGE; if (speed > 0) speed = 0; }

        // the band: drift to the target, rest, pick the next
        int half = width() / 2;
        if (band == target) {
            if (rest > 0) rest--;
            else {
                target = half + nextInt(GAUGE - 2 * half + 1);
                rest = rules.restMin() + nextInt(rules.restMax() - rules.restMin() + 1);
            }
        } else {
            int step = clamp((target - band) / 6, -rules.bandSpeed(), rules.bandSpeed());
            if (step == 0) step = Integer.signum(target - band);
            band += step;
        }
        band = clamp(band, half, GAUGE - half);

        // inside or out
        boolean now = Math.abs(needle - band) * 2 <= width();
        if (now != inside) events |= now ? ENTERED : LEFT;
        inside = now;
        long goalUnits = (long) rules.goal() * GAIN;
        if (inside) {
            progress = (int) Math.min(goalUnits, progress + GAIN);
            outsideRun = 0;
        } else {
            progress = Math.max(0, progress - rules.lossPercent());
            if (++outsideRun >= rules.heartTicks()) {
                outsideRun = 0;
                hearts--;
                events |= HEART_LOST;
            }
        }

        if (progress >= goalUnits) outcome = Outcome.WON;
        else if (hearts <= 0) outcome = Outcome.NO_HEARTS;
        else if (tick >= rules.timeLimit()) outcome = Outcome.NO_POWER;
        if (over()) events |= ENDED;
        return events;
    }

    /** SplitMix64: the same numbers from the same seed, on every computer. */
    private int nextInt(int bound) {
        seed += 0x9E3779B97F4A7C15L;
        long z = seed;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        z = z ^ (z >>> 31);
        return bound <= 1 ? 0 : (int) Math.floorMod(z, (long) bound);
    }
}
