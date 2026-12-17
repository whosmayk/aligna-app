import AVFoundation
import MediaPipeTasksVision
import UIKit

/// Captura + MediaPipe. La cámara frontal se prefiere; los fotogramas llegan sin espejar
/// (así izquierda y derecha son las anatómicas) y el espejo se aplica solo al dibujar.
final class CameraPipeline: NSObject, AVCaptureVideoDataOutputSampleBufferDelegate {
    struct Frame {
        let pose: Pose?
        /// Ancho / alto de la imagen analizada.
        let aspect: CGFloat
    }

    let session = AVCaptureSession()
    private(set) var isFront = true
    var onFrame: ((Frame) -> Void)?
    /// Resultados por segundo, una muestra cada segundo.
    var onFPS: ((Int) -> Void)?
    private var results = 0
    private var windowStart = Date()
    private let queue = DispatchQueue(label: "aligna.camera")
    private let output = AVCaptureVideoDataOutput()
    private var detector: LivePoseDetector?
    private var aspect: CGFloat = 0.75
    private var smoother = PoseSmoother()
    private var rotation: AVCaptureDevice.RotationCoordinator?
    private var rotationObservation: NSKeyValueObservation?
    private weak var previewLayer: AVCaptureVideoPreviewLayer?
    private var timer: DispatchSourceTimer?

    /// Devuelve `false` si no hay cámara utilizable.
    @MainActor
    func start(modelURL: URL, preview: AVCaptureVideoPreviewLayer) throws -> Bool {
        let detector = try makeDetector(modelURL)
        #if DEBUG && targetEnvironment(simulator)
        // El simulador no tiene cámara: una foto fija recorre el mismo camino.
        if let path = ProcessInfo.processInfo.environment["ALIGNA_CAMERA_IMAGE"],
           let image = UIImage(contentsOfFile: path) {
            startStill(image, detector: detector)
            return true
        }
        #endif
        guard let device = AVCaptureDevice.default(.builtInWideAngleCamera, for: .video, position: .front)
                ?? AVCaptureDevice.default(for: .video),
              let input = try? AVCaptureDeviceInput(device: device) else { return false }
        isFront = device.position == .front
        session.beginConfiguration()
        session.sessionPreset = .vga640x480
        guard session.canAddInput(input), session.canAddOutput(output) else {
            session.commitConfiguration()
            return false
        }
        session.addInput(input)
        output.videoSettings = [kCVPixelBufferPixelFormatTypeKey as String: kCVPixelFormatType_32BGRA]
        output.alwaysDiscardsLateVideoFrames = true
        output.setSampleBufferDelegate(self, queue: queue)
        session.addOutput(output)
        session.commitConfiguration()

        previewLayer = preview
        let coordinator = AVCaptureDevice.RotationCoordinator(device: device, previewLayer: preview)
        rotation = coordinator
        rotationObservation = coordinator.observe(\.videoRotationAngleForHorizonLevelCapture,
                                                  options: [.initial, .new]) { [weak self] coordinator, _ in
            self?.rotate(capture: coordinator.videoRotationAngleForHorizonLevelCapture,
                         preview: coordinator.videoRotationAngleForHorizonLevelPreview)
        }
        queue.async { [session] in session.startRunning() }
        return true
    }

    func stop() {
        rotationObservation = nil
        queue.async { [self] in
            timer?.cancel()
            timer = nil
            if session.isRunning { session.stopRunning() }
            session.inputs.forEach(session.removeInput)
            session.outputs.forEach(session.removeOutput)
            detector = nil
        }
    }

    /// Cambia a otro modelo sin cerrar la cámara.
    func replaceModel(_ modelURL: URL) throws {
        _ = try makeDetector(modelURL)
    }

    private func makeDetector(_ modelURL: URL) throws -> LivePoseDetector {
        let detector = try LivePoseDetector(modelURL: modelURL) { [weak self] pose in
            guard let self else { return }
            queue.async {
                self.onFrame?(Frame(pose: self.smoother.smooth(pose), aspect: self.aspect))
                self.tickFPS()
            }
        }
        queue.sync { self.detector = detector }
        return detector
    }

    private func tickFPS() {
        results += 1
        let elapsed = Date().timeIntervalSince(windowStart)
        guard elapsed >= 1 else { return }
        onFPS?(results)
        results = 0
        windowStart = Date()
    }

    private func rotate(capture: CGFloat, preview: CGFloat) {
        if let connection = output.connection(with: .video), connection.isVideoRotationAngleSupported(capture) {
            connection.videoRotationAngle = capture
        }
        DispatchQueue.main.async { [weak self] in
            if let connection = self?.previewLayer?.connection, connection.isVideoRotationAngleSupported(preview) {
                connection.videoRotationAngle = preview
            }
        }
    }

    func captureOutput(_ output: AVCaptureOutput, didOutput sampleBuffer: CMSampleBuffer,
                       from connection: AVCaptureConnection) {
        guard let buffer = CMSampleBufferGetImageBuffer(sampleBuffer),
              let image = try? MPImage(sampleBuffer: sampleBuffer) else { return }
        aspect = CGFloat(CVPixelBufferGetWidth(buffer)) / CGFloat(CVPixelBufferGetHeight(buffer))
        let time = CMSampleBufferGetPresentationTimeStamp(sampleBuffer)
        detector?.detect(image, millis: Int(time.seconds * 1000))
    }

    #if DEBUG && targetEnvironment(simulator)
    private(set) var stillImage: UIImage?

    private func startStill(_ image: UIImage, detector: LivePoseDetector) {
        stillImage = image
        isFront = false
        let timer = DispatchSource.makeTimerSource(queue: queue)
        timer.schedule(deadline: .now(), repeating: .milliseconds(100))
        var millis = 0
        timer.setEventHandler { [weak self] in
            guard let self, let frame = try? MPImage(uiImage: image) else { return }
            aspect = image.size.width / image.size.height
            millis += 100
            detector.detect(frame, millis: millis)
        }
        timer.resume()
        self.timer = timer
    }
    #endif
}
