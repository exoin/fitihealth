package com.fiti.health.sensing.storage

/**
 * Pure-Kotlin binary codec for the wrapped Database Encryption Key (DEK) blob stored in
 * `Context.getNoBackupFilesDir()`.
 *
 * Wire format (exact length = 62 bytes):
 * `[1-byte version (0x01) || 1-byte IV length (12) || 12-byte GCM IV || 48-byte AES-256-GCM ciphertext + 128-bit tag]`
 *
 * A blob must pass [WrappedKeyBlobCodec.parse] before decryption is attempted so that
 * truncated/malformed reads are treated as ambiguous/transient I/O errors rather than
 * triggering a destructive reset.
 */
class WrappedKeyBlob(
    val version: Byte,
    val iv: ByteArray,
    val ciphertextWithTag: ByteArray,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is WrappedKeyBlob) return false
        return version == other.version &&
            iv.contentEquals(other.iv) &&
            ciphertextWithTag.contentEquals(other.ciphertextWithTag)
    }

    override fun hashCode(): Int {
        var result = version.toInt()
        result = 31 * result + iv.contentHashCode()
        result = 31 * result + ciphertextWithTag.contentHashCode()
        return result
    }

    /** Never include IV or ciphertext bytes in string representations. */
    override fun toString(): String =
        "WrappedKeyBlob(version=$version, ivBytes=${iv.size}, ciphertextBytes=${ciphertextWithTag.size})"
}

object WrappedKeyBlobCodec {
    const val FORMAT_VERSION: Byte = 0x01
    const val EXPECTED_DEK_BYTES: Int = 32
    const val EXPECTED_IV_BYTES: Int = 12
    const val GCM_TAG_BYTES: Int = 16
    const val EXPECTED_CIPHERTEXT_WITH_TAG_BYTES: Int = EXPECTED_DEK_BYTES + GCM_TAG_BYTES
    const val HEADER_BYTES: Int = 2
    const val TOTAL_BLOB_BYTES: Int =
        HEADER_BYTES + EXPECTED_IV_BYTES + EXPECTED_CIPHERTEXT_WITH_TAG_BYTES

    sealed interface ParseResult {
        data class Valid(val blob: WrappedKeyBlob) : ParseResult
        data class Malformed(val code: String) : ParseResult
    }

    fun encode(iv: ByteArray, ciphertextWithTag: ByteArray): ByteArray {
        require(iv.size == EXPECTED_IV_BYTES) {
            "Expected $EXPECTED_IV_BYTES-byte GCM IV, got ${iv.size}."
        }
        require(ciphertextWithTag.size == EXPECTED_CIPHERTEXT_WITH_TAG_BYTES) {
            "Expected $EXPECTED_CIPHERTEXT_WITH_TAG_BYTES-byte ciphertext+tag, got ${ciphertextWithTag.size}."
        }
        val out = ByteArray(TOTAL_BLOB_BYTES)
        out[0] = FORMAT_VERSION
        out[1] = EXPECTED_IV_BYTES.toByte()
        iv.copyInto(out, destinationOffset = HEADER_BYTES)
        ciphertextWithTag.copyInto(out, destinationOffset = HEADER_BYTES + EXPECTED_IV_BYTES)
        return out
    }

    fun parse(rawBytes: ByteArray): ParseResult {
        if (rawBytes.size != TOTAL_BLOB_BYTES) {
            return ParseResult.Malformed("BLOB_INVALID_LENGTH")
        }
        val version = rawBytes[0]
        if (version != FORMAT_VERSION) {
            return ParseResult.Malformed("BLOB_UNSUPPORTED_VERSION")
        }
        val ivLength = rawBytes[1].toInt() and 0xFF
        if (ivLength != EXPECTED_IV_BYTES) {
            return ParseResult.Malformed("BLOB_INVALID_IV_LENGTH")
        }
        val iv = rawBytes.copyOfRange(HEADER_BYTES, HEADER_BYTES + EXPECTED_IV_BYTES)
        val ciphertext = rawBytes.copyOfRange(HEADER_BYTES + EXPECTED_IV_BYTES, TOTAL_BLOB_BYTES)
        return ParseResult.Valid(
            WrappedKeyBlob(
                version = version,
                iv = iv,
                ciphertextWithTag = ciphertext,
            )
        )
    }
}
