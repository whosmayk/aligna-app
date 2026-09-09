# Plan Completo del Proyecto
**Nombre del proyecto:** FormCheck AI  
**Tipo de proyecto:** Aplicación móvil Android de rehabilitación y entrenamiento con corrección de postura mediante Inteligencia Artificial  
**Contexto de presentación:** InnovaTec (innovación tecnológica en Salud Humana + Tecnologías Digitales)  
**Documento orientado a:**  
1. Presentación formal ante InnovaTec  
2. Ejecución detallada por un agente de IA de desarrollo

---

## 1. Resumen Ejecutivo

FormCheck AI es una aplicación Android que combina **videos demostrativos de alta calidad** con **análisis de postura y movimiento en tiempo real mediante Inteligencia Artificial** (visión por computadora).  

El usuario observa primero cómo se realiza correctamente el ejercicio y, al ejecutarlo frente a la cámara, recibe correcciones inmediatas (visuales y por voz) sobre su técnica.  

La aplicación atiende dos necesidades:
- **Rehabilitación**: personas con lesiones, post-operatorio o limitaciones de movilidad.
- **Entrenamiento**: personas que buscan desarrollar fuerza, hipertrofia o movilidad en casa o gimnasio con técnica correcta.

**Innovación principal:**  
Unifica educación visual (video) + supervisión inteligente (IA on-device) en un solo flujo, reduciendo lesiones y mejorando la adherencia, sin necesidad de hardware adicional ni conexión permanente a internet.

---

## 2. Problema que Resuelve

- Alta tasa de ejecución incorrecta de ejercicios en casa (tanto en rehabilitación como en entrenamiento).
- Falta de feedback inmediato y personalizado.
- Riesgo de lesiones por mala técnica.
- Costos elevados de sesiones presenciales con fisioterapeutas o entrenadores.
- Baja adherencia a programas de rehabilitación y entrenamiento por falta de supervisión.

---

## 3. Objetivos del Proyecto

### Objetivo General
Desarrollar una aplicación Android funcional que permita a usuarios de rehabilitación y entrenamiento ejecutar ejercicios con técnica correcta mediante videos demostrativos + corrección en tiempo real con IA.

### Objetivos Específicos
1. Implementar una biblioteca de ejercicios con videos de referencia.
2. Integrar detección de pose humana en tiempo real (MediaPipe Pose).
3. Desarrollar lógica de detección de errores técnicos comunes.
4. Ofrecer feedback visual y auditivo inmediato.
5. Registrar progreso y generar historial de sesiones.
6. Garantizar funcionamiento offline.
7. Cumplir con principios de privacidad (procesamiento 100% on-device).

---

## 4. Público Objetivo

### Primario
- Personas en rehabilitación física (lesiones musculoesqueléticas, post-operatorio, dolor crónico).
- Personas que entrenan en casa o gimnasio y desean mejorar su técnica.

### Secundario
- Fisioterapeutas y entrenadores que quieran recomendar la herramienta a sus pacientes/clientes.
- Adultos mayores con programas de movilidad.
- Principiantes en el entrenamiento de fuerza.

---

## 5. Alcance del Producto

### 5.1 Funcionalidades del MVP (Versión 1.0)

#### Módulo de Contenido
- Biblioteca de ejercicios dividida en dos modos: Rehabilitación y Entrenamiento.
- Cada ejercicio incluye:
  - Video demostrativo (15-40 segundos).
  - Descripción escrita.
  - Puntos clave de técnica.
  - Errores comunes que detectará la IA.
- Filtros por zona del cuerpo y nivel de dificultad.

#### Módulo de Sesión con IA
- Visualización del video demostrativo antes de iniciar.
- Activación de cámara con detección de pose en tiempo real.
- Superposición del esqueleto detectado.
- Feedback visual (colores + texto).
- Feedback por voz (Text-to-Speech).
- Conteo automático de repeticiones correctas.
- Opción de mostrar el video demo en miniatura (Picture-in-Picture) durante la ejecución.

#### Módulo de Seguimiento
- Historial de sesiones.
- Registro de esfuerzo percibido o nivel de dolor (escala 1-10).
- Estadísticas básicas de cumplimiento.

#### Módulo de Planificación
- Creación de planes semanales simples.
- Recordatorios mediante notificaciones.

#### Requisitos transversales
- Funcionamiento offline (videos y modelo de IA descargados).
- Onboarding con explicación de colocación del teléfono e iluminación.
- Disclaimer médico obligatorio.

### 5.2 Funcionalidades Futuras (Post-MVP)
- Realidad Aumentada ligera (guías superpuestas).
- Detección avanzada de simetría y compensaciones.
- Compartir reportes con profesionales de la salud.
- Integración con wearables.
- Planes generados por IA según objetivos o lesiones.
- Versión para tablets y modo multi-usuario (clínicas).

---

## 6. Arquitectura Técnica

**Enfoque:** Offline-first + On-device AI

### Stack Tecnológico

| Capa                        | Tecnología                          | Justificación                              |
|-----------------------------|-------------------------------------|--------------------------------------------|
| Lenguaje                    | Kotlin                              | Estándar actual Android                    |
| UI                          | Jetpack Compose                     | Moderna, declarativa y eficiente           |
| Arquitectura                | MVVM + Clean Architecture           | Separación de responsabilidades y testabilidad |
| Inyección de dependencias   | Hilt                                | Recomendado por Google                     |
| Cámara                      | CameraX                             | API moderna y estable                      |
| Visión por computadora      | MediaPipe Pose Landmarker           | Alta precisión y rendimiento en móvil      |
| Base de datos local         | Room                                | Persistencia offline                       |
| Preferencias                | DataStore                           | Configuraciones y planes                   |
| Navegación                  | Navigation Compose                  | Flujo de pantallas                         |
| Notificaciones              | WorkManager + NotificationCompat    | Recordatorios confiables                   |
| Reproducción de video       | Media3 (ExoPlayer)                  | Control fino de videos                     |
| Texto a voz                 | TextToSpeech nativo                 | Feedback auditivo sin dependencias         |
| Gráficos                    | Compose Charts / MPAndroidChart     | Progreso del usuario                       |
| Asincronía                  | Coroutines + Flow                   | Operaciones no bloqueantes                 |

### Procesamiento de IA
- Todo el análisis de pose se realiza en el dispositivo.
- No se envían imágenes ni videos a servidores.
- Modelo: MediaPipe Pose (33 landmarks).

### Gestión de videos
- Videos almacenados localmente (descarga bajo demanda o por paquetes).
- Formato: MP4 H.264, resolución 720p/1080p optimizada.

---

## 7. Estructura de Pantallas (Flujo Principal)

1. Splash + Onboarding (permisos + explicación de uso)
2. Selección de Modo (Rehabilitación / Entrenamiento)
3. Home (plan del día + acceso rápido + racha)
4. Biblioteca de ejercicios (con filtros)
5. Detalle del ejercicio (video + instrucciones + botón Iniciar)
6. Pantalla de Sesión en Vivo (cámara + IA + feedback + video miniatura opcional)
7. Resumen de Sesión
8. Historial y Estadísticas
9. Configuración de Planes y Recordatorios
10. Ajustes y Disclaimer

---

## 8. Lógica de Detección de Errores (Ejemplos)

La IA calculará ángulos articulares a partir de los landmarks de MediaPipe y comparará contra rangos aceptables.

### Ejemplos de reglas:
- **Sentadilla**: ángulo de rodilla, alineación rodilla-punta del pie, inclinación de torso.
- **Peso muerto**: neutralidad de columna, posición de la barra relativa al cuerpo.
- **Press de hombro**: apertura de codos, arco lumbar.
- **Ejercicios de rehabilitación de hombro**: elevación excesiva de trapecio, compensación cervical.

Cada ejercicio tendrá un conjunto de reglas configurables.

---

## 9. Roadmap de Desarrollo (Orientado a ejecución por agente de IA)

### Fase 0 – Preparación (1 semana)
- Configuración del proyecto Android Studio (Kotlin, Compose, Hilt, Room, CameraX, MediaPipe).
- Definición de paquetes y arquitectura base.
- Creación del repositorio y estructura de carpetas.

### Fase 1 – Fundación y Contenido (2-3 semanas)
- Diseño e implementación de todas las pantallas de UI (sin IA todavía).
- Modelo de datos (Ejercicio, Sesión, Plan, Usuario).
- Integración de Room.
- Sistema de reproducción de videos.
- Biblioteca inicial de 12-15 ejercicios (mix rehabilitación + entrenamiento) con videos placeholder.

### Fase 2 – Integración de Cámara e IA (3-4 semanas)
- Integración de CameraX.
- Integración de MediaPipe Pose Landmarker.
- Visualización del esqueleto en tiempo real.
- Cálculo de ángulos articulares.
- Implementación de reglas de detección de errores para los ejercicios prioritarios.
- Conteo automático de repeticiones.

### Fase 3 – Feedback y Experiencia de Sesión (2 semanas)
- Feedback visual (colores, texto, indicadores).
- Feedback por voz.
- Modo Picture-in-Picture del video demo.
- Pantalla de resumen de sesión.
- Registro de dolor/esfuerzo.

### Fase 4 – Planes, Historial y Pulido (1-2 semanas)
- Sistema de planes semanales.
- Notificaciones.
- Historial y estadísticas básicas.
- Onboarding completo.
- Manejo de permisos y casos de error (mala iluminación, cuerpo incompleto, etc.).
- Disclaimer médico.

### Fase 5 – Pruebas y Optimización (1-2 semanas)
- Pruebas en dispositivos reales de diferentes gamas.
- Optimización de rendimiento (FPS, consumo de batería).
- Ajustes de usabilidad.
- Preparación de build de release.

**Duración total estimada del MVP:** 10-14 semanas.

---

## 10. Recursos Necesarios

### Humanos (si aplica)
- Desarrollador Android (o agente de IA de desarrollo)
- Especialista en contenido de ejercicios (fisioterapeuta o entrenador para validar videos y reglas)
- Diseñador UI/UX (opcional para refinamiento)

### Técnicos
- Android Studio actualizado
- Dispositivos físicos para pruebas (gama media y alta)
- Cuenta de desarrollador Google Play (para distribución posterior)
- Almacenamiento para videos (inicialmente local)

### Contenido
- Videos de demostración (propios o licenciados)
- Textos de instrucciones y puntos clave validados por profesionales

---

## 11. Riesgos y Mitigaciones

| Riesgo                                      | Impacto | Mitigación                                                                 |
|---------------------------------------------|---------|----------------------------------------------------------------------------|
| Baja precisión de la IA en condiciones reales | Alto    | Guías claras de iluminación y posicionamiento + umbrales configurables     |
| Consumo excesivo de batería                 | Medio   | Optimización de resolución de cámara y frecuencia de inferencia            |
| Videos aumentan mucho el tamaño del APK     | Medio   | Descarga bajo demanda por categorías                                       |
| Responsabilidad legal por uso médico        | Alto    | Disclaimer claro y visible + no emitir diagnósticos                        |
| Dispositivos de gama baja                   | Medio   | Modo degradado sin IA (solo video + timer)                                 |

---

## 12. Aspectos de Innovación (para InnovaTec)

- Uso de IA on-device de visión por computadora aplicada a salud y deporte.
- Combinación inédita de video educativo + corrección automática en tiempo real.
- Enfoque dual (rehabilitación + entrenamiento) en una sola plataforma.
- Privacidad por diseño (cero envío de imágenes).
- Potencial de escalabilidad hacia tele-rehabilitación y apoyo a profesionales de la salud.
- Alineado con el sector **Servicios para la Salud Humana** y tecnologías digitales prioritarias.

---

## 13. Impacto Esperado

- Reducción de lesiones por mala técnica.
- Mayor adherencia a programas de rehabilitación y entrenamiento.
- Democratización del acceso a feedback de calidad.
- Apoyo a la recuperación de pacientes que no pueden asistir frecuentemente a clínica.
- Contribución a la prevención de lesiones en población físicamente activa.

---

## 14. Modelo de Sostenibilidad / Negocio (propuesta)

- Freemium: ejercicios básicos gratis + contenido premium y planes avanzados de pago.
- Licenciamiento a clínicas de fisioterapia y centros de entrenamiento.
- Suscripción mensual/anual.
- Posible alianzas con instituciones de salud o universidades.

---

## 15. Métricas de Éxito del MVP

- Tasa de finalización de sesiones > 70%
- Precisión percibida de las correcciones (encuesta post-sesión)
- Retención a 7 y 30 días
- Número de ejercicios completados por usuario por semana
- Estabilidad (crashes < 1%)

---

## 16. Entregables Finales del Proyecto

1. Código fuente completo en Android Studio.
2. APK / AAB instalable.
3. Documentación técnica.
4. Manual de usuario.
5. Lista de ejercicios implementados con reglas de detección.
6. Video demo de la aplicación funcionando.
7. Documento de presentación para InnovaTec (este plan + pitch).

---

## 17. Instrucciones para el Agente de IA Ejecutor

Este documento es la fuente de verdad del proyecto.  
El agente debe:

1. Seguir el roadmap por fases en orden.
2. Implementar primero la arquitectura base y la UI completa.
3. Integrar MediaPipe solo después de tener la estructura de pantallas y datos.
4. Validar cada fase antes de pasar a la siguiente.
5. Mantener el código limpio, documentado y siguiendo las convenciones de Kotlin + Compose.
6. Priorizar siempre el funcionamiento offline y la privacidad.
7. Incluir el disclaimer médico desde las primeras versiones.

---

**Fin del Plan Completo**

Este documento está listo para ser utilizado tanto como propuesta formal ante InnovaTec como guía de ejecución detallada por un agente de desarrollo.
