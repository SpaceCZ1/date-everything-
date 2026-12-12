package datealive;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntUnaryOperator;

/**
 * Jobs a spirit can do around her bed. Plain Java (SpiritHomeGoal does the Minecraft side).
 *
 * Every spirit has 3 random jobs. Which ones she actually does depends on her area (fishing needs water, farming needs
 * crops...) and on which ones you switched off in the Spirit Journal. Farming, guarding and animal care really happen in
 * the world; fishing, mining, woodcutting, cooking and gathering produce items while she works at a matching spot.
 * Everything she makes goes into a chest next to her bed.
 */
public final class SpiritJobs {
    private SpiritJobs() {}

    public enum Job {
        FARMING("Farming"), FISHING("Fishing"), WOODCUTTING("Woodcutting"), MINING("Mining"),
        COOKING("Cooking"), GUARDING("Guarding"), ANIMAL_CARE("Animal care"), GATHERING("Gathering");

        public final String label;

        Job(String label) { this.label = label; }

        public static Job of(String name) {
            for (Job j : values()) if (j.name().equals(name)) return j;
            return null;
        }
    }

    public static final int JOBS_PER_SPIRIT = 3;
    public static final int MIN_RADIUS = 4, MAX_RADIUS = 32, DEFAULT_RADIUS = 12;
    /** Each job gets this long before she moves on to the next one. */
    public static final int SHIFT_TICKS = 2400;

    /** What a scan of her area found. */
    public record Census(int crops, int matureCrops, int water, int logs, int stone, int cookers, int animals,
                         int chickens, int sheep, int flowers, int berries, int grass, boolean chest) {
        public static final Census EMPTY = new Census(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, false);
    }

    /** Can she do this job here, and why (or why not). */
    public record Fit(boolean ok, String why) {}

    public static Fit fit(Job job, Census c) {
        return switch (job) {
            case FARMING -> c.crops() > 0 ? new Fit(true, c.crops() + " crops") : new Fit(false, "needs planted crops");
            case FISHING -> c.water() >= 6 ? new Fit(true, "water nearby") : new Fit(false, "needs water (6+ blocks)");
            case WOODCUTTING -> c.logs() >= 4 ? new Fit(true, "trees nearby") : new Fit(false, "needs trees");
            case MINING -> c.stone() >= 12 ? new Fit(true, "stone to work") : new Fit(false, "needs open stone");
            case COOKING -> c.cookers() > 0 ? new Fit(true, "raw food in her chest gets cooked") : new Fit(false, "needs a furnace, smoker or campfire");
            case GUARDING -> new Fit(true, "keeps monsters away");
            case ANIMAL_CARE -> c.animals() >= 2 ? new Fit(true, c.animals() + " animals") : new Fit(false, "needs 2+ farm animals");
            case GATHERING -> c.flowers() + c.berries() + c.grass() >= 4 ? new Fit(true, "plants to gather") : new Fit(false, "needs flowers, grass or berries");
        };
    }

    /** 3 different jobs. */
    public static List<Job> pick(IntUnaryOperator rnd) {
        List<Job> pool = new ArrayList<>(List.of(Job.values()));
        List<Job> out = new ArrayList<>();
        while (out.size() < JOBS_PER_SPIRIT) out.add(pool.remove(rnd.applyAsInt(pool.size())));
        return out;
    }

    /** The jobs she will actually do: hers, switched on, and possible in her area. */
    public static List<Job> active(List<Job> jobs, Set<Job> off, Census census) {
        List<Job> out = new ArrayList<>();
        for (Job j : jobs) if (!off.contains(j) && fit(j, census).ok()) out.add(j);
        return out;
    }

    /** The next job after `current` in her rotation (or the first one). */
    public static Job next(List<Job> active, Job current) {
        if (active.isEmpty()) return null;
        int i = current == null ? -1 : active.indexOf(current);
        return active.get((i + 1) % active.size());
    }

    public static int clampRadius(int r) {
        return Math.max(MIN_RADIUS, Math.min(MAX_RADIUS, r));
    }

    /** She sleeps at night (and wakes at dawn). */
    public static boolean night(long dayTime) {
        long t = Math.floorMod(dayTime, 24000L);
        return t >= 12500 && t < 23500;
    }

    // =================================================================================================================
    // SAVING
    // =================================================================================================================

    public static String join(Iterable<Job> jobs) {
        StringBuilder sb = new StringBuilder();
        for (Job j : jobs) {
            if (sb.length() > 0) sb.append(',');
            sb.append(j.name());
        }
        return sb.toString();
    }

    public static List<Job> parse(String csv) {
        List<Job> out = new ArrayList<>();
        if (csv == null) return out;
        for (String s : csv.split(",")) {
            Job j = Job.of(s.trim());
            if (j != null && !out.contains(j)) out.add(j);
        }
        return out;
    }

    public static Set<Job> parseSet(String csv) {
        Set<Job> out = EnumSet.noneOf(Job.class);
        out.addAll(parse(csv));
        return out;
    }

    // =================================================================================================================
    // WHAT SIMULATED WORK PRODUCES
    // =================================================================================================================

    public record Loot(String item, int weight, int min, int max) {}

    public static final List<Loot> FISHING = List.of(
            new Loot("minecraft:cod", 60, 1, 2), new Loot("minecraft:salmon", 25, 1, 1), new Loot("minecraft:tropical_fish", 5, 1, 1),
            new Loot("minecraft:pufferfish", 5, 1, 1), new Loot("minecraft:ink_sac", 4, 1, 1), new Loot("minecraft:nautilus_shell", 1, 1, 1));
    public static final List<Loot> MINING = List.of(
            new Loot("minecraft:cobblestone", 600, 2, 4), new Loot("minecraft:coal", 150, 1, 2), new Loot("minecraft:raw_iron", 100, 1, 2),
            new Loot("minecraft:raw_copper", 80, 1, 3), new Loot("minecraft:redstone", 30, 2, 4), new Loot("minecraft:lapis_lazuli", 20, 2, 4),
            new Loot("minecraft:raw_gold", 15, 1, 1), new Loot("minecraft:diamond", 5, 1, 1));

    /** What cooking turns raw food into. */
    public static final Map<String, String> COOKED = Map.ofEntries(
            Map.entry("minecraft:beef", "minecraft:cooked_beef"), Map.entry("minecraft:porkchop", "minecraft:cooked_porkchop"),
            Map.entry("minecraft:chicken", "minecraft:cooked_chicken"), Map.entry("minecraft:mutton", "minecraft:cooked_mutton"),
            Map.entry("minecraft:rabbit", "minecraft:cooked_rabbit"), Map.entry("minecraft:cod", "minecraft:cooked_cod"),
            Map.entry("minecraft:salmon", "minecraft:cooked_salmon"), Map.entry("minecraft:potato", "minecraft:baked_potato"),
            Map.entry("minecraft:kelp", "minecraft:dried_kelp"));

    /** Gathering: what her area offers, weighted by how much of it there is. */
    public static List<Loot> gathering(Census c, String flowerItem) {
        List<Loot> out = new ArrayList<>();
        if (c.flowers() > 0 && flowerItem != null) out.add(new Loot(flowerItem, c.flowers(), 1, 2));
        if (c.berries() > 0) out.add(new Loot("minecraft:sweet_berries", c.berries() * 2, 1, 3));
        if (c.grass() > 0) out.add(new Loot("minecraft:wheat_seeds", c.grass(), 1, 2));
        return out;
    }

    /** One roll: item id and count, or null for an empty table. */
    public static Map.Entry<String, Integer> roll(List<Loot> table, IntUnaryOperator rnd) {
        int total = 0;
        for (Loot l : table) total += Math.max(0, l.weight());
        if (total <= 0) return null;
        int r = rnd.applyAsInt(total);
        for (Loot l : table) {
            r -= Math.max(0, l.weight());
            if (r < 0) {
                int count = l.min() + (l.max() > l.min() ? rnd.applyAsInt(l.max() - l.min() + 1) : 0);
                return Map.entry(l.item(), count);
            }
        }
        return null;
    }

    /** "Farming: 12 crops · Fishing: needs water (6+ blocks) · Mining (off)" for one spirit. */
    public static Map<Job, String> describe(List<Job> jobs, Set<Job> off, Census census) {
        Map<Job, String> out = new LinkedHashMap<>();
        for (Job j : jobs) {
            Fit f = fit(j, census);
            out.put(j, off.contains(j) ? "switched off" : (f.ok() ? "✔ " : "✘ ") + f.why());
        }
        return out;
    }
}
