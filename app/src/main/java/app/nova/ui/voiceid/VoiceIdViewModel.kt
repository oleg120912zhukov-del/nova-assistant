package app.nova.ui.voiceid

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.nova.core.voiceid.VoiceIdEngine
import app.nova.core.voiceid.VoiceIdSettings
import app.nova.core.voiceid.VoiceIdSettingsStore
import app.nova.core.voiceid.VoiceSensitivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VoiceIdUiState(
    val settings: VoiceIdSettings = VoiceIdSettings(),
    val calibration: VoiceIdEngine.CalibrationState = VoiceIdEngine.CalibrationState.Idle,
    val modelReady: Boolean = false,
    val message: String? = null
)

class VoiceIdViewModel(
    private val engine: VoiceIdEngine,
    private val settingsStore: VoiceIdSettingsStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(VoiceIdUiState())
    val uiState: StateFlow<VoiceIdUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            settingsStore.settingsFlow.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
            }
        }
        viewModelScope.launch {
            engine.calibrationState.collect { state ->
                _uiState.update { it.copy(calibration = state) }
            }
        }
        viewModelScope.launch {
            val ready = engine.isModelReady()
            _uiState.update { it.copy(modelReady = ready) }
        }
    }

    fun setOnlyMyVoice(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled && !_uiState.value.settings.hasProfile) {
                _uiState.update {
                    it.copy(message = "Сначала запишите свой голос")
                }
                return@launch
            }
            settingsStore.setOnlyMyVoice(enabled)
        }
    }

    fun setSensitivity(sensitivity: VoiceSensitivity) {
        viewModelScope.launch {
            settingsStore.setSensitivity(sensitivity)
        }
    }

    fun startCalibration() {
        viewModelScope.launch {
            engine.startCalibration()
        }
    }

    fun cancelCalibration() {
        engine.cancelCalibration()
    }

    fun deleteProfile() {
        viewModelScope.launch {
            engine.deleteProfile()
            _uiState.update { it.copy(message = "Профиль голоса удалён") }
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }

    fun refreshModelStatus() {
        viewModelScope.launch {
            val ready = engine.isModelReady()
            _uiState.update { it.copy(modelReady = ready) }
        }
    }
}