package com.aligna.health.analysis

/**
 * Descriptor de un modelo Pose Landmarker. Las URL usan la carpeta versionada (`/1/`),
 * que es inmutable, en vez de `/latest/`, para que size + SHA-256 sean estables.
 * Si Google publica una versión nueva: subir [version], [sizeBytes] y [sha256] a la vez.
 */
data class ModelSpec(
    val fileName: String,
    val url: String,
    val version: Int,
    val sizeBytes: Long,
    val sha256: String
)

/** Calidad de la pose, de menor a mayor coste. El orden del enum importa (ordinal). */
enum class PoseQuality(val id: String, val spec: ModelSpec) {
    FAST(
        "fast",
        ModelSpec(
            fileName = "pose_landmarker_lite.task",
            url = base("lite"),
            version = 1,
            sizeBytes = 5_777_746L,
            sha256 = "59929e1d1ee95287735ddd833b19cf4ac46d29bc7afddbbf6753c459690d574a"
        )
    ),
    BALANCED(
        "balanced",
        ModelSpec(
            fileName = "pose_landmarker_full.task",
            url = base("full"),
            version = 1,
            sizeBytes = 9_398_198L,
            sha256 = "5134a3aad27a58b93da0088d431f366da362b44e3ccfbe3462b3827a839011b1"
        )
    ),
    MAX(
        "max",
        ModelSpec(
            fileName = "pose_landmarker_heavy.task",
            url = base("heavy"),
            version = 1,
            sizeBytes = 30_664_242L,
            sha256 = "64437af838a65d18e5ba7a0d39b465540069bc8aae8308de3e318aad31fcbc7b"
        )
    );

    /** Siguiente modelo más ligero, o null si ya es el más ligero. */
    fun lighter(): PoseQuality? = entries.getOrNull(ordinal - 1)

    companion object {
        val DEFAULT = MAX

        fun fromId(id: String?): PoseQuality = entries.firstOrNull { it.id == id } ?: DEFAULT

        /** Calidad efectiva: la elegida, limitada por el tope que dejó un respaldo automático. */
        fun effective(selected: PoseQuality, cap: PoseQuality?): PoseQuality =
            if (cap != null && cap.ordinal < selected.ordinal) cap else selected
    }
}

private fun base(variant: String) =
    "https://storage.googleapis.com/mediapipe-models/pose_landmarker/pose_landmarker_$variant/float16/1/pose_landmarker_$variant.task"
