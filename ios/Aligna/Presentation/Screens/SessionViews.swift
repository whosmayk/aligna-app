import SwiftUI

struct LiveSessionView: View {
    let exerciseId: String
    @Binding var path: [Route]
    @Environment(AppModel.self) private var model
    @State private var reps = 0

    var body: some View {
        VStack(spacing: 16) {
            ExerciseDemoView(exerciseId: exerciseId, name: model.catalog.exercise(exerciseId)?.text(appLanguage).name ?? "")
                .frame(maxHeight: 320)
            Text(L("session_manual_hint")).foregroundStyle(.secondary)
            Stepper(value: $reps, in: 0...999) {
                Text("\(L("session_reps_ok")): \(reps)").font(.title2.bold())
            }
            Button(L("summary_title")) { path.append(.summary(exerciseId, reps)) }
                .buttonStyle(.borderedProminent)
        }
        .padding()
        .navigationTitle(L("session_manual"))
    }
}

struct CameraSessionView: View {
    let exerciseId: String

    var body: some View {
        ContentUnavailableView(L("session_camera_ai"), systemImage: "camera", description: Text(I("camera_pending")))
    }
}

struct SummaryView: View {
    let exerciseId: String
    let reps: Int
    @Binding var path: [Route]
    @Environment(AppModel.self) private var model
    @State private var effort = 3.0

    var body: some View {
        Form {
            Text(L("summary_reps", reps, model.catalog.exercise(exerciseId)?.text(appLanguage).name ?? ""))
            Section("\(L("summary_pain")): \(Int(effort))") {
                Slider(value: $effort, in: 1...10, step: 1)
            }
            Button(I("save")) {
                model.record(WorkoutSession(exerciseId: exerciseId, date: .now, correctReps: reps,
                                            totalReps: reps, painOrEffort: Int(effort)))
                path.removeAll()
            }
        }
        .navigationTitle(L("summary_title"))
    }
}
