package app.nova.core.llm

import android.util.Log
import app.nova.core.character.CharacterSettingsStore
import app.nova.core.keys.CloudKeyRepository
import app.nova.core.keys.CloudProvider
import app.nova.core.memory.MemoryRepository
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class LlmService(
    private val keyRepository: CloudKeyRepository
) {
    suspend fun chat(system: String, messages: List<ChatMessage>): Pair<String, CloudProvider> {
        val errors = mutableListOf<String>()

        for (provider in CloudProvider.chatOrder) {
            val key = keyRepository.getRawKey(provider) ?: continue
            try {
                val answer = when (provider) {
                    CloudProvider.GROQ -> {
                        val base = keyRepository.getBaseUrl(provider)
                            ?: "https://api.groq.com/openai/v1"
                        val model = keyRepository.getModel(provider)
                            ?: "llama-3.3-70b-versatile"
                        OpenAiCompatClient.chat(key, base, model, system, messages, "Groq")
                    }
                    CloudProvider.OPENAI_COMPAT -> {
                        val base = keyRepository.getBaseUrl(provider)
                            ?: "https://api.x.ai/v1"
                        val model = keyRepository.getModel(provider) ?: "grok-3"
                        OpenAiCompatClient.chat(key, base, model, system, messages, "Grok/compat")
                    }
                    CloudProvider.GEMINI -> GeminiClient.chat(key, system, messages)
                    CloudProvider.GIGACHAT -> GigaChatClient.chat(key, system, messages)
                }
                return answer to provider
            } catch (e: Exception) {
                Log.w(TAG, "${provider.displayName} failed: ${e.message}")
                errors += "${provider.displayName}: ${e.message?.take(160)}"
            }
        }

        throw LlmException(
            if (errors.isEmpty()) {
                "Нет ключей. Откройте «Облачные ключи» и сохраните Groq (gsk_), " +
                    "Gemini, GigaChat или Grok (xai- / OpenRouter)."
            } else {
                "Не удалось получить ответ:\n" + errors.joinToString("\n")
            }
        )
    }

    companion object {
        private const val TAG = "LlmService"
    }
}

class DialogueEngine(
    private val llm: LlmService,
    private val characterStore: CharacterSettingsStore,
    private val memoryRepo: MemoryRepository
) {
    private val mutex = Mutex()
    private val history = mutableListOf<ChatMessage>()
    private val maxHistory = 12

    suspend fun reply(userText: String): String = mutex.withLock {
        val settings = characterStore.get()
        val facts = memoryRepo.getAll().take(8)

        val system = buildString {
            append(settings.buildSystemPrompt())
            if (facts.isNotEmpty()) {
                append("\n\nЧто ты знаешь о пользователе:\n")
                facts.forEach { append("- ${it.text}\n") }
            }
            append("\nОтвечай на языке пользователя.")
        }

        history.add(ChatMessage("user", userText))
        while (history.size > maxHistory) history.removeAt(0)

        val (answer, provider) = llm.chat(system, history.toList())
        history.add(ChatMessage("assistant", answer))

        Log.d(TAG, "Reply via ${provider.displayName}")
        answer
    }

    fun clearHistory() {
        history.clear()
    }

    companion object {
        private const val TAG = "DialogueEngine"
    }
}
