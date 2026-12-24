package app.nova.ui.keys

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.nova.core.keys.CloudKeyRepository
import app.nova.core.keys.CloudProvider
import app.nova.core.keys.KeyStatus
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
        if (key.isBlank()) {
            repository.removeKey(provider)
            refresh()
            return
        }
        repository.saveKey(provider, key)
        refresh()

        // Автоматически проверяем
        viewModelScope.launch {
            _uiState.update { it.copy(isValidating = provider) }
            val isValid = validator.validate(provider, key.trim())
            repository.markValidated(provider, isValid)
            _uiState.update {
                it.copy(
                    isValidating = null,
                    states = repository.getAllStates(),
                    message = if (isValid) "${provider.displayName}: ключ проверен" else "${provider.displayName}: ключ не прошёл проверку"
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