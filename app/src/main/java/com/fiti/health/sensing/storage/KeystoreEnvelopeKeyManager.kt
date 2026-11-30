package com.fiti.health.sensing.storage

import android.content.Context
import android.content.pm.PackageManager
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyInfo
import android.security.keystore.KeyProperties
import android.security.keystore.StrongBoxUnavailableException
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.KeyStore
import java.security.ProviderException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec

/**
 * Android Keystore AES-256-GCM envelope key manager storing the wrapped 32-byte random DEK
 * atomically in `Context.getNoBackupFilesDir()`.
 *
 * Official API sources:
 * - Android Keystore system: https://developer.android.com/privacy-and-security/keystore
 * - KeyGenParameterSpec.Builder: https://developer.android.com/reference/android/security/keystore/KeyGenParameterSpec.Builder
 * - KeyInfo.getSecurityLevel() (API 31): https://developer.android.com/reference/android/security/keystore/KeyInfo
 * - KeyProperties security levels (API 31): https://developer.android.com/reference/android/security/keystore/KeyProperties
 * - StrongBoxUnavailableException (API 28): https://developer.android.com/reference/android/security/keystore/StrongBoxUnavailableException
 * - PackageManager.FEATURE_STRONGBOX_KEYSTORE (API 28): https://developer.android.com/reference/android/content/pm/PackageManager#FEATURE_STRONGBOX_KEYSTORE
 * - Context.getNoBackupFilesDir() (API 21): https://developer.android.com/reference/android/content/Context#getNoBackupFilesDir()
 * - SecureRandom: https://developer.android.com/reference/java/security/SecureRandom
 */
class KeystoreEnvelopeKeyManager(
    context: Context,
    private val kekAlias: String = DEFAULT_KEK_ALIAS,
    wrappedKeyFileName: String = DEFAULT_WRAPPED_KEY_FILE_NAME,
    wipeMarkerFileName: String = DEFAULT_WIPE_PENDING_MARKER_NAME,
) : KeyEnvelopeBackend, WipeMarkerBackend {

    private val appContext: Context = context.applicationContext
    private val secureRandom: SecureRandom = SecureRandom()

    val wrappedKeyFile: File = File(appContext.noBackupFilesDir, wrappedKeyFileName)
    val wrappedKeyTempFile: File = File(appContext.noBackupFilesDir, "$wrappedKeyFileName.tmp")
    val wipePendingMarkerFile: File = File(appContext.noBackupFilesDir, wipeMarkerFileName)
    private val wipePendingMarkerTempFile: File =
        File(appContext.noBackupFilesDir, "$wipeMarkerFileName.tmp")

    override fun hasKekAlias(): Boolean {
        val ks = loadAndroidKeyStore()
        return ks.containsAlias(kekAlias) && ks.getKey(kekAlias, null) != null
    }

    override fun hasWrappedBlob(): Boolean = wrappedKeyFile.exists()

    override fun generateFreshKek(): KeySecurityTier {
        val tryStrongBox =
            appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_STRONGBOX_KEYSTORE)
        if (tryStrongBox) {
            try {
                generateAesGcmKek(strongBoxBacked = true)
                return readSecurityTier()
            } catch (_: StrongBoxUnavailableException) {
                // Fall back to TEE below.
            } catch (_: ProviderException) {
                // Some OEM HALs advertise StrongBox but throw ProviderException on generation.
            }
        }
        generateAesGcmKek(strongBoxBacked = false)
        return readSecurityTier()
    }

    override fun readSecurityTier(): KeySecurityTier {
        val secretKey = loadKekOrNull() ?: return KeySecurityTier.UNKNOWN
        val factory = SecretKeyFactory.getInstance(secretKey.algorithm, ANDROID_KEYSTORE_PROVIDER)
        val keyInfo = factory.getKeySpec(secretKey, KeyInfo::class.java) as KeyInfo
        return when (keyInfo.securityLevel) {
            KeyProperties.SECURITY_LEVEL_STRONGBOX -> KeySecurityTier.STRONGBOX
            KeyProperties.SECURITY_LEVEL_TRUSTED_ENVIRONMENT -> KeySecurityTier.TRUSTED_ENVIRONMENT
            KeyProperties.SECURITY_LEVEL_SOFTWARE -> KeySecurityTier.SOFTWARE
            else -> KeySecurityTier.UNKNOWN
        }
    }

    override fun generateRandomDek(): ByteArray {
        val dek = ByteArray(WrappedKeyBlobCodec.EXPECTED_DEK_BYTES)
        secureRandom.nextBytes(dek)
        return dek
    }

    override fun wrapAndStoreDek(dek: ByteArray) {
        require(dek.size == WrappedKeyBlobCodec.EXPECTED_DEK_BYTES) {
            "Expected ${WrappedKeyBlobCodec.EXPECTED_DEK_BYTES}-byte DEK."
        }
        val kek = loadKekOrNull() ?: error("KEK alias unavailable for wrap.")
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, kek)
        val iv = cipher.iv
        val ciphertextWithTag = cipher.doFinal(dek)
        val encoded = WrappedKeyBlobCodec.encode(iv = iv, ciphertextWithTag = ciphertextWithTag)
        try {
            atomicWriteWithFsync(wrappedKeyTempFile, wrappedKeyFile, encoded)
        } finally {
            SqlCipherRawKeyFormatter.zeroBytes(encoded, ciphertextWithTag)
        }
    }

    override fun unwrapStoredDek(): ByteArray {
        val rawBytes = wrappedKeyFile.readBytes()
        val parsed = WrappedKeyBlobCodec.parse(rawBytes)
        SqlCipherRawKeyFormatter.zeroBytes(rawBytes)
        val blob = when (parsed) {
            is WrappedKeyBlobCodec.ParseResult.Valid -> parsed.blob
            is WrappedKeyBlobCodec.ParseResult.Malformed ->
                throw MalformedWrappedKeyBlobException(parsed.code)
        }
        val kek = loadKekOrNull() ?: throw IllegalStateException("KEK alias missing during unwrap.")
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        val spec = GCMParameterSpec(GCM_TAG_LENGTH_BITS, blob.iv)
        cipher.init(Cipher.DECRYPT_MODE, kek, spec)
        val dek = cipher.doFinal(blob.ciphertextWithTag)
        if (dek.size != WrappedKeyBlobCodec.EXPECTED_DEK_BYTES) {
            SqlCipherRawKeyFormatter.zeroBytes(dek)
            throw MalformedWrappedKeyBlobException("UNWRAPPED_DEK_INVALID_LENGTH")
        }
        return dek
    }

    override fun deleteKekAliasAndVerify() {
        val ks = loadAndroidKeyStore()
        if (ks.containsAlias(kekAlias)) {
            ks.deleteEntry(kekAlias)
        }
        if (ks.containsAlias(kekAlias)) {
            throw IOException("Keystore KEK alias still present after deleteEntry.")
        }
    }

    override fun overwriteAndDeleteWrappedBlob() {
        overwriteAndDeleteFile(wrappedKeyFile)
        overwriteAndDeleteFile(wrappedKeyTempFile)
    }

    override fun hasPendingWipeMarker(): Boolean = wipePendingMarkerFile.exists()

    override fun writePendingWipeMarker() {
        atomicWriteWithFsync(
            tempFile = wipePendingMarkerTempFile,
            targetFile = wipePendingMarkerFile,
            content = byteArrayOf(0x01),
        )
    }

    override fun deletePendingWipeMarker() {
        if (wipePendingMarkerTempFile.exists()) {
            wipePendingMarkerTempFile.delete()
        }
        if (wipePendingMarkerFile.exists() && !wipePendingMarkerFile.delete()) {
            throw IOException("Failed to delete wipe-pending marker.")
        }
    }

    private fun generateAesGcmKek(strongBoxBacked: Boolean) {
        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE_PROVIDER,
        )
        val specBuilder = KeyGenParameterSpec.Builder(
            kekAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setKeySize(AES_KEY_SIZE_BITS)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)
            .setUserAuthenticationRequired(false)
            .setIsStrongBoxBacked(strongBoxBacked)
        // Intentionally do NOT call setUnlockedDeviceRequired(true) so future passive background
        // workers can write while the device is locked (R1a.1 Section 4.1).

        keyGenerator.init(specBuilder.build())
        keyGenerator.generateKey()
    }

    private fun loadAndroidKeyStore(): KeyStore =
        KeyStore.getInstance(ANDROID_KEYSTORE_PROVIDER).apply { load(null) }

    private fun loadKekOrNull(): SecretKey? {
        val ks = loadAndroidKeyStore()
        if (!ks.containsAlias(kekAlias)) return null
        return ks.getKey(kekAlias, null) as? SecretKey
    }

    private fun atomicWriteWithFsync(tempFile: File, targetFile: File, content: ByteArray) {
        val parent = targetFile.parentFile
        if (parent != null && !parent.exists()) {
            parent.mkdirs()
        }
        FileOutputStream(tempFile, false).use { fos ->
            fos.write(content)
            fos.flush()
            fos.fd.sync()
        }
        if (!tempFile.renameTo(targetFile)) {
            if (targetFile.exists() && !targetFile.delete()) {
                tempFile.delete()
                throw IOException("Failed to replace existing file atomically.")
            }
            if (!tempFile.renameTo(targetFile)) {
                tempFile.delete()
                throw IOException("Failed to atomically rename temporary file into place.")
            }
        }
    }

    private fun overwriteAndDeleteFile(file: File) {
        if (!file.exists()) return
        val length = file.length().coerceAtLeast(0L)
        if (length > 0L) {
            val zeros = ByteArray(length.coerceAtMost(4096L).toInt())
            try {
                FileOutputStream(file, false).use { fos ->
                    var remaining = length
                    while (remaining > 0L) {
                        val chunk = remaining.coerceAtMost(zeros.size.toLong()).toInt()
                        fos.write(zeros, 0, chunk)
                        remaining -= chunk
                    }
                    fos.flush()
                    fos.fd.sync()
                }
            } catch (_: IOException) {
                // Best-effort overwrite on flash; still proceed to unlink the file.
            }
        }
        if (!file.delete() && file.exists()) {
            throw IOException("Failed to delete file during wipe.")
        }
    }

    companion object {
        const val ANDROID_KEYSTORE_PROVIDER: String = "AndroidKeyStore"
        const val DEFAULT_KEK_ALIAS: String = "com.fiti.health.sensing.db_kek.v1"
        const val DEFAULT_WRAPPED_KEY_FILE_NAME: String = "fiti_db_key.bin"
        const val DEFAULT_WIPE_PENDING_MARKER_NAME: String = "fiti_wipe.pending"
        private const val AES_KEY_SIZE_BITS: Int = 256
        private const val GCM_TAG_LENGTH_BITS: Int = 128
        private const val AES_GCM_TRANSFORMATION: String = "AES/GCM/NoPadding"
    }
}
