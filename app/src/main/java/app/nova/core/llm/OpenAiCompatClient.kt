package app.nova.core.llm

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

/**
 * Единый клиент OpenAI-compatible chat/completions.
 * Работает с Groq, xAI, OpenRouter, Ollama и т.д.
 */
object OpenAiCompatClient {

    suspend fun chat(
        apiKey: String,
        baseUrl: String,
        model: String,
        system: String,
        messages: List<ChatMessage>,
        providerLabel: String = "OpenAI-compat"
    ): String = withContext(Dispatchers.IO) {
        val root = baseUrl.trim().trimEnd('/')
        val url = if (root.endsWith("/v1")) {
            "$root/chat/completions"
        } else if (root.contains("/openai/v1")) {
            "$root/chat/completions"
        } else {
            "$root/chat/completions"
        }

        val body = JSONObject().apply {
            put("model", model)
            put("temperature", 0.7)
            put("max_tokens", 1024)
            put("messages", JSONArray().apply {
                if (system.isNotBlank()) {
                    put(JSONObject().put("role", "system").put("content", system))
                }
                messages.forEach { m ->
                    put(JSONObject().put("role", m.role).put("content", m.content))
                }
            })
        }

        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer ${apiKey.trim()}")
            .header("Content-Type", "application/json")
            .post(body.toString().toRequestBody(LlmHttp.jsonMedia))
            .build()

        LlmHttp.client.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw LlmException(
                    humanHttp(providerLabel, response.code, text),
                    providerLabel
                )
            }
            val json = JSONObject(text)
            val choices = json.optJSONArray("choices")
                ?: throw LlmException("$providerLabel: нет choices в ответе", providerLabel)
            choices.getJSONObject(0)
                .getJSONObject("message")
                .getString("content")
                .trim()
        }
    }

    private fun humanHttp(name: String, code: Int, body: String): String {
        val snippet = body.replace("\n", " ").take(200)
        return when (code) {
            401, 403 -> "$name: ключ отклонён ($code). $snippet"
            404 -> "$name: URL/модель не найдены ($code). Проверьте base URL и model. $snippet"
            429 -> "$name: лимит ($code)"
            in 500..599 -> "$name: сервер $code"
            else -> "$name HTTP $code: $snippet"
        }
    }
}
