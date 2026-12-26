package app.nova.core.keys

/**
 * Облачные LLM-провайдеры.
 * Важно: Groq (gsk_) ≠ Grok/xAI (xai-).
 */
enum class CloudProvider(
    val displayName: String,
    val role: String,
    val keyPrefixHint: String,
    val docsUrl: String,
    val isFree: Boolean = true
) {
    XAI(
        displayName = "Grok (xAI)",
        role = "Grok от xAI — ключ с console.x.ai",
        keyPrefixHint = "xai-",
        docsUrl = "https://console.x.ai/"
    ),
    GROQ(
        displayName = "Groq",
        role = "Быстрый LLM (НЕ Grok). Ключ gsk_…",
        keyPrefixHint = "gsk_",
        docsUrl = "https://console.groq.com/keys"
    ),
    GEMINI(
        displayName = "Gemini",
        role = "Запасной Google AI",
        keyPrefixHint = "AIza",
        docsUrl = "https://aistudio.google.com/apikey"
    ),
    GIGACHAT(
        displayName = "GigaChat",
        role = "Сбер: Authorization key (Base64) из Studio",
        keyPrefixHint = "",
        docsUrl = "https://developers.sber.ru/studio"
    );

    companion object {
        fun fromId(id: String): CloudProvider? =
            entries.find { it.name.equals(id, ignoreCase = true) }

        /** Порядок fallback при ответе. */
        val chatOrder: List<CloudProvider> = listOf(XAI, GROQ, GEMINI, GIGACHAT)
    }
}
