package app.nova.ui.scenarios

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.nova.core.scenarios.BuiltInScenarios
import app.nova.core.scenarios.Scenario
import app.nova.core.scenarios.ScenarioEngine
import app.nova.core.scenarios.ScenarioRepository
import app.nova.core.scenarios.ScenarioRunResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ScenariosUiState(
    val scenarios: List<Scenario> = emptyList(),
    val isRunning: Boolean = false,
    val currentStep: String? = null,
    val lastResult: ScenarioRunResult? = null,
    val message: String? = null
)

class ScenariosViewModel(
    private val repository: ScenarioRepository,
    private val engine: ScenarioEngine
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScenariosUiState())
    val uiState: StateFlow<ScenariosUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.userScenariosFlow.collect { user ->
                _uiState.update {
                    it.copy(scenarios = BuiltInScenarios.all + user)
                }
            }
        }

        viewModelScope.launch {
            engine.isRunning.collect { running ->
                _uiState.update { it.copy(isRunning = running) }
            }
        }

        viewModelScope.launch {
            engine.currentStep.collect { step ->
                _uiState.update { it.copy(currentStep = step) }
            }
        }

        // Первичная загрузка
        viewModelScope.launch {
            val all = repository.getAllScenarios()
            _uiState.update { it.copy(scenarios = all) }
        }
    }

    fun runScenario(scenario: Scenario) {
        viewModelScope.launch {
            val result = engine.run(scenario)
            _uiState.update {
                it.copy(
                    lastResult = result,
                    message = when {
                        result.stoppedByUser -> "Остановлено"
                        result.success -> "«${scenario.name}» выполнен"
                        else -> result.errorMessage ?: "Ошибка"
                    }
                )
            }
        }
    }

    fun stop() {
        engine.stop()
    }

    fun tryPhrase(phrase: String) {
        viewModelScope.launch {
            val result = engine.tryHandle(phrase)
            if (result == null) {
                _uiState.update { it.copy(message = "Сценарий не найден для: «$phrase»") }
            } else {
                val name = repository.getScenario(result.scenarioId)?.name ?: result.scenarioId
                _uiState.update {
                    it.copy(
                        lastResult = result,
                        message = if (result.success) "«$name» выполнен" else (result.errorMessage ?: "Ошибка")
                    )
                }
            }
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }
}