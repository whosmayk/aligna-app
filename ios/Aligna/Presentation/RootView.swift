import SwiftUI

/// Decide entre acceso, bienvenida, elección de modo y la app (equivale a SPLASH).
struct RootView: View {
    @Environment(AppModel.self) private var model
    @Environment(\.colorScheme) private var scheme

    var body: some View {
        Group {
            if model.user == nil {
                NavigationStack { LoginView() }
            } else if !model.onboardingDone {
                OnboardingView()
            } else if model.mode == nil {
                ModeSelectionView()
            } else {
                MainTabs()
            }
        }
        .tint(modeColor(model.mode, scheme))
    }
}

enum Route: Hashable {
    case detail(String)
    case liveSession(String)
    case cameraSession(String)
    case summary(String, Int)
    case profile, settings, contact, rate, terms, help, deleteAccount
    case poseSpike
}

struct MainTabs: View {
    var body: some View {
        TabView {
            Tab(L("tab_home"), systemImage: "house") { RoutedStack { HomeView() } }
            Tab(L("tab_library"), systemImage: "figure.strengthtraining.traditional") { RoutedStack { LibraryView() } }
            Tab(L("tab_history"), systemImage: "chart.bar") { RoutedStack { HistoryView() } }
            Tab(L("tab_plans"), systemImage: "calendar") { RoutedStack { PlansView() } }
        }
    }
}

struct RoutedStack<Content: View>: View {
    @State private var path: [Route] = []
    @ViewBuilder let content: Content

    var body: some View {
        NavigationStack(path: $path) {
            content
                .toolbar {
                    ToolbarItem(placement: .topBarTrailing) {
                        NavigationLink(value: Route.profile) {
                            Image(systemName: "person.crop.circle")
                        }
                        .accessibilityLabel(L("profile_open"))
                    }
                }
                .navigationDestination(for: Route.self) { route in
                    switch route {
                    case .detail(let id): ExerciseDetailView(exerciseId: id)
                    case .liveSession(let id): LiveSessionView(exerciseId: id, path: $path)
                    case .cameraSession(let id): CameraSessionView(exerciseId: id, path: $path)
                    case .summary(let id, let reps): SummaryView(exerciseId: id, reps: reps, path: $path)
                    case .profile: ProfileView()
                    case .settings: SettingsView()
                    case .contact: ContactView()
                    case .rate: RateView()
                    case .terms: TextListView(title: L("terms_title"), keys: (1...6).map { "terms_\($0)" })
                    case .help: TextListView(title: L("help_title"), keys: (1...3).map { "help_\($0)" })
                    case .deleteAccount: DeleteAccountView()
                    case .poseSpike: PoseSpikeView()
                    }
                }
        }
    }
}
