package app.nova.core.scenarios

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.provider.Settings
import android.util.Log
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Движок сценариев.
 * - Матчит фразу → сценарий
 * - Выполняет шаги последовательно
 * - Поддерживает остановку пользователем
 */
class ScenarioEngine(
    private val context: Context,
    private val repository: ScenarioRepository
) {

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private val _currentStep = MutableStateFlow<String?>(null)
    val currentStep: StateFlow<String?> = _currentStep.asStateFlow()

    @Volatile
    private var stopRequested = false

    /**
     * Пытается найти и запустить сценарий по фразе.
     * Возвращает null, если ничего не подошло.
     */
    suspend fun tryHandle(phrase: String): ScenarioRunResult? {
        // 1. Именованные сессии («Назови это сессия»)
        val namedId = repository.findNamedSession(phrase)
        if (namedId != null) {
            val scenario = repository.getScenario(namedId)
            if (scenario != null) return run(scenario)
        }

        // 2. Встроенные + пользовательские
        val all = repository.getAllScenarios()
        val normalized = BuiltInScenarios.normalize(phrase)

        val matched = all.firstOrNull { scenario ->
            scenario.triggerPhrases.any { trigger ->
                val t = BuiltInScenarios.normalize(trigger)
                normalized.contains(t) || t.contains(normalized)
            }
        } ?: return null

        return run(matched)
    }

    suspend fun run(scenario: Scenario): ScenarioRunResult {
        if (_isRunning.value) {
            return ScenarioRunResult(
                scenarioId = scenario.id,
                success = false,
                completedSteps = 0,
                totalSteps = scenario.steps.size,
                errorMessage = "Уже выполняется другой сценарий"
            )
        }

        _isRunning.value = true
        stopRequested = false
        var completed = 0

        try {
            for ((index, step) in scenario.steps.withIndex()) {
                if (stopRequested) {
                    return ScenarioRunResult(
                        scenarioId = scenario.id,
                        success = false,
                        completedSteps = completed,
                        totalSteps = scenario.steps.size,
                        stoppedByUser = true
                    )
                }

                _currentStep.value = describe(step)
                executeStep(step)
                completed = index + 1
            }

            return ScenarioRunResult(
                scenarioId = scenario.id,
                success = true,
                completedSteps = completed,
                totalSteps = scenario.steps.size
            )
        } catch (e: Exception) {
            Log.e(TAG, "Scenario failed", e)
            return ScenarioRunResult(
                scenarioId = scenario.id,
                success = false,
                completedSteps = completed,
                totalSteps = scenario.steps.size,
                errorMessage = e.message
            )
        } finally {
            _isRunning.value = false
            _currentStep.value = null
        }
    }

    fun stop() {
        stopRequested = true
    }

    private suspend fun executeStep(step: ScenarioStep) {
        when (step) {
            is ScenarioStep.Speak -> {
                // TODO: подключить TTS
                Log.d(TAG, "Speak: ${step.text}")
            }

            is ScenarioStep.Wait -> {
                delay(step.seconds * 1000L)
            }

            is ScenarioStep.SetBrightness -> {
                try {
                    Settings.System.putInt(
                        context.contentResolver,
                        Settings.System.SCREEN_BRIGHTNESS,
                        (step.percent * 255 / 100).coerceIn(1, 255)
                    )
                } catch (e: Exception) {
                    Log.w(TAG, "Brightness change requires WRITE_SETTINGS", e)
                }
            }

            is ScenarioStep.ToggleSetting -> {
                when (step.setting) {
                    ScenarioStep.Setting.MEDIA_VOLUME_MUTE -> {
                        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                        am.adjustStreamVolume(
                            AudioManager.STREAM_MUSIC,
                            if (step.enable) AudioManager.ADJUST_MUTE else AudioManager.ADJUST_UNMUTE,
                            0
                        )
                    }
                    ScenarioStep.Setting.FLASHLIGHT -> {
                        // TODO: CameraManager torch
                        Log.d(TAG, "Flashlight: ${step.enable}")
                    }
                    ScenarioStep.Setting.DO_NOT_DISTURB -> {
                        Log.d(TAG, "DND: ${step.enable}") // требует NotificationPolicyAccess
                    }
                    else -> Log.d(TAG, "Setting ${step.setting}: ${step.enable}")
                }
            }

            is ScenarioStep.SetTimer -> {
                // TODO: AlarmManager / системный таймер
                Log.d(TAG, "Timer: ${step.minutes} min (${step.label})")
            }

            is ScenarioStep.OpenApp -> {
                val launch = context.packageManager.getLaunchIntentForPackage(step.packageName)
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(launch)
                } else {
                    Log.w(TAG, "App not found: ${step.packageName}")
                }
            }

            is ScenarioStep.PlayMusic -> {
                Log.d(TAG, "Play music: ${step.query}")
            }

            is ScenarioStep.Custom -> {
                Log.d(TAG, "Custom step: ${step.description}")
            }
        }
    }

    private fun describe(step: ScenarioStep): String = when (step) {
        is ScenarioStep.Speak -> "Говорю…"
        is ScenarioStep.Wait -> "Жду ${step.seconds} с"
        is ScenarioStep.SetBrightness -> "Яркость ${step.percent}%"
        is ScenarioStep.ToggleSetting -> "${step.setting}: ${if (step.enable) "вкл" else "выкл"}"
        is ScenarioStep.SetTimer -> "Таймер ${step.minutes} мин"
        is ScenarioStep.OpenApp -> "Открываю ${step.appName}"
        is ScenarioStep.PlayMusic -> "Музыка"
        is ScenarioStep.Custom -> step.description
    }

    companion object {
        private const val TAG = "ScenarioEngine"
    }
}