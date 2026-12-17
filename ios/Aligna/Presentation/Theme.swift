import SwiftUI

extension Color {
    init(hex: UInt32) {
        self.init(red: Double((hex >> 16) & 0xFF) / 255, green: Double((hex >> 8) & 0xFF) / 255,
                  blue: Double(hex & 0xFF) / 255)
    }
}

/// Aqua en rehabilitación y volt en entrenamiento, con tono más oscuro sobre fondo claro.
func modeColor(_ mode: TrainingMode?, _ scheme: ColorScheme) -> Color {
    switch (mode ?? .rehab, scheme) {
    case (.rehab, .dark): Color(hex: 0x5FF0D0)
    case (.rehab, _): Color(hex: 0x0E7C6B)
    case (.training, .dark): Color(hex: 0xC6FF3D)
    case (.training, _): Color(hex: 0x4D7C0F)
    }
}
