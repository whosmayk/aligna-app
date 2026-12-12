package com.aligna.health.data.repository

import com.aligna.health.data.local.dao.EjercicioDao
import com.aligna.health.data.local.dao.PlanDao
import com.aligna.health.data.local.dao.SesionDao
import com.aligna.health.data.local.entity.EjercicioEntity
import com.aligna.health.data.local.entity.PlanEntity
import com.aligna.health.data.local.entity.SesionEntity
import com.aligna.health.data.seed.ExerciseMeta
import com.aligna.health.data.seed.ExerciseSeed
import com.aligna.health.data.seed.localizeContent
import com.aligna.health.data.seed.localizeZone
import com.aligna.health.data.prefs.UiPrefs
import com.aligna.health.data.prefs.PrefsRepository
import com.aligna.health.domain.model.Ejercicio
import com.aligna.health.domain.model.Modo
import com.aligna.health.domain.model.Plan
import com.aligna.health.domain.model.Sesion
import com.aligna.health.domain.repository.EjercicioRepository
import com.aligna.health.domain.repository.PlanRepository
import com.aligna.health.domain.repository.SesionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

fun EjercicioEntity.toDomain(lang: String = "es"): Ejercicio {
    val overlay = localizeContent(id, lang)
    return Ejercicio(
        id = id,
        nombre = overlay?.nombre ?: nombre,
        modo = if (modo == "REHABILITACION") Modo.REHABILITACION else Modo.ENTRENAMIENTO,
        zonaCuerpo = localizeZone(zonaCuerpo, lang),
        nivel = nivel,
        videoUrl = videoUrl,
        descripcion = overlay?.descripcion ?: descripcion,
        puntosClave = overlay?.puntos ?: ExerciseMeta.keyPoints(id),
        erroresDetectables = overlay?.errores ?: ExerciseMeta.aiErrors(id)
    )
}

fun SesionEntity.toDomain() = Sesion(id, ejercicioId, fechaEpochMs, repsCorrectas, repsTotales, dolorOuEsfuerzo)
fun PlanEntity.toDomain() = Plan(
    id, nombre,
    ejercicioIdsCsv.split(",").filter { it.isNotBlank() },
    diasCsv.split(",").mapNotNull { it.toIntOrNull() }
)

@Singleton
class EjercicioRepositoryImpl @Inject constructor(
    private val dao: EjercicioDao,
    private val ui: UiPrefs
) : EjercicioRepository {
    override fun ejercicios(): Flow<List<Ejercicio>> =
        dao.observar().combine(ui.lang) { list, lang -> list.map { it.toDomain(lang) } }

    suspend fun seedIfEmpty() {
        if (dao.observar().first().isEmpty()) dao.insertar(ExerciseSeed.all)
    }
}

@Singleton
@OptIn(ExperimentalCoroutinesApi::class)
class SesionRepositoryImpl @Inject constructor(
    private val dao: SesionDao,
    private val prefs: PrefsRepository,
    private val sync: AccountSyncRepository
) : SesionRepository {
    override fun sesiones(): Flow<List<Sesion>> = prefs.sessionUser.flatMapLatest { owner ->
        if (owner == null) kotlinx.coroutines.flow.flowOf(emptyList())
        else dao.observar(owner).map { list -> list.map { it.toDomain() } }
    }
    override suspend fun guardar(sesion: Sesion) {
        val owner = prefs.sessionUser.first() ?: return
        val row = SesionEntity(sesion.id, sesion.ejercicioId, sesion.fechaEpochMs, sesion.repsCorrectas, sesion.repsTotales, sesion.dolorOuEsfuerzo, owner)
        dao.insertar(row)
        if (owner.isNotBlank()) sync.enqueueSession(owner, row)
    }

    suspend fun nueva(ejercicioId: String, correctas: Int, totales: Int, dolor: Int?): Sesion {
        val s = Sesion(UUID.randomUUID().toString(), ejercicioId, System.currentTimeMillis(), correctas, totales, dolor)
        guardar(s)
        return s
    }
}

@Singleton
@OptIn(ExperimentalCoroutinesApi::class)
class PlanRepositoryImpl @Inject constructor(
    private val dao: PlanDao,
    private val prefs: PrefsRepository,
    private val sync: AccountSyncRepository
) : PlanRepository {
    override fun planes(): Flow<List<Plan>> = prefs.sessionUser.flatMapLatest { owner ->
        if (owner == null) kotlinx.coroutines.flow.flowOf(emptyList())
        else dao.observar(owner).map { list -> list.map { it.toDomain() } }
    }

    suspend fun guardarActivo(nombre: String, ejercicioIds: List<String>, dias: List<Int>) {
        val owner = prefs.sessionUser.first() ?: return
        val row = PlanEntity("activo", nombre, ejercicioIds.joinToString(","), dias.joinToString(","), owner, System.currentTimeMillis())
        dao.insertar(row)
        if (owner.isNotBlank()) sync.enqueuePlan(owner, row)
    }
}
