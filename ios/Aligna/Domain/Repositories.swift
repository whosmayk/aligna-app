import Foundation

struct AuthUser: Equatable {
    let uid: String
    let email: String
}

enum AuthError: Error { case email, password }

protocol AuthService {
    func signIn(email: String, password: String) async throws -> AuthUser
    func register(email: String, password: String) async throws -> AuthUser
    func sendPasswordReset(email: String) async throws
    func deleteAccount(password: String) async throws
    func signOut()
}

protocol SessionRepository {
    func all() -> [WorkoutSession]
    func add(_ session: WorkoutSession)
}

protocol PlanRepository {
    func active() -> WeeklyPlan
    func save(_ plan: WeeklyPlan)
}
