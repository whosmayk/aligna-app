import SwiftUI

struct HistoryView: View {
    @Environment(AppModel.self) private var model

    var body: some View {
        let stats = SessionStats(model.sessions)
        List {
            Section {
                HStack {
                    StatTile(value: stats.total, label: L("stat_sessions"))
                    StatTile(value: stats.correctReps, label: L("stat_reps"))
                    StatTile(value: stats.lastSevenDays, label: L("stat_week"))
                }
            }
            if model.sessions.isEmpty {
                Section { Text(L("empty_history")).foregroundStyle(.secondary) }
            }
            ForEach(model.sessions) { session in
                VStack(alignment: .leading) {
                    HStack {
                        Text(model.catalog.exercise(session.exerciseId)?.text(appLanguage).name ?? session.exerciseId)
                        Spacer()
                        Text(L("reps_fraction", session.correctReps, session.totalReps)).bold()
                    }
                    HStack {
                        Text(session.date.formatted(date: .abbreviated, time: .shortened))
                        Spacer()
                        if let effort = session.painOrEffort { Text(L("pain_chip", effort)) }
                    }
                    .font(.caption).foregroundStyle(.secondary)
                }
            }
        }
        .navigationTitle(L("history_title"))
    }
}

private struct StatTile: View {
    let value: Int
    let label: String

    var body: some View {
        VStack {
            Text("\(value)").font(.title.bold()).monospacedDigit()
            Text(label).font(.caption).multilineTextAlignment(.center).foregroundStyle(.secondary)
        }
        .frame(maxWidth: .infinity)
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
            ReminderSection()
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

private struct ReminderSection: View {
    @State private var isOn = ReminderScheduler().isOn
    @State private var hour = ReminderScheduler().hour
    @State private var denied = false

    var body: some View {
        Section(L("reminder_title")) {
            Toggle(L("reminder_enable_at", hour), isOn: $isOn)
            Stepper(value: $hour, in: 0...23) { Text(String(format: "%02d:00", hour)) }
            if denied { Text(L("reminder_rationale")).font(.footnote).foregroundStyle(.secondary) }
        }
        .onChange(of: isOn) { apply() }
        .onChange(of: hour) { if isOn { apply() } }
    }

    private func apply() {
        Task {
            let scheduler = ReminderScheduler()
            if isOn {
                denied = !(await scheduler.enable(hour: hour))
                if denied { isOn = false }
            } else {
                scheduler.disable()
            }
        }
    }
}
