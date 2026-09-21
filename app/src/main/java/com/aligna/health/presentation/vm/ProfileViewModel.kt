package com.aligna.health.presentation.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aligna.health.data.local.dao.UserDao
import com.aligna.health.data.local.entity.UserEntity
import com.aligna.health.data.prefs.PrefsRepository
import com.aligna.health.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val users: UserDao,
    private val auth: AuthRepository,
    prefs: PrefsRepository
) : ViewModel() {
    val username: StateFlow<String?> =
        prefs.sessionUser.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val memberSince: StateFlow<String?> = prefs.sessionUser.flatMapLatest { u ->
        flow {
            val fmt = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            emit(u?.let { users.byUsername(it)?.let { fmt.format(Date(it.createdAt)) } })
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun rename(newName: String, onDone: (Boolean) -> Unit = {}) = viewModelScope.launch {
        val clean = newName.trim()
        val current = username.value ?: return@launch.also { onDone(false) }
        if (clean.isEmpty() || clean == current || users.byUsername(clean) != null) {
            onDone(false)
            return@launch
        }
        val old = users.byUsername(current) ?: return@launch.also { onDone(false) }
        users.insert(UserEntity(clean, old.pinHash, old.recoveryWord, old.createdAt))
        users.delete(old)
        auth.loginWithStored(clean)
        onDone(true)
    }
}
