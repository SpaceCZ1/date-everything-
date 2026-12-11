package datealive;

import java.util.List;
import java.util.Random;

/**
 * The Fraxinus crew whispering advice during a talk ("Ask Fraxinus"). Plain Java (FraxinusService and the conversation
 * window do the rest). Reine's advice is good. Sometimes Kannazuki grabs the microphone instead, and his advice is not.
 */
public final class Fraxinus {
    private Fraxinus() {}

    /** enabled: the button shows at all; hints: per talk; wrongChance: percent of hints that come from Kannazuki. */
    public record Rules(boolean enabled, int hints, int wrongChance) {
        public static final Rules DEFAULT = new Rules(true, 1, 25);

        public int hintsForTalk() {
            return enabled ? Math.max(0, hints) : 0;
        }
    }

    public static final String GOOD_ADVISOR = "Reine", BAD_ADVISOR = "Kannazuki";

    /** Is this hint a bad one? The same answer every time for the same talk and step (no rerolling). */
    public static boolean wrong(long seed, int step, int wrongChance) {
        return new Random(seed * 31 + step * 7 + 5).nextInt(100) < wrongChance;
    }

    /** Scripted talks: which answer on screen to point at. order[slot] is the role of that answer. */
    public static int pick(int[] order, boolean wrong) {
        int want = wrong ? ConversationEngine.BAD : ConversationEngine.GOOD;
        for (int slot = 0; slot < order.length; slot++) if (order[slot] == want) return slot;
        return 0;
    }

    public static String speaker(boolean wrong) {
        return wrong ? BAD_ADVISOR : GOOD_ADVISOR;
    }

    /** "[Fraxinus] Reine: ..." for the conversation log. */
    public static String format(String speaker, String advice) {
        return "[Fraxinus] " + speaker + ": " + advice;
    }

    public static String scripted(boolean wrong, String answer) {
        String a = clip(answer, 60);
        return wrong ? "Go with \"" + a + "\"! Trust me, it never fails!" : "Try \"" + a + "\". She'll like that.";
    }

    /** When the AI cannot be reached. */
    public static String fallback(boolean wrong) {
        return wrong ? "Compliment her shoes! All girls love that!" : "Ask about her, and actually listen to the answer.";
    }

    /** The AI prompt for one piece of advice. */
    public static String system(boolean wrong, String spiritName, String personality, String playerName) {
        String who = wrong
                ? "You are Kannazuki, the eccentric vice-commander of the airship Fraxinus. You give " + playerName
                + " confident, dramatic dating advice that is actually terrible and would make " + spiritName + " uncomfortable. Keep it funny, never mean or crude."
                : "You are Reine, the calm analysis officer of the airship Fraxinus. You watch " + playerName + " talk with the Spirit "
                + spiritName + " and whisper one short, genuinely good suggestion for what to say next.";
        return who + " " + spiritName + " is " + personality + ". Answer with JSON only: {\"reply\": \"<your advice, at most 25 words>\"}. "
                + "Lines in square brackets are notes from the game, not things anyone said.";
    }

    /** The talk so far, for the advisor (her lines and the player's). */
    public static String transcript(List<AiRequests.ChatTurn> turns, String spiritName, String playerName) {
        StringBuilder sb = new StringBuilder("[The conversation so far:]\n");
        int start = Math.max(0, turns.size() - 8);
        for (int i = start; i < turns.size(); i++) {
            AiRequests.ChatTurn t = turns.get(i);
            String text = t.text().replace("[", "(").replace("]", ")");
            sb.append(t.fromPlayer() ? playerName : spiritName).append(": ").append(clip(text, 300)).append('\n');
        }
        sb.append("[What should ").append(playerName).append(" say next?]");
        return sb.toString();
    }

    static String clip(String s, int max) {
        if (s == null) return "";
        String t = s.strip();
        return t.length() <= max ? t : t.substring(0, max - 3) + "...";
    }
}
