package com.aligna.health.domain.repository

import com.aligna.health.domain.model.Ejercicio
import com.aligna.health.domain.model.Plan
import com.aligna.health.domain.model.Sesion
import kotlinx.coroutines.flow.Flow

interface EjercicioRepository {
    fun ejercicios(): Flow<List<Ejercicio>>
}

interface SesionRepository {
    fun sesiones(): Flow<List<Sesion>>
    suspend fun guardar(sesion: Sesion)
}

interface PlanRepository {
    fun planes(): Flow<List<Plan>>
}
