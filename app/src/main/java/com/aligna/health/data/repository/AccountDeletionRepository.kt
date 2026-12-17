package com.aligna.health.data.repository

import android.app.NotificationManager
import android.content.Context
import androidx.work.WorkManager
import com.aligna.health.data.local.dao.AccountDao
import com.aligna.health.data.prefs.PrefsRepository
import com.aligna.health.work.ReminderWorker
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import javax.inject.Inject
import javax.inject.Singleton

/** Borrado definitivo de la cuenta autenticada: nube, Firebase Auth y datos del teléfono. */
@Singleton
class AccountDeletionRepository @Inject constructor(
    private val accountDao: AccountDao,
    private val prefs: PrefsRepository,
    private val sync: AccountSyncRepository,
    @ApplicationContext private val context: Context
) {
    private val auth: FirebaseAuth get() = FirebaseAuth.getInstance()

    fun currentEmail(): String? = auth.currentUser?.email

    suspend fun delete(password: String): DeletionResult = withContext(NonCancellable) {
        val user = auth.currentUser
            ?: return@withContext DeletionResult.Failed(DeletionStage.REAUTH, IllegalStateException("no session"))
        try {
            runAccountDeletion(steps(user, password))
        } finally {
            sync.pausedUid = null
        }
    }

    private fun steps(user: FirebaseUser, password: String) = object : AccountDeletionSteps {
        override suspend fun reauthenticate() {
            val email = checkNotNull(user.email)
            withTimeout(TIMEOUT_MS) {
                user.reauthenticate(EmailAuthProvider.getCredential(email, password)).await()
            }
        }

        override suspend fun deleteCloudData() {
            sync.pausedUid = user.uid
            val db = FirebaseFirestore.getInstance()
            // Las escrituras en cola deben llegar antes, o recrearían documentos después.
            withTimeout(TIMEOUT_MS) { db.waitForPendingWrites().await() }
            val root = db.collection(AccountSyncRepository.USERS).document(user.uid)
            // Firestore no borra subcolecciones en cascada. Source.SERVER falla sin conexión
            // en lugar de dar por vacía una caché incompleta.
            ACCOUNT_COLLECTIONS.forEach { name ->
                val docs = withTimeout(TIMEOUT_MS) { root.collection(name).get(Source.SERVER).await() }
                docs.documents.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    withTimeout(TIMEOUT_MS) { batch.commit().await() }
                }
            }
        }

        override suspend fun deleteAuthAccount() {
            withTimeout(TIMEOUT_MS) { user.delete().await() }
        }

        override suspend fun clearLocalData() {
            // Cada paso es independiente para que un fallo no deje el resto sin borrar.
            runCatching { accountDao.borrarDatos(user.uid) }
            runCatching { prefs.clearAccountData() }
            runCatching {
                WorkManager.getInstance(context).cancelUniqueWork(ReminderWorker.NAME)
                context.getSystemService(NotificationManager::class.java).cancelAll()
            }
            runCatching {
                // Caché offline de Firestore; los repositorios piden una instancia nueva después.
                val db = FirebaseFirestore.getInstance()
                db.terminate().await()
                db.clearPersistence().await()
            }
            auth.signOut()
        }
    }

    private companion object {
        const val TIMEOUT_MS = 30_000L
        val ACCOUNT_COLLECTIONS = listOf(
            AccountSyncRepository.SESSIONS,
            AccountSyncRepository.PLANS,
            AccountSyncRepository.SETTINGS,
            CloudRepository.COLLECTION_PROFILES,
            CloudRepository.COLLECTION_RATINGS,
            CloudRepository.COLLECTION_MESSAGES
        )
    }
}
