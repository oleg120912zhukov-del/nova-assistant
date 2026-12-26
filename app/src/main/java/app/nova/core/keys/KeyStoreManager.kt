package app.nova.core.keys

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys

/**
 * Безопасное хранение API-ключей на устройстве.
 * Android Keystore + EncryptedSharedPreferences.
 */
class KeyStoreManager(context: Context) {

    private val masterKeyAlias: String = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)

    private val prefs: SharedPreferences = EncryptedSharedPreferences.create(
        PREFS_FILE_NAME,
        masterKeyAlias,
        context,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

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
        private const val PREFS_FILE_NAME = "nova_cloud_keys"
    }
}
