package app.nova.core.assets

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/**
 * Главный менеджер скачиваемых ассетов.
 *
 * Отвечает за:
 * - список ассетов с актуальным состоянием
 * - скачивание с прогрессом
 * - проверку checksum
 * - активацию / удаление
 */
class AssetManager(
    private val context: Context,
    private val stateStore: AssetStateStore,
    private val client: OkHttpClient = defaultClient()
) {

    private val _assets = MutableStateFlow<List<AssetUiModel>>(emptyList())
    val assets: StateFlow<List<AssetUiModel>> = _assets.asStateFlow()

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

        // Помечаем как DOWNLOADING
        stateStore.update(
            LocalAssetInfo(id = assetId, state = AssetState.DOWNLOADING, progress = 0)
        )
        refresh()

        try {
            val targetDir = File(assetsDir, manifest.type.folder).also { it.mkdirs() }
            val targetFile = File(targetDir, "${manifest.id}.download")

            withContext(Dispatchers.IO) {
                val request = Request.Builder().url(manifest.url).build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("HTTP ${response.code}")
                    }

                    val body = response.body ?: throw IllegalStateException("Empty body")
                    val total = body.contentLength().takeIf { it > 0 } ?: manifest.sizeBytes
                    var downloaded = 0L

                    body.byteStream().use { input ->
                        targetFile.outputStream().use { output ->
                            val buffer = ByteArray(8192)
                            var read: Int
                            while (input.read(buffer).also { read = it } != -1) {
                                output.write(buffer, 0, read)
                                downloaded += read
                                val progress = ((downloaded * 100) / total).toInt().coerceIn(0, 100)

                                // Обновляем прогресс не чаще, чем раз в несколько процентов
                                if (progress % 2 == 0 || progress == 100) {
                                    stateStore.update(
                                        LocalAssetInfo(
                                            id = assetId,
                                            state = AssetState.DOWNLOADING,
                                            progress = progress
                                        )
                                    )
                                    // Обновляем UI
                                    withContext(Dispatchers.Main.immediate) { refresh() }
                                }
                            }
                        }
                    }
                }

                // Проверка checksum (если не placeholder)
                if (manifest.checksumSha256 != "placeholder") {
                    val actual = sha256(targetFile)
                    if (!actual.equals(manifest.checksumSha256, ignoreCase = true)) {
                        targetFile.delete()
                        throw IllegalStateException("Checksum mismatch")
                    }
                }

                // Переименовываем в финальное имя
                val finalFile = File(targetDir, manifest.id)
                if (finalFile.exists()) finalFile.deleteRecursively()
                targetFile.renameTo(finalFile)

                stateStore.update(
                    LocalAssetInfo(
                        id = assetId,
                        state = AssetState.READY,
                        progress = 100,
                        localPath = finalFile.absolutePath,
                        version = manifest.version
                    )
                )
            }
        } catch (e: Exception) {
            stateStore.update(
                LocalAssetInfo(
                    id = assetId,
                    state = AssetState.ERROR,
                    errorMessage = e.message ?: "Ошибка скачивания"
                )
            )
        }

        refresh()
    }

    suspend fun delete(assetId: String) {
        val manifest = AssetCatalog.byId(assetId) ?: return
        val dir = File(assetsDir, manifest.type.folder)
        File(dir, assetId).deleteRecursively()
        File(dir, "$assetId.download").delete()

        // Если это был активный — сбрасываем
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
        val info = stateStore.get(activeId)
        return info?.state == AssetState.READY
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

    companion object {
        private fun defaultClient() = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.MINUTES)
            .build()
    }
}

/**
 * Модель для UI.
 */
data class AssetUiModel(
    val manifest: AssetManifest,
    val state: AssetState,
    val progress: Int = 0,
    val isActive: Boolean = false,
    val errorMessage: String? = null
)