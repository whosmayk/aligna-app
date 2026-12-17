import XCTest
@testable import Aligna

/// Las mismas pruebas de oro que Android ejecuta en `SharedRulesTest`.
final class SharedGoldenTests: XCTestCase {
    private struct Case: Decodable {
        struct Expected: Decodable { let status: String; let codes: [String] }
        let name: String
        let exercise: String
        let pose: [[Double]]?
    }
    private struct RuleCase: Decodable {
        let name: String
        let exercise: String
        let pose: [[Double]]?
        let expected: Case.Expected
    }
    private struct RepCase: Decodable {
        let name: String
        let exercise: String
        let side: String?
        let pose: [[Double]]
        let expected: Double?
    }

    private func engine() throws -> RuleEngine {
        RuleEngine(rules: try SharedContent.decode(RuleSet.self, "rules/rules.json"))
    }

    private func pose(_ points: [[Double]]) -> Pose {
        points.map { PosePoint(x: $0[0], y: $0[1], z: $0[2], visibility: $0[3]) }
    }

    func testRulesMatchGolden() throws {
        let engine = try engine()
        let cases = try SharedContent.decode([RuleCase].self, "golden/rules.json")
        XCTAssertFalse(cases.isEmpty)
        for c in cases {
            let result = engine.evaluate(c.exercise, c.pose.map(pose))
            XCTAssertEqual(result.issues.map(\.code), c.expected.codes, c.name)
            XCTAssertEqual(result.status.rawValue, c.expected.status, c.name)
        }
    }

    func testRepProgressMatchesGolden() throws {
        let engine = try engine()
        let cases = try SharedContent.decode([RepCase].self, "golden/reps.json")
        XCTAssertFalse(cases.isEmpty)
        for c in cases {
            let side: BodySide? = c.side.map { $0 == "left" ? .left : .right }
            let result = engine.repProgress(c.exercise, pose(c.pose), side: side)
            if let expected = c.expected {
                XCTAssertEqual(result ?? -1, expected, accuracy: 0.02, c.name)
            } else {
                XCTAssertNil(result, c.name)
            }
        }
    }

    func testCatalogAndAnimationsAreBundled() throws {
        let catalog = try SharedContent.decode(Catalog.self, "catalog/exercises.json")
        XCTAssertEqual(catalog.exercises.count, 14)
        for exercise in catalog.exercises {
            XCTAssertNotNil(ExerciseAnimation.load(exercise.id), exercise.id)
        }
    }

    func testRepCounterCountsFullCycles() {
        var counter = RepCounter()
        for progress in [0.0, 0.8, 0.5, 0.2, 0.9, 0.1] { counter.update(progress) }
        XCTAssertEqual(counter.count, 2)
    }
}
