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

@MainActor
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

/// Los datos se guardan por cuenta: cambiar de usuario no mezcla ni borra los de otro.
@MainActor
protocol SessionRepository {
    func all(owner: String) -> [WorkoutSession]
    /// Inserta o reemplaza por id.
    func upsert(_ sessions: [WorkoutSession], owner: String)
    func deleteAll(owner: String)
}

@MainActor
protocol PlanRepository {
    func active(owner: String) -> WeeklyPlan?
    func save(_ plan: WeeklyPlan, owner: String)
    func deleteAll(owner: String)
}

struct AccountSettings: Equatable {
    var mode: TrainingMode?
    var updatedAt: Int64
}

/// Copia en Firestore de los datos de la cuenta (mismo esquema que Android).
@MainActor
protocol AccountSync {
    /// Sube lo local y baja lo remoto. Devuelve lo que cambió en el teléfono.
    func sync(uid: String, sessions: [WorkoutSession], plan: WeeklyPlan?,
              settings: AccountSettings) async throws -> SyncPull
    func push(session: WorkoutSession, uid: String)
    func push(plan: WeeklyPlan, uid: String)
    func push(settings: AccountSettings, uid: String)
    /// Cuenta que se está borrando: no se le vuelve a subir nada.
    func pause(uid: String?)
}

struct SyncPull {
    var sessions: [WorkoutSession] = []
    var plan: WeeklyPlan?
    var settings: AccountSettings?
}
