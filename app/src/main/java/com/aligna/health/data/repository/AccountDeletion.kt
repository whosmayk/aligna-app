package com.aligna.health.data.repository

/** Etapa en la que puede fallar el borrado de cuenta. */
enum class DeletionStage { REAUTH, CLOUD, ACCOUNT }

sealed interface DeletionResult {
    data object Deleted : DeletionResult
    data class Failed(val stage: DeletionStage, val cause: Throwable) : DeletionResult
}

interface AccountDeletionSteps {
    suspend fun reauthenticate()
    suspend fun deleteCloudData()
    suspend fun deleteAuthAccount()
    suspend fun clearLocalData()
}

/**
 * Orden obligatorio: reautenticar, borrar la nube (las reglas exigen la cuenta viva),
 * borrar la cuenta y solo entonces limpiar el teléfono. Un fallo detiene lo siguiente.
 */
suspend fun runAccountDeletion(steps: AccountDeletionSteps): DeletionResult {
    var stage = DeletionStage.REAUTH
    try {
        steps.reauthenticate()
        stage = DeletionStage.CLOUD
        steps.deleteCloudData()
        stage = DeletionStage.ACCOUNT
        steps.deleteAuthAccount()
    } catch (e: Exception) {
        return DeletionResult.Failed(stage, e)
    }
    // La cuenta ya no existe: un error local no debe presentarse como borrado fallido.
    runCatching { steps.clearLocalData() }
    return DeletionResult.Deleted
}
