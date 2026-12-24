package app.nova.core.router

import app.nova.core.keys.CloudKeyRepository
import app.nova.core.keys.CloudProvider

enum class RouteMode {
    HYBRID,
    LOCAL,
    CLOUD
}

enum class Target {
    LOCAL,
    CLOUD
}

data class RoutingDecision(
    val target: Target,
    val provider: CloudProvider? = null,
    val localModelId: String? = null,
    val reason: String
)

/**
 * Решает, куда отправить запрос пользователя.
 * Приоритет облачных провайдеров: Groq → Gemini → GigaChat.
 */
class ModelRouter(
    private val keyRepository: CloudKeyRepository,
    private val isNetworkAvailable: () -> Boolean,
    private val isLocalModelReady: () -> Boolean,
    private val preferCloud: () -> Boolean = { false }
) {

    var mode: RouteMode = RouteMode.HYBRID

    fun route(): RoutingDecision {
        return when (mode) {
            RouteMode.LOCAL -> routeLocal()
            RouteMode.CLOUD -> routeCloud()
            RouteMode.HYBRID -> routeHybrid()
        }
    }

    private fun routeLocal(): RoutingDecision {
        return if (isLocalModelReady()) {
            RoutingDecision(
                target = Target.LOCAL,
                localModelId = "active_dialogue",
                reason = "Режим «Локально» + модель готова"
            )
        } else {
            RoutingDecision(
                target = Target.LOCAL,
                reason = "Локальная модель не скачана. Скачайте её в разделе «ИИ и модели»"
            )
        }
    }

    private fun routeCloud(): RoutingDecision {
        val provider = keyRepository.getPreferredProvider()
        return if (provider != null && isNetworkAvailable()) {
            RoutingDecision(
                target = Target.CLOUD,
                provider = provider,
                reason = "Режим «Облако» → ${provider.displayName}"
            )
        } else if (provider == null) {
            RoutingDecision(
                target = Target.CLOUD,
                reason = "Нет сохранённых ключей. Добавьте Groq, Gemini или GigaChat"
            )
        } else {
            RoutingDecision(
                target = Target.CLOUD,
                reason = "Нет сети"
            )
        }
    }

    private fun routeHybrid(): RoutingDecision {
        val hasNetwork = isNetworkAvailable()
        val hasKey = keyRepository.hasAnyKey()
        val localReady = isLocalModelReady()
        val prefer = preferCloud()

        // 1. Предпочитать облако + есть ключ + сеть
        if (prefer && hasKey && hasNetwork) {
            val provider = keyRepository.getPreferredProvider()!!
            return RoutingDecision(
                target = Target.CLOUD,
                provider = provider,
                reason = "Гибрид + «Предпочитать облако» → ${provider.displayName}"
            )
        }

        // 2. Локальная модель готова
        if (localReady) {
            return RoutingDecision(
                target = Target.LOCAL,
                localModelId = "active_dialogue",
                reason = "Гибрид → локальная модель"
            )
        }

        // 3. Облако как fallback
        if (hasKey && hasNetwork) {
            val provider = keyRepository.getPreferredProvider()!!
            return RoutingDecision(
                target = Target.CLOUD,
                provider = provider,
                reason = "Гибрид → облако (${provider.displayName}), локальной модели нет"
            )
        }

        // 4. Ничего нет
        return RoutingDecision(
            target = Target.LOCAL,
            reason = "Нет ни локальной модели, ни рабочего облачного ключа"
        )
    }
}