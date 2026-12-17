import SwiftUI

struct OnboardingView: View {
    @Environment(AppModel.self) private var model

    var body: some View {
        ScrollView {
            VStack(spacing: 20) {
                Text(L("onboarding_title")).font(.largeTitle.bold())
                Text(L("onboarding_body"))
                Text(L("onboarding_camera_tip")).foregroundStyle(.secondary)
                VStack(spacing: 6) {
                    Text(L("disclaimer_title")).font(.headline)
                    Text(L("medical_disclaimer")).font(.footnote)
                }
                .padding()
                .background(.quaternary, in: RoundedRectangle(cornerRadius: 16))
                Button(L("disclaimer_ok")) { model.onboardingDone = true }
                    .buttonStyle(.borderedProminent)
            }
            .multilineTextAlignment(.center)
            .padding(24)
        }
    }
}

struct ModeSelectionView: View {
    @Environment(AppModel.self) private var model

    var body: some View {
        ScrollView {
            VStack(spacing: 16) {
                Text(L("mode_pick")).font(.largeTitle.bold())
                card(.rehab, L("mode_rehab"), L("mode_rehab_desc"))
                card(.training, L("mode_training"), L("mode_training_desc"))
                Text(L("mode_change_hint")).font(.footnote).foregroundStyle(.secondary)
            }
            .padding(24)
        }
    }

    private func card(_ mode: TrainingMode, _ title: String, _ detail: String) -> some View {
        Button { model.mode = mode } label: {
            VStack(alignment: .leading, spacing: 4) {
                Text(title).font(.title2.bold())
                Text(detail).foregroundStyle(.secondary)
            }
            .multilineTextAlignment(.leading)
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding()
        }
        .buttonStyle(.bordered)
    }
}
