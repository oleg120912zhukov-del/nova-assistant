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
        _uiState.update { it.copy(states = repository.getAllStates()) }
    }

    fun saveKey(
        provider: CloudProvider,
        key: String,
        baseUrl: String? = null,
        model: String? = null
    ) {
        val trimmed = key.trim()
        if (trimmed.isEmpty()) {
            repository.removeKey(provider)
            refresh()
            return
        }

        val target = when {
            trimmed.startsWith("xai-", ignoreCase = true) -> CloudProvider.OPENAI_COMPAT
            trimmed.startsWith("gsk_", ignoreCase = true) -> CloudProvider.GROQ
            trimmed.startsWith("AIza", ignoreCase = true) -> CloudProvider.GEMINI
            else -> provider
        }

        val resolvedBase = when {
            baseUrl != null -> baseUrl
            target == CloudProvider.OPENAI_COMPAT &&
                trimmed.startsWith("xai-", ignoreCase = true) -> "https://api.x.ai/v1"
            target == CloudProvider.OPENAI_COMPAT &&
                trimmed.startsWith("sk-", ignoreCase = true) -> "https://openrouter.ai/api/v1"
            else -> null
        }

        val resolvedModel = when {
            model != null -> model
            target == CloudProvider.OPENAI_COMPAT &&
                trimmed.startsWith("xai-", ignoreCase = true) -> "grok-3"
            target == CloudProvider.OPENAI_COMPAT -> "openai/gpt-4o-mini"
            else -> null
        }

        // Сначала всегда сохраняем — ключ можно использовать даже если smoke-test упал
        repository.saveKey(target, trimmed, resolvedBase, resolvedModel)
        refresh()

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isValidating = target,
                    message = "${target.displayName}: сохранён, проверяю…"
                )
            }
            val result = validator.validateWithReason(
                target,
                trimmed,
                repository.getBaseUrl(target),
                repository.getModel(target)
            )
            repository.markValidated(target, result.ok)
            _uiState.update {
                it.copy(
                    isValidating = null,
                    states = repository.getAllStates(),
                    message = if (result.ok) {
                        "${target.displayName}: работает ✓ (${result.reason})"
                    } else {
                        "${target.displayName}: сохранён, но проверка не прошла: ${result.reason}\n" +
                            "Ключ всё равно сохранён — попробуйте Live."
                    }
                )
            }
        }
    }

    fun removeKey(provider: CloudProvider) {
        repository.removeKey(provider)
        refresh()
    }
}
