# ALIGNA — Arquitectura de la aplicación

*Ejercicios + corrección de postura en el celular · Android*

`[TÚ PONES: package com.aligna.health · versión 0.6.0 + captura de portada]`

*Nota técnica: `com.aligna.health`, `versionName 0.6.0-rubrica`, `minSdk 26 / targetSdk 36`.*

## Resumen del sistema

Aligna es una aplicación Android que muestra ejercicios con video y corrige la postura en vivo con la cámara. Tiene dos modos (rehabilitación y entrenamiento), 14 ejercicios, historial, planes semanales y recordatorios. Todo lo de salud vive en el celular y funciona sin internet; solo los formularios (contacto, calificación y perfil) usan la nube.

La aplicación tiene una sola pantalla principal que aloja todo. La navegación usa un mapa de rutas con 4 pestañas abajo y un menú lateral para lo secundario. Las pantallas de entrada no muestran menús.

**Contenido de este documento**

- Mapa de navegación — todas las pantallas y cómo se conectan entre sí.
- Pantallas con captura — entrada, principal, biblioteca y sesión, con notas de qué ocurre en cada una.
- Secciones internas — historial, planes, ajustes y menú lateral.
- Arquitectura de archivos — qué vive en cada parte y de quién depende.
- Estado y flujo de datos — de dónde sale la postura hoy y dónde entra la cámara real.

*Nota técnica: single-activity `MainActivity (FragmentActivity)`, `NavGraph.kt` + `Routes.kt`, Hilt.*

## Mapa de navegación

El arranque avanza en una sola dirección — no se regresa entre etapas:

bienvenida → inicio de sesión / registro / recuperación → presentación → elección de modo → inicio

Dentro del inicio hay 4 pestañas abajo (inicio, biblioteca, historial, planes) y un menú lateral solo con lo secundario (perfil, contacto, calificación, términos, ajustes). El detalle de cada ejercicio abre la sesión en vivo o con cámara, y termina en el resumen con las repeticiones.

**Reglas de navegación**

- La entrada controla el arranque: cada paso reemplaza la pantalla completa.
- Las pestañas controlan la sección visible dentro de la aplicación principal y recuerdan dónde estabas.
- El menú lateral se abre con el botón de menú de la barra de arriba y se cierra al elegir una opción.
- El detalle siempre abre la sesión; la sesión siempre termina en el resumen.
- El botón de atrás del sistema solo cierra el menú lateral cuando está abierto, en lugar de salir de la aplicación.

`[TÚ PONES: diagrama de flechas con estas rutas]`

*Nota técnica: `NO_CHROME = SPLASH/LOGIN/REGISTER/RECOVERY/ONBOARDING/MODE_SELECTION`, `goTab { saveState, restoreState, singleTop }`, `exercise_detail/{id}`, `summary/{id}/{reps}`.*

## Pantallas de arranque

### Bienvenida — presentación de Aligna

`[TÚ PONES: Fig. 1 — captura de bienvenida]`

**Qué sucede aquí**

- Es lo primero que se ve al abrir la aplicación. Muestra el logo, el nombre ALIGNA y el lema.
- Solo avanza hacia el inicio de sesión, sin menús.

**Flujo de interacción**

- La aplicación abre en bienvenida al arrancar.
- Automáticamente o con un botón pasa al inicio de sesión.

**Entra desde / sale hacia**

- Entra desde: arranque de la aplicación.
- Sale hacia: inicio de sesión.

### Inicio de sesión — entrada a Aligna

`[TÚ PONES: Fig. 2 — captura de inicio de sesión]`

**Qué sucede aquí**

- Es la puerta de entrada. Muestra el logo y dos cuadros: correo y contraseña (oculta).
- Casilla de "recordarme" más el enlace de recuperación de contraseña.
- Botones de huella digital listos para usar.
- Pie con enlace para crear una cuenta nueva.

**Flujo de interacción**

- La persona escribe sus datos o pone la huella.
- Cualquiera de los caminos la lleva a la presentación.

**Entra desde / sale hacia**

- Entra desde: bienvenida (o al abrir si no hay sesión).
- Sale hacia: presentación.

### Registro / Recuperación — crear cuenta o recuperar acceso

`[TÚ PONES: Fig. 3 — captura de registro / Fig. 4 — captura de recuperación]`

**Qué sucede aquí**

- Registro: crea la cuenta con contraseña cifrada y palabra de recuperación.
- Recuperación: recupera el acceso con la palabra guardada.
- Todo se queda en el celular, no se manda a ningún servidor.

**Flujo de interacción**

- Completar el formulario regresa al inicio de sesión.

**Entra desde / sale hacia**

- Entra desde: inicio de sesión.
- Sale hacia: inicio de sesión.

*Nota técnica: `Auth.kt`, `AuthViewModel`, PIN SHA-256 + palabra de recuperación + `BiometricPrompt`.*

### Presentación — cómo funciona la aplicación

`[TÚ PONES: Fig. 5 — capturas de presentación]`

**Qué sucede aquí**

- Explica en 2–3 pantallas: videos de ejercicios, corrección con la cámara y privacidad (todo en el celular).
- Solo avanza, sin menús.

**Flujo de interacción**

- Pasar las pantallas lleva a la elección de modo.

**Entra desde / sale hacia**

- Entra desde: inicio de sesión.
- Sale hacia: elección de modo.

### Elección de modo — rehabilitación o entrenamiento

`[TÚ PONES: Fig. 6 — captura de elección de modo]`

**Qué sucede aquí**

- Dos tarjetas grandes: rehabilitación y entrenamiento, con su explicación.
- Lo elegido cambia lo que muestra el inicio.

**Flujo de interacción**

- Tocar una tarjeta guarda el modo y abre el inicio.

**Entra desde / sale hacia**

- Entra desde: presentación.
- Sale hacia: inicio.

## Aplicación principal

### Inicio — tu punto de partida

`[TÚ PONES: Fig. 7 — captura de inicio]`

**Qué sucede aquí**

- Pantalla por defecto. Saludo, botón para seguir según tu modo y accesos rápidos.
- Funciona en vertical y en horizontal (el contenido se desplaza completo).

**Flujo de interacción**

- El botón principal lleva a la biblioteca o al detalle del ejercicio sugerido.
- Las tarjetas enlazan con historial y planes.

**Entra desde / sale hacia**

- Entra desde: elección de modo, pestañas o resumen.
- Sale hacia: biblioteca, historial, planes o detalle.

### Biblioteca — los 14 ejercicios

`[TÚ PONES: Fig. 8 — cuadrícula / Fig. 8b — horizontal]`

**Qué sucede aquí**

- Cuadrícula con los 14 ejercicios (7 de rehabilitación + 7 de entrenamiento).
- Buscador y filtros por parte del cuerpo y nivel; el encabezado se mueve junto con la lista para que quepa todo.

**Flujo de interacción**

- Escribir o filtrar reordena la cuadrícula.
- Tocar un ejercicio abre su detalle.

**Entra desde / sale hacia**

- Entra desde: pestaña de biblioteca o inicio.
- Sale hacia: detalle del ejercicio.

### Detalle — cómo se hace bien

`[TÚ PONES: Fig. 9 — captura de detalle]`

**Qué sucede aquí**

- Video de demostración del ejercicio.
- Lista de puntos clave (cómo hacerlo bien) y errores comunes que la cámara va a vigilar.
- Botones para iniciar la sesión en vivo o con cámara.

**Flujo de interacción**

- Tocar un error muestra su explicación en palabras simples.
- Iniciar abre la sesión elegida.

**Entra desde / sale hacia**

- Entra desde: biblioteca.
- Sale hacia: sesión en vivo / sesión con cámara.

### Sesión en vivo / con cámara — la corrección en el momento

`[TÚ PONES: Fig. 10 — captura de sesión]`

**Qué sucede aquí**

- Vista de cámara (o video de apoyo) + panel con la instrucción actual y la figura de tu postura.
- Contador automático de repeticiones y avisos de voz que corrigen ("alinea las rodillas", "pega los talones").
- En el emulador (sin cámara) corre una demostración simulada y la voz sale como "no disponible".

**Flujo de interacción**

- Cada repetición suma al contador; cada error muestra su aviso.
- Terminar abre el resumen.

**Entra desde / sale hacia**

- Entra desde: detalle.
- Sale hacia: resumen.

### Resumen — cómo te fue

`[TÚ PONES: Fig. 11 — captura de resumen]`

**Qué sucede aquí**

- Repeticiones logradas y registro de dolor y esfuerzo del 1 al 10.
- Se guarda en el historial del celular.

**Flujo de interacción**

- Guardar lleva al inicio o al historial.

**Entra desde / sale hacia**

- Entra desde: sesión.
- Sale hacia: inicio / historial.

### Menú lateral y pestañas

`[TÚ PONES: Fig. 12 — menú lateral abierto]`

**Qué sucede aquí**

- 4 pestañas abajo (inicio, biblioteca, historial, planes) que recuerdan su lugar.
- El menú lateral se abre sobre el contenido con las opciones secundarias y el resumen del perfil.
- El contenido de atrás sigue vivo: el menú solo se superpone.

**Flujo de interacción**

- El botón de menú lo abre desde cualquier pantalla.
- Elegir una opción cambia de sección y lo cierra.
- El botón de atrás lo cierra en lugar de salir.

**Entra desde / sale hacia**

- Entra desde: botón de menú, desde cualquier sección.
- Sale hacia: perfil, contacto, calificación, términos o ajustes.

*Nota técnica: `Home.kt`, `Library.kt` (`LazyVerticalGrid` + `GridItemSpan`), `Detail.kt`, `Session.kt`, `CameraSessionScreen (SessionViewer + SessionPanel)`, `PoseOverlay`, `NavGraph.kt`.*

## Secciones internas

### Historial

`[TÚ PONES: Fig. 13 — captura de historial]`

**Qué muestra**

- Tarjetas de resumen (sesiones, racha, repeticiones) + lista de sesiones pasadas que se desplaza completa.

**Relación con otras pantallas**

- Se alimenta de cada resumen guardado.
- Sus datos alimentan los planes.

### Planes

`[TÚ PONES: Fig. 14 — captura de planes]`

**Qué muestra**

- Planes semanales con sus días y ejercicios, más el botón para programar recordatorios.

**Relación con otras pantallas**

- Usa el historial para sugerir el siguiente paso.

### Perfil / Contacto / Calificación

`[TÚ PONES: Fig. 15 — perfil / Fig. 16 — contacto / Fig. 17 — calificación]`

**Qué muestra**

- Perfil: tus datos guardados en la nube.
- Contacto: ayuda por WhatsApp, correo, teléfono y mensajes (se guardan aunque no haya internet).
- Calificación: estrellas del 1 al 5 que se guardan por usuario.

**Relación con otras pantallas**

- Solo viven en el menú lateral; ninguna alimenta a las sesiones.

### Términos / Ajustes

`[TÚ PONES: Fig. 18 — términos / Fig. 19 — ajustes]`

**Qué muestra**

- Términos: aviso de salud (solo técnica, sin diagnósticos) y licencia.
- Ajustes: idioma (español/inglés/portugués) y tema (claro/oscuro/automático), que aplican al instante. El modo (rehabilitación/entrenamiento) cambia la paleta de toda la aplicación al instante: salvia calmada o lima energética, sobre el tono claro/oscuro elegido.

**Relación con otras pantallas**

- Los ajustes cambian toda la aplicación (letras, colores, idioma de las correcciones).

*Nota técnica: `History.kt`, `Plans.kt`, `Settings.kt`, `More.kt` (`CONTACT/RATE/PROFILE/TERMS`), `CloudRepository` + `CloudViewModel`, `values/values-en/values-pt`, `ReminderWorker`.*

## Arquitectura de archivos y capas

Las dependencias siempre van hacia abajo: entrada → pantallas → piezas → estilo. Ninguna capa apunta hacia arriba. El estado nace arriba y baja por parámetros; los eventos suben por avisos.

| Capa | Qué guarda |
|---|---|
| Entrada | La pantalla única, el tema, la aplicación y el mapa de navegación |
| Pantallas | Entrada, presentación, principal, biblioteca, sesión, historial, planes y ajustes |
| Datos | Base interna del celular, ajustes rápidos y formularios de nube |
| Postura y voz | Detector en vivo, reglas de técnica, contador, videos, voz y avisos |
| Piezas y estilo | Botones, tarjetas, colores y letras |

*Nota técnica: `MainActivity.kt`, `AlignaApp`, `NavGraph.kt` (dock flotante + hub `PROFILE`, sin drawer), `Routes.kt` · `Auth/Onboarding/Home/Library/Detail/Session/History/Plans/Settings/More.kt` · `AppDatabase`, `PrefsRepository`, `UiPrefs ("aligna_ui")`, `CloudRepository` · `PoseLandmarkerHelper (tasks-vision 0.10.26)`, `ModelManager`, `ExerciseRules`, `RepCounter`, `FakePoseProvider`, `VideoPlayer (Media3)`, `VoiceCoach`, `ReminderWorker` · `AlignaComponents.kt` (`ZoneArt`), `AlignaKit.kt` (kit atlético: `GlassCard/AlignaButton/SegmentedControl/...`), `presentation/theme/Theme.kt` (modo aqua/volt × tono, Space Grotesk OFL).*

## Estado, flujo de datos y siguiente paso

**Flujo actual**

Cámara o demostración → medición del cuerpo → comparación con las reglas del ejercicio → pantalla + voz que corrigen → pantalla redibujada.

El objetivo es sustituir la demostración por la cámara real manteniendo las mismas reglas — es decir, sin cambiar las pantallas.

**Dónde vive cada estado**

- Etapa de arranque — al abrir la aplicación.
- Pantalla actual y modo elegido — en el mapa de navegación.
- Sesiones, ejercicios, planes y usuario — en la base interna del celular.
- Contacto, calificación y perfil — en la nube (se envían o quedan en espera sin internet).
- Idioma y tema — en guardado rápido que abre al instante.
- Estados locales — filtros de la biblioteca, estrellas elegidas, campos de los formularios, dolor/esfuerzo del resumen.

*Nota técnica: `PoseLandmarkerHelper (LIVE_STREAM, 33 ms)` → `Evaluation` → recomposición; `FakePoseProvider [DEMO]`; Room vs Firestore (`SYNCED/QUEUED`); `UiPrefs` sin `runBlocking`; pruebas `AnalysisTest` 7/7.*
