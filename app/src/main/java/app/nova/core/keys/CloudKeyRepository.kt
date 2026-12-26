package app.nova.core.keys

enum class KeyStatus {
    NONE,
    SAVED,
    VALIDATED,
    INVALID
}

data class ProviderKeyState(
    val provider: CloudProvider,
    val status: KeyStatus,
    val maskedKey: String? = null,
    val baseUrl: String? = null,
    val model: String? = null
)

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
                maskedKey = mask(key),
                baseUrl = keyStore.getBaseUrl(provider),
                model = keyStore.getModel(provider)
            )
            else -> ProviderKeyState(
                provider = provider,
                status = KeyStatus.SAVED,
                maskedKey = mask(key),
                baseUrl = keyStore.getBaseUrl(provider),
                model = keyStore.getModel(provider)
            )
        }
    }

    fun getAllStates(): List<ProviderKeyState> =
        CloudProvider.entries.map { getState(it) }

    fun saveKey(
        provider: CloudProvider,
        rawKey: String,
        baseUrl: String? = null,
        model: String? = null
    ) {
        keyStore.saveKey(provider, rawKey)
        if (baseUrl != null) keyStore.setBaseUrl(provider, baseUrl)
        if (model != null) keyStore.setModel(provider, model)
    }

    fun removeKey(provider: CloudProvider) {
        keyStore.removeKey(provider)
    }

    fun getRawKey(provider: CloudProvider): String? = keyStore.getKey(provider)

    fun getBaseUrl(provider: CloudProvider): String? = keyStore.getBaseUrl(provider)

    fun getModel(provider: CloudProvider): String? = keyStore.getModel(provider)

    fun hasAnyKey(): Boolean =
        CloudProvider.entries.any { keyStore.hasKey(it) }

    fun getPreferredProvider(): CloudProvider? =
        CloudProvider.chatOrder.firstOrNull { keyStore.hasKey(it) }

    fun markValidated(provider: CloudProvider, isValid: Boolean) {
        keyStore.setValidated(provider, isValid)
    }

    private fun mask(key: String): String {
        if (key.length <= 8) return "••••••••"
        return key.take(4) + "••••" + key.takeLast(4)
    }
}
