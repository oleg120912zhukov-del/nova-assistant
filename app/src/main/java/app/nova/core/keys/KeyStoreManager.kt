package app.nova.core.keys

import android.content.Context
import android.content.SharedPreferences

/**
 * Простое надёжное хранение ключей (как в большинстве JARVIS-клиентов).
 * Без EncryptedSharedPreferences — меньше сбоев на реальных устройствах.
 */
class KeyStoreManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun saveKey(provider: CloudProvider, key: String) {
        val cleaned = key.trim()
        if (cleaned.isEmpty()) {
            removeKey(provider)
            return
        }
        prefs.edit()
            .putString(keyFor(provider), cleaned)
            .putBoolean(validatedKeyFor(provider), true) // сохранили = можно пробовать
            .apply()
    }

    fun getKey(provider: CloudProvider): String? =
        prefs.getString(keyFor(provider), null)?.takeIf { it.isNotBlank() }

    fun hasKey(provider: CloudProvider): Boolean = !getKey(provider).isNullOrBlank()

    fun removeKey(provider: CloudProvider) {
        prefs.edit()
            .remove(keyFor(provider))
            .remove(validatedKeyFor(provider))
            .remove(baseUrlFor(provider))
            .remove(modelFor(provider))
            .apply()
    }

    fun setValidated(provider: CloudProvider, validated: Boolean) {
        prefs.edit().putBoolean(validatedKeyFor(provider), validated).apply()
    }

    fun isValidated(provider: CloudProvider): Boolean =
        prefs.getBoolean(validatedKeyFor(provider), false)

    fun setBaseUrl(provider: CloudProvider, url: String?) {
        val v = url?.trim()?.trimEnd('/')
        prefs.edit().apply {
            if (v.isNullOrBlank()) remove(baseUrlFor(provider))
            else putString(baseUrlFor(provider), v)
        }.apply()
    }

    fun getBaseUrl(provider: CloudProvider): String? =
        prefs.getString(baseUrlFor(provider), null)?.takeIf { it.isNotBlank() }
            ?: provider.defaultBaseUrl

    fun setModel(provider: CloudProvider, model: String?) {
        val v = model?.trim()
        prefs.edit().apply {
            if (v.isNullOrBlank()) remove(modelFor(provider))
            else putString(modelFor(provider), v)
        }.apply()
    }

    fun getModel(provider: CloudProvider): String? =
        prefs.getString(modelFor(provider), null)?.takeIf { it.isNotBlank() }
            ?: provider.defaultModel

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    private fun keyFor(p: CloudProvider) = "key_${p.name.lowercase()}"
    private fun validatedKeyFor(p: CloudProvider) = "validated_${p.name.lowercase()}"
    private fun baseUrlFor(p: CloudProvider) = "base_${p.name.lowercase()}"
    private fun modelFor(p: CloudProvider) = "model_${p.name.lowercase()}"

    companion object {
        private const val PREFS = "nova_keys_v2"
    }
}
