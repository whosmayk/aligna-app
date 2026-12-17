import Foundation

/// Estado de la sincronización de la cuenta, como `AccountSyncRepository.SyncStatus` de Android.
enum SyncStatus: Equatable {
    case checking, synced, syncing, offline, offlinePending, error

    /// Mismo orden de decisión que Android.
    static func resolve(online: Bool, pending: Bool, error: Bool, loaded: Bool) -> SyncStatus {
        if !online { return pending ? .offlinePending : .offline }
        if error { return .error }
        if pending { return .syncing }
        return loaded ? .synced : .checking
    }

    var textKey: String {
        switch self {
        case .checking: "sync_checking"
        case .synced: "sync_up_to_date"
        case .syncing: "sync_pending"
        case .offline: "sync_offline"
        case .offlinePending: "sync_offline_pending"
        case .error: "sync_problem"
        }
    }

    var symbol: String {
        switch self {
        case .checking: "arrow.triangle.2.circlepath"
        case .synced: "checkmark.icloud"
        case .syncing: "icloud.and.arrow.up"
        case .offline, .offlinePending: "icloud.slash"
        case .error: "exclamationmark.icloud"
        }
    }
}
