import XCTest
@testable import Aligna

@MainActor
final class FeedbackTests: XCTestCase {
    func testCleanTrimsAndLimits() {
        XCTAssertNil(FeedbackRules.clean("  \n "))
        XCTAssertEqual(FeedbackRules.clean("  hola "), "hola")
        XCTAssertEqual(FeedbackRules.clean(String(repeating: "a", count: 5_000))?.count, 1_000)
    }

    func testStarsAreClamped() {
        XCTAssertEqual(FeedbackRules.clamp(stars: 0), 1)
        XCTAssertEqual(FeedbackRules.clamp(stars: 9), 5)
        XCTAssertEqual(FeedbackRules.clamp(stars: 3), 3)
    }

    func testLocalFeedbackRoundTrip() async {
        let local = LocalFeedback()
        _ = await local.saveMessage("uno", uid: "u")
        _ = await local.saveMessage("dos", uid: "u")
        var all = await local.myMessages(uid: "u")
        XCTAssertEqual(all.count, 2)
        let deleted = await local.deleteMessage(all[0].id, uid: "u")
        XCTAssertTrue(deleted)
        all = await local.myMessages(uid: "u")
        XCTAssertEqual(all.count, 1)
        let none = await local.myRating(uid: "u")
        XCTAssertNil(none)
        _ = await local.saveRating(4, uid: "u")
        let four = await local.myRating(uid: "u")
        XCTAssertEqual(four, 4)
    }
}
