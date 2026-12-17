import Foundation

struct AuthUser: Equatable {
    let uid: String
    let email: String
}

/// El correo tiene que estar verificado para entrar, como en Android.
enum AuthOutcome: Equatable {
    case signedIn(AuthUser)
    case verificationRequired(email: String)
}

enum AuthError: Error, Equatable {
    case empty, email, password, mismatch, exists, invalid, network, provider, attempts, unknown
    /// Se borraron datos en la nube pero la cuenta sigue activa.
    case partialDeletion
}

protocol AuthService {
    /// Usuario con sesión y correo verificado, si lo hay.
    var currentUser: AuthUser? { get }
    func signIn(email: String, password: String) async throws -> AuthOutcome
    func register(email: String, password: String, name: String) async throws -> AuthOutcome
    func refreshVerification() async throws -> AuthOutcome
    func resendVerification() async throws
    func sendPasswordReset(email: String) async throws
    func deleteAccount(password: String) async throws
    func signOut()
}

protocol SessionRepository {
    func all() -> [WorkoutSession]
    func add(_ session: WorkoutSession)
    func clear()
}

protocol PlanRepository {
    func active() -> WeeklyPlan
    func save(_ plan: WeeklyPlan)
    func clear()
}
