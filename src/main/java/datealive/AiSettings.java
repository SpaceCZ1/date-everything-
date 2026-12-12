package datealive;

/**
 * Everything one AI request needs, copied out of the config on the server thread. A background thread then only reads
 * this record, never the live config.
 *
 * @param reasoningEffort ChatGPT only: sent as "reasoning_effort" when not empty ("none" makes GPT-6 Luna answer fastest).
 *                        Leave it empty for models that do not reason, or they reject the request.
 */
public record AiSettings(AiProvider provider, String apiKey, String model, String baseUrl, String reasoningEffort,
                         int maxOutputTokens, int timeoutSeconds) {

    /** Fills in the defaults: the provider's model and address, and the key from the environment when none is set. */
    public static AiSettings of(AiProvider provider, String apiKey, String model, String baseUrl, String reasoningEffort,
                                int maxOutputTokens, int timeoutSeconds) {
        String key = apiKey == null ? "" : apiKey.trim();
        if (key.isEmpty() && !provider.keyEnvironmentVariable.isEmpty()) {
            String fromEnv = System.getenv(provider.keyEnvironmentVariable);
            if (fromEnv != null) key = fromEnv.trim();
        }
        String m = model == null || model.isBlank() ? provider.defaultModel : model.trim();
        String url = baseUrl == null || baseUrl.isBlank() ? provider.defaultBaseUrl : baseUrl.trim();
        while (url.endsWith("/")) url = url.substring(0, url.length() - 1);
        return new AiSettings(provider, key, m, url, reasoningEffort == null ? "" : reasoningEffort.trim(),
                Math.max(64, maxOutputTokens), Math.max(5, timeoutSeconds));
    }

    /** Null when the AI can be used, otherwise why not (shown to the player and in the log). */
    public String problem() {
        if (provider == AiProvider.NONE) return "no AI is chosen in the config";
        if (provider.needsKey() && apiKey.isEmpty()) return provider.label() + " needs an API key in config/datealive-common.toml";
        if (model.isEmpty()) return "no model is set";
        return null;
    }
}
