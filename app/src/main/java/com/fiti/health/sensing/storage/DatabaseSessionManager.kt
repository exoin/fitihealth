package com.fiti.health.sensing.storage

import android.content.Context
import android.database.sqlite.SQLiteDatabaseCorruptException
import android.database.sqlite.SQLiteException
import androidx.room.Room
import androidx.room.RoomDatabase
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.zetetic.database.Logger
import net.zetetic.database.NoopTarget
import net.zetetic.database.sqlcipher.SQLiteDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

/**
 * Active encrypted database session handle returned by [StorageBootstrap.open].
 */
class DatabaseSession(
    val database: FiTiDatabase,
    internal val retainedFactoryKeyBytes: ByteArray,
    internal val dekReferenceForAudit: ByteArray,
)

/**
 * Concrete Android filesystem backend for SQLite database files (`.db`, `-wal`, `-shm`, `-journal`).
 *
 * Official API sources:
 * - Context.getDatabasePath(): https://developer.android.com/reference/android/content/Context#getDatabasePath(java.lang.String)
 * - SQLCipher SQLiteDatabase.deleteDatabase(): https://github.com/sqlcipher/sqlcipher-android
 */
class AndroidDatabaseFileBackend(
    context: Context,
    private val databaseName: String = DEFAULT_DB_NAME,
) : DatabaseFileBackend {

    private val appContext: Context = context.applicationContext

    val mainDatabaseFile: File = appContext.getDatabasePath(databaseName)
    val walFile: File = File("${mainDatabaseFile.path}-wal")
    val shmFile: File = File("${mainDatabaseFile.path}-shm")
    val journalFile: File = File("${mainDatabaseFile.path}-journal")

    fun allTrackedFiles(): List<File> = listOf(mainDatabaseFile, walFile, shmFile, journalFile)

    override fun hasAnyDatabaseFile(): Boolean = allTrackedFiles().any { it.exists() }

    override fun deleteAllDatabaseFilesAndVerify() {
        // Use SQLCipher's helper first, then explicitly delete and verify all four files.
        if (mainDatabaseFile.exists()) {
            SQLiteDatabase.deleteDatabase(mainDatabaseFile)
        }
        for (file in allTrackedFiles()) {
            if (file.exists() && !file.delete() && file.exists()) {
                throw IOException("Failed to delete database file: ${file.name}")
            }
        }
        val remaining = allTrackedFiles().filter { it.exists() }
        if (remaining.isNotEmpty()) {
            throw IOException("Database files still exist after wipe: ${remaining.joinToString { it.name }}")
        }
    }

    companion object {
        const val DEFAULT_DB_NAME: String = "fiti.db"
    }
}

/**
 * Singleton-friendly session manager owning the SQLCipher native library load, Room database
 * lifecycle, mutable passphrase [ByteArray] lifecycle, key-first idempotent Instant Wipe, and
 * definitive-only recovery via [StorageBootstrapCoordinator].
 *
 * Official API sources:
 * - Room.databaseBuilder / openHelperFactory: https://developer.android.com/reference/androidx/room/Room
 * - SQLCipher for Android (loadLibrary, NoopTarget, SupportOpenHelperFactory):
 *   https://github.com/sqlcipher/sqlcipher-android/blob/master/README.md
 */
class DatabaseSessionManager(
    context: Context,
    private val databaseName: String = AndroidDatabaseFileBackend.DEFAULT_DB_NAME,
    private val keyMode: KeyMode = KeyMode.RAW_KEY_67_BYTE,
    val keyManager: KeystoreEnvelopeKeyManager = KeystoreEnvelopeKeyManager(context),
    val fileBackend: AndroidDatabaseFileBackend = AndroidDatabaseFileBackend(context, databaseName),
    private val keyBackendOverride: KeyEnvelopeBackend = keyManager,
    private val markerBackendOverride: WipeMarkerBackend = keyManager,
    auditSink: StorageAuditSink = StorageAuditSink { },
) {
    private val appContext: Context = context.applicationContext

    @Volatile
    private var activeSession: DatabaseSession? = null

    private val sessionBackend = object : DatabaseSessionBackend<DatabaseSession> {
        override fun openVerifiedSession(dek: ByteArray): DatabaseSession {
            activeSession?.let { existing ->
                if (existing.database.isOpen) {
                    SqlCipherRawKeyFormatter.zeroBytes(dek)
                    return existing
                }
            }
            ensureSqlCipherLoaded()
            val factoryKeyBytes: ByteArray = when (keyMode) {
                KeyMode.RAW_KEY_67_BYTE -> {
                    val formatted = SqlCipherRawKeyFormatter.formatRawKeyBytes(dek)
                    // Zero the intermediate 32-byte DEK immediately; SupportOpenHelperFactory
                    // retains only the 67-byte raw-key ByteArray until close/wipe.
                    SqlCipherRawKeyFormatter.zeroBytes(dek)
                    formatted
                }

                KeyMode.PASSPHRASE_32_BYTE -> dek
            }

            // SupportOpenHelperFactory stores factoryKeyBytes by direct reference and never copies
            // or zeroes it internally (verified in sqlcipher-android:4.20.0 sources).
            // Do NOT zero factoryKeyBytes while the database is open so WAL pool reader
            // connections can continue keying new connections cleanly.
            val factory = SupportOpenHelperFactory(factoryKeyBytes, null, true)
            val db = Room.databaseBuilder(
                appContext,
                FiTiDatabase::class.java,
                databaseName,
            )
                .openHelperFactory(factory)
                .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
                .build()

            try {
                // Force open and validate SQLCipher header & HMAC before returning Ready.
                db.openHelper.writableDatabase.query("SELECT COUNT(*) FROM sqlite_schema;").use { cursor ->
                    cursor.moveToFirst()
                }
            } catch (ex: Throwable) {
                runCatching { db.close() }
                SqlCipherRawKeyFormatter.zeroBytes(factoryKeyBytes, dek)
                if (isDefinitiveHeaderCorruption(ex)) {
                    throw DefinitiveDbHeaderCorruptException("Database header unreadable.", ex)
                }
                throw ex
            }

            val session = DatabaseSession(
                database = db,
                retainedFactoryKeyBytes = factoryKeyBytes,
                dekReferenceForAudit = dek,
            )
            activeSession = session
            return session
        }

        override fun closeActiveSessionAndZeroKeys() {
            val current = activeSession
            activeSession = null
            if (current != null) {
                runCatching { current.database.close() }
                SqlCipherRawKeyFormatter.zeroBytes(
                    current.retainedFactoryKeyBytes,
                    current.dekReferenceForAudit,
                )
            }
        }
    }

    private val coordinator = StorageBootstrapCoordinator(
        keyBackend = keyBackendOverride,
        markerBackend = markerBackendOverride,
        fileBackend = fileBackend,
        sessionBackend = sessionBackend,
        auditSink = auditSink,
    )

    fun currentSessionOrNull(): DatabaseSession? = activeSession

    fun isWipeInProgress(): Boolean = coordinator.isWipeInProgress()

    /**
     * Opens or bootstraps the encrypted database off the main thread (`Dispatchers.IO`).
     * Completes any pending wipe marker first before opening or creating any key/DB.
     */
    suspend fun open(): StorageBootstrapResult<DatabaseSession> = withContext(Dispatchers.IO) {
        coordinator.bootstrap()
    }

    /**
     * Completes an interrupted wipe if the `"wipe pending"` marker exists in `noBackupFilesDir`,
     * without recreating any key or database afterward.
     */
    suspend fun finishPendingWipeIfNeeded(): Boolean = withContext(Dispatchers.IO) {
        coordinator.finishPendingWipeIfNeeded()
    }

    /**
     * Executes the key-first, idempotent Instant Wipe sequence off the main thread.
     */
    suspend fun instantWipe() = withContext(Dispatchers.IO) {
        coordinator.instantWipe()
    }

    /**
     * Closes the active Room instance and zeroes the retained passphrase array(s) without wiping
     * persisted encrypted data or the Keystore alias.
     */
    fun closeSessionAndZeroKeys() {
        sessionBackend.closeActiveSessionAndZeroKeys()
    }

    companion object {
        @Volatile
        private var sqlCipherLoaded: Boolean = false

        @Volatile
        private var singletonInstance: DatabaseSessionManager? = null

        @Synchronized
        fun ensureSqlCipherLoaded() {
            if (!sqlCipherLoaded) {
                System.loadLibrary("sqlcipher")
                Logger.setTarget(NoopTarget())
                sqlCipherLoaded = true
            }
        }

        fun getInstance(
            context: Context,
            auditSink: StorageAuditSink = StorageAuditSink { },
        ): DatabaseSessionManager =
            singletonInstance ?: synchronized(this) {
                singletonInstance ?: DatabaseSessionManager(
                    context = context.applicationContext,
                    auditSink = auditSink,
                ).also { singletonInstance = it }
            }

        /**
         * Classifies whether a SQLite exception raised AFTER a successful DEK unwrap represents
         * definitive unreadable/corrupt database header (`SQLITE_NOTADB` / corrupt) rather than
         * a transient lock or I/O failure.
         */
        internal fun isDefinitiveHeaderCorruption(throwable: Throwable): Boolean {
            var current: Throwable? = throwable
            while (current != null) {
                if (current is SQLiteDatabaseCorruptException) {
                    return true
                }
                if (current is SQLiteException) {
                    val msg = current.message?.lowercase().orEmpty()
                    val isTransientLock = msg.contains("database is locked") ||
                        msg.contains("database table is locked") ||
                        msg.contains("sqlite_busy")
                    if (!isTransientLock && (
                            msg.contains("file is not a database") ||
                                msg.contains("not a database") ||
                                msg.contains("sqlite_notadb") ||
                                msg.contains("code 26") ||
                                msg.contains("database disk image is malformed") ||
                                msg.contains("hmac check failed")
                            )
                    ) {
                        return true
                    }
                }
                current = current.cause
            }
            return false
        }
    }
}

/**
 * Entry point facade matching the R1a.1 `StorageBootstrap` naming.
 */
object StorageBootstrap {
    suspend fun open(
        context: Context,
        auditSink: StorageAuditSink = StorageAuditSink { },
    ): StorageBootstrapResult<DatabaseSession> =
        DatabaseSessionManager.getInstance(context, auditSink).open()
}
