package datealive;

/**
 * Which AI writes what the spirits say. Chosen in config/datealive-common.toml.
 *
 * The default models are the fast, cheap ones of each service (checked November 2026). Any other model of the same
 * service can be put in the config instead.
 */
public enum AiProvider {
    /** No AI: spirits use the scripted conversations. */
    NONE("", "", ""),
    /** Anthropic's Claude. Needs an API key from platform.claude.com. */
    CLAUDE("claude-haiku-5-5", "https://api.anthropic.com/v1", "ANTHROPIC_API_KEY"),
    /** OpenAI's ChatGPT models. Needs an API key from platform.openai.com. The base URL can point at any service that
     *  speaks the same Chat Completions format (OpenRouter, LM Studio, ...). */
    CHATGPT("gpt-6-luna", "https://api.openai.com/v1", "OPENAI_API_KEY"),
    /** Google's Gemini. Needs an API key from aistudio.google.com. */
    GEMINI("gemini-3.5-flash-lite", "https://generativelanguage.googleapis.com/v1beta", "GEMINI_API_KEY"),
    /** A model running on your own computer through Ollama (ollama.com). Free and offline, no key. */
    OLLAMA("gemma4", "http://localhost:11434", "");

    /** The model used when the config leaves it empty. */
    public final String defaultModel;
    /** Where the service lives, without a trailing slash. */
    public final String defaultBaseUrl;
    /** Environment variable that is read when the config has no key (so a key does not have to sit in a file). */
    public final String keyEnvironmentVariable;

    AiProvider(String defaultModel, String defaultBaseUrl, String keyEnvironmentVariable) {
        this.defaultModel = defaultModel;
        this.defaultBaseUrl = defaultBaseUrl;
        this.keyEnvironmentVariable = keyEnvironmentVariable;
    }

    public boolean needsKey() {
        return this == CLAUDE || this == CHATGPT || this == GEMINI;
    }

    /** Name for messages. */
    public String label() {
        return switch (this) {
            case NONE -> "none";
            case CLAUDE -> "Claude";
            case CHATGPT -> "ChatGPT";
            case GEMINI -> "Gemini";
            case OLLAMA -> "Ollama";
        };
    }
}
