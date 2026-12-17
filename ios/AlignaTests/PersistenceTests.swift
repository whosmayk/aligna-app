import XCTest
@testable import Aligna

@MainActor
final class PersistenceTests: XCTestCase {
    private func session(_ id: String, reps: Int = 5) -> WorkoutSession {
        WorkoutSession(id: id, exerciseId: "squat", date: Millis.date(1_700_000_000_123),
                       correctReps: reps, totalReps: 6, painOrEffort: nil)
    }

    func testSessionsAreSeparatedByOwnerAndUpsertReplaces() {
        let repo = SwiftDataSessionRepository(container: LocalStore.makeContainer(inMemory: true))
        repo.upsert([session("a"), session("b")], owner: "ana")
        repo.upsert([session("c")], owner: "luis")
        repo.upsert([session("a", reps: 9)], owner: "ana")
        XCTAssertEqual(repo.all(owner: "ana").count, 2)
        XCTAssertEqual(repo.all(owner: "ana").first { $0.id == "a" }?.correctReps, 9)
        XCTAssertEqual(repo.all(owner: "luis").map(\.id), ["c"])
        XCTAssertEqual(repo.all(owner: "ana").first?.date, Millis.date(1_700_000_000_123))
        repo.deleteAll(owner: "ana")
        XCTAssertTrue(repo.all(owner: "ana").isEmpty)
        XCTAssertEqual(repo.all(owner: "luis").count, 1)
    }

    func testPlanRoundTripAndDelete() {
        let repo = SwiftDataPlanRepository(container: LocalStore.makeContainer(inMemory: true))
        XCTAssertNil(repo.active(owner: "ana"))
        let plan = WeeklyPlan(name: "P", exerciseIds: ["squat", "lunge"], days: [2, 4], updatedAt: 42)
        repo.save(plan, owner: "ana")
        repo.save(plan, owner: "ana")
        XCTAssertEqual(repo.active(owner: "ana"), plan)
        XCTAssertNil(repo.active(owner: "luis"))
        repo.deleteAll(owner: "ana")
        XCTAssertNil(repo.active(owner: "ana"))
    }

    func testMergeDirection() {
        XCTAssertEqual(SyncMerge.direction(localUpdatedAt: nil, remoteUpdatedAt: nil), .none)
        XCTAssertEqual(SyncMerge.direction(localUpdatedAt: nil, remoteUpdatedAt: 5), .pull)
        XCTAssertEqual(SyncMerge.direction(localUpdatedAt: 5, remoteUpdatedAt: nil), .push)
        XCTAssertEqual(SyncMerge.direction(localUpdatedAt: 5, remoteUpdatedAt: 6), .pull)
        XCTAssertEqual(SyncMerge.direction(localUpdatedAt: 6, remoteUpdatedAt: 6), .push)
        XCTAssertEqual(SyncMerge.direction(localUpdatedAt: 7, remoteUpdatedAt: 6), .push)
    }

    /// Mismo formato que Android: ids y días separados por comas, domingo = 1.
    func testCsvFormats() {
        XCTAssertEqual(SyncMerge.csv([5, 1, 3]), "1,3,5")
        XCTAssertEqual(SyncMerge.parseDays("1,3,x,5"), [1, 3, 5])
        XCTAssertEqual(SyncMerge.parseIds("squat,,lunge"), ["squat", "lunge"])
        XCTAssertEqual(SyncMerge.parseIds(""), [])
    }

    func testAppModelKeepsDataPerAccount() {
        let sessions = SwiftDataSessionRepository(container: LocalStore.makeContainer(inMemory: true))
        let model = AppModel(auth: PreviewAuthService(), sessions: sessions,
                             plans: SwiftDataPlanRepository(container: LocalStore.makeContainer(inMemory: true)),
                             cloud: NoAccountSync())
        model.user = AuthUser(uid: "ana", email: "a@x.com")
        model.record(session("a"))
        model.plan.days = [2]
        model.signOut()
        XCTAssertTrue(model.sessions.isEmpty)
        XCTAssertTrue(model.plan.days.isEmpty)
        model.user = AuthUser(uid: "ana", email: "a@x.com")
        XCTAssertEqual(model.sessions.count, 1)
        XCTAssertEqual(model.plan.days, [2])
        XCTAssertGreaterThan(model.plan.updatedAt, 0)
    }
}
