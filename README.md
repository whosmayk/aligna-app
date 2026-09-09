# Aligna — Muévete bien. Move well.
App Android (Kotlin + Compose) de rehabilitación y entrenamiento con corrección de postura on-device.

## Fase 0 — base generada
- Package `com.aligna.health`, minSdk 26 / targetSdk 36 / compileSdk 36
- MVVM + Clean (data/domain/presentation), Hilt, Room, DataStore, Navigation Compose
- Deps declaradas: CameraX, MediaPipe tasks-vision (Pose Landmarker 33 pts), Media3, WorkManager
- 10 destinos de navegación + disclaimer médico desde el primer build
- Sin IA funcional aún (Fase 2 pausada hasta tener físico; emulador usa mock)

## Abrir
1. Android Studio Ladybug+ con SDK Platform 36 (te pedirá instalarlo al abrir).
2. Open → carpeta ProyectoInnovaTec → Sync → Run en emulador.
3. `./gradlew assembleDebug` para APK debug.

## Privacidad
100% on-device. Nada de imagen/video sale del móvil. Offline-first.
