package app.nova.core.keys

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Безопасное хранение API-ключей на устройстве.
 * Использует Android Keystore + EncryptedSharedPreferences.
 * Ключи никогда не покидают устройство в открытом виде.
 */
class KeyStoreManager(context: Context) {

    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val prefs: SharedPreferences = EncryptedSharedPreferences.create(
        context,
        PREFS_FILE_NAME,
        masterKey,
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
            .putBoolean(validatedKeyFor(provider), false) // сбрасываем валидацию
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