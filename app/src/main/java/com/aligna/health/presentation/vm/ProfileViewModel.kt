package com.aligna.health.presentation.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aligna.health.data.prefs.PrefsRepository
import com.aligna.health.data.repository.AuthRepository
import com.aligna.health.data.repository.AccountSyncRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject
import kotlinx.coroutines.flow.flowOf

@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModel @Inject constructor(
    private val auth: AuthRepository,
    prefs: PrefsRepository,
    private val sync: AccountSyncRepository
) : ViewModel() {
    val username: StateFlow<String?> =
        prefs.sessionLabel.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val memberSince: StateFlow<String?> = auth.session.flatMapLatest { uid ->
        flow {
            val fmt = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            emit(uid?.let { auth.memberSince()?.let { created -> fmt.format(Date(created)) } })
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val syncStatus = prefs.sessionUser.flatMapLatest { uid ->
        uid?.let(sync::observeStatus) ?: flowOf(AccountSyncRepository.SyncStatus.CHECKING)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AccountSyncRepository.SyncStatus.CHECKING)

    fun rename(newName: String, onDone: (Boolean) -> Unit = {}) = viewModelScope.launch {
        val clean = newName.trim()
        val current = username.value ?: return@launch.also { onDone(false) }
        if (clean.isEmpty() || clean == current) return@launch.also { onDone(false) }
        onDone(auth.updateDisplayName(clean))
    }
}
