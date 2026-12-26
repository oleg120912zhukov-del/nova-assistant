package app.nova.core.llm

import android.util.Base64
import android.util.Log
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

internal object LlmHttp {
    val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    val jsonMedia = "application/json; charset=utf-8".toMediaType()
    val formMedia = "application/x-www-form-urlencoded".toMediaType()
}

object XaiClient {

    private const val ENDPOINT = "https://api.x.ai/v1/chat/completions"
    // Актуальные id на конец 2026; пробуем по очереди
    private val MODELS = listOf(
        "grok-4-latest",
        "grok-4.3",
        "grok-3-latest",
        "grok-3",
        "grok-4",
        "grok-2-latest"
    )

    suspend fun chat(apiKey: String, system: String, messages: List<ChatMessage>): String =
        withContext(Dispatchers.IO) {
            val key = apiKey.trim()
            if (key.isEmpty()) throw LlmException("Пустой ключ xAI", "xAI")

            var lastError: String = "нет попыток"
            for (model in MODELS) {
                try {
                    return@withContext chatOnce(key, model, system, messages)
                } catch (e: LlmException) {
                    lastError = e.message ?: lastError
                    Log.w("XaiClient", "model $model failed: $lastError")
                    // 401/403 — ключ мёртв, дальше бессмысленно
                    if (lastError.contains("401") || lastError.contains("403") ||
                        lastError.contains("отклонён")
                    ) {
                        throw e
                    }
                }
            }
            throw LlmException("Grok/xAI: все модели недоступны. $lastError", "xAI")
        }

    private fun chatOnce(
        apiKey: String,
        model: String,
        system: String,
        messages: List<ChatMessage>
    ): String {
        val body = JSONObject().apply {
            put("model", model)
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
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
            .post(body.toString().toRequestBody(LlmHttp.jsonMedia))
            .build()

        LlmHttp.client.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw LlmException(humanHttp("Grok/xAI", response.code, text), "xAI")
            }
            return JSONObject(text)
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
    private val MODELS = listOf(
        "llama-3.3-70b-versatile",
        "llama-3.1-70b-versatile",
        "mixtral-8x7b-32768"
    )

    suspend fun chat(apiKey: String, system: String, messages: List<ChatMessage>): String =
        withContext(Dispatchers.IO) {
            val key = apiKey.trim()
            if (key.startsWith("xai-", ignoreCase = true)) {
                throw LlmException(
                    "Это ключ xAI/Grok (xai-…). Вставьте его в карточку «Grok (xAI)».",
                    "Groq"
                )
            }
            var last = ""
            for (model in MODELS) {
                try {
                    return@withContext chatOnce(key, model, system, messages)
                } catch (e: LlmException) {
                    last = e.message ?: last
                    if (last.contains("401") || last.contains("403") || last.contains("отклонён")) {
                        throw e
                    }
                }
            }
            throw LlmException("Groq: $last", "Groq")
        }

    private fun chatOnce(
        apiKey: String,
        model: String,
        system: String,
        messages: List<ChatMessage>
    ): String {
        val body = JSONObject().apply {
            put("model", model)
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
            .header("Authorization", "Bearer $apiKey")
            .post(body.toString().toRequestBody(LlmHttp.jsonMedia))
            .build()

        LlmHttp.client.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw LlmException(humanHttp("Groq", response.code, text), "Groq")
            }
            return JSONObject(text)
                .getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")
                .trim()
        }
    }
}

object GeminiClient {

    private val MODELS = listOf("gemini-2.0-flash", "gemini-1.5-flash", "gemini-1.5-pro")

    suspend fun chat(apiKey: String, system: String, messages: List<ChatMessage>): String =
        withContext(Dispatchers.IO) {
            var last = ""
            for (model in MODELS) {
                try {
                    return@withContext chatOnce(apiKey.trim(), model, system, messages)
                } catch (e: LlmException) {
                    last = e.message ?: last
                    if (last.contains("401") || last.contains("403") || last.contains("отклонён")) {
                        throw e
                    }
                }
            }
            throw LlmException("Gemini: $last", "Gemini")
        }

    private fun chatOnce(
        apiKey: String,
        model: String,
        system: String,
        messages: List<ChatMessage>
    ): String {
        val url =
            "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"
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
            return JSONObject(text)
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

    @Volatile
    private var cachedToken: String? = null

    @Volatile
    private var cachedTokenAt: Long = 0L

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
                    // токен мог протухнуть
                    if (response.code == 401) {
                        cachedToken = null
                    }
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
        val now = System.currentTimeMillis()
        cachedToken?.let { tok ->
            if (now - cachedTokenAt < 25 * 60 * 1000L) return tok
        }

        if (apiKey.count { it == '.' } >= 2 && !apiKey.contains(':')) {
            cachedToken = apiKey
            cachedTokenAt = now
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
                        "Нужен Authorization key из Sber Studio. " +
                        "Из ЕС/за рубежом API Сбера часто недоступен без VPN РФ.",
                    "GigaChat"
                )
            }
            val token = JSONObject(text).getString("access_token")
            cachedToken = token
            cachedTokenAt = now
            return token
        }
    }

    private fun normalizeBasicKey(raw: String): String {
        val k = raw.trim().removePrefix("Basic ").trim()
        if (k.contains(':')) {
            return Base64.encodeToString(k.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        }
        return k
    }
}

private fun humanHttp(name: String, code: Int, body: String): String {
    val snippet = body.replace("\n", " ").take(180)
    return when (code) {
        401, 403 -> "$name: ключ отклонён ($code). Проверьте ключ и баланс. $snippet"
        404 -> "$name: модель/endpoint не найден ($code). $snippet"
        429 -> "$name: лимит запросов ($code). Подождите."
        in 500..599 -> "$name: сервер недоступен ($code)."
        else -> "$name HTTP $code: $snippet"
    }
}
