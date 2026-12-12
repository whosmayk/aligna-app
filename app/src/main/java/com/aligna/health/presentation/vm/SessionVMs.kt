package com.aligna.health.presentation.vm

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.*
import com.aligna.health.data.prefs.PrefsRepository
import com.aligna.health.data.prefs.UiPrefs
import com.aligna.health.data.repository.PlanRepositoryImpl
import com.aligna.health.data.repository.AccountSyncRepository
import com.aligna.health.data.repository.SesionRepositoryImpl
import com.aligna.health.domain.model.Plan
import com.aligna.health.domain.model.Sesion
import com.aligna.health.work.ReminderWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.concurrent.TimeUnit
import javax.inject.Inject

@HiltViewModel
class LiveSessionViewModel @Inject constructor(
    prefs: PrefsRepository
) : ViewModel() {
    private val _segundos = MutableStateFlow(0)
    val segundos: StateFlow<Int> = _segundos
    private val _reps = MutableStateFlow(0)
    val reps: StateFlow<Int> = _reps
    private var corriendo = false
    /** Duración de descanso preconfigurada en el detalle (60 s por defecto). */
    val restDefault = prefs.restSecs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 60)

    fun iniciar() {
        if (corriendo) return
        corriendo = true
        viewModelScope.launch {
            while (corriendo) {
                delay(1000)
                if (_restLeft.value == null) _segundos.value += 1
            }
        }
    }

    fun sumarRep() { _reps.value += 1 }
    fun quitarRep() { if (_reps.value > 0) _reps.value -= 1 }
    fun detener() { corriendo = false }
    override fun onCleared() { corriendo = false }

    // Descanso: congela el cronómetro; al llegar a 0 vuelve solo a la sesión.
    private val _restLeft = MutableStateFlow<Int?>(null)
    val restLeft: StateFlow<Int?> = _restLeft
    private val _restTotal = MutableStateFlow(0)
    val restTotal: StateFlow<Int> = _restTotal

    fun startRest(secs: Int) {
        if (_restLeft.value != null) return
        val duration = secs.coerceIn(5, 600)
        _restTotal.value = duration
        _restLeft.value = duration
        viewModelScope.launch {
            while ((_restLeft.value ?: 0) > 0) {
                delay(1000)
                _restLeft.value = ((_restLeft.value ?: 1) - 1).takeIf { it > 0 }
            }
        }
    }

    fun addRestTime(extraSecs: Int = 30) {
        val left = _restLeft.value ?: return
        val add = minOf(
            extraSecs.coerceAtLeast(0),
            600 - left,
            600 - _restTotal.value
        )
        _restLeft.value = left + add
        _restTotal.value = (_restTotal.value + add).coerceAtMost(600)
    }

    fun skipRest() { _restLeft.value = null }
}

@HiltViewModel
class SummaryViewModel @Inject constructor(
    private val sesiones: SesionRepositoryImpl
) : ViewModel() {
    suspend fun guardar(ejercicioId: String, correctas: Int, totales: Int, dolor: Int?): Sesion =
        sesiones.nueva(ejercicioId, correctas, totales, dolor)
}

@HiltViewModel
class HistoryViewModel @Inject constructor(
    sesiones: SesionRepositoryImpl
) : ViewModel() {
    val sesiones: StateFlow<List<Sesion>> =
        sesiones.sesiones().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stats: StateFlow<Triple<Int, Int, Int>> = sesiones.sesiones().map { list ->
        val hace7d = System.currentTimeMillis() - 7L * 24 * 3600 * 1000
        Triple(
            list.size,
            list.sumOf { it.repsCorrectas },
            list.count { it.fechaEpochMs >= hace7d }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Triple(0, 0, 0))
}

@HiltViewModel
class PlansViewModel @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val plans: PlanRepositoryImpl,
    private val prefs: PrefsRepository,
    private val ejercicios: com.aligna.health.data.repository.EjercicioRepositoryImpl
) : ViewModel() {
    val planes: StateFlow<List<Plan>> =
        plans.planes().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val reminderOn = prefs.reminderOn.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val reminderHour = prefs.reminderHour.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 9)
    val todos = ejercicios.ejercicios().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun guardarPlan(nombre: String, ids: List<String>, dias: List<Int>, onDone: (Boolean) -> Unit = {}) = viewModelScope.launch {
        onDone(runCatching { plans.guardarActivo(nombre.ifBlank { "Mi plan" }, ids, dias) }.isSuccess)
    }

    fun setReminder(on: Boolean, hour: Int) = viewModelScope.launch {
        prefs.setReminder(on, hour)
        val wm = WorkManager.getInstance(ctx)
        wm.cancelUniqueWork(ReminderWorker.NAME)
        if (on) {
            val now = Calendar.getInstance()
            val target = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
            }
            if (target.before(now)) target.add(Calendar.DAY_OF_YEAR, 1)
            val delayMin = (target.timeInMillis - now.timeInMillis) / 60000
            wm.enqueueUniquePeriodicWork(
                ReminderWorker.NAME, ExistingPeriodicWorkPolicy.UPDATE,
                PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
                    .setInitialDelay(delayMin, TimeUnit.MINUTES)
                    .build()
            )
        }
    }
}

@HiltViewModel
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class SettingsViewModel @Inject constructor(
    private val prefs: PrefsRepository,
    private val ui: UiPrefs,
    private val sync: AccountSyncRepository
) : ViewModel() {
    val degraded = prefs.degraded.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val lang: StateFlow<String> = ui.lang
    val theme: StateFlow<String> = ui.theme
    val modo = prefs.modo.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val restSecs = prefs.restSecs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 60)
    val syncStatus = prefs.sessionUser.flatMapLatest { uid ->
        uid?.let(sync::observeStatus) ?: flowOf(AccountSyncRepository.SyncStatus.CHECKING)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AccountSyncRepository.SyncStatus.CHECKING)
    fun setDegraded(v: Boolean) = viewModelScope.launch { prefs.setDegraded(v) }
    fun setLang(l: String) {
        ui.setLang(l)
        viewModelScope.launch { prefs.sessionUser.first()?.let { runCatching { sync.enqueueSettings(it) } } }
    }
    fun setTheme(t: String) {
        ui.setTheme(t)
        viewModelScope.launch { prefs.sessionUser.first()?.let { runCatching { sync.enqueueSettings(it) } } }
    }
    fun setModo(m: String) = viewModelScope.launch {
        prefs.setModo(m)
        prefs.sessionUser.first()?.let { runCatching { sync.enqueueSettings(it) } }
    }
}
