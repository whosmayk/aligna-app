import CoreGraphics
import Foundation

/// `shared/animations/<id>.json`, el mismo formato que lee Android.
struct ExerciseAnimation: Decodable {
    struct Phase: Decodable { let from: Double; let name: String }

    let id: String
    let view: String
    let viewBox: [Double]
    let floorY: Double
    let durationMs: Double
    let muscles: [String]
    let sides: [String]
    let props: [String]
    let shapes: [[Double]]
    let phases: [Phase]
    let joints: [String]
    let effort: [Double]
    let frames: [[Double]]

    struct Pose {
        let points: [String: CGPoint]
        let effort: Double
        subscript(_ name: String) -> CGPoint { points[name] ?? .zero }
    }

    func pose(at progress: Double) -> Pose {
        let x = (progress - progress.rounded(.down)) * Double(frames.count)
        let i = Int(x) % frames.count, j = (i + 1) % frames.count
        let f = x - x.rounded(.down)
        func mix(_ a: Double, _ b: Double) -> Double { a + (b - a) * f }
        var points: [String: CGPoint] = [:]
        for (k, name) in joints.enumerated() {
            points[name] = CGPoint(x: mix(frames[i][2 * k], frames[j][2 * k]),
                                   y: mix(frames[i][2 * k + 1], frames[j][2 * k + 1]))
        }
        return Pose(points: points, effort: mix(effort[i], effort[j]))
    }

    func phase(at progress: Double) -> String {
        let t = progress - progress.rounded(.down)
        return (phases.last { $0.from <= t } ?? phases[0]).name
    }

    static func load(_ exerciseId: String) -> ExerciseAnimation? {
        try? SharedContent.decode(ExerciseAnimation.self, "animations/\(exerciseId).json")
    }
}
