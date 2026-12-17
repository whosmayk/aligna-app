import Foundation

/// Implementaciones temporales en memoria. La siguiente fase las cambia por
/// FirebaseAuth, Firestore y SwiftData sin tocar la capa de presentación.
struct PreviewAuthService: AuthService {
    private func check(_ email: String, _ password: String) throws -> AuthUser {
        guard email.contains("@") else { throw AuthError.email }
        guard password.count >= 8 else { throw AuthError.password }
        return AuthUser(uid: "preview", email: email)
    }

    func signIn(email: String, password: String) async throws -> AuthUser { try check(email, password) }
    func register(email: String, password: String) async throws -> AuthUser { try check(email, password) }
    func sendPasswordReset(email: String) async throws {
        guard email.contains("@") else { throw AuthError.email }
    }
    func deleteAccount(password: String) async throws {
        guard password.count >= 8 else { throw AuthError.password }
    }
    func signOut() {}
}

final class MemorySessionRepository: SessionRepository {
    private var sessions: [WorkoutSession] = []
    func all() -> [WorkoutSession] { sessions.sorted { $0.date > $1.date } }
    func add(_ session: WorkoutSession) { sessions.append(session) }
}

final class MemoryPlanRepository: PlanRepository {
    private var plan = WeeklyPlan()
    func active() -> WeeklyPlan { plan }
    func save(_ plan: WeeklyPlan) { self.plan = plan }
}
