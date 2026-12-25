package app.nova.core.llm

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Минимальные HTTP-клиенты без внешних зависимостей (OkHttp можно добавить позже).
 */
object GroqClient {

    private const val URL = "https://api.groq.com/openai/v1/chat/completions"
    private const val MODEL = "llama-3.3-70b-versatile"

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

            val conn = (URL(URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Authorization", "Bearer $apiKey")
                setRequestProperty("Content-Type", "application/json")
                doOutput = true
                connectTimeout = 15_000
                readTimeout = 30_000
            }

            OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val response = BufferedReader(InputStreamReader(stream)).use { it.readText() }

            if (code !in 200..299) {
                throw LlmException("Groq HTTP $code: ${response.take(200)}", "Groq")
            }

            val json = JSONObject(response)
            json.getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")
                .trim()
        }
}

object GeminiClient {

    private const val MODEL = "gemini-2.0-flash"

    suspend fun chat(apiKey: String, system: String, messages: List<ChatMessage>): String =
        withContext(Dispatchers.IO) {
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent?key=$apiKey"

            val contents = JSONArray()
            // Gemini: system через systemInstruction, история через contents
            messages.forEach { m ->
                val role = if (m.role == "assistant") "model" else "user"
                contents.put(
                    JSONObject()
                        .put("role", role)
                        .put("parts", JSONArray().put(JSONObject().put("text", m.content)))
                )
            }

            val body = JSONObject().apply {
                put("systemInstruction", JSONObject().put(
                    "parts", JSONArray().put(JSONObject().put("text", system))
                ))
                put("contents", contents)
                put("generationConfig", JSONObject()
                    .put("temperature", 0.7)
                    .put("maxOutputTokens", 1024)
                )
            }

            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                doOutput = true
                connectTimeout = 15_000
                readTimeout = 30_000
            }

            OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val response = BufferedReader(InputStreamReader(stream)).use { it.readText() }

            if (code !in 200..299) {
                throw LlmException("Gemini HTTP $code: ${response.take(200)}", "Gemini")
            }

            val json = JSONObject(response)
            json.getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")
                .trim()
        }
}

object GigaChatClient {

    /**
     * GigaChat требует OAuth-токен.
     * Упрощённо: ожидаем, что пользователь сохранил Authorization key
     * (client_id:client_secret в base64) или уже готовый access token.
     * Полный OAuth-flow добавим при необходимости.
     */
    suspend fun chat(apiKey: String, system: String, messages: List<ChatMessage>): String =
        withContext(Dispatchers.IO) {
            // Получаем access token, если ключ выглядит как Basic auth material
            val accessToken = obtainAccessToken(apiKey)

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

            val conn = (URL("https://gigachat.devices.sberbank.ru/api/v1/chat/completions")
                .openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json")
                doOutput = true
                connectTimeout = 15_000
                readTimeout = 30_000
            }

            OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val response = BufferedReader(InputStreamReader(stream)).use { it.readText() }

            if (code !in 200..299) {
                throw LlmException("GigaChat HTTP $code: ${response.take(200)}", "GigaChat")
            }

            val json = JSONObject(response)
            json.getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")
                .trim()
        }

    private fun obtainAccessToken(apiKey: String): String {
        // Если ключ уже похож на JWT — используем как есть
        if (apiKey.count { it == '.' } >= 2) return apiKey

        val conn = (URL("https://ngw.devices.sberbank.ru:9443/api/v2/oauth")
            .openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Authorization", "Basic $apiKey")
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("RqUID", java.util.UUID.randomUUID().toString())
            doOutput = true
            connectTimeout = 10_000
            readTimeout = 15_000
        }

        OutputStreamWriter(conn.outputStream).use {
            it.write("scope=GIGACHAT_API_PERS")
        }

        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val response = BufferedReader(InputStreamReader(stream)).use { it.readText() }

        if (code !in 200..299) {
            throw LlmException("GigaChat OAuth HTTP $code: ${response.take(200)}", "GigaChat")
        }

        return JSONObject(response).getString("access_token")
    }
}