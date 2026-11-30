package com.fiti.health.sensing.storage

import android.content.Context
import android.database.sqlite.SQLiteException
import android.os.Bundle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.io.FileOutputStream
import java.security.KeyStore
import java.security.KeyStoreException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import net.zetetic.database.sqlcipher.SQLiteDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * M2 instrumented tests proving SQLCipher + Room encryption, Keystore security level reporting,
 * 67-byte raw-key SupportOpenHelperFactory support + WAL concurrency, key-first idempotent
 * Instant Wipe, definitive-only recovery, and transient fail-closed preservation.
 *
 * Per AGENTS.md Rule 7, these tests are compiled in the sandbox and executed on physical hardware
 * by the verification agent with raw output archived under docs/evidence/.
 */
@RunWith(AndroidJUnit4::class)
class EncryptedStorageInstrumentedTest {

    private lateinit var appContext: Context
    private val createdManagers = mutableListOf<DatabaseSessionManager>()
    private val tempDirsToClean = mutableListOf<File>()

    @Before
    fun setUp() {
        appContext = InstrumentationRegistry.getInstrumentation().targetContext
    }

    @After
    fun tearDown() {
        runBlocking {
            for (manager in createdManagers) {
                runCatching { manager.instantWipe() }
            }
        }
        createdManagers.clear()
        for (dir in tempDirsToClean) {
            dir.deleteRecursively()
        }
        tempDirsToClean.clear()
    }

    private fun newIsolatedManager(
        suffix: String,
        keyMode: KeyMode = KeyMode.RAW_KEY_67_BYTE,
        auditSink: StorageAuditSink = StorageAuditSink { },
        keyBackendWrapper: ((KeystoreEnvelopeKeyManager) -> KeyEnvelopeBackend)? = null,
    ): DatabaseSessionManager {
        val keyManager = KeystoreEnvelopeKeyManager(
            context = appContext,
            kekAlias = "com.fiti.health.sensing.test_kek_$suffix",
            wrappedKeyFileName = "fiti_test_key_$suffix.bin",
            wipeMarkerFileName = "fiti_test_wipe_$suffix.pending",
        )
        val fileBackend = AndroidDatabaseFileBackend(
            context = appContext,
            databaseName = "fiti_test_$suffix.db",
        )
        val manager = DatabaseSessionManager(
            context = appContext,
            databaseName = "fiti_test_$suffix.db",
            keyMode = keyMode,
            keyManager = keyManager,
            fileBackend = fileBackend,
            keyBackendOverride = keyBackendWrapper?.invoke(keyManager) ?: keyManager,
            markerBackendOverride = keyManager,
            auditSink = auditSink,
        )
        createdManagers += manager
        return manager
    }

    @Test
    fun databaseFileOnDiskIsCiphertextNotPlaintext() = runBlocking {
        val manager = newIsolatedManager("ciphertext")
        val sentinel = "FITI_SENTINEL_2026_DAY01_UNIQUE_PLAINTEXT"

        val result = manager.open()
        assertTrue(result is StorageBootstrapResult.Ready)
        val session = (result as StorageBootstrapResult.Ready).session

        session.database.dailyFeatureDao().upsert(
            DailyFeatureEntity(
                epochDay = 20_000L,
                updatedAtEpochMs = 1_700_000_000_000L,
                dataCompleteness = 0.95,
                emaScore = 4,
                noteTag = sentinel,
            )
        )
        session.database.openHelper.writableDatabase
            .query("PRAGMA wal_checkpoint(TRUNCATE);")
            .use { it.moveToFirst() }
        manager.closeSessionAndZeroKeys()

        val sentinelBytes = sentinel.toByteArray(Charsets.UTF_8)
        assertTrue(manager.fileBackend.mainDatabaseFile.exists())
        for (file in manager.fileBackend.allTrackedFiles()) {
            if (file.exists()) {
                val bytes = file.readBytes()
                assertFalse(
                    "Sentinel plaintext found in ${file.name}",
                    containsSubarray(bytes, sentinelBytes),
                )
            }
        }
    }

    @Test
    fun keyInfoReportsSecurityLevelAndLogsTier() = runBlocking {
        val manager = newIsolatedManager("security_level")
        val result = manager.open()
        assertTrue(result is StorageBootstrapResult.Ready)
        val ready = result as StorageBootstrapResult.Ready

        assertNotEquals(KeySecurityTier.UNKNOWN, ready.securityTier)
        assertEquals(ready.securityTier, manager.keyManager.readSecurityTier())

        // Report tier through instrumentation status so verification-agent logs capture hardware tier.
        val status = Bundle().apply {
            putString("fiti_keystore_security_tier", ready.securityTier.name)
        }
        InstrumentationRegistry.getInstrumentation().sendStatus(0, status)
    }

    @Test
    fun supportOpenHelperFactoryAccepts67ByteRawKeyAndWalReopen() = runBlocking {
        val manager = newIsolatedManager("raw_key_wal", keyMode = KeyMode.RAW_KEY_67_BYTE)
        val result = manager.open()
        assertTrue(result is StorageBootstrapResult.Ready)
        val session = (result as StorageBootstrapResult.Ready).session
        assertEquals(
            SqlCipherRawKeyFormatter.RAW_KEY_LITERAL_LENGTH_BYTES,
            session.retainedFactoryKeyBytes.size,
        )

        val dao = session.database.dailyFeatureDao()
        for (day in 20_001L..20_014L) {
            dao.upsert(
                DailyFeatureEntity(
                    epochDay = day,
                    updatedAtEpochMs = day * 86_400_000L,
                    dataCompleteness = 1.0,
                    emaScore = 3,
                )
            )
        }

        // Concurrent reads + writes exercise SQLiteConnectionPool WAL secondary connections.
        val reads = (1..6).map { idx ->
            async {
                if (idx % 2 == 0) {
                    dao.upsert(
                        DailyFeatureEntity(
                            epochDay = 20_014L + idx,
                            updatedAtEpochMs = 1_700_000_000_000L + idx,
                        )
                    )
                }
                dao.getAll().size
            }
        }.awaitAll()
        assertTrue(reads.all { it >= 14 })

        // Verify 14-day retention pruning works on encrypted DB.
        val cutoff = RetentionPolicy.retentionCutoffEpochDay(todayEpochDay = 20_020L)
        dao.deleteOlderThan(cutoff)
        val remaining = dao.getAll()
        assertTrue(remaining.all { it.epochDay >= cutoff })

        // Reopen with the same wrapped key after clean close.
        manager.closeSessionAndZeroKeys()
        val reopened = manager.open()
        assertTrue(reopened is StorageBootstrapResult.Ready)
        val reopenedCount = (reopened as StorageBootstrapResult.Ready)
            .session.database.dailyFeatureDao().count()
        assertEquals(remaining.size, reopenedCount)
    }

    @Test
    fun instantWipeDeletesKeyAndAllDatabaseFiles() = runBlocking {
        val manager = newIsolatedManager("instant_wipe")
        val result = manager.open()
        assertTrue(result is StorageBootstrapResult.Ready)
        val session = (result as StorageBootstrapResult.Ready).session
        val retainedKeyRef = session.retainedFactoryKeyBytes
        val dekRef = session.dekReferenceForAudit
        val dbRef = session.database

        for (day in 1L..14L) {
            dbRef.dailyFeatureDao().upsert(
                DailyFeatureEntity(epochDay = day, updatedAtEpochMs = day * 1000L)
            )
        }
        assertEquals(14, dbRef.dailyFeatureDao().count())

        manager.instantWipe()

        assertFalse("Room DB must be closed after wipe", dbRef.isOpen)
        assertTrue("Retained factory key array must be zeroed", SqlCipherRawKeyFormatter.isAllZero(retainedKeyRef))
        assertTrue("DEK array must be zeroed", SqlCipherRawKeyFormatter.isAllZero(dekRef))
        assertFalse("Keystore KEK alias must be deleted", manager.keyManager.hasKekAlias())
        assertFalse("Wrapped key blob must be deleted", manager.keyManager.wrappedKeyFile.exists())
        assertFalse("Wipe pending marker must be deleted", manager.keyManager.wipePendingMarkerFile.exists())
        for (file in manager.fileBackend.allTrackedFiles()) {
            assertFalse("Database file ${file.name} must be deleted", file.exists())
        }
    }

    @Test
    fun copiedPreWipeDatabaseCannotBeOpenedAfterInstantWipe() = runBlocking {
        val manager = newIsolatedManager("prewipe_copy")
        val result = manager.open()
        assertTrue(result is StorageBootstrapResult.Ready)
        val session = (result as StorageBootstrapResult.Ready).session

        for (day in 1L..14L) {
            session.database.dailyFeatureDao().upsert(
                DailyFeatureEntity(epochDay = day, updatedAtEpochMs = day * 1000L)
            )
        }
        session.database.openHelper.writableDatabase
            .query("PRAGMA wal_checkpoint(TRUNCATE);")
            .use { it.moveToFirst() }
        manager.closeSessionAndZeroKeys()

        // Snapshot encrypted DB + wrapped key blob prior to Instant Wipe.
        val backupDir = File(appContext.cacheDir, "prewipe_snapshot_${System.nanoTime()}").apply {
            mkdirs()
        }
        tempDirsToClean += backupDir
        val dbCopy = File(backupDir, "copied.db")
        val blobCopy = File(backupDir, "copied_key.bin")
        manager.fileBackend.mainDatabaseFile.copyTo(dbCopy, overwrite = true)
        manager.keyManager.wrappedKeyFile.copyTo(blobCopy, overwrite = true)

        manager.instantWipe()

        // Restore pre-wipe copies back into app storage.
        dbCopy.copyTo(manager.fileBackend.mainDatabaseFile, overwrite = true)
        blobCopy.copyTo(manager.keyManager.wrappedKeyFile, overwrite = true)

        // 1. Unwrapping the copied blob must fail because the KEK alias is gone.
        assertFalse(manager.keyManager.hasKekAlias())
        try {
            manager.keyManager.unwrapStoredDek()
            fail("Expected unwrapStoredDek to fail after KEK alias deletion.")
        } catch (_: Exception) {
            // Expected.
        }

        // 2. Opening the copied DB directly with a fresh random key must fail with SQLiteException.
        DatabaseSessionManager.ensureSqlCipherLoaded()
        val freshDek = manager.keyManager.generateRandomDek()
        val freshRawKey = SqlCipherRawKeyFormatter.formatRawKeyBytes(freshDek)
        try {
            var opened: SQLiteDatabase? = null
            try {
                opened = SQLiteDatabase.openDatabase(
                    manager.fileBackend.mainDatabaseFile.absolutePath,
                    freshRawKey,
                    null,
                    SQLiteDatabase.OPEN_READWRITE,
                    null,
                    null,
                )
                opened.rawQuery("SELECT COUNT(*) FROM sqlite_schema;", null).use { it.moveToFirst() }
                fail("Expected opening copied pre-wipe DB with a fresh key to throw SQLiteException.")
            } catch (_: SQLiteException) {
                // Expected: SQLITE_NOTADB / decrypt failure.
            } finally {
                runCatching { opened?.close() }
            }
        } finally {
            SqlCipherRawKeyFormatter.zeroBytes(freshDek, freshRawKey)
        }
    }

    @Test
    fun wipePendingMarkerCompletesIdempotentlyOnRestart() = runBlocking {
        val manager = newIsolatedManager("marker_restart")
        val initial = manager.open()
        assertTrue(initial is StorageBootstrapResult.Ready)
        (initial as StorageBootstrapResult.Ready).session.database.dailyFeatureDao().upsert(
            DailyFeatureEntity(epochDay = 100L, updatedAtEpochMs = 1000L)
        )
        manager.closeSessionAndZeroKeys()

        // Simulate crash immediately after step (1): marker exists alongside stale key & DB.
        manager.keyManager.writePendingWipeMarker()
        assertTrue(manager.keyManager.hasPendingWipeMarker())
        assertTrue(manager.keyManager.hasKekAlias())
        assertTrue(manager.fileBackend.hasAnyDatabaseFile())

        // On restart, finishing pending wipe completes steps 3-7 without recreating key/DB.
        val finished = manager.finishPendingWipeIfNeeded()
        assertTrue(finished)
        assertFalse(manager.keyManager.hasPendingWipeMarker())
        assertFalse(manager.keyManager.hasKekAlias())
        assertFalse(manager.keyManager.hasWrappedBlob())
        assertFalse(manager.fileBackend.hasAnyDatabaseFile())

        // Calling open() afterward creates a clean empty database.
        val reopened = manager.open()
        assertTrue(reopened is StorageBootstrapResult.Ready)
        assertEquals(
            0,
            (reopened as StorageBootstrapResult.Ready).session.database.dailyFeatureDao().count(),
        )
    }

    @Test
    fun recoveryOnThreeDefinitiveFailuresOnly() = runBlocking {
        // Case 1: Alias missing while DB & blob exist on disk.
        run {
            val events = mutableListOf<String>()
            val manager = newIsolatedManager("def_alias", auditSink = StorageAuditSink { events += it })
            val init = manager.open() as StorageBootstrapResult.Ready
            init.session.database.dailyFeatureDao().upsert(
                DailyFeatureEntity(epochDay = 1L, updatedAtEpochMs = 10L)
            )
            manager.closeSessionAndZeroKeys()

            // Delete KEK alias directly to simulate OEM Keystore reset / backup restore.
            val ks = KeyStore.getInstance(KeystoreEnvelopeKeyManager.ANDROID_KEYSTORE_PROVIDER)
            ks.load(null)
            ks.deleteEntry("com.fiti.health.sensing.test_kek_def_alias")

            val recovered = manager.open()
            assertTrue(recovered is StorageBootstrapResult.RecoveredAfterReset)
            val reset = recovered as StorageBootstrapResult.RecoveredAfterReset
            assertEquals(StorageResetEvent.STORAGE_RESET_ALIAS_MISSING.name, reset.eventName)
            assertEquals(listOf(StorageResetEvent.STORAGE_RESET_ALIAS_MISSING.name), events)
            assertEquals(0, reset.session.database.dailyFeatureDao().count())
            reset.session.database.dailyFeatureDao().upsert(
                DailyFeatureEntity(epochDay = 2L, updatedAtEpochMs = 20L)
            )
            assertEquals(1, reset.session.database.dailyFeatureDao().count())
        }

        // Case 2: AEADBadTagException on a well-formed 62-byte wrapped key blob.
        run {
            val events = mutableListOf<String>()
            val manager = newIsolatedManager("def_badtag", auditSink = StorageAuditSink { events += it })
            val init = manager.open() as StorageBootstrapResult.Ready
            init.session.database.dailyFeatureDao().upsert(
                DailyFeatureEntity(epochDay = 1L, updatedAtEpochMs = 10L)
            )
            manager.closeSessionAndZeroKeys()

            // Flip a byte inside the ciphertext+tag region while keeping header valid (62 bytes).
            val raw = manager.keyManager.wrappedKeyFile.readBytes()
            assertEquals(WrappedKeyBlobCodec.TOTAL_BLOB_BYTES, raw.size)
            raw[raw.lastIndex] = (raw[raw.lastIndex].toInt() xor 0xFF).toByte()
            FileOutputStream(manager.keyManager.wrappedKeyFile, false).use { it.write(raw) }

            val recovered = manager.open()
            assertTrue(recovered is StorageBootstrapResult.RecoveredAfterReset)
            val reset = recovered as StorageBootstrapResult.RecoveredAfterReset
            assertEquals(StorageResetEvent.STORAGE_RESET_BLOB_AUTH_FAILED.name, reset.eventName)
            assertEquals(listOf(StorageResetEvent.STORAGE_RESET_BLOB_AUTH_FAILED.name), events)
            assertEquals(0, reset.session.database.dailyFeatureDao().count())
        }

        // Case 3: Corrupted database header AFTER valid DEK unwrap.
        run {
            val events = mutableListOf<String>()
            val manager = newIsolatedManager("def_corruptdb", auditSink = StorageAuditSink { events += it })
            val init = manager.open() as StorageBootstrapResult.Ready
            init.session.database.dailyFeatureDao().upsert(
                DailyFeatureEntity(epochDay = 1L, updatedAtEpochMs = 10L)
            )
            init.session.database.openHelper.writableDatabase
                .query("PRAGMA wal_checkpoint(TRUNCATE);")
                .use { it.moveToFirst() }
            manager.closeSessionAndZeroKeys()

            // Corrupt first 100 bytes of the database file while leaving valid KEK & wrapped blob intact.
            val dbBytes = manager.fileBackend.mainDatabaseFile.readBytes()
            assertTrue(dbBytes.size >= 100)
            for (i in 0 until 100) {
                dbBytes[i] = (dbBytes[i].toInt() xor 0xAA).toByte()
            }
            FileOutputStream(manager.fileBackend.mainDatabaseFile, false).use { it.write(dbBytes) }

            val recovered = manager.open()
            assertTrue(recovered is StorageBootstrapResult.RecoveredAfterReset)
            val reset = recovered as StorageBootstrapResult.RecoveredAfterReset
            assertEquals(StorageResetEvent.STORAGE_RESET_DB_HEADER_UNREADABLE.name, reset.eventName)
            assertEquals(listOf(StorageResetEvent.STORAGE_RESET_DB_HEADER_UNREADABLE.name), events)
            assertEquals(0, reset.session.database.dailyFeatureDao().count())
        }
    }

    @Test
    fun transientFailureRetriesOnceAndFailsClosedWithoutDeleting() = runBlocking {
        val events = mutableListOf<String>()
        var injectTransient = false
        var unwrapCalls = 0

        val manager = newIsolatedManager(
            suffix = "transient_failclosed",
            auditSink = StorageAuditSink { events += it },
            keyBackendWrapper = { delegate ->
                object : KeyEnvelopeBackend by delegate {
                    override fun unwrapStoredDek(): ByteArray {
                        if (injectTransient) {
                            unwrapCalls++
                            throw KeyStoreException("Simulated transient KeyMint timeout")
                        }
                        return delegate.unwrapStoredDek()
                    }
                }
            },
        )

        // Create valid encrypted DB and close cleanly.
        val initial = manager.open() as StorageBootstrapResult.Ready
        initial.session.database.dailyFeatureDao().upsert(
            DailyFeatureEntity(epochDay = 55L, updatedAtEpochMs = 55_000L)
        )
        manager.closeSessionAndZeroKeys()

        // Inject persistent transient failure across both attempts (initial + 1 retry).
        injectTransient = true
        val failed = manager.open()
        assertTrue(failed is StorageBootstrapResult.HardwareError)
        assertEquals(2, unwrapCalls)
        assertTrue("KEK alias must remain intact", manager.keyManager.hasKekAlias())
        assertTrue("Wrapped blob must remain intact", manager.keyManager.wrappedKeyFile.exists())
        assertTrue("DB file must remain intact", manager.fileBackend.mainDatabaseFile.exists())
        assertTrue("No destructive reset event may be logged", events.isEmpty())

        // Once the transient condition clears, original data is still readable!
        injectTransient = false
        val recovered = manager.open()
        assertTrue(recovered is StorageBootstrapResult.Ready)
        val rows = (recovered as StorageBootstrapResult.Ready).session.database.dailyFeatureDao().getAll()
        assertEquals(1, rows.size)
        assertEquals(55L, rows.first().epochDay)
    }

    private fun containsSubarray(haystack: ByteArray, needle: ByteArray): Boolean {
        if (needle.isEmpty() || haystack.size < needle.size) return false
        outer@ for (i in 0..(haystack.size - needle.size)) {
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) continue@outer
            }
            return true
        }
        return false
    }
}
