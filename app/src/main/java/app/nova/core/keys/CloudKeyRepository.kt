package app.nova.core.keys

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Статус ключа для UI.
 */
enum class KeyStatus {
    NONE,           // ключа нет
    SAVED,          // сохранён, но не проверен
    VALIDATED,      // проверен успешно
    INVALID         // проверка провалилась
}

data class ProviderKeyState(
    val provider: CloudProvider,
    val status: KeyStatus,
    val maskedKey: String? = null
)

/**
 * Репозиторий облачных ключей.
 * Единственная точка доступа к ключам для всего приложения.
 */
class CloudKeyRepository(
    private val keyStore: KeyStoreManager
) {

    fun getState(provider: CloudProvider): ProviderKeyState {
        val key = keyStore.getKey(provider)
        return when {
            key.isNullOrBlank() -> ProviderKeyState(provider, KeyStatus.NONE)
            keyStore.isValidated(provider) -> ProviderKeyState(
                provider = provider,
                status = KeyStatus.VALIDATED,
                maskedKey = mask(key)
            )
            else -> ProviderKeyState(
                provider = provider,
                status = KeyStatus.SAVED,
                maskedKey = mask(key)
            )
        }
    }

    fun getAllStates(): List<ProviderKeyState> =
        CloudProvider.entries.map { getState(it) }

    fun saveKey(provider: CloudProvider, rawKey: String) {
        keyStore.saveKey(provider, rawKey)
    }

    fun removeKey(provider: CloudProvider) {
        keyStore.removeKey(provider)
    }

    fun getRawKey(provider: CloudProvider): String? = keyStore.getKey(provider)

    fun hasAnyValidKey(): Boolean =
        CloudProvider.entries.any { keyStore.hasKey(it) && keyStore.isValidated(it) }

    fun hasAnyKey(): Boolean =
        CloudProvider.entries.any { keyStore.hasKey(it) }

    /**
     * Возвращает первый доступный провайдер по приоритету: Groq → Gemini → GigaChat
     */
    fun getPreferredProvider(): CloudProvider? {
        return listOf(CloudProvider.GROQ, CloudProvider.GEMINI, CloudProvider.GIGACHAT)
            .firstOrNull { keyStore.hasKey(it) }
    }

    fun markValidated(provider: CloudProvider, isValid: Boolean) {
        keyStore.setValidated(provider, isValid)
    }

    private fun mask(key: String): String {
        if (key.length <= 8) return "••••••••"
        return key.take(4) + "••••" + key.takeLast(4)
    }
}