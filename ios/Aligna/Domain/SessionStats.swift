import Foundation

/// Estadísticas de `HistoryViewModel` y racha de `HomeViewModel` en Android.
struct SessionStats: Equatable {
    var total = 0
    var correctReps = 0
    var lastSevenDays = 0

    init(_ sessions: [WorkoutSession], now: Date = .now) {
        total = sessions.count
        correctReps = sessions.reduce(0) { $0 + $1.correctReps }
        let limit = now.addingTimeInterval(-7 * 24 * 3600)
        lastSevenDays = sessions.filter { $0.date >= limit }.count
    }

    /// Días seguidos con sesión hasta hoy; si hoy aún no hay, la racha sigue viva desde ayer.
    static func streak(_ sessions: [WorkoutSession], now: Date = .now, calendar: Calendar = .current) -> Int {
        let days = Set(sessions.map { calendar.startOfDay(for: $0.date) })
        var cursor = calendar.startOfDay(for: now)
        if !days.contains(cursor) { cursor = calendar.date(byAdding: .day, value: -1, to: cursor) ?? cursor }
        var count = 0
        while days.contains(cursor) {
            count += 1
            cursor = calendar.date(byAdding: .day, value: -1, to: cursor) ?? cursor.addingTimeInterval(-86_400)
        }
        return count
    }
}
