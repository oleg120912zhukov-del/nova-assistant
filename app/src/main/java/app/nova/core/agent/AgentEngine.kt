package app.nova.core.agent

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AgentEngine(
    private val context: Context
) {

    suspend fun handle(phrase: String): AgentResult = withContext(Dispatchers.Main) {
        SafetyGuard.checkPhrase(phrase)?.let { reason ->
            return@withContext AgentResult(
                success = false,
                intent = AgentIntent.Unknown(phrase),
                message = reason,
                blockedBySafety = true
            )
        }

        val intent = AgentParser.parse(phrase)

        SafetyGuard.checkIntent(intent)?.let { reason ->
            return@withContext AgentResult(
                success = false,
                intent = intent,
                message = reason,
                blockedBySafety = true
            )
        }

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
                is AgentIntent.ClickText -> clickText(intent.text)
                is AgentIntent.GlobalBack -> globalBack()
                is AgentIntent.GlobalHome -> globalHome()
                is AgentIntent.Unknown -> AgentResult(
                    success = false,
                    intent = intent,
                    message = "Не поняла команду. Примеры: «найди на ютубе …», «открой настройки wi-fi», «нажми Далее»"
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

    private fun clickText(text: String): AgentResult {
        if (!AccessibilityBridge.isEnabled()) {
            return AgentResult(
                success = false,
                intent = AgentIntent.ClickText(text),
                message = "Нужны спец. возможности. Включите сервис Nova в настройках доступности.",
                needsAccessibility = true
            )
        }
        val ok = AccessibilityBridge.clickText(text)
        return AgentResult(
            success = ok,
            intent = AgentIntent.ClickText(text),
            message = if (ok) "Нажала: $text" else "Не нашла на экране: «$text»"
        )
    }

    private fun globalBack(): AgentResult {
        if (!AccessibilityBridge.isEnabled()) {
            return AgentResult(
                success = false,
                intent = AgentIntent.GlobalBack,
                message = "Нужны спец. возможности для кнопки «Назад».",
                needsAccessibility = true
            )
        }
        val ok = AccessibilityBridge.back()
        return AgentResult(ok, AgentIntent.GlobalBack, if (ok) "Назад" else "Не удалось")
    }

    private fun globalHome(): AgentResult {
        if (!AccessibilityBridge.isEnabled()) {
            return AgentResult(
                success = false,
                intent = AgentIntent.GlobalHome,
                message = "Нужны спец. возможности для «Домой».",
                needsAccessibility = true
            )
        }
        val ok = AccessibilityBridge.home()
        return AgentResult(ok, AgentIntent.GlobalHome, if (ok) "На главный экран" else "Не удалось")
    }

    private fun openYouTube(query: String): AgentResult {
        val uri = Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode(query)}")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            setPackage("com.google.android.youtube")
        }
        if (intent.resolveActivity(context.packageManager) == null) {
            intent.setPackage(null)
        }
        context.startActivity(intent)
        return AgentResult(true, AgentIntent.OpenYouTube(query), "Ищу на YouTube: $query")
    }

    private fun openMaps(query: String): AgentResult {
        val uri = Uri.parse("geo:0,0?q=${Uri.encode(query)}")
        context.startActivity(
            Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        return AgentResult(true, AgentIntent.OpenMaps(query), "Открываю карту: $query")
    }

    private fun openSettings(section: SettingsSection?): AgentResult {
        val action = section?.action ?: SettingsSection.GENERAL.action
        context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return AgentResult(
            true,
            AgentIntent.OpenSettings(section),
            "Открываю ${section?.label ?: "Настройки"}"
        )
    }

    private fun openApp(appName: String, packageName: String?): AgentResult {
        val pm = context.packageManager
        if (!packageName.isNullOrBlank()) {
            pm.getLaunchIntentForPackage(packageName)?.let {
                it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(it)
                return AgentResult(true, AgentIntent.OpenApp(appName, packageName), "Открываю $appName")
            }
        }
        val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        val match = apps.firstOrNull { appInfo ->
            val label = pm.getApplicationLabel(appInfo).toString().lowercase()
            label.contains(appName.lowercase())
        }
        if (match != null) {
            pm.getLaunchIntentForPackage(match.packageName)?.let {
                it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(it)
                return AgentResult(
                    true,
                    AgentIntent.OpenApp(appName, match.packageName),
                    "Открываю ${pm.getApplicationLabel(match)}"
                )
            }
        }
        return AgentResult(false, AgentIntent.OpenApp(appName, packageName), "Не нашла «$appName»")
    }

    private fun searchWeb(query: String): AgentResult {
        val uri = Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}")
        context.startActivity(
            Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        return AgentResult(true, AgentIntent.SearchWeb(query), "Ищу в интернете: $query")
    }

    companion object {
        private const val TAG = "AgentEngine"
    }
}
