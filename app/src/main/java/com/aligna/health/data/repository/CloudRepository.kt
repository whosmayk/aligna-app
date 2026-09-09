package com.aligna.health.data.repository

import com.aligna.health.data.prefs.PrefsRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

data class CloudMessage(val id: String, val user: String, val text: String, val ts: Long)

/**
 * Nube híbrida (solo datos NO sensibles): mensajes de contacto, valoraciones y perfil.
 * CRUD completo contra Firestore con persistencia offline automática.
 * Los datos de salud (sesiones, ejercicios, planes) NUNCA salen de Room.
 */
@Singleton
class CloudRepository @Inject constructor(
    private val prefs: PrefsRepository
) {
    private val db by lazy { FirebaseFirestore.getInstance() }

    suspend fun currentUser(): String = prefs.sessionUser.first() ?: prefs.lastUser.first() ?: "anon"

    // ---- Mensajes: CREATE ----
    suspend fun saveMessage(text: String): Boolean = runCatching {
        val u = currentUser()
        db.collection(COLLECTION_MESSAGES).add(
            mapOf("user" to u, "text" to text, "ts" to System.currentTimeMillis())
        ).await()
        true
    }.getOrDefault(false)

    // ---- Mensajes: READ (mis mensajes, ordenados) ----
    suspend fun myMessages(): List<CloudMessage> = runCatching {
        val u = currentUser()
        db.collection(COLLECTION_MESSAGES)
            .whereEqualTo("user", u)
            .orderBy("ts", Query.Direction.DESCENDING)
            .limit(20)
            .get()
            .await()
            .documents
            .map {
                CloudMessage(
                    it.id,
                    it.getString("user").orEmpty(),
                    it.getString("text").orEmpty(),
                    it.getLong("ts") ?: 0L
                )
            }
    }.getOrDefault(emptyList())

    // ---- Mensajes: DELETE ----
    suspend fun deleteMessage(docId: String): Boolean = runCatching {
        db.collection(COLLECTION_MESSAGES).document(docId).delete().await()
        true
    }.getOrDefault(false)

    // ---- Valoración: CREATE/UPDATE (un doc por usuario) ----
    suspend fun saveRating(stars: Int): Boolean = runCatching {
        val u = currentUser()
        db.collection(COLLECTION_RATINGS).document(u).set(
            mapOf("user" to u, "stars" to stars, "ts" to System.currentTimeMillis())
        ).await()
        true
    }.getOrDefault(false)

    // ---- Valoración: READ ----
    suspend fun myRating(): Int? = runCatching {
        val u = currentUser()
        db.collection(COLLECTION_RATINGS).document(u).get().await().getLong("stars")?.toInt()
    }.getOrNull()

    // ---- Perfil: UPDATE (merge, sin sobrescribir) ----
    suspend fun saveProfile(data: Map<String, Any>): Boolean = runCatching {
        val u = currentUser()
        db.collection(COLLECTION_PROFILES).document(u)
            .set(data + mapOf("user" to u, "ts" to System.currentTimeMillis()))
            .await()
        true
    }.getOrDefault(false)

    companion object {
        const val COLLECTION_MESSAGES = "mensajes_contacto"
        const val COLLECTION_RATINGS = "valoraciones"
        const val COLLECTION_PROFILES = "perfiles"
    }
}
