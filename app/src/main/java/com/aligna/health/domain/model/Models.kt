package com.aligna.health.domain.model

enum class Modo { REHABILITACION, ENTRENAMIENTO }

data class Ejercicio(
    val id: String,
    val nombre: String,
    val modo: Modo,
    val zonaCuerpo: String,
    val nivel: Int,
    val videoUrl: String,
    val descripcion: String,
    val puntosClave: List<String> = emptyList(),
    val erroresDetectables: List<String> = emptyList()
)

data class Sesion(
    val id: String,
    val ejercicioId: String,
    val fechaEpochMs: Long,
    val repsCorrectas: Int,
    val repsTotales: Int,
    val dolorOuEsfuerzo: Int? = null
)

data class Plan(
    val id: String,
    val nombre: String,
    val ejercicioIds: List<String>,
    val diasSemana: List<Int>
)
