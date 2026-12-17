import MediaPipeTasksVision
import UIKit

/// Envoltura mínima de MediaPipe Pose Landmarker (modo imagen).
/// La sesión con cámara usará `.liveStream` en la siguiente fase.
final class PoseDetector {
    private let landmarker: PoseLandmarker

    init(modelURL: URL) throws {
        var options = PoseLandmarkerOptions()
        options.baseOptions.modelAssetPath = modelURL.path
        options.runningMode = .image
        options.numPoses = 1
        landmarker = try PoseLandmarker(options: options)
    }

    func detect(_ image: UIImage) throws -> Pose? {
        let result = try landmarker.detect(image: MPImage(uiImage: image))
        guard let points = result.landmarks.first else { return nil }
        let world = result.worldLandmarks.first
        return points.enumerated().map { i, p in
            PosePoint(x: Double(p.x), y: Double(p.y), z: Double(p.z), visibility: p.visibility.map(Double.init) ?? 1,
                      world: world.map { SIMD3(Double($0[i].x), Double($0[i].y), Double($0[i].z)) })
        }
    }
}
