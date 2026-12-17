# Aligna iOS

SwiftUI, iOS 17+ (bundle `com.aligna.health`). Abre `ios/Aligna.xcodeproj` con Xcode.

Capas: `Domain/` → `Data/` → `Analysis/` → `Presentation/`, como en Android.
La carpeta `../shared/` se copia dentro de la app.

```bash
xcodebuild test -project ios/Aligna.xcodeproj -scheme Aligna -destination 'platform=iOS Simulator,name=iPhone 17 Pro'
```

`Resources/Localizable.xcstrings` se genera con `python3 tools/shared/export.py`; los textos
propios de iOS están en `Resources/IOS.xcstrings`.

## Todavía no hace
Firebase (la cuenta es de vista previa), guardado en disco, cámara en vivo, voz,
recordatorios, contacto y valoración.

## MediaPipe
Paquete oficial por Swift Package Manager (`google-ai-edge/mediapipe` 1.4.0). El modelo heavy
se descarga y verifica igual que en Android.
