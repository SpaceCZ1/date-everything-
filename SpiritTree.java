package datealive;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One spirit power's progress: its level, its experience towards the next, its unspent points, the ranks bought in each
 * upgrade and the skills learned (the ones she starts with aren't stored: she always knows them).
 *
 * A player's trees are kept together as one line of text on the player (the SPIRIT_TREES attachment), for example
 * "sandalphon:7,120,2,1.0.0.2.0.0,1;zafkiel:1,0,0,0.0.0.0.0.0,0" (level, experience, points, ranks, learned skills as bits
 * of their place in Progression.order). Plain Java, so it can be tested.
 */
public final class SpiritTree {
    private int level = 1;
    private int xp;
    private int points;
    private final int[] ranks = new int[Progression.Branch.values().length];
    private long learned;

    public int level() { return level; }
    public int xp() { return xp; }
    public int points() { return points; }
    public int rank(Progression.Branch b) { return ranks[b.ordinal()]; }

    /** What a learn or an upgrade came to. */
    public enum Result {
        OK(""), KNOWN("You already know it."), NOT_HERS("That isn't one of her skills."), LEVEL("Your level is too low."),
        POINTS("Not enough points."), MAXED("That upgrade is at its top rank."), OFF("Progression is off in this world.");

        public final String message;

        Result(String message) { this.message = message; }
    }

    // =================================================================================================================
    // EXPERIENCE
    // =================================================================================================================

    /** Adds experience. Returns how many levels it brought (each gives its points). */
    public int addXp(int amount, Progression.Leveling l) {
        if (amount <= 0) return 0;
        int gained = 0;
        xp += amount;
        while (level < l.maxLevel()) {
            int need = Progression.xpToNext(level, l);
            if (xp < need) break;
            xp -= need;
            level++;
            points += Progression.pointsAt(level, l);
            gained++;
        }
        if (level >= l.maxLevel()) xp = 0;
        return gained;
    }

    /** Sets the level (a command): the points are those every level up to it would have given, less what's been spent. */
    public void setLevel(int newLevel, String spirit, Progression.Rules r) {
        Progression.Leveling l = r.leveling();
        newLevel = Math.max(1, Math.min(l.maxLevel(), newLevel));
        int spent = spent(spirit, r);
        level = newLevel;
        xp = 0;
        points = Math.max(0, earned(newLevel, l) - spent);
    }

    /** Every point the levels up to this one give. */
    public static int earned(int level, Progression.Leveling l) {
        int p = 0;
        for (int lv = 2; lv <= level; lv++) p += Progression.pointsAt(lv, l);
        return p;
    }

    /** Points spent so far in this spirit's tree (ranks and learned skills, at today's prices). */
    public int spent(String spirit, Progression.Rules r) {
        int p = 0;
        for (int k : ranks) p += k * r.tree().rankCost();
        List<String> o = Progression.order(spirit);
        for (int i = 0; i < o.size() && i < 64; i++) if ((learned & (1L << i)) != 0) p += Progression.cost(spirit, o.get(i), r.tree());
        return p;
    }

    public void addPoints(int n) { points = Math.max(0, points + n); }

    // =================================================================================================================
    // SKILLS AND UPGRADES
    // =================================================================================================================

    /** Whether she knows this skill: one she starts with, one learned, or a companion of one she knows. */
    public boolean knows(String spirit, String skill, Progression.TreeRules t) {
        String leader = Progression.leader(spirit, skill);
        if (leader != null) return knows(spirit, leader, t);
        int i = Progression.index(spirit, skill);
        if (i < 0) return false;
        return i < Progression.starting(spirit, t) || (learned & (1L << i)) != 0;
    }

    /** Whether she could learn it now (Result.OK), or why not. */
    public Result canLearn(String spirit, String skill, Progression.Rules r) {
        if (!r.enabled()) return Result.OFF;
        int i = Progression.index(spirit, skill);
        if (i < 0) return Result.NOT_HERS;
        if (knows(spirit, skill, r.tree())) return Result.KNOWN;
        if (level < Progression.requiredLevel(spirit, skill, r.tree())) return Result.LEVEL;
        if (points < Progression.cost(spirit, skill, r.tree())) return Result.POINTS;
        return Result.OK;
    }

    public Result learn(String spirit, String skill, Progression.Rules r) {
        Result res = canLearn(spirit, skill, r);
        if (res != Result.OK) return res;
        points -= Progression.cost(spirit, skill, r.tree());
        learned |= 1L << Progression.index(spirit, skill);
        return Result.OK;
    }

    public Result canUpgrade(Progression.Branch b, Progression.Rules r) {
        if (!r.enabled()) return Result.OFF;
        if (b == null) return Result.NOT_HERS;
        if (ranks[b.ordinal()] >= r.tree().maxRank()) return Result.MAXED;
        if (points < r.tree().rankCost()) return Result.POINTS;
        return Result.OK;
    }

    public Result upgrade(Progression.Branch b, Progression.Rules r) {
        Result res = canUpgrade(b, r);
        if (res != Result.OK) return res;
        points -= r.tree().rankCost();
        ranks[b.ordinal()]++;
        return Result.OK;
    }

    /** Everything back to level 1 (a command). */
    public static SpiritTree fresh() { return new SpiritTree(); }

    // =================================================================================================================
    // AS TEXT
    // =================================================================================================================

    public String format() {
        StringBuilder sb = new StringBuilder();
        sb.append(level).append(',').append(xp).append(',').append(points).append(',');
        for (int i = 0; i < ranks.length; i++) { if (i > 0) sb.append('.'); sb.append(ranks[i]); }
        return sb.append(',').append(learned).toString();
    }

    /** Reads one tree; a fresh one for anything that doesn't read. */
    public static SpiritTree parse(String s) {
        SpiritTree t = new SpiritTree();
        if (s == null) return t;
        try {
            String[] p = s.split(",");
            if (p.length != 5) return t;
            t.level = Math.max(1, Integer.parseInt(p[0]));
            t.xp = Math.max(0, Integer.parseInt(p[1]));
            t.points = Math.max(0, Integer.parseInt(p[2]));
            String[] r = p[3].split("\\.");
            for (int i = 0; i < Math.min(r.length, t.ranks.length); i++) t.ranks[i] = Math.max(0, Integer.parseInt(r[i]));
            t.learned = Long.parseLong(p[4]);
        } catch (RuntimeException e) {
            return new SpiritTree();
        }
        return t;
    }

    /** All of a player's trees, by spirit. */
    public static Map<String, SpiritTree> parseAll(String s) {
        Map<String, SpiritTree> out = new LinkedHashMap<>();
        if (s == null || s.isEmpty()) return out;
        for (String part : s.split(";")) {
            int c = part.indexOf(':');
            if (c <= 0) continue;
            String spirit = part.substring(0, c).trim();
            if (Progression.ORDER.containsKey(spirit)) out.put(spirit, parse(part.substring(c + 1)));
        }
        return out;
    }

    public static String formatAll(Map<String, SpiritTree> trees) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, SpiritTree> e : trees.entrySet()) {
            if (sb.length() > 0) sb.append(';');
            sb.append(e.getKey()).append(':').append(e.getValue().format());
        }
        return sb.toString();
    }

    /** One spirit's tree out of the text (a fresh one if there's none yet). */
    public static SpiritTree of(String all, String spirit) {
        SpiritTree t = parseAll(all).get(spirit);
        return t == null ? new SpiritTree() : t;
    }

    /** The text with one spirit's tree put back. */
    public static String with(String all, String spirit, SpiritTree tree) {
        Map<String, SpiritTree> m = parseAll(all);
        m.put(spirit, tree);
        return formatAll(m);
    }
}
