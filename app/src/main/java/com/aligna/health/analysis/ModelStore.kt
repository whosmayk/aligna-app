package com.aligna.health.analysis

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import java.io.File
import java.security.MessageDigest

/** Descarga `url` a `dest` (sobrescribe) informando progreso 0..100. Lanza si falla. */
fun interface ModelFetcher {
    fun fetch(url: String, dest: File, onProgress: (Int) -> Unit)
}

/**
 * Lógica pura (sin Android) de cacheo + validación de modelos:
 *  - descarga a `.part`, verifica tamaño y SHA-256, y recién entonces renombra;
 *  - guarda `<modelo>.meta` con la versión validada (evita re-hashear 30 MB en cada arranque);
 *  - reintenta con backoff exponencial.
 */
class ModelStore(
    private val dir: File,
    private val fetcher: ModelFetcher,
    private val attempts: Int = 3,
    private val backoffMs: Long = 1_500,
    private val sleep: suspend (Long) -> Unit = { delay(it) }
) {
    fun file(q: PoseQuality) = File(dir, q.spec.fileName)
    private fun meta(q: PoseQuality) = File(dir, q.spec.fileName + ".meta")

    /** True si el archivo local es el modelo esperado. Hashea solo si falta la marca `.meta`. */
    fun isValid(q: PoseQuality): Boolean {
        val f = file(q)
        val s = q.spec
        if (!f.isFile || f.length() != s.sizeBytes) return false
        if (meta(q).takeIf { it.isFile }?.readText()?.trim() == metaValue(s)) return true
        if (sha256(f) != s.sha256) return false
        meta(q).writeText(metaValue(s))
        return true
    }

    /** Modelo local válido de esa calidad, descargándolo si hace falta. null si no se pudo. */
    suspend fun ensure(q: PoseQuality, onProgress: (Int) -> Unit = {}): File? {
        if (isValid(q)) return file(q)
        file(q).delete(); meta(q).delete()
        dir.mkdirs()
        val part = File(dir, q.spec.fileName + ".part")
        var wait = backoffMs
        repeat(attempts) { i ->
            try {
                part.delete()
                fetcher.fetch(q.spec.url, part, onProgress)
                if (part.length() == q.spec.sizeBytes && sha256(part) == q.spec.sha256) {
                    if (!part.renameTo(file(q))) return null
                    meta(q).writeText(metaValue(q.spec))
                    return file(q)
                }
            } catch (e: CancellationException) {
                part.delete(); throw e
            } catch (_: Exception) {
            }
            part.delete()
            if (i < attempts - 1) { sleep(wait); wait *= 2 }
        }
        return null
    }

    /** El modelo válido más ligero-o-igual a `q` que ya esté en disco (para trabajar sin red). */
    fun bestCachedAtMost(q: PoseQuality): PoseQuality? =
        PoseQuality.entries.filter { it.ordinal <= q.ordinal }.sortedByDescending { it.ordinal }
            .firstOrNull { isValid(it) }

    private fun metaValue(s: ModelSpec) = "v${s.version}:${s.sha256}"

    companion object {
        fun sha256(f: File): String {
            val md = MessageDigest.getInstance("SHA-256")
            f.inputStream().use { i ->
                val buf = ByteArray(64 * 1024)
                while (true) { val n = i.read(buf); if (n < 0) break; md.update(buf, 0, n) }
            }
            return md.digest().joinToString("") { "%02x".format(it) }
        }
    }
}
