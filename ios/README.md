# Aligna iOS

SwiftUI, iOS 18+ (bundle `com.aligna.health`). Abre `ios/Aligna.xcodeproj` con Xcode.

Capas: `Domain/` → `Data/` → `Analysis/` → `Presentation/`, como en Android.
La carpeta `../shared/` se copia dentro de la app.

```bash
xcodebuild test -project ios/Aligna.xcodeproj -scheme Aligna -destination 'platform=iOS Simulator,name=iPhone 17 Pro'
```

`Resources/Localizable.xcstrings` se genera con `python3 tools/shared/export.py`; los textos
propios de iOS están en `Resources/IOS.xcstrings`.

## Todavía no hace
Voz, descanso,
recordatorios, contacto y valoración.

## Datos
SwiftData guarda sesiones y plan por cuenta (`SessionRow`, `PlanRow`); cambiar de usuario no mezcla datos.
`FirestoreAccountSync` usa el esquema de Android (`usuarios/{uid}/sesiones`, `planes/activo`, `preferencias/actuales`):
sube lo local, baja lo remoto y en plan y preferencias gana el `updatedAt` más reciente. De las preferencias solo toca
`mode` y `updatedAt`, para no pisar idioma ni tema de Android. Las reglas de mezcla están en `SyncMerge` con pruebas.

## Firebase
Proyecto `aligna-258c5`, el mismo de Android (correo y contraseña, con verificación).
`Aligna/Resources/GoogleService-Info.plist` **no se versiona** (el repositorio es público):
descárgalo de la consola de Firebase (app "Aligna iOS") y déjalo en esa carpeta.
Sin él, las compilaciones de depuración usan una cuenta de vista previa.

## Sesión con cámara
Cámara frontal + MediaPipe heavy (`liveStream`); las reglas y el conteo vienen de `shared/rules`.
En el simulador (sin cámara), depuración admite una foto fija:

```bash
SIMCTL_CHILD_ALIGNA_CAMERA_EXERCISE=squat SIMCTL_CHILD_ALIGNA_CAMERA_IMAGE=/ruta/foto.jpg xcrun simctl launch booted com.aligna.health
```

## MediaPipe
Paquete oficial por Swift Package Manager (`google-ai-edge/mediapipe` 1.4.0). El modelo heavy
se descarga y verifica igual que en Android.
