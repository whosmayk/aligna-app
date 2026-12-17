import SwiftUI

@main
struct AlignaApp: App {
    @State private var model = AppModel()

    var body: some Scene {
        WindowGroup {
            root.environment(model)
        }
    }

    @ViewBuilder private var root: some View {
        #if DEBUG
        // Abre directamente la sesión con cámara de un ejercicio (pruebas en simulador).
        if let id = ProcessInfo.processInfo.environment["ALIGNA_CAMERA_EXERCISE"] {
            NavigationStack { CameraSessionView(exerciseId: id, path: .constant([])) }
        } else {
            RootView()
        }
        #else
        RootView()
        #endif
    }
}
