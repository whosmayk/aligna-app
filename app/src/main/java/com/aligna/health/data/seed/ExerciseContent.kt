package com.aligna.health.data.seed

/**
 * Contenido de ejercicios en EN y PT, claveado por id.
 * La BD guarda español; el repositorio superpone este contenido según el idioma.
 */
data class LocalizedContent(
    val nombre: String,
    val descripcion: String,
    val puntos: List<String>,
    val errores: List<String>
)

private fun c(n: String, d: String, p1: String, p2: String, p3: String, e1: String, e2: String, e3: String) =
    LocalizedContent(n, d, listOf(p1, p2, p3), listOf(e1, e2, e3))

val CONTENT_EN: Map<String, LocalizedContent> = mapOf(
    "shoulder-flexion" to c("Front shoulder raise", "Raise your arm forward to shoulder height in a controlled way.",
        "Relaxed shoulder, no shrugging", "Elbow almost straight", "Stable trunk, no lower-back arch",
        "Excessive trap shrug", "Neck compensation", "Lower-back arch"),
    "shoulder-rotation" to c("Shoulder external rotation", "With elbow tucked at 90°, rotate your forearm outward.",
        "Elbow pinned to your side", "Slow, controlled motion", "Neutral wrist",
        "Elbow leaving the trunk", "Rounded shoulder", "Jerky motion"),
    "glute-bridge" to c("Glute bridge", "Lying on your back, lift your hips squeezing your glutes.",
        "Knees aligned with hips", "Glutes tight for 2 s at top", "Keep breathing",
        "Lower-back hyperextension", "Knees caving in", "Holding your breath"),
    "assisted-squat" to c("Assisted chair squat", "Sit down and stand up from a chair controlling the motion.",
        "Weight on heels", "Knees track over toes", "Long spine",
        "Knees collapsing inward", "Torso collapsing", "Pushing up with arms"),
    "heel-raises" to c("Heel raises", "Standing, rise onto your toes and lower slowly.",
        "Full rise", "3 s lowering", "Hold support for balance if needed",
        "Bouncing at the bottom", "Single-leg support", "Trunk leaning forward"),
    "seated-knee-extension" to c("Seated knee extension", "Seated, extend your knee until thigh and shin align.",
        "Back supported", "2 s pause at top", "Controlled lowering",
        "Trunk rocking", "Harsh knee lockout", "Swinging up"),
    "hip-abduction" to c("Standing hip abduction", "Standing with support, move your leg sideways without leaning.",
        "Vertical trunk", "Toes pointing forward", "Pain-free range",
        "Side trunk lean", "Foot rotating outward", "Raised shoulder"),
    "squat" to c("Squat", "Lower your hips to parallel thighs keeping your chest up.",
        "Knees aligned with feet", "Torso lean under 45°", "Heels glued to floor",
        "Knee valgus", "Excessive torso lean", "Heels lifting"),
    "romanian-deadlift" to c("Romanian deadlift", "Hip hinge with neutral spine, bar close to your legs.",
        "Neutral spine throughout", "Hinge from the hips", "Bar close to body",
        "Lumbar flexion", "Bar drifting away", "Hyperextension at top"),
    "shoulder-press" to c("Shoulder press", "Press overhead without arching your lower back.",
        "Elbows slightly forward", "Braced core", "Lower to chin level",
        "Excessive lower-back arch", "Fully flared elbows", "Craned neck"),
    "pushup" to c("Push-up", "Body in a straight line, lower your chest almost to the floor.",
        "Rigid plank body", "Elbows at ~45°", "Full range",
        "Sagging hips", "Fully flared elbows", "Half range"),
    "plank" to c("Plank", "Hold your body straight on forearms and toes.",
        "Hips at shoulder height", "Glutes and abs engaged", "Neutral neck",
        "Hips sagging or piked", "Holding breath", "Staring forward straining neck"),
    "lunge" to c("Lunges", "Long step forward, lower to 90° in both knees.",
        "Front knee over ankle", "Vertical trunk", "Long stride",
        "Knee passing toes", "Leaning trunk", "Short steps"),
    "bent-over-row" to c("Bent-over row", "Trunk tilted ~45°, pull elbows back squeezing shoulder blades.",
        "Neutral spine", "Shoulder blades together", "Elbows close to body",
        "Rounded upper back", "Jerking the weight", "Hanging neck")
)

val CONTENT_PT: Map<String, LocalizedContent> = mapOf(
    "shoulder-flexion" to c("Elevação frontal de ombro", "Eleve o braço à frente até a altura do ombro de forma controlada.",
        "Ombro relaxado sem encolher o trapézio", "Cotovelo quase estendido", "Tronco estável sem arquear a lombar",
        "Elevação excessiva do trapézio", "Compensação cervical", "Arco lombar"),
    "shoulder-rotation" to c("Rotação externa de ombro", "Com o cotovelo junto ao corpo a 90°, gire o antebraço para fora.",
        "Cotovelo fixo ao lado", "Movimento lento e controlado", "Punho neutro",
        "Cotovelo longe do tronco", "Ombro curvado", "Movimento brusco"),
    "glute-bridge" to c("Ponte de glúteo", "Deitado de costas, eleve o quadril contraindo os glúteos.",
        "Joelhos alinhados com o quadril", "Glúteos ativos 2 s em cima", "Respiração contínua",
        "Hiperextensão lombar", "Joelhos se juntando", "Prender a respiração"),
    "assisted-squat" to c("Agachamento assistido com cadeira", "Sente-se e levante-se da cadeira controlando o movimento.",
        "Peso nos calcanhares", "Joelhos seguem a ponta do pé", "Coluna alongada",
        "Joelhos para dentro", "Tronco desabando", "Impulso com os braços"),
    "heel-raises" to c("Elevação de calcanhares", "Em pé, eleve-se nas pontas e desça devagar.",
        "Subida completa", "Descida em 3 s", "Apoio para equilíbrio se preciso",
        "Rebote embaixo", "Apoio em um só pé", "Tronco inclinado à frente"),
    "seated-knee-extension" to c("Extensão de joelho sentado", "Sentado, estenda o joelho até alinhar coxa e perna.",
        "Costas apoiadas", "Pausa de 2 s em cima", "Descida controlada",
        "Balanço do tronco", "Travamento brusco do joelho", "Subir com impulso"),
    "hip-abduction" to c("Abdução de quadril em pé", "Em pé com apoio, afaste a perna lateralmente sem inclinar-se.",
        "Tronco vertical", "Ponta do pé à frente", "Amplitude sem dor",
        "Inclinação lateral do tronco", "Rotação externa do pé", "Levantar o ombro"),
    "squat" to c("Agachamento", "Desça o quadril até coxas paralelas mantendo o peito alto.",
        "Joelhos alinhados com os pés", "Tronco inclinado < 45°", "Calcanhares no chão",
        "Valgo de joelho", "Tronco muito inclinado", "Calcanhares levantando"),
    "romanian-deadlift" to c("Levantamento terra romeno", "Dobra de quadril com coluna neutra, barra perto das pernas.",
        "Coluna neutra o tempo todo", "Dobra a partir do quadril", "Barra junto ao corpo",
        "Flexão lombar", "Barra longe do corpo", "Hiperextensão em cima"),
    "shoulder-press" to c("Desenvolvimento de ombros", "Empurre para cima sem arquear a lombar.",
        "Cotovelos levemente à frente", "Core ativo", "Descida até o queixo",
        "Arco lombar excessivo", "Cotovelos totalmente abertos", "Pescoço projetado"),
    "pushup" to c("Flexões", "Corpo em linha reta, desça o peito até quase o chão.",
        "Corpo rígido como tábua", "Cotovelos a ~45°", "Amplitude completa",
        "Quadril afundado", "Cotovelos totalmente abertos", "Meia amplitude"),
    "plank" to c("Prancha", "Mantenha o corpo reto apoiado em antebraços e pontas.",
        "Quadril na altura dos ombros", "Glúteos e abdômen ativos", "Pescoço neutro",
        "Quadril caído ou elevado", "Apneia", "Olhar à frente forçando a cervical"),
    "lunge" to c("Avanços", "Passo largo à frente, desça até 90° nos dois joelhos.",
        "Joelho da frente sobre o tornozelo", "Tronco vertical", "Passo amplo",
        "Joelho além da ponta do pé", "Tronco inclinado", "Passos curtos"),
    "bent-over-row" to c("Remada curvada", "Tronco inclinado ~45°, puxe os cotovelos atrás unindo as escápulas.",
        "Coluna neutra", "Escápulas unidas", "Cotovelos junto ao corpo",
        "Corcunda dorsal", "Puxada com impulso", "Pescoço pendente")
)

/** Zonas ES → EN / PT (filtros, tarjetas). */
val ZONE_EN = mapOf(
    "Hombro" to "Shoulder", "Cadera" to "Hip", "Pierna" to "Leg",
    "Pantorrilla" to "Calf", "Rodilla" to "Knee", "Espalda" to "Back",
    "Pecho" to "Chest", "Core" to "Core"
)
val ZONE_PT = mapOf(
    "Hombro" to "Ombro", "Cadera" to "Quadril", "Pierna" to "Perna",
    "Pantorrilla" to "Panturrilha", "Rodilla" to "Joelho", "Espalda" to "Costas",
    "Pecho" to "Peito", "Core" to "Core"
)

fun localizeZone(zonaEs: String, lang: String): String = when (lang) {
    "en" -> ZONE_EN[zonaEs] ?: zonaEs
    "pt" -> ZONE_PT[zonaEs] ?: zonaEs
    else -> zonaEs
}

fun localizeContent(id: String, lang: String): LocalizedContent? = when (lang) {
    "en" -> CONTENT_EN[id]
    "pt" -> CONTENT_PT[id]
    else -> null
}
