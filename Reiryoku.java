package datealive;

import java.util.List;

/**
 * Raw Reiryoku, and the spacequakes it starts. Plain Java (the blocks and the events use it):
 *  - fissures: rare cracks in the world that hold raw Reiryoku and slowly refill;
 *  - the Fissure Extractor: a machine built over a fissure that draws it into Reiryoku Containers;
 *  - the spacequake ritual: a Blank Ritual with full containers around it, and a Spirit Formula, starts a spacequake (a random
 *    spirit, an AST squad, a crater unless a shelter is near);
 *  - the CR-Units made with it at the Fabricator (Mk II, Mk III and DEM pieces take full containers).
 * All the numbers come from the config ([reiryoku], [fissures], [extractor], [ritual], [spacequakes]) and the gamerules.
 */
public final class Reiryoku {
    private Reiryoku() {}

    /** Ticks in a Minecraft day: fissures recharge by the day. */
    public static final int DAY = 24000;

    // =================================================================================================================
    // THE RULES
    // =================================================================================================================

    /**
     * @param generate whether new chunks get fissures (config only: world generation can't read gamerules)
     * @param rarity one fissure in this many chunks, on average
     * @param capacityMin the least a fissure holds (each one's is rolled between min and max)
     * @param capacityMax the most
     * @param rechargePerDay what it gets back each Minecraft day (20 minutes); gamerule fissureRecharge false: none
     */
    public record FissureRules(boolean generate, int rarity, int capacityMin, int capacityMax, int rechargePerDay) {
        public static final FissureRules DEFAULT = new FissureRules(true, 160, 2000, 4000, 1000);
    }

    /**
     * @param perSecond Reiryoku the Extractor draws each second
     * @param fePerTick power it uses while it draws (0: it needs none)
     * @param energyCapacity power it holds
     * @param maxInput the most power it takes in a tick
     */
    public record ExtractorRules(int perSecond, int fePerTick, int energyCapacity, int maxInput) {
        public static final ExtractorRules DEFAULT = new ExtractorRules(50, 20, 20_000, 1_000);
    }

    /**
     * @param containers full Reiryoku Containers the ritual needs on the spots around it (1 to 8)
     * @param perContainer Reiryoku each of them gives (it's taken out; at most a container's capacity)
     * @param clearRadius no other player may be this close (0: anyone may be)
     * @param cooldownMinutes real minutes before the same player can start another (0: none)
     */
    public record RitualRules(int containers, int perContainer, int clearRadius, int cooldownMinutes) {
        public static final RitualRules DEFAULT = new RitualRules(8, 1000, 100, 60);
    }

    /** The spirits a spacequake can bring. */
    public static final List<String> SPIRITS = List.of("sandalphon", "zafkiel", "camael", "zadkiel", "raphael", "gabriel", "haniel", "metatron",
            "rasiel", "michael");

    /**
     * @param countdownSeconds the warning before it strikes
     * @param craterRadius the crater's size (gamerule spacequakeCraters false: no crater)
     * @param squadSize the AST Wizards who come for the spirit
     * @param fissureChance percent chance a spacequake leaves a fissure where it struck
     * @param spirits which spirits can come (one at random)
     */
    public record QuakeRules(int countdownSeconds, int craterRadius, int squadSize, int fissureChance, List<String> spirits) {
        public static final QuakeRules DEFAULT = new QuakeRules(60, 25, 4, 25, SPIRITS);
    }

    /**
     * Everything together.
     * @param containerCapacity Reiryoku one container holds
     * @param suitPerContainer how full each container in a Fabricator recipe must be (0: an empty one will do)
     */
    public record Rules(int containerCapacity, int suitPerContainer, FissureRules fissures, ExtractorRules extractor, RitualRules ritual,
                        QuakeRules quakes) {
        public static final Rules DEFAULT = new Rules(1000, 1000, FissureRules.DEFAULT, ExtractorRules.DEFAULT, RitualRules.DEFAULT, QuakeRules.DEFAULT);

        /** How full a container must be for the Fabricator (never more than it holds). */
        public int suitNeed() {
            return Math.max(0, Math.min(suitPerContainer, containerCapacity));
        }

        /** How many full containers the ritual needs (1 to 8). */
        public int ritualContainers() {
            return Math.max(1, Math.min(RING.length, ritual.containers()));
        }

        /** What each of them gives the ritual (never more than a container holds). */
        public int ritualNeed() {
            return Math.max(0, Math.min(ritual.perContainer(), containerCapacity));
        }
    }

    // =================================================================================================================
    // FISSURES
    // =================================================================================================================

    /**
     * A fissure: what it held at tick {@code last}, and what it holds at most. It refills with time whether its chunk is loaded or
     * not, so it's worked out when someone asks.
     */
    public record Fissure(int stored, int capacity, long last) {
        /** What it holds at {@code now}. */
        public int charge(long now, int perDay) {
            return settle(now, perDay).stored;
        }

        /** Brought up to {@code now}: the recharge since {@code last} added, the part of a point not yet earned kept for later. */
        public Fissure settle(long now, int perDay) {
            int cap = Math.max(0, capacity), have = Math.max(0, Math.min(stored, cap));
            if (perDay <= 0 || now <= last || have >= cap) return new Fissure(have, cap, Math.max(now, last));
            long gain = (now - last) * perDay / DAY;
            if (have + gain >= cap) return new Fissure(cap, cap, now);
            long used = gain * DAY / perDay;                             // the ticks those points took; the rest carries over
            return new Fissure(have + (int) gain, cap, last + used);
        }

        /** After {@code amount} is drawn at {@code now} (never more than it has). */
        public Fissure take(long now, int perDay, int amount) {
            Fissure s = settle(now, perDay);
            int got = Math.max(0, Math.min(amount, s.stored));
            long from = s.stored >= s.capacity ? now : s.last;         // a full one starts refilling from now
            return new Fissure(s.stored - got, s.capacity, from);
        }

        /** Ticks until it's full again (0: it is; -1: it never will be). */
        public long ticksToFull(long now, int perDay) {
            Fissure s = settle(now, perDay);
            if (s.stored >= s.capacity) return 0;
            if (perDay <= 0) return -1;
            long missing = s.capacity - s.stored;
            long earned = (now - s.last) * perDay;                     // part of the next point, in point-ticks
            return Math.max(1, (missing * DAY - earned + perDay - 1) / perDay);
        }
    }

    /** How brightly a fissure glows (its block's light and particles): 0 nearly empty (dormant), then 1, 2, 3 (full). */
    public static int glow(int charge, int capacity) {
        if (capacity <= 0) return 0;
        long pct = (long) Math.max(0, charge) * 100 / capacity;
        return pct < 10 ? 0 : pct < 40 ? 1 : pct < 75 ? 2 : 3;
    }

    /** A new fissure's capacity, from a random number (any int). */
    public static int rollCapacity(int random, FissureRules r) {
        int lo = Math.max(1, Math.min(r.capacityMin(), r.capacityMax())), hi = Math.max(lo, Math.max(r.capacityMin(), r.capacityMax()));
        return lo + Math.floorMod(random, hi - lo + 1);
    }

    /** "2,340 / 3,200 Reiryoku · full in 13 min" (or "full", "doesn't refill"). */
    public static String fissureText(int charge, int capacity, long ticksToFull) {
        String when = ticksToFull == 0 ? "full" : ticksToFull < 0 ? "doesn't refill" : "full in " + duration(ticksToFull);
        return String.format("%,d / %,d Reiryoku · %s", charge, capacity, when);
    }

    /** "45 s", "13 min", "2 h 5 min" (real time, 20 ticks a second). */
    public static String duration(long ticks) {
        long secs = (ticks + 19) / 20;
        if (secs < 60) return secs + " s";
        long mins = (secs + 59) / 60;
        return mins < 60 ? mins + " min" : mins / 60 + " h" + (mins % 60 == 0 ? "" : " " + mins % 60 + " min");
    }

    /** The Crystal Radar finds (loaded) fissures this far away. */
    public static final int RADAR_RANGE = 160;

    /**
     * The Crystal Radar's line: the nearest Sephira Crystal and the nearest fissure (a distance of -1: none found).
     * "Crystal 40m [EAST] · Fissure 84m [NORTH-EAST], 2,340 Reiryoku"
     */
    public static String radarText(int crystalDist, String crystalDir, int fissureDist, String fissureDir, int fissureCharge) {
        if (crystalDist < 0 && fissureDist < 0) return "No Sephira Crystals or fissures detected in range.";
        String c = crystalDist < 0 ? "" : "Crystal " + crystalDist + "m " + crystalDir;
        String f = fissureDist < 0 ? "" : String.format("Fissure %dm %s, %,d Reiryoku", fissureDist, fissureDir, Math.max(0, fissureCharge));
        return "Signal Detected: " + c + (c.isEmpty() || f.isEmpty() ? "" : " · ") + f;
    }

    // =================================================================================================================
    // CONTAINERS
    // =================================================================================================================

    /** How full a container looks (its block): 0 empty, 1..3 partly, 4 full. */
    public static int fillLevel(int amount, int capacity) {
        if (amount <= 0 || capacity <= 0) return 0;
        if (amount >= capacity) return 4;
        return 1 + (int) ((long) amount * 3 / capacity);
    }

    public static String containerText(int amount, int capacity) {
        return String.format("%,d / %,d Reiryoku", Math.max(0, amount), Math.max(0, capacity));
    }

    // =================================================================================================================
    // THE FISSURE EXTRACTOR
    // =================================================================================================================

    /** The 8 spots around the fissure, at its height, that take Extractor Casings (dx, dz). The Extractor goes on top of the fissure. */
    public static final int[][] CASINGS = {{-1, -1}, {0, -1}, {1, -1}, {-1, 0}, {1, 0}, {-1, 1}, {0, 1}, {1, 1}};

    public static String casingProblem(int missing) {
        return missing + (missing == 1 ? " Extractor Casing" : " Extractor Casings") + " missing around the fissure";
    }

    /** The same, short enough for the Extractor's window. */
    public static String casingShort(int missing) {
        return missing + (missing == 1 ? " Extractor Casing" : " Extractor Casings") + " missing";
    }

    /** One tick of drawing: {@code perSecond} spread over 20 ticks. Returns {amount this tick, what carries to the next (0..19)}. */
    public static int[] step(int carried, int perSecond) {
        int total = Math.max(0, carried) + Math.max(0, perSecond);
        return new int[]{total / 20, total % 20};
    }

    public enum ExtractorStatus {
        NO_FISSURE, NOT_BUILT, NO_CONTAINER, OUTPUT_FULL, DORMANT, NO_POWER, WORKING;

        public boolean working() {
            return this == WORKING;
        }
    }

    /**
     * What the Extractor is doing, in the order a player fixes things.
     * @param filling whether a container is being filled now
     * @param waiting whether there are containers waiting to be filled
     * @param outputRoom whether a full container could go out (only matters when a new one would start)
     */
    public static ExtractorStatus status(boolean fissure, int missingCasings, boolean filling, boolean waiting, boolean outputRoom, int fissureCharge,
                                         int energy, int fePerTick) {
        if (!fissure) return ExtractorStatus.NO_FISSURE;
        if (missingCasings > 0) return ExtractorStatus.NOT_BUILT;
        if (!filling && !waiting) return ExtractorStatus.NO_CONTAINER;
        if (!filling && !outputRoom) return ExtractorStatus.OUTPUT_FULL;
        if (fissureCharge <= 0) return ExtractorStatus.DORMANT;
        if (fePerTick > 0 && energy < fePerTick) return ExtractorStatus.NO_POWER;
        return ExtractorStatus.WORKING;
    }

    public static String text(ExtractorStatus s) {
        return switch (s) {
            case NO_FISSURE -> "No fissure under it";
            case NOT_BUILT -> "Extractor Casings missing";
            case NO_CONTAINER -> "Put in a Reiryoku Container";
            case OUTPUT_FULL -> "Take out the full containers";
            case DORMANT -> "The fissure is dormant";
            case NO_POWER -> "Not enough power";
            case WORKING -> "Extracting...";
        };
    }

    // =================================================================================================================
    // THE RITUAL
    // =================================================================================================================

    /** The 8 spots around a Blank Ritual, two blocks out at its height, that take the Reiryoku Containers (dx, dz). */
    public static final int[][] RING = {{0, -2}, {2, -2}, {2, 0}, {2, 2}, {0, 2}, {-2, 2}, {-2, 0}, {-2, -2}};

    public enum RitualStatus {
        OFF, NO_FORMULA, CONTAINERS, COOLDOWN, CROWDED, BUSY, READY;

        public boolean ready() {
            return this == READY;
        }
    }

    /**
     * Whether a ritual can start, in the order a player fixes things.
     * @param full the containers on the ring holding at least what the ritual takes from each
     * @param cooldownTicks ticks before this player may start another (0: now)
     * @param crowded another player is too close
     * @param busy a spacequake is already coming here
     */
    public static RitualStatus ritual(boolean enabled, boolean formula, int full, Rules r, long cooldownTicks, boolean crowded, boolean busy) {
        if (!enabled) return RitualStatus.OFF;
        if (!formula) return RitualStatus.NO_FORMULA;
        if (full < r.ritualContainers()) return RitualStatus.CONTAINERS;
        if (cooldownTicks > 0) return RitualStatus.COOLDOWN;
        if (crowded) return RitualStatus.CROWDED;
        if (busy) return RitualStatus.BUSY;
        return RitualStatus.READY;
    }

    public static String text(RitualStatus s, int full, Rules r, long cooldownTicks) {
        return switch (s) {
            case OFF -> "Spacequake rituals don't work in this world.";
            case NO_FORMULA -> full + " of " + r.ritualContainers() + " full Reiryoku Containers around it. Use a Spirit Formula on it to start the ritual.";
            case CONTAINERS -> "Only " + full + " of " + r.ritualContainers() + " full Reiryoku Containers around it (they go on the 8 spots two blocks out).";
            case COOLDOWN -> "The formula needs time to gather the surrounding Reiryoku. Try again in " + duration(cooldownTicks) + ".";
            case CROWDED -> "The ritual is too unstable with other people within " + r.ritual().clearRadius() + " blocks.";
            case BUSY -> "A spacequake is already coming here.";
            case READY -> "The ritual begins!";
        };
    }

    /** Which ring spots (indexes into RING) the ritual drains: the first {@code needed} full ones, in RING order. */
    public static int[] drained(boolean[] full, int needed) {
        int n = 0;
        for (boolean f : full) if (f) n++;
        int[] out = new int[Math.min(n, Math.max(0, needed))];
        int k = 0;
        for (int i = 0; i < full.length && k < out.length; i++) if (full[i]) out[k++] = i;
        return out;
    }

    // =================================================================================================================
    // SPACEQUAKES
    // =================================================================================================================

    /** The spirit a spacequake brings, from a random number (any int); Sandalphon if the list is empty. */
    public static String spirit(int random, QuakeRules r) {
        List<String> s = r.spirits();
        return s == null || s.isEmpty() ? SPIRITS.get(0) : s.get(Math.floorMod(random, s.size()));
    }

    /** Whether this spacequake leaves a fissure, from a random number 0..99. */
    public static boolean leavesFissure(int percentRoll, QuakeRules r) {
        return percentRoll < Math.max(0, Math.min(100, r.fissureChance()));
    }
}
