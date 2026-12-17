import FirebaseFirestore
import Foundation

/// Mismas colecciones y campos que `AccountSyncRepository.kt`:
/// `usuarios/{uid}/sesiones/{id}`, `planes/activo` y `preferencias/actuales`.
/// De las preferencias solo toca `mode` y `updatedAt`: idioma y tema de Android no se pisan.
@MainActor
final class FirestoreAccountSync: AccountSync {
    private var paused: String?
    private var db: Firestore { Firestore.firestore() }

    func pause(uid: String?) { paused = uid }

    private func user(_ uid: String) -> DocumentReference { db.collection("usuarios").document(uid) }

    func push(session: WorkoutSession, uid: String) {
        guard uid != paused else { return }
        user(uid).collection("sesiones").document(session.id).setData(Self.fields(session))
    }

    func push(plan: WeeklyPlan, uid: String) {
        guard uid != paused else { return }
        user(uid).collection("planes").document("activo").setData(Self.fields(plan))
    }

    func push(settings: AccountSettings, uid: String) {
        guard uid != paused else { return }
        user(uid).collection("preferencias").document("actuales").setData(Self.fields(settings), merge: true)
    }

    func sync(uid: String, sessions: [WorkoutSession], plan: WeeklyPlan?,
              settings: AccountSettings) async throws -> SyncPull {
        guard uid != paused else { return SyncPull() }
        var pull = SyncPull()
        pull.sessions = try await syncSessions(uid, local: sessions)
        pull.plan = try await syncPlan(uid, local: plan)
        guard uid != paused else { return pull }
        pull.settings = try await syncSettings(uid, local: settings)
        return pull
    }

    private func syncSessions(_ uid: String, local: [WorkoutSession]) async throws -> [WorkoutSession] {
        let collection = user(uid).collection("sesiones")
        for start in stride(from: 0, to: local.count, by: 400) {
            let batch = db.batch()
            for session in local[start..<min(start + 400, local.count)] {
                batch.setData(Self.fields(session), forDocument: collection.document(session.id))
            }
            try await batch.commit()
        }
        let known = Set(local.map(\.id))
        return try await collection.getDocuments().documents.compactMap { document -> WorkoutSession? in
            guard !known.contains(document.documentID),
                  let exercise = document.get("exerciseId") as? String else { return nil }
            func int(_ key: String) -> Int { (document.get(key) as? NSNumber)?.intValue ?? 0 }
            return WorkoutSession(id: document.documentID, exerciseId: exercise,
                                  date: Millis.date((document.get("date") as? NSNumber)?.int64Value ?? 0),
                                  correctReps: int("correctReps"), totalReps: int("totalReps"),
                                  painOrEffort: (document.get("painOrEffort") as? NSNumber)?.intValue)
        }
    }

    private func syncPlan(_ uid: String, local: WeeklyPlan?) async throws -> WeeklyPlan? {
        let reference = user(uid).collection("planes").document("activo")
        let snapshot = try await reference.getDocument()
        let remoteUpdated = snapshot.exists ? (snapshot.get("updatedAt") as? NSNumber)?.int64Value ?? 0 : nil
        switch SyncMerge.direction(localUpdatedAt: local?.updatedAt, remoteUpdatedAt: remoteUpdated) {
        case .pull:
            return WeeklyPlan(name: snapshot.get("name") as? String ?? "",
                              exerciseIds: SyncMerge.parseIds(snapshot.get("exerciseIds") as? String ?? ""),
                              days: SyncMerge.parseDays(snapshot.get("days") as? String ?? ""),
                              updatedAt: remoteUpdated ?? 0)
        case .push:
            if let local { try await reference.setData(Self.fields(local)) }
            return nil
        case .none:
            return nil
        }
    }

    private func syncSettings(_ uid: String, local: AccountSettings) async throws -> AccountSettings? {
        let reference = user(uid).collection("preferencias").document("actuales")
        let snapshot = try await reference.getDocument()
        let remoteUpdated = snapshot.exists ? (snapshot.get("updatedAt") as? NSNumber)?.int64Value ?? 0 : nil
        let localUpdated: Int64? = (local.mode == nil && local.updatedAt == 0) ? nil : local.updatedAt
        switch SyncMerge.direction(localUpdatedAt: localUpdated, remoteUpdatedAt: remoteUpdated) {
        case .pull:
            let mode = (snapshot.get("mode") as? String).flatMap(TrainingMode.init)
            return AccountSettings(mode: mode ?? local.mode, updatedAt: remoteUpdated ?? 0)
        case .push:
            if snapshot.exists {
                try await reference.setData(Self.fields(local), merge: true)
            } else {
                // Cuenta nueva: se completan los campos que Android espera.
                var data = Self.fields(local)
                data["restSecs"] = 60
                data["language"] = appLanguage
                data["theme"] = "system"
                try await reference.setData(data)
            }
            return nil
        case .none:
            return nil
        }
    }

    private static func fields(_ session: WorkoutSession) -> [String: Any] {
        ["exerciseId": session.exerciseId, "date": Millis.value(session.date),
         "correctReps": session.correctReps, "totalReps": session.totalReps,
         "painOrEffort": session.painOrEffort.map { $0 as Any } ?? NSNull()]
    }

    private static func fields(_ plan: WeeklyPlan) -> [String: Any] {
        ["name": plan.name, "exerciseIds": plan.exerciseIds.joined(separator: ","),
         "days": SyncMerge.csv(plan.days), "updatedAt": plan.updatedAt]
    }

    private static func fields(_ settings: AccountSettings) -> [String: Any] {
        ["mode": settings.mode.map { $0.rawValue as Any } ?? NSNull(), "updatedAt": settings.updatedAt]
    }
}

/// Sin Firebase (vista previa): todo queda en el teléfono.
@MainActor
struct NoAccountSync: AccountSync {
    func sync(uid: String, sessions: [WorkoutSession], plan: WeeklyPlan?,
              settings: AccountSettings) async throws -> SyncPull { SyncPull() }
    func push(session: WorkoutSession, uid: String) {}
    func push(plan: WeeklyPlan, uid: String) {}
    func push(settings: AccountSettings, uid: String) {}
    func pause(uid: String?) {}
}
