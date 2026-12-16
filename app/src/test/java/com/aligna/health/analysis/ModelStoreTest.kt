package com.aligna.health.analysis

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.security.MessageDigest

class ModelStoreTest {
    @get:Rule val tmp = TemporaryFolder()

    private val bytes = ByteArray(2048) { (it * 7).toByte() }
    private val sha = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    @Test fun sha256_matchesKnownDigest() {
        val f = tmp.newFile().apply { writeBytes(bytes) }
        assertEquals(sha, ModelStore.sha256(f))
    }

    @Test fun invalidWhenMissingOrWrongSize() {
        val store = ModelStore(tmp.newFolder(), { _, _, _ -> })
        assertFalse(store.isValid(PoseQuality.FAST))
        File(store.file(PoseQuality.FAST).path).writeBytes(bytes) // tamaño distinto al esperado
        assertFalse(store.isValid(PoseQuality.FAST))
    }

    @Test fun ensure_retriesWithBackoffAndRejectsCorruptDownload() = runBlocking {
        val waits = mutableListOf<Long>()
        var calls = 0
        val dir = tmp.newFolder()
        val store = ModelStore(dir, { _, dest, _ -> calls++; dest.writeBytes(bytes) },
            attempts = 3, backoffMs = 100, sleep = { waits.add(it) })
        // Los bytes de prueba no coinciden con size/sha del modelo real → siempre se rechazan
        assertNull(store.ensure(PoseQuality.FAST))
        assertEquals(3, calls)
        assertEquals(listOf(100L, 200L), waits)
        assertFalse(File(dir, PoseQuality.FAST.spec.fileName).exists())
        assertFalse(File(dir, PoseQuality.FAST.spec.fileName + ".part").exists())
    }

    @Test fun ensure_retriesAfterNetworkException() = runBlocking {
        var calls = 0
        val store = ModelStore(tmp.newFolder(), { _, _, _ -> calls++; throw IOException("sin red") },
            attempts = 2, backoffMs = 1, sleep = {})
        assertNull(store.ensure(PoseQuality.BALANCED))
        assertEquals(2, calls)
    }

    @Test fun bestCachedAtMost_onEmptyDirIsNull() {
        val store = ModelStore(tmp.newFolder(), { _, _, _ -> })
        assertNull(store.bestCachedAtMost(PoseQuality.MAX))
    }

    @Test fun specs_haveSaneValues() {
        PoseQuality.entries.forEach {
            assertEquals(64, it.spec.sha256.length)
            assertTrue(it.spec.url.contains("/float16/1/"))
            assertTrue(it.spec.url.endsWith(it.spec.fileName))
        }
        assertTrue(PoseQuality.MAX.spec.sizeBytes > PoseQuality.BALANCED.spec.sizeBytes)
    }
}
