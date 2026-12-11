package datealive;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Turns a conversation into a web request for the chosen AI service, and reads the service's answer back.
 *
 * Every service speaks a slightly different format, so each has its own build and read method here. Nothing in this
 * class touches the network or Minecraft, which makes every format testable. The formats follow each service's own
 * documentation (checked November 2026):
 *   Claude   POST {base}/messages                     x-api-key, anthropic-version
 *   ChatGPT  POST {base}/chat/completions             Authorization: Bearer
 *   Gemini   POST {base}/models/{model}:generateContent   x-goog-api-key
 *   Ollama   POST {base}/api/chat                      (no key, runs on your computer)
 */
public final class AiRequests {
    private AiRequests() {}

    /** Claude API version. This one rejects "temperature", so it is never sent. */
    public static final String ANTHROPIC_VERSION = "2026-10-21";

    /** One message in the conversation: from the player (or the game), or from her. */
    public record ChatTurn(boolean fromPlayer, String text) {}

    /** A ready-to-send web request. */
    public record HttpCall(String url, Map<String, String> headers, String body) {}

    /**
     * What came back. text: what the model wrote (null on failure). error: why it failed (null on success).
     * refused: the service declined to answer, usually because of what the player wrote.
     */
    public record Answer(String text, String error, boolean refused) {
        public boolean ok() { return text != null; }

        static Answer text(String text) { return new Answer(text, null, false); }
        static Answer error(String why) { return new Answer(null, why, false); }
        static Answer refusal(String why) { return new Answer(null, why, true); }
    }

    // =================================================================================================================
    // BUILDING
    // =================================================================================================================

    public static HttpCall build(AiSettings s, String system, List<ChatTurn> turns) {
        return switch (s.provider()) {
            case CLAUDE -> claude(s, system, turns);
            case CHATGPT -> chatgpt(s, system, turns);
            case GEMINI -> gemini(s, system, turns);
            case OLLAMA -> ollama(s, system, turns);
            case NONE -> throw new IllegalStateException("no AI provider is chosen");
        };
    }

    private static Map<String, String> jsonHeaders() {
        Map<String, String> h = new LinkedHashMap<>();
        h.put("content-type", "application/json");
        return h;
    }

    private static HttpCall claude(AiSettings s, String system, List<ChatTurn> turns) {
        JsonObject body = new JsonObject();
        body.addProperty("model", s.model());
        body.addProperty("max_tokens", s.maxOutputTokens());
        body.addProperty("system", system);
        body.add("messages", roleMessages(turns, "user", "assistant", null));
        Map<String, String> h = jsonHeaders();
        h.put("x-api-key", s.apiKey());
        h.put("anthropic-version", ANTHROPIC_VERSION);
        return new HttpCall(s.baseUrl() + "/messages", h, body.toString());
    }

    private static HttpCall chatgpt(AiSettings s, String system, List<ChatTurn> turns) {
        JsonObject body = new JsonObject();
        body.addProperty("model", s.model());
        body.add("messages", roleMessages(turns, "user", "assistant", system));
        body.addProperty("max_completion_tokens", s.maxOutputTokens());
        if (!s.reasoningEffort().isEmpty()) body.addProperty("reasoning_effort", s.reasoningEffort());
        Map<String, String> h = jsonHeaders();
        h.put("authorization", "Bearer " + s.apiKey());
        return new HttpCall(s.baseUrl() + "/chat/completions", h, body.toString());
    }

    private static HttpCall gemini(AiSettings s, String system, List<ChatTurn> turns) {
        JsonObject body = new JsonObject();
        JsonObject sys = new JsonObject();
        sys.add("parts", textParts(system));
        body.add("systemInstruction", sys);
        JsonArray contents = new JsonArray();
        for (ChatTurn t : turns) {
            JsonObject c = new JsonObject();
            c.addProperty("role", t.fromPlayer() ? "user" : "model");
            c.add("parts", textParts(t.text()));
            contents.add(c);
        }
        body.add("contents", contents);
        JsonObject gen = new JsonObject();
        gen.addProperty("maxOutputTokens", s.maxOutputTokens());
        body.add("generationConfig", gen);
        Map<String, String> h = jsonHeaders();
        h.put("x-goog-api-key", s.apiKey());
        return new HttpCall(s.baseUrl() + "/models/" + s.model() + ":generateContent", h, body.toString());
    }

    private static HttpCall ollama(AiSettings s, String system, List<ChatTurn> turns) {
        JsonObject body = new JsonObject();
        body.addProperty("model", s.model());
        body.add("messages", roleMessages(turns, "user", "assistant", system));
        body.addProperty("stream", false);
        body.addProperty("format", "json");
        JsonObject options = new JsonObject();
        options.addProperty("num_predict", s.maxOutputTokens());
        body.add("options", options);
        return new HttpCall(s.baseUrl() + "/api/chat", jsonHeaders(), body.toString());
    }

    private static JsonArray roleMessages(List<ChatTurn> turns, String playerRole, String spiritRole, String system) {
        JsonArray messages = new JsonArray();
        if (system != null) messages.add(message("system", system));
        for (ChatTurn t : turns) messages.add(message(t.fromPlayer() ? playerRole : spiritRole, t.text()));
        return messages;
    }

    private static JsonObject message(String role, String content) {
        JsonObject m = new JsonObject();
        m.addProperty("role", role);
        m.addProperty("content", content);
        return m;
    }

    private static JsonArray textParts(String text) {
        JsonArray parts = new JsonArray();
        JsonObject p = new JsonObject();
        p.addProperty("text", text);
        parts.add(p);
        return parts;
    }

    // =================================================================================================================
    // READING
    // =================================================================================================================

    /** Reads the service's answer. status is the HTTP status code (-1 when the service could not be reached). */
    public static Answer read(AiProvider provider, int status, String body) {
        JsonObject json = null;
        try {
            JsonElement parsed = JsonParser.parseString(body == null ? "" : body);
            if (parsed.isJsonObject()) json = parsed.getAsJsonObject();
        } catch (RuntimeException ignored) {
            // not JSON: handled below
        }
        if (status < 200 || status >= 300) {
            String detail = json == null ? shorten(body) : errorMessage(json);
            return Answer.error("HTTP " + status + (detail.isEmpty() ? "" : ": " + detail));
        }
        if (json == null) return Answer.error("the answer was not readable");
        try {
            return switch (provider) {
                case CLAUDE -> readClaude(json);
                case CHATGPT -> readChatgpt(json);
                case GEMINI -> readGemini(json);
                case OLLAMA -> readOllama(json);
                case NONE -> Answer.error("no AI provider is chosen");
            };
        } catch (RuntimeException e) {
            return Answer.error("the answer had an unexpected shape");
        }
    }

    private static Answer readClaude(JsonObject json) {
        StringBuilder text = new StringBuilder();
        if (json.has("content") && json.get("content").isJsonArray()) {
            for (JsonElement block : json.getAsJsonArray("content")) {
                JsonObject b = block.getAsJsonObject();
                if ("text".equals(str(b, "type"))) text.append(str(b, "text"));
            }
        }
        String stop = str(json, "stop_reason");
        if ("refusal".equals(stop)) return Answer.refusal("Claude declined to answer");
        if (text.toString().isBlank()) return Answer.error("Claude sent no text (stop reason: " + (stop.isEmpty() ? "none" : stop) + ")");
        return Answer.text(text.toString());
    }

    private static Answer readChatgpt(JsonObject json) {
        JsonArray choices = json.has("choices") && json.get("choices").isJsonArray() ? json.getAsJsonArray("choices") : new JsonArray();
        if (choices.isEmpty()) return Answer.error("ChatGPT sent no answer");
        JsonObject first = choices.get(0).getAsJsonObject();
        String finish = str(first, "finish_reason");
        JsonObject message = first.has("message") && first.get("message").isJsonObject() ? first.getAsJsonObject("message") : new JsonObject();
        if (!str(message, "refusal").isEmpty() || "content_filter".equals(finish)) return Answer.refusal("ChatGPT declined to answer");
        String content = str(message, "content");
        if (content.isBlank()) return Answer.error("ChatGPT sent no text (finish reason: " + (finish.isEmpty() ? "none" : finish) + ")");
        return Answer.text(content);
    }

    private static Answer readGemini(JsonObject json) {
        JsonArray candidates = json.has("candidates") && json.get("candidates").isJsonArray() ? json.getAsJsonArray("candidates") : new JsonArray();
        if (candidates.isEmpty()) {
            JsonObject feedback = json.has("promptFeedback") && json.get("promptFeedback").isJsonObject() ? json.getAsJsonObject("promptFeedback") : new JsonObject();
            String block = str(feedback, "blockReason");
            return block.isEmpty() ? Answer.error("Gemini sent no answer") : Answer.refusal("Gemini blocked the message (" + block + ")");
        }
        JsonObject first = candidates.get(0).getAsJsonObject();
        String finish = str(first, "finishReason");
        StringBuilder text = new StringBuilder();
        if (first.has("content") && first.get("content").isJsonObject()) {
            JsonObject content = first.getAsJsonObject("content");
            if (content.has("parts") && content.get("parts").isJsonArray()) {
                for (JsonElement part : content.getAsJsonArray("parts")) {
                    JsonObject p = part.getAsJsonObject();
                    if (p.has("thought") && p.get("thought").isJsonPrimitive() && p.get("thought").getAsBoolean()) continue;  // its private reasoning
                    text.append(str(p, "text"));
                }
            }
        }
        if (text.toString().isBlank()) {
            if (finish.equals("SAFETY") || finish.equals("PROHIBITED_CONTENT") || finish.equals("BLOCKLIST") || finish.equals("SPII")) {
                return Answer.refusal("Gemini blocked the answer (" + finish + ")");
            }
            return Answer.error("Gemini sent no text (finish reason: " + (finish.isEmpty() ? "none" : finish) + ")");
        }
        return Answer.text(text.toString());
    }

    private static Answer readOllama(JsonObject json) {
        if (json.has("error")) return Answer.error(errorMessage(json));
        JsonObject message = json.has("message") && json.get("message").isJsonObject() ? json.getAsJsonObject("message") : new JsonObject();
        String content = str(message, "content");
        if (content.isBlank()) return Answer.error("Ollama sent no text");
        return Answer.text(content);
    }

    /** The error text the services put in their error answers: {"error": {"message": ...}} or {"error": "..."}. */
    static String errorMessage(JsonObject json) {
        if (json.has("error")) {
            JsonElement e = json.get("error");
            if (e.isJsonPrimitive()) return shorten(e.getAsString());
            if (e.isJsonObject()) {
                String m = str(e.getAsJsonObject(), "message");
                if (!m.isEmpty()) return shorten(m);
            }
        }
        String m = str(json, "message");
        return shorten(m);
    }

    /** A string field, or "" when it is missing, null or not a string. */
    static String str(JsonObject o, String key) {
        if (o == null || !o.has(key)) return "";
        JsonElement e = o.get(key);
        if (e == null || e.isJsonNull() || !e.isJsonPrimitive()) return "";
        return e.getAsString();
    }

    static String shorten(String s) {
        if (s == null) return "";
        String one = s.replaceAll("\\s+", " ").trim();
        return one.length() > 160 ? one.substring(0, 157) + "..." : one;
    }
}
