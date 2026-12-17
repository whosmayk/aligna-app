import XCTest
@testable import Aligna

@MainActor
final class VoiceCoachTests: XCTestCase {
    private var clock = Date(timeIntervalSince1970: 1_000)
    private var spoken: [String] = []

    private func coach() -> VoiceCoach {
        VoiceCoach(now: { self.clock }, speaker: { text, _ in self.spoken.append(text) })
    }

    func testSameKeyIsThrottled() {
        let coach = coach()
        coach.say("a", key: "k", minInterval: 4)
        clock += 2
        coach.say("a", key: "k", minInterval: 4)
        clock += 3
        coach.say("a", key: "k", minInterval: 4)
        XCTAssertEqual(spoken, ["a", "a"])
    }

    func testAnyMessageNeedsOnePointFiveSeconds() {
        let coach = coach()
        coach.say("a", key: "x", minInterval: 0)
        clock += 1
        coach.say("b", key: "y", minInterval: 0)
        clock += 1
        coach.say("c", key: "z", minInterval: 0)
        XCTAssertEqual(spoken, ["a", "c"])
    }

    func testCancelStopsSpeechAndAllowsNextMessageAtOnce() {
        var cancelled = 0
        let coach = VoiceCoach(now: { self.clock }, speaker: { text, _ in self.spoken.append(text) },
                               canceler: { cancelled += 1 })
        coach.say("corrección", key: "a", minInterval: 0)
        coach.cancel()
        coach.say("descanso", key: "rest", minInterval: 0, flush: true)
        XCTAssertEqual(cancelled, 1)
        XCTAssertEqual(spoken, ["corrección", "descanso"])
    }

    func testDisabledSaysNothing() {
        let coach = coach()
        coach.enabled = false
        coach.say("a")
        XCTAssertTrue(spoken.isEmpty)
    }

    func testVoiceExistsForSupportedLanguages() {
        XCTAssertNotNil(VoiceCoach.voice(for: "es"))
        XCTAssertNotNil(VoiceCoach.voice(for: "en"))
    }
}
