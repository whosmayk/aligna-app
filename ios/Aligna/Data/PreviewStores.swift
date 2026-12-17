import Foundation

/// Se usa solo si falta `GoogleService-Info.plist` (compilaciones de desarrollo).
@MainActor
struct PreviewAuthService: AuthService {
    var currentUser: AuthUser? { nil }

    private func check(_ email: String, _ password: String) throws -> AuthOutcome {
        guard email.contains("@") else { throw AuthError.email }
        guard password.count >= 8 else { throw AuthError.password }
        return .signedIn(AuthUser(uid: "preview", email: email))
    }

    func signIn(email: String, password: String) async throws -> AuthOutcome { try check(email, password) }
    func register(email: String, password: String, name: String) async throws -> AuthOutcome {
        try check(email, password)
    }
    func refreshVerification() async throws -> AuthOutcome { throw AuthError.invalid }
    func resendVerification() async throws {}
    func sendPasswordReset(email: String) async throws {
        guard email.contains("@") else { throw AuthError.email }
    }
    func deleteAccount(password: String) async throws {
        guard password.count >= 8 else { throw AuthError.password }
    }
    func signOut() {}
}
