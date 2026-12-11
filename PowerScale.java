package datealive;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Power scaling (docs/40): in a pack where other mods make players far stronger than vanilla (Tensura's demon lords, big
 * attribute boosts), the AST, DEM and the Spirits would be over in a hit. This measures how strong a player is, from what
 * every mod already changes (health, armor, attack: the game's own attributes), from attributes other mods add (listed in
 * the settings) and from mods with their own power (Tensura's EP, through Compat), and scales this mod's enemies to match.
 *
 * <p>A vanilla player in full diamond with a diamond sword is power 1. On AUTO (the default) enemies only get stronger past a
 * threshold, so playing without such mods changes nothing; ALWAYS also makes them weaker against weaker players.
 *
 * <p>Plain Java: the measuring and the scaling. Compat reads the players; DifficultyService applies it.
 */
public final class PowerScale {
    private PowerScale() {}

    public enum Mode { OFF, AUTO, ALWAYS }

    /**
     * The [compat] settings. baselineHealth, baselineAttack, baselineArmor: a power-1 player (vanilla full diamond and a
     * diamond sword: 20 health, 7 attack, 28 armor and toughness). threshold: on AUTO, the power (percent) past which enemies
     * scale. minPercent, maxPercent: how far they can go. range: how near a player must be for an enemy to measure her.
     */
    public record Rules(Mode mode, int baselineHealth, int baselineAttack, int baselineArmor, int threshold, int minPercent, int maxPercent,
                       boolean scaleHealth, boolean scaleDamage, int range) {
        public static final Rules DEFAULT = new Rules(Mode.AUTO, 20, 7, 28, 150, 50, 500, true, true, 48);
    }

    /**
     * The [tensura] settings: whether EP counts toward power (and the max EP of a power-1 player), the EP this mod's creatures
     * get, Reiryoku as Tensura's magicules (docs/41: how many magicules a Reiryoku is, whether a Spirit's Reiryoku raises her
     * max magicules, whether this mod's regen adds to Tensura's), the magicule bridge (used only when Reiryoku is this mod's
     * own: magicules pay for what a Spirit is short), and how much faster a True Demon Lord or True Hero draws the AST's and
     * DEM's attention.
     */
    public record TensuraRules(boolean enabled, boolean powerFromEP, int epBaseline, boolean giveEP, int astEP, int bandersnatchEP, int nibelcolEP,
                               int adeptusEP, int spiritEP, int demonKingEP, int westcottEP, boolean reiryokuIsMagicules, int reiryokuToMagicules,
                               boolean spiritMagicules, boolean ownRegen, boolean magiculeBridge, int demonLordAttention) {
        public static final TensuraRules DEFAULT = new TensuraRules(true, true, 20_000, true, 3_000, 6_000, 2_000, 40_000, 250_000, 600_000,
                1_500_000, true, 1_000, true, false, true, 150);

        /** The EP for one of this mod's creatures ("ast", "spirit"...; 0 for anything else). */
        public int ep(String kind) {
            return switch (kind == null ? "" : kind) {
                case "ast" -> astEP;
                case "bandersnatch" -> bandersnatchEP;
                case "nibelcol" -> nibelcolEP;
                case "adeptus" -> adeptusEP;
                case "spirit" -> spiritEP;
                case "demon_king" -> demonKingEP;
                case "westcott" -> westcottEP;
                default -> 0;
            };
        }
    }

    /** How many magicules pay for being short this much Reiryoku; and how much Reiryoku these magicules pay for. */
    public static double magiculesFor(int shortBy, TensuraRules t) {
        return Math.max(0, shortBy) * (double) Math.max(1, t.reiryokuToMagicules());
    }

    public static int reiryokuFor(double magicules, TensuraRules t) {
        if (!(magicules > 0)) return 0;
        return (int) Math.floor(magicules / Math.max(1, t.reiryokuToMagicules()) + 1e-9);
    }

    /** Whole Reiryoku in an amount of another mod's energy, at this rate (magicules per Reiryoku; under 1 reads as 1). */
    public static int whole(double amount, double rate) {
        if (!(amount > 0) || Double.isInfinite(amount)) return 0;
        return (int) Math.min(Integer.MAX_VALUE, Math.floor(amount / Math.max(1, rate) + 1e-9));
    }

    /**
     * The amount after her Reiryoku goes from {@code from} to {@code to}: only the difference changes, so what's left over a
     * whole Reiryoku stays (never below 0).
     */
    public static double change(double amount, int from, int to, double rate) {
        double a = Double.isFinite(amount) ? Math.max(0, amount) : 0;
        return Math.max(0, a + ((long) to - from) * Math.max(1, rate));
    }

    /** What a player's attributes say: max health, attack damage, armor and armor toughness (what every mod's gear adds to). */
    public record Stats(double maxHealth, double attack, double armor, double toughness) {}

    /**
     * How strong she is, from her attributes alone: the geometric mean of what she deals (attack against the baseline) and
     * what she can take (health against the baseline, times armor: none counts half, a full diamond set counts once).
     */
    public static double power(Stats s, Rules r) {
        double offense = Math.max(0.01, s.attack() / Math.max(1, r.baselineAttack()));
        double defense = Math.max(0.01, s.maxHealth() / Math.max(1, r.baselineHealth()) * (1 + (Math.max(0, s.armor()) + Math.max(0, s.toughness())) / Math.max(1, r.baselineArmor())) / 2.0);
        return Math.sqrt(offense * defense);
    }

    /** Her power with what other mods add (each a multiplier, 1 = nothing). */
    public static double power(double fromAttributes, List<Double> multipliers) {
        double p = fromAttributes;
        for (Double m : multipliers) if (m != null && m > 0 && Double.isFinite(m)) p *= m;
        return p;
    }

    /**
     * How much stronger an enemy gets against a player of this power. OFF: never. AUTO: only past the threshold, by how far
     * past it she is (twice the threshold: twice as strong). ALWAYS: by her power, both ways. Kept within min and max.
     */
    public static double enemyFactor(double power, Rules r) {
        double max = Math.max(100, r.maxPercent()) / 100.0, min = Math.min(1, Math.max(1, r.minPercent()) / 100.0);   // max: at least 100%, min: at most
        return switch (r.mode() == null ? Mode.OFF : r.mode()) {
            case OFF -> 1.0;
            case AUTO -> {
                double t = Math.max(1, r.threshold()) / 100.0;
                yield power <= t ? 1.0 : Math.min(max, Math.max(1.0, power / t));
            }
            case ALWAYS -> Math.min(max, Math.max(min, power));
        };
    }

    // =================================================================================================================
    // OTHER MODS' ATTRIBUTES (no code needed: listed in the settings)
    // =================================================================================================================

    /** "modid:attribute=weight": each point of that attribute adds weight to her power multiplier. */
    public record Extra(String attribute, double weight) {}

    /** The [compat] extraAttributes lines read; a line that isn't "namespace:path=number" is named in problems and skipped. */
    public static List<Extra> extras(List<? extends String> lines, List<String> problems) {
        List<Extra> out = new ArrayList<>();
        for (String raw : lines) {
            String line = raw == null ? "" : raw.trim();
            int eq = line.lastIndexOf('=');
            String id = eq < 0 ? line : line.substring(0, eq).trim();
            double w;
            try {
                w = eq < 0 ? Double.NaN : Double.parseDouble(line.substring(eq + 1).trim());
            } catch (NumberFormatException e) {
                w = Double.NaN;
            }
            if (!id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+") || !Double.isFinite(w)) {
                problems.add("extraAttributes: \"" + raw + "\" isn't namespace:attribute=weight");
                continue;
            }
            out.add(new Extra(id, w));
        }
        return out;
    }

    /** The multiplier other mods' attributes give her: 1 plus each attribute's value times its weight (never below 1). */
    public static double extrasMultiplier(Map<String, Double> values, List<Extra> extras) {
        double m = 1.0;
        for (Extra e : extras) {
            Double v = values.get(e.attribute());
            if (v != null && Double.isFinite(v)) m += v * e.weight();
        }
        return Math.max(1.0, m);
    }

    /** The multiplier a power from another mod gives (Tensura's EP): 1 up to the baseline, then the square root of how far past it. */
    public static double fromEnergy(double energy, double baseline) {
        if (!(energy > 0) || !(baseline > 0) || energy <= baseline) return 1.0;
        return Math.sqrt(energy / baseline);
    }

    /** A power for people to read: "1.4×". */
    public static String show(double power) {
        return power >= 10 ? String.format(java.util.Locale.ROOT, "%.0f×", power) : String.format(java.util.Locale.ROOT, "%.1f×", power);
    }
}
