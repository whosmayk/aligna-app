# Aligna iOS — Documento de arranque

> **Estado al 2026-12-16 (`main` 0.15.0):** ya están mergeados el modelo heavy con selector (#1), la actualización de librerías (#2), «Eliminar cuenta» en Android (#4) y las 14 animaciones en `shared/animations/` (#5), que reemplazan a los videos. Donde este documento hable de videos `.webm`, del modelo *lite*, de que no existe «Eliminar cuenta» o de PRs abiertos, describe el estado anterior (`adf9f76`). Las preguntas de la sección 5 sobre animaciones quedaron resueltas (figura con cuerpo).

> Solo documentación. No hay código iOS todavía. Base: `main` @ `adf9f76` (app 0.12.0, versionCode 11).
> Complementa el plan de alto nivel («Plan de desarrollo de Aligna para iOS (y modelo heavy)»), que cubre inventario, arquitectura y `shared/`; aquí se baja a nivel de arranque.
>
> Leyenda: **[V]** verificado leyendo el código en `adf9f76` · **[I]** inferido o criterio de diseño, hay que comprobarlo al implementar.

## Decisiones de Miguel (2026-12-16)

1. **Sin usuarios de producción**, solo pruebas: no hay migración de cuentas locales; se puede borrar la tabla `usuarios` sin más.
2. **Videos:** se descarta depender de videos pesados. Se prefiere **animaciones simples** del ejercicio, o en su defecto videos más ligeros. Recomendación en 3.3 punto 1: esqueleto animado desde keyframes en `shared/`.
3. **Idioma en iOS:** sigue el idioma del sistema (sin selector interno).
4. **Eliminar cuenta en Android:** sí; lo implementa otro hilo. iOS lo hará con el mismo diseño (2.7).

## 0. Resumen ejecutivo

1. **Repo:** monorepo `whosmayk/aligna-app`, pero **no mover Android ahora**. Añadir `ios/` y `shared/` junto al proyecto Android actual; mover a `android/` solo después, cuando no haya PRs abiertos y iOS tenga forma (sección 1.3).
2. **Cuentas:** mismo proyecto Firebase (`aligna-258c5`), nueva app iOS, mismo esquema Firestore. Un cambio previo es necesario: **hoy la app no tiene «borrar cuenta»** [V] y Apple lo exige para publicar en App Store (sección 2.7). Android lo recibe en otro hilo; iOS reutiliza el mismo diseño.
3. **Cuentas locales (PIN/palabra de recuperación):** en el código actual **ya no se usan**. La tabla Room `usuarios` (`UserEntity` con `pinHash`/`recoveryWord`) existe pero ningún DAO, repositorio ni pantalla la lee o escribe [V]. iOS no necesita migración: nació sin ellas. Se puede borrar la tabla en Android sin migrar nada: no hubo usuarios de producción (sección 2.5).
4. **Paridad:** 22 rutas y ~14 capacidades transversales mapeadas en la sección 3. Los bloqueos reales son: los videos `.webm` (AVPlayer no los reproduce; se sustituyen por animaciones, ver 3.3) y la integración de MediaPipe en iOS.
5. **Primer paso concreto:** esqueleto de `shared/` (ejercicios, umbrales, strings) + proyecto Xcode vacío con Firebase Auth funcionando contra el mismo proyecto Firebase.

---

## 1. Layout del repo

### 1.1 Estado actual [V]
- Raíz = proyecto Gradle: `settings.gradle.kts` con `include(":app")`, `build.gradle.kts`, `gradle/`, `gradlew`, `app/` (único módulo, paquete `com.aligna.health`).
- `app/google-services.json` fijado a `com.aligna.health` y proyecto Firebase `aligna-258c5`.
- `firestore.rules` en la raíz (compartido de hecho por cualquier cliente).
- Documentación suelta en la raíz (`AGENTS.md`, `Aligna_Arquitectura.md`, `README.md`, reporte, xlsx).
- Sin CI. Dos PRs de Android en curso según las notas del proyecto (#1 modelo heavy, #2 actualización de librerías) [I: no verificado en esta sesión; ver `gh api repos/whosmayk/aligna-app/pulls`].

### 1.2 Layout propuesto (destino)

```
aligna-app/
├── android/                 # proyecto Gradle actual (destino final, ver 1.3)
│   ├── app/
│   ├── gradle/  gradlew  settings.gradle.kts  build.gradle.kts
├── ios/                     # proyecto Xcode / SwiftUI (nuevo)
│   ├── Aligna.xcodeproj
│   ├── Aligna/              # fuentes Swift
│   └── AlignaTests/
├── shared/                  # fuente única de verdad, sin código de plataforma
│   ├── exercises/exercises.json        # id, modo, zona, nivel, video, reglas
│   ├── thresholds/thresholds.json      # umbrales de ExerciseRules
│   ├── i18n/{es,en,pt}.json            # textos comunes (origen → generan strings.xml / .xcstrings)
│   ├── firestore/schema.md  + firestore.rules
│   └── golden/                         # pruebas de oro: poses → evaluación esperada
├── docs/                    # IOS_KICKOFF.md, BENCHMARK_POSE.md, etc.
├── .github/workflows/       # CI por plataforma con filtros de ruta
└── README.md  AGENTS.md
```

`firestore.rules` pasa a `shared/firestore/` (o se queda en raíz: `firebase.json` debe apuntar a donde esté).

### 1.3 ¿Mover Android a `android/` ahora? — **Recomendación: no, todavía**

Qué implica mover [I, salvo donde se indica]:

| Aspecto | Efecto de moverlo a `android/` | Riesgo |
|---|---|---|
| Android Studio | Hay que abrir `android/` como proyecto; los `.idea/` y el caché de Gradle del proyecto actual se reconstruyen. | Bajo, pero rompe el flujo diario de Miguel y de los otros 3 integrantes. |
| Gradle | Los archivos de build se mueven juntos, así que `include(":app")` sigue valiendo. La ruta `app/google-services.json` no cambia respecto a su módulo. | Bajo si se mueve todo el bloque `app/ gradle/ gradlew* *.kts gradle.properties` junto. |
| Rutas hardcodeadas | `AGENTS.md` documenta comandos desde la raíz (`./gradlew ...`, `app/build/outputs/...`); scripts locales y `adb install` cambian. **[V]** `AGENTS.md` los lista. | Medio: documentación y hábitos. |
| PRs abiertos | PR #1 y #2 tocan `app/` y `gradle/libs.versions.toml`. Un `git mv` masivo los deja en conflicto de renombrado. | **Alto** mientras estén abiertos. |
| Historial git | `git mv` conserva el seguimiento de renombres, pero `git blame` exige `--follow`; la guía de código (`Guia_codigo_Aligna.md`) cita rutas `app/src/...` y quedaría desfasada. **[V]** la guía usa `file:line`. | Medio. |
| Firebase | El `google-services.json` solo se mueve con el módulo. Sin cambios en consola. | Bajo. |
| Clon local con cambios sin commitear de Miguel | Mover con cambios sin commitear complica el `git mv`. | Medio, se evita esperando a que esté limpio. |

**Plan recomendado:**
1. **Ahora:** añadir `ios/`, `shared/` y `docs/` en la raíz, sin tocar `app/`. Android sigue compilando igual y los PRs abiertos no se ven afectados.
2. **Más tarde (hito: PR #1 y #2 fusionados, clon local limpio, primera pantalla iOS funcionando):** un único PR «mueve Android a `android/`» que solo contenga el movimiento, más la actualización de `AGENTS.md`, la guía de código y los workflows. Se hace en una tarde y se verifica con `./gradlew assembleDebug` y `testDebugUnitTest`.
3. Si nunca se hace, no pasa nada grave: `ios/` y `shared/` conviven con `app/` en la raíz. Solo se pierde simetría estética.

Alternativa descartada: dos repos separados. Rompe la fuente única en `shared/` y duplica las reglas de Firestore.

### 1.4 Convenciones de versión
`AGENTS.md` fija la regla de versionado de Android (patch hasta .9, luego minor). **iOS debe llevar su propio `CFBundleShortVersionString`/build**, pero conviene mantener el mismo número de versión de producto para saber qué funciones tiene cada plataforma [I]. Etiquetas git sugeridas: `android-v0.13.0`, `ios-v0.1.0`.

---

## 2. Cuentas multiplataforma

### 2.1 Estado actual en Android [V]
- **Identidad:** Firebase Auth por email + contraseña (mínimo 8 caracteres), con **verificación de email obligatoria**: sin email verificado no hay sesión (`AuthRepository.session` solo emite uid si `isEmailVerified`). Recuperación por correo (`sendPasswordResetEmail`). Nombre visible en `displayName`.
- **Sesión local:** el uid se guarda en DataStore (`PrefsRepository.SESSION_USER`) y filtra todo en Room por `ownerUid`.
- **Datos en Firestore** bajo `usuarios/{uid}/…` (reglas: solo el propio uid; el documento `usuarios/{uid}` no se puede leer/escribir, solo sus subcolecciones; colecciones raíz heredadas bloqueadas).
- **Sincronización** (`AccountSyncRepository`): local-first; al iniciar sesión sube lo local y baja lo remoto.
- **No hay** función de borrar cuenta, ni cambio de email, ni cambio de contraseña dentro de la app [V: `AuthRepository` no los define].

### 2.2 Proyecto Firebase e iOS
1. **Mismo proyecto** `aligna-258c5`. Mismo Auth, mismo Firestore: es lo que da sincronización «gratis».
2. En consola Firebase → *Añadir app → iOS*. **Bundle ID** recomendado: `com.aligna.health` (igual que Android; no es obligatorio pero evita confusión) [I].
3. Descargar `GoogleService-Info.plist`; se añade al target iOS. Esto **no se sube a git** si se decide tratarlo como secreto; en la práctica la clave de API de Firebase cliente no es secreta, pero `AGENTS.md` dice «Never commit secrets»: decidir una política y aplicarla igual a `google-services.json`, que **sí está en el repo** [V]. Se propone mantener la misma política para ambos (versionar los dos y restringir la API key por bundle/paquete en Google Cloud Console).
4. Firebase iOS SDK por **Swift Package Manager** (`FirebaseAuth`, `FirebaseFirestore`). Persistencia offline de Firestore viene activada por defecto en iOS [I], equivalente al comportamiento actual de Android.
5. **Apple ID gratuito:** sirve para Firebase Auth email/contraseña y Firestore (no requieren capacidades pagadas). **No** se puede usar Sign in with Apple ni notificaciones push; no se necesitan [I]. Firma de 7 días, sin TestFlight.
6. **Sign in with Apple:** Apple solo lo exige si se ofrecen inicios de sesión con terceros (Google, etc.). Con email/contraseña propio **no es obligatorio** [I: guideline 4.8, verificar al publicar].

### 2.3 Esquema Firestore (contrato compartido) [V]

Todas las rutas: `usuarios/{uid}/<colección>/<doc>`.

| Colección / doc | Campos | Tipos | Quién escribe | Resolución de conflictos |
|---|---|---|---|---|
| `sesiones/{sessionId}` | `exerciseId` (string), `date` (epoch ms), `correctReps` (int), `totalReps` (int), `painOrEffort` (int o null) | `sessionId` = UUID v4 en string (`UUID.randomUUID()`) | Android hoy | Solo se crean; se fusionan por unión. No hay borrado ni edición. |
| `planes/activo` | `name`, `exerciseIds` (**CSV** de ids), `days` (**CSV** de enteros), `updatedAt` (ms) | Un único plan activo por usuario | Android hoy | Gana el de `updatedAt` mayor. |
| `preferencias/actuales` | `mode` (`REHABILITACION`/`ENTRENAMIENTO`/null), `restSecs` (int, def. 60), `language` (`es`/`en`/`pt`), `theme` (`system`/`light`/`dark`), `updatedAt` | | Android hoy | Gana el de `updatedAt` mayor. |
| `perfiles/perfil` | mapa libre + `uid` + `ts` | | `CloudRepository.saveProfile` | Último que escribe. |
| `valoraciones/actual` | `stars` (+ campos de `saveRating`) | | `CloudRepository` | Último que escribe. |
| `mensajes_contacto/{auto-id}` | texto + metadatos de `saveMessage` | | `CloudRepository` | Solo crear/borrar. |

**Puntos de fricción entre plataformas** [V el lado Android, I el lado iOS]:
- **Días del plan:** Android guarda 1..7 con la numeración de `java.util.Calendar` (1 = domingo). `Calendar.weekday` de iOS (`Calendar.component(.weekday)`) también usa 1 = domingo, así que es compatible; documentarlo y fijarlo en una prueba.
- **Listas como CSV:** feo pero ya es el contrato; iOS lo imita. No migrarlo a arrays hasta que ambos clientes lo soporten y haya versión mínima.
- **`exerciseId`:** son los ids del seed (`squat`, `glute-bridge`, …). Deben salir de `shared/exercises/exercises.json` para que ninguna plataforma invente ids.
- **`painOrEffort` nulo:** `Int?` en Swift con `NSNull`/campo ausente; tratar ambos igual.
- **Fechas:** epoch ms como entero 64 bits. En Swift, `Int64`; nunca `Date` directo ni `Timestamp`.
- **Ajustes locales que NO sincronizan** [V: `AccountSettings` no los incluye]: recordatorio (`reminder_on`, `reminder_hour`), modo degradado, aceptación del disclaimer. En iOS tampoco; son por dispositivo.
- **Tolerancia a campos nuevos:** los lectores de ambas plataformas deben ignorar campos desconocidos para poder evolucionar el esquema.
- **Reglas:** `firestore.rules` ya sirve igual para iOS (autentica por uid). No requieren cambios para la sincronización.
- **Decisión vigente (Miguel, 2026-12-16):** sesiones, planes y preferencias sincronizan con Firestore también en iOS. `AGENTS.md` aún dice lo contrario y está desactualizado en ese punto [V: contradice el código]; corregirlo en el mismo PR que mueva `AGENTS.md`. Esto implica declarar **datos de salud/fitness** en la etiqueta de privacidad de App Store y en la sección de seguridad de datos de Google Play, y tener política de privacidad.

### 2.4 Login, registro y verificación en iOS
Mismo flujo que Android [V]:
1. **Registro:** `createUser(email, password)` → `updateProfile(displayName)` → `sendEmailVerification()` → pantalla «verifica tu correo» (con reenviar y «ya verifiqué» que recarga el usuario).
2. **Login:** `signIn` → `reload()` → si `!isEmailVerified`, volver a pantalla de verificación; si sí, guardar sesión y `sync(uid)`.
3. **Sesión:** `Auth.auth().addStateDidChangeListener`; solo se considera sesión válida si `isEmailVerified`.
4. **Códigos de error:** mismos códigos internos (`email`, `password`, `exists`, `invalid`, `network`, `provider`, `unknown`) mapeados desde `AuthErrorCode`, para reutilizar las mismas cadenas localizadas.
5. **Onboarding por cuenta:** Android guarda `onboarding_completed_uid` por dispositivo; iOS hace lo mismo (no se sincroniza) [V Android].
6. **Cuenta en iPhone y Android a la vez:** mismo email/contraseña → mismos datos. Probar con dos dispositivos o el simulador iOS + emulador Android.

### 2.5 Cuentas locales existentes (PIN + palabra de recuperación)
**Hallazgo [V]:** `UserEntity` (`username`, `pinHash`, `recoveryWord`, `createdAt`) sigue declarada en `AppDatabase` (versión 4), pero no existe ningún DAO que la consulte y `AuthRepository` solo usa Firebase. `AGENTS.md` aún describe «PIN SHA-256 + recovery word + BiometricPrompt», y el comentario de `AuthRepository` dice que «Room conserva validación de cuentas heredadas locales», pero **no hay código que la use** [V]. Es decir: no existe ya un camino de login local.

Consecuencias y propuesta:
- **iOS:** nada que migrar. No se implementa PIN, palabra de recuperación ni biometría de login.
- **Android:** si hubo usuarios con cuenta solo-local antes de la versión con Firebase, **sus datos locales con `ownerUid` antiguo/«» no se asocian a ninguna cuenta nueva** [I: no verificado qué ocurre con filas de `ownerUid = ""`; revisar `SesionDao.porOwner` antes de decidir]. **Decidido:** no hubo usuarios de producción, solo pruebas; basta ignorar esas filas.
- **Limpieza recomendada (PR Android aparte, sin migración de datos):** migración Room 4→5 que haga `DROP TABLE usuarios`, para no conservar `pinHash`/`recoveryWord` huérfanos. Actualizar `AGENTS.md` (auth, biometría, versión de MediaPipe, regla de Firestore).
- **Recuperación de acceso:** única vía = correo de restablecimiento de Firebase (`sendPasswordResetEmail`), igual en ambas plataformas. Ya no hay «palabra de recuperación».

### 2.6 Datos antes de iniciar sesión
`RepositoriesImpl` solo guarda sesiones/planes si hay `sessionUser` [V: `prefs.sessionUser.first() ?: return`]. Es decir, **la app exige cuenta para persistir historial**. iOS replica esto para no divergir. Si en el futuro se quiere «modo invitado», es una decisión de producto para ambas plataformas, no solo iOS.

### 2.7 Borrado de cuenta (requisito de App Store) — Android lo implementa otro hilo; iOS usa el mismo diseño
Apple exige que toda app que permita crear cuenta permita **iniciar el borrado dentro de la app** (guideline 5.1.1(v)) [I: verificar texto vigente al enviar]. Google Play pide algo equivalente (borrado de cuenta y de datos, con enlace web). Propuesta común (el hilo de Android debería seguirla para que ambas plataformas se comporten igual):
1. Pantalla `Perfil → Eliminar cuenta` con aviso claro y confirmación.
2. **Reautenticación** (contraseña) porque `user.delete()` exige login reciente.
3. Borrar los datos de Firestore: las seis subcolecciones conocidas (`sesiones`, `planes`, `preferencias`, `perfiles`, `valoraciones`, `mensajes_contacto`). Firestore no borra subcolecciones en cascada; desde el cliente hay que listar y borrar por lotes. Las reglas actuales ya lo permiten (`delete` por uid) [V]. Alternativa más robusta: la extensión de Firebase «Delete User Data» (requiere plan Blaze) [I].
4. `user.delete()` en Firebase Auth.
5. Limpiar Room/SwiftData local y preferencias.
6. Orden: datos primero, cuenta después; si algo falla a medias, mostrar error y permitir reintentar.
7. Si se quiere permitir reautenticar con la cuenta olvidada: primero restablecer contraseña.

### 2.8 Otras decisiones pendientes de cuentas
- ¿Cambio de contraseña/email desde la app? No existe hoy [V]; no bloquea.
- ¿Qué pasa si el usuario cambia de idioma/tema en iOS? Se sincroniza con `preferencias/actuales` y Android lo aplica: los valores `language` y `theme` son los de la tabla de 2.3. iOS debe respetarlos aunque su mecanismo de idioma sea distinto (sección 3).
- Política de privacidad pública y URL de soporte (necesarias para App Store).

---

## 3. Matriz de paridad

Estados: **No iniciado** (todos, aún no hay código iOS). Riesgo: **B**ajo / **M**edio / **A**lto.
Equivalente iOS propuesto: SwiftUI + SwiftData (iOS 17+, iPhone 15 Pro Max lo cumple) [I].

### 3.1 Pantallas (rutas de `Routes.kt` [V])

| Android (ruta → archivo) | Equivalente iOS | Estado | Riesgo | Notas |
|---|---|---|---|---|
| `SPLASH` → `Auth.kt` `SplashScreen` | `RootView` que decide destino según sesión | No iniciado | B | Decide: login / onboarding / home. |
| `LOGIN` → `LoginScreen` | `LoginView` (FirebaseAuth) | No iniciado | B | Sección 2.4. |
| `REGISTER` → `RegisterScreen` | `RegisterView` | No iniciado | B | Incluye aviso de verificación. |
| `RECOVERY` → `RecoveryScreen` | `RecoveryView` (email de restablecimiento) | No iniciado | B | Ya no es palabra de recuperación [V]. |
| `ONBOARDING` / `ACCOUNT_ONBOARDING` → `Onboarding.kt` | `OnboardingView` | No iniciado | B | Disclaimer visible desde el primer build (regla [V] de AGENTS.md). |
| `MODE_SELECTION` / `ACCOUNT_MODE_SELECTION` | `ModeSelectionView` | No iniciado | B | Valores `REHABILITACION`/`ENTRENAMIENTO`. |
| `HOME` → `Home.kt` | `HomeView` | No iniciado | M | Héroe, racha, plan activo, tiles; lógica `nextTrainingDay`. |
| `LIBRARY` → `Library.kt` | `LibraryView` (grid + filtro por modo) | No iniciado | B | Lee de `shared/exercises.json`. |
| `EXERCISE_DETAIL` → `Detail.kt` | `ExerciseDetailView` + reproductor | No iniciado | **A** | Videos `.webm` [V]; ver 3.3. |
| `LIVE_SESSION` → `Session.kt` `LiveSessionScreen` | `LiveSessionView` (temporizador + contador manual) | No iniciado | M | Modo sin cámara/degradado. |
| `CAMERA_SESSION` → `CameraSessionScreen.kt` | `CameraSessionView` (AVFoundation + MediaPipe + overlay) | No iniciado | **A** | Núcleo del producto; sección 3.3. |
| `SUMMARY` → `SummaryScreen` | `SummaryView` (reps, dolor/esfuerzo) | No iniciado | B | Guarda sesión y sincroniza. |
| `HISTORY` → `History.kt` | `HistoryView` | No iniciado | B | |
| `PLANS` → `Plans.kt` | `PlansView` (ejercicios, días, recordatorio) | No iniciado | M | Recordatorio = notificación local (3.2). |
| `SETTINGS` → `Settings.kt` | `SettingsView` | No iniciado | M | Idioma in-app es lo difícil. |
| `PROFILE` → `More.kt` `ProfileScreen` | `ProfileView` (hub) | No iniciado | B | Añadir «Eliminar cuenta». |
| `CONTACT` → `ContactScreen` | `ContactView` | No iniciado | B | Escribe `mensajes_contacto`. |
| `RATE` → `RateScreen` | `RateView` | No iniciado | B | Escribe `valoraciones/actual`. (Valorar en App Store es aparte.) |
| `TERMS` / `HELP` | `TermsView` / `HelpView` | No iniciado | B | Textos desde `shared/i18n`. |
| Dock flotante (`HOME/LIBRARY/HISTORY/PLANS`) | `TabView` personalizado | No iniciado | M | Estética «glass» propia; ver 3.4. |
| Estado de sync (`AccountSyncCard`) | `SyncStatusCard` | No iniciado | M | Android usa listeners por colección + red; en iOS usar `NWPathMonitor` + `SnapshotMetadata`. |

### 3.2 Funciones y capacidades

| Función Android | Cómo está hecha [V] | Equivalente iOS [I] | Estado | Riesgo |
|---|---|---|---|---|
| Detección de pose | MediaPipe `tasks-vision` 0.10.32, `PoseLandmarkerHelper` LIVE_STREAM, throttle 33 ms; modelo *lite* descargado en ejecución (`ModelManager`) | MediaPipe Tasks iOS (`MediaPipeTasksVision`, hoy vía CocoaPods) o Vision de Apple como plan B | No iniciado | **A** |
| Cámara | CameraX (frontal por defecto, `resolveSelector`) | `AVCaptureSession` + `AVCaptureVideoDataOutput` | No iniciado | M |
| Overlay de esqueleto | `PoseOverlay` (Canvas) | `Canvas`/`Path` en SwiftUI | No iniciado | B |
| Análisis y reglas | `Pose`, `PoseAnalysis` (ángulos), `ExerciseRules.evaluatePose`, `RepCounter` | Reescritura en Swift con **pruebas de oro compartidas** (`shared/golden`) | No iniciado | **A** (divergencia silenciosa) |
| Umbrales por ejercicio | `ExerciseRules.kt` (squat 85°/45°, lunge, pushup, plank…) | `shared/thresholds.json` leído por ambos | No iniciado | M |
| Ejercicios con reglas | squat, assisted-squat, lunge, pushup, plank, shoulder-press/flexion/rotation, romanian-deadlift, bent-over-row, glute-bridge, seated-knee-extension, hip-abduction, heel-raises; el resto → `EXERCISE_UNSUPPORTED` | Igual | No iniciado | M |
| Biblioteca | 14 ejercicios (7 rehab + 7 entreno), `ExerciseSeed` | `exercises.json` compartido | No iniciado | B |
| Contenido EN/PT | `ExerciseContent.kt` (la BD guarda ES y se superpone EN/PT) | `.xcstrings` / JSON compartido | No iniciado | M |
| Persistencia local | Room v4 (`ejercicios`, `sesiones`, `planes`, `usuarios`) | SwiftData | No iniciado | M |
| Preferencias | DataStore + `UiPrefs` (SharedPreferences) | `UserDefaults`/`@AppStorage` | No iniciado | B |
| Sync de cuenta | `AccountSyncRepository` (ver 2.3) | Misma lógica con Firebase iOS | No iniciado | M |
| Voz (TTS) | `VoiceCoach` con `engineOk`, sigue el idioma elegido | `AVSpeechSynthesizer` | No iniciado | B |
| Recordatorio diario | `ReminderWorker` (WorkManager, canal `aligna_reminders`), hora configurable | `UNUserNotificationCenter` con trigger de calendario repetido | No iniciado | B |
| Permisos | CAMERA, POST_NOTIFICATIONS; manifiesto mínimo | `NSCameraUsageDescription`, notificaciones | No iniciado | B |
| Idioma ES/EN/PT en la app | `LocaleManager` (cambio dentro de la app) | **Idioma del sistema** (decidido): `.xcstrings`, sin selector interno | No iniciado | B |
| Tema claro/oscuro/sistema + modo (aqua/volt) | `Theme.kt`, tokens `LocalAlignaTokens`, Space Grotesk | `Color` assets + `preferredColorScheme`; misma fuente (OFL) | No iniciado | B |
| Disclaimer médico | `Disclaimer.kt`, visible desde el inicio | Igual | No iniciado | B |
| Modo degradado (sin cámara) | `DEGRADED` + `FakePoseProvider` en emulador | Modo manual; en simulador no hay cámara | No iniciado | B |
| Dolor/esfuerzo | Campo `dolorOuEsfuerzo` en el resumen | Igual | No iniciado | B |
| Racha | Calculada en el VM de Home | Igual | No iniciado | B |
| Biometría | Dependencia declarada, **no usada** [V]; PR #2 la quita | No implementar | N/A | — |
| Háptico / pantalla siempre encendida | [I] no verificado | `UIImpactFeedbackGenerator`, `isIdleTimerDisabled` en sesión | No iniciado | B |
| Borrar cuenta | No existe [V] | Nuevo en ambas (2.7) | No iniciado | M |

### 3.3 Riesgos específicos de paridad

1. **Videos `.webm` → animaciones.** Las 11 URLs del seed apuntan a Wikimedia Commons en `.webm` [V]; `AVPlayer` no reproduce WebM de forma nativa [I], dependen de internet y `AGENTS.md` dice «MP4 H.264 720p», que el seed no cumple [V]. Además «Puente de glúteo» muestra el video de elevación de piernas [V: `glute-bridge` usa `LEGRAISE`] y varios ejercicios reutilizan videos ajenos (p. ej. «Elevación de talones» usa un burpee) [V]. Miguel prefiere animaciones simples o videos más ligeros. Opciones:

   | Opción | Peso | Offline | Compartido | Esfuerzo | Comentario |
   |---|---|---|---|---|---|
   | **A. Esqueleto animado desde keyframes en `shared/`** | KB (un JSON por ejercicio) | Sí | Sí, mismo JSON | Medio | Cada ejercicio = lista de poses clave (landmarks 2D normalizados o ángulos) e interpolación. Se dibuja con Canvas en Compose y en SwiftUI, reutilizando la lógica de `PoseOverlay`. Coincide con lo que el usuario ve en la sesión con cámara. Sin dependencias. |
   | B. Lottie (JSON vectorial) | Decenas de KB | Sí | Sí (`lottie-android`, `lottie-ios`) | Alto | Mejor aspecto, pero hay que diseñar 14 animaciones en After Effects/LottieFiles y se añade una librería a cada plataforma. |
   | C. Videos MP4 H.264 480p, 5–10 s en bucle | 0,3–1 MB c/u | Solo si se empaquetan | Sí | Medio | Mínimo cambio de código, pero hay que producirlos o conseguirlos con licencia y alojarlos. |
   | D. Mantener Wikimedia `.webm` | 1–10 MB c/u | No | No en iOS | — | Se descarta: no corre en iOS y no es offline. |

   **Recomendación: A.** Es offline, diminuta, idéntica en ambas plataformas, no requiere diseñador ni librerías y reaprovecha el esqueleto que la app ya dibuja. Para generarlos: partir de los umbrales de `ExerciseRules` (por ejemplo sentadilla de ~170° a 85° de rodilla) para crear 2–4 poses clave por ejercicio, revisar el resultado en pantalla y ajustar a mano. Si más adelante se quiere más pulido, Lottie (B) puede sustituir solo la capa de dibujo sin cambiar el modelo de datos. Contrato sugerido: `shared/animations/<exerciseId>.json` con `{ "fps": 30, "loop": true, "keyframes": [{ "t": 0.0, "landmarks": [[x,y], ...33] }, ...] }`, y una prueba de que todo `exerciseId` de `exercises.json` tiene su animación. Impacto: `videoUrl` deja de usarse en la UI del detalle; corrige de paso los videos equivocados.
2. **MediaPipe en iOS.** Distribución mediante CocoaPods [I, comprobar si ya hay Swift Package oficial al empezar]. Si bloquea, el plan B es Apple Vision (`VNDetectHumanBodyPoseRequest`), que da 19 puntos y no los 33 de MediaPipe, y eso cambia los cálculos: las reglas actuales usan landmarks de 33 puntos (`FakePose` de 33) [V]. Recomendación: mantener MediaPipe para que los resultados coincidan con Android.
3. **Modelo de pose.** El modelo *lite* se descarga sin checksum en Android [V `ModelManager`]; el PR #1 pasa a *heavy* con SHA-256. iOS debe usar **el mismo modelo y versión** o los ángulos divergen. Mientras tanto, el modelo puede empaquetarse en el bundle iOS (el requisito de offline lo favorece) [I].
4. **Divergencia de reglas.** Con dos implementaciones, la mejor defensa son pruebas de oro: JSON con poses de entrada y evaluación esperada; Android las ejecuta con JUnit (hoy `AnalysisTest` tiene solo 7 pruebas [V según notas]) e iOS con XCTest.
5. **Idioma.** Decidido: iOS sigue el idioma del sistema, sin selector interno. Consecuencia para la sincronización: el campo `preferencias.language` lo escribe y lee Android; iOS **no debe sobrescribirlo** con el idioma del sistema (lo leerá solo como informativo, o lo ignorará) para no cambiar el idioma de Android desde el iPhone. Los idiomas soportados siguen siendo es/en/pt; el resto cae a inglés [I]. La voz (TTS) usa el idioma del sistema.
6. **Simulador sin cámara.** Igual que el emulador Android: la verificación real necesita el iPhone 15 Pro Max conectado por cable [I].
7. **Firma con Apple ID gratuito.** La app expira cada 7 días y limita a 3 apps por dispositivo; para demo de la universidad es suficiente.

### 3.4 Qué NO se porta tal cual
- UI exacta de Material/Compose: se reinterpreta en SwiftUI con los mismos tokens (colores `#5FF0D0` aqua / `#C6FF3D` volt, Space Grotesk).
- Hilt, WorkManager, DataStore: sustituidos por inyección simple en SwiftUI (`@Environment`), notificaciones locales y `UserDefaults`.

---

## 4. Orden de los primeros pasos

**Fase 0 — Preparación (sin tocar Android)**
1. Decidir la política del `google-services.json`/`GoogleService-Info.plist` (único punto abierto de arranque; las otras ya están decididas arriba).
2. Fusionar o cerrar los PRs #1 y #2 de Android para tener `main` estable; compilar en el Mac.
3. Abrir este PR de documentación.

**Fase 1 — Contratos compartidos (`shared/`)**
4. Extraer `exercises.json` (14 ejercicios, ids, modo, zona, nivel) desde `ExerciseSeed`/`ExerciseContent`, y `thresholds.json` desde `ExerciseRules`. Solo datos y verificar que Android puede leerlos o que un script los compara con el seed.
5. Escribir `shared/firestore/schema.md` con la tabla de 2.3 y una versión de esquema.
6. Definir el formato `shared/animations/*.json` y generar las 14 animaciones de esqueleto (sección 3.3); sustituyen a los videos y corrigen los equivocados.

**Fase 2 — Esqueleto iOS**
7. Crear `ios/` (Xcode, SwiftUI, iOS 17+, bundle `com.aligna.health`), firma con Apple ID, correr en el iPhone.
8. Añadir app iOS en Firebase, `GoogleService-Info.plist`, Firebase Auth + Firestore por SPM.
9. **Registro/login/verificación/recuperación** funcionando (sección 2.4) y comprobar que la misma cuenta entra en Android.

**Fase 3 — Sincronización y datos**
10. SwiftData + modelos; `AccountSyncRepository` en Swift con el esquema de 2.3. Prueba cruzada: sesión creada en Android aparece en iOS y viceversa; plan y preferencias por `updatedAt`.
11. Pantallas sin cámara: onboarding, modo, home, biblioteca, detalle, historial, planes, ajustes, perfil, contacto, valoración, términos, ayuda.

**Fase 4 — Núcleo de pose**
12. Cámara AVFoundation + MediaPipe (modelo en bundle) + overlay, medir FPS en el iPhone.
13. Portar `PoseAnalysis`/`ExerciseRules`/`RepCounter` con pruebas de oro compartidas; paridad ejercicio por ejercicio, empezando por `squat`.
14. Voz (TTS) y recordatorios locales.

**Fase 5 — Cierre**
15. Borrado de cuenta en Android **y** iOS (2.7).
16. Etiqueta de privacidad de App Store / sección de seguridad de datos de Play, política de privacidad.
17. Decidir y ejecutar (o no) el movimiento a `android/` (1.3), con `AGENTS.md` y guía de código actualizados.

---

## 5. Preguntas abiertas
Resueltas (ver «Decisiones de Miguel» arriba): usuarios locales, videos, idioma en iOS, eliminar cuenta en Android. Siguen abiertas:
1. Política de `google-services.json` / `GoogleService-Info.plist` (versionar ambos con la clave restringida, o ninguno) (2.2).
2. Versionado: un solo número de producto para ambas plataformas o independientes (1.4).
3. ¿Se aprueba la opción A (esqueleto animado) para los ejercicios, o se prefiere Lottie?

## 6. Qué se revisó para este documento
Lectura de `Routes.kt`, `AuthRepository.kt`, `AccountSyncRepository.kt`, `CloudRepository.kt`, `Entities.kt`, `UserEntity.kt`, `AppDatabase.kt`, `PrefsRepository.kt`, `ExerciseSeed.kt`, `ExerciseRules.kt`, `ModelManager.kt`, `NavGraph.kt`, `firestore.rules`, `app/build.gradle.kts`, `settings.gradle.kts`, `AGENTS.md`. **No se compiló ni se ejecutó nada.** Las afirmaciones sobre iOS, App Store y MediaPipe iOS son [I] y deben verificarse con la documentación vigente al empezar cada fase.
