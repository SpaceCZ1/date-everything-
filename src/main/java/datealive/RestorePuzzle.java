package datealive;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Restoring a damaged blueprint: its circuit is a grid of tiles joined into one tree (every tile reachable from every other, no
 * loops), powered from the tile in the middle. The damaged tiles are turned out of place; click one to turn it a quarter. Power
 * runs along lines that meet; a tile is fixed when power reaches it and none of its lines is left loose. The score is the share
 * of damaged tiles fixed; the circuit is whole when every tile is (a different tree that joins everything counts too).
 *
 * Built from a seed, so the server and the player's game build the same circuit (the server keeps the truth: the game only
 * shows it). Plain Java, so it can be tested.
 */
public final class RestorePuzzle {
    public static final int MAX_W = 9, MAX_H = 6;
    /** A tile's lines, as bits: up, right, down, left. */
    public static final int N = 1, E = 2, S = 4, W = 8;

    public final int width, height;
    private final int[] lines;           // the circuit's (the right answer)
    private final int[] turn;            // quarter turns clockwise, now
    private final boolean[] damaged;

    public RestorePuzzle(long seed, int width, int height, int damage) {
        this.width = Math.max(2, Math.min(MAX_W, width));
        this.height = Math.max(2, Math.min(MAX_H, height));
        int n = this.width * this.height;
        lines = new int[n];
        turn = new int[n];
        damaged = new boolean[n];
        Random random = new Random(seed);
        // a random tree over the grid (Prim's, from the middle)
        boolean[] in = new boolean[n];
        List<int[]> edges = new ArrayList<>();                         // {from, to, bit from->to}
        int start = (this.height / 2) * this.width + this.width / 2;
        in[start] = true;
        addEdges(start, in, edges);
        while (!edges.isEmpty()) {
            int[] e = edges.remove(random.nextInt(edges.size()));
            if (in[e[1]]) continue;
            in[e[1]] = true;
            lines[e[0]] |= e[2];
            lines[e[1]] |= opposite(e[2]);
            addEdges(e[1], in, edges);
        }
        // the damage: tiles turned out of place (never one that looks the same whichever way it's turned)
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < n; i++) if (turnable(lines[i])) order.add(i);
        Collections.shuffle(order, random);
        int want = Math.max(1, Math.round(order.size() * Math.max(0, Math.min(100, damage)) / 100f));
        for (int k = 0; k < Math.min(want, order.size()); k++) {
            int i = order.get(k);
            damaged[i] = true;
            int t;
            do t = 1 + random.nextInt(3); while (rotate(lines[i], t) == lines[i]);
            turn[i] = t;
        }
    }

    private void addEdges(int i, boolean[] in, List<int[]> edges) {
        int x = i % width, y = i / width;
        if (y > 0 && !in[i - width]) edges.add(new int[]{i, i - width, N});
        if (x < width - 1 && !in[i + 1]) edges.add(new int[]{i, i + 1, E});
        if (y < height - 1 && !in[i + width]) edges.add(new int[]{i, i + width, S});
        if (x > 0 && !in[i - 1]) edges.add(new int[]{i, i - 1, W});
    }

    static int opposite(int bit) {
        return bit == N ? S : bit == S ? N : bit == E ? W : E;
    }

    /** Lines turned {@code quarters} quarter turns clockwise. */
    public static int rotate(int lines, int quarters) {
        int q = Math.floorMod(quarters, 4), m = lines & 15;
        for (int k = 0; k < q; k++) m = ((m << 1) | (m >> 3)) & 15;
        return m;
    }

    /** Whether turning it can put it out of place (a cross can't be). */
    static boolean turnable(int lines) {
        return rotate(lines, 1) != lines;
    }

    public int tiles() { return lines.length; }

    /** Its lines as it's turned now. */
    public int shown(int i) { return rotate(lines[i], turn[i]); }

    public int turn(int i) { return turn[i]; }

    public boolean damaged(int i) { return damaged[i]; }

    public boolean right(int i) { return shown(i) == lines[i]; }

    /** The tile the power comes from (the middle). */
    public int source() { return (height / 2) * width + width / 2; }

    /** The tile next to {@code i} in the direction of {@code bit} (-1: off the grid). */
    public int neighbour(int i, int bit) {
        int x = i % width, y = i / width;
        if (bit == N) return y > 0 ? i - width : -1;
        if (bit == S) return y < height - 1 ? i + width : -1;
        if (bit == E) return x < width - 1 ? i + 1 : -1;
        return x > 0 ? i - 1 : -1;
    }

    /** Whether tile i's line in direction {@code bit} meets a line coming back from its neighbour. */
    public boolean joined(int i, int bit) {
        if ((shown(i) & bit) == 0) return false;
        int j = neighbour(i, bit);
        return j >= 0 && (shown(j) & opposite(bit)) != 0;
    }

    /** Whether a tile has a line that meets nothing. */
    public boolean loose(int i) {
        for (int bit : new int[]{N, E, S, W}) if ((shown(i) & bit) != 0 && !joined(i, bit)) return true;
        return false;
    }

    /** Which tiles the power reaches from the source, along lines that meet. */
    public boolean[] powered() {
        boolean[] on = new boolean[lines.length];
        java.util.ArrayDeque<Integer> todo = new java.util.ArrayDeque<>();
        on[source()] = true;
        todo.add(source());
        while (!todo.isEmpty()) {
            int i = todo.poll();
            for (int bit : new int[]{N, E, S, W}) {
                if (!joined(i, bit)) continue;
                int j = neighbour(i, bit);
                if (!on[j]) {
                    on[j] = true;
                    todo.add(j);
                }
            }
        }
        return on;
    }

    /** Fixed: powered, nothing loose. */
    public boolean fixed(int i, boolean[] powered) {
        return powered[i] && !loose(i);
    }

    /** A click on a tile: a damaged one turns a quarter; the others don't move. Returns whether it turned. */
    public boolean click(int i) {
        if (i < 0 || i >= lines.length || !damaged[i]) return false;
        turn[i] = (turn[i] + 1) & 3;
        return true;
    }

    public int damagedCount() {
        int c = 0;
        for (boolean d : damaged) if (d) c++;
        return c;
    }

    /** Damaged tiles fixed now. */
    public int fixedCount() {
        boolean[] on = powered();
        int c = 0;
        for (int i = 0; i < lines.length; i++) if (damaged[i] && fixed(i, on)) c++;
        return c;
    }

    /** 0..100: the share of damaged tiles fixed (100 once the circuit is whole). */
    public int score() {
        if (solved()) return 100;
        int d = damagedCount();
        return d == 0 ? 100 : fixedCount() * 100 / d;
    }

    /** The circuit is whole: power reaches every tile, and no line is loose. */
    public boolean solved() {
        boolean[] on = powered();
        for (int i = 0; i < lines.length; i++) if (!fixed(i, on)) return false;
        return true;
    }

    /** Whether a tile is an end of the circuit (one line). */
    public boolean terminal(int i) {
        return Integer.bitCount(lines[i]) == 1;
    }

    // ================================================================================================================ to the window
    /** The turns, two bits a tile, 8 tiles to a number (for the window's data slots: 16 bits each). */
    public int[] packTurns() {
        int[] out = new int[(lines.length + 7) / 8];
        for (int i = 0; i < lines.length; i++) out[i / 8] |= (turn[i] & 3) << ((i % 8) * 2);
        return out;
    }

    /** Sets the turns from packed numbers (the player's game, from the window's data). */
    public void unpackTurns(int[] packed) {
        for (int i = 0; i < lines.length; i++) {
            int word = i / 8 < packed.length ? packed[i / 8] : 0;
            turn[i] = (word >> ((i % 8) * 2)) & 3;
        }
    }

    public static int words(int width, int height) {
        return (Math.max(2, Math.min(MAX_W, width)) * Math.max(2, Math.min(MAX_H, height)) + 7) / 8;
    }
}
