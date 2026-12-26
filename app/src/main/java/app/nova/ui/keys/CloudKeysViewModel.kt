package app.nova.ui.keys

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.nova.core.keys.CloudKeyRepository
import app.nova.core.keys.CloudProvider
import app.nova.core.keys.KeyValidator
import app.nova.core.keys.ProviderKeyState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CloudKeysUiState(
    val states: List<ProviderKeyState> = emptyList(),
    val isValidating: CloudProvider? = null,
    val message: String? = null
)

class CloudKeysViewModel(
    private val repository: CloudKeyRepository,
    private val validator: KeyValidator = KeyValidator()
) : ViewModel() {

    private val _uiState = MutableStateFlow(CloudKeysUiState())
    val uiState: StateFlow<CloudKeysUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _uiState.update { it.copy(states = repository.getAllStates(), message = null) }
    }

    fun saveKey(provider: CloudProvider, key: String) {
        val trimmed = key.trim()
        if (trimmed.isEmpty()) {
            repository.removeKey(provider)
            refresh()
            return
        }

        // Автоопределение: не даём положить xai- в Groq и наоборот
        val target = when {
            trimmed.startsWith("xai-", ignoreCase = true) -> CloudProvider.XAI
            trimmed.startsWith("gsk_", ignoreCase = true) -> CloudProvider.GROQ
            trimmed.startsWith("AIza", ignoreCase = true) -> CloudProvider.GEMINI
            else -> provider
        }

        if (target != provider) {
            repository.saveKey(target, trimmed)
            if (provider != target) {
                // убрать ошибочно вставленный в другую карточку
            }
        } else {
            repository.saveKey(provider, trimmed)
        }

        val effective = target
        refresh()

        viewModelScope.launch {
            _uiState.update { it.copy(isValidating = effective) }
            val result = validator.validateWithReason(effective, trimmed)
            repository.markValidated(effective, result.ok)
            _uiState.update {
                it.copy(
                    isValidating = null,
                    states = repository.getAllStates(),
                    message = if (result.ok) {
                        "${effective.displayName}: ключ рабочий ✓" +
                            if (target != provider) " (автоматически в «${effective.displayName}»)" else ""
                    } else {
                        "${effective.displayName}: ${result.reason}"
                    }
                )
            }
        }
    }

    fun removeKey(provider: CloudProvider) {
        repository.removeKey(provider)
        refresh()
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }
}
