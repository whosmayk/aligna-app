import SwiftUI

private struct CredentialsForm: View {
    let title: String
    let action: (String, String) async throws -> AuthUser
    @Environment(AppModel.self) private var model
    @State private var email = ""
    @State private var password = ""
    @State private var error: String?

    var body: some View {
        Section {
            TextField(L("auth_email"), text: $email)
                .textContentType(.username)
                .keyboardType(.emailAddress)
                .textInputAutocapitalization(.never)
                .autocorrectionDisabled()
            SecureField(L("auth_password"), text: $password)
                .textContentType(.password)
            if let error { Text(error).foregroundStyle(.red) }
            Button(title) {
                Task {
                    do { model.user = try await action(email, password) }
                    catch AuthError.password { self.error = L("auth_error_password") }
                    catch { self.error = L("auth_error_email") }
                }
            }
        } footer: {
            Text(I("preview_auth"))
        }
    }
}

struct LoginView: View {
    @Environment(AppModel.self) private var model

    var body: some View {
        Form {
            CredentialsForm(title: L("action_login")) { try await model.auth.signIn(email: $0, password: $1) }
            NavigationLink(L("auth_no_account")) { RegisterView() }
            NavigationLink(L("auth_forgot")) { RecoveryView() }
        }
        .navigationTitle(L("auth_welcome"))
    }
}

struct RegisterView: View {
    @Environment(AppModel.self) private var model

    var body: some View {
        Form {
            CredentialsForm(title: L("action_register")) { try await model.auth.register(email: $0, password: $1) }
        }
        .navigationTitle(L("action_register"))
    }
}

struct RecoveryView: View {
    @Environment(AppModel.self) private var model
    @State private var email = ""
    @State private var message: String?

    var body: some View {
        Form {
            TextField(L("auth_email"), text: $email)
                .keyboardType(.emailAddress)
                .textInputAutocapitalization(.never)
            Button(L("action_send")) {
                Task {
                    do { try await model.auth.sendPasswordReset(email: email); message = I("preview_reset") }
                    catch { message = L("auth_error_email") }
                }
            }
            if let message { Text(message) }
        }
        .navigationTitle(L("auth_recovery_title"))
    }
}

struct DeleteAccountView: View {
    @Environment(AppModel.self) private var model
    @State private var password = ""
    @State private var confirming = false
    @State private var error: String?

    var body: some View {
        Form {
            Section(L("delete_account_warning")) {
                Text(L("delete_account_details"))
                SecureField(L("delete_account_password_label"), text: $password)
                if let error { Text(error).foregroundStyle(.red) }
                Button(L("delete_account_title"), role: .destructive) { confirming = true }
                    .disabled(password.isEmpty)
            }
        }
        .navigationTitle(L("delete_account_title"))
        .confirmationDialog(L("delete_account_confirm_title"), isPresented: $confirming, titleVisibility: .visible) {
            Button(L("delete_account_confirm_action"), role: .destructive) {
                Task {
                    do { try await model.auth.deleteAccount(password: password); model.signOut() }
                    catch { self.error = L("delete_account_error_password") }
                }
            }
        } message: {
            Text(L("delete_account_confirm_body"))
        }
    }
}
