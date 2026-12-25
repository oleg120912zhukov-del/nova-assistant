package app.nova.core.assets

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.assetDataStore: DataStore<Preferences> by preferencesDataStore(name = "nova_assets")

/**
 * Локальное состояние ассета (что реально лежит на диске).
 */
data class LocalAssetInfo(
    val id: String,
    val state: AssetState,
    val progress: Int = 0,          // 0..100 при DOWNLOADING
    val localPath: String? = null,
    val version: String? = null,
    val errorMessage: String? = null
)

/**
 * Хранилище состояний ассетов (DataStore).
 */
class AssetStateStore(private val context: Context) {

    private val key = stringPreferencesKey("assets_state_json")

    val statesFlow: Flow<Map<String, LocalAssetInfo>> = context.assetDataStore.data.map { prefs ->
        parse(prefs[key])
    }

    suspend fun getAll(): Map<String, LocalAssetInfo> {
        return statesFlow.first()
    }

    suspend fun get(id: String): LocalAssetInfo? = getAll()[id]

    suspend fun update(info: LocalAssetInfo) {
        context.assetDataStore.edit { prefs ->
            val current = parse(prefs[key]).toMutableMap()
            current[info.id] = info
            prefs[key] = serialize(current)
        }
    }

    suspend fun remove(id: String) {
        context.assetDataStore.edit { prefs ->
            val current = parse(prefs[key]).toMutableMap()
            current.remove(id)
            prefs[key] = serialize(current)
        }
    }

    suspend fun setActive(type: AssetType, assetId: String) {
        val activeKey = stringPreferencesKey("active_${type.name.lowercase()}")
        context.assetDataStore.edit { it[activeKey] = assetId }
    }

    suspend fun getActive(type: AssetType): String? {
        val activeKey = stringPreferencesKey("active_${type.name.lowercase()}")
        return context.assetDataStore.data.map { it[activeKey] }.first()
    }

    private fun parse(json: String?): Map<String, LocalAssetInfo> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val obj = JSONObject(json)
            obj.keys().asSequence().associateWith { id ->
                val item = obj.getJSONObject(id)
                LocalAssetInfo(
                    id = id,
                    state = AssetState.valueOf(item.optString("state", "NOT_DOWNLOADED")),
                    progress = item.optInt("progress", 0),
                    localPath = item.optString("localPath").takeIf { it.isNotBlank() },
                    version = item.optString("version").takeIf { it.isNotBlank() },
                    errorMessage = item.optString("error").takeIf { it.isNotBlank() }
                )
            }
        } catch (e: Exception) {
            emptyMap()
        }
    }

    private fun serialize(map: Map<String, LocalAssetInfo>): String {
        val obj = JSONObject()
        map.forEach { (id, info) ->
            obj.put(id, JSONObject().apply {
                put("state", info.state.name)
                put("progress", info.progress)
                put("localPath", info.localPath ?: "")
                put("version", info.version ?: "")
                put("error", info.errorMessage ?: "")
            })
        }
        return obj.toString()
    }
}