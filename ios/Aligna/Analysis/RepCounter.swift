/// Contador con histéresis, igual que `RepCounter.kt`.
struct RepCounter {
    var highBand = 0.7
    var lowBand = 0.3
    private(set) var count = 0
    private var wasDown = false

    @discardableResult
    mutating func update(_ progress: Double?) -> Int {
        guard let progress else { wasDown = false; return count }
        if !wasDown && progress >= highBand { wasDown = true }
        if wasDown && progress <= lowBand { wasDown = false; count += 1 }
        return count
    }
}
