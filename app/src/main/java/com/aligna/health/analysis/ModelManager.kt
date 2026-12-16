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

/** Modelo listo para usar y la calidad que realmente representa. */
data class LoadedModel(val file: File, val quality: PoseQuality)

/** Preferencia de calidad (síncrona, SharedPreferences) + tope que deja el respaldo automático. */
class PoseQualityPrefs(context: Context) {
    private val sp = context.getSharedPreferences("aligna_model", Context.MODE_PRIVATE)

    var selected: PoseQuality
        get() = PoseQuality.fromId(sp.getString("quality", null))
        set(v) { sp.edit().putString("quality", v.id).remove("cap").apply() } // elegir a mano limpia el tope

    /** Tope impuesto por un respaldo automático (null = sin tope). */
    var cap: PoseQuality?
        get() = sp.getString("cap", null)?.let { id -> PoseQuality.entries.firstOrNull { it.id == id } }
        set(v) { sp.edit().apply { if (v == null) remove("cap") else putString("cap", v.id) }.apply() }

    val effective: PoseQuality get() = PoseQuality.effective(selected, cap)
}

/**
 * Descarga bajo demanda el .task de Pose Landmarker de la calidad pedida y lo cachea en filesDir.
 * Valida tamaño + SHA-256 (ver [ModelStore]). Offline-first: si no se puede bajar el modelo pedido
 * pero hay uno más ligero ya validado en disco, usa ese.
 */
class ModelManager(private val context: Context) {
    private val _state = MutableStateFlow<ModelState>(ModelState.Idle)
    val state: StateFlow<ModelState> = _state

    val prefs = PoseQualityPrefs(context)
    private val store = ModelStore(context.filesDir, HttpFetcher)

    init { cleanLegacy() }

    suspend fun ensureModel(quality: PoseQuality = prefs.effective): LoadedModel? =
        withContext(Dispatchers.IO) {
            if (!store.isValid(quality)) _state.value = ModelState.Downloading(0)
            val file = store.ensure(quality) { p -> _state.value = ModelState.Downloading(p) }
            if (file != null) {
                _state.value = ModelState.Ready
                return@withContext LoadedModel(file, quality)
            }
            val fallback = store.bestCachedAtMost(quality)
            if (fallback != null) {
                _state.value = ModelState.Ready
                LoadedModel(store.file(fallback), fallback)
            } else {
                _state.value = ModelState.Error("descarga fallida o archivo corrupto")
                null
            }
        }

    /** Respaldo por rendimiento: fija el tope y devuelve el modelo más ligero. */
    suspend fun downgradeTo(q: PoseQuality): LoadedModel? {
        prefs.cap = q
        return ensureModel(q)
    }

    /** Borra restos de descargas interrumpidas. El lite ya cacheado se reutiliza si pasa la validación. */
    private fun cleanLegacy() {
        File(context.filesDir, "pose_landmarker_lite.task.part").delete()
    }

    private object HttpFetcher : ModelFetcher {
        override fun fetch(url: String, dest: File, onProgress: (Int) -> Unit) {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 60_000
                connect()
            }
            try {
                if (conn.responseCode != HttpURLConnection.HTTP_OK) error("HTTP ${conn.responseCode}")
                val total = conn.contentLengthLong
                conn.inputStream.use { input ->
                    FileOutputStream(dest).use { out ->
                        val buf = ByteArray(32 * 1024)
                        var read: Int
                        var done = 0L
                        while (input.read(buf).also { read = it } != -1) {
                            out.write(buf, 0, read)
                            done += read
                            if (total > 0) onProgress(((done * 100) / total).toInt())
                        }
                    }
                }
            } finally {
                conn.disconnect()
            }
        }
    }
}
