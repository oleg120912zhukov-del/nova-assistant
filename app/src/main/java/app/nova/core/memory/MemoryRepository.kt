package app.nova.core.memory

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
import java.util.UUID

private val Context.memoryDataStore: DataStore<Preferences> by preferencesDataStore(name = "nova_memory")

data class MemoryFact(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val category: String = "general",   // name, preference, event, habit, other
    val createdAt: Long = System.currentTimeMillis(),
    val source: String = "user"         // user / observation / scenario
)

/**
 * Локальная память. Всё только на устройстве.
 * Лимит: 2000 записей, автоочистка старше 30 дней.
 */
class MemoryRepository(private val context: Context) {

    private val factsKey = stringPreferencesKey("facts")

    val factsFlow: Flow<List<MemoryFact>> = context.memoryDataStore.data.map { prefs ->
        parse(prefs[factsKey]).sortedByDescending { it.createdAt }
    }

    suspend fun getAll(): List<MemoryFact> = factsFlow.first()

    suspend fun add(text: String, category: String = "general", source: String = "user"): MemoryFact {
        val fact = MemoryFact(text = text.trim(), category = category, source = source)
        context.memoryDataStore.edit { prefs ->
            val list = parse(prefs[factsKey]).toMutableList()
            list.add(0, fact)
            // Лимит 2000
            val trimmed = list.take(2000)
            prefs[factsKey] = serialize(trimmed)
        }
        return fact
    }

    suspend fun delete(id: String) {
        context.memoryDataStore.edit { prefs ->
            val list = parse(prefs[factsKey]).filter { it.id != id }
            prefs[factsKey] = serialize(list)
        }
    }

    suspend fun clear() {
        context.memoryDataStore.edit { it[factsKey] = "[]" }
    }

    /** Удаляет факты старше 30 дней. */
    suspend fun pruneOld() {
        val cutoff = System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000
        context.memoryDataStore.edit { prefs ->
            val list = parse(prefs[factsKey]).filter { it.createdAt >= cutoff }
            prefs[factsKey] = serialize(list)
        }
    }

    private fun parse(json: String?): List<MemoryFact> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                MemoryFact(
                    id = o.getString("id"),
                    text = o.getString("text"),
                    category = o.optString("category", "general"),
                    createdAt = o.optLong("createdAt", 0L),
                    source = o.optString("source", "user")
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun serialize(list: List<MemoryFact>): String {
        val arr = JSONArray()
        list.forEach { f ->
            arr.put(JSONObject().apply {
                put("id", f.id)
                put("text", f.text)
                put("category", f.category)
                put("createdAt", f.createdAt)
                put("source", f.source)
            })
        }
        return arr.toString()
    }
}