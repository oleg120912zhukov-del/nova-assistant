package app.nova.core.voice

import android.util.Log
import app.nova.core.agent.AgentEngine
import app.nova.core.agent.AgentParser
import app.nova.core.live.LiveSession
import app.nova.core.live.LiveState
import app.nova.core.llm.DialogueEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Listening → ASR → (Agent | LLM) → TTS → Listening
 */
class VoicePipeline(
    private val session: LiveSession,
    private val dialogue: DialogueEngine,
    private val asr: AsrEngine,
    private val tts: TtsEngine,
    private val scope: CoroutineScope,
    private val agent: AgentEngine? = null
) {
    private var active = false
    private var job: Job? = null

    init {
        asr.onFinalResult = { text ->
            if (active) {
                handleUserSpeech(text)
            }
        }
        asr.onError = { msg ->
            if (active) {
                Log.w(TAG, "ASR: $msg")
                if (session.state.value != LiveState.IDLE) {
                    restartListening()
                }
            }
        }
        tts.onDone = {
            if (active) restartListening()
        }
        tts.onError = {
            if (active) restartListening()
        }
    }

    fun start() {
        active = true
        session.start()
        restartListening()
    }

    fun stop() {
        active = false
        job?.cancel()
        asr.stop()
        tts.stop()
        session.stop()
    }

    fun sendText(text: String) {
        if (text.isBlank()) return
        handleUserSpeech(text)
    }

    private fun handleUserSpeech(text: String) {
        job?.cancel()
        job = scope.launch(Dispatchers.Main) {
            asr.stop()
            session.addUserMessage(text)
            session.setThinking()

            try {
                val answer = if (agent != null && AgentParser.isAgentCommand(text)) {
                    agent.handle(text).message
                } else {
                    dialogue.reply(text)
                }
                session.addAssistantMessage(answer)
                session.setSpeaking()
                tts.speak(answer)
            } catch (e: Exception) {
                val err = "Ошибка: ${e.message ?: "нет ответа"}"
                session.addAssistantMessage(err)
                session.setError()
                tts.speak("Не удалось получить ответ")
            }
        }
    }

    private fun restartListening() {
        if (!active) return
        session.start()
        asr.start()
    }

    companion object {
        private const val TAG = "VoicePipeline"
    }
}
