import XCTest
@testable import Aligna

final class PoseQualityTests: XCTestCase {
    func testOrderAndLighter() {
        XCTAssertEqual(PoseQuality.allCases, [.fast, .balanced, .max])
        XCTAssertEqual(PoseQuality.max.lighter, .balanced)
        XCTAssertEqual(PoseQuality.balanced.lighter, .fast)
        XCTAssertNil(PoseQuality.fast.lighter)
        XCTAssertEqual(PoseQuality.default, .max)
    }

    func testEffectiveUsesCapOnlyWhenLighter() {
        XCTAssertEqual(PoseQuality.effective(.max, cap: .balanced), .balanced)
        XCTAssertEqual(PoseQuality.effective(.fast, cap: .balanced), .fast)
        XCTAssertEqual(PoseQuality.effective(.max, cap: nil), .max)
    }

    func testPrefsChoosingByHandClearsCap() {
        let prefs = PoseQualityPrefs(defaults: UserDefaults(suiteName: "quality-\(UUID().uuidString)")!)
        XCTAssertEqual(prefs.selected, .max)
        prefs.cap = .balanced
        XCTAssertEqual(prefs.effective, .balanced)
        prefs.selected = .max
        XCTAssertNil(prefs.cap)
        XCTAssertEqual(prefs.effective, .max)
    }

    func testModelsMatchAndroid() {
        XCTAssertEqual(PoseQuality.fast.spec.fileName, "pose_landmarker_lite.task")
        XCTAssertEqual(PoseQuality.balanced.spec.sizeBytes, 9_398_198)
        XCTAssertEqual(PoseQuality.max.spec.sha256, PoseModelSpec.heavy.sha256)
        XCTAssertTrue(PoseQuality.fast.spec.url.absoluteString.hasSuffix("pose_landmarker_lite/float16/1/pose_landmarker_lite.task"))
    }

    /// Mismos casos que `QualityTest.kt`: calentamiento de 3 muestras y 5 bajas seguidas.
    func testAdaptiveDowngradeAfterWarmupAndFiveLowSamples() {
        var controller = AdaptiveQualityController(initial: .max)
        for _ in 0..<3 { XCTAssertNil(controller.onFpsSample(5)) }
        for _ in 0..<4 { XCTAssertNil(controller.onFpsSample(5)) }
        XCTAssertEqual(controller.onFpsSample(5), .balanced)
        XCTAssertEqual(controller.current, .balanced)
    }

    func testAdaptiveIgnoresZeroAndRecovers() {
        var controller = AdaptiveQualityController(initial: .max)
        for _ in 0..<3 { _ = controller.onFpsSample(30) }
        for _ in 0..<4 { XCTAssertNil(controller.onFpsSample(5)) }
        XCTAssertNil(controller.onFpsSample(0))
        XCTAssertNil(controller.onFpsSample(30))
        for _ in 0..<4 { XCTAssertNil(controller.onFpsSample(5)) }
        XCTAssertEqual(controller.onFpsSample(5), .balanced)
    }

    func testAdaptiveStopsAtLightest() {
        var controller = AdaptiveQualityController(initial: .fast)
        for _ in 0..<20 { XCTAssertNil(controller.onFpsSample(1)) }
    }
}
