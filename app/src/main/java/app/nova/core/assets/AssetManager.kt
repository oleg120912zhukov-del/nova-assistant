package app.nova.core.assets

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Менеджер ассетов.
 *
 * - placeholder / example.com → симуляция (UI без хостинга ГБ-моделей)
 * - реальный URL → OkHttp + optional SHA-256
 */
class AssetManager(
    private val context: Context,
    private val stateStore: AssetStateStore,
    private val client: OkHttpClient = defaultClient()
) {

    private val _assets = MutableStateFlow<List<AssetUiModel>>(emptyList())
    val assets: StateFlow<List<AssetUiModel>> = _assets.asStateFlow()

    private val cancelFlags = ConcurrentHashMap<String, AtomicBoolean>()

    private val assetsDir: File
        get() = File(context.filesDir, "assets").also { it.mkdirs() }

    suspend fun refresh() {
        val local = stateStore.getAll()
        _assets.value = AssetCatalog.all.map { manifest ->
            val info = local[manifest.id]
            AssetUiModel(
                manifest = manifest,
                state = info?.state ?: AssetState.NOT_DOWNLOADED,
                progress = info?.progress ?: 0,
                isActive = stateStore.getActive(manifest.type) == manifest.id,
                errorMessage = info?.errorMessage
            )
        }
    }

    suspend fun download(assetId: String) {
        val manifest = AssetCatalog.byId(assetId) ?: return
        val flag = AtomicBoolean(false)
        cancelFlags[assetId] = flag

        stateStore.update(
            LocalAssetInfo(id = assetId, state = AssetState.DOWNLOADING, progress = 0)
        )
        refresh()

        try {
            if (shouldSimulate(manifest)) {
                simulateDownload(manifest, flag)
            } else {
                realHttpDownload(manifest, flag)
            }
        } catch (e: Exception) {
            if (flag.get()) {
                stateStore.update(
                    LocalAssetInfo(
                        id = assetId,
                        state = AssetState.NOT_DOWNLOADED,
                        progress = 0,
                        errorMessage = "Отменено"
                    )
                )
            } else {
                Log.e(TAG, "download failed: $assetId", e)
                stateStore.update(
                    LocalAssetInfo(
                        id = assetId,
                        state = AssetState.ERROR,
                        errorMessage = e.message ?: "Ошибка скачивания"
                    )
                )
            }
            refresh()
        } finally {
            cancelFlags.remove(assetId)
        }
    }

    fun cancel(assetId: String) {
        cancelFlags[assetId]?.set(true)
    }

    private fun shouldSimulate(manifest: AssetManifest): Boolean {
        val url = manifest.url.lowercase()
        return manifest.checksumSha256 == "placeholder" ||
                url.contains("example.com") ||
                url.contains("placeholder")
    }

    private fun checkCancel(flag: AtomicBoolean) {
        if (flag.get()) throw CancelledException()
    }

    private suspend fun simulateDownload(manifest: AssetManifest, flag: AtomicBoolean) {
        val targetDir = File(assetsDir, "${manifest.type.folder}/${manifest.id}").also { it.mkdirs() }
        for (p in 0..100 step 5) {
            checkCancel(flag)
            stateStore.update(
                LocalAssetInfo(
                    id = manifest.id,
                    state = AssetState.DOWNLOADING,
                    progress = p
                )
            )
            refresh()
            delay(80)
        }

        File(targetDir, ".ready").writeText("ok")
        File(targetDir, "meta.json").writeText(
            JSONObject()
                .put("id", manifest.id)
                .put("version", manifest.version)
                .put("simulated", true)
                .put("ts", System.currentTimeMillis())
                .toString()
        )

        stateStore.update(
            LocalAssetInfo(
                id = manifest.id,
                state = AssetState.READY,
                progress = 100,
                localPath = targetDir.absolutePath,
                version = manifest.version
            )
        )
        if (stateStore.getActive(manifest.type).isNullOrBlank()) {
            stateStore.setActive(manifest.type, manifest.id)
        }
        refresh()
        Log.i(TAG, "Simulated ready: ${manifest.id}")
    }

    private suspend fun realHttpDownload(
        manifest: AssetManifest,
        flag: AtomicBoolean
    ) = withContext(Dispatchers.IO) {
        val targetDir = File(assetsDir, "${manifest.type.folder}/${manifest.id}").also { it.mkdirs() }
        val targetFile = File(targetDir, "payload.bin")
        val tmpFile = File(targetDir, "payload.part")

        val request = Request.Builder().url(manifest.url).build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code}")
            }
            val body = response.body ?: throw IllegalStateException("Empty body")
            val total = body.contentLength().takeIf { it > 0 } ?: manifest.sizeBytes
            var downloaded = 0L

            body.byteStream().use { input ->
                tmpFile.outputStream().use { output ->
                    val buffer = ByteArray(8192)
                    var read: Int
                    var lastProgress = -1
                    while (input.read(buffer).also { read = it } != -1) {
                        checkCancel(flag)
                        output.write(buffer, 0, read)
                        downloaded += read
                        val progress = if (total > 0) {
                            ((downloaded * 100) / total).toInt().coerceIn(0, 100)
                        } else 0
                        if (progress != lastProgress && (progress % 2 == 0 || progress == 100)) {
                            lastProgress = progress
                            stateStore.update(
                                LocalAssetInfo(
                                    id = manifest.id,
                                    state = AssetState.DOWNLOADING,
                                    progress = progress
                                )
                            )
                            withContext(Dispatchers.Main.immediate) { refresh() }
                        }
                    }
                }
            }
        }

        checkCancel(flag)

        if (manifest.checksumSha256 != "placeholder" &&
            manifest.checksumSha256.isNotBlank()
        ) {
            val actual = sha256(tmpFile)
            if (!actual.equals(manifest.checksumSha256, ignoreCase = true)) {
                tmpFile.delete()
                throw IllegalStateException("Checksum mismatch")
            }
        }

        if (targetFile.exists()) targetFile.delete()
        if (!tmpFile.renameTo(targetFile)) {
            tmpFile.copyTo(targetFile, overwrite = true)
            tmpFile.delete()
        }

        File(targetDir, ".ready").writeText("ok")
        File(targetDir, "meta.json").writeText(
            JSONObject()
                .put("id", manifest.id)
                .put("version", manifest.version)
                .put("simulated", false)
                .put("ts", System.currentTimeMillis())
                .toString()
        )

        stateStore.update(
            LocalAssetInfo(
                id = manifest.id,
                state = AssetState.READY,
                progress = 100,
                localPath = targetDir.absolutePath,
                version = manifest.version
            )
        )
        if (stateStore.getActive(manifest.type).isNullOrBlank()) {
            stateStore.setActive(manifest.type, manifest.id)
        }
        withContext(Dispatchers.Main.immediate) { refresh() }
    }

    suspend fun delete(assetId: String) {
        cancel(assetId)
        val manifest = AssetCatalog.byId(assetId) ?: return
        File(assetsDir, "${manifest.type.folder}/$assetId").deleteRecursively()
        if (stateStore.getActive(manifest.type) == assetId) {
            stateStore.setActive(manifest.type, "")
        }
        stateStore.remove(assetId)
        refresh()
    }

    suspend fun setActive(assetId: String) {
        val manifest = AssetCatalog.byId(assetId) ?: return
        val info = stateStore.get(assetId)
        if (info?.state != AssetState.READY) return
        stateStore.setActive(manifest.type, assetId)
        refresh()
    }

    suspend fun isReady(type: AssetType): Boolean {
        val activeId = stateStore.getActive(type) ?: return false
        if (activeId.isBlank()) return false
        return stateStore.get(activeId)?.state == AssetState.READY
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            var read: Int
            while (input.read(buffer).also { read = it } != -1) {
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private class CancelledException : Exception("cancelled")

    companion object {
        private const val TAG = "AssetManager"

        private fun defaultClient() = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.MINUTES)
            .build()
    }
}

data class AssetUiModel(
    val manifest: AssetManifest,
    val state: AssetState,
    val progress: Int = 0,
    val isActive: Boolean = false,
    val errorMessage: String? = null
)
