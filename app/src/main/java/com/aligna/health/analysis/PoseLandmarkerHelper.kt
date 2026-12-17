package com.aligna.health.analysis

import android.content.Context
import android.graphics.Bitmap
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File
import java.io.FileInputStream
import java.nio.channels.FileChannel

/**
 * Wrapper de MediaPipe Pose Landmarker en modo LIVE_STREAM.
 * Emite la primera pose detectada como [Pose] (33 puntos) o null si no hay persona.
 * Throttle interno: ignora frames que lleguen con <33 ms de diferencia.
 * Incluye suavizado temporal (EMA) para evitar saltos o "glitches" en los puntos de tracking.
 */
class PoseLandmarkerHelper(
    private val onPose: (Pose?) -> Unit,
    private val onError: (String) -> Unit = {}
) {
    private var landmarker: PoseLandmarker? = null
    // detect() corre en el hilo de cámara; init()/close() en Main. Sin este candado,
    // cambiar de modelo cierra el landmarker en pleno detectAsync (SIGSEGV nativo).
    private val lock = Any()
    private var lastTs = 0L
    private var lastPose: Pose? = null

    /** Latencias de inferencia (detectAsync → resultado) para el arnés de benchmark. */
    val bench = BenchmarkRecorder()
    @Volatile var benchTag: String = "unknown"

    private val _fps = MutableStateFlow(0)
    val fps: StateFlow<Int> = _fps
    private var frames = 0
    private var fpsWindowStart = System.currentTimeMillis()

    private fun smoothPose(newPose: Pose?, alpha: Float = 0.65f): Pose? {
        if (newPose == null) {
            lastPose = null
            return null
        }
        val prev = lastPose
        if (prev == null || prev.size != newPose.size) {
            lastPose = newPose
            return newPose
        }
        val smoothed = newPose.indices.map { i ->
            val cur = newPose[i]
            val p = prev[i]
            if (cur.visibility >= 0.4f && p.visibility >= 0.4f) {
                PosePoint(
                    x = alpha * cur.x + (1 - alpha) * p.x,
                    y = alpha * cur.y + (1 - alpha) * p.y,
                    visibility = cur.visibility,
                    z = alpha * cur.z + (1 - alpha) * p.z,
                    worldX = smooth(cur.worldX, p.worldX, alpha),
                    worldY = smooth(cur.worldY, p.worldY, alpha),
                    worldZ = smooth(cur.worldZ, p.worldZ, alpha)
                )
            } else {
                cur
            }
        }
        lastPose = smoothed
        return smoothed
    }

    fun init(context: Context, modelFile: File, useGpu: Boolean = false): Boolean {
        close()
        lastPose = null
        return try {
            val buffer = FileInputStream(modelFile).channel.map(
                FileChannel.MapMode.READ_ONLY, 0, modelFile.length()
            )
            val base = BaseOptions.builder()
                .setModelAssetBuffer(buffer)
                .setDelegate(if (useGpu) Delegate.GPU else Delegate.CPU)
                .build()
            val options = PoseLandmarker.PoseLandmarkerOptions.builder()
                .setBaseOptions(base)
                .setRunningMode(RunningMode.LIVE_STREAM)
                .setNumPoses(1)
                .setMinPoseDetectionConfidence(0.5f)
                .setMinPosePresenceConfidence(0.5f)
                .setMinTrackingConfidence(0.5f)
                .setResultListener { result, _ ->
                    val world = result.worldLandmarks().firstOrNull()
                    val rawPose = result.landmarks().firstOrNull()?.mapIndexed { index, it ->
                        val worldPoint = world?.getOrNull(index)
                        PosePoint(
                            x = it.x(),
                            y = it.y(),
                            visibility = it.visibility().orElseGet { it.presence().orElse(0f) },
                            z = it.z(),
                            worldX = worldPoint?.x(),
                            worldY = worldPoint?.y(),
                            worldZ = worldPoint?.z()
                        )
                    }
                    bench.add(System.currentTimeMillis() - result.timestampMs())
                    val pose = smoothPose(rawPose)
                    tickFps()
                    onPose(pose)
                }
                .setErrorListener { e -> onError(e.message ?: "error de inferencia") }
                .build()
            val created = PoseLandmarker.createFromOptions(context, options)
            synchronized(lock) { landmarker = created }
            true
        } catch (e: UnsatisfiedLinkError) {
            onError("MediaPipe no está disponible para la arquitectura de este emulador: ${e.message}")
            false
        } catch (e: Exception) {
            onError("No se pudo iniciar la IA: ${e.message}")
            false
        }
    }

    fun detect(bitmap: Bitmap) {
        synchronized(lock) {
            val lm = landmarker ?: return
            val now = System.currentTimeMillis()
            if (now - lastTs < 33) return // ~30 fps máx para ahorrar batería
            lastTs = now
            try {
                lm.detectAsync(BitmapImageBuilder(bitmap).build(), now)
            } catch (_: Exception) {
            }
        }
    }

    private fun tickFps() {
        frames++
        val now = System.currentTimeMillis()
        if (now - fpsWindowStart >= 1000) {
            _fps.value = frames
            frames = 0
            fpsWindowStart = now
        }
    }

    private fun smooth(current: Float?, previous: Float?, alpha: Float): Float? =
        if (current != null && previous != null) alpha * current + (1 - alpha) * previous else current

    /** Escribe en logcat (tag AlignaBench) el resumen de latencia/FPS del modelo actual. */
    fun logBenchmark() {
        val s = bench.summary() ?: return
        if (s.n < 30) return
        android.util.Log.i(
            "AlignaBench",
            "model=$benchTag device=${android.os.Build.MODEL} n=${s.n} mean=%.1fms p50=${s.p50Ms}ms p95=${s.p95Ms}ms max=${s.maxMs}ms fps=${_fps.value}".format(s.meanMs)
        )
    }

    fun close() {
        logBenchmark()
        bench.clear()
        synchronized(lock) {
            try { landmarker?.close() } catch (_: Exception) { }
            landmarker = null
        }
        lastPose = null
    }
}
