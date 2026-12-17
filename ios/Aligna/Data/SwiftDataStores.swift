import Foundation
import SwiftData

@Model
final class SessionRow {
    @Attribute(.unique) var id: String
    var ownerUid: String
    var exerciseId: String
    var dateMillis: Int64
    var correctReps: Int
    var totalReps: Int
    var painOrEffort: Int?

    init(_ session: WorkoutSession, owner: String) {
        id = session.id
        ownerUid = owner
        exerciseId = session.exerciseId
        dateMillis = Millis.value(session.date)
        correctReps = session.correctReps
        totalReps = session.totalReps
        painOrEffort = session.painOrEffort
    }

    var domain: WorkoutSession {
        WorkoutSession(id: id, exerciseId: exerciseId, date: Millis.date(dateMillis),
                       correctReps: correctReps, totalReps: totalReps, painOrEffort: painOrEffort)
    }
}

@Model
final class PlanRow {
    /// Un plan activo por cuenta.
    @Attribute(.unique) var ownerUid: String
    var name: String
    var exerciseIdsCsv: String
    var daysCsv: String
    var updatedAt: Int64

    init(_ plan: WeeklyPlan, owner: String) {
        ownerUid = owner
        name = plan.name
        exerciseIdsCsv = plan.exerciseIds.joined(separator: ",")
        daysCsv = SyncMerge.csv(plan.days)
        updatedAt = plan.updatedAt
    }

    var domain: WeeklyPlan {
        WeeklyPlan(name: name, exerciseIds: SyncMerge.parseIds(exerciseIdsCsv),
                   days: SyncMerge.parseDays(daysCsv), updatedAt: updatedAt)
    }
}

enum LocalStore {
    static func makeContainer(inMemory: Bool = false) -> ModelContainer {
        let configuration = ModelConfiguration(isStoredInMemoryOnly: inMemory)
        do {
            return try ModelContainer(for: SessionRow.self, PlanRow.self, configurations: configuration)
        } catch {
            fatalError("No se pudo abrir la base local: \(error)")
        }
    }
}

@MainActor
final class SwiftDataSessionRepository: SessionRepository {
    /// El contexto no mantiene vivo al contenedor.
    private let container: ModelContainer
    private var context: ModelContext { container.mainContext }
    init(container: ModelContainer) { self.container = container }

    func all(owner: String) -> [WorkoutSession] {
        let rows = (try? context.fetch(FetchDescriptor<SessionRow>(
            predicate: #Predicate { $0.ownerUid == owner },
            sortBy: [SortDescriptor(\.dateMillis, order: .reverse)]))) ?? []
        return rows.map(\.domain)
    }

    func upsert(_ sessions: [WorkoutSession], owner: String) {
        for session in sessions {
            let id = session.id
            if let existing = try? context.fetch(FetchDescriptor<SessionRow>(predicate: #Predicate { $0.id == id })).first {
                context.delete(existing)
            }
            context.insert(SessionRow(session, owner: owner))
        }
        try? context.save()
    }

    func deleteAll(owner: String) {
        try? context.delete(model: SessionRow.self, where: #Predicate { $0.ownerUid == owner })
        try? context.save()
    }
}

@MainActor
final class SwiftDataPlanRepository: PlanRepository {
    /// El contexto no mantiene vivo al contenedor.
    private let container: ModelContainer
    private var context: ModelContext { container.mainContext }
    init(container: ModelContainer) { self.container = container }

    func active(owner: String) -> WeeklyPlan? {
        (try? context.fetch(FetchDescriptor<PlanRow>(predicate: #Predicate { $0.ownerUid == owner })))?.first?.domain
    }

    func save(_ plan: WeeklyPlan, owner: String) {
        try? context.delete(model: PlanRow.self, where: #Predicate { $0.ownerUid == owner })
        context.insert(PlanRow(plan, owner: owner))
        try? context.save()
    }

    func deleteAll(owner: String) {
        try? context.delete(model: PlanRow.self, where: #Predicate { $0.ownerUid == owner })
        try? context.save()
    }
}
