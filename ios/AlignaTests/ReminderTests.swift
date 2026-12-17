import UserNotifications
import XCTest
@testable import Aligna

private final class FakeCenter: NotificationCenterProtocol {
    var granted = true
    var scheduled: [UNNotificationRequest] = []
    var cancelled: [String] = []
    func requestAuthorization() async -> Bool { granted }
    func schedule(_ request: UNNotificationRequest) async throws { scheduled.append(request) }
    func cancel(identifiers: [String]) { cancelled += identifiers }
}

@MainActor
final class ReminderTests: XCTestCase {
    private func scheduler(_ center: FakeCenter) -> ReminderScheduler {
        let defaults = UserDefaults(suiteName: "reminder-tests-\(UUID().uuidString)")!
        return ReminderScheduler(center: center, defaults: defaults)
    }

    func testEnableSchedulesDailyAtHour() async throws {
        let center = FakeCenter()
        let reminder = scheduler(center)
        let ok = await reminder.enable(hour: 7)
        XCTAssertTrue(ok)
        let trigger = try XCTUnwrap(center.scheduled.first?.trigger as? UNCalendarNotificationTrigger)
        XCTAssertTrue(trigger.repeats)
        XCTAssertEqual(trigger.dateComponents.hour, 7)
        XCTAssertTrue(reminder.isOn)
        XCTAssertEqual(reminder.hour, 7)
    }

    func testDeniedPermissionLeavesItOff() async {
        let center = FakeCenter()
        center.granted = false
        let reminder = scheduler(center)
        let ok = await reminder.enable(hour: 9)
        XCTAssertFalse(ok)
        XCTAssertTrue(center.scheduled.isEmpty)
        XCTAssertFalse(reminder.isOn)
    }

    func testDisableCancels() async {
        let center = FakeCenter()
        let reminder = scheduler(center)
        _ = await reminder.enable(hour: 9)
        reminder.disable()
        XCTAssertFalse(reminder.isOn)
        XCTAssertTrue(center.cancelled.contains(ReminderScheduler.identifier))
    }
}
