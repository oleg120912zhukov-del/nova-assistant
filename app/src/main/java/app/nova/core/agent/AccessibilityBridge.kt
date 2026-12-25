package app.nova.core.agent

import android.content.Context
import android.content.Intent
import android.provider.Settings
import app.nova.service.NovaAccessibilityService

object AccessibilityBridge {

    fun isEnabled(): Boolean = NovaAccessibilityService.isEnabled()

    fun openAccessibilitySettings(context: Context) {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun clickText(text: String): Boolean {
        val svc = NovaAccessibilityService.get() ?: return false
        return svc.clickByText(text)
    }

    fun back(): Boolean = NovaAccessibilityService.get()?.globalBack() == true

    fun home(): Boolean = NovaAccessibilityService.get()?.globalHome() == true
}
