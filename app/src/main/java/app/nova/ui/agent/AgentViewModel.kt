package app.nova.ui.agent

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.nova.core.agent.AgentEngine
import app.nova.core.agent.AgentResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AgentUiState(
    val lastResult: AgentResult? = null,
    val isRunning: Boolean = false,
    val history: List<AgentResult> = emptyList()
)

class AgentViewModel(
    private val engine: AgentEngine
) : ViewModel() {

    private val _uiState = MutableStateFlow(AgentUiState())
    val uiState: StateFlow<AgentUiState> = _uiState.asStateFlow()

    fun execute(phrase: String) {
        if (phrase.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRunning = true) }
            val result = engine.handle(phrase)
            _uiState.update {
                it.copy(
                    isRunning = false,
                    lastResult = result,
                    history = (listOf(result) + it.history).take(20)
                )
            }
        }
    }

    fun clear() {
        _uiState.update { it.copy(lastResult = null) }
    }
}