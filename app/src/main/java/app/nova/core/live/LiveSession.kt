package app.nova.core.live

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class LiveState {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    ERROR
}

data class LiveMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val fromUser: Boolean,
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Сессия Live-режима (разговор без слова-активатора).
 * Реальное аудио и LLM подключим позже — сейчас состояние + история.
 */
class LiveSession {

    private val _state = MutableStateFlow(LiveState.IDLE)
    val state: StateFlow<LiveState> = _state.asStateFlow()

    private val _messages = MutableStateFlow<List<LiveMessage>>(emptyList())
    val messages: StateFlow<List<LiveMessage>> = _messages.asStateFlow()

    fun start() {
        if (_state.value != LiveState.IDLE) return
        _state.value = LiveState.LISTENING
    }

    fun stop() {
        _state.value = LiveState.IDLE
    }

    fun setThinking() {
        _state.value = LiveState.THINKING
    }

    fun setSpeaking() {
        _state.value = LiveState.SPEAKING
    }

    fun setError() {
        _state.value = LiveState.ERROR
    }

    fun addUserMessage(text: String) {
        val msg = LiveMessage(fromUser = true, text = text)
        _messages.value = _messages.value + msg
    }

    fun addAssistantMessage(text: String) {
        val msg = LiveMessage(fromUser = false, text = text)
        _messages.value = _messages.value + msg
    }

    fun clearMessages() {
        _messages.value = emptyList()
    }
}