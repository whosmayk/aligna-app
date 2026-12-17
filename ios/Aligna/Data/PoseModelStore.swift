import CryptoKit
import Foundation

/// Mismo archivo y verificación que `PoseQuality.kt` en Android.
struct PoseModelSpec {
    let fileName: String
    let url: URL
    let sizeBytes: Int
    let sha256: String

    static let heavy = PoseModelSpec(
        fileName: "pose_landmarker_heavy.task",
        url: URL(string: "https://storage.googleapis.com/mediapipe-models/pose_landmarker/pose_landmarker_heavy/float16/1/pose_landmarker_heavy.task")!,
        sizeBytes: 30_664_242,
        sha256: "64437af838a65d18e5ba7a0d39b465540069bc8aae8308de3e318aad31fcbc7b"
    )

    func matches(_ data: Data) -> Bool {
        data.count == sizeBytes &&
            SHA256.hash(data: data).map { String(format: "%02x", $0) }.joined() == sha256
    }
}

struct PoseModelStore {
    var directory = URL.applicationSupportDirectory.appendingPathComponent("models")

    /// Devuelve el modelo en disco, descargándolo y validándolo la primera vez.
    func ensure(_ spec: PoseModelSpec) async throws -> URL {
        let target = directory.appendingPathComponent(spec.fileName)
        if let cached = try? Data(contentsOf: target), spec.matches(cached) { return target }
        let (data, _) = try await URLSession.shared.data(from: spec.url)
        guard spec.matches(data) else { throw CocoaError(.fileReadCorruptFile) }
        try FileManager.default.createDirectory(at: directory, withIntermediateDirectories: true)
        try data.write(to: target, options: .atomic)
        return target
    }
}
