import FirebaseFirestore
import Foundation

/// Mismo esquema que `CloudRepository.kt`. Sin red el SDK guarda la escritura y la sube solo:
/// si no confirma en unos segundos se informa como `queued` en vez de dar error.
@MainActor
struct FirestoreFeedback: CloudFeedback {
    var timeout: Duration = .seconds(4)
    private var db: Firestore { Firestore.firestore() }

    private func user(_ uid: String) -> DocumentReference { db.collection("usuarios").document(uid) }

    private func now() -> Int { Int(Date().timeIntervalSince1970 * 1000) }

    /// Espera la confirmación del servidor, o `queued` si tarda.
    private func confirmed(_ write: @escaping (@escaping (Error?) -> Void) -> Void) async -> SyncResult {
        await withTaskGroup(of: SyncResult.self) { group in
            group.addTask {
                await withCheckedContinuation { continuation in
                    write { continuation.resume(returning: $0 == nil ? .synced : .queued) }
                }
            }
            group.addTask {
                try? await Task.sleep(for: timeout)
                return .queued
            }
            let first = await group.next() ?? .queued
            group.cancelAll()
            return first
        }
    }

    func saveMessage(_ text: String, uid: String) async -> SyncResult {
        let payload: [String: Any] = ["uid": uid, "text": text, "ts": now()]
        let collection = user(uid).collection("mensajes_contacto")
        return await confirmed { done in collection.addDocument(data: payload, completion: done) }
    }

    func myMessages(uid: String) async -> [ContactMessage] {
        guard let snapshot = try? await user(uid).collection("mensajes_contacto").limit(to: 20).getDocuments() else {
            return []
        }
        return snapshot.documents.map {
            ContactMessage(id: $0.documentID, text: $0.get("text") as? String ?? "",
                           date: Date(timeIntervalSince1970: Double(($0.get("ts") as? NSNumber)?.intValue ?? 0) / 1000))
        }
        .sorted { $0.date > $1.date }
    }

    func deleteMessage(_ id: String, uid: String) async -> Bool {
        (try? await user(uid).collection("mensajes_contacto").document(id).delete()) != nil
    }

    func saveRating(_ stars: Int, uid: String) async -> SyncResult {
        let payload: [String: Any] = ["uid": uid, "stars": stars, "ts": now()]
        let document = user(uid).collection("valoraciones").document("actual")
        return await confirmed { done in document.setData(payload, completion: done) }
    }

    func myRating(uid: String) async -> Int? {
        (try? await user(uid).collection("valoraciones").document("actual").getDocument())
            .flatMap { ($0.get("stars") as? NSNumber)?.intValue }
    }
}

/// Sin Firebase (vista previa): guarda en memoria.
@MainActor
final class LocalFeedback: CloudFeedback {
    private var messages: [ContactMessage] = []
    private var stars: Int?

    func saveMessage(_ text: String, uid: String) async -> SyncResult {
        messages.append(ContactMessage(id: UUID().uuidString, text: text, date: Date()))
        return .synced
    }
    func myMessages(uid: String) async -> [ContactMessage] { messages.sorted { $0.date > $1.date } }
    func deleteMessage(_ id: String, uid: String) async -> Bool {
        messages.removeAll { $0.id == id }
        return true
    }
    func saveRating(_ stars: Int, uid: String) async -> SyncResult {
        self.stars = stars
        return .synced
    }
    func myRating(uid: String) async -> Int? { stars }
}
