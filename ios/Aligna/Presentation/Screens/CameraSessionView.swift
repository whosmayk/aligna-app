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
    var voiceOn = true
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
        do {
            let model = try await PoseModelStore().ensure(.heavy)
            // La pantalla pudo cerrarse durante la descarga.
            guard !Task.isCancelled else { return }
            state = try pipeline.start(modelURL: model, preview: preview) ? .running : .cameraError
        } catch {
            state = .aiError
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

    private func apply(_ frame: CameraPipeline.Frame) {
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
                GeometryReader { proxy in
                    if proxy.size.width > proxy.size.height {
                        HStack(spacing: 0) { viewer; panel.frame(width: proxy.size.width * 0.36) }
                    } else {
                        VStack(spacing: 0) { viewer; panel }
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
                if camera.state == .running { seconds += 1 }
            }
        }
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
