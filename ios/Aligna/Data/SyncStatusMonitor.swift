import FirebaseFirestore
import Network
import Observation

/// Observa la conexión y las escrituras pendientes del SDK en las colecciones de la cuenta.
@MainActor
@Observable
final class SyncStatusMonitor {
    private(set) var status = SyncStatus.checking
    private let collections = ["sesiones", "planes", "preferencias", "perfiles", "mensajes_contacto", "valoraciones"]
    private var registrations: [ListenerRegistration] = []
    private let pathMonitor = NWPathMonitor()
    private var online = true
    private var loaded: Set<String> = []
    private var pending: Set<String> = []
    private var fromCache: Set<String> = []
    private var failed: Set<String> = []

    func start(uid: String) {
        stop()
        let user = Firestore.firestore().collection("usuarios").document(uid)
        for name in collections {
            registrations.append(user.collection(name).addSnapshotListener(includeMetadataChanges: true) { [weak self] snapshot, error in
                Task { @MainActor in self?.update(name, snapshot: snapshot, failed: error != nil) }
            })
        }
        pathMonitor.pathUpdateHandler = { [weak self] path in
            Task { @MainActor in
                self?.online = path.status == .satisfied
                self?.publish()
            }
        }
        pathMonitor.start(queue: .main)
    }

    func stop() {
        registrations.forEach { $0.remove() }
        registrations = []
        pathMonitor.cancel()
        loaded = []; pending = []; fromCache = []; failed = []
        status = .checking
    }

    private func update(_ name: String, snapshot: QuerySnapshot?, failed hasError: Bool) {
        if hasError { failed.insert(name) } else { failed.remove(name) }
        if let snapshot {
            if snapshot.metadata.hasPendingWrites { pending.insert(name) } else { pending.remove(name) }
            if snapshot.metadata.isFromCache { fromCache.insert(name) } else { fromCache.remove(name); loaded.insert(name) }
        }
        publish()
    }

    private func publish() {
        status = .resolve(online: online, pending: !pending.isEmpty, error: !failed.isEmpty,
                          loaded: loaded.count == collections.count && fromCache.isEmpty)
    }
}
