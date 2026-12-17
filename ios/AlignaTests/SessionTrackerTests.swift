import XCTest
@testable import Aligna

final class SessionTrackerTests: XCTestCase {
    private func engine() throws -> RuleEngine {
        RuleEngine(rules: try SharedContent.decode(RuleSet.self, "rules/rules.json"))
    }

    func testNoPersonDoesNotCount() throws {
        var tracker = SessionTracker(exerciseId: "squat", engine: try engine())
        let evaluation = tracker.update(nil)
        XCTAssertEqual(evaluation.issues.first?.textKey, "rule_no_person")
        XCTAssertEqual(tracker.reps, 0)
    }

    func testSmootherMixesVisiblePointsOnly() {
        var smoother = PoseSmoother(alpha: 0.5)
        _ = smoother.smooth([PosePoint(x: 0, y: 0), PosePoint(x: 0, y: 0, visibility: 0.1)])
        let pose = smoother.smooth([PosePoint(x: 1, y: 1), PosePoint(x: 1, y: 1)])!
        XCTAssertEqual(pose[0].x, 0.5, accuracy: 1e-9)
        XCTAssertEqual(pose[1].x, 1, accuracy: 1e-9)
    }

    /// El recorte centra la imagen y el espejo solo invierte el eje horizontal.
    func testOverlayProjection() {
        let size = CGSize(width: 300, height: 800)
        let point = PoseOverlay.project(x: 0.25, y: 0.5, in: size, imageAspect: 0.75, mirrored: false)
        XCTAssertEqual(point.x, -150 + 0.25 * 600, accuracy: 1e-6)
        XCTAssertEqual(point.y, 400, accuracy: 1e-6)
        let mirrored = PoseOverlay.project(x: 0.25, y: 0.5, in: size, imageAspect: 0.75, mirrored: true)
        XCTAssertEqual(mirrored.x, size.width - point.x, accuracy: 1e-6)
    }
}
