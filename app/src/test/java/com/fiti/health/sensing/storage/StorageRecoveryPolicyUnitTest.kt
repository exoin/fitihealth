package com.fiti.health.sensing.storage

import java.io.IOException
import java.security.KeyStoreException
import java.security.ProviderException
import javax.crypto.AEADBadTagException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StorageRecoveryPolicyUnitTest {

    private class FakeStorageEnv {
        val stepLog = mutableListOf<String>()
        val auditEvents = mutableListOf<String>()

        var hasKekAlias: Boolean = false
        var hasWrappedBlob: Boolean = false
        var hasDbFiles: Boolean = false
        var hasWipeMarker: Boolean = false
        var activeSessionOpen: Boolean = false
        var securityTier: KeySecurityTier = KeySecurityTier.TRUSTED_ENVIRONMENT
        var unwrapFailuresRemaining: MutableList<Throwable> = mutableListOf()
        var openFailuresRemaining: MutableList<Throwable> = mutableListOf()
        var lastOpenedDek: ByteArray? = null
        var openAttempts: Int = 0
        var sessionCounter: Int = 0

        val keyBackend = object : KeyEnvelopeBackend {
            override fun hasKekAlias(): Boolean = hasKekAlias
            override fun hasWrappedBlob(): Boolean = hasWrappedBlob
            override fun generateFreshKek(): KeySecurityTier {
                stepLog += "generateFreshKek"
                hasKekAlias = true
                return securityTier
            }

            override fun readSecurityTier(): KeySecurityTier = securityTier

            override fun generateRandomDek(): ByteArray = ByteArray(32) { (it + 1).toByte() }

            override fun wrapAndStoreDek(dek: ByteArray) {
                stepLog += "wrapAndStoreDek"
                hasWrappedBlob = true
            }

            override fun unwrapStoredDek(): ByteArray {
                stepLog += "unwrapStoredDek"
                if (unwrapFailuresRemaining.isNotEmpty()) {
                    throw unwrapFailuresRemaining.removeAt(0)
                }
                return ByteArray(32) { (it + 3).toByte() }
            }

            override fun deleteKekAliasAndVerify() {
                stepLog += "step3:deleteKekAlias"
                hasKekAlias = false
            }

            override fun overwriteAndDeleteWrappedBlob() {
                stepLog += "step4:overwriteAndDeleteBlob"
                hasWrappedBlob = false
            }
        }

        val markerBackend = object : WipeMarkerBackend {
            override fun hasPendingWipeMarker(): Boolean = hasWipeMarker
            override fun writePendingWipeMarker() {
                stepLog += "step1:writeWipeMarker"
                hasWipeMarker = true
            }

            override fun deletePendingWipeMarker() {
                stepLog += "step7:deleteWipeMarker"
                hasWipeMarker = false
            }
        }

        val fileBackend = object : DatabaseFileBackend {
            override fun hasAnyDatabaseFile(): Boolean = hasDbFiles
            override fun deleteAllDatabaseFilesAndVerify() {
                stepLog += "step6:deleteAllDbFiles"
                hasDbFiles = false
            }
        }

        val sessionBackend = object : DatabaseSessionBackend<String> {
            override fun openVerifiedSession(dek: ByteArray): String {
                openAttempts++
                stepLog += "openVerifiedSession"
                lastOpenedDek = dek
                if (openFailuresRemaining.isNotEmpty()) {
                    throw openFailuresRemaining.removeAt(0)
                }
                hasDbFiles = true
                activeSessionOpen = true
                sessionCounter++
                return "session-$sessionCounter"
            }

            override fun closeActiveSessionAndZeroKeys() {
                stepLog += "step5:closeRoomAndZeroKeys"
                activeSessionOpen = false
                SqlCipherRawKeyFormatter.zeroBytes(lastOpenedDek)
            }
        }

        fun createCoordinator(): StorageBootstrapCoordinator<String> =
            StorageBootstrapCoordinator(
                keyBackend = keyBackend,
                markerBackend = markerBackend,
                fileBackend = fileBackend,
                sessionBackend = sessionBackend,
                auditSink = StorageAuditSink { eventName -> auditEvents += eventName },
            )
    }

    @Test
    fun instantWipeExecutesKeyFirstStepsInExactOrder() = runBlocking {
        val env = FakeStorageEnv().apply {
            hasKekAlias = true
            hasWrappedBlob = true
            hasDbFiles = true
            activeSessionOpen = true
            lastOpenedDek = ByteArray(32) { 0x42 }
        }
        val coordinator = env.createCoordinator()

        coordinator.instantWipe()

        assertEquals(
            listOf(
                "step1:writeWipeMarker",
                "step3:deleteKekAlias",
                "step4:overwriteAndDeleteBlob",
                "step5:closeRoomAndZeroKeys",
                "step6:deleteAllDbFiles",
                "step7:deleteWipeMarker",
            ),
            env.stepLog,
        )
        assertFalse(env.hasKekAlias)
        assertFalse(env.hasWrappedBlob)
        assertFalse(env.hasDbFiles)
        assertFalse(env.hasWipeMarker)
        assertFalse(env.activeSessionOpen)
        assertTrue(SqlCipherRawKeyFormatter.isAllZero(env.lastOpenedDek!!))
    }

    @Test
    fun wipePendingMarkerFinishesSteps3To7IdempotentlyWithoutRecreatingKeyOrDb() = runBlocking {
        val env = FakeStorageEnv().apply {
            hasWipeMarker = true
            hasKekAlias = true
            hasWrappedBlob = true
            hasDbFiles = true
        }
        val coordinator = env.createCoordinator()

        val completed = coordinator.finishPendingWipeIfNeeded()

        assertTrue(completed)
        assertEquals(
            listOf(
                "step3:deleteKekAlias",
                "step4:overwriteAndDeleteBlob",
                "step5:closeRoomAndZeroKeys",
                "step6:deleteAllDbFiles",
                "step7:deleteWipeMarker",
            ),
            env.stepLog,
        )
        assertFalse(env.hasKekAlias)
        assertFalse(env.hasWrappedBlob)
        assertFalse(env.hasDbFiles)
        assertFalse(env.hasWipeMarker)
        assertTrue(env.auditEvents.isEmpty())
    }

    @Test
    fun bootstrapWithWipePendingMarkerFinishesSteps3To7BeforeCreatingFreshDb() = runBlocking {
        val env = FakeStorageEnv().apply {
            hasWipeMarker = true
            hasKekAlias = true
            hasWrappedBlob = true
            hasDbFiles = true
        }
        val coordinator = env.createCoordinator()

        val result = coordinator.bootstrap()

        assertTrue(result is StorageBootstrapResult.Ready)
        val markerDeletedIndex = env.stepLog.indexOf("step7:deleteWipeMarker")
        val freshKekIndex = env.stepLog.indexOf("generateFreshKek")
        assertTrue(markerDeletedIndex in 0 until freshKekIndex)
        assertFalse(env.hasWipeMarker)
        assertTrue(env.auditEvents.isEmpty())
    }

    @Test
    fun definitiveFailureAliasMissingTriggersResetAndRecordsEventNameOnly() = runBlocking {
        val env = FakeStorageEnv().apply {
            hasKekAlias = false
            hasWrappedBlob = true
            hasDbFiles = true
        }
        val coordinator = env.createCoordinator()

        val result = coordinator.bootstrap()

        assertTrue(result is StorageBootstrapResult.RecoveredAfterReset)
        val recovered = result as StorageBootstrapResult.RecoveredAfterReset
        assertEquals(StorageResetEvent.STORAGE_RESET_ALIAS_MISSING.name, recovered.eventName)
        assertEquals(listOf(StorageResetEvent.STORAGE_RESET_ALIAS_MISSING.name), env.auditEvents)
        assertTrue(env.hasKekAlias)
        assertTrue(env.hasWrappedBlob)
        assertTrue(env.hasDbFiles)
    }

    @Test
    fun definitiveFailureAeadBadTagOnWellFormedBlobTriggersResetAndRecordsEventNameOnly() =
        runBlocking {
            val env = FakeStorageEnv().apply {
                hasKekAlias = true
                hasWrappedBlob = true
                hasDbFiles = true
                unwrapFailuresRemaining += AEADBadTagException("tag mismatch")
            }
            val coordinator = env.createCoordinator()

            val result = coordinator.bootstrap()

            assertTrue(result is StorageBootstrapResult.RecoveredAfterReset)
            val recovered = result as StorageBootstrapResult.RecoveredAfterReset
            assertEquals(StorageResetEvent.STORAGE_RESET_BLOB_AUTH_FAILED.name, recovered.eventName)
            assertEquals(
                listOf(StorageResetEvent.STORAGE_RESET_BLOB_AUTH_FAILED.name),
                env.auditEvents,
            )
        }

    @Test
    fun definitiveFailureUnreadableDbHeaderAfterValidUnwrapZeroesDekAndResets() = runBlocking {
        val env = FakeStorageEnv().apply {
            hasKekAlias = true
            hasWrappedBlob = true
            hasDbFiles = true
            openFailuresRemaining += DefinitiveDbHeaderCorruptException("SQLITE_NOTADB")
        }
        val coordinator = env.createCoordinator()

        val result = coordinator.bootstrap()

        assertTrue(result is StorageBootstrapResult.RecoveredAfterReset)
        val recovered = result as StorageBootstrapResult.RecoveredAfterReset
        assertEquals(StorageResetEvent.STORAGE_RESET_DB_HEADER_UNREADABLE.name, recovered.eventName)
        assertEquals(
            listOf(StorageResetEvent.STORAGE_RESET_DB_HEADER_UNREADABLE.name),
            env.auditEvents,
        )
    }

    @Test
    fun transientFailuresRetryOnceAndSucceedWithoutDeletingAnything() = runBlocking {
        val env = FakeStorageEnv().apply {
            hasKekAlias = true
            hasWrappedBlob = true
            hasDbFiles = true
            unwrapFailuresRemaining += KeyStoreException("transient HAL timeout")
        }
        val coordinator = env.createCoordinator()

        val result = coordinator.bootstrap()

        assertTrue(result is StorageBootstrapResult.Ready)
        assertTrue(env.auditEvents.isEmpty())
        assertFalse(env.stepLog.contains("step3:deleteKekAlias"))
        assertFalse(env.stepLog.contains("step6:deleteAllDbFiles"))
    }

    @Test
    fun persistentTransientOrMalformedFailuresRetryOnceThenFailClosedWithoutDeleting() =
        runBlocking {
            val nonDefinitiveFailures = listOf(
                KeyStoreException("hal busy"),
                ProviderException("provider busy"),
                IOException("transient read error"),
                MalformedWrappedKeyBlobException("BLOB_INVALID_LENGTH"),
            )

            for (failure in nonDefinitiveFailures) {
                val env = FakeStorageEnv().apply {
                    hasKekAlias = true
                    hasWrappedBlob = true
                    hasDbFiles = true
                    unwrapFailuresRemaining += failure
                    unwrapFailuresRemaining += failure
                }
                val coordinator = env.createCoordinator()

                val result = coordinator.bootstrap()

                assertTrue(
                    "Expected HardwareError for ${failure::class.simpleName}",
                    result is StorageBootstrapResult.HardwareError,
                )
                assertEquals(
                    "Expected exactly 2 unwrap attempts (initial + 1 retry)",
                    2,
                    env.stepLog.count { it == "unwrapStoredDek" },
                )
                assertTrue("KEK alias must NOT be deleted on transient error", env.hasKekAlias)
                assertTrue("Wrapped blob must NOT be deleted on transient error", env.hasWrappedBlob)
                assertTrue("DB files must NOT be deleted on transient error", env.hasDbFiles)
                assertTrue("No reset event should be recorded on fail-closed", env.auditEvents.isEmpty())
            }
        }

    @Test
    fun missingBlobWhileKekAndDbExistRetriesOnceAndFailsClosedWithoutDeleting() = runBlocking {
        val env = FakeStorageEnv().apply {
            hasKekAlias = true
            hasWrappedBlob = false
            hasDbFiles = true
        }
        val coordinator = env.createCoordinator()

        val result = coordinator.bootstrap()

        assertTrue(result is StorageBootstrapResult.HardwareError)
        assertEquals("WRAPPED_BLOB_MISSING", (result as StorageBootstrapResult.HardwareError).errorCode)
        assertTrue(env.hasKekAlias)
        assertTrue(env.hasDbFiles)
        assertTrue(env.auditEvents.isEmpty())
    }
}
