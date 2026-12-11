package datealive;

import java.util.ArrayList;
import java.util.List;

/**
 * The Earth–orbit uplink (docs/35), as plain rules: an Uplink Dish on Earth, linked to its owner's Uplink Array in orbit,
 * decrypts DEM Data Cores into Fabricator Blueprints, scans the land around it from above (a map and what's on it), and calls
 * down an orbital strike on a spot it has scanned. What it can do now and why not, what a decrypted core turns into, the map's
 * cells and colours, the marks, a strike's reach and damage, and the window's layout. No Minecraft classes here.
 */
public final class Uplink {
    private Uplink() {}

    // ================================================================================================================ the dish
    public enum Status {
        READY("Ready: decrypt, scan or strike"), NOT_EARTH("Only works on Earth (the Overworld)"), NO_SKY("Needs open sky above it"),
        NO_ARRAY("No Uplink Array of yours in orbit"), DECRYPTING("Decrypting"), NO_POWER("Not enough power"), OUTPUT_FULL("Take out the blueprint first"),
        DONE("Decrypted: a blueprint");
        public final String text;

        Status(String text) { this.text = text; }

        public static Status of(int i) {
            return i >= 0 && i < values().length ? values()[i] : READY;
        }
    }

    /**
     * The dish's numbers: its power; decrypting (seconds, FE a tick); scanning (how far, FE, seconds between); striking (FE,
     * seconds between, the warning in ticks, how far it reaches, its damage at the middle and at the edge in percent, a crater's
     * radius when gamerule orbitalStrikeCraters is on).
     */
    public record Rules(int capacity, int maxInput, int decryptSeconds, int decryptFePerTick, int scanRadius, int scanFe, int scanCooldown,
                        int strikeFe, int strikeCooldown, int strikeWarningTicks, int strikeRadius, int strikeDamage, int strikeEdgePercent, int craterRadius) {
        public static final Rules DEFAULT = new Rules(2_000_000, 10_000, 90, 200, 128, 50_000, 30, 1_500_000, 300, 60, 6, 40, 25, 3);
    }

    /** Why it can't work at all now (null: it can). */
    public static Status blocked(boolean earth, boolean sky, boolean linked) {
        if (!earth) return Status.NOT_EARTH;
        if (!sky) return Status.NO_SKY;
        if (!linked) return Status.NO_ARRAY;
        return null;
    }

    /** Why a scan can't happen now (null: it can). */
    public static String scanRefusal(boolean earth, boolean sky, boolean linked, long energy, int cooldownLeft, Rules r) {
        Status b = blocked(earth, sky, linked);
        if (b != null) return b.text;
        if (cooldownLeft > 0) return "The array is still turning (" + cooldownLeft + "s)";
        if (energy < Math.max(0, r.scanFe())) return "A scan takes " + fe(r.scanFe()) + " FE";
        return null;
    }

    /** Why a strike can't happen now (null: it can). */
    public static String strikeRefusal(boolean allowed, boolean earth, boolean sky, boolean linked, long energy, int cooldownLeft, boolean inReach, boolean loaded, Rules r) {
        if (!allowed) return "Orbital strikes are off in this world";
        Status b = blocked(earth, sky, linked);
        if (b != null) return b.text;
        if (!inReach) return "That's out of reach (" + Math.max(0, r.scanRadius()) + " blocks)";
        if (!loaded) return "Nobody's near enough to see it land: no strike";
        if (cooldownLeft > 0) return "The array's lens is still cooling (" + cooldownLeft + "s)";
        if (energy < Math.max(0, r.strikeFe())) return "A strike takes " + fe(r.strikeFe()) + " FE";
        return null;
    }

    /** FE written short: 50,000 is "50k", 1,500,000 is "1.5M". */
    public static String fe(long v) {
        if (v >= 1_000_000) return (v % 1_000_000 == 0 ? String.valueOf(v / 1_000_000) : String.valueOf(Math.round(v / 100_000.0) / 10.0)) + "M";
        if (v >= 1_000) return (v % 1_000 == 0 ? String.valueOf(v / 1_000) : String.valueOf(Math.round(v / 100.0) / 10.0)) + "k";
        return String.valueOf(Math.max(0, v));
    }

    /** Seconds left of a cooldown that ends at {@code until} (game ticks). */
    public static int left(long now, long until) {
        return until <= now ? 0 : (int) ((until - now + 19) / 20);
    }

    // ================================================================================================================ decrypting
    /** What a DEM Data Core can decrypt into: blueprint families with weights ("id weight"). */
    public static final List<String> FAMILIES = List.of("mk2_suit 1", "modules_2 1", "sniper 1", "mk3_suit 2", "modules_3 2", "blaster 2", "dem_mk2 2", "dem_mk3 2");
    /** The blueprint's quality, weights from Common to Legendary. */
    public static final int[] QUALITY = {0, 30, 40, 22, 8};

    public record Weighted(String id, int weight) {}

    /** The "id weight" lines read (a missing weight is 1; bad or 0 weights are left out). */
    public static List<Weighted> weights(List<String> lines) {
        List<Weighted> out = new ArrayList<>();
        if (lines == null) return out;
        for (String l : lines) {
            if (l == null) continue;
            String[] w = l.trim().split("\\s+");
            if (w.length == 0 || w[0].isEmpty()) continue;
            int n = 1;
            if (w.length > 1) {
                try {
                    n = Integer.parseInt(w[1]);
                } catch (NumberFormatException e) {
                    continue;
                }
            }
            if (n > 0) out.add(new Weighted(w[0], n));
        }
        return out;
    }

    /** A pick by weight, {@code roll} in [0, 1): the id (null: nothing to pick). */
    public static String pick(List<String> lines, double roll) {
        List<Weighted> w = weights(lines);
        long total = 0;
        for (Weighted x : w) total += x.weight();
        if (total <= 0) return null;
        double at = Math.max(0, Math.min(0.999_999_999, roll)) * total;
        for (Weighted x : w) {
            if (at < x.weight()) return x.id();
            at -= x.weight();
        }
        return w.get(w.size() - 1).id();
    }

    /** A quality by weight (0 Common ... 4 Legendary), {@code roll} in [0, 1). All weights 0: Common. */
    public static int quality(int[] weights, double roll) {
        long total = 0;
        for (int i = 0; i < Math.min(5, weights.length); i++) total += Math.max(0, weights[i]);
        if (total <= 0) return 0;
        double at = Math.max(0, Math.min(0.999_999_999, roll)) * total;
        for (int i = 0; i < Math.min(5, weights.length); i++) {
            int w = Math.max(0, weights[i]);
            if (at < w) return i;
            at -= w;
        }
        return 0;
    }

    // ================================================================================================================ the map
    /** The map is MAP by MAP cells, the scanned square split evenly. */
    public static final int MAP = 128;

    /** Blocks a cell spans (at least 1). */
    public static double cell(int radius) {
        return Math.max(1, radius) * 2.0 / MAP;
    }

    /** The cell an offset from the dish falls in, or -1 outside the scanned square. */
    public static int cellOf(int d, int radius) {
        int r = Math.max(1, radius);
        if (d < -r || d >= r) return -1;
        return Math.min(MAP - 1, (int) Math.floor((d + r) / cell(r)));
    }

    /**
     * The block a cell stands for, as an offset from the dish: its middle one when a cell spans two blocks or more, else the
     * first that starts in it (so the block's cell is that cell, whenever a cell spans a block or more).
     */
    public static int offsetOf(int c, int radius) {
        int r = Math.max(1, radius);
        double s = cell(r);
        return s >= 2 ? (int) Math.floor(-r + c * s + s / 2) : (int) Math.ceil(-r + c * s);
    }

    /** A map cell's shade, as vanilla maps do it: higher than the cell to the north is lit (2), lower is shaded (0). */
    public static int shade(int y, int northY) {
        return y > northY ? 2 : y < northY ? 0 : 1;
    }

    /** A cell as one byte's worth: its map colour's id (1-63) and shade; 0 is unknown (not loaded, or nothing there). */
    public static int pack(int colourId, int shade) {
        if (colourId <= 0 || colourId > 63) return 0;
        return colourId * 4 + Math.max(0, Math.min(2, shade));
    }

    public static int colourId(int packed) { return (packed & 0xFF) >> 2; }

    public static int shadeOf(int packed) { return packed & 3; }

    /** A map colour shaded (0 dark, 1 plain, 2 lit), opaque ARGB. */
    public static int rgb(int baseRgb, int shade) {
        int f = shade <= 0 ? 180 : shade == 1 ? 220 : 255;
        int r = ((baseRgb >> 16) & 0xFF) * f / 255, g = ((baseRgb >> 8) & 0xFF) * f / 255, b = (baseRgb & 0xFF) * f / 255;
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    // ================================================================================================================ what's on it
    public enum Mark {
        SPIRIT("Spirit", 0xFFFF7EC8), DEM("DEM", 0xFFFF3030), WRECK("Wreck", 0xFF9A1A1A), PLAYER("Player", 0xFFFFFFFF), HOSTILE("Hostile", 0xFFFFA030);
        public final String title;
        public final int colour;

        Mark(String title, int colour) {
            this.title = title;
            this.colour = colour;
        }

        public static Mark of(int i) {
            return i >= 0 && i < values().length ? values()[i] : HOSTILE;
        }
    }

    public record Marker(Mark mark, int dx, int dz, String name) {}

    /** At most this many marks a scan (the nearest). */
    public static final int MAX_MARKS = 256;

    /** The marks to send: in reach, nearest first, at most MAX_MARKS. */
    public static List<Marker> nearest(List<Marker> all, int radius) {
        List<Marker> out = new ArrayList<>();
        for (Marker m : all) if (inReach(m.dx(), m.dz(), radius)) out.add(m);
        out.sort((a, b) -> Long.compare((long) a.dx() * a.dx() + (long) a.dz() * a.dz(), (long) b.dx() * b.dx() + (long) b.dz() * b.dz()));
        return out.size() > MAX_MARKS ? new ArrayList<>(out.subList(0, MAX_MARKS)) : out;
    }

    // ================================================================================================================ a strike
    /** Whether a spot is in reach: within the scan's radius, round. */
    public static boolean inReach(int dx, int dz, int radius) {
        return (long) dx * dx + (long) dz * dz <= (long) radius * radius;
    }

    /** The damage {@code distance} blocks from the middle: full there, down to strikeEdgePercent at the edge, none past it. */
    public static float damage(double distance, Rules r) {
        if (distance < 0) return 0;
        if (r.strikeRadius() <= 0) return distance == 0 ? Math.max(0, r.strikeDamage()) : 0;
        if (distance > r.strikeRadius()) return 0;
        double edge = Math.max(0, Math.min(100, r.strikeEdgePercent())) / 100.0;
        return (float) (Math.max(0, r.strikeDamage()) * (1 - (1 - edge) * distance / r.strikeRadius()));
    }

    /** Whether a block goes in a crater: within its radius (round), breakable, not too hard, holding nothing. */
    public static boolean crater(double distance, int radius, float hardness, boolean holdsSomething) {
        return distance <= radius && hardness >= 0 && hardness < 50 && !holdsSomething;
    }

    // ================================================================================================================ the window
    public static final class Layout {
        private Layout() {}

        public static final int W = 256, H = 254, PLAYER_X = 48, PLAYER_Y = 176;
        /** The map: one GUI pixel a cell. */
        public static final int MAP_X = 8, MAP_Y = 18;
        /** The right side: decrypting (its slots and arrow), the Scan button, the target line, the Fire button, the legend. */
        public static final int SIDE_X = 144, SIDE_W = 104, IN_X = 146, IN_Y = 28, OUT_X = 228, OUT_Y = 28, ARROW_X = 166, ARROW_Y = 33, ARROW_W = 58;
        public static final int SCAN_Y = 56, SCAN_INFO_Y = 72, TARGET_Y = 86, FIRE_Y = 96, FIRE_INFO_Y = 112, LEGEND_Y = 124, LEGEND_ROW = 9, BUTTON_H = 14;
        public static final int STATUS_Y = 150, POWER_Y = 160, BAR_X0 = 8, BAR_X1 = 248;

        /** The map cell under the mouse, as {x, z} (null: off the map). */
        public static int[] mapCell(double mx, double my) {
            if (mx < MAP_X || my < MAP_Y || mx >= MAP_X + MAP || my >= MAP_Y + MAP) return null;
            return new int[]{(int) (mx - MAP_X), (int) (my - MAP_Y)};
        }

        /** 1 Scan, 2 Fire, 0 neither. */
        public static int button(double mx, double my) {
            if (in(mx, my, SIDE_X, SCAN_Y, SIDE_W, BUTTON_H)) return 1;
            if (in(mx, my, SIDE_X, FIRE_Y, SIDE_W, BUTTON_H)) return 2;
            return 0;
        }

        public static boolean in(double mx, double my, int x, int y, int w, int h) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }

        /** A legend entry's place: two columns. */
        public static int[] legend(int i) {
            return new int[]{SIDE_X + (i % 2) * (SIDE_W / 2), LEGEND_Y + (i / 2) * LEGEND_ROW};
        }
    }
}
