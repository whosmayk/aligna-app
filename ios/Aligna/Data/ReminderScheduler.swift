import Foundation
import UserNotifications

/// Recordatorio diario como el de Android (`ReminderWorker`): una notificación local a la hora elegida.
protocol NotificationCenterProtocol {
    func requestAuthorization() async -> Bool
    func schedule(_ request: UNNotificationRequest) async throws
    func cancel(identifiers: [String])
}

extension UNUserNotificationCenter: NotificationCenterProtocol {
    func requestAuthorization() async -> Bool {
        (try? await requestAuthorization(options: [.alert, .sound])) ?? false
    }
    func schedule(_ request: UNNotificationRequest) async throws { try await add(request) }
    func cancel(identifiers: [String]) { removePendingNotificationRequests(withIdentifiers: identifiers) }
}

@MainActor
struct ReminderScheduler {
    static let identifier = "aligna_daily_reminder"
    var center: NotificationCenterProtocol = UNUserNotificationCenter.current()
    var defaults: UserDefaults = .standard

    var isOn: Bool { defaults.bool(forKey: "reminder_on") }
    var hour: Int { defaults.object(forKey: "reminder_hour") as? Int ?? 9 }

    /// Devuelve `false` si el usuario no concedió el permiso de notificaciones.
    @discardableResult
    func enable(hour: Int) async -> Bool {
        guard await center.requestAuthorization() else {
            disable()
            return false
        }
        let hour = min(23, max(0, hour))
        let content = UNMutableNotificationContent()
        content.title = L("notif_title")
        content.body = L("notif_text")
        content.sound = .default
        var time = DateComponents()
        time.hour = hour
        let request = UNNotificationRequest(identifier: Self.identifier, content: content,
                                            trigger: UNCalendarNotificationTrigger(dateMatching: time, repeats: true))
        center.cancel(identifiers: [Self.identifier])
        do { try await center.schedule(request) } catch { disable(); return false }
        defaults.set(true, forKey: "reminder_on")
        defaults.set(hour, forKey: "reminder_hour")
        return true
    }

    func disable() {
        center.cancel(identifiers: [Self.identifier])
        defaults.set(false, forKey: "reminder_on")
    }
}
