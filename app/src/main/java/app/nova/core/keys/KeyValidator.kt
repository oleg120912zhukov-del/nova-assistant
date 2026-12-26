package app.nova.core.keys

import app.nova.core.llm.GigaChatClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Проверка ключей лёгким запросом.
 */
class KeyValidator(
    private val client: OkHttpClient = defaultClient()
) {

    suspend fun validate(provider: CloudProvider, key: String): Boolean = withContext(Dispatchers.IO) {
        val k = key.trim()
        if (k.isEmpty()) return@withContext false
        try {
            when (provider) {
                CloudProvider.XAI -> validateXai(k)
                CloudProvider.GROQ -> validateGroq(k)
                CloudProvider.GEMINI -> validateGemini(k)
                CloudProvider.GIGACHAT -> validateGigaChat(k)
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun validateXai(key: String): Boolean {
        val request = Request.Builder()
            .url("https://api.x.ai/v1/models")
            .header("Authorization", "Bearer $key")
            .get()
            .build()
        client.newCall(request).execute().use { return it.isSuccessful }
    }

    private fun validateGroq(key: String): Boolean {
        if (key.startsWith("xai-", ignoreCase = true)) return false
        val request = Request.Builder()
            .url("https://api.groq.com/openai/v1/models")
            .header("Authorization", "Bearer $key")
            .get()
            .build()
        client.newCall(request).execute().use { return it.isSuccessful }
    }

    private fun validateGemini(key: String): Boolean {
        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models?key=$key")
            .get()
            .build()
        client.newCall(request).execute().use { return it.isSuccessful }
    }

    private fun validateGigaChat(key: String): Boolean {
        return try {
            GigaChatClient.obtainAccessToken(key).isNotBlank()
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        private fun defaultClient(): OkHttpClient =
            OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .build()
    }
}
