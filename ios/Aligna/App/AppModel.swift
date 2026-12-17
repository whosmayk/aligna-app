import Observation
import SwiftUI

/// Estado y dependencias de la app (inyección simple por Environment).
@Observable
final class AppModel {
    let catalog: Catalog
    let engine: RuleEngine
    let auth: AuthService
    private let sessionStore: SessionRepository
    private let planStore: PlanRepository

    var user: AuthUser?
    var onboardingDone: Bool { didSet { UserDefaults.standard.set(onboardingDone, forKey: "onboarding") } }
    var mode: TrainingMode? { didSet { UserDefaults.standard.set(mode?.rawValue, forKey: "mode") } }
    private(set) var sessions: [WorkoutSession] = []
    var plan: WeeklyPlan { didSet { planStore.save(plan) } }

    init(auth: AuthService = FirebaseAuthService.makeDefault(),
         sessions: SessionRepository = MemorySessionRepository(),
         plans: PlanRepository = MemoryPlanRepository()) {
        do {
            catalog = try SharedContent.decode(Catalog.self, "catalog/exercises.json")
            engine = RuleEngine(rules: try SharedContent.decode(RuleSet.self, "rules/rules.json"))
        } catch {
            fatalError("shared/ no está en el paquete de la app: \(error)")
        }
        self.auth = auth
        user = auth.currentUser
        sessionStore = sessions
        planStore = plans
        plan = plans.active()
        onboardingDone = UserDefaults.standard.bool(forKey: "onboarding")
        mode = UserDefaults.standard.string(forKey: "mode").flatMap(TrainingMode.init)
    }

    func record(_ session: WorkoutSession) {
        sessionStore.add(session)
        sessions = sessionStore.all()
    }

    func signOut() {
        auth.signOut()
        clearLocalData()
        user = nil
    }

    /// Los datos en memoria no deben pasar a la siguiente cuenta.
    private func clearLocalData() {
        sessionStore.clear()
        planStore.clear()
        sessions = []
        plan = planStore.active()
    }

    func accountDeleted() {
        signOut()
        mode = nil
        onboardingDone = false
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
