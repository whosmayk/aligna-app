import AVFoundation
import SwiftUI

@Observable @MainActor
final class CameraSessionModel {
    enum State: Equatable { case loading, running, denied, cameraError, aiError }

    var state = State.loading
    var pose: Pose?
    var aspect: CGFloat = 0.75
    var evaluation: Evaluation?
    var reps = 0
    var rest: RestTimer?
    var voiceOn = true
    /// Aviso temporal cuando la app baja sola a un modelo más ligero.
    var fallbackNotice = false
    private let qualityPrefs = PoseQualityPrefs()
    private var adaptive = AdaptiveQualityController(initial: .default)
    private var downgrading = false
    let voice = VoiceCoach()
    let pipeline = CameraPipeline()
    let preview: AVCaptureVideoPreviewLayer
    private var tracker: SessionTracker?
    private var previousCodes: Set<String> = []

    init() {
        preview = AVCaptureVideoPreviewLayer(session: pipeline.session)
        preview.videoGravity = .resizeAspectFill
    }

    func start(exerciseId: String, engine: RuleEngine) async {
        if tracker == nil { tracker = SessionTracker(exerciseId: exerciseId, engine: engine) }
        #if targetEnvironment(simulator)
        let needsPermission = false
        #else
        let needsPermission = true
        #endif
        if needsPermission, !(await AVCaptureDevice.requestAccess(for: .video)) {
            state = .denied
            return
        }
        voice.start()
        voice.say(L("voice_welcome"), key: "welcome", minInterval: 0)
        pipeline.onFrame = { [weak self] frame in
            Task { @MainActor in self?.apply(frame) }
        }
        pipeline.onFPS = { [weak self] fps in
            Task { @MainActor in self?.sampleFPS(fps) }
        }
        let quality = qualityPrefs.effective
        adaptive.reset(quality)
        do {
            let model = try await ensureModel(quality)
            // La pantalla pudo cerrarse durante la descarga.
            guard !Task.isCancelled else { return }
            state = try pipeline.start(modelURL: model.url, preview: preview) ? .running : .cameraError
            if model.quality != quality { adaptive.reset(model.quality) }
        } catch {
            state = .aiError
        }
    }

    /// El modelo pedido; sin red, el más ligero que ya esté descargado y validado.
    private func ensureModel(_ quality: PoseQuality) async throws -> (url: URL, quality: PoseQuality) {
        let store = PoseModelStore()
        do {
            return (try await store.ensure(quality.spec), quality)
        } catch {
            var lighter = quality.lighter
            while let candidate = lighter {
                if let url = store.cached(candidate.spec) { return (url, candidate) }
                lighter = candidate.lighter
            }
            throw error
        }
    }

    /// Si los FPS se mantienen bajos, baja un nivel y recuerda el tope.
    private func sampleFPS(_ fps: Int) {
        guard state == .running, !downgrading, let lighter = adaptive.onFpsSample(fps) else { return }
        downgrading = true
        Task {
            defer { downgrading = false }
            guard let url = try? await PoseModelStore().ensure(lighter.spec) else { return }
            let pipeline = pipeline
            let swapped = await Task.detached { (try? pipeline.replaceModel(url)) != nil }.value
            guard swapped else { return }
            qualityPrefs.cap = lighter
            fallbackNotice = true
            try? await Task.sleep(for: .seconds(4))
            fallbackNotice = false
        }
    }

    func stop() {
        pipeline.stop()
        voice.stop()
    }

    func setVoice(_ on: Bool) {
        voiceOn = on
        voice.enabled = on
    }

    func startRest() {
        rest = RestTimer(seconds: RestPrefs.seconds)
        // Corta las correcciones en curso antes de avisar del descanso.
        voice.cancel()
        previousCodes = []
        voice.say(L("voice_rest"), key: "rest", minInterval: 0, flush: true)
    }

    func tickRest() {
        guard rest != nil else { return }
        rest?.tick()
        if rest?.isFinished == true { endRest() }
    }

    func endRest() {
        rest = nil
        previousCodes = []
        voice.say(L("voice_go"), key: "go", minInterval: 0)
    }

    private func apply(_ frame: CameraPipeline.Frame) {
        // En el descanso no se evalúa ni se cuenta.
        guard rest == nil else { return }
        pose = frame.pose
        aspect = frame.aspect
        let evaluation = tracker?.update(frame.pose)
        self.evaluation = evaluation
        let previousReps = reps
        reps = tracker?.reps ?? 0
        if let evaluation { speak(evaluation) }
        if reps != previousReps { speakMilestone() }
    }

    /// Un aviso grave primero; si no, solo los avisos nuevos.
    private func speak(_ evaluation: Evaluation) {
        let codes = Set(evaluation.issues.map(\.code))
        let fresh = evaluation.issues.filter { $0.status == .warn && !previousCodes.contains($0.code) }
        previousCodes = codes
        if let bad = evaluation.issues.first(where: { $0.status == .bad }) {
            voice.say(bad.localized, key: bad.code, minInterval: 4)
        } else if let warn = fresh.first {
            voice.say(warn.localized, key: warn.code, minInterval: 6)
        }
    }

    private func speakMilestone() {
        if reps == 1 {
            voice.say(L("voice_first"), key: "first", minInterval: 0)
        } else if reps > 0 && reps % 5 == 0 {
            voice.say(L("voice_milestone", reps), key: "hit\(reps)", minInterval: 0)
        }
    }
}

private struct PreviewLayerView: UIViewRepresentable {
    let layer: AVCaptureVideoPreviewLayer

    final class Host: UIView {
        override func layoutSubviews() {
            super.layoutSubviews()
            layer.sublayers?.forEach { $0.frame = bounds }
        }
    }

    func makeUIView(context: Context) -> Host {
        let view = Host()
        view.layer.addSublayer(layer)
        return view
    }

    func updateUIView(_ view: Host, context: Context) {}
}

struct CameraSessionView: View {
    let exerciseId: String
    @Binding var path: [Route]
    @Environment(AppModel.self) private var model
    @Environment(\.openURL) private var openURL
    @State private var camera = CameraSessionModel()
    @State private var seconds = 0
    @Environment(\.scenePhase) private var scenePhase
    @State private var showDemo = true

    private var color: Color {
        switch camera.evaluation?.status {
        case .bad: .red
        case .warn: .orange
        default: .green
        }
    }

    var body: some View {
        Group {
            switch camera.state {
            case .denied:
                unavailable(L("cam_permission_title"), L("cam_permission_body")) {
                    Button(L("cam_grant")) { openURL(URL(string: UIApplication.openSettingsURLString)!) }
                }
            case .cameraError:
                unavailable(L("camera_unavailable"), L("camera_unavailable_hint")) {}
            case .aiError:
                unavailable(L("camera_ai_unavailable"), L("camera_unavailable_hint")) {}
            case .loading, .running:
                if camera.rest != nil {
                    restView
                } else {
                    GeometryReader { proxy in
                        if proxy.size.width > proxy.size.height {
                            HStack(spacing: 0) { viewer; panel.frame(width: proxy.size.width * 0.36) }
                        } else {
                            VStack(spacing: 0) { viewer; panel }
                        }
                    }
                }
            }
        }
        .navigationTitle(L("session_camera_ai"))
        .navigationBarTitleDisplayMode(.inline)
        .toolbar(.hidden, for: .tabBar)
        .task { await camera.start(exerciseId: exerciseId, engine: model.engine) }
        .task {
            while !Task.isCancelled {
                try? await Task.sleep(for: .seconds(1))
                guard camera.state == .running else { continue }
                if camera.rest == nil { seconds += 1 } else { camera.tickRest() }
            }
        }
        .onChange(of: scenePhase) { if scenePhase != .active { camera.voice.cancel() } }
        .onAppear { UIApplication.shared.isIdleTimerDisabled = true }
        .onDisappear {
            UIApplication.shared.isIdleTimerDisabled = false
            camera.stop()
        }
    }

    private var viewer: some View {
        ZStack {
            Color.black
            PreviewLayerView(layer: camera.preview)
            #if DEBUG && targetEnvironment(simulator)
            if let image = camera.pipeline.stillImage {
                Color.clear.overlay { Image(uiImage: image).resizable().scaledToFill() }.clipped()
            }
            #endif
            PoseOverlay(pose: camera.pose, color: color, mirrored: camera.pipeline.isFront,
                        imageAspect: camera.aspect)
            if camera.state == .loading { ProgressView().tint(.white).controlSize(.large) }
            if camera.fallbackNotice {
                Text(L("pose_quality_fallback"))
                    .font(.footnote).foregroundStyle(.white)
                    .padding(8).background(.black.opacity(0.72), in: .rect(cornerRadius: 8))
                    .padding(.top, 12).frame(maxHeight: .infinity, alignment: .top)
            }
        }
        .clipped()
        .overlay(alignment: .topTrailing) {
            if showDemo {
                ExerciseDemoView(exerciseId: exerciseId, name: L("chip_demo"))
                    .frame(width: 130, height: 130)
                    .background(.background, in: .rect(cornerRadius: 12))
                    .padding(10)
            }
        }
        .overlay(alignment: .bottom) {
            if let evaluation = camera.evaluation {
                Text(feedback(evaluation))
                    .font(.headline)
                    .multilineTextAlignment(.center)
                    .foregroundStyle(.white)
                    .padding(.horizontal, 16).padding(.vertical, 10)
                    .background(.black.opacity(0.72), in: .capsule)
                    .overlay { Capsule().stroke(color) }
                    .padding(12)
            }
        }
    }

    private var panel: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                VStack(alignment: .leading) {
                    Text(exerciseId == "plank" ? L("session_plank_time") : L("reps_ia_count", camera.reps))
                        .font(.title.bold())
                    Text(Duration.seconds(seconds), format: .time(pattern: .minuteSecond(padMinuteToLength: 2)))
                        .foregroundStyle(.secondary).monospacedDigit()
                }
                Spacer()
                Button(L("action_finish")) { path.append(.summary(exerciseId, camera.reps)) }
                    .buttonStyle(.borderedProminent)
            }
            Button(L("session_rest")) { camera.startRest() }
                .buttonStyle(.bordered)
            Toggle(camera.voice.engineOK ? L("chip_voice") : L("voice_nd"),
                   isOn: Binding(get: { camera.voiceOn && camera.voice.engineOK }, set: { camera.setVoice($0) }))
                .disabled(!camera.voice.engineOK)
            Toggle(L("chip_demo"), isOn: $showDemo)
            if let count = camera.evaluation?.issues.count, count > 1 {
                Text(L("issues_count", count)).font(.footnote).foregroundStyle(.secondary)
            }
        }
        .padding()
    }

    private var restView: some View {
        let rest = camera.rest ?? RestTimer(seconds: 5)
        return VStack(spacing: 20) {
            Text(L("session_rest")).font(.headline).foregroundStyle(.tint)
            ZStack {
                Circle().stroke(.secondary.opacity(0.25), lineWidth: 14)
                Circle().trim(from: 0, to: rest.fraction)
                    .stroke(.tint, style: StrokeStyle(lineWidth: 14, lineCap: .round))
                    .rotationEffect(.degrees(-90))
                Text(Duration.seconds(rest.left), format: .time(pattern: .minuteSecond(padMinuteToLength: 2)))
                    .font(.system(size: 52, weight: .bold)).monospacedDigit()
            }
            .frame(width: 240, height: 240)
            .animation(.linear(duration: 1), value: rest.left)
            HStack {
                Button(L("rest_add_30")) { camera.rest?.addThirty() }.buttonStyle(.bordered)
                Button(L("rest_continue")) { camera.endRest() }.buttonStyle(.borderedProminent)
            }
            Button(L("action_finish_exercise")) { path.append(.summary(exerciseId, camera.reps)) }
        }
        .padding()
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }

    private func feedback(_ evaluation: Evaluation) -> String {
        evaluation.issues.first?.localized ?? L("banner_ok")
    }

    private func unavailable(_ title: String, _ text: String,
                             @ViewBuilder actions: () -> some View) -> some View {
        ContentUnavailableView {
            Label(title, systemImage: "camera")
        } description: {
            Text(text)
        } actions: {
            actions()
            Button(L("session_manual_btn")) {
                if !path.isEmpty { path.removeLast() }
                path.append(.liveSession(exerciseId))
            }
        }
    }
}
