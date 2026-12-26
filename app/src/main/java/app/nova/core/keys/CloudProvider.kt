package app.nova.core.keys

/**
 * Как в исходном JARVIS: Groq → Gemini → GigaChat.
 * Плюс OpenAI-compatible (Grok xAI / OpenRouter / любой endpoint).
 */
enum class CloudProvider(
    val displayName: String,
    val role: String,
    val keyPrefixHint: String,
    val docsUrl: String,
    val defaultBaseUrl: String? = null,
    val defaultModel: String? = null
) {
    GROQ(
        displayName = "Groq",
        role = "Основной (быстрый). Ключ gsk_…",
        keyPrefixHint = "gsk_",
        docsUrl = "https://console.groq.com/keys",
        defaultBaseUrl = "https://api.groq.com/openai/v1",
        defaultModel = "llama-3.3-70b-versatile"
    ),
    GEMINI(
        displayName = "Gemini",
        role = "Запасной Google",
        keyPrefixHint = "AIza",
        docsUrl = "https://aistudio.google.com/apikey",
        defaultModel = "gemini-2.0-flash"
    ),
    GIGACHAT(
        displayName = "GigaChat",
        role = "Сбер (из ЕС часто нужен VPN РФ)",
        keyPrefixHint = "",
        docsUrl = "https://developers.sber.ru/studio",
        defaultModel = "GigaChat"
    ),
    OPENAI_COMPAT(
        displayName = "Grok / OpenAI-совместимый",
        role = "xAI, OpenRouter, любой chat/completions",
        keyPrefixHint = "xai- / sk-",
        docsUrl = "https://console.x.ai/",
        defaultBaseUrl = "https://api.x.ai/v1",
        defaultModel = "grok-3"
    );

    companion object {
        /** Порядок как в исходнике: Groq → Gemini → GigaChat, затем compat. */
        val chatOrder: List<CloudProvider> = listOf(GROQ, GEMINI, GIGACHAT, OPENAI_COMPAT)
    }
}
