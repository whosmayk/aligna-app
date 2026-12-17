import XCTest
@testable import Aligna

final class SessionStatsTests: XCTestCase {
    private var calendar: Calendar {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "America/Mexico_City")!
        return calendar
    }

    private func session(daysAgo: Int, hour: Int = 10, reps: Int = 5, now: Date) -> WorkoutSession {
        let day = calendar.date(byAdding: .day, value: -daysAgo, to: calendar.startOfDay(for: now))!
        return WorkoutSession(exerciseId: "squat", date: calendar.date(byAdding: .hour, value: hour, to: day)!,
                              correctReps: reps, totalReps: reps, painOrEffort: nil)
    }

    func testStreakCountsBackFromTodayOrYesterday() {
        let now = calendar.date(from: DateComponents(year: 2026, month: 12, day: 17, hour: 12))!
        let withToday = [0, 1, 2, 4].map { session(daysAgo: $0, now: now) }
        XCTAssertEqual(SessionStats.streak(withToday, now: now, calendar: calendar), 3)
        let onlyYesterday = [1, 2].map { session(daysAgo: $0, now: now) }
        XCTAssertEqual(SessionStats.streak(onlyYesterday, now: now, calendar: calendar), 2)
        XCTAssertEqual(SessionStats.streak([session(daysAgo: 2, now: now)], now: now, calendar: calendar), 0)
        XCTAssertEqual(SessionStats.streak([], now: now, calendar: calendar), 0)
    }

    func testTwoSessionsSameDayCountOnce() {
        let now = calendar.date(from: DateComponents(year: 2026, month: 12, day: 17, hour: 12))!
        let sessions = [session(daysAgo: 0, hour: 8, now: now), session(daysAgo: 0, hour: 9, now: now)]
        XCTAssertEqual(SessionStats.streak(sessions, now: now, calendar: calendar), 1)
    }

    func testTotals() {
        let now = Date()
        let stats = SessionStats([session(daysAgo: 0, reps: 4, now: now), session(daysAgo: 10, reps: 6, now: now)], now: now)
        XCTAssertEqual(stats, SessionStats([session(daysAgo: 0, reps: 4, now: now), session(daysAgo: 10, reps: 6, now: now)], now: now))
        XCTAssertEqual(stats.total, 2)
        XCTAssertEqual(stats.correctReps, 10)
        XCTAssertEqual(stats.lastSevenDays, 1)
    }
}
