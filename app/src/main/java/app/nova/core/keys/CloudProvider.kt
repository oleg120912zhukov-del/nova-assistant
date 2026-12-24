package app.nova.core.keys

/**
 * Единственные поддерживаемые облачные провайдеры.
 * Старые/единые ключи полностью удалены.
 */
enum class CloudProvider(
    val displayName: String,
    val role: String,
    val keyPrefixHint: String,
    val docsUrl: String,
    val isFree: Boolean = true
) {
    GROQ(
        displayName = "Groq",
        role = "Основная быстрая модель",
        keyPrefixHint = "gsk_",
        docsUrl = "https://console.groq.com/keys"
    ),
    GEMINI(
        displayName = "Gemini",
        role = "Запасная цепочка",
        keyPrefixHint = "AIza",
        docsUrl = "https://aistudio.google.com/apikey"
    ),
    GIGACHAT(
        displayName = "GigaChat",
        role = "Бесплатно и без VPN (Россия)",
        keyPrefixHint = "",
        docsUrl = "https://developers.sber.ru/studio"
    );

    companion object {
        fun fromId(id: String): CloudProvider? =
            entries.find { it.name.equals(id, ignoreCase = true) }
    }
}