package app.nova.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Build
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.util.concurrent.atomic.AtomicReference

/**
 * Спец. возможности для глубокого «Сделай сам».
 * Не вводит пароли — только поиск узлов и жесты.
 */
class NovaAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance.set(this)
        Log.i(TAG, "Accessibility connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Пока только держим сервис живым; логика по запросу агента
    }

    override fun onInterrupt() {
        Log.w(TAG, "Accessibility interrupted")
    }

    override fun onDestroy() {
        instance.compareAndSet(this, null)
        super.onDestroy()
    }

    fun findNodesByText(text: String): List<AccessibilityNodeInfo> {
        val root = rootInActiveWindow ?: return emptyList()
        val result = mutableListOf<AccessibilityNodeInfo>()
        collectByText(root, text.lowercase(), result)
        return result
    }

    fun clickByText(text: String): Boolean {
        val nodes = findNodesByText(text)
        for (node in nodes) {
            if (node.isClickable) {
                if (node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
            }
            var p = node.parent
            var depth = 0
            while (p != null && depth < 5) {
                if (p.isClickable && p.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    return true
                }
                p = p.parent
                depth++
            }
        }
        return false
    }

    fun globalBack(): Boolean =
        performGlobalAction(GLOBAL_ACTION_BACK)

    fun globalHome(): Boolean =
        performGlobalAction(GLOBAL_ACTION_HOME)

    fun globalRecents(): Boolean =
        performGlobalAction(GLOBAL_ACTION_RECENTS)

    /** Простой тап по координатам (если известны bounds). */
    fun tap(x: Float, y: Float): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return false
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0, 50)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return dispatchGesture(gesture, null, null)
    }

    private fun collectByText(
        node: AccessibilityNodeInfo,
        needle: String,
        out: MutableList<AccessibilityNodeInfo>
    ) {
        val t = node.text?.toString()?.lowercase().orEmpty()
        val d = node.contentDescription?.toString()?.lowercase().orEmpty()
        if (t.contains(needle) || d.contains(needle)) {
            out.add(node)
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            collectByText(child, needle, out)
        }
    }

    companion object {
        private const val TAG = "NovaA11y"
        private val instance = AtomicReference<NovaAccessibilityService?>(null)

        fun get(): NovaAccessibilityService? = instance.get()

        fun isEnabled(): Boolean = instance.get() != null
    }
}
