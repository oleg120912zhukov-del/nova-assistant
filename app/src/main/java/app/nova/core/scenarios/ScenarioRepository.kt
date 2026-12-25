package app.nova.core.scenarios

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.scenarioDataStore: DataStore<Preferences> by preferencesDataStore(name = "nova_scenarios")

/**
 * Хранилище пользовательских сценариев и рутин.
 * Встроенные сценарии всегда доступны через BuiltInScenarios.
 */
class ScenarioRepository(private val context: Context) {

    private val userScenariosKey = stringPreferencesKey("user_scenarios")
    private val routinesKey = stringPreferencesKey("routines")
    private val namedSessionsKey = stringPreferencesKey("named_sessions") // «Назови это сессия»

    // ─── Сценарии ────────────────────────────────────────────────

    val userScenariosFlow: Flow<List<Scenario>> = context.scenarioDataStore.data.map { prefs ->
        parseScenarios(prefs[userScenariosKey])
    }

    suspend fun getAllScenarios(): List<Scenario> {
        val user = userScenariosFlow.first()
        return BuiltInScenarios.all + user
    }

    suspend fun getScenario(id: String): Scenario? {
        return BuiltInScenarios.byId(id) ?: userScenariosFlow.first().find { it.id == id }
    }

    suspend fun saveUserScenario(scenario: Scenario) {
        context.scenarioDataStore.edit { prefs ->
            val list = parseScenarios(prefs[userScenariosKey]).toMutableList()
            val idx = list.indexOfFirst { it.id == scenario.id }
            if (idx >= 0) list[idx] = scenario else list.add(scenario)
            prefs[userScenariosKey] = serializeScenarios(list)
        }
    }

    suspend fun deleteUserScenario(id: String) {
        context.scenarioDataStore.edit { prefs ->
            val list = parseScenarios(prefs[userScenariosKey]).filter { it.id != id }
            prefs[userScenariosKey] = serializeScenarios(list)
        }
    }

    // ─── «Назови это сессия» ─────────────────────────────────────

    suspend fun nameSession(phrase: String, scenarioId: String) {
        context.scenarioDataStore.edit { prefs ->
            val map = parseNamedSessions(prefs[namedSessionsKey]).toMutableMap()
            map[BuiltInScenarios.normalize(phrase)] = scenarioId
            prefs[namedSessionsKey] = serializeNamedSessions(map)
        }
    }

    suspend fun findNamedSession(phrase: String): String? {
        val map = parseNamedSessions(
            context.scenarioDataStore.data.map { it[namedSessionsKey] }.first()
        )
        return map[BuiltInScenarios.normalize(phrase)]
    }

    // ─── Рутины ──────────────────────────────────────────────────

    val routinesFlow: Flow<List<Routine>> = context.scenarioDataStore.data.map { prefs ->
        parseRoutines(prefs[routinesKey])
    }

    suspend fun getRoutines(): List<Routine> = routinesFlow.first()

    suspend fun saveRoutine(routine: Routine) {
        context.scenarioDataStore.edit { prefs ->
            val list = parseRoutines(prefs[routinesKey]).toMutableList()
            val idx = list.indexOfFirst { it.id == routine.id }
            if (idx >= 0) list[idx] = routine else list.add(routine)
            prefs[routinesKey] = serializeRoutines(list)
        }
    }

    suspend fun deleteRoutine(id: String) {
        context.scenarioDataStore.edit { prefs ->
            val list = parseRoutines(prefs[routinesKey]).filter { it.id != id }
            prefs[routinesKey] = serializeRoutines(list)
        }
    }

    // ─── Serialization (простой JSON) ────────────────────────────

    private fun parseScenarios(json: String?): List<Scenario> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Scenario(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    triggerPhrases = o.getJSONArray("triggers").toStringList(),
                    steps = emptyList(), // шаги пользовательских сценариев пока упрощены
                    isBuiltIn = false,
                    description = o.optString("description")
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun serializeScenarios(list: List<Scenario>): String {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(JSONObject().apply {
                put("id", s.id)
                put("name", s.name)
                put("triggers", JSONArray(s.triggerPhrases))
                put("description", s.description ?: "")
            })
        }
        return arr.toString()
    }

    private fun parseNamedSessions(json: String?): Map<String, String> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val o = JSONObject(json)
            o.keys().asSequence().associateWith { o.getString(it) }
        } catch (e: Exception) {
            emptyMap()
        }
    }

    private fun serializeNamedSessions(map: Map<String, String>): String {
        return JSONObject(map as Map<*, *>).toString()
    }

    private fun parseRoutines(json: String?): List<Routine> {
        if (json.isNullOrBlank()) return emptyList()
        // Упрощённый парсинг — полная сериализация шагов будет позже
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Routine(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    trigger = RoutineTrigger.Phrase(o.getJSONArray("phrases").toStringList()),
                    scenarioId = o.optString("scenarioId").takeIf { it.isNotBlank() },
                    enabled = o.optBoolean("enabled", true)
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun serializeRoutines(list: List<Routine>): String {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(JSONObject().apply {
                put("id", r.id)
                put("name", r.name)
                val phrases = (r.trigger as? RoutineTrigger.Phrase)?.phrases ?: emptyList()
                put("phrases", JSONArray(phrases))
                put("scenarioId", r.scenarioId ?: "")
                put("enabled", r.enabled)
            })
        }
        return arr.toString()
    }

    private fun JSONArray.toStringList(): List<String> =
        (0 until length()).map { getString(it) }
}