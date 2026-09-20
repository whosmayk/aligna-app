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

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy

    fun clearResult() { _result.value = null }

    /** Error de biometría del sistema (huella fallida/cancelada): se muestra como texto. */
    fun bioError() { _result.value = AuthResult.Error("bio") }

    fun register(u: String, pin: String, pin2: String, recovery: String) = viewModelScope.launch {
        _isBusy.value = true
        _result.value = when {
            u.isBlank() || pin.isBlank() || recovery.isBlank() -> AuthResult.Error("empty")
            pin.length != 4 || !pin.all { it.isDigit() } -> AuthResult.Error("pin")
            pin != pin2 -> AuthResult.Error("mismatch")
            else -> auth.register(u, pin, recovery)
        }
        _isBusy.value = false
    }

    fun login(u: String, pin: String) = viewModelScope.launch {
        _isBusy.value = true
        _result.value = when {
            u.isBlank() || pin.isBlank() -> AuthResult.Error("empty")
            else -> auth.login(u, pin)
        }
        _isBusy.value = false
    }

    fun recover(u: String, word: String, pin: String) = viewModelScope.launch {
        _isBusy.value = true
        _result.value = when {
            u.isBlank() || word.isBlank() || pin.isBlank() -> AuthResult.Error("empty")
            pin.length != 4 || !pin.all { it.isDigit() } -> AuthResult.Error("pin")
            else -> auth.recover(u, word, pin)
        }
        _isBusy.value = false
    }

    /** Llamar solo tras éxito del BiometricPrompt del sistema. */
    fun biometricLogin() = viewModelScope.launch {
        _isBusy.value = true
        val last = lastUser.value ?: return@launch.also { _isBusy.value = false }
        auth.loginWithStored(last)
        _result.value = AuthResult.Ok
        _isBusy.value = false
    }

    fun logout() = viewModelScope.launch { auth.logout() }
}
