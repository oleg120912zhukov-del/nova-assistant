package app.nova.core.assets

import android.content.Context
import android.util.Log
import org.json.JSONObject

/**
 * Читает bundled catalog.json. Remote-merge — позже.
 */
object CatalogLoader {

    fun loadFromAssets(context: Context): List<AssetManifest> {
        return try {
            val json = context.assets.open("catalog.json").bufferedReader().use { it.readText() }
            parse(json)
        } catch (e: Exception) {
            Log.w(TAG, "catalog.json missing or invalid, use hardcoded", e)
            emptyList()
        }
    }

    fun parse(json: String): List<AssetManifest> {
        val root = JSONObject(json)
        val base = root.optString("baseUrl", "https://example.com/nova-assets").trimEnd('/')
        val arr = root.getJSONArray("assets")
        val list = mutableListOf<AssetManifest>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val type = runCatching {
                AssetType.valueOf(o.getString("type"))
            }.getOrNull() ?: continue
            val path = o.optString("path", "")
            val url = o.optString("url").ifBlank {
                if (path.isNotBlank()) "$base/$path" else "https://example.com/placeholder"
            }
            list += AssetManifest(
                id = o.getString("id"),
                type = type,
                name = o.getString("name"),
                description = o.optString("description", ""),
                sizeBytes = o.optLong("sizeBytes", 0L),
                url = url,
                checksumSha256 = o.optString("checksumSha256", "placeholder"),
                version = o.optString("version", "1.0.0"),
                recommended = o.optBoolean("recommended", false)
            )
        }
        return list
    }

    companion object {
        private const val TAG = "CatalogLoader"
    }
}
