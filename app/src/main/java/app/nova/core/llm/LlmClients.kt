package app.nova.core.llm

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * HTTP-клиенты LLM на OkHttp.
 */
internal object LlmHttp {
    val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    val jsonMedia = "application/json; charset=utf-8".toMediaType()
    val formMedia = "application/x-www-form-urlencoded".toMediaType()
}

object XaiClient {

    private const val ENDPOINT = "https://api.x.ai/v1/chat/completions"
    private const val MODEL = "grok-2-latest"

    suspend fun chat(apiKey: String, system: String, messages: List<ChatMessage>): String =
        withContext(Dispatchers.IO) {
            val body = JSONObject().apply {
                put("model", MODEL)
                put("temperature", 0.7)
                put("max_tokens", 1024)
                put("messages", JSONArray().apply {
                    put(JSONObject().put("role", "system").put("content", system))
                    messages.forEach { m ->
                        put(JSONObject().put("role", m.role).put("content", m.content))
                    }
                })
            }
            val request = Request.Builder()
                .url(ENDPOINT)
                .header("Authorization", "Bearer ${apiKey.trim()}")
                .header("Content-Type", "application/json")
                .post(body.toString().toRequestBody(LlmHttp.jsonMedia))
                .build()

            LlmHttp.client.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw LlmException(
                        humanHttp("Grok/xAI", response.code, text),
                        "xAI"
                    )
                }
                JSONObject(text)
                    .getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content")
                    .trim()
            }
        }
}

object GroqClient {

    private const val ENDPOINT = "https://api.groq.com/openai/v1/chat/completions"
    private const val MODEL = "llama-3.3-70b-versatile"

    suspend fun chat(apiKey: String, system: String, messages: List<ChatMessage>): String =
        withContext(Dispatchers.IO) {
            val key = apiKey.trim()
            if (key.startsWith("xai-", ignoreCase = true)) {
                throw LlmException(
                    "Это ключ xAI/Grok (xai-…). Вставьте его в карточку «Grok (xAI)», а не в Groq.",
                    "Groq"
                )
            }
            val body = JSONObject().apply {
                put("model", MODEL)
                put("temperature", 0.7)
                put("max_tokens", 1024)
                put("messages", JSONArray().apply {
                    put(JSONObject().put("role", "system").put("content", system))
                    messages.forEach { m ->
                        put(JSONObject().put("role", m.role).put("content", m.content))
                    }
                })
            }
            val request = Request.Builder()
                .url(ENDPOINT)
                .header("Authorization", "Bearer $key")
                .post(body.toString().toRequestBody(LlmHttp.jsonMedia))
                .build()

            LlmHttp.client.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw LlmException(humanHttp("Groq", response.code, text), "Groq")
                }
                JSONObject(text)
                    .getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content")
                    .trim()
            }
        }
}

object GeminiClient {

    private const val MODEL = "gemini-2.0-flash"

    suspend fun chat(apiKey: String, system: String, messages: List<ChatMessage>): String =
        withContext(Dispatchers.IO) {
            val url =
                "https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent?key=${apiKey.trim()}"

            val contents = JSONArray()
            messages.forEach { m ->
                val role = if (m.role == "assistant") "model" else "user"
                contents.put(
                    JSONObject()
                        .put("role", role)
                        .put("parts", JSONArray().put(JSONObject().put("text", m.content)))
                )
            }

            val body = JSONObject().apply {
                put(
                    "systemInstruction",
                    JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system)))
                )
                put("contents", contents)
                put(
                    "generationConfig",
                    JSONObject().put("temperature", 0.7).put("maxOutputTokens", 1024)
                )
            }

            val request = Request.Builder()
                .url(url)
                .post(body.toString().toRequestBody(LlmHttp.jsonMedia))
                .build()

            LlmHttp.client.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw LlmException(humanHttp("Gemini", response.code, text), "Gemini")
                }
                JSONObject(text)
                    .getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
                    .trim()
            }
        }
}

object GigaChatClient {

    private const val OAUTH = "https://ngw.devices.sberbank.ru:9443/api/v2/oauth"
    private const val CHAT = "https://gigachat.devices.sberbank.ru/api/v1/chat/completions"

    suspend fun chat(apiKey: String, system: String, messages: List<ChatMessage>): String =
        withContext(Dispatchers.IO) {
            val accessToken = obtainAccessToken(apiKey.trim())

            val body = JSONObject().apply {
                put("model", "GigaChat")
                put("messages", JSONArray().apply {
                    put(JSONObject().put("role", "system").put("content", system))
                    messages.forEach { m ->
                        put(JSONObject().put("role", m.role).put("content", m.content))
                    }
                })
                put("temperature", 0.7)
                put("max_tokens", 1024)
            }

            val request = Request.Builder()
                .url(CHAT)
                .header("Authorization", "Bearer $accessToken")
                .header("Accept", "application/json")
                .post(body.toString().toRequestBody(LlmHttp.jsonMedia))
                .build()

            LlmHttp.client.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw LlmException(humanHttp("GigaChat", response.code, text), "GigaChat")
                }
                JSONObject(text)
                    .getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content")
                    .trim()
            }
        }

    fun obtainAccessToken(apiKey: String): String {
        // JWT / access token
        if (apiKey.count { it == '.' } >= 2 && !apiKey.contains(':')) {
            return apiKey
        }

        val basic = normalizeBasicKey(apiKey)

        val request = Request.Builder()
            .url(OAUTH)
            .header("Authorization", "Basic $basic")
            .header("Accept", "application/json")
            .header("RqUID", UUID.randomUUID().toString())
            .post("scope=GIGACHAT_API_PERS".toRequestBody(LlmHttp.formMedia))
            .build()

        LlmHttp.client.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw LlmException(
                    "GigaChat OAuth ${response.code}: ${text.take(180)}. " +
                        "Нужен Authorization key из Sber Studio (или client_id:client_secret).",
                    "GigaChat"
                )
            }
            return JSONObject(text).getString("access_token")
        }
    }

    /**
     * Studio даёт уже Base64. Если вставили client_id:client_secret — кодируем.
     */
    private fun normalizeBasicKey(raw: String): String {
        val k = raw.trim().removePrefix("Basic ").trim()
        if (k.contains(':')) {
            return Base64.encodeToString(k.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        }
        return k
    }
}

private fun humanHttp(name: String, code: Int, body: String): String {
    val snippet = body.replace("\n", " ").take(160)
    return when (code) {
        401, 403 -> "$name: ключ отклонён ($code). Проверьте, что ключ от этого сервиса и не истёк. $snippet"
        429 -> "$name: лимит запросов ($code). Подождите и попробуйте снова."
        in 500..599 -> "$name: сервер недоступен ($code)."
        else -> "$name HTTP $code: $snippet"
    }
}
