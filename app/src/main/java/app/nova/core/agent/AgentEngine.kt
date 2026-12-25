package app.nova.core.agent

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Агентный движок «Сделай сам».
 * Выполняет только безопасные Intent-действия.
 * AccessibilityService (клики внутри приложений) — в следующих итерациях.
 */
class AgentEngine(
    private val context: Context
) {

    suspend fun handle(phrase: String): AgentResult = withContext(Dispatchers.Main) {
        // 1. Безопасность по сырой фразе
        SafetyGuard.checkPhrase(phrase)?.let { reason ->
            return@withContext AgentResult(
                success = false,
                intent = AgentIntent.Unknown(phrase),
                message = reason,
                blockedBySafety = true
            )
        }

        // 2. Парсинг
        val intent = AgentParser.parse(phrase)

        // 3. Безопасность по intent
        SafetyGuard.checkIntent(intent)?.let { reason ->
            return@withContext AgentResult(
                success = false,
                intent = intent,
                message = reason,
                blockedBySafety = true
            )
        }

        // 4. Выполнение
        execute(intent)
    }

    private fun execute(intent: AgentIntent): AgentResult {
        return try {
            when (intent) {
                is AgentIntent.OpenYouTube -> openYouTube(intent.query)
                is AgentIntent.OpenMaps -> openMaps(intent.query)
                is AgentIntent.OpenSettings -> openSettings(intent.section)
                is AgentIntent.OpenApp -> openApp(intent.appName, intent.packageName)
                is AgentIntent.SearchWeb -> searchWeb(intent.query)
                is AgentIntent.Unknown -> AgentResult(
                    success = false,
                    intent = intent,
                    message = "Не поняла, что именно сделать. Попробуйте: «сделай сам найди на ютубе …» или «открой настройки wi-fi»"
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Agent failed", e)
            AgentResult(
                success = false,
                intent = intent,
                message = "Не удалось выполнить: ${e.message}"
            )
        }
    }

    private fun openYouTube(query: String): AgentResult {
        val uri = Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode(query)}")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            // Предпочитаем приложение YouTube, если установлено
            setPackage("com.google.android.youtube")
        }

        if (intent.resolveActivity(context.packageManager) == null) {
            // Fallback на браузер
            intent.setPackage(null)
        }

        context.startActivity(intent)
        return AgentResult(
            success = true,
            intent = AgentIntent.OpenYouTube(query),
            message = "Ищу на YouTube: $query"
        )
    }

    private fun openMaps(query: String): AgentResult {
        val uri = Uri.parse("geo:0,0?q=${Uri.encode(query)}")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return AgentResult(
            success = true,
            intent = AgentIntent.OpenMaps(query),
            message = "Открываю карту: $query"
        )
    }

    private fun openSettings(section: SettingsSection?): AgentResult {
        val action = section?.action ?: SettingsSection.GENERAL.action
        val intent = Intent(action).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        val label = section?.label ?: "Настройки"
        return AgentResult(
            success = true,
            intent = AgentIntent.OpenSettings(section),
            message = "Открываю $label"
        )
    }

    private fun openApp(appName: String, packageName: String?): AgentResult {
        val pm = context.packageManager

        // Если указан package — пробуем сразу
        if (!packageName.isNullOrBlank()) {
            val launch = pm.getLaunchIntentForPackage(packageName)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launch)
                return AgentResult(true, AgentIntent.OpenApp(appName, packageName), "Открываю $appName")
            }
        }

        // Поиск по названию
        val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        val match = apps.firstOrNull { appInfo ->
            val label = pm.getApplicationLabel(appInfo).toString().lowercase()
            label.contains(appName.lowercase()) || appName.lowercase().contains(label)
        }

        if (match != null) {
            val launch = pm.getLaunchIntentForPackage(match.packageName)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launch)
                return AgentResult(
                    true,
                    AgentIntent.OpenApp(appName, match.packageName),
                    "Открываю ${pm.getApplicationLabel(match)}"
                )
            }
        }

        return AgentResult(
            success = false,
            intent = AgentIntent.OpenApp(appName, packageName),
            message = "Не нашла приложение «$appName»"
        )
    }

    private fun searchWeb(query: String): AgentResult {
        val uri = Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return AgentResult(
            success = true,
            intent = AgentIntent.SearchWeb(query),
            message = "Ищу в интернете: $query"
        )
    }

    companion object {
        private const val TAG = "AgentEngine"
    }
}