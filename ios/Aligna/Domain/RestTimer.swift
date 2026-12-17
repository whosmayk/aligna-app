import Foundation

/// Cuenta atrás del descanso, con los mismos límites que Android (5 a 600 s, +30 s hasta 600).
struct RestTimer: Equatable {
    static let maxSeconds = 600
    private(set) var total: Int
    private(set) var left: Int

    init(seconds: Int) {
        total = min(Self.maxSeconds, max(5, seconds))
        left = total
    }

    var fraction: Double { total > 0 ? min(1, max(0, Double(left) / Double(total))) : 0 }
    var isFinished: Bool { left <= 0 }

    mutating func tick() { left = max(0, left - 1) }

    mutating func addThirty() {
        let add = min(30, Self.maxSeconds - left, Self.maxSeconds - total)
        guard add > 0 else { return }
        left += add
        total += add
    }
}

enum RestPrefs {
    static var seconds: Int {
        get { min(600, max(15, UserDefaults.standard.object(forKey: "rest_secs") as? Int ?? 60)) }
        set { UserDefaults.standard.set(min(600, max(15, newValue)), forKey: "rest_secs") }
    }
}
