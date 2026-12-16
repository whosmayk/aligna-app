package com.aligna.health.presentation.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aligna.health.R
import com.aligna.health.data.repository.AccountDeletionRepository
import com.aligna.health.data.repository.AuthRepository
import com.aligna.health.data.repository.AuthResult
import com.aligna.health.data.repository.DeletionResult
import com.aligna.health.data.repository.DeletionStage
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.firestore.FirebaseFirestoreException
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DeleteAccountState(
    val busy: Boolean = false,
    val deleted: Boolean = false,
    val messageRes: Int? = null,
    val isError: Boolean = false
)

@HiltViewModel
class DeleteAccountViewModel @Inject constructor(
    private val deletion: AccountDeletionRepository,
    private val auth: AuthRepository
) : ViewModel() {
    private val _state = MutableStateFlow(DeleteAccountState())
    val state: StateFlow<DeleteAccountState> = _state
    val email: String = deletion.currentEmail().orEmpty()

    fun clearMessage() = _state.update { it.copy(messageRes = null) }

    fun delete(password: String) {
        if (_state.value.busy) return
        _state.value = DeleteAccountState(busy = true)
        viewModelScope.launch {
            _state.value = when (val result = deletion.delete(password)) {
                DeletionResult.Deleted -> DeleteAccountState(deleted = true)
                is DeletionResult.Failed -> DeleteAccountState(messageRes = errorRes(result), isError = true)
            }
        }
    }

    fun sendPasswordReset() {
        viewModelScope.launch {
            val sent = auth.recover(email) is AuthResult.ResetSent
            _state.update {
                it.copy(
                    messageRes = if (sent) R.string.delete_account_reset_sent else R.string.delete_account_error_network,
                    isError = !sent
                )
            }
        }
    }

    private fun errorRes(failed: DeletionResult.Failed): Int {
        val cause = failed.cause
        val offline = cause is FirebaseNetworkException || cause is TimeoutCancellationException ||
            (cause is FirebaseFirestoreException && cause.code == FirebaseFirestoreException.Code.UNAVAILABLE)
        return when {
            failed.stage == DeletionStage.ACCOUNT -> R.string.delete_account_error_partial
            offline -> R.string.delete_account_error_network
            cause is FirebaseTooManyRequestsException -> R.string.delete_account_error_attempts
            failed.stage == DeletionStage.REAUTH && cause is FirebaseAuthInvalidCredentialsException ->
                R.string.delete_account_error_password
            else -> R.string.delete_account_error_unknown
        }
    }
}
