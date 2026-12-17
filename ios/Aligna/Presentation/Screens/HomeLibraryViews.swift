import SwiftUI

struct HomeView: View {
    @Environment(AppModel.self) private var model

    var body: some View {
        List {
            Section(L("home_streak")) {
                let streak = SessionStats.streak(model.sessions)
                Text("\(streak) \(L("racha_label"))").font(.title2.bold())
            }
            Section(L("home_active_plan")) {
                if model.plan.exerciseIds.isEmpty {
                    Text(L("home_no_training_days"))
                } else {
                    Text(L("home_active_plan_exercises", model.plan.exerciseIds.count))
                }
            }
            Section(L("home_how_title")) {
                Text(L("home_how_1"))
                Text(L("home_how_2"))
                Text(L("home_how_3"))
            }
        }
        .navigationTitle(L("app_name"))
    }
}

struct LibraryView: View {
    @Environment(AppModel.self) private var model

    var body: some View {
        List(model.catalog.exercises.filter { $0.mode == model.mode }) { exercise in
            NavigationLink(value: Route.detail(exercise.id)) {
                VStack(alignment: .leading) {
                    Text(exercise.text(appLanguage).name).font(.headline)
                    Text("\(model.catalog.zone(exercise.zone, appLanguage)) · \(L("level_n", exercise.level))")
                        .font(.subheadline).foregroundStyle(.secondary)
                }
            }
        }
        .navigationTitle(L("library_title"))
    }
}

struct ExerciseDetailView: View {
    let exerciseId: String
    @Environment(AppModel.self) private var model

    var body: some View {
        if let exercise = model.catalog.exercise(exerciseId) {
            let text = exercise.text(appLanguage)
            List {
                ExerciseDemoView(exerciseId: exerciseId, name: text.name)
                    .frame(height: 280)
                Text(text.description)
                Section(I("key_points")) { ForEach(text.keyPoints, id: \.self) { Text($0) } }
                Section(I("common_errors")) { ForEach(text.errors, id: \.self) { Text($0) } }
                Section {
                    NavigationLink(L("session_camera_ai"), value: Route.cameraSession(exerciseId))
                    NavigationLink(L("session_manual_btn"), value: Route.liveSession(exerciseId))
                }
            }
            .navigationTitle(text.name)
        }
    }
}
