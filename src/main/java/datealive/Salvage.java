package datealive;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Crashed DEM ships, as numbers: blueprint quality (Common to Legendary, and what it adds to the gear made with it), the ships
 * themselves, what their cargo crates hold, and restoring a damaged blueprint (how long it takes, how hard it is, what comes out).
 * Plain Java, so it can be tested. The config's [ships], [loot], [restorer] and [quality] fill the rules.
 */
public final class Salvage {
    private Salvage() {}

    // =================================================================================================================
    // QUALITY
    // =================================================================================================================

    public enum Quality {
        COMMON("Common", 'f'), UNCOMMON("Uncommon", 'a'), RARE("Rare", '9'), EPIC("Epic", '5'), LEGENDARY("Legendary", '6');

        public final String title;
        /** Its colour, as a § code. */
        public final char colour;

        Quality(String title, char colour) {
            this.title = title;
            this.colour = colour;
        }

        public String coloured() {
            return "§" + colour + title;
        }

        /** By name ("EPIC", "epic"); COMMON for anything else. */
        public static Quality of(String s) {
            if (s != null) for (Quality q : values()) if (q.name().equalsIgnoreCase(s.trim())) return q;
            return COMMON;
        }

        public static Quality of(int ordinal) {
            return ordinal >= 0 && ordinal < values().length ? values()[ordinal] : COMMON;
        }
    }

    /**
     * @param weights how likely each quality is (Common first), before a restoration's score shifts them
     * @param bonus percent more armor, toughness, bandwidth or damage gear made with a blueprint of each quality gets
     * @param scoreShift how much a good restoration helps: at a perfect one, each tier's weight is multiplied by
     *                   1 + tier x scoreShift / 100 (Common x1 ... Legendary x5 at 100)
     */
    public record QualityRules(int[] weights, int[] bonus, int scoreShift) {
        public static final QualityRules DEFAULT = new QualityRules(new int[]{50, 26, 14, 7, 3}, new int[]{0, 5, 10, 17, 25}, 100);
    }

    /** What a quality adds to gear made with it, in percent (0 with the gamerule off). */
    public static int bonus(Quality q, QualityRules r) {
        if (q == null || r == null) return 0;
        int i = q.ordinal();
        return i < r.bonus().length ? Math.max(0, r.bonus()[i]) : 0;
    }

    /** The weights after a restoration that scored {@code score} (0..100). */
    public static long[] weights(int score, QualityRules r) {
        int n = Quality.values().length;
        long[] w = new long[n];
        int s = Math.max(0, Math.min(100, score));
        for (int i = 0; i < n; i++) {
            long base = i < r.weights().length ? Math.max(0, r.weights()[i]) : 0;
            w[i] = base * (10_000L + (long) Math.max(0, r.scoreShift()) * s * i);
        }
        return w;
    }

    /** A quality, rolled from a random number (any long) after a restoration that scored {@code score}. */
    public static Quality roll(long random, int score, QualityRules r) {
        long[] w = weights(score, r);
        long total = 0;
        for (long x : w) total += x;
        if (total <= 0) return Quality.COMMON;
        long pick = Math.floorMod(random, total);
        for (int i = 0; i < w.length; i++) {
            if (pick < w[i]) return Quality.values()[i];
            pick -= w[i];
        }
        return Quality.COMMON;
    }

    /** {@code value} raised by {@code percent} (rounded), never below the value itself. */
    public static int withBonus(int value, int percent) {
        return value + Math.max(0, Math.round(value * Math.max(0, percent) / 100f));
    }

    public static float withBonus(float value, int percent) {
        return value * (1 + Math.max(0, percent) / 100f);
    }

    // =================================================================================================================
    // SHIPS
    // =================================================================================================================

    /**
     * @param generate whether new chunks get crashed ships
     * @param rarity one in this many chunks, on average
     * @param minLength the shortest hull, in blocks (along its length)
     * @param maxLength the longest
     * @param guards Bandersnatch in each wave
     * @param waves waves of guards before the ship is cleared (0: it's never guarded)
     * @param guardRange how close a player comes before the guards wake
     * @param crates cargo crates aboard
     */
    public record ShipRules(boolean generate, int rarity, int minLength, int maxLength, int guards, int waves, int guardRange, int crates) {
        public static final ShipRules DEFAULT = new ShipRules(true, 360, 15, 23, 3, 2, 24, 3);

        public int length(int random) {
            int lo = Math.max(11, Math.min(minLength, maxLength)), hi = Math.min(25, Math.max(lo, Math.max(minLength, maxLength)));
            return lo + Math.floorMod(random, hi - lo + 1);
        }
    }

    /** Guards in the next wave, and whether the ship is cleared. */
    public record Guard(int wavesLeft, boolean cleared) {
        public static Guard start(ShipRules r, boolean guarded) {
            int w = guarded ? Math.max(0, r.waves()) : 0;
            return new Guard(w, w == 0 || r.guards() <= 0);
        }

        /** A wave is down. */
        public Guard waveDown() {
            int w = Math.max(0, wavesLeft - 1);
            return new Guard(w, w == 0);
        }
    }

    // =================================================================================================================
    // THE BANDERSNATCH
    // =================================================================================================================

    /**
     * DEM's unmanned Wizard units, guarding the wrecks.
     * @param health its health
     * @param armor its armor
     * @param laserDamage a laser bolt's damage, in tenths
     * @param bladeDamage its blade's damage, in tenths
     * @param shield its Territory, in tenths of a point of damage (0: none)
     * @param shieldRegen what the Territory gets back each second, in tenths
     * @param shieldDelay seconds without a hit before the Territory comes back
     * @param fireTicks ticks between its laser shots
     * @param keepAway how far it likes to stay from its target, in blocks
     */
    public record BandersnatchRules(int health, int armor, int laserDamage, int bladeDamage, int shield, int shieldRegen, int shieldDelay, int fireTicks,
                                    int keepAway) {
        public static final BandersnatchRules DEFAULT = new BandersnatchRules(40, 6, 50, 70, 80, 20, 4, 30, 9);
    }

    /** A hit on a Territory: {what's left of the hit, what's left of the Territory}, both in tenths. */
    public static int[] absorb(int shield, int hit) {
        int s = Math.max(0, shield), h = Math.max(0, hit);
        int taken = Math.min(s, h);
        return new int[]{h - taken, s - taken};
    }

    /** The Territory a second later: back up by {@code regen} if it hasn't been hit for {@code delay} seconds. */
    public static int regen(int shield, int max, int secondsSinceHit, BandersnatchRules r) {
        if (secondsSinceHit < Math.max(0, r.shieldDelay())) return Math.min(shield, max);
        return Math.min(max, Math.max(0, shield) + Math.max(0, r.shieldRegen()));
    }

    // =================================================================================================================
    // CARGO
    // =================================================================================================================

    /**
     * What the crates hold. Each crate draws {@code rolls} times; each draw is one of the four kinds, by weight.
     * @param families the Fabricator families a damaged blueprint can be (FabricatorRecipes.Family ids)
     * @param supplies "count item id" lines a supplies draw picks from
     */
    public record LootRules(int rolls, int blueprintWeight, int logbookWeight, int salvageWeight, int suppliesWeight, int damageMin, int damageMax,
                            List<String> families, List<String> supplies) {
        public static final List<String> FAMILIES = List.of("mk2_suit", "modules_2", "sniper", "dem_mk2", "mk3_suit", "modules_3", "blaster", "dem_mk3");
        public static final List<String> SUPPLIES = List.of("6 datealive:steel_ingot", "2 datealive:realizer_circuit", "12 minecraft:redstone",
                "2 minecraft:diamond", "8 minecraft:iron_ingot", "4 minecraft:gold_ingot", "6 minecraft:amethyst_shard", "1 datealive:blank_schematic");
        public static final LootRules DEFAULT = new LootRules(4, 3, 4, 5, 6, 20, 85, FAMILIES, SUPPLIES);
    }

    public enum DropKind { DAMAGED_BLUEPRINT, BLUEPRINT, LOGBOOK, SCHEMATIC, SALVAGE, ITEM }

    /**
     * One thing in a crate.
     * @param what the family (blueprints), the part (logbooks, schematics) or the item id (salvage, items)
     * @param amount the damage (damaged blueprints), the quality's number (blueprints), a seed (logbooks) or the count
     */
    public record Drop(DropKind kind, String what, int amount) {}

    /** The salvage a crate can hold (Bandersnatch parts). */
    public static final String PLATING = "datealive:bandersnatch_plating", CORE = "datealive:bandersnatch_core";

    /**
     * A crate's contents, from a seed. {@code direct} (gamerule directBlueprints): finished blueprints instead of damaged ones,
     * and Prototype Schematics instead of logbooks. {@code techs}: the parts a logbook or schematic can be about.
     */
    public static List<Drop> roll(long seed, LootRules r, boolean direct, List<String> techs, QualityRules q, int directScore) {
        Random random = new Random(seed);
        List<Drop> out = new ArrayList<>();
        int[] w = {Math.max(0, r.blueprintWeight()), Math.max(0, r.logbookWeight()), Math.max(0, r.salvageWeight()), Math.max(0, r.suppliesWeight())};
        if (r.families() == null || r.families().isEmpty()) w[0] = 0;
        if (techs == null || techs.isEmpty()) w[1] = 0;
        if (r.supplies() == null || r.supplies().isEmpty()) w[3] = 0;
        int total = w[0] + w[1] + w[2] + w[3];
        if (total <= 0) return out;
        for (int i = 0; i < Math.max(0, r.rolls()); i++) {
            int pick = random.nextInt(total), kind = 0;
            while (pick >= w[kind]) pick -= w[kind++];
            switch (kind) {
                case 0 -> {
                    String family = r.families().get(random.nextInt(r.families().size()));
                    if (direct) out.add(new Drop(DropKind.BLUEPRINT, family, roll(random.nextLong(), directScore, q).ordinal()));
                    else out.add(new Drop(DropKind.DAMAGED_BLUEPRINT, family, damage(random.nextInt(), r)));
                }
                case 1 -> {
                    String tech = techs.get(random.nextInt(techs.size()));
                    out.add(direct ? new Drop(DropKind.SCHEMATIC, tech, 1) : new Drop(DropKind.LOGBOOK, tech, random.nextInt(Integer.MAX_VALUE)));
                }
                case 2 -> out.add(random.nextInt(4) == 0 ? new Drop(DropKind.SALVAGE, CORE, 1) : new Drop(DropKind.SALVAGE, PLATING, 1 + random.nextInt(3)));
                default -> {
                    String line = r.supplies().get(random.nextInt(r.supplies().size()));
                    String[] p = line.trim().split("\\s+", 2);
                    int n = 1;
                    String id = line.trim();
                    if (p.length == 2) {
                        try {
                            n = Integer.parseInt(p[0]);
                            id = p[1];
                        } catch (NumberFormatException e) {
                            id = line.trim();
                        }
                    }
                    out.add(new Drop(DropKind.ITEM, id, Math.max(1, Math.min(64, n))));
                }
            }
        }
        return out;
    }

    /** A damaged blueprint's damage, from a random number. */
    public static int damage(int random, LootRules r) {
        int lo = Math.max(5, Math.min(95, Math.min(r.damageMin(), r.damageMax()))), hi = Math.max(lo, Math.min(95, Math.max(r.damageMin(), r.damageMax())));
        return lo + Math.floorMod(random, hi - lo + 1);
    }

    // =================================================================================================================
    // RESTORING
    // =================================================================================================================

    /**
     * The Blueprint Restorer.
     * @param energyCapacity power it holds
     * @param maxInput the most power it takes in a tick
     * @param fePerTick power a restoration uses each tick it runs
     * @param baseSeconds the time for a lightly damaged blueprint
     * @param secondsPerTenDamage more time for each 10% of damage
     * @param width the circuit's width, in tiles
     * @param height its height
     * @param minScore a restoration below this fails
     * @param failureDamage what a failure adds to the blueprint's damage (at 100 it's lost)
     * @param autoScore the score a restoration gets with gamerule restoreMinigame off
     */
    public record RestoreRules(int energyCapacity, int maxInput, int fePerTick, int baseSeconds, int secondsPerTenDamage, int width, int height,
                               int minScore, int failureDamage, int autoScore) {
        public static final RestoreRules DEFAULT = new RestoreRules(100_000, 2_000, 80, 45, 8, 7, 5, 50, 15, 70);

        public int width() { return Math.max(3, Math.min(RestorePuzzle.MAX_W, width)); }
        public int height() { return Math.max(3, Math.min(RestorePuzzle.MAX_H, height)); }
    }

    /** How long a blueprint with this damage has (ticks). */
    public static int restoreTicks(int damage, RestoreRules r) {
        int d = Math.max(0, Math.min(100, damage));
        return Math.max(20, (Math.max(5, r.baseSeconds()) + Math.max(0, r.secondsPerTenDamage()) * d / 10) * 20);
    }

    /** What a restoration that scored {@code score} does: a blueprint (true), or more damage (false). */
    public static boolean succeeded(int score, RestoreRules r) {
        return score >= Math.max(0, Math.min(100, r.minScore()));
    }

    /** The damage after a failed restoration (100 or more: the blueprint crumbles). */
    public static int afterFailure(int damage, RestoreRules r) {
        return Math.min(100, damage + Math.max(0, r.failureDamage()));
    }

    public enum RestoreStatus {
        NOT_BUILT, NO_BLUEPRINT, NO_POWER, READY, RUNNING, PAUSED;

        public String text() {
            return switch (this) {
                case NOT_BUILT -> "The machine isn't complete";
                case NO_BLUEPRINT -> "Put in a damaged blueprint";
                case NO_POWER -> "Not enough power";
                case READY -> "Ready to restore";
                case RUNNING -> "Restoring...";
                case PAUSED -> "Out of power: paused";
            };
        }
    }

    public static RestoreStatus status(boolean built, boolean blueprint, boolean running, int energy, int fePerTick) {
        if (!built) return RestoreStatus.NOT_BUILT;
        if (running) return energy < fePerTick ? RestoreStatus.PAUSED : RestoreStatus.RUNNING;
        if (!blueprint) return RestoreStatus.NO_BLUEPRINT;
        if (energy < fePerTick * 20) return RestoreStatus.NO_POWER;
        return RestoreStatus.READY;
    }

    /** "1:05" */
    public static String clock(int ticks) {
        int s = Math.max(0, (ticks + 19) / 20);
        return s / 60 + ":" + String.format("%02d", s % 60);
    }
}
