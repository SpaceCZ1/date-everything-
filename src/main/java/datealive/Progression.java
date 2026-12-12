package datealive;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Spirit progression: levels, the skill tree, the astral dress tiers, Reiryoku overdraw and Spiritual Instability.
 *
 * Every spirit power a player has (her own spirit, a Resonance partner, each spirit a Shido sealed) has its own tree
 * ({@link SpiritTree}): its level, its experience, its points, the upgrades bought in it and the skills learned in it. Using a
 * skill gives experience to the tree it belongs to; each level gives points to spend there.
 *
 * Only the rules and the arithmetic live here (plain Java, no Minecraft), so they can be tested; SpiritProgress applies them in
 * the game. The numbers come from the config (config/datealive-common.toml, [progression]); the on/off switches and the
 * experience multiplier from gamerules, per world.
 */
public final class Progression {
    private Progression() {}

    // =================================================================================================================
    // WHAT THERE IS
    // =================================================================================================================

    /** The upgrades bought with points, rank by rank. Each rank adds its percent ({@link TreeRules#perRank}). */
    public enum Branch {
        ATTACK("Attack", "damage dealt"),
        DEFENSE("Defense", "damage taken"),
        EFFICIENCY("Reiryoku Efficiency", "Reiryoku per skill"),
        CASTING("Casting Speed", "recharge time"),
        CAPACITY("Reiryoku Capacity", "max Reiryoku"),
        RECOVERY("Reiryoku Recovery", "Reiryoku recovery");

        public final String title;
        /** What a rank changes, for "+6% damage dealt" / "-6% recharge time". */
        public final String what;

        Branch(String title, String what) {
            this.title = title;
            this.what = what;
        }

        /** Whether its ranks lower the number they change (defense, efficiency and casting speed do). */
        public boolean lowers() {
            return this == DEFENSE || this == EFFICIENCY || this == CASTING;
        }

        public static Branch of(String name) {
            for (Branch b : values()) if (b.name().equals(name)) return b;
            return null;
        }
    }

    /** The astral dress tiers. Higher ones protect more, but the AST notice them more and they cost more Reiryoku to keep. */
    public enum Tier {
        BASIC("Basic"), MIDDLE("Middle"), HIGH("High");

        public final String title;

        Tier(String title) { this.title = title; }
    }

    /** The four dress pieces, in the order of AstralDressItem.pieces: crown, top, bottom, shoes. */
    public enum Piece { HEAD, CHEST, LEGS, FEET }

    // =================================================================================================================
    // THE RULES
    // =================================================================================================================

    /**
     * Levels and experience.
     * @param maxLevel the highest level
     * @param xpBase experience from level 1 to 2
     * @param xpPerLevel how much more each further level needs
     * @param xpPerCast experience for each use of a skill
     * @param xpPerReiryoku experience per 100 Reiryoku a skill uses (100 = 1 per Reiryoku)
     * @param xpMultiplier percent, from the gamerule spiritXpMultiplier
     * @param xpInCreative whether creative players earn experience
     * @param pointsPerLevel points for each level
     * @param bonusPointEvery one extra point every this many levels (0: never)
     * @param startReiryoku percent of a spirit's full Reiryoku at level 1
     * @param fullReiryokuLevel the level with her full Reiryoku
     */
    public record Leveling(int maxLevel, int xpBase, int xpPerLevel, int xpPerCast, int xpPerReiryoku, int xpMultiplier,
                           boolean xpInCreative, int pointsPerLevel, int bonusPointEvery, int startReiryoku, int fullReiryokuLevel) {
        public static final Leveling DEFAULT = new Leveling(60, 60, 25, 4, 100, 100, false, 1, 5, 40, 50);

        public Leveling withMultiplier(int percent) {
            return new Leveling(maxLevel, xpBase, xpPerLevel, xpPerCast, xpPerReiryoku, percent, xpInCreative, pointsPerLevel, bonusPointEvery, startReiryoku, fullReiryokuLevel);
        }
    }

    /**
     * The skill tree.
     * @param startingSkills how many skills each spirit knows from the start (her weapon and a first skill)
     * @param firstSkillLevel the level the first skill to learn needs at the earliest
     * @param lastSkillLevel the level her last (strongest) skill needs
     * @param skillCostMin points for the first skill to learn
     * @param skillCostMax points for the last
     * @param maxRank ranks in each upgrade
     * @param rankCost points per rank
     * @param perRank percent each rank adds, in the order of {@link Branch}
     */
    public record TreeRules(int startingSkills, int firstSkillLevel, int lastSkillLevel, int skillCostMin, int skillCostMax,
                            int maxRank, int rankCost, int[] perRank) {
        public static final TreeRules DEFAULT = new TreeRules(2, 2, 30, 1, 3, 5, 1, new int[]{6, 5, 6, 6, 8, 15});

        public int perRank(Branch b) { return perRank[b.ordinal()]; }
    }

    /**
     * The astral dress tiers and the dress wearing out.
     * @param middleLevel the level that brings the middle tier
     * @param highLevel the level that brings the high tier
     * @param armor percent of the dress's armor, per tier
     * @param detect percent of the AST alert her spirit activity raises, per tier
     * @param upkeep Reiryoku per minute to keep the dress on while transformed, per tier
     * @param integrity how much the dress can take before it tears, per tier
     * @param damage whether it wears out at all (gamerule astralDressDamage)
     * @param wear integrity lost per 100 damage taken
     * @param tornArmor percent of the tier's armor while torn
     * @param repairSeconds how long a torn dress takes to mend
     * @param repairCost Reiryoku per second while it mends (it waits while she has too little)
     * @param mendDelay seconds without being hit before a worn (not torn) dress starts mending
     * @param mendPerSecond integrity a worn dress gets back each second (free)
     */
    public record DressRules(int middleLevel, int highLevel, int[] armor, int[] detect, int[] upkeep, int[] integrity,
                             boolean damage, int wear, int tornArmor, int repairSeconds, int repairCost, int mendDelay, int mendPerSecond) {
        public static final DressRules DEFAULT = new DressRules(10, 50, new int[]{60, 100, 140}, new int[]{60, 100, 150},
                new int[]{3, 8, 15}, new int[]{60, 100, 160}, true, 100, 25, 60, 2, 8, 1);

        public DressRules withDamage(boolean on) {
            return new DressRules(middleLevel, highLevel, armor, detect, upkeep, integrity, on, wear, tornArmor, repairSeconds, repairCost, mendDelay, mendPerSecond);
        }
    }

    /**
     * Reiryoku overdraw and Spiritual Instability (kept in tenths of a percent: 0..1000).
     * @param enabled gamerule spiritOverdraw
     * @param hpPerReiryoku health lost per 100 Reiryoku short (10: 1 health, half a heart, for every 10 Reiryoku)
     * @param minHealth an overdraw that would leave less health than this is refused
     * @param instabilityPerReiryoku instability (tenths of a percent) per Reiryoku short
     * @param decayPerSecond instability (tenths of a percent) that fades each second
     * @param decayDelay seconds after the last overdraw before it starts fading
     * @param threshold percent of instability from which shockwaves can go off
     * @param shockwaves gamerule instabilityShockwaves
     * @param chance percent chance each second of a shockwave above the threshold
     * @param radius how far a shockwave reaches (blocks)
     * @param damage damage a shockwave does to everything else in reach
     * @param selfDamage damage a shockwave does to her
     * @param craters gamerule instabilityCraters (and only where mobGriefing is on)
     * @param craterRadius how big the crater is
     * @param maxHardness the hardest block (tenths: 20 = stone's 1.5 and cobblestone's 2.0) a crater breaks
     */
    public record OverdrawRules(boolean enabled, int hpPerReiryoku, int minHealth, int instabilityPerReiryoku, int decayPerSecond,
                                int decayDelay, int threshold, boolean shockwaves, int chance, int radius, int damage, int selfDamage,
                                boolean craters, int craterRadius, int maxHardness) {
        public static final OverdrawRules DEFAULT = new OverdrawRules(true, 10, 4, 5, 10, 5, 90, true, 20, 4, 4, 1, true, 2, 20);

        public OverdrawRules withSwitches(boolean on, boolean waves, boolean holes) {
            return new OverdrawRules(on, hpPerReiryoku, minHealth, instabilityPerReiryoku, decayPerSecond, decayDelay, threshold, waves, chance, radius,
                    damage, selfDamage, holes, craterRadius, maxHardness);
        }
    }

    /**
     * Everything together.
     * @param enabled gamerule spiritProgression; when it's off every spirit has every skill, the high dress, full Reiryoku
     * @param offMaxesUpgrades when progression is off, whether every upgrade is at its top rank too (or at none)
     */
    public record Rules(boolean enabled, boolean offMaxesUpgrades, Leveling leveling, TreeRules tree, DressRules dress, OverdrawRules overdraw) {
        public static final Rules DEFAULT = new Rules(true, true, Leveling.DEFAULT, TreeRules.DEFAULT, DressRules.DEFAULT, OverdrawRules.DEFAULT);

        /** All of it as one line of numbers, to send to the players (their game doesn't have the server's config or gamerules). */
        public String encode() {
            List<Integer> v = new ArrayList<>();
            v.add(enabled ? 1 : 0); v.add(offMaxesUpgrades ? 1 : 0);
            Leveling l = leveling;
            for (int x : new int[]{l.maxLevel, l.xpBase, l.xpPerLevel, l.xpPerCast, l.xpPerReiryoku, l.xpMultiplier, l.xpInCreative ? 1 : 0,
                    l.pointsPerLevel, l.bonusPointEvery, l.startReiryoku, l.fullReiryokuLevel}) v.add(x);
            TreeRules t = tree;
            for (int x : new int[]{t.startingSkills, t.firstSkillLevel, t.lastSkillLevel, t.skillCostMin, t.skillCostMax, t.maxRank, t.rankCost}) v.add(x);
            for (int i = 0; i < 6; i++) v.add(t.perRank[i]);
            DressRules d = dress;
            v.add(d.middleLevel); v.add(d.highLevel);
            for (int[] a : new int[][]{d.armor, d.detect, d.upkeep, d.integrity}) for (int i = 0; i < 3; i++) v.add(a[i]);
            for (int x : new int[]{d.damage ? 1 : 0, d.wear, d.tornArmor, d.repairSeconds, d.repairCost, d.mendDelay, d.mendPerSecond}) v.add(x);
            OverdrawRules o = overdraw;
            for (int x : new int[]{o.enabled ? 1 : 0, o.hpPerReiryoku, o.minHealth, o.instabilityPerReiryoku, o.decayPerSecond, o.decayDelay,
                    o.threshold, o.shockwaves ? 1 : 0, o.chance, o.radius, o.damage, o.selfDamage, o.craters ? 1 : 0, o.craterRadius, o.maxHardness}) v.add(x);
            StringBuilder sb = new StringBuilder();
            for (int x : v) { if (sb.length() > 0) sb.append(','); sb.append(x); }
            return sb.toString();
        }

        /** The other way; DEFAULT for anything that doesn't read. */
        public static Rules decode(String s) {
            if (s == null || s.isEmpty()) return DEFAULT;
            try {
                String[] p = s.split(",");
                int[] v = new int[p.length];
                for (int i = 0; i < p.length; i++) v[i] = Integer.parseInt(p[i].trim());
                if (v.length != COUNT) return DEFAULT;
                int[] i = {0};
                java.util.function.IntSupplier n = () -> v[i[0]++];
                boolean enabled = n.getAsInt() == 1, offMax = n.getAsInt() == 1;
                Leveling l = new Leveling(n.getAsInt(), n.getAsInt(), n.getAsInt(), n.getAsInt(), n.getAsInt(), n.getAsInt(), n.getAsInt() == 1,
                        n.getAsInt(), n.getAsInt(), n.getAsInt(), n.getAsInt());
                int sk = n.getAsInt(), fl = n.getAsInt(), ll = n.getAsInt(), cmin = n.getAsInt(), cmax = n.getAsInt(), mr = n.getAsInt(), rc = n.getAsInt();
                int[] per = new int[6];
                for (int k = 0; k < 6; k++) per[k] = n.getAsInt();
                TreeRules t = new TreeRules(sk, fl, ll, cmin, cmax, mr, rc, per);
                int ml = n.getAsInt(), hl = n.getAsInt();
                int[][] arrays = new int[4][3];
                for (int[] a : arrays) for (int k = 0; k < 3; k++) a[k] = n.getAsInt();
                DressRules d = new DressRules(ml, hl, arrays[0], arrays[1], arrays[2], arrays[3], n.getAsInt() == 1, n.getAsInt(), n.getAsInt(),
                        n.getAsInt(), n.getAsInt(), n.getAsInt(), n.getAsInt());
                OverdrawRules o = new OverdrawRules(n.getAsInt() == 1, n.getAsInt(), n.getAsInt(), n.getAsInt(), n.getAsInt(), n.getAsInt(),
                        n.getAsInt(), n.getAsInt() == 1, n.getAsInt(), n.getAsInt(), n.getAsInt(), n.getAsInt(), n.getAsInt() == 1, n.getAsInt(), n.getAsInt());
                return new Rules(enabled, offMax, l, t, d, o);
            } catch (RuntimeException e) {
                return DEFAULT;
            }
        }

        static final int COUNT = 2 + 11 + 7 + 6 + 2 + 12 + 7 + 15;
    }

    // =================================================================================================================
    // EACH SPIRIT'S SKILLS, IN THE ORDER THEY'RE LEARNED
    // =================================================================================================================

    /** Skills that come with another (the cannons' auto-fire with the cannons); they're never learned on their own. */
    static final Map<String, String> COMPANIONS = Map.of("Cannon Auto-Fire", "*Cannons");

    /**
     * Each spirit's skills in the order they open up: the first ones (TreeRules.startingSkills) she knows from the start, the
     * rest are learned with points, each needing a higher level than the one before. Every skill of SpiritAbilities is here
     * once (the companions above apart).
     */
    static final Map<String, List<String>> ORDER = new LinkedHashMap<>();

    static {
        ORDER.put("sandalphon", List.of("Summon Sword", "Energy Slash", "Halvanhelev (Final Sword)"));
        ORDER.put("zafkiel", List.of("Summon Pistol", "Aleph (1)", "Summon Musket", "Bet (2)", "Gimel (3)", "Dalet (4)", "Hei (5)", "Vav (6)",
                "Zayin (7)", "Het (8)", "Tet (9)", "Yud (10)", "Yud Aleph (11)", "Yud Bet (12)", "Shadow Realm", "City of Devouring Time"));
        ORDER.put("camael", List.of("Summon Halberd", "Camael (Fireball)", "Flame Pillar", "Megiddo (Cannon)"));
        ORDER.put("zadkiel", List.of("Summon Yoshinon", "Frost Wave", "Ice Dome", "Zadkiel (Blizzard)"));
        ORDER.put("raphael", List.of("Summon Lance", "Wind Dash", "Hurricane", "El Shiryon"));
        ORDER.put("gabriel", List.of("March", "Solo", "Rondo", "Requiem", "Symphony", "Fantasia"));
        ORDER.put("michael", List.of("Summon Key", "Lataib (Teleport)", "Segva (Seal)", "Lataib (Redirect)", "Lataib (Meteor)", "Jerez (Decompose)",
                "Shifuru (Awaken)", "Zodiac Beam"));
        ORDER.put("metatron", List.of("Summon Cannons", "Shemesh", "Magen (Shield)", "Mal'akh", "Kadour", "Artelif"));
        ORDER.put("rasiel", List.of("Omniscience (Reveal)", "Manifest (Draw)", "Future Entry (Dodge)", "Future Scribe"));
        ORDER.put("haniel", List.of("Thousand-Pen (Morph)", "Mirror Shield (Dodge)", "Kaleidoscope (Mimic)", "Fairy Tale (Banish)"));
        ORDER.put("nahemah", List.of("Summon Dark Sword", "Dark Energy", "Paverschlev"));
        ORDER.put("satan", List.of("Summon Dark Cannons", "Despair Ray", "Extirpation"));
        ORDER.put("beelzebub", List.of("Grimm Tale (Wither)", "Shadow Spawn"));
        ORDER.put("lucifugus", List.of("Summon Saber", "Leo (Arie)", "Cancer (Sartan)", "Libra (Moznaim)", "Scorpio (Akrab)", "Virgo (Betulah)",
                "Gemini (Teomim)", "Taurus (Shawl)", "Aquarius (D'li)", "Sagittarius (Keshet)"));
    }

    /** Her skills in learning order (empty for anyone who isn't a spirit). */
    public static List<String> order(String spirit) {
        List<String> o = spirit == null ? null : ORDER.get(spirit);
        return o == null ? List.of() : o;
    }

    /** The skill a companion comes with, for this spirit ("Summon Cannons" for Metatron's auto-fire); null if it isn't one. */
    public static String leader(String spirit, String skill) {
        String l = COMPANIONS.get(skill);
        if (l == null) return null;
        for (String s : order(spirit)) if (s.endsWith(l.substring(1))) return s;
        return null;
    }

    /** How many of her skills she knows from the start. */
    public static int starting(String spirit, TreeRules t) {
        return Math.max(1, Math.min(order(spirit).size(), t.startingSkills()));
    }

    /** Where this skill is in her order (-1: not hers). */
    public static int index(String spirit, String skill) {
        return order(spirit).indexOf(skill);
    }

    /** The level a skill needs (1 for the ones she starts with). The last always needs lastSkillLevel. */
    public static int requiredLevel(String spirit, String skill, TreeRules t) {
        int i = index(spirit, skill), s = starting(spirit, t), n = order(spirit).size() - s;
        if (i < s) return 1;
        int k = i - s;
        return t.firstSkillLevel() + (int) Math.round((t.lastSkillLevel() - t.firstSkillLevel()) * (k + 1) / (double) n);
    }

    /** The points a skill costs (0 for the ones she starts with). The last always costs skillCostMax. */
    public static int cost(String spirit, String skill, TreeRules t) {
        int i = index(spirit, skill), s = starting(spirit, t), n = order(spirit).size() - s;
        if (i < s) return 0;
        int k = i - s;
        return t.skillCostMin() + (int) Math.round((t.skillCostMax() - t.skillCostMin()) * (k + 1) / (double) n);
    }

    // =================================================================================================================
    // LEVELS
    // =================================================================================================================

    /** Experience from this level to the next (0 at the top). */
    public static int xpToNext(int level, Leveling l) {
        if (level >= l.maxLevel()) return 0;
        return Math.max(1, l.xpBase() + l.xpPerLevel() * (level - 1));
    }

    /** The points reaching this level gives. */
    public static int pointsAt(int level, Leveling l) {
        return l.pointsPerLevel() + (l.bonusPointEvery() > 0 && level % l.bonusPointEvery() == 0 ? 1 : 0);
    }

    /** Experience for one use of a skill that used this much Reiryoku. */
    public static int xpForCast(int reiryoku, Leveling l) {
        return Math.max(0, (int) Math.round((l.xpPerCast() + reiryoku * l.xpPerReiryoku() / 100.0) * l.xpMultiplier() / 100.0));
    }

    /** Experience for Reiryoku a skill uses up as it goes (a song, a cannon, a ride): no bonus for the use. */
    public static int xpForDrain(int reiryoku, Leveling l) {
        return Math.max(0, (int) Math.round(reiryoku * l.xpPerReiryoku() / 100.0 * l.xpMultiplier() / 100.0));
    }

    /** The share of a spirit's full Reiryoku she has at this level, with these capacity ranks (1.0 = all of it). */
    public static double reiryokuFactor(int level, int capacityRanks, Rules r) {
        Leveling l = r.leveling();
        double grown = l.fullReiryokuLevel() <= 1 ? 1.0 : Math.min(1.0, (level - 1) / (double) (l.fullReiryokuLevel() - 1));
        double base = (l.startReiryoku() + (100 - l.startReiryoku()) * grown) / 100.0;
        return base * (1.0 + capacityRanks * r.tree().perRank(Branch.CAPACITY) / 100.0);
    }

    /** The tier of the dress at this level. */
    public static Tier tier(int level, DressRules d) {
        if (level >= d.highLevel()) return Tier.HIGH;
        if (level >= d.middleLevel()) return Tier.MIDDLE;
        return Tier.BASIC;
    }

    /** Whether a dress of this tier shows this piece: the dress itself always, the shoes from the middle tier, the crown at the
     *  high tier. A torn dress is back to the dress itself until it has mended. */
    public static boolean shows(Tier tier, boolean torn, Piece piece) {
        return switch (piece) {
            case CHEST, LEGS -> true;
            case FEET -> !torn && tier.ordinal() >= Tier.MIDDLE.ordinal();
            case HEAD -> !torn && tier == Tier.HIGH;
        };
    }

    /** Percent of the dress's armor it gives now. */
    public static int armorPercent(Tier tier, boolean torn, DressRules d) {
        int a = d.armor()[tier.ordinal()];
        return torn ? a * d.tornArmor() / 100 : a;
    }

    /** Integrity lost for this much damage. */
    public static int wear(float damage, DressRules d) {
        return damage <= 0 ? 0 : Math.max(1, Math.round(damage * d.wear() / 100.0F));
    }

    // =================================================================================================================
    // UPGRADES
    // =================================================================================================================

    /** The multiplier a branch at this rank gives: 1.12 for two ranks of +6% attack, 0.88 for two of -6% recharge time. */
    public static double multiplier(Branch b, double rank, TreeRules t) {
        double p = rank * t.perRank(b) / 100.0;
        return b.lowers() ? Math.max(0.1, 1.0 - p) : 1.0 + p;
    }

    /** A skill's Reiryoku cost with her efficiency ranks (at least 1 for anything that cost something). */
    public static int cost(int cost, double efficiencyRank, TreeRules t) {
        if (cost <= 0) return cost;
        return Math.max(1, (int) Math.round(cost * multiplier(Branch.EFFICIENCY, efficiencyRank, t)));
    }

    /** A recharge time with her casting speed ranks (at least 1 tick for anything that had one). */
    public static int cooldown(int ticks, double castingRank, TreeRules t) {
        if (ticks <= 0) return ticks;
        return Math.max(1, (int) Math.round(ticks * multiplier(Branch.CASTING, castingRank, t)));
    }

    // =================================================================================================================
    // OVERDRAW AND INSTABILITY
    // =================================================================================================================

    /** Health an overdraw of this much Reiryoku costs. */
    public static float overdrawHealth(int shortBy, OverdrawRules o) {
        return shortBy <= 0 ? 0.0F : shortBy * o.hpPerReiryoku() / 100.0F;
    }

    /** Instability (tenths of a percent) an overdraw of this much Reiryoku adds. */
    public static int overdrawInstability(int shortBy, OverdrawRules o) {
        return shortBy <= 0 ? 0 : shortBy * o.instabilityPerReiryoku();
    }

    /** Why an overdraw can't happen (null if it can). */
    public static String overdrawRefused(int have, int cost, float health, int instability, OverdrawRules o) {
        int shortBy = cost - have;
        if (shortBy <= 0) return null;
        if (!o.enabled()) return "Not enough Reiryoku! (Need " + cost + ")";
        if (instability >= 1000) return "Your spirit is too unstable to draw on any more!";
        if (health - overdrawHealth(shortBy, o) < o.minHealth()) return "Not enough Reiryoku, and too hurt to overdraw! (Need " + cost + ")";
        return null;
    }

    /** Instability after a second: it fades once decayDelay seconds have passed since the last overdraw. */
    public static int decay(int instability, int secondsSinceOverdraw, OverdrawRules o) {
        if (instability <= 0 || secondsSinceOverdraw < o.decayDelay()) return Math.max(0, instability);
        return Math.max(0, instability - o.decayPerSecond());
    }

    /** Whether a shockwave can go off at this instability. */
    public static boolean unstable(int instability, OverdrawRules o) {
        return o.shockwaves() && instability >= o.threshold() * 10;
    }

    // =================================================================================================================
    // A PLAYER'S POWERS
    // =================================================================================================================

    /** One of a player's spirit powers, and how much of it counts (1 for her own, 0.5 for a Resonance partner, 0.25 for each
     *  spirit a Shido sealed: as SpiritStats counts their Reiryoku). */
    public record Power(String spirit, double weight) {}

    /** A player's powers: a True Spirit's own and her Resonance partner's, or each spirit a Shido sealed (once each). */
    public static List<Power> powers(String primary, String secondary, String sealed) {
        return powers(primary, secondary, "none", sealed);
    }

    /** The same, with the third slot the Omnipotent Sephira Catalyst opens (docs/37): a second Resonance partner, 0.5 too. */
    public static List<Power> powers(String primary, String secondary, String tertiary, String sealed) {
        List<Power> out = new ArrayList<>();
        if (sealed != null && !sealed.isEmpty()) {
            for (String s : sealed.split(",")) {
                String t = s.trim();
                if (!t.isEmpty() && ORDER.containsKey(t) && out.stream().noneMatch(p -> p.spirit().equals(t))) out.add(new Power(t, 0.25));
            }
            return out;
        }
        if (primary != null && ORDER.containsKey(primary)) out.add(new Power(primary, 1.0));
        if (secondary != null && ORDER.containsKey(secondary) && !secondary.equals(primary)) out.add(new Power(secondary, 0.5));
        if (tertiary != null && ORDER.containsKey(tertiary) && !tertiary.equals(primary) && !tertiary.equals(secondary)) out.add(new Power(tertiary, 0.5));
        return out;
    }

    /** Whose tree a skill belongs to: the first of her powers that has it (her own first); the first power if none has it
     *  (a skill Haniel is mimicking counts for Haniel). Null when she has no powers. */
    public static String owner(List<Power> powers, String skill) {
        if (powers.isEmpty()) return null;
        for (Power p : powers) if (order(p.spirit()).contains(skill) || leader(p.spirit(), skill) != null) return p.spirit();
        return powers.get(0).spirit();
    }
}
