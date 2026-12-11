package datealive;

/**
 * Your gender and your body (docs/43), in plain Java: what you chose on your first join (Male, Female or Other; Other picks a
 * feminine or masculine body too), how the mod speaks of you, the body your model gets (a Spirit transformed is a girl, if the
 * server says so), what the Female Gender Mod is told and when, the line the AI is given, and which arms. The chest shape
 * and its physics are BodyShape's (docs/44). GenderService, GenderScreen, BodyRender and FgmBridge do the Minecraft side.
 */
public final class PlayerGender {
    private PlayerGender() {}

    /** The [gender] settings: askOnJoin, spiritsAreGirls, allowChange, femaleGenderMod (sync with it, and its armor). */
    public record Rules(boolean askOnJoin, boolean spiritsAreGirls, boolean allowChange, boolean femaleGenderMod) {
        public static final Rules DEFAULT = new Rules(true, true, true, true);
    }

    /** The [body] settings (each player's own, client file): the chest shape, slim and wide arms, the bounce. */
    public record Look(boolean chestShape, boolean slimArms, boolean bounce) {
        public static final Look DEFAULT = new Look(true, true, true);
    }

    public enum Kind {
        MALE("male", "Male", "he", "him", "his", "man"),
        FEMALE("female", "Female", "she", "her", "her", "woman"),
        OTHER("other", "Other", "they", "them", "their", "person");

        public final String id, label, subject, object, possessive, noun;

        Kind(String id, String label, String subject, String object, String possessive, String noun) {
            this.id = id;
            this.label = label;
            this.subject = subject;
            this.object = object;
            this.possessive = possessive;
            this.noun = noun;
        }

        /** "She", "Her", "Their"... */
        public static String cap(String word) {
            return word.isEmpty() ? word : Character.toUpperCase(word.charAt(0)) + word.substring(1);
        }
    }

    public static final String FEMININE = "feminine", MASCULINE = "masculine";
    public static final int SIZE_MIN = 0, SIZE_MAX = 100, SIZE_DEFAULT = 50;

    /** The kind for an id ("female"), or null (not chosen yet, or nonsense). */
    public static Kind of(String id) {
        if (id == null) return null;
        for (Kind k : Kind.values()) if (k.id.equals(id)) return k;
        return null;
    }

    public static boolean chosen(String gender) {
        return of(gender) != null;
    }

    /** A body that makes sense for the gender: Male masculine, Female feminine, Other its own pick (feminine when it's nonsense). */
    public static String body(String gender, String body) {
        Kind k = of(gender);
        if (k == Kind.MALE) return MASCULINE;
        if (k == Kind.FEMALE) return FEMININE;
        return MASCULINE.equals(body) ? MASCULINE : FEMININE;
    }

    public static int size(int size) {
        return Math.max(SIZE_MIN, Math.min(SIZE_MAX, size));
    }

    /** spirit: a Spirit transformed (not a Sealer). With spiritsAreGirls she's a girl while it lasts. */
    public static boolean girlNow(boolean spirit, Rules r) {
        return spirit && r.spiritsAreGirls();
    }

    /** How the mod speaks of her now: a Spirit transformed is "she" (if the server says so), otherwise her gender, or "they". */
    public static Kind addressed(String gender, boolean spirit, Rules r) {
        if (girlNow(spirit, r)) return Kind.FEMALE;
        Kind k = of(gender);
        return k == null ? Kind.OTHER : k;
    }

    /** Whether her model is feminine now: a Spirit transformed is (if the server says so); otherwise her body. Not chosen: no. */
    public static boolean feminine(String gender, String body, boolean spirit, Rules r) {
        if (girlNow(spirit, r)) return true;
        if (!chosen(gender)) return false;
        return FEMININE.equals(body(gender, body));
    }

    // =================================================================================================================
    // THE FEMALE GENDER MOD
    // =================================================================================================================

    /**
     * What the Female Gender Mod should show (its Gender's name: MALE, FEMALE, OTHER), or null (not chosen: leave it alone).
     * Other with a masculine body is MALE there: its OTHER always has a chest.
     */
    public static String fgm(String gender, String body, boolean spirit, Rules r) {
        Kind k = of(gender);
        if (k == null) return null;
        if (girlNow(spirit, r)) return "FEMALE";
        if (k == Kind.OTHER) return MASCULINE.equals(body(gender, body)) ? "MALE" : "OTHER";
        return k.name();
    }

    /** What a gender set in the Female Gender Mod's menu becomes here: {gender, body}. */
    public static String[] fromFgm(String fgm) {
        return switch (fgm == null ? "" : fgm) {
            case "FEMALE" -> new String[]{"female", FEMININE};
            case "OTHER" -> new String[]{"other", FEMININE};
            case "MALE" -> new String[]{"male", MASCULINE};
            default -> null;
        };
    }

    public enum Sync { NONE, PUSH, PUSH_SAVE, PULL }

    /**
     * What to do this time (the client, once a second). want: what it should show now (fgm(...)); base: the same without a
     * Spirit's girlhood (what its file keeps); fgm: what it shows; lastFgm: what it showed last time (null: the first look);
     * changed: her choice here changed since last time.
     *
     * <ul>
     *   <li>Nothing chosen here: leave it.</li>
     *   <li>Her choice here changed: tell it (and keep it in its file unless it's only for now).</li>
     *   <li>It changed since last time, with no Spirit's girlhood showing: she changed it in its own menu. Take it here.</li>
     *   <li>Otherwise, if it shows something else: tell it (a transformation began or ended, or the first look).</li>
     * </ul>
     */
    public static Sync sync(String want, String base, String fgm, String lastFgm, boolean changed) {
        if (want == null || base == null || fgm == null) return Sync.NONE;
        boolean forNow = !want.equals(base);
        if (changed) return forNow ? Sync.PUSH : Sync.PUSH_SAVE;
        if (lastFgm != null && !fgm.equals(lastFgm) && !forNow) return Sync.PULL;
        if (!fgm.equals(want)) return forNow ? Sync.PUSH : Sync.PUSH_SAVE;
        return Sync.NONE;
    }

    // =================================================================================================================
    // WORDS
    // =================================================================================================================

    /** For the AI: who it's talking to ("" when she hasn't chosen). */
    public static String aiLine(String name, String gender) {
        Kind k = of(gender);
        if (k == null) return "";
        return switch (k) {
            case MALE -> name + " is a man (he/him).";
            case FEMALE -> name + " is a woman (she/her).";
            case OTHER -> name + " is neither a man nor a woman: use they/them.";
        };
    }

    /** Two lines for a prompt, either of them maybe empty. */
    public static String lines(String a, String b) {
        if (a == null || a.isBlank()) return b == null ? "" : b;
        if (b == null || b.isBlank()) return a;
        return a + "\n" + b;
    }

    /** "You're Female now." */
    public static String chosenLine(String gender, String body) {
        Kind k = of(gender);
        if (k == null) return "";
        return "You're " + k.label + (k == Kind.OTHER ? ", with a " + body(gender, body) + " body" : "") + ".";
    }

    // =================================================================================================================
    // THE ARMS (the chest shape is BodyShape's: docs/44)
    // =================================================================================================================

    /** The arms her model should have: slim (true) or wide (false); null: as her skin says (the setting's off, or she hasn't
     *  chosen and isn't a Spirit transformed). */
    public static Boolean slim(Look look, boolean decided, boolean feminine) {
        if (!look.slimArms() || !decided) return null;
        return feminine;
    }
}
