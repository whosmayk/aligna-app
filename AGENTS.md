# AGENTS.md — FormCheck AI

> Greenfield repo. Only source of truth is `FormCheck_AI_Plan_Completo_InnovaTec.md`. No code, no Gradle project, no git yet.

## What this is
Android app (Kotlin): exercise demo videos + real-time on-device posture correction via camera. Dual mode: Rehabilitación / Entrenamiento. Offline-first, privacy by design.

## Stack (do not substitute without reason)
- Kotlin + Jetpack Compose + Navigation Compose
- MVVM + Clean Architecture, Hilt for DI
- CameraX + MediaPipe Pose Landmarker (33 landmarks)
- Room (Sesión/Ejercicio/Plan) + DataStore (settings/plans)
- Media3 (ExoPlayer) for videos, native TextToSpeech, WorkManager for reminders
- Coroutines + Flow

## Hard constraints
- 100% on-device inference. Never send images/video to servers.
- Offline must work (videos + model bundled or downloaded on demand, not streamed).
- Medical disclaimer visible from first build. Never emit diagnoses — technique feedback only.
- Angle-from-landmarks + per-exercise configurable rule thresholds (e.g. squat: knee angle, knee-over-toe, torso lean). No hardcoded magic numbers in UI.
- Degraded mode for low-end devices: video + timer without IA.

## Build order (from plan roadmap)
1. Phase 0: init Android Studio project + packages/architecture base.
2. Phase 1: full UI + Room/DataStore + Media3 playback, 12–15 exercises with placeholder videos. No IA yet.
3. Phase 2: CameraX + MediaPipe + skeleton overlay + angle calc + rep counting + error rules.
4. Phase 3: visual/voice feedback + PiP demo video + session summary + pain/effort (1–10) log.
5. Phase 4: weekly plans, notifications, history/stats, onboarding, permission/error handling.
6. Validate each phase before advancing. UI-first, MediaPipe only after screens + data exist.

## When initializing the project
- Standard Android structure expected: `app/src/main/java/...` with `data/`, `domain/`, `presentation/` layers.
- Use Gradle wrapper (`./gradlew assembleDebug`, `./gradlew test`) once created — currently no build files exist.
- Keep APK size in mind: videos via on-demand download by category, MP4 H.264 720p, not bundled all at once.
- Physical-device testing required for camera/IA (emulator insufficient); optimize camera resolution + inference frequency for battery/FPS.
