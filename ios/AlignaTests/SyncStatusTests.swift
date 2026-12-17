import XCTest
@testable import Aligna

final class SyncStatusTests: XCTestCase {
    func testOfflineWinsAndKeepsPending() {
        XCTAssertEqual(SyncStatus.resolve(online: false, pending: true, error: true, loaded: true), .offlinePending)
        XCTAssertEqual(SyncStatus.resolve(online: false, pending: false, error: false, loaded: false), .offline)
    }

    func testOnlineOrder() {
        XCTAssertEqual(SyncStatus.resolve(online: true, pending: true, error: true, loaded: true), .error)
        XCTAssertEqual(SyncStatus.resolve(online: true, pending: true, error: false, loaded: true), .syncing)
        XCTAssertEqual(SyncStatus.resolve(online: true, pending: false, error: false, loaded: false), .checking)
        XCTAssertEqual(SyncStatus.resolve(online: true, pending: false, error: false, loaded: true), .synced)
    }

    func testEveryStatusHasText() {
        for status in [SyncStatus.checking, .synced, .syncing, .offline, .offlinePending, .error] {
            XCTAssertNotEqual(L(status.textKey), status.textKey)
        }
    }
}
