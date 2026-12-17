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
    @Environment(AppModel.self) private var model
    @State private var text = ""
    @State private var messages: [ContactMessage] = []
    @State private var notice: String?
    @State private var sending = false

    var body: some View {
        List {
            Section { Text(L("contact_body")) }
            Section(L("contact_message")) {
                TextField(L("contact_message"), text: $text, axis: .vertical).lineLimit(3...8)
                Button(L("contact_title")) { Task { await send() } }
                    .disabled(FeedbackRules.clean(text) == nil || sending)
                if let notice { Text(notice).font(.footnote).foregroundStyle(.secondary) }
            }
            if !messages.isEmpty {
                Section(L("contact_mine")) {
                    ForEach(messages) { message in
                        VStack(alignment: .leading, spacing: 2) {
                            Text(message.text)
                            Text(message.date, format: .dateTime.day().month().year().hour().minute())
                                .font(.caption).foregroundStyle(.secondary)
                        }
                        .swipeActions {
                            Button(L("contact_delete"), role: .destructive) { Task { await remove(message) } }
                        }
                    }
                }
            }
        }
        .navigationTitle(L("contact_title"))
        .task { await reload() }
    }

    private func reload() async {
        guard let uid = model.user?.uid else { return }
        messages = await model.feedback.myMessages(uid: uid)
    }

    private func send() async {
        guard let uid = model.user?.uid, let clean = FeedbackRules.clean(text) else { return }
        sending = true
        defer { sending = false }
        let result = await model.feedback.saveMessage(clean, uid: uid)
        notice = result == .synced ? L("contact_sent") : L("sync_queued")
        text = ""
        await reload()
    }

    private func remove(_ message: ContactMessage) async {
        guard let uid = model.user?.uid else { return }
        if await model.feedback.deleteMessage(message.id, uid: uid) {
            messages.removeAll { $0.id == message.id }
        } else {
            notice = L("contact_delete_error")
        }
    }
}

struct RateView: View {
    @Environment(AppModel.self) private var model
    @State private var stars = 0
    @State private var notice: String?

    var body: some View {
        VStack(spacing: 20) {
            Text(L("rate_body")).multilineTextAlignment(.center)
            HStack(spacing: 8) {
                ForEach(1...5, id: \.self) { value in
                    Button { Task { await save(value) } } label: {
                        Image(systemName: value <= stars ? "star.fill" : "star").font(.largeTitle)
                    }
                    .accessibilityLabel("\(value)")
                }
            }
            if let notice { Text(notice).foregroundStyle(.secondary) }
        }
        .padding()
        .frame(maxHeight: .infinity, alignment: .top)
        .navigationTitle(L("rate_title"))
        .task {
            if let uid = model.user?.uid, let saved = await model.feedback.myRating(uid: uid) { stars = saved }
        }
    }

    private func save(_ value: Int) async {
        guard let uid = model.user?.uid else { return }
        stars = FeedbackRules.clamp(stars: value)
        let result = await model.feedback.saveRating(stars, uid: uid)
        notice = result == .synced ? L("rate_thanks") : L("sync_queued")
    }
}

struct TextListView: View {
    let title: String
    let keys: [String]

    var body: some View {
        List(keys, id: \.self) { Text(L($0)) }.navigationTitle(title)
    }
}
