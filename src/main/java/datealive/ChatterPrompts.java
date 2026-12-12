package datealive;

/**
 * Instructions for the AI when a spirit says just one line out loud (a speech bubble): reacting to a gift, commenting
 * on the world, asking for a date place. Much shorter than a conversation prompt, so each line costs very little.
 */
public final class ChatterPrompts {
    private ChatterPrompts() {}

    /** Who she is, where she is and how she feels about the player. */
    public record Who(String name, String personalityKey, String identity, String playerName, String stage, String place) {}

    public static String system(Who w) {
        SpiritPersonas.Personality p = SpiritPersonas.personality(w.personalityKey());
        return "You are " + w.name() + ", a Spirit: an adult woman from another dimension, living in a Minecraft world.\n"
                + "Your power: " + SpiritPersonas.powerDescription(w.identity()) + ".\n"
                + "Your personality: " + p.description() + ".\n"
                + "How you feel about " + w.playerName() + ": " + SpiritPersonas.stageDescription(w.stage()) + ".\n"
                + (w.place() == null || w.place().isBlank() ? "" : w.place() + "\n")
                + "\nSay ONE short line out loud, the way she would: at most 20 words. Plain words only: no actions in asterisks, "
                + "no emojis, no quotes around it. Never mention being an AI, a model or a game.\n"
                + "Lines in square brackets describe what just happened.\n"
                + "Answer with JSON only: {\"reply\": \"what you say\"}";
    }

    /** tier: 0 hated, 1 unimpressed, 2 liked, 3 her favourite. */
    public static String gift(String playerName, String item, int tier) {
        String feeling = switch (tier) {
            case 3 -> "It is your favourite thing in the world, and you are delighted";
            case 2 -> "You like it";
            case 1 -> "You are not impressed by it, but you take it";
            default -> "You find it insulting or useless, and you are annoyed";
        };
        return "[" + playerName + " just gave you " + item + " as a gift. " + feeling + ".]";
    }

    public static String moment(CommentTracker.Moment m, String detail) {
        return "[" + capitalize(m.description) + (detail == null || detail.isBlank() ? "" : " (" + detail + ")") + ". You are walking along with them.]";
    }

    public static String dateAsked(String playerName, DatePlace place) {
        return "[" + playerName + " just asked you out on a date. You say yes, and ask them to take you to " + place.phrase
                + ". Mention the place.]";
    }

    public static String dateArrived(DatePlace place) {
        return "[You have just arrived together at " + place.phrase + " for your date. React to the place.]";
    }

    public static String dateMissed(DatePlace place) {
        return "[Your date is over: they never took you to " + place.phrase + " as you hoped. You are disappointed.]";
    }

    public static String summoned(String playerName) {
        return "[" + playerName + " just called you to their side with your bond, and you appeared next to them.]";
    }

    public static String raidWarning() {
        return "[You sense the AST (soldiers who hunt spirits) closing in on you. Warn the player, worried.]";
    }

    public static String raidWon(String playerName) {
        return "[" + playerName + " just fought off a whole AST strike team to protect you. Thank them.]";
    }

    public static String raidEscaped() {
        return "[The AST soldiers hunting you just gave up and flew off. You are relieved.]";
    }

    /** She is a Demon King and was just beaten; she lies broken on the ground. */
    public static String broken(InverseRules.Cause cause) {
        return "[You are a Demon King: " + cause.description + ". You were just beaten and you collapse, broken and bitter.]";
    }

    public static String rescued(String playerName) {
        return "[" + playerName + " just reached your heart and pulled you out of your despair. You are yourself again.]";
    }

    public static String rescueFailed() {
        return "[The player tried to reach you, but their words only made you angrier. You get up to fight again.]";
    }

    private static String capitalize(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
