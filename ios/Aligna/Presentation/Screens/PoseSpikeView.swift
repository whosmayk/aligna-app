import PhotosUI
import SwiftUI

/// Prueba técnica (solo depuración): modelo heavy sobre una foto elegida.
struct PoseSpikeView: View {
    @State private var item: PhotosPickerItem?
    @State private var result = ""

    var body: some View {
        Form {
            PhotosPicker(I("pick_photo"), selection: $item, matching: .images)
            Text(result)
        }
        .navigationTitle(I("pose_spike"))
        .onChange(of: item) {
            Task {
                guard let data = try? await item?.loadTransferable(type: Data.self), let image = UIImage(data: data) else { return }
                result = "…"
                do {
                    let model = try await PoseModelStore().ensure(.heavy)
                    let detector = try PoseDetector(modelURL: model)
                    let start = ContinuousClock.now
                    let pose = try detector.detect(image)
                    result = "landmarks: \(pose?.count ?? 0) · \(ContinuousClock.now - start)"
                } catch {
                    result = String(describing: error)
                }
            }
        }
    }
}
