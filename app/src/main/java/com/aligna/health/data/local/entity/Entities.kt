package com.aligna.health.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ejercicios")
data class EjercicioEntity(
    @PrimaryKey val id: String,
    val nombre: String,
    val modo: String,
    val zonaCuerpo: String,
    val nivel: Int,
    val videoUrl: String,
    val descripcion: String
)

@Entity(tableName = "sesiones")
data class SesionEntity(
    @PrimaryKey val id: String,
    val ejercicioId: String,
    val fechaEpochMs: Long,
    val repsCorrectas: Int,
    val repsTotales: Int,
    val dolorOuEsfuerzo: Int?
)

@Entity(tableName = "planes")
data class PlanEntity(
    @PrimaryKey val id: String,
    val nombre: String,
    val ejercicioIdsCsv: String,
    val diasCsv: String
)
