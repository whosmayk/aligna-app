import Foundation
import MediaPipeTasksVision

/// MediaPipe en modo `liveStream`. `onPose` llega desde un hilo de MediaPipe.
final class LivePoseDetector {
    private let landmarker: PoseLandmarker
    private var lastMillis = 0

    init(modelURL: URL, onPose: @escaping @Sendable (Pose?) -> Void) throws {
        var options = PoseLandmarkerOptions()
        options.baseOptions.modelAssetPath = modelURL.path
        options.runningMode = .liveStream
        options.numPoses = 1
        options.liveStreamResultHandler = { result, _ in
            if case .success(let value) = result { onPose(Pose(result: value)) } else { onPose(nil) }
        }
        landmarker = try PoseLandmarker(options: options)
    }

    /// Máximo ~30 fps para ahorrar batería.
    func detect(_ image: MPImage, millis: Int) {
        guard millis - lastMillis >= 33 else { return }
        lastMillis = millis
        try? landmarker.detectAsync(image: image, timestampInMilliseconds: millis)
    }
}
