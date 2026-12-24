package app.nova.core.keys

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/**
 * Лёгкая проверка ключей.
 * Делает минимальный запрос, чтобы понять, что ключ живой.
 */
class KeyValidator(
    private val client: OkHttpClient = defaultClient()
) {

    suspend fun validate(provider: CloudProvider, key: String): Boolean = withContext(Dispatchers.IO) {
        try {
            when (provider) {
                CloudProvider.GROQ -> validateGroq(key)
                CloudProvider.GEMINI -> validateGemini(key)
                CloudProvider.GIGACHAT -> validateGigaChat(key)
            }
        } catch (e: Exception) {
            false
        }
    }

    private fun validateGroq(key: String): Boolean {
        // Минимальный запрос к models endpoint (не тратит токены)
        val request = Request.Builder()
            .url("https://api.groq.com/openai/v1/models")
            .header("Authorization", "Bearer $key")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            return response.isSuccessful
        }
    }

    private fun validateGemini(key: String): Boolean {
        // List models — безопасный и дешёвый способ
        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models?key=$key")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            return response.isSuccessful
        }
    }

    private fun validateGigaChat(key: String): Boolean {
        // GigaChat использует OAuth2. Здесь упрощённая проверка формата.
        // Полная авторизация (client credentials) будет в следующем подэтапе.
        // Пока считаем ключ валидным, если он не пустой и достаточно длинный.
        // TODO: реализовать получение access_token через https://ngw.devices.sberbank.ru:9443/api/v2/oauth
        return key.isNotBlank() && key.length > 20
    }

    companion object {
        private fun defaultClient(): OkHttpClient =
            OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .build()
    }
}