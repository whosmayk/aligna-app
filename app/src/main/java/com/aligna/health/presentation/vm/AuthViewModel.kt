package com.aligna.health.presentation.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aligna.health.data.prefs.PrefsRepository
import com.aligna.health.data.repository.AuthRepository
import com.aligna.health.data.repository.AuthResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val auth: AuthRepository,
    prefs: PrefsRepository
) : ViewModel() {
    val session: StateFlow<String?> =
        prefs.sessionUser.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val lastUser: StateFlow<String?> =
        prefs.lastUser.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _result = MutableStateFlow<AuthResult?>(null)
    val result: StateFlow<AuthResult?> = _result

    fun clearResult() { _result.value = null }

    fun register(u: String, pin: String, pin2: String, recovery: String) = viewModelScope.launch {
        _result.value = when {
            u.isBlank() || pin.isBlank() || recovery.isBlank() -> AuthResult.Error("empty")
            pin.length != 4 || !pin.all { it.isDigit() } -> AuthResult.Error("pin")
            pin != pin2 -> AuthResult.Error("mismatch")
            else -> auth.register(u, pin, recovery)
        }
    }

    fun login(u: String, pin: String) = viewModelScope.launch {
        _result.value = when {
            u.isBlank() || pin.isBlank() -> AuthResult.Error("empty")
            else -> auth.login(u, pin)
        }
    }

    fun recover(u: String, word: String, pin: String) = viewModelScope.launch {
        _result.value = when {
            u.isBlank() || word.isBlank() || pin.isBlank() -> AuthResult.Error("empty")
            else -> auth.recover(u, word, pin)
        }
    }

    /** Llamar solo tras éxito del BiometricPrompt del sistema. */
    fun biometricLogin() = viewModelScope.launch {
        val last = lastUser.value ?: return@launch
        auth.loginWithStored(last)
        _result.value = AuthResult.Ok
    }

    fun logout() = viewModelScope.launch { auth.logout() }
}
