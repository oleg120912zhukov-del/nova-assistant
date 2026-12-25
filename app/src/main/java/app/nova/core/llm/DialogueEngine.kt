package app.nova.core.llm

import android.util.Log
import app.nova.core.character.CharacterSettingsStore
import app.nova.core.keys.CloudKeyRepository
import app.nova.core.keys.CloudProvider
import app.nova.core.memory.MemoryRepository
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Единая точка вызова LLM с fallback по приоритету.
 */
class LlmService(
    private val keyRepository: CloudKeyRepository
) {
    private val order = listOf(
        CloudProvider.GROQ,
        CloudProvider.GEMINI,
        CloudProvider.GIGACHAT
    )

    suspend fun chat(system: String, messages: List<ChatMessage>): Pair<String, CloudProvider> {
        val errors = mutableListOf<String>()

        for (provider in order) {
            val key = keyRepository.getRawKey(provider) ?: continue
            try {
                val answer = when (provider) {
                    CloudProvider.GROQ -> GroqClient.chat(key, system, messages)
                    CloudProvider.GEMINI -> GeminiClient.chat(key, system, messages)
                    CloudProvider.GIGACHAT -> GigaChatClient.chat(key, system, messages)
                }
                return answer to provider
            } catch (e: Exception) {
                Log.w(TAG, "${provider.displayName} failed: ${e.message}")
                errors += "${provider.displayName}: ${e.message?.take(80)}"
            }
        }

        throw LlmException(
            if (errors.isEmpty()) {
                "Нет сохранённых ключей. Добавьте Groq, Gemini или GigaChat в настройках."
            } else {
                "Все провайдеры недоступны:\n" + errors.joinToString("\n")
            }
        )
    }

    companion object {
        private const val TAG = "LlmService"
    }
}

/**
 * Диалоговый движок: system prompt + память + история + LLM.
 */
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
            append("\nОтвечай на языке пользователя. Будь полезной.")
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