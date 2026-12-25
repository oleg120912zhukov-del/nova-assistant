package app.nova.core.voiceid

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.voiceIdDataStore: DataStore<Preferences> by preferencesDataStore(name = "nova_voice_id")

class VoiceIdSettingsStore(private val context: Context) {

    private val onlyMyVoiceKey = booleanPreferencesKey("only_my_voice")
    private val sensitivityKey = stringPreferencesKey("sensitivity")
    private val hasProfileKey = booleanPreferencesKey("has_profile")
    private val profileIdKey = stringPreferencesKey("profile_id")
    private val samplesCountKey = stringPreferencesKey("samples_count")

    val settingsFlow: Flow<VoiceIdSettings> = context.voiceIdDataStore.data.map { prefs ->
        VoiceIdSettings(
            onlyMyVoice = prefs[onlyMyVoiceKey] ?: false,
            sensitivity = prefs[sensitivityKey]?.let {
                runCatching { VoiceSensitivity.valueOf(it) }.getOrDefault(VoiceSensitivity.MEDIUM)
            } ?: VoiceSensitivity.MEDIUM,
            hasProfile = prefs[hasProfileKey] ?: false
        )
    }

    suspend fun getSettings(): VoiceIdSettings = settingsFlow.first()

    suspend fun setOnlyMyVoice(enabled: Boolean) {
        context.voiceIdDataStore.edit { it[onlyMyVoiceKey] = enabled }
    }

    suspend fun setSensitivity(sensitivity: VoiceSensitivity) {
        context.voiceIdDataStore.edit { it[sensitivityKey] = sensitivity.name }
    }

    suspend fun markProfileCreated(profileId: String, samplesCount: Int) {
        context.voiceIdDataStore.edit {
            it[hasProfileKey] = true
            it[profileIdKey] = profileId
            it[samplesCountKey] = samplesCount.toString()
        }
    }

    suspend fun clearProfile() {
        context.voiceIdDataStore.edit {
            it[hasProfileKey] = false
            it.remove(profileIdKey)
            it.remove(samplesCountKey)
            it[onlyMyVoiceKey] = false
        }
    }
}