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
    private val prefs: PrefsRepository
) : ViewModel() {
    val session: StateFlow<String?> =
        auth.session.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val sessionLabel: StateFlow<String?> =
        prefs.sessionLabel.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    suspend fun needsAccountOnboarding(uid: String): Boolean = prefs.needsAccountOnboarding(uid)

    private val _result = MutableStateFlow<AuthResult?>(null)
    val result: StateFlow<AuthResult?> = _result
    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy

    init {
        viewModelScope.launch {
            auth.session.filterNotNull().distinctUntilChanged().collect { auth.restoreSession(it) }
        }
    }

    fun clearResult() { _result.value = null }

    fun register(email: String, password: String, confirm: String, name: String) = runAuth {
        when {
            email.isBlank() || password.isBlank() || confirm.isBlank() || name.isBlank() -> AuthResult.Error("empty")
            password != confirm -> AuthResult.Error("mismatch")
            else -> auth.register(email, password, name)
        }
    }

    fun login(email: String, password: String) = runAuth {
        if (email.isBlank() || password.isBlank()) AuthResult.Error("empty") else auth.login(email, password)
    }

    fun recover(email: String) = runAuth {
        if (email.isBlank()) AuthResult.Error("empty") else auth.recover(email)
    }

    fun checkVerification() = runAuth { auth.refreshEmailVerification() }
    fun resendVerification() = runAuth { auth.resendVerification() }
    fun logout() = viewModelScope.launch { auth.logout() }

    private fun runAuth(block: suspend () -> AuthResult) = viewModelScope.launch {
        _isBusy.value = true
        _result.value = try { block() } catch (_: Exception) { AuthResult.Error("unknown") }
        _isBusy.value = false
    }
}
