package com.aligna.health.analysis

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

sealed interface ModelState {
    data object Idle : ModelState
    data class Downloading(val percent: Int) : ModelState
    data object Ready : ModelState
    data class Error(val message: String) : ModelState
}

/**
 * Descarga el .task de Pose Landmarker bajo demanda (una vez, con WiFi idealmente)
 * y lo cachea en filesDir. Offline-first: tras la primera descarga no hay red.
 */
class ModelManager(private val context: Context) {
    companion object {
        const val MODEL_URL =
            "https://storage.googleapis.com/mediapipe-models/pose_landmarker/pose_landmarker_lite/float16/latest/pose_landmarker_lite.task"
        const val MODEL_FILE = "pose_landmarker_lite.task"
    }

    private val _state = MutableStateFlow<ModelState>(ModelState.Idle)
    val state: StateFlow<ModelState> = _state

    fun modelFile(): File = File(context.filesDir, MODEL_FILE)

    suspend fun ensureModel(): File? {
        val f = modelFile()
        if (f.exists() && f.length() > 1_000_000) {
            _state.value = ModelState.Ready
            return f
        }
        return download(f)
    }

    private suspend fun download(dest: File): File? = withContext(Dispatchers.IO) {
        _state.value = ModelState.Downloading(0)
        try {
            val conn = (URL(MODEL_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 60_000
                connect()
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                _state.value = ModelState.Error("HTTP ${conn.responseCode}")
                return@withContext null
            }
            val total = conn.contentLength
            conn.inputStream.use { input ->
                FileOutputStream(dest).use { out ->
                    val buf = ByteArray(32 * 1024)
                    var read: Int
                    var done = 0L
                    while (input.read(buf).also { read = it } != -1) {
                        out.write(buf, 0, read)
                        done += read
                        if (total > 0) _state.value = ModelState.Downloading(((done * 100) / total).toInt())
                    }
                }
            }
            _state.value = ModelState.Ready
            dest
        } catch (e: Exception) {
            dest.delete()
            _state.value = ModelState.Error(e.message ?: "descarga fallida")
            null
        }
    }
}
