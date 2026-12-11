package datealive;

/**
 * A Wizard's progress: her level, her experience towards the next, her unspent points, the ranks bought in each upgrade and
 * the techniques learned (the ones every Wizard starts with aren't stored: she always knows them).
 *
 * Kept on the player as one line of text (the WIZARD_TREE attachment), for example "7,120,2,1.0.0.2.0.0,6": level,
 * experience, points, ranks (in the order of Wizards.Branch), learned techniques as bits of their place in Wizards.Technique.
 * Plain Java, so it can be tested.
 */
public final class WizardTree {
    private int level = 1;
    private int xp;
    private int points;
    private final int[] ranks = new int[Wizards.Branch.values().length];
    private long learned;

    public int level() { return level; }
    public int xp() { return xp; }
    public int points() { return points; }
    public int rank(Wizards.Branch b) { return ranks[b.ordinal()]; }

    /** What a learn or an upgrade came to. */
    public enum Result {
        OK(""), KNOWN("You already know it."), UNKNOWN("There's no such technique."), LEVEL("Your level is too low."),
        POINTS("Not enough points."), MAXED("That upgrade is at its top rank."), OFF("Wizard progression is off in this world.");

        public final String message;

        Result(String message) { this.message = message; }
    }

    // =================================================================================================================
    // EXPERIENCE
    // =================================================================================================================

    /** Adds experience. Returns how many levels it brought (each gives its points). */
    public int addXp(int amount, Wizards.Leveling l) {
        if (amount <= 0) return 0;
        int gained = 0;
        xp += amount;
        while (level < l.maxLevel()) {
            int need = Wizards.xpToNext(level, l);
            if (xp < need) break;
            xp -= need;
            level++;
            points += Wizards.pointsAt(level, l);
            gained++;
        }
        if (level >= l.maxLevel()) xp = 0;
        return gained;
    }

    /** Sets the level (a command): the points are those every level up to it would have given, less what's been spent. */
    public void setLevel(int newLevel, Wizards.Rules r) {
        Wizards.Leveling l = r.leveling();
        newLevel = Math.max(1, Math.min(l.maxLevel(), newLevel));
        int spent = spent(r);
        level = newLevel;
        xp = 0;
        points = Math.max(0, Wizards.earned(newLevel, l) - spent);
    }

    /** Points spent so far (ranks and learned techniques, at today's prices). */
    public int spent(Wizards.Rules r) {
        int p = 0;
        for (int k : ranks) p += k * r.tree().rankCost();
        for (Wizards.Technique t : Wizards.Technique.values()) if ((learned & (1L << t.ordinal())) != 0) p += Wizards.cost(t, r.tree());
        return p;
    }

    public void addPoints(int n) { points = Math.max(0, points + n); }

    // =================================================================================================================
    // TECHNIQUES AND UPGRADES
    // =================================================================================================================

    /** Whether she knows this technique: one every Wizard starts with, or one she learned. */
    public boolean knows(Wizards.Technique t, Wizards.TreeRules rules) {
        if (t == null) return false;
        return t.ordinal() < Wizards.starting(rules) || (learned & (1L << t.ordinal())) != 0;
    }

    public Result canLearn(Wizards.Technique t, Wizards.Rules r) {
        if (!r.enabled()) return Result.OFF;
        if (t == null) return Result.UNKNOWN;
        if (knows(t, r.tree())) return Result.KNOWN;
        if (level < Wizards.requiredLevel(t, r.tree())) return Result.LEVEL;
        if (points < Wizards.cost(t, r.tree())) return Result.POINTS;
        return Result.OK;
    }

    public Result learn(Wizards.Technique t, Wizards.Rules r) {
        Result res = canLearn(t, r);
        if (res != Result.OK) return res;
        points -= Wizards.cost(t, r.tree());
        learned |= 1L << t.ordinal();
        return Result.OK;
    }

    public Result canUpgrade(Wizards.Branch b, Wizards.Rules r) {
        if (!r.enabled()) return Result.OFF;
        if (b == null) return Result.UNKNOWN;
        if (ranks[b.ordinal()] >= r.tree().maxRank()) return Result.MAXED;
        if (points < r.tree().rankCost()) return Result.POINTS;
        return Result.OK;
    }

    public Result upgrade(Wizards.Branch b, Wizards.Rules r) {
        Result res = canUpgrade(b, r);
        if (res != Result.OK) return res;
        points -= r.tree().rankCost();
        ranks[b.ordinal()]++;
        return Result.OK;
    }

    // =================================================================================================================
    // AS TEXT
    // =================================================================================================================

    public String format() {
        StringBuilder sb = new StringBuilder();
        sb.append(level).append(',').append(xp).append(',').append(points).append(',');
        for (int i = 0; i < ranks.length; i++) {
            if (i > 0) sb.append('.');
            sb.append(ranks[i]);
        }
        return sb.append(',').append(learned).toString();
    }

    /** Reads it back; a fresh one (level 1) for anything that doesn't read. */
    public static WizardTree parse(String s) {
        WizardTree t = new WizardTree();
        if (s == null || s.isEmpty()) return t;
        try {
            String[] p = s.split(",");
            if (p.length != 5) return t;
            t.level = Math.max(1, Integer.parseInt(p[0].trim()));
            t.xp = Math.max(0, Integer.parseInt(p[1].trim()));
            t.points = Math.max(0, Integer.parseInt(p[2].trim()));
            String[] r = p[3].split("\\.");
            for (int i = 0; i < Math.min(r.length, t.ranks.length); i++) t.ranks[i] = Math.max(0, Integer.parseInt(r[i].trim()));
            t.learned = Long.parseLong(p[4].trim());
        } catch (RuntimeException e) {
            return new WizardTree();
        }
        return t;
    }
}
