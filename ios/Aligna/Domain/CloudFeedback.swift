import Foundation

/// Resultado de guardar en la nube: `queued` = guardado en el teléfono, se subirá solo.
enum SyncResult { case synced, queued }

struct ContactMessage: Identifiable, Equatable {
    let id: String
    let text: String
    let date: Date
}

/// Mensajes de contacto y valoración (`mensajes_contacto` y `valoraciones`, como Android).
@MainActor
protocol CloudFeedback {
    func saveMessage(_ text: String, uid: String) async -> SyncResult
    func myMessages(uid: String) async -> [ContactMessage]
    func deleteMessage(_ id: String, uid: String) async -> Bool
    func saveRating(_ stars: Int, uid: String) async -> SyncResult
    func myRating(uid: String) async -> Int?
}

enum FeedbackRules {
    static let maxMessageLength = 1_000

    static func clean(_ text: String) -> String? {
        let trimmed = text.trimmingCharacters(in: .whitespacesAndNewlines)
        return trimmed.isEmpty ? nil : String(trimmed.prefix(maxMessageLength))
    }

    static func clamp(stars: Int) -> Int { min(5, max(1, stars)) }
}
