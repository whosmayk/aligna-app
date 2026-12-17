import Observation
import SwiftUI

/// Estado y dependencias de la app (inyección simple por Environment).
@MainActor @Observable
final class AppModel {
    let catalog: Catalog
    let engine: RuleEngine
    let auth: AuthService
    private let sessionStore: SessionRepository
    private let planStore: PlanRepository
    private let cloud: AccountSync
    /// Mensajes de contacto y valoración de la cuenta.
    var feedback: CloudFeedback { cloud is FirestoreAccountSync ? FirestoreFeedback() : localFeedback }
    private let localFeedback = LocalFeedback()
    /// `false` con la nube simulada (vista previa sin Firebase).
    var syncsToCloud: Bool { cloud is FirestoreAccountSync }
    private var restoring = false

    var user: AuthUser? {
        didSet { if user?.uid != oldValue?.uid { userChanged() } }
    }
    var onboardingDone: Bool { didSet { UserDefaults.standard.set(onboardingDone, forKey: "onboarding") } }
    var mode: TrainingMode? {
        didSet {
            guard !restoring, mode != oldValue else { return }
            UserDefaults.standard.set(mode?.rawValue, forKey: "mode")
            modeUpdatedAt = Millis.now()
            if let uid = user?.uid { cloud.push(settings: settings, uid: uid) }
        }
    }
    private(set) var sessions: [WorkoutSession] = []
    var plan = WeeklyPlan() {
        didSet {
            guard !restoring, plan != oldValue, let uid = user?.uid else { return }
            plan.updatedAt = Millis.now()
            planStore.save(plan, owner: uid)
            cloud.push(plan: plan, uid: uid)
        }
    }

    private var modeUpdatedAt: Int64 {
        get { Int64(UserDefaults.standard.double(forKey: "modeUpdatedAt")) }
        set { UserDefaults.standard.set(Double(newValue), forKey: "modeUpdatedAt") }
    }
    private var settings: AccountSettings { AccountSettings(mode: mode, updatedAt: modeUpdatedAt) }

    init(auth: AuthService? = nil,
         sessions: SessionRepository? = nil,
         plans: PlanRepository? = nil,
         cloud: AccountSync? = nil) {
        do {
            catalog = try SharedContent.decode(Catalog.self, "catalog/exercises.json")
            engine = RuleEngine(rules: try SharedContent.decode(RuleSet.self, "rules/rules.json"))
        } catch {
            fatalError("shared/ no está en el paquete de la app: \(error)")
        }
        let container = LocalStore.makeContainer()
        let auth = auth ?? FirebaseAuthService.makeDefault()
        self.auth = auth
        sessionStore = sessions ?? SwiftDataSessionRepository(container: container)
        planStore = plans ?? SwiftDataPlanRepository(container: container)
        self.cloud = cloud ?? (auth is FirebaseAuthService ? FirestoreAccountSync() : NoAccountSync())
        onboardingDone = UserDefaults.standard.bool(forKey: "onboarding")
        mode = UserDefaults.standard.string(forKey: "mode").flatMap(TrainingMode.init)
        user = auth.currentUser
        userChanged()
    }

    func record(_ session: WorkoutSession) {
        guard let uid = user?.uid else { return }
        sessionStore.upsert([session], owner: uid)
        sessions = sessionStore.all(owner: uid)
        cloud.push(session: session, uid: uid)
    }

    func signOut() {
        auth.signOut()
        user = nil
    }

    /// Detiene la subida de datos, borra la cuenta y deja el teléfono sin sus datos.
    func deleteAccount(password: String) async throws {
        guard let uid = user?.uid else { throw AuthError.invalid }
        cloud.pause(uid: uid)
        do {
            try await auth.deleteAccount(password: password)
        } catch {
            cloud.pause(uid: nil)
            throw error
        }
        sessionStore.deleteAll(owner: uid)
        planStore.deleteAll(owner: uid)
        UserDefaults.standard.removeObject(forKey: "modeUpdatedAt")
        ReminderScheduler().disable()
        cloud.pause(uid: nil)
        user = nil
        mode = nil
        onboardingDone = false
    }

    /// Carga lo guardado de la cuenta y sincroniza en segundo plano.
    private func userChanged() {
        restoring = true
        defer { restoring = false }
        guard let uid = user?.uid else {
            sessions = []
            plan = WeeklyPlan()
            return
        }
        sessions = sessionStore.all(owner: uid)
        plan = planStore.active(owner: uid) ?? WeeklyPlan()
        Task { await syncNow(uid) }
    }

    private func syncNow(_ uid: String) async {
        let local = planStore.active(owner: uid)
        guard let pull = try? await cloud.sync(uid: uid, sessions: sessionStore.all(owner: uid),
                                               plan: local, settings: settings),
              user?.uid == uid else { return }
        restoring = true
        defer { restoring = false }
        if !pull.sessions.isEmpty {
            sessionStore.upsert(pull.sessions, owner: uid)
            sessions = sessionStore.all(owner: uid)
        }
        if let remote = pull.plan {
            planStore.save(remote, owner: uid)
            plan = remote
        }
        if let remote = pull.settings {
            modeUpdatedAt = remote.updatedAt
            if remote.mode != mode {
                mode = remote.mode
                UserDefaults.standard.set(mode?.rawValue, forKey: "mode")
            }
        }
    }
}

/// Idioma del sistema para los textos del catálogo (es, en o pt; el resto en inglés).
var appLanguage: String { Bundle.main.preferredLocalizations.first.map { String($0.prefix(2)) } ?? "en" }

/// Texto generado desde Android (`Localizable`).
func L(_ key: String, _ args: CVarArg...) -> String {
    let format = NSLocalizedString(key, comment: "")
    return args.isEmpty ? format : String(format: format, arguments: args)
}

/// Texto propio de iOS (`IOS`).
func I(_ key: String, _ args: CVarArg...) -> String {
    let format = NSLocalizedString(key, tableName: "IOS", comment: "")
    return args.isEmpty ? format : String(format: format, arguments: args)
}
