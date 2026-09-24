# AGENTS.md — Aligna (`com.aligna.health`)

> Background: `FormCheck_AI_Plan_Completo_InnovaTec.md` is the original product plan. Code is now source of truth; trust build files over prose when they conflict.

Android app (Kotlin + Compose): exercise demos + on-device posture correction. Dual mode Rehabilitación/Entrenamiento. Offline-first, privacy by design.

## Commands (exact — agent will guess these wrong)
- `export JAVA_HOME=/Users/whosmayk/.gradle/jdks/jdk-17/Contents/Home` first. Studio JBR is Java 25 and breaks Gradle 8.13.
- `./gradlew assembleDebug` (AGP 8.13.2 / Gradle 8.13 / Kotlin 2.0.20 — see `gradle/libs.versions.toml`, never hardcode versions elsewhere).
- Focused test: `./gradlew testDebugUnitTest --tests "com.aligna.health.analysis.AnalysisTest"` (only pure-JVM suite: angles, 33-pt FakePose, RepCounter).
- Install: `adb -r app/build/outputs/apk/debug/app-debug.apk`. Emulator is usually at `127.0.0.1:6555`.- After any `tasks-vision` bump (current `0.10.26`): `zipalign -c -P 16 -v 4 app-debug.apk | grep tasks-vision` must print `Verification successful`.

## Versioning (user rule — always follow)
- `versionCode` +1 on every release. `versionName`: minor patches `x.x.1` … `x.x.9` max, then roll to `x.1.0` (e.g. `0.7.9` → `0.8.0`). Changes affecting features/navigation/data bump the middle number directly (e.g. `0.7.0` → `0.8.0`).

## Never do
- No `applicationIdSuffix` in any build type (`app/google-services.json` is pinned to `com.aligna.health`, Firebase project `aligna-258c5`).
- No `FOREGROUND_SERVICE` permission (no FGS used). Manifest stays at `INTERNET / ACCESS_NETWORK_STATE / CAMERA / POST_NOTIFICATIONS` + `camera.required=false`.
- `MainActivity` must stay `FragmentActivity` (Biometric) and read `UiPrefs` synchronously before `super.onCreate` — no `runBlocking` on startup, no `!!`.
- 100% on-device pose inference. Room holds health data (`Sesion/Ejercicio/Plan/User`); Firestore holds only `mensajes_contacto / valoraciones / perfiles` with `SyncResult.SYNCED/QUEUED`. Never send images/video or health rows to Firestore.
- Disclaimer visible from first build; technique feedback only, never diagnoses.
- Rule thresholds live in `analysis/ExerciseRules.kt` + `R.string.rule_*` — no magic numbers in UI. Videos MP4 H.264 720p on-demand, not bundled.

## Where things live (single `:app` module)
- `data/` Room (`aligna.db`, `fallbackToDestructiveMigration`) + `data/prefs/UiPrefs.kt` (`SharedPreferences "aligna_ui"` for lang/theme + `modo_ui` mirror, sync-safe) vs `data/prefs/PrefsRepository.kt` + `AlignaApp.prefsStore` (DataStore for the rest; `setModo` mirrors into `UiPrefs` for live theme recolor). DI in `di/AppModule.kt` (`SingletonComponent`).
- Dual theme: `presentation/theme/Theme.kt` picks palette by modo (rehab sage / training lime) × tone by theme setting (light/dark/system). Tokens via `LocalAlignaTokens` (`heroSurface/heroContent/accentLabel`); no hardcoded `Aligna*` colors in screens (brand gradients in Auth/Onboarding + semantic camera feedback colors excepted).
- `domain/` models + repository interfaces; `data/repository/` impls; `presentation/` screens + `vm/` + `navigation/NavGraph.kt`.
- `analysis/` (`PoseLandmarkerHelper` LIVE_STREAM, throttle 33ms; `ModelManager`; `FakePoseProvider`; `RepCounter`), `camera/` (`CameraSessionScreen` = `SessionViewer`+`SessionPanel`, `PoseOverlay`), `speech/VoiceCoach.kt` (`engineOk` gate), `work/ReminderWorker.kt`, `i18n/LocaleManager.kt`.
- Nav option A: bottom tabs only `HOME/LIBRARY/HISTORY/PLANS`; drawer only secondaries (`PROFILE/CONTACT/RATE/TERMS/SETTINGS`); `NO_CHROME = SPLASH/LOGIN/REGISTER/RECOVERY/ONBOARDING/MODE_SELECTION`; `goTab { saveState, restoreState, singleTop }`.
- i18n ES/EN/PT: `res/values/ + values-en/ + values-pt/strings.xml` must stay in parity (chrome, rules, voice, exercise content via `data/seed/ExerciseContent.kt`). Auth is local only: PIN SHA-256 + recovery word + `BiometricPrompt`.

## UI contract (learned from scroll fixes — do not regress)
- Header goes *inside* the lazy container (`LazyColumn` / `LazyVerticalGrid` with `GridItemSpan(maxLineSpan)`), never fixed above a small scroll area.
- Landscape = `BoxWithConstraints(maxWidth > maxHeight)`; every landscape branch needs `verticalScroll`. Centered portrait columns need it too for short screens.
- Remote origin `git@github.com:whosmayk/aligna-app.git`, branch `main`. Never commit secrets.

## Emulator limits
- No camera / no TTS → `FakePoseProvider` `[DEMO]` mode + `Voz N/D` button is expected, not a bug. Physical device required for real pose/voice; keep camera resolution + inference frequency low for battery/FPS.
