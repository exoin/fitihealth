package com.fiti.health.sensing.storage

import javax.crypto.AEADBadTagException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Hardware security tier reported by `KeyInfo.getSecurityLevel()` (API 31+).
 * Source: https://developer.android.com/reference/android/security/keystore/KeyInfo#getSecurityLevel()
 */
enum class KeySecurityTier {
    STRONGBOX,
    TRUSTED_ENVIRONMENT,
    SOFTWARE,
    UNKNOWN,
}

/**
 * Key format passed into SQLCipher's `SupportOpenHelperFactory(byte[])`.
 * - [RAW_KEY_67_BYTE]: 67-byte ASCII `x'<64 hex>'` mutable [ByteArray] (bypasses PBKDF2).
 * - [PASSPHRASE_32_BYTE]: 32-byte raw DEK mutable [ByteArray] (uses SQLCipher default PBKDF2).
 */
enum class KeyMode {
    RAW_KEY_67_BYTE,
    PASSPHRASE_32_BYTE,
}

/**
 * Event names recorded (name only, zero payload) when a definitive storage failure triggers
 * a destructive reset, for consumption by the future Audit Log.
 */
enum class StorageResetEvent {
    STORAGE_RESET_ALIAS_MISSING,
    STORAGE_RESET_BLOB_AUTH_FAILED,
    STORAGE_RESET_DB_HEADER_UNREADABLE,
}

/**
 * Sink receiving opaque event names only — never keys, passphrases, blob bytes, stack traces,
 * or row payloads.
 */
fun interface StorageAuditSink {
    fun recordEvent(eventName: String)
}

/** Result of [StorageBootstrapCoordinator.bootstrap]. */
sealed interface StorageBootstrapResult<out T> {
    data class Ready<T>(
        val session: T,
        val securityTier: KeySecurityTier,
    ) : StorageBootstrapResult<T>

    data class RecoveredAfterReset<T>(
        val session: T,
        val securityTier: KeySecurityTier,
        val eventName: String,
    ) : StorageBootstrapResult<T>

    data class HardwareError(
        val errorCode: String,
    ) : StorageBootstrapResult<Nothing>
}

/** Thrown when the wrapped key file fails strict binary format checks (ambiguous/transient). */
class MalformedWrappedKeyBlobException(val errorCode: String) : Exception(errorCode)

/**
 * Thrown ONLY when the database fails to open or verify its header AFTER a successful DEK unwrap
 * due to definitive header corruption / `SQLITE_NOTADB`.
 */
class DefinitiveDbHeaderCorruptException(message: String, cause: Throwable? = null) :
    Exception(message, cause)

/** Thrown when a new database open is attempted while an Instant Wipe is in progress. */
class WipeInProgressException : IllegalStateException("Storage wipe in progress.")

/** Abstraction over the Keystore KEK and wrapped DEK blob for JVM unit testability. */
interface KeyEnvelopeBackend {
    fun hasKekAlias(): Boolean
    fun hasWrappedBlob(): Boolean
    fun generateFreshKek(): KeySecurityTier
    fun readSecurityTier(): KeySecurityTier
    fun generateRandomDek(): ByteArray
    fun wrapAndStoreDek(dek: ByteArray)
    fun unwrapStoredDek(): ByteArray
    fun deleteKekAliasAndVerify()
    fun overwriteAndDeleteWrappedBlob()
}

/** Abstraction over the `"wipe pending"` marker file in `noBackupFilesDir`. */
interface WipeMarkerBackend {
    fun hasPendingWipeMarker(): Boolean
    fun writePendingWipeMarker()
    fun deletePendingWipeMarker()
}

/** Abstraction over SQLite database files (`.db`, `-wal`, `-shm`, `-journal`). */
interface DatabaseFileBackend {
    fun hasAnyDatabaseFile(): Boolean
    fun deleteAllDatabaseFilesAndVerify()
}

/** Abstraction over opening and closing the active database session handle. */
interface DatabaseSessionBackend<T> {
    fun openVerifiedSession(dek: ByteArray): T
    fun closeActiveSessionAndZeroKeys()
}

/**
 * Pure-Kotlin coordinator implementing:
 * - Key-first, crash-safe idempotent Instant Wipe (R1a.1 Section 5.1, steps 1–7)
 * - Safe bootstrap with definitive-only destructive reset (R1a.1 Section 6.2)
 * - Retry-once then fail-closed without deleting on all transient/ambiguous failures
 */
class StorageBootstrapCoordinator<T>(
    private val keyBackend: KeyEnvelopeBackend,
    private val markerBackend: WipeMarkerBackend,
    private val fileBackend: DatabaseFileBackend,
    private val sessionBackend: DatabaseSessionBackend<T>,
    private val auditSink: StorageAuditSink = StorageAuditSink { },
) {
    private val mutex = Mutex()

    @Volatile
    private var wiping: Boolean = false

    fun isWipeInProgress(): Boolean = wiping

    /**
     * Executes the key-first Instant Wipe sequence in strict order:
     * (1) Write & fsync `"wipe pending"` marker in `noBackupFilesDir`.
     * (2) Block new database writers under exclusive [Mutex].
     * (3) Delete Keystore KEK alias and verify absence.
     * (4) Overwrite then delete wrapped key blob.
     * (5) Close Room and zero passphrase ByteArray(s), dropping references.
     * (6) Delete `.db`, `-wal`, `-shm`, `-journal` and verify gone.
     * (7) Delete `"wipe pending"` marker.
     */
    suspend fun instantWipe() {
        // Step (1): write wipe-pending marker first so crash recovery is idempotent.
        markerBackend.writePendingWipeMarker()
        // Step (2): acquire exclusive mutex and block new writers/opens.
        mutex.withLock {
            wiping = true
            try {
                executeWipeSteps3To7Locked()
            } finally {
                wiping = false
            }
        }
    }

    /**
     * Idempotent startup completion: if the `"wipe pending"` marker exists in `noBackupFilesDir`,
     * finishes steps (3) through (7) before any key or database is opened or created.
     * Does NOT automatically recreate a key or database.
     *
     * @return true if a pending wipe was detected and completed; false otherwise.
     */
    suspend fun finishPendingWipeIfNeeded(): Boolean = mutex.withLock {
        finishPendingWipeLocked()
    }

    /**
     * Safe storage bootstrap. Completes any pending wipe first, then opens or initializes storage.
     *
     * Only three definitive failures trigger a destructive reset:
     * 1. KEK alias missing while DB or wrapped blob exists on disk.
     * 2. [AEADBadTagException] on a well-formed wrapped key blob.
     * 3. [DefinitiveDbHeaderCorruptException] after a successful DEK unwrap.
     *
     * Any other failure retries once, then fails closed ([StorageBootstrapResult.HardwareError])
     * without deleting any key or database files.
     */
    suspend fun bootstrap(): StorageBootstrapResult<T> {
        if (wiping) {
            throw WipeInProgressException()
        }
        return mutex.withLock {
            if (wiping) {
                throw WipeInProgressException()
            }
            // Always finish any interrupted wipe before touching keys or DB.
            finishPendingWipeLocked()

            var lastNonDefinitiveErrorCode: String? = null
            for (attempt in 1..MAX_ATTEMPTS) {
                when (val outcome = tryOpenOrInitializeLocked()) {
                    is AttemptOutcome.Success -> {
                        return@withLock StorageBootstrapResult.Ready(
                            session = outcome.session,
                            securityTier = outcome.tier,
                        )
                    }

                    is AttemptOutcome.DefinitiveFailure -> {
                        return@withLock performDestructiveResetAndReinitLocked(outcome.event)
                    }

                    is AttemptOutcome.TransientFailure -> {
                        lastNonDefinitiveErrorCode = outcome.errorCode
                    }
                }
            }
            // Retry exhausted: fail closed WITHOUT deleting KEK alias, wrapped blob, or DB files.
            StorageBootstrapResult.HardwareError(
                errorCode = lastNonDefinitiveErrorCode ?: "STORAGE_TRANSIENT_FAILURE",
            )
        }
    }

    private fun finishPendingWipeLocked(): Boolean {
        if (!markerBackend.hasPendingWipeMarker()) {
            return false
        }
        wiping = true
        try {
            executeWipeSteps3To7Locked()
        } finally {
            wiping = false
        }
        return true
    }

    private fun executeWipeSteps3To7Locked() {
        // Step (3): delete Keystore KEK alias and verify gone.
        keyBackend.deleteKekAliasAndVerify()
        // Step (4): overwrite with zeros + fsync, then delete wrapped key blob.
        keyBackend.overwriteAndDeleteWrappedBlob()
        // Step (5): close Room and zero passphrase ByteArray(s), drop references.
        sessionBackend.closeActiveSessionAndZeroKeys()
        // Step (6): delete .db, -wal, -shm, -journal and verify gone.
        fileBackend.deleteAllDatabaseFilesAndVerify()
        // Step (7): delete wipe-pending marker.
        markerBackend.deletePendingWipeMarker()
    }

    private sealed interface AttemptOutcome<out T> {
        data class Success<T>(val session: T, val tier: KeySecurityTier) : AttemptOutcome<T>
        data class DefinitiveFailure(val event: StorageResetEvent) : AttemptOutcome<Nothing>
        data class TransientFailure(val errorCode: String) : AttemptOutcome<Nothing>
    }

    private fun tryOpenOrInitializeLocked(): AttemptOutcome<T> {
        val dbExists: Boolean
        val blobExists: Boolean
        val kekExists: Boolean
        try {
            dbExists = fileBackend.hasAnyDatabaseFile()
            blobExists = keyBackend.hasWrappedBlob()
            kekExists = keyBackend.hasKekAlias()
        } catch (_: Throwable) {
            return AttemptOutcome.TransientFailure("STORAGE_STATE_CHECK_FAILED")
        }

        // Fresh state: neither database nor wrapped key blob exists on disk.
        if (!dbExists && !blobExists) {
            return initializeFreshLocked()
        }

        // Definitive failure 1: KEK alias missing while DB or wrapped blob exists on disk.
        if (!kekExists) {
            return AttemptOutcome.DefinitiveFailure(StorageResetEvent.STORAGE_RESET_ALIAS_MISSING)
        }

        // Ambiguous state: DB exists and KEK alias exists, but wrapped blob file is missing.
        // Not one of the three definitive failures -> retry once, then fail closed without deleting.
        if (!blobExists) {
            return AttemptOutcome.TransientFailure("WRAPPED_BLOB_MISSING")
        }

        val dek: ByteArray = try {
            keyBackend.unwrapStoredDek()
        } catch (_: AEADBadTagException) {
            // Definitive failure 2: AEADBadTagException on a blob already validated as well-formed.
            return AttemptOutcome.DefinitiveFailure(StorageResetEvent.STORAGE_RESET_BLOB_AUTH_FAILED)
        } catch (e: MalformedWrappedKeyBlobException) {
            // Malformed/truncated read is ambiguous/transient -> do NOT delete.
            return AttemptOutcome.TransientFailure(e.errorCode)
        } catch (_: Throwable) {
            return AttemptOutcome.TransientFailure("KEY_UNWRAP_TRANSIENT_ERROR")
        }

        val tier: KeySecurityTier = try {
            keyBackend.readSecurityTier()
        } catch (_: Throwable) {
            KeySecurityTier.UNKNOWN
        }

        return try {
            val session = sessionBackend.openVerifiedSession(dek)
            AttemptOutcome.Success(session = session, tier = tier)
        } catch (_: DefinitiveDbHeaderCorruptException) {
            // Definitive failure 3: unreadable/corrupt DB header after successful DEK unwrap.
            SqlCipherRawKeyFormatter.zeroBytes(dek)
            AttemptOutcome.DefinitiveFailure(StorageResetEvent.STORAGE_RESET_DB_HEADER_UNREADABLE)
        } catch (_: Throwable) {
            SqlCipherRawKeyFormatter.zeroBytes(dek)
            AttemptOutcome.TransientFailure("DB_OPEN_TRANSIENT_ERROR")
        }
    }

    private fun initializeFreshLocked(): AttemptOutcome<T> {
        var dek: ByteArray? = null
        return try {
            val tier = if (keyBackend.hasKekAlias()) {
                keyBackend.readSecurityTier()
            } else {
                keyBackend.generateFreshKek()
            }
            val generatedDek = keyBackend.generateRandomDek()
            dek = generatedDek
            keyBackend.wrapAndStoreDek(generatedDek)
            val session = sessionBackend.openVerifiedSession(generatedDek)
            AttemptOutcome.Success(session = session, tier = tier)
        } catch (_: Throwable) {
            SqlCipherRawKeyFormatter.zeroBytes(dek)
            AttemptOutcome.TransientFailure("FRESH_INIT_FAILED")
        }
    }

    private fun performDestructiveResetAndReinitLocked(
        event: StorageResetEvent,
    ): StorageBootstrapResult<T> {
        try {
            markerBackend.writePendingWipeMarker()
            wiping = true
            try {
                executeWipeSteps3To7Locked()
            } finally {
                wiping = false
            }
        } catch (_: Throwable) {
            return StorageBootstrapResult.HardwareError("RESET_WIPE_FAILED")
        }

        auditSink.recordEvent(event.name)

        return when (val init = initializeFreshLocked()) {
            is AttemptOutcome.Success -> StorageBootstrapResult.RecoveredAfterReset(
                session = init.session,
                securityTier = init.tier,
                eventName = event.name,
            )

            is AttemptOutcome.DefinitiveFailure -> StorageBootstrapResult.HardwareError(
                errorCode = "RESET_REINIT_DEFINITIVE_FAILURE",
            )

            is AttemptOutcome.TransientFailure -> StorageBootstrapResult.HardwareError(
                errorCode = init.errorCode,
            )
        }
    }

    companion object {
        const val MAX_ATTEMPTS: Int = 2
    }
}
