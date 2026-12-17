import SwiftUI

func authMessage(_ error: Error) -> String {
    switch error as? AuthError {
    case .empty: return L("auth_error_empty")
    case .email: return L("auth_error_email")
    case .password: return L("auth_error_password")
    case .mismatch: return I("password_mismatch")
    case .exists: return L("auth_error_exists")
    case .invalid: return L("auth_error_invalid")
    case .network: return L("auth_error_network")
    case .provider: return L("auth_error_provider")
    default: return L("auth_error_unknown")
    }
}

private struct EmailField: View {
    @Binding var email: String

    var body: some View {
        TextField(L("auth_email"), text: $email)
            .textContentType(.username)
            .keyboardType(.emailAddress)
            .textInputAutocapitalization(.never)
            .autocorrectionDisabled()
    }
}

/// Botón de envío que no admite un segundo toque mientras trabaja y muestra el error.
private struct SubmitButton: View {
    let title: String
    let action: () async throws -> Void
    @State private var busy = false
    @State private var error: String?

    var body: some View {
        if let error { Text(error).foregroundStyle(.red) }
        Button {
            Task {
                busy = true
                error = nil
                do { try await action() }
                catch { self.error = authMessage(error) }
                busy = false
            }
        } label: {
            HStack {
                Text(title)
                if busy { Spacer(); ProgressView() }
            }
        }
        .disabled(busy)
    }
}

/// Entra en la app o muestra la pantalla de verificación.
private func apply(_ outcome: AuthOutcome, _ model: AppModel, _ pending: inout String?) {
    switch outcome {
    case .signedIn(let user): model.user = user
    case .verificationRequired(let email): pending = email
    }
}

struct LoginView: View {
    @Environment(AppModel.self) private var model
    @State private var email = ""
    @State private var password = ""
    @State private var pending: String?

    var body: some View {
        Form {
            Section {
                EmailField(email: $email)
                SecureField(L("auth_password"), text: $password)
                    .textContentType(.password)
                SubmitButton(title: L("action_login")) {
                    apply(try await model.auth.signIn(email: email, password: password), model, &pending)
                }
            }
            NavigationLink(L("auth_no_account")) { RegisterView() }
            NavigationLink(L("auth_forgot")) { RecoveryView() }
        }
        .navigationTitle(L("auth_welcome"))
        .navigationDestination(item: $pending) { VerificationView(email: $0) }
    }
}

struct RegisterView: View {
    @Environment(AppModel.self) private var model
    @State private var name = ""
    @State private var email = ""
    @State private var password = ""
    @State private var confirm = ""
    @State private var pending: String?

    var body: some View {
        Form {
            TextField(L("auth_display_name"), text: $name)
                .textContentType(.name)
            EmailField(email: $email)
            SecureField(L("auth_password"), text: $password)
                .textContentType(.newPassword)
            SecureField(L("auth_password_repeat"), text: $confirm)
                .textContentType(.newPassword)
            SubmitButton(title: L("action_register")) {
                guard password == confirm else { throw AuthError.mismatch }
                apply(try await model.auth.register(email: email, password: password, name: name), model, &pending)
            }
        }
        .navigationTitle(L("action_register"))
        .navigationDestination(item: $pending) { VerificationView(email: $0) }
    }
}

struct VerificationView: View {
    let email: String
    @Environment(AppModel.self) private var model
    @State private var resent = false

    var body: some View {
        Form {
            Text(L("auth_verification_message", email))
            SubmitButton(title: L("auth_check_verified")) {
                if case .signedIn(let user) = try await model.auth.refreshVerification() {
                    model.user = user
                }
            }
            SubmitButton(title: L("auth_resend_verification")) {
                try await model.auth.resendVerification()
                resent = true
            }
            if resent { Text(I("verification_resent")) }
        }
        .navigationTitle(L("auth_verification_title"))
    }
}

struct RecoveryView: View {
    @Environment(AppModel.self) private var model
    @State private var email = ""
    @State private var sent = false

    var body: some View {
        Form {
            Text(L("auth_recovery_hint"))
            EmailField(email: $email)
            SubmitButton(title: L("action_send")) {
                try await model.auth.sendPasswordReset(email: email)
                sent = true
            }
            if sent { Text(L("auth_reset_sent")) }
        }
        .navigationTitle(L("auth_recovery_title"))
    }
}

struct DeleteAccountView: View {
    @Environment(AppModel.self) private var model
    @State private var password = ""
    @State private var confirming = false
    @State private var error: String?
    @State private var deleting = false

    private func deletionMessage(_ error: Error) -> String {
        switch error as? AuthError {
        case .invalid, .password: return L("delete_account_error_password")
        case .network: return L("delete_account_error_network")
        case .attempts: return L("delete_account_error_attempts")
        case .partialDeletion: return L("delete_account_error_partial")
        default: return L("delete_account_error_unknown")
        }
    }

    var body: some View {
        Form {
            Section(L("delete_account_warning")) {
                Text(L("delete_account_details"))
                Text(L("delete_account_password_hint", model.user?.email ?? ""))
                SecureField(L("delete_account_password_label"), text: $password)
                    .textContentType(.password)
                if let error { Text(error).foregroundStyle(.red) }
                Button(L("delete_account_title"), role: .destructive) { confirming = true }
                    .disabled(password.isEmpty || deleting)
                if deleting { ProgressView(L("delete_account_deleting")) }
            }
        }
        .navigationTitle(L("delete_account_title"))
        .navigationBarBackButtonHidden(deleting)
        .confirmationDialog(L("delete_account_confirm_title"), isPresented: $confirming, titleVisibility: .visible) {
            Button(L("delete_account_confirm_action"), role: .destructive) {
                Task {
                    deleting = true
                    defer { deleting = false }
                    do {
                        try await model.auth.deleteAccount(password: password)
                        model.accountDeleted()
                    } catch { self.error = deletionMessage(error) }
                }
            }
        } message: {
            Text(L("delete_account_confirm_body"))
        }
    }
}
