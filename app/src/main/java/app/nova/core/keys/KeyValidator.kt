package app.nova.core.keys

import app.nova.core.llm.ChatMessage
import app.nova.core.llm.GigaChatClient
import app.nova.core.llm.OpenAiCompatClient
import app.nova.core.llm.GeminiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ValidationResult(
    val ok: Boolean,
    val reason: String
)

/**
 * Проверка ключа реальным коротким chat-запросом (надёжнее /models).
 */
class KeyValidator {

    suspend fun validate(provider: CloudProvider, key: String): Boolean =
        validateWithReason(provider, key).ok

    suspend fun validateWithReason(
        provider: CloudProvider,
        key: String,
        baseUrl: String? = null,
        model: String? = null
    ): ValidationResult = withContext(Dispatchers.IO) {
        val k = key.trim()
        if (k.isEmpty()) return@withContext ValidationResult(false, "пустой ключ")

        val msgs = listOf(ChatMessage("user", "Ответь одним словом: ок"))
        try {
            when (provider) {
                CloudProvider.GROQ -> {
                    val base = baseUrl ?: "https://api.groq.com/openai/v1"
                    val m = model ?: "llama-3.3-70b-versatile"
                    OpenAiCompatClient.chat(k, base, m, "", msgs, "Groq")
                    ValidationResult(true, "chat OK")
                }
                CloudProvider.OPENAI_COMPAT -> {
                    val base = baseUrl ?: "https://api.x.ai/v1"
                    // несколько моделей подряд
                    val models = listOfNotNull(
                        model,
                        "grok-3",
                        "grok-3-latest",
                        "grok-4-latest",
                        "grok-2-latest"
                    ).distinct()
                    var last = ""
                    for (m in models) {
                        try {
                            OpenAiCompatClient.chat(k, base, m, "", msgs, "Grok")
                            return@withContext ValidationResult(true, "chat OK ($m)")
                        } catch (e: Exception) {
                            last = e.message ?: last
                            if (last.contains("401") || last.contains("403")) break
                        }
                    }
                    ValidationResult(false, last.ifBlank { "не удалось" })
                }
                CloudProvider.GEMINI -> {
                    GeminiClient.chat(k, "", msgs)
                    ValidationResult(true, "chat OK")
                }
                CloudProvider.GIGACHAT -> {
                    GigaChatClient.chat(k, "", msgs)
                    ValidationResult(true, "chat OK")
                }
            }
        } catch (e: Exception) {
            ValidationResult(false, e.message?.take(220) ?: "ошибка")
        }
    }
}
