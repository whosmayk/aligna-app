import FirebaseAuth
import FirebaseCore
import FirebaseFirestore
import Foundation

/// Misma identidad y mismo orden de borrado que `AuthRepository` y `AccountDeletionRepository`.
@MainActor
final class FirebaseAuthService: AuthService {
    private static let collections = [
        "sesiones", "planes", "preferencias", "perfiles", "valoraciones", "mensajes_contacto"
    ]
    private var auth: Auth { Auth.auth() }

    static func makeDefault() -> AuthService {
        guard Bundle.main.url(forResource: "GoogleService-Info", withExtension: "plist") != nil else {
            #if DEBUG
            return PreviewAuthService()
            #else
            fatalError("Falta GoogleService-Info.plist")
            #endif
        }
        if FirebaseApp.app() == nil { FirebaseApp.configure() }
        Auth.auth().useAppLanguage()
        return FirebaseAuthService()
    }

    var currentUser: AuthUser? {
        guard let user = auth.currentUser, user.isEmailVerified else { return nil }
        return AuthUser(uid: user.uid, email: user.email ?? "")
    }

    func signIn(email: String, password: String) async throws -> AuthOutcome {
        let email = try validEmail(email)
        guard !password.isEmpty else { throw AuthError.invalid }
        return try await mapping {
            try await self.auth.signIn(withEmail: email, password: password)
            return try await self.reloadedOutcome()
        }
    }

    func register(email: String, password: String, name: String) async throws -> AuthOutcome {
        let name = name.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !name.isEmpty else { throw AuthError.empty }
        let email = try validEmail(email)
        guard password.count >= 8 else { throw AuthError.password }
        return try await mapping {
            let user = try await self.auth.createUser(withEmail: email, password: password).user
            let change = user.createProfileChangeRequest()
            change.displayName = name
            try await change.commitChanges()
            try await user.sendEmailVerification()
            return .verificationRequired(email: user.email ?? email)
        }
    }

    func refreshVerification() async throws -> AuthOutcome {
        try await mapping { try await self.reloadedOutcome() }
    }

    func resendVerification() async throws {
        try await mapping {
            guard let user = self.auth.currentUser else { throw AuthError.invalid }
            try await user.sendEmailVerification()
        }
    }

    func sendPasswordReset(email: String) async throws {
        let email = try validEmail(email)
        try await mapping { try await self.auth.sendPasswordReset(withEmail: email) }
    }

    /// Reautenticar, borrar la nube (las reglas exigen la cuenta viva) y borrar la cuenta.
    func deleteAccount(password: String) async throws {
        guard let user = auth.currentUser, let email = user.email else { throw AuthError.invalid }
        try await mapping {
            let credential = EmailAuthProvider.credential(withEmail: email, password: password)
            try await withDeadline { _ = try await user.reauthenticate(with: credential) }
            try await self.deleteCloudData(uid: user.uid)
        }
        do {
            try await mapping { try await withDeadline { try await user.delete() } }
        } catch {
            throw AuthError.partialDeletion
        }
        // La cuenta ya no existe: un fallo al limpiar la caché no es un borrado fallido.
        let db = Firestore.firestore()
        try? await db.terminate()
        try? await db.clearPersistence()
        signOut()
    }

    func signOut() {
        try? auth.signOut()
    }

    private func deleteCloudData(uid: String) async throws {
        let db = Firestore.firestore()
        // Las escrituras en cola deben llegar antes, o recrearían documentos después.
        try await withDeadline { try await db.waitForPendingWrites() }
        let root = db.collection("usuarios").document(uid)
        for name in Self.collections {
            // Desde el servidor: sin conexión falla en lugar de dar por vacía la caché.
            let documents = try await withDeadline {
                try await root.collection(name).getDocuments(source: .server).documents
            }
            for start in stride(from: 0, to: documents.count, by: 400) {
                let batch = db.batch()
                documents[start..<min(start + 400, documents.count)].forEach { batch.deleteDocument($0.reference) }
                try await withDeadline { try await batch.commit() }
            }
        }
    }

    private func reloadedOutcome() async throws -> AuthOutcome {
        guard let user = auth.currentUser else { throw AuthError.invalid }
        try await user.reload()
        guard let verified = currentUser else {
            return .verificationRequired(email: auth.currentUser?.email ?? "")
        }
        return .signedIn(verified)
    }

    private func validEmail(_ value: String) throws -> String {
        let email = value.trimmingCharacters(in: .whitespacesAndNewlines)
        guard email.wholeMatch(of: /[^\s@]+@[^\s@]+\.[^\s@]+/) != nil else { throw AuthError.email }
        return email
    }

    private func mapping<T>(_ operation: () async throws -> T) async throws -> T {
        do {
            return try await operation()
        } catch {
            throw Self.authError(error)
        }
    }

    nonisolated static func authError(_ error: Error) -> AuthError {
        if let error = error as? AuthError { return error }
        let error = error as NSError
        if error.domain == FirestoreErrorDomain {
            return error.code == FirestoreErrorCode.unavailable.rawValue ? .network : .unknown
        }
        guard error.domain == AuthErrorDomain, let code = AuthErrorCode(rawValue: error.code) else {
            return .unknown
        }
        switch code {
        case .emailAlreadyInUse: return .exists
        case .weakPassword: return .password
        case .invalidEmail: return .email
        case .wrongPassword, .invalidCredential, .userNotFound, .userDisabled: return .invalid
        case .networkError: return .network
        case .operationNotAllowed: return .provider
        case .tooManyRequests: return .attempts
        default: return .unknown
        }
    }
}

/// Las llamadas de Firebase no se cancelan y sin red pueden no terminar: se abandona la espera.
@MainActor
private func withDeadline<T>(seconds: Double = 30, _ operation: @escaping () async throws -> T) async throws -> T {
    try await withCheckedThrowingContinuation { continuation in
        var finished = false
        func finish(_ result: Result<T, Error>) {
            guard !finished else { return }
            finished = true
            continuation.resume(with: result)
        }
        Task { @MainActor in
            do { finish(.success(try await operation())) } catch { finish(.failure(error)) }
        }
        Task { @MainActor in
            try? await Task.sleep(for: .seconds(seconds))
            finish(.failure(AuthError.network))
        }
    }
}
