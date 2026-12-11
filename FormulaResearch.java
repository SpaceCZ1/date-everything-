package datealive;

import java.util.List;

/**
 * The rules of formula research at a Formula Lab, apart from the minigame (FormulaWave) and the loot (ResearchLoot): its
 * power, its materials, what a failure costs, the blueprint's wear, and what the console says. Plain Java; the numbers come
 * from the config's [research] section and the world's gamerules (DateALiveConfig.researchRules).
 */
public final class FormulaResearch {
    private FormulaResearch() {}

    /** What a failed research costs (the power it used is always gone). */
    public enum Loss {
        /** Nothing but the power. */
        NOTHING,
        /** The materials; the Blank Formula and the blueprint come back. */
        MATERIALS,
        /** The materials and the Blank Formula; the blueprint comes back. */
        MATERIALS_AND_BLANK,
        /** Everything: materials, Blank Formula and blueprint. */
        EVERYTHING;

        public boolean materials() { return this != NOTHING; }
        public boolean blank() { return this == MATERIALS_AND_BLANK || this == EVERYTHING; }
        public boolean blueprint() { return this == EVERYTHING; }
    }

    /**
     * @param energyCost power one research needs (it must all be stored to start; it's used up as the research goes)
     * @param energyCapacity how much the console stores (at least energyCost)
     * @param maxInput the most power it takes in per tick
     * @param materials as in ResearchMaterials ("4 minecraft:diamond")
     * @param formulas Spirit Formulas a research makes
     * @param blueprintUses researches a blueprint lasts (0 = it never wears out)
     * @param loss what a failure costs
     * @param autoTicks how long a research takes on its own (gamerule researchMinigame off)
     * @param timeoutSeconds a minigame that sends nothing for this long has been abandoned
     * @param wave the minigame's numbers, before the world's difficulty
     * @param loot where the Blank Formulas and blueprints are found
     */
    public record Rules(int energyCost, int energyCapacity, int maxInput, List<String> materials, int formulas, int blueprintUses,
                        Loss loss, int autoTicks, int timeoutSeconds, FormulaWave.Rules wave, ResearchLoot.Rules loot) {
        public static final Rules DEFAULT = new Rules(100_000, 200_000, 2_000, ResearchMaterials.DEFAULT, 1, 0, Loss.MATERIALS, 1200, 15,
                FormulaWave.Rules.DEFAULT, ResearchLoot.Rules.DEFAULT);

        /** What the console stores: never less than one research needs. */
        public int capacity() {
            return Math.max(energyCapacity, energyCost);
        }
    }

    /** Power used by the end of tick {@code t} of a research that lasts at most {@code length} ticks: evenly, all by the end. */
    public static long usedBy(int t, int length, int cost) {
        if (length <= 0 || t >= length) return cost;
        if (t <= 0) return 0;
        return (long) cost * t / length;
    }

    /** A blueprint's uses after one more research: how many it has been used, or -1 when it has worn out. */
    public static int wear(int used, int uses) {
        if (uses <= 0) return used;
        return used + 1 >= uses ? -1 : used + 1;
    }

    /** What the player is told a failure cost. */
    public static String failureText(Loss loss) {
        return switch (loss) {
            case NOTHING -> "Nothing was lost but the power.";
            case MATERIALS -> "The materials are lost; the Blank Formula and the blueprint are back in the lab.";
            case MATERIALS_AND_BLANK -> "The materials and the Blank Formula are lost; the blueprint is back in the lab.";
            case EVERYTHING -> "The materials, the Blank Formula and the blueprint are lost.";
        };
    }

    /** What the console says before a research. */
    public enum Status {
        READY, OFF, BUSY, NOT_BUILT, NO_BLANK, NO_BLUEPRINT, NO_MATERIALS, OUTPUT_FULL, NO_POWER;

        public boolean ready() { return this == READY; }
    }

    /** The first thing in the way of a research, in the order a player would fix them. */
    public static Status status(boolean ruleOn, boolean busy, boolean built, boolean blank, boolean blueprint, boolean materials,
                                boolean outputRoom, long energy, int cost) {
        if (!ruleOn) return Status.OFF;
        if (busy) return Status.BUSY;
        if (!built) return Status.NOT_BUILT;
        if (!blank) return Status.NO_BLANK;
        if (!blueprint) return Status.NO_BLUEPRINT;
        if (!materials) return Status.NO_MATERIALS;
        if (!outputRoom) return Status.OUTPUT_FULL;
        if (energy < cost) return Status.NO_POWER;
        return Status.READY;
    }

    /** The console's line for it, for this project: a blueprint research writes on a Blank Schematic, and a tier III one needs
     *  the tier II blueprint it builds on. */
    public static String text(Status s, ResearchProjects.Project p) {
        if (p != null && !p.formula()) {
            if (s == Status.NO_BLANK) return "Put in a Blank Schematic";
            if (s == Status.NO_BLUEPRINT) return "Put in " + p.blueprintText();
        }
        return text(s);
    }

    /** The console's line for it. */
    public static String text(Status s) {
        return switch (s) {
            case READY -> "Ready to research";
            case OFF -> "Research is off in this world";
            case BUSY -> "A research is under way";
            case NOT_BUILT -> "The lab isn't built yet";
            case NO_BLANK -> "Put in a Blank Formula";
            case NO_BLUEPRINT -> "Put in a Formula Blueprint";
            case NO_MATERIALS -> "Materials missing";
            case OUTPUT_FULL -> "Empty the output slot first";
            case NO_POWER -> "Not enough power stored";
        };
    }
}
