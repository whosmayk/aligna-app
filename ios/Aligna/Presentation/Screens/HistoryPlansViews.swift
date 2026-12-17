import SwiftUI

struct HistoryView: View {
    @Environment(AppModel.self) private var model

    var body: some View {
        List(model.sessions) { session in
            VStack(alignment: .leading) {
                Text(model.catalog.exercise(session.exerciseId)?.text(appLanguage).name ?? session.exerciseId)
                Text("\(session.date.formatted()) · \(L("reps_fraction", session.correctReps, session.totalReps))")
                    .font(.caption).foregroundStyle(.secondary)
            }
        }
        .overlay {
            if model.sessions.isEmpty { ContentUnavailableView(I("no_sessions"), systemImage: "chart.bar") }
        }
        .navigationTitle(L("history_title"))
    }
}

struct PlansView: View {
    @Environment(AppModel.self) private var model

    var body: some View {
        @Bindable var model = model
        Form {
            Section(I("days")) {
                ForEach(1...7, id: \.self) { day in
                    Toggle(Calendar.current.weekdaySymbols[day - 1].capitalized, isOn: Binding(
                        get: { model.plan.days.contains(day) },
                        set: { if $0 { model.plan.days.insert(day) } else { model.plan.days.remove(day) } }))
                }
            }
            Section(L("tab_library")) {
                ForEach(model.catalog.exercises.filter { $0.mode == model.mode }) { exercise in
                    Toggle(exercise.text(appLanguage).name, isOn: Binding(
                        get: { model.plan.exerciseIds.contains(exercise.id) },
                        set: { on in
                            model.plan.exerciseIds.removeAll { $0 == exercise.id }
                            if on { model.plan.exerciseIds.append(exercise.id) }
                        }))
                }
            }
        }
        .navigationTitle(L("plans_title"))
    }
}
