package datealive;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.List;

/**
 * Her voice in her story (docs/45): the story's lines are written, and with an AI set up she says them her own way. One request
 * a scene: all her lines (and her answers to each choice), numbered; back comes one rewritten line for each, the meaning kept.
 * Anything wrong with the answer (too few, too many, empty, too long): the written lines are used. Plain Java.
 */
public final class RoutePrompts {
    private RoutePrompts() {}

    public static final int MAX_LINE = 240;

    /** Who she is and where in her story you are. memories: what she remembers with you (may be empty). */
    public record Who(String name, String personalityKey, String identity, String playerName, String playerLine, String story, String chapter,
                      List<String> memories, String place) {}

    public static String system(Who w) {
        SpiritPersonas.Personality p = SpiritPersonas.personality(w.personalityKey());
        StringBuilder s = new StringBuilder();
        s.append("You are ").append(w.name()).append(", a Spirit: an adult woman from another dimension, living in a Minecraft world.\n");
        s.append("Your power: ").append(SpiritPersonas.powerDescription(w.identity())).append(".\n");
        s.append("Your personality: ").append(p.description()).append(".\n");
        if (w.playerLine() != null && !w.playerLine().isBlank()) s.append(w.playerLine()).append('\n');
        if (w.place() != null && !w.place().isBlank()) s.append(w.place()).append('\n');
        s.append("This is a scene from your story with ").append(w.playerName()).append(", \"").append(w.story()).append("\", in the chapter \"")
                .append(w.chapter()).append("\".\n");
        if (w.memories() != null && !w.memories().isEmpty()) {
            s.append("What you remember together:\n");
            for (String m : w.memories()) s.append("- ").append(m).append('\n');
        }
        s.append("\nYou are given your lines for this scene, numbered. Say each one again in your own voice and personality. Keep what each line "
                + "means, every fact, and every name exactly as written; you may change the words. At most two short sentences each. "
                + "Plain words only: no actions in asterisks, no emojis, no quotes around it. Never mention being an AI, a model or a game.\n"
                + "Answer with JSON only, {\"lines\": [...]}: exactly one string per line, in the same order.");
        return s.toString();
    }

    /** Her lines, numbered, as the message to rewrite. */
    public static String lines(List<String> lines) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < lines.size(); i++) s.append(i + 1).append(". ").append(lines.get(i)).append('\n');
        return s.toString().trim();
    }

    /** The rewritten lines, or null if the answer isn't exactly that many usable lines. */
    public static List<String> parse(String answer, int count) {
        if (answer == null || count <= 0) return null;
        int a = answer.indexOf('['), b = answer.lastIndexOf(']');
        if (a < 0 || b <= a) return null;
        try {
            JsonElement e = JsonParser.parseString(answer.substring(a, b + 1));
            if (!e.isJsonArray()) return null;
            JsonArray arr = e.getAsJsonArray();
            if (arr.size() != count) return null;
            List<String> out = new ArrayList<>();
            for (JsonElement x : arr) {
                if (!x.isJsonPrimitive() || !x.getAsJsonPrimitive().isString()) return null;
                String t = x.getAsString().replace('\n', ' ').trim();
                if (t.startsWith("\"") && t.endsWith("\"") && t.length() > 1) t = t.substring(1, t.length() - 1).trim();
                if (t.isEmpty() || t.length() > MAX_LINE || t.contains("*")) return null;
                out.add(t);
            }
            return out;
        } catch (RuntimeException ex) {
            return null;
        }
    }
}
