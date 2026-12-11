package datealive;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * What the AI said as her, read out of its answer.
 *
 * The AI is asked for {"reply": "...", "score": 0, "end": false, "remember": ""}, but models sometimes wrap that in
 * ```json fences, add a sentence before it, or ignore the format altogether. All of those are handled: when no usable
 * JSON is found, the whole text becomes her reply with a neutral score.
 *
 * @param score      how much she liked the player's message, -10..10 (clamped)
 * @param end        she is leaving because the message hurt or disgusted her
 * @param remember   a short fact about the player she wants to keep ("" for none)
 * @param structured false when the answer was not in the requested format
 */
public record SpiritReply(String reply, int score, boolean end, String remember, boolean structured) {

    public static final int MAX_REPLY = 400;
    public static final int MAX_REMEMBER = 120;

    public static SpiritReply parse(String raw) {
        String text = raw == null ? "" : raw.trim();
        JsonObject json = findJson(text);
        if (json == null) {
            return new SpiritReply(cleanReply(text), 0, false, "", false);
        }
        String reply = firstString(json, "reply", "message", "text", "response");
        int score = clamp(number(json.get("score")), -10, 10);
        boolean end = bool(json.get("end"));
        String remember = cleanLine(firstString(json, "remember", "memory", "note"), MAX_REMEMBER);
        if (remember.equals("\"\"") || remember.equalsIgnoreCase("none") || remember.equalsIgnoreCase("null")) remember = "";
        return new SpiritReply(cleanReply(reply), score, end, remember, !reply.isBlank());
    }

    /** Her reply as JSON, the way it is fed back to the AI as conversation history. */
    public String toHistoryJson() {
        JsonObject o = new JsonObject();
        o.addProperty("reply", reply);
        o.addProperty("score", score);
        o.addProperty("end", end);
        o.addProperty("remember", remember);
        return o.toString();
    }

    // -----------------------------------------------------------------------------------------------------------------

    /** The JSON object in the text: the whole text, or the part from the first '{' to the last '}'. */
    private static JsonObject findJson(String text) {
        String t = text;
        if (t.startsWith("```")) {                         // ```json ... ```
            int firstNewline = t.indexOf('\n');
            t = firstNewline < 0 ? "" : t.substring(firstNewline + 1);
            int fence = t.lastIndexOf("```");
            if (fence >= 0) t = t.substring(0, fence);
        }
        int open = t.indexOf('{');
        int close = t.lastIndexOf('}');
        if (open < 0 || close <= open) return null;
        try {
            JsonElement e = JsonParser.parseString(t.substring(open, close + 1));
            return e.isJsonObject() ? e.getAsJsonObject() : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static String firstString(JsonObject o, String... keys) {
        for (String k : keys) {
            if (o.has(k) && o.get(k).isJsonPrimitive()) {
                String s = o.get(k).getAsString();
                if (!s.isBlank()) return s;
            }
        }
        return "";
    }

    private static int number(JsonElement e) {
        if (e == null || !e.isJsonPrimitive()) return 0;
        try {
            return (int) Math.round(Double.parseDouble(e.getAsString().trim().replace("+", "")));
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    private static boolean bool(JsonElement e) {
        if (e == null || !e.isJsonPrimitive()) return false;
        String s = e.getAsString().trim();
        return s.equalsIgnoreCase("true") || s.equals("1") || s.equalsIgnoreCase("yes");
    }

    static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    /**
     * Makes her reply safe and tidy for the chat window: no formatting codes or control characters, one line, no quotes
     * around it, not too long (cut at the end of a sentence when possible).
     */
    static String cleanReply(String s) {
        String t = cleanLine(s, Integer.MAX_VALUE);
        if (t.length() >= 2 && t.startsWith("\"") && t.endsWith("\"")) t = t.substring(1, t.length() - 1).trim();
        if (t.length() > MAX_REPLY) {
            String cut = t.substring(0, MAX_REPLY);
            int end = Math.max(cut.lastIndexOf(". "), Math.max(cut.lastIndexOf("! "), cut.lastIndexOf("? ")));
            t = end > MAX_REPLY / 2 ? cut.substring(0, end + 1) : cut.substring(0, MAX_REPLY - 3).trim() + "...";
        }
        return t.isEmpty() ? "..." : t;
    }

    /** No section signs or control characters, whitespace squashed to single spaces, at most max characters. */
    static String cleanLine(String s, int max) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '§') { i++; continue; }          // a formatting code and the letter after it
            b.append(Character.isISOControl(c) || Character.isWhitespace(c) ? ' ' : c);
        }
        String t = b.toString().replaceAll(" {2,}", " ").trim();
        return t.length() > max ? t.substring(0, max).trim() : t;
    }
}
