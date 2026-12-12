package com.aligna.health.presentation.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aligna.health.data.prefs.PrefsRepository
import com.aligna.health.data.repository.EjercicioRepositoryImpl
import com.aligna.health.data.repository.PlanRepositoryImpl
import com.aligna.health.data.repository.AccountSyncRepository
import com.aligna.health.domain.model.Ejercicio
import com.aligna.health.domain.model.Plan
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val prefs: PrefsRepository,
    private val sync: AccountSyncRepository
) : ViewModel() {
    val disclaimerOk = prefs.disclaimerOk.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val modoSet = prefs.modo.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    fun acceptDisclaimer(onSaved: () -> Unit = {}) = viewModelScope.launch {
        prefs.setDisclaimerOk()
        onSaved()
    }
    fun chooseMode(m: String, completeOnboarding: Boolean, onSaved: () -> Unit) = viewModelScope.launch {
        prefs.setModo(m)
        prefs.sessionUser.first()?.let { uid ->
            runCatching { sync.enqueueSettings(uid) }
            if (completeOnboarding) prefs.markAccountOnboardingComplete(uid)
        }
        onSaved()
    }
}

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val repo: EjercicioRepositoryImpl,
    prefs: PrefsRepository
) : ViewModel() {
    val modo = prefs.modo.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    private val zona = MutableStateFlow<String?>(null)
    private val nivel = MutableStateFlow<Int?>(null)
    private val query = MutableStateFlow("")

    val ejercicios: StateFlow<List<Ejercicio>> = repo.ejercicios()
        .combine(modo) { list, m -> if (m == null) list else list.filter { it.modo.name == m } }
        .combine(zona) { list, z -> if (z == null) list else list.filter { it.zonaCuerpo == z } }
        .combine(nivel) { list, n -> if (n == null) list else list.filter { it.nivel == n } }
        .combine(query) { list, q -> if (q.isBlank()) list else list.filter { it.nombre.contains(q, true) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val zonas: StateFlow<List<String>> = repo.ejercicios()
        .map { list -> list.map { it.zonaCuerpo }.distinct().sorted() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init { viewModelScope.launch { repo.seedIfEmpty() } }

    fun setZona(z: String?) { zona.value = z }
    fun setNivel(n: Int?) { nivel.value = n }
    fun setQuery(q: String) { query.value = q }
}

@HiltViewModel
class DetailViewModel @Inject constructor(
    private val repo: EjercicioRepositoryImpl,
    private val prefs: PrefsRepository,
    private val sync: AccountSyncRepository
) : ViewModel() {
    fun ejercicio(id: String): Flow<Ejercicio?> = repo.ejercicios().map { list -> list.firstOrNull { it.id == id } }
    val restSecs = prefs.restSecs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 60)
    fun setRestSecs(secs: Int) = viewModelScope.launch {
        prefs.setRestSecs(secs)
        prefs.sessionUser.first()?.let { runCatching { sync.enqueueSettings(it) } }
    }
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    prefs: PrefsRepository,
    private val plans: PlanRepositoryImpl,
    private val ejercicios: EjercicioRepositoryImpl,
    private val sesiones: com.aligna.health.data.repository.SesionRepositoryImpl
) : ViewModel() {
    val modo = prefs.modo.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val planActivo: StateFlow<com.aligna.health.domain.model.Plan?> = plans.planes()
        .map { it.firstOrNull() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private fun todayDow(): Int = Calendar.getInstance().get(Calendar.DAY_OF_WEEK) // 1=domingo

    val planHoy: StateFlow<List<Ejercicio>> = combine(
        plans.planes(), ejercicios.ejercicios()
    ) { p, e ->
        val activo = p.firstOrNull() ?: return@combine emptyList()
        if (!activo.diasSemana.contains(todayDow())) return@combine emptyList()
        activo.ejercicioIds.mapNotNull { id -> e.firstOrNull { it.id == id } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Racha real: días consecutivos con sesión, contando hacia atrás desde hoy. */
    val racha: StateFlow<Int> = sesiones.sesiones().map { list ->
        val days = list.map { dayKey(it.fechaEpochMs) }.toSet()
        // Si hoy aún no hay sesión, la racha puede seguir viva desde ayer.
        var cursorMs = dayStart(System.currentTimeMillis())
        if (dayKey(cursorMs) !in days) cursorMs -= 86_400_000L
        var streak = 0
        while (dayKey(cursorMs) in days) {
            streak++
            cursorMs -= 86_400_000L
        }
        streak
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private fun dayStart(ms: Long): Long {
        val c = Calendar.getInstance().apply {
            timeInMillis = ms
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return c.timeInMillis
    }

    private fun dayKey(ms: Long): Long = dayStart(ms)

    init { viewModelScope.launch { ejercicios.seedIfEmpty() } }
}
