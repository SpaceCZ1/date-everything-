package datealive;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Bunkers, as plain rules: a design (its floors as rows of characters, a palette, where it meets the ground, the cell that
 * lands where you clicked, the space it protects), reading one from its JSON, checking it, turning it (cells and block states),
 * planning where every block goes, whether the ground lets it be built, the Shelter Core's HP (damage, mending, repairs), and
 * the design picker's layout. No Minecraft classes here: BunkerService and the screens do the rest.
 *
 * <p>Design coordinates: x runs east along a row, z south down the rows of a floor, y up through the floors (floor 0 is the
 * lowest). The front faces south (+z): built, it faces whoever placed it. {@code ' '} leaves whatever is there, {@code '.'}
 * clears it to air.
 */
public final class Bunker {
    private Bunker() {}

    public static final char KEEP = ' ', AIR = '.';
    public static final String CORE = "datealive:spacequake_shelter";
    public static final String AIR_STATE = "minecraft:air";

    public enum Kind {
        UNDERGROUND("Underground"), SURFACE("Surface");
        public final String label;
        Kind(String label) { this.label = label; }
        static Kind of(String s) {
            return s != null && s.trim().equalsIgnoreCase("underground") ? UNDERGROUND : SURFACE;
        }
    }

    /** The kits' tiers: a kit builds its own tier's designs and smaller ones. */
    public static String tierName(int tier) {
        return switch (Math.max(1, Math.min(3, tier))) {
            case 1 -> "Small";
            case 2 -> "Medium";
            default -> "Large";
        };
    }

    // ================================================================================================================ a design
    /**
     * @param layers  the floors, lowest first; each a list of rows (north to south), each row a string (west to east)
     * @param ground  the floor that sits on top of the block you clicked (floors under it go into the ground)
     * @param anchorX the column...
     * @param anchorZ ...and row that land on the block you clicked
     * @param zone    the protected space as {x0, y0, z0, x1, y1, z1} in design cells, or null: every cell the design sets
     */
    public record Design(String id, String name, String description, Kind kind, int tier, int integrity, int ground, int anchorX, int anchorZ,
                         Map<Character, String> palette, List<List<String>> layers, int[] zone) {
        public int height() { return layers.size(); }

        public int depth() {
            int d = 0;
            for (List<String> l : layers) d = Math.max(d, l.size());
            return d;
        }

        public int width() {
            int w = 0;
            for (List<String> l : layers) for (String r : l) w = Math.max(w, r.length());
            return w;
        }

        public char at(int x, int y, int z) {
            if (y < 0 || y >= layers.size()) return KEEP;
            List<String> l = layers.get(y);
            if (z < 0 || z >= l.size()) return KEEP;
            String r = l.get(z);
            return x < 0 || x >= r.length() ? KEEP : r.charAt(x);
        }

        /** The block state a cell sets: null leaves it, "minecraft:air" clears it. */
        public String state(char c) {
            if (c == KEEP) return null;
            if (c == AIR) return AIR_STATE;
            return palette.get(c);
        }

        /** The Shelter Core's cell {x, y, z}, or null. */
        public int[] core() {
            for (int y = 0; y < height(); y++) for (int z = 0; z < depth(); z++) for (int x = 0; x < width(); x++) {
                String s = state(at(x, y, z));
                if (s != null && blockId(s).equals(CORE)) return new int[]{x, y, z};
            }
            return null;
        }

        /** The protected space {x0, y0, z0, x1, y1, z1}, inclusive. */
        public int[] zoneBox() {
            if (zone != null && zone.length == 6) return zone.clone();
            int[] b = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
            for (int y = 0; y < height(); y++) for (int z = 0; z < depth(); z++) for (int x = 0; x < width(); x++) {
                if (at(x, y, z) == KEEP) continue;
                b[0] = Math.min(b[0], x); b[1] = Math.min(b[1], y); b[2] = Math.min(b[2], z);
                b[3] = Math.max(b[3], x); b[4] = Math.max(b[4], y); b[5] = Math.max(b[5], z);
            }
            return b[0] == Integer.MAX_VALUE ? new int[]{0, 0, 0, 0, 0, 0} : b;
        }

        /** Blocks it places (not counting cells it clears or leaves). */
        public int blocks() {
            int n = 0;
            for (int y = 0; y < height(); y++) for (int z = 0; z < depth(); z++) for (int x = 0; x < width(); x++) {
                char c = at(x, y, z);
                if (c != KEEP && c != AIR) n++;
            }
            return n;
        }

        /** Its floors: levels with room to stand (two cleared cells) on its main building block (the one it uses most). */
        public int floors() {
            String main = mainBlock();
            int n = 0;
            for (int y = 1; y + 1 < height(); y++) {
                boolean room = false;
                for (int z = 0; z < depth() && !room; z++) for (int x = 0; x < width() && !room; x++) {
                    String below = state(at(x, y - 1, z));
                    if (at(x, y, z) == AIR && at(x, y + 1, z) == AIR && below != null && blockId(below).equals(main)) room = true;
                }
                if (room) n++;
            }
            return Math.max(1, n);
        }

        /** The block it places most. */
        public String mainBlock() {
            Map<String, Integer> count = new LinkedHashMap<>();
            for (int y = 0; y < height(); y++) for (int z = 0; z < depth(); z++) for (int x = 0; x < width(); x++) {
                char c = at(x, y, z);
                if (c != KEEP && c != AIR && palette.containsKey(c)) count.merge(blockId(palette.get(c)), 1, Integer::sum);
            }
            String best = "";
            int most = 0;
            for (Map.Entry<String, Integer> e : count.entrySet()) if (e.getValue() > most) { most = e.getValue(); best = e.getKey(); }
            return best;
        }

        public String size() {
            return width() + " x " + depth() + " x " + height();
        }
    }

    // ================================================================================================================ reading
    /** Reads a design from its JSON (see the built-in ones in data/datealive/bunker_designs). */
    public static Design parse(String id, String json) {
        JsonObject o = JsonParser.parseString(json).getAsJsonObject();
        Map<Character, String> palette = new LinkedHashMap<>();
        if (o.has("palette")) for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("palette").entrySet()) {
            if (e.getKey().length() != 1) throw new IllegalArgumentException(id + ": palette key '" + e.getKey() + "' isn't one character");
            char c = e.getKey().charAt(0);
            if (c == KEEP || c == AIR) throw new IllegalArgumentException(id + ": '" + c + "' is reserved");
            palette.put(c, e.getValue().getAsString().trim());
        }
        List<List<String>> layers = new ArrayList<>();
        for (JsonElement l : o.getAsJsonArray("layers")) {
            List<String> rows = new ArrayList<>();
            for (JsonElement r : l.getAsJsonArray()) rows.add(r.getAsString());
            layers.add(Collections.unmodifiableList(rows));
        }
        JsonArray anchor = o.has("anchor") ? o.getAsJsonArray("anchor") : null;
        int[] zone = null;
        if (o.has("zone")) {
            JsonArray z = o.getAsJsonArray("zone");
            zone = new int[z.size()];
            for (int i = 0; i < z.size(); i++) zone[i] = z.get(i).getAsInt();
        }
        return new Design(id, str(o, "name", id), str(o, "description", ""), Kind.of(str(o, "kind", "surface")), o.has("tier") ? o.get("tier").getAsInt() : 1,
                o.has("integrity") ? o.get("integrity").getAsInt() : 1000, o.has("ground") ? o.get("ground").getAsInt() : 0,
                anchor == null ? 0 : anchor.get(0).getAsInt(), anchor == null ? 0 : anchor.get(1).getAsInt(),
                Collections.unmodifiableMap(palette), Collections.unmodifiableList(layers), zone);
    }

    private static String str(JsonObject o, String k, String def) {
        return o.has(k) ? o.get(k).getAsString() : def;
    }

    /** What's wrong with a design (empty: nothing). */
    public static List<String> problems(Design d) {
        List<String> out = new ArrayList<>();
        if (d.height() == 0) { out.add("it has no floors"); return out; }
        int w = d.layers().get(0).isEmpty() ? 0 : d.layers().get(0).get(0).length(), depth = d.layers().get(0).size();
        for (int y = 0; y < d.height(); y++) {
            if (d.layers().get(y).size() != depth) out.add("floor " + y + " has " + d.layers().get(y).size() + " rows, not " + depth);
            for (String r : d.layers().get(y)) {
                if (r.length() != w) out.add("floor " + y + ": a row is " + r.length() + " wide, not " + w);
                for (char c : r.toCharArray()) if (c != KEEP && c != AIR && !d.palette().containsKey(c)) out.add("'" + c + "' isn't in the palette");
            }
        }
        if (d.tier() < 1 || d.tier() > 3) out.add("its tier is " + d.tier() + " (1 to 3)");
        if (d.integrity() <= 0) out.add("its integrity is " + d.integrity());
        if (d.ground() < 0 || d.ground() >= d.height()) out.add("its ground floor " + d.ground() + " isn't one of its floors");
        if (d.anchorX() < 0 || d.anchorX() >= w || d.anchorZ() < 0 || d.anchorZ() >= depth) out.add("its anchor is outside it");
        int cores = 0;
        for (int y = 0; y < d.height(); y++) for (int z = 0; z < depth; z++) for (int x = 0; x < w; x++) {
            String s = d.state(d.at(x, y, z));
            if (s != null && blockId(s).equals(CORE)) cores++;
        }
        if (cores != 1) out.add("it has " + cores + " Shelter Cores (one, please)");
        for (String s : d.palette().values()) {
            if (!blockId(s).contains(":")) out.add("'" + s + "' isn't a block id");
            if (s.contains("[") && !s.endsWith("]")) out.add("'" + s + "' has unclosed properties");
        }
        int[] zb = d.zoneBox();
        if (zb[0] > zb[3] || zb[1] > zb[4] || zb[2] > zb[5]) out.add("its zone is empty");
        if (out.isEmpty() && !reachable(d)) out.add("its Shelter Core can't be reached from outside");
        return out;
    }

    /** Whoever walks in can get to the core: through cleared cells, doors, hatches, ladders and stairs, from the open air. */
    public static boolean reachable(Design d) {
        int w = d.width(), h = d.height(), depth = d.depth();
        int[] core = d.core();
        if (core == null) return false;
        boolean[][][] seen = new boolean[w][h][depth];
        Deque<int[]> q = new ArrayDeque<>();
        // the open air: every walkable cell at or above the ground on the edge, and every top-floor walkable cell
        for (int y = d.ground(); y < h; y++) for (int z = 0; z < depth; z++) for (int x = 0; x < w; x++) {
            boolean edge = x == 0 || z == 0 || x == w - 1 || z == depth - 1 || y == h - 1;
            if (edge && walkable(d, x, y, z)) { seen[x][y][z] = true; q.add(new int[]{x, y, z}); }
        }
        int[][] steps = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        while (!q.isEmpty()) {
            int[] c = q.poll();
            for (int[] s : steps) {
                int x = c[0] + s[0], y = c[1] + s[1], z = c[2] + s[2];
                if (Math.abs(x - core[0]) + Math.abs(y - core[1]) + Math.abs(z - core[2]) == 0) return true;
                if (x < 0 || y < 0 || z < 0 || x >= w || y >= h || z >= depth || seen[x][y][z] || !walkable(d, x, y, z)) continue;
                seen[x][y][z] = true;
                q.add(new int[]{x, y, z});
            }
        }
        return false;
    }

    private static boolean walkable(Design d, int x, int y, int z) {
        char c = d.at(x, y, z);
        if (c == AIR) return true;
        if (c == KEEP) return y >= d.ground();                   // open ground above the surface; earth below it
        String s = d.state(c);
        return s != null && passable(s);
    }

    /** Blocks a player gets through: doors, trapdoors (hatches), ladders, stairs, lights, buttons, carpets... */
    public static boolean passable(String state) {
        String id = blockId(state);
        return id.endsWith("_door") || id.endsWith("_trapdoor") || id.endsWith("ladder") || id.endsWith("_stairs") || id.endsWith("lantern")
                || id.endsWith("torch") || id.endsWith("_button") || id.endsWith("_carpet") || id.endsWith("lever") || id.equals(AIR_STATE)
                || id.endsWith("_pressure_plate") || id.endsWith("_sign");
    }

    // ================================================================================================================ block states as text
    public static String blockId(String state) {
        int i = state.indexOf('[');
        return (i < 0 ? state : state.substring(0, i)).trim();
    }

    /** The properties of "id[a=b,c=d]", in order. */
    public static Map<String, String> props(String state) {
        Map<String, String> out = new LinkedHashMap<>();
        int i = state.indexOf('['), j = state.lastIndexOf(']');
        if (i < 0 || j < i) return out;
        for (String kv : state.substring(i + 1, j).split(",")) {
            int e = kv.indexOf('=');
            if (e > 0) out.put(kv.substring(0, e).trim(), kv.substring(e + 1).trim());
        }
        return out;
    }

    public static String withProps(String id, Map<String, String> props) {
        if (props.isEmpty()) return id;
        StringBuilder sb = new StringBuilder(id).append('[');
        boolean first = true;
        for (Map.Entry<String, String> e : props.entrySet()) {
            if (!first) sb.append(',');
            sb.append(e.getKey()).append('=').append(e.getValue());
            first = false;
        }
        return sb.append(']').toString();
    }

    static final String[] HORIZONTAL = {"north", "east", "south", "west"};

    static String turn(String dir, int turns) {
        for (int i = 0; i < 4; i++) if (HORIZONTAL[i].equals(dir)) return HORIZONTAL[Math.floorMod(i + turns, 4)];
        return dir;                                               // up, down: the same
    }

    /**
     * A block state turned clockwise (seen from above) a quarter {@code turns} times: facings, axes, sign rotations, and the
     * side flags of fences, panes and walls. Door hinges, stair shapes and halves stay as they are.
     */
    public static String rotateState(String state, int turns) {
        int t = Math.floorMod(turns, 4);
        if (t == 0) return state;
        Map<String, String> p = props(state);
        if (p.isEmpty()) return state;
        Map<String, String> out = new LinkedHashMap<>();
        Map<String, String> sides = new LinkedHashMap<>();
        for (Map.Entry<String, String> e : p.entrySet()) {
            String k = e.getKey(), v = e.getValue();
            switch (k) {
                case "facing", "horizontal_facing" -> out.put(k, turn(v, t));
                case "axis" -> out.put(k, t % 2 == 1 && v.equals("x") ? "z" : t % 2 == 1 && v.equals("z") ? "x" : v);
                case "rotation" -> {
                    int r;
                    try { r = Integer.parseInt(v); } catch (NumberFormatException ex) { out.put(k, v); break; }
                    out.put(k, String.valueOf(Math.floorMod(r + 4 * t, 16)));
                }
                case "north", "east", "south", "west" -> {
                    sides.put(turn(k, t), v);
                    out.put(k, null);                             // keeps the key's place; filled in below
                }
                default -> out.put(k, v);
            }
        }
        for (Map.Entry<String, String> e : sides.entrySet()) out.put(e.getKey(), e.getValue());
        out.entrySet().removeIf(e -> e.getValue() == null);
        // the side keys back in their usual order
        Map<String, String> ordered = new LinkedHashMap<>();
        for (Map.Entry<String, String> e : out.entrySet()) if (!List.of(HORIZONTAL).contains(e.getKey())) ordered.put(e.getKey(), e.getValue());
        for (String s : HORIZONTAL) if (out.containsKey(s)) ordered.put(s, out.get(s));
        return withProps(blockId(state), ordered);
    }

    // ================================================================================================================ placing
    /** A cell turned clockwise around the anchor: {dx, dz}. */
    public static int[] rotate(int dx, int dz, int turns) {
        return switch (Math.floorMod(turns, 4)) {
            case 1 -> new int[]{-dz, dx};
            case 2 -> new int[]{-dx, -dz};
            case 3 -> new int[]{dz, -dx};
            default -> new int[]{dx, dz};
        };
    }

    /**
     * The turns that make the front face the placer: from the horizontal way they look (Minecraft's 2D value: 0 south, 1 west,
     * 2 north, 3 east).
     */
    public static int turnsFor(int facing2d) {
        return Math.floorMod(facing2d + 2, 4);
    }

    /** One block to set: where, and what (air included). */
    public record Placement(int x, int y, int z, String state, boolean core) {}

    /**
     * Where everything goes. {@code (ax, ay, az)} is the anchor's world cell (the block you clicked, one up); the offset moves
     * the whole design in its own frame (right, up, toward its front) before it's turned.
     */
    public static List<Placement> plan(Design d, int ax, int ay, int az, int turns, int ox, int oy, int oz) {
        List<Placement> out = new ArrayList<>();
        for (int y = 0; y < d.height(); y++) for (int z = 0; z < d.depth(); z++) for (int x = 0; x < d.width(); x++) {
            String s = d.state(d.at(x, y, z));
            if (s == null) continue;
            int[] w = world(d, x, y, z, ax, ay, az, turns, ox, oy, oz);
            out.add(new Placement(w[0], w[1], w[2], rotateState(s, turns), blockId(s).equals(CORE)));
        }
        return out;
    }

    /** A design cell's world position. */
    public static int[] world(Design d, int x, int y, int z, int ax, int ay, int az, int turns, int ox, int oy, int oz) {
        int[] r = rotate(x - d.anchorX() + ox, z - d.anchorZ() + oz, turns);
        return new int[]{ax + r[0], ay + y - d.ground() + oy, az + r[1]};
    }

    /** The protected space in the world {x0, y0, z0, x1, y1, z1}, grown by {@code margin} each way. */
    public static int[] zoneWorld(Design d, int ax, int ay, int az, int turns, int ox, int oy, int oz, int margin) {
        int[] z = d.zoneBox();
        int[] a = world(d, z[0], z[1], z[2], ax, ay, az, turns, ox, oy, oz), b = world(d, z[3], z[4], z[5], ax, ay, az, turns, ox, oy, oz);
        int m = Math.max(0, margin);
        return new int[]{Math.min(a[0], b[0]) - m, Math.min(a[1], b[1]) - m, Math.min(a[2], b[2]) - m,
                Math.max(a[0], b[0]) + m, Math.max(a[1], b[1]) + m, Math.max(a[2], b[2]) + m};
    }

    public static boolean inBox(int[] box, double x, double y, double z) {
        return box != null && box.length == 6 && x >= box[0] && x < box[3] + 1 && y >= box[1] && y < box[4] + 1 && z >= box[2] && z < box[5] + 1;
    }

    public static boolean boxesMeet(int[] a, int[] b) {
        return a[0] <= b[3] && b[0] <= a[3] && a[1] <= b[4] && b[1] <= a[4] && a[2] <= b[5] && b[2] <= a[5];
    }

    /** What's in a cell now, against what the design wants there. */
    public enum Fit { FREE, CLEAR, BLOCKED }

    /**
     * FREE: nothing to replace (air, or already the block). CLEAR: something soft enough to replace (dirt, stone, plants,
     * water). BLOCKED: anything holding things (chests, machines), anything unbreakable, anything harder than replaceHardness.
     */
    public static Fit fit(boolean currentAir, boolean same, boolean fluid, boolean holdsThings, float hardness, BuildRules r) {
        if (currentAir || same) return Fit.FREE;
        if (holdsThings) return Fit.BLOCKED;
        if (fluid) return r.clearFluids() ? Fit.CLEAR : Fit.BLOCKED;
        if (hardness < 0) return Fit.BLOCKED;
        return hardness * 10 <= r.replaceHardness() + 1e-4 ? Fit.CLEAR : Fit.BLOCKED;
    }

    public static int clampOffset(int v, BuildRules r) {
        int m = Math.max(0, r.maxOffset());
        return Math.max(-m, Math.min(m, v));
    }

    // ================================================================================================================ the rules
    public record BuildRules(boolean enabled, boolean consumeKit, int maxDistance, int maxOffset, int replaceHardness, boolean clearFluids,
                             boolean skipBlocked, boolean dropReplaced, int blocksPerTick, int previewSeconds, int maxPerPlayer) {
        public static final BuildRules DEFAULT = new BuildRules(true, true, 24, 16, 30, true, false, false, 0, 60, 3);
    }

    public record CoreRules(int standaloneRadius, int standaloneHp, int hpPercent, int regenPerMinute, int regenDelayMinutes, int fePerHp,
                            int feRepairPerSecond, int capacity, int maxInput, int zoneMargin) {
        public static final CoreRules DEFAULT = new CoreRules(6, 500, 100, 10, 5, 250, 10, 100_000, 1_000, 0);
    }

    public record DamageRules(int spacequake, int explosionPerBlock, int explosionMax, int mining, int wallMiningPercent, boolean ownerExempt,
                              int demStrikePercent, int astStrike, int astRange) {
        public static final DamageRules DEFAULT = new DamageRules(300, 4, 150, 40, 800, true, 100, 3, 16);
    }

    // ================================================================================================================ HP
    public enum Status {
        INTACT("Intact: you're safe inside"), DAMAGED("Damaged: repair it"), BROKEN("Broken: it protects nothing!"), REPAIRING("Repairing");
        public final String text;
        Status(String text) { this.text = text; }
    }

    /** A core's full HP: its design's integrity (or a lone core's), scaled by hpPercent. */
    public static int maxHp(int designIntegrity, CoreRules r) {
        int base = designIntegrity > 0 ? designIntegrity : r.standaloneHp();
        return Math.max(1, (int) Math.round(base * Math.max(1, r.hpPercent()) / 100.0));
    }

    public static Status status(int hp, int max, boolean repairing) {
        if (hp <= 0) return Status.BROKEN;
        if (hp < max) return repairing ? Status.REPAIRING : Status.DAMAGED;
        return Status.INTACT;
    }

    /** A core protects while it has HP. */
    public static boolean protects(int hp) {
        return hp > 0;
    }

    /** A minute's self-repair: none until regenDelayMinutes without damage, never past full, never from 0 (that needs a hand). */
    public static int regen(int hp, int max, long minutesSinceHit, CoreRules r) {
        if (hp <= 0 || hp >= max) return Math.min(hp, max);
        if (minutesSinceHit < Math.max(0, r.regenDelayMinutes())) return hp;
        return Math.min(max, hp + Math.max(0, r.regenPerMinute()));
    }

    /** A second of repair with FE: {HP gained, FE used}. */
    public static int[] feRepair(int hp, int max, long energy, CoreRules r) {
        int want = Math.min(Math.max(0, max - hp), Math.max(0, r.feRepairPerSecond()));
        if (want <= 0 || r.fePerHp() <= 0) return new int[]{0, 0};
        want = (int) Math.min(want, energy / r.fePerHp());
        return new int[]{want, want * r.fePerHp()};
    }

    /** How many of an item to use on a core: no more than its missing HP needs (at least one if any is missing). */
    public static int itemsToUse(int hp, int max, int perItem, int have) {
        if (perItem <= 0 || have <= 0 || hp >= max) return 0;
        int need = (max - hp + perItem - 1) / perItem;
        return Math.min(have, need);
    }

    /** An explosion's toll for the blocks a bunker held. */
    public static int explosionDamage(int blocksHeld, DamageRules r) {
        if (blocksHeld <= 0) return 0;
        return Math.min(Math.max(0, r.explosionMax()), blocksHeld * Math.max(0, r.explosionPerBlock()));
    }

    /** How much slower a bunker's wall mines (1: normal). */
    public static float miningFactor(boolean intact, boolean owner, DamageRules r) {
        if (!intact || owner && r.ownerExempt()) return 1.0F;
        return Math.max(1.0F, r.wallMiningPercent() / 100.0F);
    }

    public static int demStrike(int strike, DamageRules r) {
        return Math.max(0, strike * Math.max(0, r.demStrikePercent()) / 100);
    }

    // ================================================================================================================ the map's colours
    /** A design cell's colour on the picker's map (ARGB): walls grey, glass pale blue, doors and wood brown, the core cyan... */
    public static int mapColour(String state) {
        if (state == null) return 0;
        String id = blockId(state);
        if (id.equals(AIR_STATE)) return 0xFF2A2834;
        if (id.equals(CORE)) return 0xFF39D8F0;
        if (id.contains("glass")) return 0xFFA8D8F0;
        if (id.contains("door") || id.contains("trapdoor") || id.contains("ladder") || id.contains("planks") || id.contains("log") || id.contains("barrel")
                || id.contains("chest") || id.contains("crafting")) return 0xFF9A6A3A;
        if (id.contains("lantern") || id.contains("torch") || id.contains("glowstone") || id.contains("lamp")) return 0xFFF0D060;
        if (id.contains("bed") || id.contains("wool") || id.contains("carpet")) return 0xFFC03A3A;
        if (id.contains("bunker_wall")) return 0xFF8E939C;
        if (id.contains("steel") || id.contains("iron")) return 0xFFC8CCD4;
        if (id.contains("dirt") || id.contains("grass") || id.contains("gravel")) return 0xFF7A5A3A;
        return 0xFF6A6E76;
    }

    // ================================================================================================================ the picker
    /** The design picker's layout (scaled pixels, from the window's top left). */
    public static final class Picker {
        private Picker() {}
        public static final int WIDTH = 320, HEIGHT = 210;
        public static final int LIST_X = 8, LIST_Y = 20, LIST_W = 104, ROW_H = 12, ROWS = 14;
        public static final int MAP_X = 120, MAP_Y = 20, MAP_SIZE = 96;
        public static final int INFO_X = 222, INFO_W = 92;
        public static final int DESC_Y = 132, DESC_LINES = 3, WARN_Y = 161;

        public record Btn(int id, int x, int y, int w, int h, String label) {}

        public static final int FLOOR_DOWN = 0, FLOOR_UP = 1, TURN_LEFT = 2, TURN_RIGHT = 3, UP = 4, DOWN = 5, LEFT = 6, RIGHT = 7, FWD = 8, BACK = 9,
                PREVIEW = 10, BUILD = 11;

        public static final List<Btn> BUTTONS = List.of(
                new Btn(FLOOR_DOWN, MAP_X, 118, 14, 12, "<"), new Btn(FLOOR_UP, MAP_X + MAP_SIZE - 14, 118, 14, 12, ">"),
                new Btn(TURN_LEFT, 120, 172, 40, 14, "Turn L"), new Btn(TURN_RIGHT, 162, 172, 40, 14, "Turn R"),
                new Btn(UP, 204, 172, 24, 14, "Up"), new Btn(DOWN, 230, 172, 32, 14, "Down"),
                new Btn(LEFT, 120, 188, 26, 14, "Left"), new Btn(RIGHT, 148, 188, 30, 14, "Right"), new Btn(FWD, 180, 188, 24, 14, "Fwd"),
                new Btn(BACK, 206, 188, 28, 14, "Back"), new Btn(PREVIEW, 238, 188, 44, 14, "Preview"), new Btn(BUILD, 284, 188, 30, 14, "Build"));

        /** The info lines beside the map. The move is shown as you see it: right, up, forward (away from you). */
        public static List<String> info(Design d, int turns, int ox, int oy, int oz, CoreRules r) {
            List<String> out = new ArrayList<>();
            out.add(d.name());
            out.add(d.kind().label);
            out.add(tierName(d.tier()) + " kit");
            out.add(d.size());
            out.add("HP " + String.format(Locale.ROOT, "%,d", maxHp(d.integrity(), r)));
            int f = d.floors();
            out.add(f + (f == 1 ? " floor" : " floors"));
            out.add("Facing " + HORIZONTAL[Math.floorMod(2 + Math.floorMod(turns, 4), 4)]);
            out.add("Moved " + ox + "," + oy + "," + -oz);               // right, up, forward (away from you)
            return out;
        }

        /** Why it can't be built from this kit (null: it can). */
        public static String blocker(Design d, int kitTier, boolean disabled, boolean rule) {
            if (!rule) return "Bunker kits are off on this server";
            if (disabled) return "This design is off on this server";
            if (d.tier() > kitTier) return "Needs a " + tierName(d.tier()) + " Bunker Kit";
            return null;
        }

        /** The floor's label under the map. */
        public static String floorLabel(Design d, int floor) {
            int rel = floor - d.ground();
            String where = rel == 0 ? "ground" : rel > 0 ? "up " + rel : "down " + -rel;
            return "F" + (floor + 1) + " " + where;
        }

        /** The map's cell size in pixels: the whole floor fits the square. */
        public static int cell(Design d) {
            return Math.max(1, Math.min(10, MAP_SIZE / Math.max(1, Math.max(d.width(), d.depth()))));
        }
    }
}
