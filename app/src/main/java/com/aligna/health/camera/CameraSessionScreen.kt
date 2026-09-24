package com.aligna.health.camera

import android.Manifest
import android.content.pm.PackageManager
import android.util.Size
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.aligna.health.R
import com.aligna.health.analysis.*
import com.aligna.health.presentation.player.VideoPlayer
import com.aligna.health.presentation.screens.RestCountdownCard
import com.aligna.health.presentation.vm.DetailViewModel
import com.aligna.health.presentation.vm.SettingsViewModel
import com.aligna.health.speech.VoiceCoach
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

/**
 * Fase 2: sesión con cámara + IA.
 * - Físico: CameraX + PoseLandmarkerHelper (modelo descargado una vez) + overlay + reglas + reps.
 * - Emulador: FakePoseProvider (demo del flujo sin cámara real).
 * - Sin permiso / sin modelo / modo degradado: indica volver al modo manual.
 */
@Composable
fun CameraSessionScreen(
    exerciseId: String,
    onFinish: (reps: Int) -> Unit,
    onManualFallback: () -> Unit,
    settings: SettingsViewModel = hiltViewModel(),
    detailVm: DetailViewModel = hiltViewModel()
) {
    val ctx = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val degraded by settings.degraded.collectAsState()
    // Demo por defecto en emulador; conmutable manualmente para probar ambos caminos.
    var demo by rememberSaveable { mutableStateOf(isEmulator()) }

    var pose by remember { mutableStateOf<Pose?>(null) }
    var eval by remember { mutableStateOf(Evaluation.ok()) }
    var reps by remember { mutableIntStateOf(0) }
    var seg by remember { mutableIntStateOf(0) }
    // Descanso: congela timers/conteo, oculta la cámara y muestra cuenta atrás.
    var restLeft by rememberSaveable { mutableIntStateOf(0) }
    var restActive by rememberSaveable { mutableStateOf(false) }
    val restDefault by settings.restSecs.collectAsState()
    var prevCodes by remember { mutableStateOf(setOf<String>()) }
    var voiceOn by rememberSaveable { mutableStateOf(true) }
    var showMini by rememberSaveable { mutableStateOf(true) }
    val videoUrl by detailVm.ejercicio(exerciseId).collectAsState(initial = null)
    val coach = remember { VoiceCoach(ctx) }
    val engineOk by coach.engineOk.collectAsState()
    var modelState by remember { mutableStateOf<ModelState>(ModelState.Idle) }
    var iaError by remember { mutableStateOf<String?>(null) }
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasPermission = granted }

    val counter = remember { RepCounter() }
    val helper = remember { PoseLandmarkerHelper(onPose = { pose = it }, onError = { iaError = it }) }
    val modelManager = remember { ModelManager(ctx) }

    // Evaluación + conteo + voz ante cada pose (real o simulada). Pausado en descanso.
    LaunchedEffect(pose, exerciseId, restActive) {
        if (restActive) return@LaunchedEffect
        val p = pose
        eval = evaluatePose(exerciseId, p)
        val codes = eval.issues.map { it.code }.toSet()
        val newWarns = eval.issues.filter { it.status == FeedbackStatus.WARN && it.code !in prevCodes }
        prevCodes = codes
        eval.issues.firstOrNull { it.status == FeedbackStatus.BAD }?.let {
            coach.say(it.text(ctx), key = it.code, minIntervalMs = 12_000)
        } ?: newWarns.firstOrNull()?.let {
            coach.say(it.text(ctx), key = it.code, minIntervalMs = 20_000)
        }
        val progress = if (demo) {
            FakePoseProvider.progress(System.currentTimeMillis())
        } else {
            p?.let { repProgress(exerciseId, it) }
        }
        reps = counter.update(progress)
    }

    // Hito de voz cada 5 reps + primera rep
    LaunchedEffect(reps) {
        if (reps == 1) {
            coach.say(ctx.getString(R.string.voice_first), key = "first", minIntervalMs = 0)
        } else if (reps > 0 && reps % 5 == 0) {
            coach.say(ctx.getString(R.string.voice_milestone, reps), key = "hit$reps", minIntervalMs = 0)
        }
    }

    // Bienvenida al estar listo el motor de voz
    LaunchedEffect(engineOk) {
        if (engineOk == true) {
            coach.say(ctx.getString(R.string.voice_welcome), key = "welcome", minIntervalMs = 0)
        }
    }

    // Timer de sesión (congelado durante el descanso)
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            if (!restActive) seg++
        }
    }

    // Cuenta atrás del descanso: al llegar a 0 vuelve sola a la sesión.
    LaunchedEffect(restActive) {
        if (restActive) {
            while (restLeft > 0) {
                delay(1000)
                restLeft--
            }
            restActive = false
            coach.say(ctx.getString(R.string.voice_go), key = "go", minIntervalMs = 0)
        }
    }

    fun startRest(secs: Int) {
        restLeft = secs.coerceIn(5, 600)
        restActive = true
        coach.say(ctx.getString(R.string.voice_rest), key = "rest", minIntervalMs = 0)
    }

    fun skipRest() {
        restActive = false
        restLeft = 0
        coach.say(ctx.getString(R.string.voice_go), key = "go", minIntervalMs = 0)
    }

    // Bucle demo en emulador (pausado en descanso para no sumar reps)
    LaunchedEffect(demo, restActive) {
        if (demo && !restActive) {
            while (true) {
                pose = FakePoseProvider.pose(System.currentTimeMillis())
                delay(66)
            }
        }
    }

    // Cámara real solo en físico con permiso
    LaunchedEffect(hasPermission, demo) {
        if (!demo && hasPermission && !degraded) {
            scope.launch(Dispatchers.IO) {
                val file = modelManager.ensureModel()
                if (file == null) return@launch
                launch(Dispatchers.Main) {
                    modelState = ModelState.Ready
                    helper.init(ctx, file, useGpu = false)
                }
            }
        }
    }
    DisposableEffect(Unit) {
        coach.start()
        onDispose {
            coach.stop()
            helper.close()
        }
    }
    LaunchedEffect(voiceOn) { coach.enabled = voiceOn }

    if (degraded) {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
            Text(stringResource(R.string.session_no_ai), style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.session_no_ai_hint))
            Spacer(Modifier.height(16.dp))
            Button(onClick = onManualFallback, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.session_manual_btn)) }
        }
        return
    }

    if (!demo && !hasPermission) {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
            Text(stringResource(R.string.cam_permission_title), style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.cam_permission_body))
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.cam_grant)) }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onManualFallback, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.cam_continue_no_cam))
            }
        }
        return
    }

    val bannerColor = when (eval.status) {
        FeedbackStatus.OK -> Color(0xFF1E8449)
        FeedbackStatus.WARN -> Color(0xFFB7950B)
        FeedbackStatus.BAD -> Color(0xFF922B21)
    }

    // En descanso se oculta la cámara (se libera sola) y se muestra el timer.
    if (restActive) {
        Column(
            Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center
        ) {
            RestCountdownCard(
                restLeft = restLeft,
                restTotal = restDefault,
                onAdd30 = { restLeft = (restLeft + 30).coerceAtMost(600) },
                onSkip = ::skipRest,
                onFinish = { onFinish(reps) }
            )
        }
        return
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth > maxHeight) {
            // Landscape: visor izq. + panel der. (ideal con trípode en físico).
            Row(Modifier.fillMaxSize()) {
                SessionViewer(
                    demo = demo,
                    helper = helper,
                    pose = pose,
                    eval = eval,
                    videoUrl = videoUrl?.videoUrl,
                    showMini = showMini,
                    modelState = modelState,
                    iaError = iaError,
                    bannerColor = bannerColor,
                    modifier = Modifier.weight(1.6f)
                )
                Surface(shadowElevation = 8.dp, modifier = Modifier.weight(1f).fillMaxHeight()) {
                    SessionPanel(
                        reps = reps, seg = seg, eval = eval,
                        demo = demo, onDemo = { demo = !demo; pose = null },
                        voiceOn = voiceOn, onVoice = { voiceOn = !voiceOn },
                        engineOk = engineOk,
                        showMini = showMini, onMini = { showMini = !showMini },
                        onRest = { startRest(restDefault) },
                        onFinish = { onFinish(reps) },
                        modifier = Modifier.verticalScroll(rememberScrollState())
                    )
                }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                SessionViewer(
                    demo = demo,
                    helper = helper,
                    pose = pose,
                    eval = eval,
                    videoUrl = videoUrl?.videoUrl,
                    showMini = showMini,
                    modelState = modelState,
                    iaError = iaError,
                    bannerColor = bannerColor,
                    modifier = Modifier.weight(1f)
                )
                Surface(shadowElevation = 8.dp) {
                    SessionPanel(
                        reps = reps, seg = seg, eval = eval,
                        demo = demo, onDemo = { demo = !demo; pose = null },
                        voiceOn = voiceOn, onVoice = { voiceOn = !voiceOn },
                        engineOk = engineOk,
                        showMini = showMini, onMini = { showMini = !showMini },
                        onRest = { startRest(restDefault) },
                        onFinish = { onFinish(reps) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SessionViewer(
    demo: Boolean,
    helper: PoseLandmarkerHelper,
    pose: Pose?,
    eval: Evaluation,
    videoUrl: String?,
    showMini: Boolean,
    modelState: ModelState,
    iaError: String?,
    bannerColor: Color,
    modifier: Modifier = Modifier
) {
    Box(modifier) {
        if (!demo) {
            CameraPreview(
                modifier = Modifier.fillMaxSize(),
                onFrame = { bmp -> helper.detect(bmp) }
            )
        } else {
            Box(Modifier.fillMaxSize().background(Color(0xFF1C1C1E)))
        }
        PoseOverlay(pose = pose, status = eval.status)
        videoUrl?.let { url ->
            if (showMini) {
                Card(
                    modifier = Modifier.align(Alignment.TopEnd).padding(10.dp).size(160.dp, 110.dp),
                    elevation = CardDefaults.cardElevation(8.dp),
                    shape = MaterialTheme.shapes.medium
                ) {
                    VideoPlayer(url, modifier = Modifier.fillMaxSize())
                }
            }
        }
        if (!demo) {
            when (modelState) {
                is ModelState.Downloading -> CircularProgressIndicator(
                    Modifier.align(Alignment.Center), color = Color.White
                )
                else -> Unit
            }
            iaError?.let {
                Text(it, color = Color.White, modifier = Modifier.align(Alignment.BottomCenter).padding(8.dp))
            }
        }
        Surface(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(12.dp),
            color = bannerColor,
            shape = MaterialTheme.shapes.medium
        ) {
            Text(
                (if (demo) "[DEMO] " else "") +
                    (eval.issues.firstOrNull()?.localized() ?: stringResource(R.string.banner_ok)),
                color = Color.White,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
private fun SessionPanel(
    reps: Int,
    seg: Int,
    eval: Evaluation,
    demo: Boolean,
    onDemo: () -> Unit,
    voiceOn: Boolean,
    onVoice: () -> Unit,
    engineOk: Boolean?,
    showMini: Boolean,
    onMini: () -> Unit,
    onRest: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(stringResource(R.string.reps_ia_count, reps), style = MaterialTheme.typography.headlineSmall)
                Text(
                    String.format("%02d:%02d", seg / 60, seg % 60),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Button(onClick = onFinish) { Text(stringResource(R.string.action_finish)) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onRest, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.session_rest))
            }
        }
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = demo, onClick = onDemo, label = { Text(stringResource(R.string.chip_demo)) })
            FilterChip(
                selected = voiceOn,
                enabled = engineOk != false,
                onClick = onVoice,
                label = { Text(stringResource(if (engineOk == false) R.string.voice_nd else R.string.chip_voice)) }
            )
            FilterChip(selected = showMini, onClick = onMini, label = { Text(stringResource(R.string.chip_video)) })
            if (eval.issues.size > 1) {
                Text(
                    stringResource(R.string.issues_count, eval.issues.size),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(start = 4.dp, top = 12.dp)
                )
            }
        }
    }
}

/**
 * Selector tolerante: prefiere frontal, si no trasera, si no la primera
 * disponible (algunos emuladores exponen cámara sin LensFacing y el
 * DEFAULT_FRONT_CAMERA estricto falla en silencio dejándola en negro).
 */
private fun resolveSelector(provider: ProcessCameraProvider): CameraSelector {
    val infos = runCatching { provider.availableCameraInfos }.getOrNull().orEmpty()
    return when {
        infos.any { it.lensFacing == CameraSelector.LENS_FACING_FRONT } ->
            CameraSelector.DEFAULT_FRONT_CAMERA
        infos.any { it.lensFacing == CameraSelector.LENS_FACING_BACK } ->
            CameraSelector.DEFAULT_BACK_CAMERA
        infos.isNotEmpty() ->
            CameraSelector.Builder().addCameraFilter { cams -> listOf(cams.first()) }.build()
        else -> CameraSelector.DEFAULT_FRONT_CAMERA
    }
}

@Composable
private fun CameraPreview(
    modifier: Modifier = Modifier,
    onFrame: (android.graphics.Bitmap) -> Unit
) {
    val ctx = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(Unit) {
        onDispose {
            executor.shutdown()
            try { ProcessCameraProvider.getInstance(ctx).get().unbindAll() } catch (_: Exception) { }
        }
    }

    AndroidView(
        factory = { c ->
            PreviewView(c).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
        },
        modifier = modifier,
        update = { previewView ->
            val future = ProcessCameraProvider.getInstance(ctx)
            future.addListener({
                val provider = future.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
                val analysis = ImageAnalysis.Builder()
                    .setTargetResolution(Size(640, 480))
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { ia ->
                        ia.setAnalyzer(executor) { image ->
                            try {
                                onFrame(image.toBitmap())
                            } catch (_: Exception) {
                            } finally {
                                image.close()
                            }
                        }
                    }
                try {
                    provider.unbindAll()
                    provider.bindToLifecycle(
                        lifecycle, resolveSelector(provider), preview, analysis
                    )
                } catch (_: Exception) {
                }
            }, ContextCompat.getMainExecutor(ctx))
        }
    )
}
