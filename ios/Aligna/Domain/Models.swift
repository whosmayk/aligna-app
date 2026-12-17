import Foundation

enum TrainingMode: String, CaseIterable, Codable {
    case rehab = "REHABILITACION"
    case training = "ENTRENAMIENTO"
}

struct ExerciseText: Decodable, Hashable {
    let name: String
    let description: String
    let keyPoints: [String]
    let errors: [String]
}

struct Exercise: Decodable, Identifiable, Hashable {
    let id: String
    let mode: TrainingMode
    let zone: String
    let level: Int
    let i18n: [String: ExerciseText]

    func text(_ language: String) -> ExerciseText { i18n[language] ?? i18n["en"]! }
}

struct Catalog: Decodable {
    let zones: [String: [String: String]]
    let exercises: [Exercise]

    func exercise(_ id: String) -> Exercise? { exercises.first { $0.id == id } }
    func zone(_ zone: String, _ language: String) -> String { zones[zone]?[language] ?? zone }
}

/// Mismos campos que `usuarios/{uid}/sesiones/{sessionId}` en Firestore.
struct WorkoutSession: Identifiable, Hashable {
    var id = UUID().uuidString
    let exerciseId: String
    let date: Date
    let correctReps: Int
    let totalReps: Int
    let painOrEffort: Int?
}

struct WeeklyPlan: Equatable {
    var name = ""
    var exerciseIds: [String] = []
    /// 1 = domingo, igual que Android y `Calendar.component(.weekday)`.
    var days: Set<Int> = []
    /// Milisegundos desde 1970; gana el más reciente al sincronizar.
    var updatedAt: Int64 = 0
}

enum Millis {
    static func now() -> Int64 { Int64((Date().timeIntervalSince1970 * 1000).rounded()) }
    static func date(_ value: Int64) -> Date { Date(timeIntervalSince1970: Double(value) / 1000) }
    static func value(_ date: Date) -> Int64 { Int64((date.timeIntervalSince1970 * 1000).rounded()) }
}
