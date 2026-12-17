import MediaPipeTasksVision
import UIKit

/// MediaPipe Pose Landmarker sobre una foto (prueba técnica y tests).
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
        return Pose(result: result)
    }
}

extension Array where Element == PosePoint {
    init?(result: PoseLandmarkerResult) {
        guard let points = result.landmarks.first else { return nil }
        let world = result.worldLandmarks.first
        self = points.enumerated().map { i, p in
            PosePoint(x: Double(p.x), y: Double(p.y), z: Double(p.z),
                      visibility: Double(p.visibility ?? p.presence ?? 0),
                      world: world.map { SIMD3(Double($0[i].x), Double($0[i].y), Double($0[i].z)) })
        }
    }
}
