package com.aligna.health.data.seed

import com.aligna.health.data.local.entity.EjercicioEntity

/**
 * Fase 1: biblioteca inicial de 14 ejercicios (7 rehab + 7 entreno).
 * Videos demo gratuitos (Wikimedia Commons, licencias libres) en streaming:
 * no van empaquetados, la app los carga solo con internet.
 */
object ExerciseSeed {

    private const val COMMONS = "https://commons.wikimedia.org/wiki/Special:FilePath/"
    private const val SQUAT = "${COMMONS}Squat%20-%20exercise%20demonstration%20video.webm"
    private const val DEADLIFT = "${COMMONS}Deadlift%20-%20exercise%20demonstration%20video.webm"
    private const val PRESS = "${COMMONS}Shoulder%20press%20-%20exercise%20demonstration%20video.webm"
    private const val ROW = "${COMMONS}Bent-over%20row%20-%20exercise%20demonstration%20video.webm"
    private const val PULLUP = "${COMMONS}Pull-ups%20-%20exercise%20demonstration%20video.webm"
    private const val LEGRAISE = "${COMMONS}Leg%20raises%20-%20exercise%20demonstration%20video.webm"
    private const val BURPEE = "${COMMONS}Burpee.webm"
    private const val XBURPEE = "${COMMONS}CrossFit%20Burpee.webm"
    private const val SPRAWL = "${COMMONS}Sprawl%20Exercise.webm"
    private const val JACKS = "${COMMONS}Jumping%20jacks%20and%20burpees.webm"
    private const val LUNGE = "${COMMONS}Kettlebell%20Lunge%20and%20Twist.webm"

    // descripcion | puntos clave (|) | errores IA (|) — formato compacto para el seed
    val all: List<EjercicioEntity> = listOf(
        e("shoulder-flexion", "Elevación frontal de hombro", "REHABILITACION", "Hombro", 1, PRESS,
            "Eleva el brazo al frente hasta la altura del hombro de forma controlada.",
            "Hombro relajado sin encoger trapecio|Codo casi extendido|Tronco estable sin arquear lumbar",
            "Elevación excesiva de trapecio|Compensación cervical|Arco lumbar"),
        e("shoulder-rotation", "Rotación externa de hombro", "REHABILITACION", "Hombro", 1, PULLUP,
            "Con codo pegado al cuerpo a 90°, rota el antebrazo hacia fuera.",
            "Codo fijo al costado|Movimiento lento y controlado|Muñeca neutra",
            "Separación del codo del tronco|Encorvamiento de hombro|Movimiento brusco"),
        e("glute-bridge", "Puente de glúteo", "REHABILITACION", "Cadera", 1, LEGRAISE,
            "Acostado boca arriba, eleva la cadera apretando glúteos.",
            "Rodillas alineadas con caderas|Glúteos activos arriba 2 s|Respiración continua",
            "Hiperextensión lumbar|Rodillas que se juntan|Apnea durante el esfuerzo"),
        e("assisted-squat", "Sentadilla asistida con silla", "REHABILITACION", "Pierna", 1, SQUAT,
            "Siéntate y levántate de una silla controlando el movimiento.",
            "Peso en talones|Rodillas siguen la punta del pie|Espalda larga",
            "Rodillas colapsan hacia dentro|Torso se desploma|Impulso con brazos"),
        e("heel-raises", "Elevación de talones", "REHABILITACION", "Pantorrilla", 1, BURPEE,
            "De pie, elévate sobre las puntas y baja lento.",
            "Subida completa|Bajada en 3 s|Apoyo para equilibrio si hace falta",
            "Rebote abajo|Apoyo solo en un pie|Tronco inclinado adelante"),
        e("seated-knee-extension", "Extensión de rodilla sentado", "REHABILITACION", "Rodilla", 2, LEGRAISE,
            "Sentado, extiende la rodilla hasta alinear el muslo con la pierna.",
            "Espalda apoyada|Pausa de 2 s arriba|Bajada controlada",
            "Balanceo del tronco|Bloqueo brusco de rodilla|Subir con impulso"),
        e("hip-abduction", "Abducción de cadera de pie", "REHABILITACION", "Cadera", 2, JACKS,
            "De pie con apoyo, separa la pierna lateralmente sin inclinarte.",
            "Tronco vertical|Punta del pie al frente|Rango sin dolor",
            "Inclinación lateral del tronco|Rotación externa del pie|Subir el hombro"),
        e("squat", "Sentadilla", "ENTRENAMIENTO", "Pierna", 2, SQUAT,
            "Baja caderas hasta muslos paralelos manteniendo el pecho alto.",
            "Rodillas alineadas con pies|Torso inclinado < 45°|Talones pegados al suelo",
            "Valgo de rodilla|Torso excesivamente inclinado|Talones que se levantan"),
        e("romanian-deadlift", "Peso muerto rumano", "ENTRENAMIENTO", "Espalda", 3, DEADLIFT,
            "Bisagra de cadera con espalda neutra, barra cerca de las piernas.",
            "Columna neutra todo el recorrido|Bisagra desde la cadera|Barra pegada al cuerpo",
            "Flexión lumbar|Barra separada del cuerpo|Hiperextensión arriba"),
        e("shoulder-press", "Press de hombro", "ENTRENAMIENTO", "Hombro", 2, PRESS,
            "Empuja hacia arriba sin arquear la zona lumbar.",
            "Codos ligeramente al frente|Core activo|Bajada hasta mentón",
            "Arco lumbar excesivo|Codos totalmente abiertos|Encorvar cervicales"),
        e("pushup", "Flexiones", "ENTRENAMIENTO", "Pecho", 2, XBURPEE,
            "Cuerpo en línea recta, baja el pecho hasta casi tocar el suelo.",
            "Cuerpo rígido como tabla|Codos a ~45°|Rango completo",
            "Cadera hundida|Codos totalmente abiertos|Medio rango"),
        e("plank", "Plancha", "ENTRENAMIENTO", "Core", 1, SPRAWL,
            "Mantén el cuerpo recto apoyado en antebrazos y puntas.",
            "Cadera a la altura de hombros|Glúteos y abdomen activos|Cuello neutro",
            "Cadera caída o elevada|Apnea|Mirada al frente forzando cervical"),
        e("lunge", "Zancadas", "ENTRENAMIENTO", "Pierna", 2, LUNGE,
            "Paso largo al frente, baja hasta 90° en ambas rodillas.",
            "Rodilla delantera sobre el tobillo|Tronco vertical|Paso amplio",
            "Rodilla sobrepasa la punta del pie|Tronco inclinado|Pasos cortos"),
        e("bent-over-row", "Remo inclinado", "ENTRENAMIENTO", "Espalda", 3, ROW,
            "Tronco inclinado ~45°, tira los codos atrás apretando escápulas.",
            "Espalda neutra|Escápulas se juntan|Codos pegados al cuerpo",
            "Joroba dorsal|Tirón con impulso|Cuello colgando")
    )

    private fun e(
        id: String, nombre: String, modo: String, zona: String, nivel: Int,
        video: String, desc: String, claves: String, errores: String
    ) = EjercicioEntity(id, nombre, modo, zona, nivel, video, desc)
}

/** Metadatos ricos (puntos clave + errores IA) por id — Fase 1 en memoria, Fase 4 a Room. */
object ExerciseMeta {
    private val claves = mapOf(
        "shoulder-flexion" to listOf("Hombro relajado sin encoger trapecio", "Codo casi extendido", "Tronco estable sin arquear lumbar"),
        "shoulder-rotation" to listOf("Codo fijo al costado", "Movimiento lento y controlado", "Muñeca neutra"),
        "glute-bridge" to listOf("Rodillas alineadas con caderas", "Glúteos activos arriba 2 s", "Respiración continua"),
        "assisted-squat" to listOf("Peso en talones", "Rodillas siguen la punta del pie", "Espalda larga"),
        "heel-raises" to listOf("Subida completa", "Bajada en 3 s", "Apoyo para equilibrio si hace falta"),
        "seated-knee-extension" to listOf("Espalda apoyada", "Pausa de 2 s arriba", "Bajada controlada"),
        "hip-abduction" to listOf("Tronco vertical", "Punta del pie al frente", "Rango sin dolor"),
        "squat" to listOf("Rodillas alineadas con pies", "Torso inclinado < 45°", "Talones pegados al suelo"),
        "romanian-deadlift" to listOf("Columna neutra todo el recorrido", "Bisagra desde la cadera", "Barra pegada al cuerpo"),
        "shoulder-press" to listOf("Codos ligeramente al frente", "Core activo", "Bajada hasta mentón"),
        "pushup" to listOf("Cuerpo rígido como tabla", "Codos a ~45°", "Rango completo"),
        "plank" to listOf("Cadera a la altura de hombros", "Glúteos y abdomen activos", "Cuello neutro"),
        "lunge" to listOf("Rodilla delantera sobre el tobillo", "Tronco vertical", "Paso amplio"),
        "bent-over-row" to listOf("Espalda neutra", "Escápulas se juntan", "Codos pegados al cuerpo")
    )
    private val errores = mapOf(
        "shoulder-flexion" to listOf("Elevación excesiva de trapecio", "Compensación cervical", "Arco lumbar"),
        "shoulder-rotation" to listOf("Separación del codo del tronco", "Encorvamiento de hombro", "Movimiento brusco"),
        "glute-bridge" to listOf("Hiperextensión lumbar", "Rodillas que se juntan", "Apnea durante el esfuerzo"),
        "assisted-squat" to listOf("Rodillas colapsan hacia dentro", "Torso se desploma", "Impulso con brazos"),
        "heel-raises" to listOf("Rebote abajo", "Apoyo en un solo pie", "Tronco inclinado adelante"),
        "seated-knee-extension" to listOf("Balanceo del tronco", "Bloqueo brusco de rodilla", "Subir con impulso"),
        "hip-abduction" to listOf("Inclinación lateral del tronco", "Rotación externa del pie", "Subir el hombro"),
        "squat" to listOf("Valgo de rodilla", "Torso excesivamente inclinado", "Talones que se levantan"),
        "romanian-deadlift" to listOf("Flexión lumbar", "Barra separada del cuerpo", "Hiperextensión arriba"),
        "shoulder-press" to listOf("Arco lumbar excesivo", "Codos totalmente abiertos", "Encorvar cervicales"),
        "pushup" to listOf("Cadera hundida", "Codos totalmente abiertos", "Medio rango"),
        "plank" to listOf("Cadera caída o elevada", "Apnea", "Mirada al frente forzando cervical"),
        "lunge" to listOf("Rodilla sobrepasa la punta del pie", "Tronco inclinado", "Pasos cortos"),
        "bent-over-row" to listOf("Joroba dorsal", "Tirón con impulso", "Cuello colgando")
    )
    fun keyPoints(id: String) = claves[id].orEmpty()
    fun aiErrors(id: String) = errores[id].orEmpty()
}
