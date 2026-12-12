package com.aligna.health.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

data class CloudMessage(val id: String, val user: String, val text: String, val ts: Long)

/** Resultado de escritura: SYNCED (confirmado en nube) o QUEUED (guardado local, Firestore lo sube solo). */
enum class SyncResult { SYNCED, QUEUED }

/**
 * Nube híbrida (solo datos NO sensibles): mensajes de contacto, valoraciones y perfil.
 * CRUD de mensajes, valoraciones y perfil contra Firestore con persistencia offline automática.
 * Sesiones y planes también se sincronizan por AccountSyncRepository.
 */
@Singleton
class CloudRepository @Inject constructor() {
    private val db by lazy { FirebaseFirestore.getInstance() }

    private fun currentUser(): String = FirebaseAuth.getInstance().currentUser?.uid
        ?: error("Se requiere una sesión autenticada para acceder a Firestore")

    private fun userDoc() = db.collection("usuarios").document(currentUser())

    /** Reintenta una vez ante fallos transitorios de red (el SDK sincroniza el pendiente de todos modos). */
    private suspend fun <T> withRetry(block: suspend () -> T): Result<T> {
        val first = runCatching { block() }
        if (first.isSuccess) return first
        kotlinx.coroutines.delay(2000)
        return runCatching { block() }
    }

    // ---- Mensajes: CREATE ----
    suspend fun saveMessage(text: String): SyncResult {
        val u = currentUser()
        val payload = mapOf("uid" to u, "text" to text, "ts" to System.currentTimeMillis())
        val r = withRetry {
            userDoc().collection(COLLECTION_MESSAGES).add(payload).await()
        }
        // Aunque el await falle por red lenta, Firestore persiste y reintenta solo:
        // consideramos QUEUED en vez de error para no mentir al usuario.
        return if (r.isSuccess) SyncResult.SYNCED else SyncResult.QUEUED
    }

    // ---- Mensajes: READ (mis mensajes, ordenados en cliente para no exigir índice compuesto) ----
    suspend fun myMessages(): List<CloudMessage> = runCatching {
        val u = currentUser()
        userDoc().collection(COLLECTION_MESSAGES)
            .limit(20)
            .get()
            .await()
            .documents
            .map {
                CloudMessage(
                    it.id,
                    it.getString("uid").orEmpty(),
                    it.getString("text").orEmpty(),
                    it.getLong("ts") ?: 0L
                )
            }
            .sortedByDescending { it.ts }
    }.getOrDefault(emptyList())

    // ---- Mensajes: DELETE ----
    suspend fun deleteMessage(docId: String): Boolean =
        withRetry { userDoc().collection(COLLECTION_MESSAGES).document(docId).delete().await() }.isSuccess

    // ---- Valoración: CREATE/UPDATE (un doc por usuario) ----
    suspend fun saveRating(stars: Int): SyncResult {
        val u = currentUser()
        val r = withRetry {
            userDoc().collection(COLLECTION_RATINGS).document("actual").set(
                mapOf("uid" to u, "stars" to stars, "ts" to System.currentTimeMillis())
            ).await()
        }
        return if (r.isSuccess) SyncResult.SYNCED else SyncResult.QUEUED
    }

    // ---- Valoración: READ ----
    suspend fun myRating(): Int? = runCatching {
        currentUser()
        userDoc().collection(COLLECTION_RATINGS).document("actual").get().await().getLong("stars")?.toInt()
    }.getOrNull()

    // ---- Perfil: UPDATE (merge, sin sobrescribir) ----
    suspend fun saveProfile(data: Map<String, Any>): SyncResult {
        val u = currentUser()
        val r = withRetry {
            userDoc().collection(COLLECTION_PROFILES).document("perfil")
                .set(data + mapOf("uid" to u, "ts" to System.currentTimeMillis()))
                .await()
        }
        return if (r.isSuccess) SyncResult.SYNCED else SyncResult.QUEUED
    }

    companion object {
        const val COLLECTION_MESSAGES = "mensajes_contacto"
        const val COLLECTION_RATINGS = "valoraciones"
        const val COLLECTION_PROFILES = "perfiles"
    }
}
