package app.nova.core.scenarios

import java.util.UUID

/**
 * Один шаг сценария.
 */
sealed class ScenarioStep {
    data class OpenApp(val packageName: String, val appName: String) : ScenarioStep()
    data class SetTimer(val minutes: Int, val label: String? = null) : ScenarioStep()
    data class SetBrightness(val percent: Int) : ScenarioStep()          // 0..100
    data class ToggleSetting(val setting: Setting, val enable: Boolean) : ScenarioStep()
    data class PlayMusic(val query: String? = null) : ScenarioStep()
    data class Speak(val text: String) : ScenarioStep()
    data class Wait(val seconds: Int) : ScenarioStep()
    data class Custom(val description: String) : ScenarioStep()

    enum class Setting {
        WIFI, BLUETOOTH, FLASHLIGHT, DO_NOT_DISTURB, AIRPLANE, MEDIA_VOLUME_MUTE
    }
}

/**
 * Сценарий: одна фраза → цепочка шагов.
 */
data class Scenario(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val triggerPhrases: List<String>,
    val steps: List<ScenarioStep>,
    val isBuiltIn: Boolean = false,
    val icon: String? = null,               // emoji или material icon name
    val description: String? = null
)

/**
 * Триггер рутины.
 */
sealed class RoutineTrigger {
    data class Phrase(val phrases: List<String>) : RoutineTrigger()
    data class Time(val hour: Int, val minute: Int, val daysOfWeek: List<Int> = emptyList()) : RoutineTrigger() // 1=Пн..7=Вс
    data class Event(val type: EventType) : RoutineTrigger()

    enum class EventType {
        HEADPHONES_CONNECTED,
        HEADPHONES_DISCONNECTED,
        CHARGING_STARTED,
        CHARGING_STOPPED,
        SCREEN_ON,
        SCREEN_OFF
    }
}

/**
 * Рутина: «когда X → сделай Y».
 */
data class Routine(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val trigger: RoutineTrigger,
    val scenarioId: String? = null,
    val steps: List<ScenarioStep> = emptyList(),
    val enabled: Boolean = true
)

/**
 * Результат выполнения сценария.
 */
data class ScenarioRunResult(
    val scenarioId: String,
    val success: Boolean,
    val completedSteps: Int,
    val totalSteps: Int,
    val errorMessage: String? = null,
    val stoppedByUser: Boolean = false
)