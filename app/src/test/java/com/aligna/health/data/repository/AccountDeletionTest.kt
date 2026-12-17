package com.aligna.health.data.repository

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class AccountDeletionTest {
    private class Fake(private val failAt: String? = null) : AccountDeletionSteps {
        val calls = mutableListOf<String>()
        private fun step(name: String) {
            calls += name
            if (name == failAt) error(name)
        }
        override suspend fun reauthenticate() = step("reauth")
        override suspend fun deleteCloudData() = step("cloud")
        override suspend fun deleteAuthAccount() = step("account")
        override suspend fun clearLocalData() = step("local")
    }

    private fun run(fake: Fake) = runBlocking { runAccountDeletion(fake) }

    private fun assertFailsAt(failAt: String, stage: DeletionStage, expected: List<String>) {
        val fake = Fake(failAt)
        assertEquals(stage, (run(fake) as DeletionResult.Failed).stage)
        assertEquals(expected, fake.calls)
    }

    @Test
    fun successRunsEveryStepInOrder() {
        val fake = Fake()
        assertEquals(DeletionResult.Deleted, run(fake))
        assertEquals(listOf("reauth", "cloud", "account", "local"), fake.calls)
    }

    @Test
    fun wrongPasswordDeletesNothing() =
        assertFailsAt("reauth", DeletionStage.REAUTH, listOf("reauth"))

    @Test
    fun cloudFailureKeepsAccountAndLocalData() =
        assertFailsAt("cloud", DeletionStage.CLOUD, listOf("reauth", "cloud"))

    @Test
    fun accountFailureKeepsLocalData() =
        assertFailsAt("account", DeletionStage.ACCOUNT, listOf("reauth", "cloud", "account"))

    @Test
    fun localCleanupFailureStillReportsDeleted() =
        assertEquals(DeletionResult.Deleted, run(Fake("local")))
}
