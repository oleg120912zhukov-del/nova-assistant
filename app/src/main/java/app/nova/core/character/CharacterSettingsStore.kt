package app.nova.core.character

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.characterDataStore: DataStore<Preferences> by preferencesDataStore(name = "nova_character")

class CharacterSettingsStore(private val context: Context) {

    private val nameKey = stringPreferencesKey("name")
    private val personalityKey = stringPreferencesKey("personality")
    private val styleKey = stringPreferencesKey("answer_style")
    private val thresholdKey = floatPreferencesKey("confidence_threshold")

    val settingsFlow: Flow<CharacterSettings> = context.characterDataStore.data.map { prefs ->
        CharacterSettings(
            name = prefs[nameKey] ?: "Нова",
            personality = prefs[personalityKey]?.let {
                runCatching { Personality.valueOf(it) }.getOrDefault(Personality.NOVA)
            } ?: Personality.NOVA,
            answerStyle = prefs[styleKey]?.let {
                runCatching { AnswerStyle.valueOf(it) }.getOrDefault(AnswerStyle.BALANCED)
            } ?: AnswerStyle.BALANCED,
            confidenceThreshold = prefs[thresholdKey] ?: 0.60f
        )
    }

    suspend fun get(): CharacterSettings = settingsFlow.first()

    suspend fun setName(name: String) {
        context.characterDataStore.edit { it[nameKey] = name.trim().ifBlank { "Нова" } }
    }

    suspend fun setPersonality(personality: Personality) {
        context.characterDataStore.edit { it[personalityKey] = personality.name }
    }

    suspend fun setAnswerStyle(style: AnswerStyle) {
        context.characterDataStore.edit { it[styleKey] = style.name }
    }

    suspend fun setConfidenceThreshold(value: Float) {
        context.characterDataStore.edit {
            it[thresholdKey] = value.coerceIn(0f, 1f)
        }
    }
}