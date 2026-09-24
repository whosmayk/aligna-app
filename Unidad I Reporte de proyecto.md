**Reporte de Proyecto: Arquitectura de Información y Prototipado UX**

**Materia:** Desarrollo de Aplicaciones para Dispositivos Móviles

**Grupo:** TC2 2026B

**Horario:** 7:00 – 8:00

**Unidad de Evaluación:** Unidad I  

**1\. Datos Generales del Equipo**

- **Nombre de la App / Proyecto:** Aligna — Muévete bien. Move well.
- **Fecha de Entrega:** [PENDIENTE — poner fecha de entrega]
- **Enlace al Prototipo Interactivo (Figma / Marvel App/ etc):** https://www.figma.com/design/oDCc94iGZbKhEZ4TMkAYNc/Aligna?node-id=31-171&t=hqbIaWpYgJU5jg1X-0
  - **Qué debe tener este link:** acceso libre para ver sin pedir cuenta; una página con el estilo visual (colores verde y oscuro, letras, botones activados y desactivados, tarjetas, resumen de datos, estrellas del 1 al 5, filtros y cuadros de texto con sus errores); una página con los flujos y las 18 pantallas (bienvenida, inicio de sesión, registro, recuperación de cuenta, presentación, elección de modo, inicio, biblioteca, detalle del ejercicio, sesión en vivo, sesión con cámara, resumen, historial, planes, ajustes, contacto, calificación, perfil y términos); las pantallas de inicio, biblioteca e historial repetidas en horizontal (pantalla acostada).
  - **Qué debe hacer (recorridos que se pueden pulsar):** (1) bienvenida → inicio de sesión → presentación → elección de modo → inicio → biblioteca → detalle → sesión en vivo → resumen; (2) pestañas de inicio, biblioteca, historial y planes que recuerdan en qué punto estabas; (3) menú lateral con perfil, contacto, calificación, términos y ajustes, más el botón de atrás del celular. Interacciones: buscar y filtrar en la biblioteca, tarjetas del modo rehabilitación/entrenamiento, ver los errores de técnica en el detalle, estrellas de calificación, validación de formularios (contraseña y contacto), abrir/cerrar el menú lateral y cambiar idioma (español/inglés/portugués) y tema.
  - *Nota técnica: `00_Design System`, `01_Flujos`, `Routes.kt` (`SPLASH, LOGIN, REGISTER, RECOVERY, ONBOARDING, MODE_SELECTION, HOME, LIBRARY, EXERCISE_DETAIL, LIVE_SESSION, CAMERA_SESSION, SUMMARY, HISTORY, PLANS, SETTINGS, CONTACT, RATE, PROFILE, TERMS`), landscape, hotspots, `ES/EN/PT`.*

**2\. Integrantes y Matriz de Contribución Individual**

_Cada integrante debe detallar de forma concisa las actividades que lideró y ejecutó para el entregable._

|     |     |     |     |     |
| --- | --- | --- | --- | --- |
| **Nombre del Alumno** | **Número de Control** | **Rol en el Equipo** | **Actividades Específicas Realizadas** | **% Contribución** |
| Miguel Angel [APELLIDO PENDIENTE] | [PENDIENTE] | Encargado de experiencia y arranque | Pantallas de entrada (bienvenida, inicio de sesión, registro, recuperación), presentación inicial, elección de modo, términos y aviso de salud, entrada con contraseña y huella, y el mapa general de navegación. | 25% |
| Fernando Saúl [APELLIDO PENDIENTE] | [PENDIENTE] | Encargado de diseño de pantallas | Estilo visual en Figma y en la app, pantallas de inicio, biblioteca, detalle, historial, planes y ajustes; que todo se pueda desplazar bien y se vea bien en vertical y horizontal. | 25% |
| Jonathan [APELLIDO PENDIENTE] | [PENDIENTE] | Encargado de datos y corrección de postura | Base de datos interna del celular, biblioteca de 14 ejercicios, reglas de técnica con límites ajustables, detector de postura en tiempo real, contador de repeticiones y modo de demostración sin cámara. | 25% |
| Diego [APELLIDO PENDIENTE] | [PENDIENTE] | Encargado de nube, idiomas y videos | Formularios en la nube (contacto, calificación y perfil) que se guardan sin internet, app en 3 idiomas, videos de demostración, guía por voz y recordatorios. | 25% |

**3\. Descripción y Alcance de la Aplicación**

- **Problema a Resolver:**

Las personas que hacen rehabilitación o entrenan en casa o en el gimnasio sin un entrenador presente hacen los ejercicios con mala postura sin darse cuenta, lo que retrasa la recuperación y provoca lesiones. Las aplicaciones actuales solo muestran videos, no corrigen en el momento, piden estar siempre conectados y suben datos delicados a servidores. Aligna corrige la postura en el mismo celular con la cámara (mide los ángulos del cuerpo, cuenta repeticiones, marca errores de técnica y habla para corregir), tiene 14 ejercicios en dos modos (rehabilitación y entrenamiento), guarda el historial y arma planes semanales, todo sin internet y sin mandar fotos ni videos a ningún lado.

- **Público Objetivo (User Persona):**

Adulto en rehabilitación (por ejemplo de hombro, rodilla o cadera) que debe repetir sus ejercicios en casa entre consultas, y persona que entrena fuerza general (sentadilla, peso muerto, hombros, pecho, plancha) sin entrenador. Ambos usan un celular Android de gama media o baja, entrenan en espacios chicos y necesitan instrucciones claras en español, inglés o portugués.

- **Propuesta de Valor:** ¿Por qué esta solución móvil es relevante para el usuario?

Aligna convierte lo que ve la cámara en correcciones fáciles de entender al momento ("alinea las rodillas", "no inclines tanto el tronco", "pega los talones al suelo"), sin saber de anatomía. Junta en una sola aplicación lo que hoy está separado: videos sueltos, libreta de sesiones y recordatorios. Suma el modo doble (rehabilitación/entrenamiento), conteo automático de repeticiones, registro de dolor y esfuerzo del 1 al 10, planes semanales con avisos y funcionamiento sin internet cuidando la privacidad (la salud solo vive en el celular).

- *Nota técnica: corrección 100% on-device, `PoseLandmarkerHelper` (33 puntos del cuerpo), `ExerciseRules` + textos `R.string.rule_*`, `RepCounter`, biblioteca 14 (7 + 7), `ReminderWorker`, Room local.*

**4\. Arquitectura de Información (IA)**

- **Mapa de Sitio / Mapas de Navegación Móvil: ):** [PENDIENTE — crear carpeta Drive]
  - **Qué debe tener este link:** carpeta pública con 3 archivos: (1) dibujo del árbol — pantallas de entrada sin menús (bienvenida, inicio de sesión, registro, recuperación, presentación, elección de modo) que llevan a las pantallas con menús (dock flotante con 4 pestañas: inicio, biblioteca, historial, planes + hub de perfil con lo secundario: contacto, calificación, ayuda, términos, ajustes), marcando que el detalle abre la sesión y el resumen con el número de repeticiones; (2) diagramas de los recorridos (cómo entrar, cómo hacer un ejercicio, cómo ver historial y planes); (3) tabla de cómo se ordenan los ejercicios: por modo (7 de rehabilitación / 7 de entrenamiento), por parte del cuerpo (hombro, pierna, cadera, rodilla, pantorrilla, espalda, pecho) y por nivel (1 a 3), más una tabla que diga por dónde se llega a cada pantalla (pestaña, menú o flujo).
  - **Qué debe hacer:** servir para comprobar que ninguna pantalla queda suelta, que el hub de perfil no repite las pestañas (las pestañas recuerdan su lugar) y que las pantallas de entrada solo avanzan hacia adelante.
  - *Nota técnica: `NavGraph.kt` (20 rutas, `NO_CHROME`, dock `HOME/LIBRARY/HISTORY/PLANS`, hub `PROFILE` → `CONTACT/RATE/HELP/TERMS/SETTINGS`, `goTab { saveState, restoreState, singleTop }`, params `{exerciseId}` / `{reps}`, `sitemap.png/pdf`, `flujos-usuario.png/pdf`, `taxonomia.md`.*

**6\. Desglose Detallado de Actividades Individuales**

_Sección para que cada estudiante extienda el detalle técnico de su aporte._  

**Integrante 1: Miguel Angel [APELLIDO PENDIENTE]**

- **Módulos / Pantallas a cargo:** Entrada y orden general de la aplicación
    - Pantalla de bienvenida
    - Inicio de sesión, registro y recuperación de cuenta (contraseña cifrada + palabra de recuperación + huella)
    - Presentación inicial y elección de modo (tarjetas de rehabilitación y entrenamiento)
    - Términos y aviso de salud (solo técnica, sin diagnósticos)
    - Mapa de navegación y relación entre pantallas (18 pantallas, qué lleva pestañas y qué va en el menú lateral, entrada sin menús)

- **Herramientas utilizadas:** Figma y herramientas de programación Android

- **Evidencia de trabajo:**

Relaciones que se llevaron a cabo mientras decidía el orden: la entrada solo avanza (después de entrar no se regresa a la bienvenida), el modo elegido abre el inicio y las pantallas de entrada no muestran menús.

- *Nota técnica: `Auth.kt`, `Onboarding.kt`, `MainActivity (FragmentActivity)`, `NavGraph.kt`, `Routes.SPLASH/LOGIN/REGISTER/RECOVERY/ONBOARDING/MODE_SELECTION/TERMS`, `NO_CHROME`, `goTab`, PIN SHA-256 + `BiometricPrompt`, Hilt + Navigation Compose.*

**Integrante 2:** Fernando Saúl [APELLIDO PENDIENTE]

- **Módulos / Pantallas a cargo:** Diseño y pantallas principales
    - Inicio (portada + botón según el modo elegido)
    - Biblioteca (cuadrícula + buscador + filtros por parte del cuerpo y nivel; el encabezado se mueve junto con la lista)
    - Detalle del ejercicio (video, puntos clave y errores comunes)
    - Historial (tarjetas de resumen + lista de sesiones que se desplaza completa)
    - Planes (planes semanales)
    - Ajustes (idioma español/inglés/portugués + tema claro/oscuro/automático)
    - Menú lateral (solo opciones secundarias)
    - Estilo visual en Figma y en la app (colores, letras, botones y tarjetas)

- **Herramientas utilizadas:** Figma y herramientas de diseño y programación Android

- **Evidencia de trabajo:** [PENDIENTE — capturas vertical/horizontal + pantallas del Figma]

- *Nota técnica: `Home.kt`, `Library.kt` (`LazyVerticalGrid` + `GridItemSpan`), `Detail.kt`, `History.kt` (`LazyColumn`), `Plans.kt`, `Settings.kt`, `More.kt`, `Theme.kt`, `AlignaComponents.kt`, Compose Material 3, contrato scroll + `BoxWithConstraints` landscape.*

**Integrante 3:** Jonathan [APELLIDO PENDIENTE]

- **Módulos / Pantallas a cargo:** Datos del celular y corrección de postura
    - Base de datos interna (sesiones, ejercicios, planes y usuario; se borra y se reconstruye sola si cambia de versión)
    - Biblioteca inicial de 14 ejercicios con su descripción, puntos clave y errores (7 de rehabilitación + 7 de entrenamiento)
    - Reglas de técnica por ejercicio con límites que se pueden ajustar (por ejemplo cuánto puede doblarse la rodilla o inclinarse el tronco), con sus mensajes en 3 idiomas
    - Detector de postura que sigue los puntos del cuerpo en vivo con la cámara, varias veces por segundo, más el gestor del modelo
    - Contador automático de repeticiones y modo de demostración que simula el movimiento cuando el emulador no tiene cámara
    - Sesión en vivo y con cámara (vista de cámara + panel de instrucciones y figura de la postura), más el resumen con dolor y esfuerzo del 1 al 10

- **Herramientas utilizadas:** Figma (flujos de la sesión), base de datos local, cámara y detector de postura

- **Evidencia de trabajo:** [PENDIENTE — pruebas automáticas en verde: ángulos, puntos de demostración y conteo de repeticiones]

- *Nota técnica: `AppDatabase` (`aligna.db`, `fallbackToDestructiveMigration`, `Sesion/Ejercicio/Plan/User`), `ExerciseSeed`, `ExerciseRules.kt` + `Thresholds` (rodilla, tronco, cadera, codo), `R.string.rule_*`, `PoseLandmarkerHelper` (MediaPipe `tasks-vision 0.10.26`, `LIVE_STREAM`, 33 ms), `ModelManager`, `RepCounter`, `FakePoseProvider` (`[DEMO]`, 33 puntos), `CameraSessionScreen` (`SessionViewer` + `SessionPanel`), `PoseOverlay`, Room + CameraX, `AnalysisTest` 7/7.*

**Integrante 4:** Diego [APELLIDO PENDIENTE]

- **Módulos / Pantallas a cargo:** Nube, idiomas y videos
    - Contacto (WhatsApp, correo, teléfono y mensajes + mensajes guardados en la nube)
    - Calificación (estrellas del 1 al 5 que se guardan por usuario)
    - Perfil (datos que se guardan en la nube)
    - Sincronización que guarda sin internet y envía después; la salud nunca sale del celular
    - Aplicación en 3 idiomas con las mismas frases en español, inglés y portugués (incluidas las zonas del cuerpo)
    - Videos que se descargan por partes y siguen sonando al salir, guía por voz que saluda y avisa los logros (en el emulador sale como "voz no disponible")
    - Recordatorios con avisos (permiso de notificaciones)

- **Herramientas utilizadas:** Figma, nube de base de datos, reproductor de video, voz del sistema y recordatorios

- **Evidencia de trabajo:** [PENDIENTE — capturas en los 3 idiomas + documento de prueba por usuario en la nube]

- *Nota técnica: `More.kt` (`CONTACT/RATE/PROFILE`), `CloudRepository` + `CloudViewModel` (`mensajes_contacto/valoraciones/perfiles`, `SyncResult.SYNCED/QUEUED`, offline-first), `values/values-en/values-pt/strings.xml`, `ExerciseContent.localizeZone`, `VideoPlayer` (Media3, `playWhenReady`, MP4 H.264 720p on-demand), `VoiceCoach` (TTS, `engineOk`, `Voz N/D`), `ReminderWorker` (WorkManager, `POST_NOTIFICATIONS`), Firebase (`aligna-258c5`).*

**Para un Interaction Designer, la evidencia ideal muestra el comportamiento, no solo el diseño estático**  

**7\. Conclusiones y Retos Técnicos**

- **Lecciones Aprendidas:** ¿Qué descubrió el equipo durante el proceso de diseño UX que modificó la idea original de la app?

Al diseñar la aplicación nos dimos cuenta de que dejar el título, el buscador y los filtros fijos dejaba casi sin espacio la lista en pantalla acostada, así que hicimos que el encabezado se mueva junto con la lista para que toda la pantalla se desplace. También vimos que repetir las 6 secciones en pestañas y en el menú saturaba, así que dejamos 4 pestañas en un dock flotante (inicio, biblioteca, historial y planes) y solo lo secundario en el hub de perfil (se entra con el avatar superior, sin menú lateral). Otra cosa que aprendimos es que los límites de técnica no deben estar escritos dentro de cada pantalla: los pasamos a un solo lugar de reglas con sus mensajes traducidos para ajustarlos sin romper nada. Además, leer los ajustes lentos al abrir causaba trabones, por lo que el idioma y el tema abren al instante desde un guardado rápido. El profesor nos guio para mejorar el prototipo, que se hará más adelante.

- *Nota técnica: header dentro del lazy (`LazyVerticalGrid` + `GridItemSpan`), dock flotante + hub de perfil (sin drawer), `ExerciseRules.kt` + `R.string.rule_*`, `UiPrefs` (`SharedPreferences "aligna_ui"`, sin `runBlocking`) vs DataStore, `MainActivity` antes de `super.onCreate`.*

- **Limitaciones del Prototipo:** Qué interacciones o flujos no se pudieron simular completamente en la herramienta visual y deberán resolverse al programar el código base.
- No se puede simular el seguimiento real del cuerpo ni la figura del esqueleto; en Figma solo se ven imágenes fijas y en el emulador corre una demostración simulada
- La guía por voz y el conteo automático de repeticiones no funcionan en el prototipo; en el emulador sale "voz no disponible" y se resuelve probando en un celular real
- Cuando el usuario "guarda" algo (sesión, plan, mensaje de contacto, calificación), en el prototipo no se guarda de verdad; en la aplicación real va a la base interna (salud) o a la nube (contacto, calificación, perfil), avisando si se envió o si quedó en espera sin internet
- Los videos se ven fijos en el prototipo; en la aplicación real se descargan por partes en buena calidad y se guardan para verse sin internet
- Abrir y cerrar el menú lateral, que las pestañas recuerden su lugar o el botón de atrás se ven aproximados en Figma, pero su comportamiento final vive en el mapa de navegación programado

- *Nota técnica: 33 puntos / `PoseOverlay`, `FakePoseProvider` `[DEMO]`, TTS + `Voz N/D` (sin TTS en emulador), Room vs Firestore (`SYNCED/QUEUED`), Media3 MP4 H.264 720p on-demand + caché, `NavGraph.kt` (`saveState/restoreState`, `BackHandler`).*

**Firma de cada integrante del equipo (puede ser digital).**

|     |     |
| --- | --- |
| \[Firma\]<br><br>\___\___\___\___\___\___\___\__<br><br>Miguel Angel [APELLIDO PENDIENTE] | \[Firma\]<br><br>\___\___\___\___\___\___\___\__<br><br>Fernando Saúl [APELLIDO PENDIENTE] |
| \[Firma\]<br><br>\___\___\___\___\___\___\___\__<br><br>Jonathan [APELLIDO PENDIENTE] | \[Firma\]<br><br>\___\___\___\___\___\___\___\__<br><br>Diego [APELLIDO PENDIENTE] |
