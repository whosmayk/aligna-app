import XCTest
@testable import Aligna

/// Spike de MediaPipe heavy. Se omite si no se indican modelo e imagen:
/// `TEST_RUNNER_POSE_MODEL=… TEST_RUNNER_POSE_IMAGE=… xcodebuild test …`
final class PoseSpikeTests: XCTestCase {
    func testHeavyModelFindsAPersonInAPhoto() throws {
        let environment = ProcessInfo.processInfo.environment
        guard let model = environment["POSE_MODEL"], let path = environment["POSE_IMAGE"] else {
            throw XCTSkip("Sin POSE_MODEL / POSE_IMAGE")
        }
        XCTAssertTrue(PoseModelSpec.heavy.matches(try Data(contentsOf: URL(fileURLWithPath: model))))
        let image = try XCTUnwrap(UIImage(contentsOfFile: path))
        let detector = try PoseDetector(modelURL: URL(fileURLWithPath: model))
        var pose: Pose?
        let clock = ContinuousClock()
        let times = try (0..<10).map { _ in try clock.measure { pose = try detector.detect(image) } }
        XCTAssertEqual(pose?.count, 33)
        print("POSE_SPIKE landmarks=\(pose?.count ?? 0) torsoLean=\(pose?.torsoLean ?? -1) median=\(times.sorted()[5])")
    }
}
