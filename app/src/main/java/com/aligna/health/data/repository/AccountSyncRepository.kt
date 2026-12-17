package com.aligna.health.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.aligna.health.data.local.dao.PlanDao
import com.aligna.health.data.local.dao.SesionDao
import com.aligna.health.data.local.entity.PlanEntity
import com.aligna.health.data.local.entity.SesionEntity
import com.aligna.health.data.prefs.PrefsRepository
import com.google.firebase.firestore.FirebaseFirestore
import dagger.hilt.android.qualifiers.ApplicationContext
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/** Sincronización local-first de los datos propios de una cuenta autenticada. */
@Singleton
class AccountSyncRepository @Inject constructor(
    private val sessions: SesionDao,
    private val plans: PlanDao,
    private val prefs: PrefsRepository,
    @ApplicationContext private val context: Context
) {
    private val db get() = FirebaseFirestore.getInstance()

    /** Cuenta que se está borrando: no se le vuelve a subir nada. */
    @Volatile
    var pausedUid: String? = null

    enum class SyncStatus { CHECKING, SYNCED, SYNCING, OFFLINE, OFFLINE_PENDING, ERROR }

    /** Observe SDK-persisted writes for every account-owned cloud collection. */
    fun observeStatus(uid: String): Flow<SyncStatus> = callbackFlow {
        val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val collections = listOf(SESSIONS, PLANS, SETTINGS, "perfiles", "mensajes_contacto", "valoraciones")
        val initialized = mutableSetOf<String>()
        val pending = mutableSetOf<String>()
        val cached = mutableSetOf<String>()
        val errors = mutableSetOf<String>()
        val lock = Any()
        val registrations = mutableListOf<ListenerRegistration>()
        var online = hasValidatedNetwork(connectivity)

        fun publish() {
            val value = when {
                !online && pending.isNotEmpty() -> SyncStatus.OFFLINE_PENDING
                !online -> SyncStatus.OFFLINE
                errors.isNotEmpty() -> SyncStatus.ERROR
                pending.isNotEmpty() -> SyncStatus.SYNCING
                initialized.size < collections.size || cached.isNotEmpty() -> SyncStatus.CHECKING
                else -> SyncStatus.SYNCED
            }
            trySend(value)
        }

        val networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                synchronized(lock) {
                    online = hasValidatedNetwork(connectivity)
                    publish()
                }
            }

            override fun onLost(network: Network) {
                synchronized(lock) {
                    online = hasValidatedNetwork(connectivity)
                    publish()
                }
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                synchronized(lock) {
                    online = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                        networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                    publish()
                }
            }
        }
        connectivity.registerDefaultNetworkCallback(networkCallback)
        collections.forEach { name ->
            val registration = userDoc(uid).collection(name)
                .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                    synchronized(lock) {
                        initialized += name
                        if (error != null) {
                            errors += name
                        } else if (snapshot != null) {
                            errors -= name
                            if (snapshot.metadata.hasPendingWrites()) pending += name else pending -= name
                            if (snapshot.metadata.isFromCache) cached += name else cached -= name
                        }
                        publish()
                    }
                }
            registrations += registration
        }
        awaitClose {
            registrations.forEach { it.remove() }
            connectivity.unregisterNetworkCallback(networkCallback)
        }
    }

    private fun hasValidatedNetwork(connectivity: ConnectivityManager): Boolean {
        val network = connectivity.activeNetwork ?: return false
        val caps = connectivity.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    suspend fun sync(uid: String) {
        if (uid == pausedUid) return
        syncSessions(uid)
        syncPlan(uid)
        syncSettings(uid)
    }

    fun enqueueSession(uid: String, row: SesionEntity) {
        if (uid == pausedUid) return
        userDoc(uid).collection(SESSIONS).document(row.id).set(row.toCloud())
    }

    fun enqueuePlan(uid: String, row: PlanEntity) {
        if (uid == pausedUid) return
        userDoc(uid).collection(PLANS).document(ACTIVE_PLAN).set(row.toCloud())
    }

    suspend fun enqueueSettings(uid: String) {
        if (uid == pausedUid) return
        val local = prefs.accountSettings()
        userDoc(uid).collection(SETTINGS).document(CURRENT_SETTINGS).set(local.toCloud())
    }

    private fun userDoc(uid: String) = db.collection(USERS).document(uid)

    private suspend fun syncSessions(uid: String) {
        val collection = userDoc(uid).collection(SESSIONS)
        val local = sessions.porOwner(uid)
        local.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { row -> batch.set(collection.document(row.id), row.toCloud()) }
            batch.commit().await()
        }
        val remote = collection.get().await().documents.mapNotNull { doc ->
            val exercise = doc.getString("exerciseId") ?: return@mapNotNull null
            SesionEntity(
                id = doc.id,
                ejercicioId = exercise,
                fechaEpochMs = doc.getLong("date") ?: 0L,
                repsCorrectas = (doc.getLong("correctReps") ?: 0L).toInt(),
                repsTotales = (doc.getLong("totalReps") ?: 0L).toInt(),
                dolorOuEsfuerzo = doc.getLong("painOrEffort")?.toInt(),
                ownerUid = uid
            )
        }
        if (remote.isNotEmpty()) sessions.insertar(remote)
    }

    private suspend fun syncPlan(uid: String) {
        val local = plans.actual(uid)
        val cloudRef = userDoc(uid).collection(PLANS).document(ACTIVE_PLAN)
        val snapshot = cloudRef.get().await()
        val remoteUpdated = snapshot.getLong("updatedAt") ?: 0L
        if (snapshot.exists() && (local == null || remoteUpdated > local.updatedAt)) {
            plans.insertar(
                PlanEntity(
                    id = ACTIVE_PLAN,
                    nombre = snapshot.getString("name").orEmpty(),
                    ejercicioIdsCsv = snapshot.getString("exerciseIds").orEmpty(),
                    diasCsv = snapshot.getString("days").orEmpty(),
                    ownerUid = uid,
                    updatedAt = remoteUpdated
                )
            )
        } else if (local != null) {
            cloudRef.set(local.toCloud()).await()
        }
    }

    private suspend fun syncSettings(uid: String) {
        val local = prefs.accountSettings()
        val cloudRef = userDoc(uid).collection(SETTINGS).document(CURRENT_SETTINGS)
        val snapshot = cloudRef.get().await()
        val remoteUpdated = snapshot.getLong("updatedAt") ?: 0L
        if (snapshot.exists() && remoteUpdated > local.updatedAt) {
            prefs.applyAccountSettings(
                PrefsRepository.AccountSettings(
                    mode = snapshot.getString("mode"),
                    restSecs = (snapshot.getLong("restSecs") ?: 60L).toInt(),
                    language = snapshot.getString("language") ?: "es",
                    theme = snapshot.getString("theme") ?: "system",
                    updatedAt = remoteUpdated
                )
            )
        } else {
            cloudRef.set(local.toCloud()).await()
        }
    }

    private fun SesionEntity.toCloud() = mapOf(
        "exerciseId" to ejercicioId,
        "date" to fechaEpochMs,
        "correctReps" to repsCorrectas,
        "totalReps" to repsTotales,
        "painOrEffort" to dolorOuEsfuerzo
    )

    private fun PlanEntity.toCloud() = mapOf(
        "name" to nombre,
        "exerciseIds" to ejercicioIdsCsv,
        "days" to diasCsv,
        "updatedAt" to updatedAt
    )

    private fun PrefsRepository.AccountSettings.toCloud() = mapOf(
        "mode" to mode,
        "restSecs" to restSecs,
        "language" to language,
        "theme" to theme,
        "updatedAt" to updatedAt
    )

    companion object {
        const val USERS = "usuarios"
        const val SESSIONS = "sesiones"
        const val PLANS = "planes"
        const val SETTINGS = "preferencias"
        const val ACTIVE_PLAN = "activo"
        const val CURRENT_SETTINGS = "actuales"
    }
}
