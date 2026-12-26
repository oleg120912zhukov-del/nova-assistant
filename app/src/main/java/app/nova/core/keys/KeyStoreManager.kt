package app.nova.core.keys

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys

/**
 * Хранение API-ключей. Сначала EncryptedSharedPreferences, при сбое — обычные prefs.
 */
class KeyStoreManager(context: Context) {

    private val prefs: SharedPreferences = createPrefs(context)

    fun saveKey(provider: CloudProvider, key: String) {
        val cleaned = key.trim()
        if (cleaned.isEmpty()) {
            removeKey(provider)
            return
        }
        prefs.edit()
            .putString(keyFor(provider), cleaned)
            .putBoolean(validatedKeyFor(provider), false)
            .apply()
    }

    fun getKey(provider: CloudProvider): String? {
        return prefs.getString(keyFor(provider), null)?.takeIf { it.isNotBlank() }
    }

    fun hasKey(provider: CloudProvider): Boolean = !getKey(provider).isNullOrBlank()

    fun removeKey(provider: CloudProvider) {
        prefs.edit()
            .remove(keyFor(provider))
            .remove(validatedKeyFor(provider))
            .apply()
    }

    fun setValidated(provider: CloudProvider, validated: Boolean) {
        prefs.edit()
            .putBoolean(validatedKeyFor(provider), validated)
            .apply()
    }

    fun isValidated(provider: CloudProvider): Boolean {
        return prefs.getBoolean(validatedKeyFor(provider), false)
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    private fun keyFor(provider: CloudProvider) = "key_${provider.name.lowercase()}"
    private fun validatedKeyFor(provider: CloudProvider) = "validated_${provider.name.lowercase()}"

    companion object {
        private const val TAG = "KeyStoreManager"
        private const val PREFS_FILE_NAME = "nova_cloud_keys"
        private const val PREFS_FALLBACK = "nova_cloud_keys_plain"

        private fun createPrefs(context: Context): SharedPreferences {
            return try {
                val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)
                EncryptedSharedPreferences.create(
                    PREFS_FILE_NAME,
                    masterKeyAlias,
                    context,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
                )
            } catch (e: Exception) {
                Log.e(TAG, "EncryptedSharedPreferences failed, using plain prefs", e)
                context.getSharedPreferences(PREFS_FALLBACK, Context.MODE_PRIVATE)
            }
        }
    }
}
