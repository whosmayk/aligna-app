import CryptoKit
import Foundation

/// Mismo archivo y verificación que `PoseQuality.kt` en Android.
struct PoseModelSpec {
    let fileName: String
    let url: URL
    let sizeBytes: Int
    let sha256: String

    private static func variant(_ name: String, size: Int, sha256: String) -> PoseModelSpec {
        PoseModelSpec(
            fileName: "pose_landmarker_\(name).task",
            url: URL(string: "https://storage.googleapis.com/mediapipe-models/pose_landmarker/pose_landmarker_\(name)/float16/1/pose_landmarker_\(name).task")!,
            sizeBytes: size, sha256: sha256)
    }

    static let lite = variant("lite", size: 5_777_746,
                              sha256: "59929e1d1ee95287735ddd833b19cf4ac46d29bc7afddbbf6753c459690d574a")
    static let full = variant("full", size: 9_398_198,
                              sha256: "5134a3aad27a58b93da0088d431f366da362b44e3ccfbe3462b3827a839011b1")
    static let heavy = variant("heavy", size: 30_664_242,
                               sha256: "64437af838a65d18e5ba7a0d39b465540069bc8aae8308de3e318aad31fcbc7b")

    func matches(_ data: Data) -> Bool {
        data.count == sizeBytes &&
            SHA256.hash(data: data).map { String(format: "%02x", $0) }.joined() == sha256
    }
}

struct PoseModelStore {
    var directory = URL.applicationSupportDirectory.appendingPathComponent("models")

    /// El modelo ya validado en disco, sin descargar.
    func cached(_ spec: PoseModelSpec) -> URL? {
        let target = directory.appendingPathComponent(spec.fileName)
        guard let data = try? Data(contentsOf: target), spec.matches(data) else { return nil }
        return target
    }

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
