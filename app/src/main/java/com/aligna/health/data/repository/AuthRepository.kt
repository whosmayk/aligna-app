package com.aligna.health.data.repository

import android.util.Log
import com.aligna.health.BuildConfig
import com.aligna.health.data.prefs.PrefsRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

sealed interface AuthResult {
    data object Ok : AuthResult
    data class Error(val code: String) : AuthResult
    data class VerificationRequired(val email: String) : AuthResult
    data class ResetSent(val email: String) : AuthResult
}

/** Firebase Auth es la identidad remota; Room conserva validación de cuentas heredadas locales. */
@Singleton
class AuthRepository @Inject constructor(
    private val prefs: PrefsRepository,
    private val sync: AccountSyncRepository
) {
    private val auth: FirebaseAuth get() = FirebaseAuth.getInstance()

    val session: Flow<String?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebase ->
            val user = firebase.currentUser
            trySend(user?.takeIf { it.isEmailVerified }?.uid)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    suspend fun register(email: String, password: String, displayName: String): AuthResult {
        return try {
        if (!validEmail(email)) return AuthResult.Error("email")
        if (password.length < 8) return AuthResult.Error("password")
        if (displayName.isBlank()) return AuthResult.Error("empty")
        val user = auth.createUserWithEmailAndPassword(email.trim(), password).await().user
            ?: return AuthResult.Error("unknown")
        user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(displayName.trim()).build()).await()
        user.sendEmailVerification().await()
        AuthResult.VerificationRequired(user.email ?: email.trim())
    } catch (e: Exception) {
        mapError(e)
    }
    }

    suspend fun login(email: String, password: String): AuthResult {
        return try {
        if (!validEmail(email) || password.isBlank()) return AuthResult.Error("invalid")
        val user = auth.signInWithEmailAndPassword(email.trim(), password).await().user
            ?: return AuthResult.Error("invalid")
        user.reload().await()
        val refreshed = auth.currentUser ?: return AuthResult.Error("invalid")
        if (!refreshed.isEmailVerified) {
            AuthResult.VerificationRequired(refreshed.email ?: email.trim())
        } else {
            finishVerifiedUser(refreshed.uid, refreshed.email, refreshed.displayName)
            AuthResult.Ok
        }
    } catch (e: Exception) {
        mapError(e)
    }
    }

    suspend fun refreshEmailVerification(): AuthResult {
        return try {
        val user = auth.currentUser ?: return AuthResult.Error("invalid")
        user.reload().await()
        val refreshed = auth.currentUser ?: return AuthResult.Error("invalid")
        if (!refreshed.isEmailVerified) return AuthResult.VerificationRequired(refreshed.email.orEmpty())
        finishVerifiedUser(refreshed.uid, refreshed.email, refreshed.displayName)
        AuthResult.Ok
    } catch (e: Exception) {
        mapError(e)
    }
    }

    suspend fun resendVerification(): AuthResult {
        return try {
        val user = auth.currentUser ?: return AuthResult.Error("invalid")
        user.sendEmailVerification().await()
        AuthResult.VerificationRequired(user.email.orEmpty())
    } catch (e: Exception) {
        mapError(e)
    }
    }

    suspend fun recover(email: String): AuthResult {
        return try {
        if (!validEmail(email)) return AuthResult.Error("email")
        auth.sendPasswordResetEmail(email.trim()).await()
        AuthResult.ResetSent(email.trim())
    } catch (e: Exception) {
        mapError(e)
    }
    }

    suspend fun logout() {
        auth.signOut()
        prefs.setSession(null)
    }

    suspend fun restoreSession(uid: String) {
        val user = auth.currentUser?.takeIf { it.uid == uid && it.isEmailVerified } ?: return
        prefs.setSession(uid, user.displayName?.takeIf { it.isNotBlank() } ?: user.email ?: "Aligna")
        runCatching { sync.sync(uid) }
    }

    suspend fun updateDisplayName(value: String): Boolean = runCatching {
        val user = auth.currentUser ?: return false
        user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(value.trim()).build()).await()
        prefs.setSession(user.uid, value.trim())
        true
    }.getOrDefault(false)

    suspend fun memberSince(): Long? = auth.currentUser?.metadata?.creationTimestamp

    private suspend fun finishVerifiedUser(uid: String, email: String?, displayName: String?) {
        prefs.setSession(uid, displayName?.takeIf { it.isNotBlank() } ?: email ?: "Aligna")
        // El acceso no se bloquea por una caída temporal de Firestore: Room sigue siendo local-first.
        runCatching { sync.sync(uid) }
    }

    private fun validEmail(value: String): Boolean =
        value.trim().matches(Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))

    private fun mapError(error: Throwable): AuthResult.Error {
        val chain = generateSequence(error) { it.cause }.toList()
        val root = chain.last()
        val firebaseError = chain.filterIsInstance<FirebaseAuthException>().firstOrNull()
        if (BuildConfig.DEBUG) {
            Log.w("AlignaAuth", "Authentication request failed: ${firebaseError?.errorCode ?: root.javaClass.simpleName}")
        }
        val code = when (root) {
            is FirebaseAuthUserCollisionException -> "exists"
            is FirebaseAuthWeakPasswordException -> "password"
            is FirebaseAuthInvalidCredentialsException, is FirebaseAuthInvalidUserException -> "invalid"
            else -> when {
                root.message?.contains("network", ignoreCase = true) == true -> "network"
                root is FirebaseAuthException && root.errorCode.contains("OPERATION_NOT_ALLOWED") -> "provider"
                root.message?.contains("email", ignoreCase = true) == true -> "email"
                else -> "unknown"
            }
        }
        return AuthResult.Error(code)
    }
}
