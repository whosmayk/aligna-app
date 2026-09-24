# ALIGNA — MAPA DE NAVEGACIÓN

*Relación entre pantallas · dock de pestañas + hub de perfil · una sola pantalla principal*

`[TÚ PONES: versión 0.6.0 + diagrama con un cuadro por pantalla y sus flechas]`

*Nota técnica: `NavGraph.kt`, `Routes.kt`, `goTab { saveState, restoreState, singleTop }`; dock flotante con 4 tabs; avatar superior abre el hub `PROFILE` (sin drawer).*

## Página 1 — diagrama (tú lo dibujas; aquí los nodos y flechas en texto)

**Nodos** (un cuadro por pantalla, con su captura chica):

Bienvenida · Inicio de sesión · Registro · Recuperación · Presentación · Elección de modo · Inicio · Biblioteca · Detalle · Sesión en vivo · Sesión con cámara · Resumen · Historial · Planes · Perfil (hub) · Contacto · Calificación · Términos · Ajustes.

`[TÚ PONES: el dibujo con estos 20 cuadros]`

**Flechas que debes dibujar:**

- Navegación principal (→): bienvenida → inicio de sesión → presentación → elección de modo → inicio → biblioteca → detalle → sesión en vivo / con cámara → resumen. Pestañas entre sí (inicio ↔ biblioteca ↔ historial ↔ planes). Avatar superior → perfil (hub) → contacto, calificación, ayuda, términos y ajustes.
- Regreso (- - →): sesión → detalle (atrás); resumen → inicio / historial; pantallas del hub → perfil (atrás).
- Relación de datos, no de navegación (···→): resumen alimenta al historial; historial alimenta a planes; detalle muestra las reglas del ejercicio; ajustes cambian el idioma de todo.

**Cómo leer el mapa:** las pantallas de entrada reemplazan todo (no tienen menús); las pestañas y el hub solo cambian el cuerpo manteniendo la base. Las líneas punteadas de datos no son botones, solo indican de dónde sale la información.

*Nota técnica: etapas (`NO_CHROME`) reemplazan el árbol; secciones (dock + hub) solo cambian el cuerpo; `exercise_detail/{id}`, `summary/{id}/{reps}`.*

## Página 2 — tabla de relaciones

*Cada pantalla: de dónde se entra y hacia dónde se sale. `[TÚ PONES: maquetar esta tabla en el diseño oscuro del ejemplo]`*

| Pantalla | Entra desde | Sale hacia |
|---|---|---|
| Bienvenida | Al abrir la aplicación | Inicio de sesión |
| Inicio de sesión | Bienvenida | Presentación (con contraseña o huella) |
| Registro | Inicio de sesión | Inicio de sesión |
| Recuperación | Inicio de sesión | Inicio de sesión |
| Presentación | Inicio de sesión | Elección de modo |
| Elección de modo | Presentación | Inicio |
| Inicio | Modo, pestañas o resumen | Biblioteca, historial, planes, detalle |
| Biblioteca | Pestaña o inicio | Detalle del ejercicio |
| Detalle | Biblioteca | Sesión en vivo / con cámara |
| Sesión en vivo | Detalle | Resumen |
| Sesión con cámara | Detalle | Resumen |
| Resumen | Sesión | Inicio / historial |
| Historial | Pestaña | Pestañas, detalle |
| Planes | Pestaña | Pestañas, detalle |
| Perfil (hub) | Avatar superior en pestañas | Contacto, calificación, ayuda, términos, ajustes; atrás vuelve |
| Contacto | Perfil (hub) | Perfil (atrás) |
| Calificación | Perfil (hub) | Perfil (atrás) |
| Ayuda rápida | Perfil (hub) | Perfil (atrás) |
| Términos | Perfil (hub) | Perfil (atrás) |
| Ajustes | Perfil (hub) | Perfil (atrás) — aplican modo, idioma y tema a todo |

*Nota técnica: `Routes.SPLASH/LOGIN/REGISTER/RECOVERY/ONBOARDING/MODE_SELECTION/HOME/LIBRARY/EXERCISE_DETAIL/LIVE_SESSION/CAMERA_SESSION/SUMMARY/HISTORY/PLANS/SETTINGS/CONTACT/RATE/PROFILE/TERMS`.*

## Página 3 — reglas y capas

**Qué gobierna la navegación y de dónde baja el estado**

1. **La entrada no tiene regreso.** Bienvenida, sesión, presentación y modo solo avanzan; cada paso reemplaza la pantalla completa.
2. **Las pestañas son el cambio rápido.** Inicio, biblioteca, historial y planes recuerdan en qué punto estabas al volver.
3. **El hub de perfil es solo para lo secundario.** Se abre con el avatar superior desde cualquier pestaña. No repite las pestañas.
4. **El detalle siempre abre la sesión.** No hay otro camino a la sesión en vivo o con cámara; la sesión siempre termina en el resumen.
5. **Atrás no está capturado.** En todas las pantallas el atrás del sistema hace pop normal.
6. **Relaciones que no son navegación.** El resumen alimenta el historial; el historial alimenta los planes; el detalle muestra las reglas del ejercicio; los ajustes cambian el idioma de las correcciones.

**Flujo de estado**

Demostración o cámara → medición del cuerpo → comparación con las reglas → pantalla + voz → pantalla redibujada.

El objetivo es sustituir la demostración por la cámara real manteniendo las mismas reglas: sin cambios en las pantallas. La etapa de arranque, la pantalla actual y el modo viven arriba y bajan por parámetros; los eventos (elegir, volver, conectar, guardar) suben por avisos.

*Nota técnica: `PoseLandmarkerHelper` → `Evaluation (OK/WARN/BAD)` → recomposición; `FakePoseProvider [DEMO]`; Room (salud local) vs Firestore (`mensajes_contacto/valoraciones/perfiles`, `SYNCED/QUEUED`); `state hoisting + lambdas (onSelect/onBack/onConnect)`.*

`[TÚ PONES: diagrama de 4 cajas del flujo + capturas de cada pantalla del mapa]`
