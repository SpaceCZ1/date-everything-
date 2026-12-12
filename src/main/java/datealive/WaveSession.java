package datealive;

/**
 * The server's copy of one research minigame. The player's game sends what the player did in chunks of ticks (WaveRecorder);
 * this plays the same inputs through its own FormulaWave and so knows the true outcome. Plain Java (the clock is passed in).
 *
 * A chunk is refused when it doesn't follow on from the last, when its button changes are out of order or outside it, when
 * it's too long, or when it claims more ticks than real time allows (a modified game can't finish in an instant). A game that
 * sends nothing for too long has been abandoned.
 */
public final class WaveSession {
    /** The most ticks one chunk may cover. */
    public static final int MAX_CHUNK = 200;
    /** How far ahead of the real clock the player's game may be, in ticks (its clock and the server's never quite agree). */
    public static final int SLACK_TICKS = 40;

    private final FormulaWave wave;
    private final long startMillis;
    private final long timeoutMillis;
    private long lastInputMillis;
    private boolean holding;
    private String refused;

    public WaveSession(long seed, FormulaWave.Rules rules, long nowMillis, long timeoutMillis) {
        this.wave = new FormulaWave(seed, rules);
        this.startMillis = nowMillis;
        this.lastInputMillis = nowMillis;
        this.timeoutMillis = Math.max(1000, timeoutMillis);
    }

    public FormulaWave wave() { return wave; }

    /** Why the last chunk was refused (null if it wasn't). */
    public String refused() { return refused; }

    /** The ticks real time allows so far. */
    public int allowedTicks(long nowMillis) {
        return (int) Math.min(Integer.MAX_VALUE, Math.max(0, nowMillis - startMillis) / 50 + SLACK_TICKS);
    }

    /**
     * Ticks {@code from} (inclusive) to {@code to} (exclusive); {@code toggles} are the ticks, in order, before which the button
     * went down or up. Returns null if it was played, or why it was refused (the research then fails).
     */
    public String accept(int from, int to, int[] toggles, long nowMillis) {
        refused = check(from, to, toggles, nowMillis);
        if (refused != null) return refused;
        int next = 0;
        for (int t = from; t < to && !wave.over(); t++) {
            if (next < toggles.length && toggles[next] == t) {
                holding = !holding;
                next++;
            }
            wave.step(holding);
        }
        lastInputMillis = nowMillis;
        return null;
    }

    private String check(int from, int to, int[] toggles, long nowMillis) {
        if (wave.over()) return "the research is already over";
        if (toggles == null) return "no inputs";
        if (from != wave.tick()) return "ticks out of order (" + from + ", expected " + wave.tick() + ")";
        if (to <= from || to - from > MAX_CHUNK) return "a bad stretch of ticks";
        if (toggles.length > to - from) return "too many inputs";
        int last = from - 1;
        for (int t : toggles) {
            if (t <= last || t >= to) return "inputs out of order";
            last = t;
        }
        if (to > allowedTicks(nowMillis)) return "faster than real time";
        return null;
    }

    /** Nothing heard for too long: the player left. */
    public boolean timedOut(long nowMillis) {
        return !wave.over() && nowMillis - lastInputMillis > timeoutMillis;
    }
}
