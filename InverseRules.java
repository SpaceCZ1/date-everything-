package datealive;

/**
 * The rules of the inverse arc. Plain Java (InverseService does the Minecraft side).
 *
 * Any spirit can fall into despair and become a Demon King. Four have a canon inverse form with its own identity and
 * dress (Sandalphon -> Nahemah, Metatron -> Satan, Rasiel -> Beelzebub, Zafkiel -> Lucifugus); every other spirit keeps
 * her angel but turns dark and stronger. A Demon King does not die the first time she is beaten: she breaks down for a
 * while. Talk to her then and reach her heart (enough good answers, and she must not walk out) to bring her back.
 */
public final class InverseRules {
    private InverseRules() {}

    /** Why she fell. Her AI is told, so she can speak about it. */
    public enum Cause {
        OWNER_DIED("you watched the person you loved die in front of you"),
        STRUCK_DOWN("you were struck down, and your despair took over"),
        BETRAYED("the person you trusted most hurt you"),
        NEGLECTED("you were left alone and forgotten for far too long"),
        DESPAIR("despair swallowed your heart");

        public final String description;

        Cause(String description) { this.description = description; }

        public static Cause of(String name) {
            for (Cause c : values()) if (c.name().equals(name)) return c;
            return DESPAIR;
        }
    }

    /**
     * everyone: every spirit can invert (false = only the canon four); brokenTicks: how long she stays broken after a
     * defeat; goodNeeded: good answers needed in the rescue talk.
     */
    public record Rules(boolean everyone, int brokenTicks, int goodNeeded) {
        public static final Rules DEFAULT = new Rules(true, 1200, 2);
    }

    /** Health she keeps when she breaks down instead of dying (a tenth). */
    public static final float BROKEN_HEALTH = 0.1F;
    /** Health she gets back when she pulls herself up again. */
    public static final float RECOVER_HEALTH = 0.5F;
    /** After a rescue talk with nothing said, she waits this much longer. */
    public static final int RESUME_TICKS = 400;

    public static String canonInverse(String identity) {
        return switch (identity) {
            case "sandalphon" -> "nahemah";
            case "metatron" -> "satan";
            case "rasiel" -> "beelzebub";
            case "zafkiel" -> "lucifugus";
            default -> null;
        };
    }

    public static String canonAngel(String inverse) {
        return switch (inverse) {
            case "nahemah" -> "sandalphon";
            case "satan" -> "metatron";
            case "beelzebub" -> "rasiel";
            case "lucifugus" -> "zafkiel";
            default -> null;
        };
    }

    public static boolean canInvert(String identity, boolean alreadyInverse, Rules rules) {
        if (alreadyInverse || identity == null || identity.isEmpty() || canonAngel(identity) != null) return false;
        return rules.everyone() || canonInverse(identity) != null;
    }

    /** Despair: whatever she felt before, she is hostile now. */
    public static int affectionAfterInversion(int affection) {
        return Math.min(affection, -20);
    }

    /** Did the talk reach her? */
    public static boolean rescued(int good, int bad, boolean walkedOut, Rules rules) {
        return !walkedOut && good >= rules.goodNeeded() && good > bad;
    }

    /** For the conversation window. */
    public static String notice(Rules rules) {
        return "Reach her heart: " + rules.goodNeeded() + " good answer" + (rules.goodNeeded() == 1 ? "" : "s")
                + " or more, and don't let her walk away.";
    }

    /** What her AI is told during the rescue talk. */
    public static String aiLine(Cause cause, String playerName) {
        return "You have become a Demon King: " + cause.description + ". Despair has swallowed you; you are cold, bitter and hurting, "
                + "and you lash out. You have just been beaten and collapsed. " + playerName + " is trying to reach the real you. "
                + "Do not forgive easily: score only sincere, caring, specific words highly, and let empty or careless words make it worse. "
                + "If they truly reach you, let your old self slowly show through.";
    }
}
