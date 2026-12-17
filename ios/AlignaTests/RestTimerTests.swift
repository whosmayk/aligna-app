import XCTest
@testable import Aligna

final class RestTimerTests: XCTestCase {
    func testClampsDuration() {
        XCTAssertEqual(RestTimer(seconds: 1).total, 5)
        XCTAssertEqual(RestTimer(seconds: 9_999).total, 600)
    }

    func testTicksToZeroAndFinishes() {
        var timer = RestTimer(seconds: 5)
        for _ in 0..<4 { timer.tick() }
        XCTAssertFalse(timer.isFinished)
        timer.tick()
        XCTAssertTrue(timer.isFinished)
        timer.tick()
        XCTAssertEqual(timer.left, 0)
        XCTAssertEqual(timer.fraction, 0)
    }

    func testAddThirtyRespectsCap() {
        var timer = RestTimer(seconds: 60)
        timer.addThirty()
        XCTAssertEqual(timer.left, 90)
        XCTAssertEqual(timer.total, 90)
        var long = RestTimer(seconds: 590)
        long.addThirty()
        XCTAssertEqual(long.total, 600)
        XCTAssertEqual(long.left, 600)
        long.addThirty()
        XCTAssertEqual(long.left, 600)
    }
}
