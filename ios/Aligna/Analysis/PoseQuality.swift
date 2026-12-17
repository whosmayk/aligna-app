import Foundation

/// Calidad de la pose, de menor a mayor coste (igual que `PoseQuality.kt`).
enum PoseQuality: String, CaseIterable {
    case fast, balanced, max

    static let `default` = PoseQuality.max

    var spec: PoseModelSpec {
        switch self {
        case .fast: .lite
        case .balanced: .full
        case .max: .heavy
        }
    }

    /// Siguiente modelo más ligero, o nil si ya es el más ligero.
    var lighter: PoseQuality? {
        Self.allCases.firstIndex(of: self).flatMap { $0 > 0 ? Self.allCases[$0 - 1] : nil }
    }

    /// La elegida, limitada por el tope que dejó un respaldo automático.
    static func effective(_ selected: PoseQuality, cap: PoseQuality?) -> PoseQuality {
        guard let cap, let c = allCases.firstIndex(of: cap), let s = allCases.firstIndex(of: selected), c < s else {
            return selected
        }
        return cap
    }

    var titleKey: String {
        switch self {
        case .fast: "pose_quality_fast"
        case .balanced: "pose_quality_balanced"
        case .max: "pose_quality_max"
        }
    }
}

struct PoseQualityPrefs {
    var defaults: UserDefaults = .standard

    var selected: PoseQuality {
        get { defaults.string(forKey: "pose_quality").flatMap(PoseQuality.init) ?? .default }
        // Elegir a mano limpia el tope.
        nonmutating set {
            defaults.set(newValue.rawValue, forKey: "pose_quality")
            defaults.removeObject(forKey: "pose_quality_cap")
        }
    }

    /// Tope impuesto por un respaldo automático.
    var cap: PoseQuality? {
        get { defaults.string(forKey: "pose_quality_cap").flatMap(PoseQuality.init) }
        nonmutating set {
            if let newValue { defaults.set(newValue.rawValue, forKey: "pose_quality_cap") }
            else { defaults.removeObject(forKey: "pose_quality_cap") }
        }
    }

    var effective: PoseQuality { PoseQuality.effective(selected, cap: cap) }
}

/// Decide cuándo bajar a un modelo más ligero, como `AdaptiveQualityController.kt`:
/// tras el calentamiento, varias muestras seguidas de FPS bajos. FPS 0 = sin imagen, no cuenta.
struct AdaptiveQualityController {
    private(set) var current: PoseQuality
    var minFps = 12
    var lowSamplesNeeded = 5
    var warmupSamples = 3
    private var seen = 0
    private var low = 0

    init(initial: PoseQuality) { current = initial }

    mutating func onFpsSample(_ fps: Int) -> PoseQuality? {
        guard fps > 0 else { return nil }
        seen += 1
        guard seen > warmupSamples else { return nil }
        low = fps < minFps ? low + 1 : 0
        guard low >= lowSamplesNeeded, let next = current.lighter else { return nil }
        reset(next)
        return next
    }

    mutating func reset(_ quality: PoseQuality) {
        current = quality
        seen = 0
        low = 0
    }
}
