package app.nova.core.keys

import app.nova.core.llm.GigaChatClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class ValidationResult(
    val ok: Boolean,
    val reason: String
)

class KeyValidator(
    private val client: OkHttpClient = defaultClient()
) {

    suspend fun validate(provider: CloudProvider, key: String): Boolean =
        validateWithReason(provider, key).ok

    suspend fun validateWithReason(provider: CloudProvider, key: String): ValidationResult =
        withContext(Dispatchers.IO) {
            val k = key.trim()
            if (k.isEmpty()) return@withContext ValidationResult(false, "пустой ключ")
            try {
                when (provider) {
                    CloudProvider.XAI -> validateXai(k)
                    CloudProvider.GROQ -> validateGroq(k)
                    CloudProvider.GEMINI -> validateGemini(k)
                    CloudProvider.GIGACHAT -> validateGigaChat(k)
                }
            } catch (e: Exception) {
                ValidationResult(false, e.message?.take(200) ?: "сеть/ошибка")
            }
        }

    private fun validateXai(key: String): ValidationResult {
        val request = Request.Builder()
            .url("https://api.x.ai/v1/models")
            .header("Authorization", "Bearer $key")
            .get()
            .build()
        client.newCall(request).execute().use { r ->
            val body = r.body?.string().orEmpty().take(120)
            return if (r.isSuccessful) ValidationResult(true, "OK")
            else ValidationResult(false, "HTTP ${r.code}: $body")
        }
    }

    private fun validateGroq(key: String): ValidationResult {
        if (key.startsWith("xai-", ignoreCase = true)) {
            return ValidationResult(false, "это ключ xAI — вставьте в «Grok (xAI)»")
        }
        val request = Request.Builder()
            .url("https://api.groq.com/openai/v1/models")
            .header("Authorization", "Bearer $key")
            .get()
            .build()
        client.newCall(request).execute().use { r ->
            val body = r.body?.string().orEmpty().take(120)
            return if (r.isSuccessful) ValidationResult(true, "OK")
            else ValidationResult(false, "HTTP ${r.code}: $body")
        }
    }

    private fun validateGemini(key: String): ValidationResult {
        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models?key=$key")
            .get()
            .build()
        client.newCall(request).execute().use { r ->
            val body = r.body?.string().orEmpty().take(120)
            return if (r.isSuccessful) ValidationResult(true, "OK")
            else ValidationResult(false, "HTTP ${r.code}: $body")
        }
    }

    private fun validateGigaChat(key: String): ValidationResult {
        return try {
            val token = GigaChatClient.obtainAccessToken(key)
            if (token.isNotBlank()) ValidationResult(true, "OAuth OK")
            else ValidationResult(false, "пустой token")
        } catch (e: Exception) {
            ValidationResult(
                false,
                (e.message ?: "OAuth fail") + " (из ЕС API Сбера часто режется)"
            )
        }
    }

    companion object {
        private fun defaultClient(): OkHttpClient =
            OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(25, TimeUnit.SECONDS)
                .build()
    }
}
