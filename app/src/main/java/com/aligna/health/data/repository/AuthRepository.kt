package com.aligna.health.data.repository

import com.aligna.health.data.local.dao.UserDao
import com.aligna.health.data.local.entity.UserEntity
import com.aligna.health.data.prefs.PrefsRepository
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

sealed interface AuthResult {
    data object Ok : AuthResult
    data class Error(val code: String) : AuthResult
}

/** Autenticación 100% local: PIN con SHA-256 + palabra de recuperación. Sin servidores. */
@Singleton
class AuthRepository @Inject constructor(
    private val users: UserDao,
    private val prefs: PrefsRepository
) {
    fun sha256(s: String): String {
        val d = MessageDigest.getInstance("SHA-256").digest(s.toByteArray())
        return d.joinToString("") { "%02x".format(it) }
    }

    suspend fun register(username: String, pin: String, recovery: String): AuthResult {
        val u = username.trim()
        if (u.isEmpty() || pin.length != 4 || !pin.all { it.isDigit() } || recovery.isBlank()) {
            return AuthResult.Error(if (u.isEmpty() || recovery.isBlank()) "empty" else "pin")
        }
        if (users.byUsername(u) != null) return AuthResult.Error("exists")
        users.insert(UserEntity(u, sha256("$u:$pin"), recovery.trim().lowercase(), System.currentTimeMillis()))
        prefs.setSession(u)
        return AuthResult.Ok
    }

    suspend fun login(username: String, pin: String): AuthResult {
        val u = users.byUsername(username.trim()) ?: return AuthResult.Error("invalid")
        if (u.pinHash != sha256("${u.username}:$pin")) return AuthResult.Error("invalid")
        prefs.setSession(u.username)
        return AuthResult.Ok
    }

    suspend fun recover(username: String, word: String, newPin: String): AuthResult {
        val u = users.byUsername(username.trim()) ?: return AuthResult.Error("recovery")
        if (u.recoveryWord != word.trim().lowercase()) return AuthResult.Error("recovery")
        if (newPin.length != 4 || !newPin.all { it.isDigit() }) return AuthResult.Error("pin")
        users.updatePin(u.username, sha256("${u.username}:$newPin"))
        prefs.setSession(u.username)
        return AuthResult.Ok
    }

    suspend fun logout() = prefs.setSession(null)

    /** Reabre sesión para un usuario ya verificado (tras BiometricPrompt OK). */
    suspend fun loginWithStored(username: String) = prefs.setSession(username)
}
