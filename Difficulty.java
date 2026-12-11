package datealive;

import java.util.Locale;

/**
 * Difficulty presets (docs/40): a layer on top of every other setting. A preset gives each category a share (a percent of
 * what the settings say), and each category has an adjustment of its own on top, so a server can pick Hard and still make
 * dates easier. No other setting is changed: switching back to Normal with every adjustment at 100 is exactly as before.
 *
 * <p>Plain Java: the rules, the shares and the arithmetic. DifficultyService and the hooks apply them.
 */
public final class Difficulty {
    private Difficulty() {}

    /** The presets, easiest first. */
    public enum Preset {
        STORY, NORMAL, HARD, NIGHTMARE;

        /** "Story", "Nightmare". */
        public String label() {
            return name().charAt(0) + name().substring(1).toLowerCase(Locale.ROOT);
        }
    }

    /** What a preset changes: each with its share at Story, Normal, Hard and Nightmare. */
    public enum Category {
        ENEMY_HEALTH("enemyHealth", "Enemy health", "The AST, DEM's units, Westcott, and Spirits who aren't yours", 70, 100, 150, 250),
        ENEMY_DAMAGE("enemyDamage", "Enemy damage", "What they deal to players", 60, 100, 140, 200),
        SKILL_COST("skillCost", "Skill costs", "The Reiryoku a Spirit's skills and Angel uses cost", 75, 100, 115, 130),
        COOLDOWNS("cooldowns", "Recharge times", "How long a Spirit's skills take to recharge", 75, 100, 110, 125),
        AFFECTION("affection", "Affection gained", "From talks, gifts, dates and their events (losses stay as they are)", 150, 100, 85, 70),
        EXPERIENCE("experience", "Experience", "Spirit and Wizard experience", 150, 100, 85, 70),
        ATTENTION("attention", "AST and DEM attention", "How fast the AST alert and DEM Threat rise", 60, 100, 130, 170),
        HAZARDS("hazards", "Space hazards", "Vacuum and solar flares", 50, 100, 140, 200);

        public final String key, label, about;
        private final int[] percent;

        Category(String key, String label, String about, int... percent) {
            this.key = key;
            this.label = label;
            this.about = about;
            this.percent = percent;
        }

        /** This category's share under a preset, in percent. */
        public int percent(Preset p) {
            return percent[p.ordinal()];
        }
    }

    /** The [difficulty] settings: the preset, then each category's own adjustment (percent, 100 = the preset as it is). */
    public record Rules(Preset preset, int enemyHealth, int enemyDamage, int skillCost, int cooldowns, int affection, int experience,
                        int attention, int hazards) {
        public static final Rules DEFAULT = new Rules(Preset.NORMAL, 100, 100, 100, 100, 100, 100, 100, 100);

        /** A category's adjustment. */
        public int adjust(Category c) {
            return switch (c) {
                case ENEMY_HEALTH -> enemyHealth;
                case ENEMY_DAMAGE -> enemyDamage;
                case SKILL_COST -> skillCost;
                case COOLDOWNS -> cooldowns;
                case AFFECTION -> affection;
                case EXPERIENCE -> experience;
                case ATTENTION -> attention;
                case HAZARDS -> hazards;
            };
        }

        /** The same rules with another preset. */
        public Rules with(Preset p) {
            return new Rules(p == null ? Preset.NORMAL : p, enemyHealth, enemyDamage, skillCost, cooldowns, affection, experience, attention, hazards);
        }
    }

    /** The lowest and highest a category can end up at, in percent (nothing is ever free, or impossible). */
    public static final int MIN_PERCENT = 10, MAX_PERCENT = 1000;

    /** A category's share in the end: the preset's, times its adjustment, kept between 10% and 1000%. */
    public static int percent(Rules r, Category c) {
        Preset p = r.preset() == null ? Preset.NORMAL : r.preset();
        long v = Math.round(c.percent(p) * (double) Math.max(0, r.adjust(c)) / 100.0);
        return (int) Math.max(MIN_PERCENT, Math.min(MAX_PERCENT, v));
    }

    /** The same as a factor (1.0 = unchanged). */
    public static double factor(Rules r, Category c) {
        return percent(r, c) / 100.0;
    }

    /** Whether nothing is changed at all (Normal, every adjustment 100). */
    public static boolean neutral(Rules r) {
        for (Category c : Category.values()) if (percent(r, c) != 100) return false;
        return true;
    }

    /** A gain scaled (affection, experience): a gain stays at least 1; a loss (or nothing) is left as it is. */
    public static int gain(int amount, double factor) {
        if (amount <= 0) return amount;
        return (int) Math.max(1, Math.round(amount * factor));
    }

    /** A cost scaled: a cost stays at least 1; nothing stays nothing. */
    public static int cost(int cost, double factor) {
        if (cost <= 0) return cost;
        return (int) Math.max(1, Math.round(cost * factor));
    }

    /** A time scaled (ticks): never below 1 tick when it was one or more. */
    public static int ticks(int ticks, double factor) {
        if (ticks <= 0) return ticks;
        return (int) Math.max(1, Math.round(ticks * factor));
    }

    /** The preset named (any case), or null. */
    public static Preset preset(String name) {
        if (name == null) return null;
        for (Preset p : Preset.values()) if (p.name().equalsIgnoreCase(name.trim())) return p;
        return null;
    }

    /** The category with this settings key ("enemyHealth"), or null. */
    public static Category category(String key) {
        for (Category c : Category.values()) if (c.key.equals(key)) return c;
        return null;
    }
}
