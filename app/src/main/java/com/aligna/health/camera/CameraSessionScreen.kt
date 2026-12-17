package com.aligna.health.camera

import androidx.activity.compose.BackHandler
import android.Manifest
import android.content.pm.PackageManager
import android.util.Size
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.UseCase
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import com.aligna.health.presentation.components.AlignaButton
import com.aligna.health.presentation.components.AlignaButtonStyle
import com.aligna.health.presentation.components.SegmentedControl
import com.aligna.health.presentation.animation.ExerciseAnimationPlayer
import com.aligna.health.presentation.screens.RestCountdownCard
import com.aligna.health.presentation.theme.alignaTokens
import com.aligna.health.presentation.vm.DetailViewModel
import com.aligna.health.presentation.vm.SettingsViewModel
import com.aligna.health.speech.VoiceCoach
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

/**
 * Fase 2: sesión con cámara + IA directa.
 * - Físico: CameraX + PoseLandmarkerHelper + overlay + reglas + reps.
 * - Sin permiso / sin modelo / modo degradado: aviso o fallback.
 */
@Composable
fun CameraSessionScreen(
    exerciseId: String,
    onFinish: (reps: Int) -> Unit,
    onManualFallback: () -> Unit,
    onRequestExit: () -> Unit,
    routineProgress: Pair<Int, Int>? = null,
    settings: SettingsViewModel = hiltViewModel(),
    detailVm: DetailViewModel = hiltViewModel()
) {
    BackHandler(onBack = onRequestExit)
    val ctx = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val tokens = alignaTokens
    val degraded by settings.degraded.collectAsState()

    var pose by remember { mutableStateOf<Pose?>(null) }
    var eval by remember { mutableStateOf(Evaluation.ok()) }
    var reps by remember { mutableIntStateOf(0) }
    var seg by remember { mutableIntStateOf(0) }
    var restLeft by rememberSaveable { mutableIntStateOf(0) }
    var restTotal by rememberSaveable { mutableIntStateOf(0) }
    var restActive by rememberSaveable { mutableStateOf(false) }
    val restDefault by settings.restSecs.collectAsState()
    var prevCodes by remember { mutableStateOf(setOf<String>()) }
    var voiceOn by rememberSaveable { mutableStateOf(true) }
    var showMini by rememberSaveable { mutableStateOf(true) }
    val coach = remember { VoiceCoach(ctx) }
    val engineOk by coach.engineOk.collectAsState()
    var modelState by remember { mutableStateOf<ModelState>(ModelState.Idle) }
    var iaError by remember { mutableStateOf<String?>(null) }
    var cameraError by remember { mutableStateOf(false) }
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasPermission = granted }

    // Lanzar solicitud de permiso automáticamente al entrar si no está concedido
    LaunchedEffect(Unit) {
        if (!hasPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val counter = remember { RepCounter() }
    val leftCounter = remember { RepCounter() }
    val rightCounter = remember { RepCounter() }
    val helper = remember { PoseLandmarkerHelper(onPose = { pose = it }, onError = { iaError = it }) }
    val modelManager = remember { ModelManager(ctx) }

    // Evaluación + conteo + voz ante cada pose real. Pausado en descanso.
    LaunchedEffect(pose, exerciseId, restActive) {
        if (restActive) return@LaunchedEffect
        val p = pose
        val postureEvaluation = evaluatePose(exerciseId, p)
        val currentEvaluation = if (
            postureEvaluation.issues.isEmpty() && !supportsAutomaticRepCount(exerciseId) && exerciseId != "plank"
        ) Evaluation.unsupported() else postureEvaluation
        eval = currentEvaluation
        val codes = eval.issues.map { it.code }.toSet()
        val newWarns = eval.issues.filter { it.status == FeedbackStatus.WARN && it.code !in prevCodes }
        prevCodes = codes
        eval.issues.firstOrNull { it.status == FeedbackStatus.BAD }?.let {
            coach.say(it.text(ctx), key = it.code, minIntervalMs = 4_000)
        } ?: newWarns.firstOrNull()?.let {
            coach.say(it.text(ctx), key = it.code, minIntervalMs = 6_000)
        }
        val validPose = p?.takeIf { currentEvaluation.status != FeedbackStatus.BAD }
        if (usesPerSideRepCounter(exerciseId)) {
            val (leftSide, rightSide) = when (exerciseId) {
                "shoulder-rotation" -> Joints.L_ELBOW to Joints.R_ELBOW
                "seated-knee-extension" -> Joints.L_KNEE to Joints.R_KNEE
                else -> Joints.L_HIP to Joints.R_HIP
            }
            val leftProgress = validPose?.let { repProgressForSide(exerciseId, it, leftSide) }
            val rightProgress = validPose?.let { repProgressForSide(exerciseId, it, rightSide) }
            counter.update(null)
            reps = leftCounter.update(leftProgress) + rightCounter.update(rightProgress)
        } else {
            leftCounter.update(null)
            rightCounter.update(null)
            val progress = validPose?.let { repProgress(exerciseId, it) }
            reps = counter.update(progress)
        }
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
        restTotal = secs.coerceIn(5, 600)
        restLeft = restTotal
        restActive = true
        coach.say(ctx.getString(R.string.voice_rest), key = "rest", minIntervalMs = 0)
    }

    fun addRestTime(extraSecs: Int = 30) {
        val add = minOf(extraSecs.coerceAtLeast(0), 600 - restLeft, 600 - restTotal)
        restLeft += add
        restTotal = (restTotal + add).coerceAtMost(600)
    }

    fun skipRest() {
        restActive = false
        restLeft = 0
        coach.say(ctx.getString(R.string.voice_go), key = "go", minIntervalMs = 0)
    }

    // Cargar modelo MediaPipe (calidad elegida en Ajustes; respaldo a uno más ligero si falla la red)
    var activeQuality by remember { mutableStateOf<PoseQuality?>(null) }
    LaunchedEffect(hasPermission, degraded) {
        if (hasPermission && !degraded) {
            scope.launch(Dispatchers.IO) {
                val loaded = modelManager.ensureModel()
                if (loaded == null) {
                    launch(Dispatchers.Main) { modelState = modelManager.state.value }
                    return@launch
                }
                launch(Dispatchers.Main) {
                    modelState = ModelState.Ready
                    helper.benchTag = loaded.quality.spec.fileName
                    helper.init(ctx, loaded.file, useGpu = false)
                    activeQuality = loaded.quality
                }
            }
        } else {
            helper.close()
        }
    }
    // Respaldo automático: si los FPS se mantienen bajos, baja un nivel y recuerda el tope.
    val fps by helper.fps.collectAsState()
    val adaptive = remember { AdaptiveQualityController(PoseQuality.DEFAULT) }
    LaunchedEffect(activeQuality) { activeQuality?.let { adaptive.reset(it) } }
    LaunchedEffect(fps) {
        val lighter = adaptive.onFpsSample(fps) ?: return@LaunchedEffect
        scope.launch(Dispatchers.IO) {
            val loaded = modelManager.downgradeTo(lighter) ?: return@launch
            launch(Dispatchers.Main) {
                helper.logBenchmark()
                helper.bench.clear()
                helper.benchTag = loaded.quality.spec.fileName
                helper.init(ctx, loaded.file, useGpu = false)
                activeQuality = loaded.quality
                android.widget.Toast.makeText(ctx, ctx.getString(R.string.pose_quality_fallback), android.widget.Toast.LENGTH_LONG).show()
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
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(stringResource(R.string.session_no_ai), style = MaterialTheme.typography.headlineMedium)
            Text(
                stringResource(R.string.session_no_ai_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.dim
            )
            Spacer(Modifier.height(16.dp))
            AlignaButton(text = stringResource(R.string.session_manual_btn), onClick = onManualFallback)
        }
        return
    }

    if (!hasPermission) {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(stringResource(R.string.cam_permission_title), style = MaterialTheme.typography.headlineMedium)
            Text(
                stringResource(R.string.cam_permission_body),
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.dim
            )
            Spacer(Modifier.height(16.dp))
            AlignaButton(
                text = stringResource(R.string.cam_grant),
                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }
            )
            Spacer(Modifier.height(8.dp))
            AlignaButton(
                text = stringResource(R.string.cam_continue_no_cam),
                onClick = onManualFallback,
                style = AlignaButtonStyle.Ghost
            )
        }
        return
    }

    val bannerColor = when (eval.status) {
        FeedbackStatus.OK -> tokens.ok
        FeedbackStatus.WARN -> tokens.warn
        FeedbackStatus.BAD -> tokens.bad
    }

    // En descanso se oculta la cámara y se muestra el timer.
    if (restActive) {
        Column(
            Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center
        ) {
            routineProgress?.let { (index, total) ->
                Text(stringResource(R.string.routine_progress, index, total), color = tokens.neon)
            }
            RestCountdownCard(
                restLeft = restLeft,
                restTotal = restTotal,
                onAdd30 = ::addRestTime,
                onSkip = ::skipRest,
                onFinish = { onFinish(reps) }
            )
        }
        return
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (this.maxWidth > this.maxHeight) {
            // Landscape: visor izq. + panel der.
            Row(Modifier.fillMaxSize()) {
                SessionViewer(
                    helper = helper,
                    pose = pose,
                    eval = eval,
                    exerciseId = exerciseId,
                    showMini = showMini,
                    modelState = modelState,
                    iaError = iaError,
                    cameraError = cameraError,
                    routineProgress = routineProgress,
                    onManualFallback = onManualFallback,
                    onCameraError = { cameraError = true },
                    onCameraReady = { cameraError = false },
                    bannerColor = bannerColor,
                    modifier = Modifier.weight(1.6f)
                )
                Box(modifier = Modifier.weight(1f).fillMaxHeight().padding(12.dp)) {
                    Surface(
                        color = tokens.glass,
                        border = BorderStroke(1.dp, tokens.glassBorder),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        SessionPanel(
                            exerciseId = exerciseId, reps = reps, seg = seg, eval = eval,
                            voiceOn = voiceOn, onVoice = { voiceOn = !voiceOn },
                            engineOk = engineOk,
                            showMini = showMini, onMini = { showMini = !showMini },
                            onRest = { startRest(restDefault) },
                            onFinish = { onFinish(reps) },
                            modifier = Modifier.verticalScroll(rememberScrollState())
                        )
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                SessionViewer(
                    helper = helper,
                    pose = pose,
                    eval = eval,
                    exerciseId = exerciseId,
                    showMini = showMini,
                    modelState = modelState,
                    iaError = iaError,
                    cameraError = cameraError,
                    routineProgress = routineProgress,
                    onManualFallback = onManualFallback,
                    onCameraError = { cameraError = true },
                    onCameraReady = { cameraError = false },
                    bannerColor = bannerColor,
                    modifier = Modifier.weight(1f)
                )
                Box(Modifier.fillMaxWidth().padding(12.dp)) {
                    Surface(
                        color = tokens.glass,
                        border = BorderStroke(1.dp, tokens.glassBorder),
                        shape = MaterialTheme.shapes.large
                    ) {
                        SessionPanel(
                            exerciseId = exerciseId, reps = reps, seg = seg, eval = eval,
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
}

@Composable
private fun SessionViewer(
    helper: PoseLandmarkerHelper,
    pose: Pose?,
    eval: Evaluation,
    exerciseId: String,
    showMini: Boolean,
    modelState: ModelState,
    iaError: String?,
    cameraError: Boolean,
    routineProgress: Pair<Int, Int>?,
    onManualFallback: () -> Unit,
    onCameraError: () -> Unit,
    onCameraReady: () -> Unit,
    bannerColor: Color,
    modifier: Modifier = Modifier
) {
    val tokens = alignaTokens
    // Espejar el overlay solo si la cámara enlazada es frontal (PreviewView hace lo mismo).
    var mirrorOverlay by remember { mutableStateOf(true) }
    var frameAspect by remember { mutableStateOf<Float?>(null) }
    Box(modifier) {
        CameraPreview(
            modifier = Modifier.fillMaxSize(),
            analyzeFrames = true,
            onFrame = { bmp ->
                frameAspect = bmp.width.toFloat() / bmp.height
                helper.detect(bmp)
            },
            onLensFacing = { front -> mirrorOverlay = front },
            onError = onCameraError,
            onReady = onCameraReady
        )
        PoseOverlay(pose = pose, status = eval.status, isFrontCamera = mirrorOverlay, imageAspect = frameAspect)
        if (showMini) {
            Surface(
                modifier = Modifier.align(Alignment.TopEnd).padding(10.dp).size(140.dp, 120.dp),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, tokens.glassBorder)
            ) {
                ExerciseAnimationPlayer(
                    exerciseId = exerciseId,
                    contentDescription = stringResource(R.string.chip_demo),
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        when (modelState) {
            is ModelState.Downloading -> CircularProgressIndicator(
                Modifier.align(Alignment.Center), color = tokens.neon
            )
            else -> Unit
        }
        iaError?.let {
            Text(it, color = Color.White, modifier = Modifier.align(Alignment.BottomCenter).padding(8.dp))
        }
        routineProgress?.let { (index, total) ->
            Surface(
                modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
                color = Color.Black.copy(alpha = 0.72f),
                contentColor = Color.White,
                shape = MaterialTheme.shapes.medium
            ) {
                Text(
                    stringResource(R.string.routine_progress, index, total),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
        if (cameraError || iaError != null || modelState is ModelState.Error) {
            Surface(
                modifier = Modifier.align(Alignment.Center).padding(20.dp),
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.large
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(if (cameraError) R.string.camera_unavailable else R.string.camera_ai_unavailable),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(stringResource(R.string.camera_unavailable_hint), style = MaterialTheme.typography.bodyMedium)
                    AlignaButton(
                        text = stringResource(R.string.session_manual_btn),
                        onClick = onManualFallback,
                        style = AlignaButtonStyle.Ghost
                    )
                }
            }
        }
        // Píldora de estado flotante
        Surface(
            modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp),
            color = Color.Black.copy(alpha = 0.72f),
            contentColor = Color.White,
            shape = CircleShape,
            border = BorderStroke(1.dp, bannerColor)
        ) {
            Text(
                eval.issues.firstOrNull()?.localized() ?: stringResource(R.string.banner_ok),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun SessionPanel(
    exerciseId: String,
    reps: Int,
    seg: Int,
    eval: Evaluation,
    voiceOn: Boolean,
    onVoice: () -> Unit,
    engineOk: Boolean?,
    showMini: Boolean,
    onMini: () -> Unit,
    onRest: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = alignaTokens
    val toggleLabels = listOf(
        stringResource(if (engineOk == false) R.string.voice_nd else R.string.chip_voice),
        stringResource(R.string.chip_demo)
    )
    val toggleOn = buildSet {
        if (voiceOn && engineOk != false) add(0)
        if (showMini) add(1)
    }
    Column(modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    if (exerciseId == "plank") stringResource(R.string.session_plank_time)
                    else stringResource(R.string.reps_ia_count, reps),
                    style = MaterialTheme.typography.displaySmall,
                    color = tokens.neon
                )
                Text(
                    String.format(java.util.Locale.getDefault(), "%02d:%02d", seg / 60, seg % 60),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.dim
                )
            }
            Button(
                onClick = onFinish,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.neon,
                    contentColor = tokens.onNeon
                )
            ) { Text(stringResource(R.string.action_finish).uppercase()) }
        }
        AlignaButton(
            text = stringResource(R.string.session_rest),
            onClick = onRest,
            style = AlignaButtonStyle.Ghost
        )
        SegmentedControl(
            options = toggleLabels,
            selected = toggleOn,
            onToggle = { i ->
                when (i) {
                    0 -> if (engineOk != false) onVoice()
                    1 -> onMini()
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        if (eval.issues.size > 1) {
            Text(
                stringResource(R.string.issues_count, eval.issues.size),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.dim
            )
        }
    }
}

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
    analyzeFrames: Boolean,
    onFrame: (android.graphics.Bitmap) -> Unit,
    onError: () -> Unit,
    onReady: () -> Unit,
    onLensFacing: (Boolean) -> Unit = {}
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
                try {
                    val provider = future.get()
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }
                    val useCases = if (analyzeFrames) {
                        val analysis = ImageAnalysis.Builder()
                            .setTargetResolution(Size(640, 480))
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                            .also { ia ->
                                ia.setAnalyzer(executor) { image ->
                                    try {
                                        val rawBitmap = image.toBitmap()
                                        val rotation = image.imageInfo.rotationDegrees
                                        val bitmap = if (rotation != 0) {
                                            val matrix = android.graphics.Matrix().apply { postRotate(rotation.toFloat()) }
                                            android.graphics.Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true)
                                        } else {
                                            rawBitmap
                                        }
                                        onFrame(bitmap)
                                    } catch (_: Exception) {
                                    } finally {
                                        image.close()
                                    }
                                }
                            }
                        arrayOf<UseCase>(preview, analysis)
                    } else {
                        arrayOf<UseCase>(preview)
                    }
                    provider.unbindAll()
                    val camera = provider.bindToLifecycle(
                        lifecycle, resolveSelector(provider), *useCases
                    )
                    onLensFacing(camera.cameraInfo.lensFacing == CameraSelector.LENS_FACING_FRONT)
                    onReady()
                } catch (_: Exception) {
                    onError()
                }
            }, ContextCompat.getMainExecutor(ctx))
        }
    )
}
