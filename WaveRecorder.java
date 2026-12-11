package datealive;

import java.util.ArrayList;
import java.util.List;

/**
 * The player's side of the research minigame: plays FormulaWave one tick at a time with the button as it is, and gathers what
 * the player did into chunks for the server (WaveSession plays them again). Plain Java.
 */
public final class WaveRecorder {
    /** A chunk is sent every this many ticks, and at the end. */
    public static final int CHUNK_TICKS = 10;

    /** Ticks {@code from} to {@code to} (exclusive), and the ticks before which the button changed. */
    public record Chunk(int from, int to, int[] toggles) {}

    private final FormulaWave wave;
    private boolean holding;
    private int chunkStart;
    private final List<Integer> toggles = new ArrayList<>();

    public WaveRecorder(FormulaWave wave) {
        this.wave = wave;
    }

    public FormulaWave wave() { return wave; }

    /**
     * One tick with the button down or up. Returns the step's events (FormulaWave.ENTERED...) in [0], and in [1] 1 when a chunk
     * is ready to send (take it with {@link #take()}).
     */
    public int[] tick(boolean down) {
        if (wave.over()) return new int[]{0, 0};
        if (down != holding) {
            toggles.add(wave.tick());
            holding = down;
        }
        int events = wave.step(down);
        boolean ready = wave.tick() - chunkStart >= CHUNK_TICKS || wave.over();
        return new int[]{events, ready ? 1 : 0};
    }

    /** The chunk since the last one (null if there are no new ticks). */
    public Chunk take() {
        if (wave.tick() == chunkStart) return null;
        int[] t = new int[toggles.size()];
        for (int i = 0; i < t.length; i++) t[i] = toggles.get(i);
        Chunk c = new Chunk(chunkStart, wave.tick(), t);
        chunkStart = wave.tick();
        toggles.clear();
        return c;
    }
}
