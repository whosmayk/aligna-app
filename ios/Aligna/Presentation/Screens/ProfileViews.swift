import SwiftUI

struct ProfileView: View {
    @Environment(AppModel.self) private var model
    @State private var sync = SyncStatusMonitor()

    var body: some View {
        List {
            if let user = model.user { Text(user.email) }
            Section(L("sync_title")) {
                Label(L(sync.status.textKey), systemImage: sync.status.symbol)
                Text(L("sync_data_scope")).font(.footnote).foregroundStyle(.secondary)
            }
            NavigationLink(L("settings_title"), value: Route.settings)
            NavigationLink(L("contact_title"), value: Route.contact)
            NavigationLink(L("rate_title"), value: Route.rate)
            NavigationLink(L("help_title"), value: Route.help)
            NavigationLink(L("terms_title"), value: Route.terms)
            NavigationLink(L("delete_account_title"), value: Route.deleteAccount)
            Button(I("sign_out")) { model.signOut() }
            Text(L("app_version", Bundle.main.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String ?? ""))
                .font(.footnote).foregroundStyle(.secondary)
        }
        .navigationTitle(L("profile_title"))
        .task(id: model.user?.uid) {
            if let uid = model.user?.uid, model.syncsToCloud { sync.start(uid: uid) } else { sync.stop() }
        }
        .onDisappear { sync.stop() }
    }
}

struct SettingsView: View {
    @Environment(AppModel.self) private var model
    @State private var quality = PoseQualityPrefs().selected
    @State private var restSeconds = RestPrefs.seconds

    var body: some View {
        @Bindable var model = model
        Form {
            Picker(L("mode_pick"), selection: $model.mode) {
                Text(L("mode_rehab")).tag(TrainingMode?.some(.rehab))
                Text(L("mode_training")).tag(TrainingMode?.some(.training))
            }
            Section(L("pose_quality_title")) {
                Picker(L("pose_quality_title"), selection: $quality) {
                    ForEach(PoseQuality.allCases, id: \.self) { Text(L($0.titleKey)).tag($0) }
                }
                .pickerStyle(.segmented)
                Text(L("pose_quality_hint")).font(.footnote).foregroundStyle(.secondary)
            }
            Section(L("rest_pick")) {
                Stepper(value: $restSeconds, in: 15...600, step: 15) { Text(L("rest_secs", restSeconds)) }
            }
            Section(L("settings_medical")) { Text(L("medical_disclaimer")) }
            #if DEBUG
            NavigationLink(I("pose_spike"), value: Route.poseSpike)
            #endif
        }
        .navigationTitle(L("settings_title"))
        .onChange(of: quality) { PoseQualityPrefs().selected = quality }
        .onChange(of: restSeconds) { RestPrefs.seconds = restSeconds }
    }
}

struct ContactView: View {
    var body: some View {
        ContentUnavailableView(L("contact_title"), systemImage: "envelope", description: Text(I("pending")))
    }
}

struct RateView: View {
    var body: some View {
        ContentUnavailableView(L("rate_title"), systemImage: "star", description: Text(I("pending")))
    }
}

struct TextListView: View {
    let title: String
    let keys: [String]

    var body: some View {
        List(keys, id: \.self) { Text(L($0)) }.navigationTitle(title)
    }
}
