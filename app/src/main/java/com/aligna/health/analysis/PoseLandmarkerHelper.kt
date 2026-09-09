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
 */
class PoseLandmarkerHelper(
    private val onPose: (Pose?) -> Unit,
    private val onError: (String) -> Unit = {}
) {
    private var landmarker: PoseLandmarker? = null
    private var lastTs = 0L

    private val _fps = MutableStateFlow(0)
    val fps: StateFlow<Int> = _fps
    private var frames = 0
    private var fpsWindowStart = System.currentTimeMillis()

    fun init(context: Context, modelFile: File, useGpu: Boolean = false): Boolean {
        close()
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
                    val pose = result.landmarks().firstOrNull()?.map {
                        PosePoint(it.x(), it.y(), it.visibility().orElse(1f))
                    }
                    tickFps()
                    onPose(pose)
                }
                .setErrorListener { e -> onError(e.message ?: "error de inferencia") }
                .build()
            landmarker = PoseLandmarker.createFromOptions(context, options)
            true
        } catch (e: Exception) {
            onError("No se pudo iniciar la IA: ${e.message}")
            false
        }
    }

    fun detect(bitmap: Bitmap) {
        val lm = landmarker ?: return
        val now = System.currentTimeMillis()
        if (now - lastTs < 33) return // ~30 fps máx para ahorrar batería
        lastTs = now
        try {
            lm.detectAsync(BitmapImageBuilder(bitmap).build(), now)
        } catch (_: Exception) {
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

    fun close() {
        try { landmarker?.close() } catch (_: Exception) { }
        landmarker = null
    }
}
