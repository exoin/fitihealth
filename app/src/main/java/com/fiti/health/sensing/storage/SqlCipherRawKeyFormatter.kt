package com.fiti.health.sensing.storage

/**
 * Formats a 32-byte random DEK into SQLCipher's 67-byte ASCII raw-key literal (`x'<64 hex>'`)
 * directly in a mutable [ByteArray] without ever allocating a [String] containing key material.
 *
 * SQLCipher raw-key specification: https://www.zetetic.net/sqlcipher/sqlcipher-api/#key
 */
object SqlCipherRawKeyFormatter {
    const val DEK_LENGTH_BYTES: Int = 32
    const val RAW_KEY_LITERAL_LENGTH_BYTES: Int = 67

    private val HEX_UPPER_ASCII: ByteArray = byteArrayOf(
        '0'.code.toByte(), '1'.code.toByte(), '2'.code.toByte(), '3'.code.toByte(),
        '4'.code.toByte(), '5'.code.toByte(), '6'.code.toByte(), '7'.code.toByte(),
        '8'.code.toByte(), '9'.code.toByte(), 'A'.code.toByte(), 'B'.code.toByte(),
        'C'.code.toByte(), 'D'.code.toByte(), 'E'.code.toByte(), 'F'.code.toByte(),
    )

    private const val ASCII_LOWER_X: Byte = 'x'.code.toByte()
    private const val ASCII_SINGLE_QUOTE: Byte = '\''.code.toByte()

    /**
     * Encodes [dek] (exact length 32 bytes) into a freshly allocated 67-byte ASCII array of the
     * form `x'<64 uppercase hex ASCII bytes>'`. Caller owns zeroing both [dek] and the returned
     * [ByteArray] via [zeroBytes].
     */
    fun formatRawKeyBytes(dek: ByteArray): ByteArray {
        require(dek.size == DEK_LENGTH_BYTES) {
            "Expected $DEK_LENGTH_BYTES-byte DEK, got ${dek.size}."
        }
        val out = ByteArray(RAW_KEY_LITERAL_LENGTH_BYTES)
        out[0] = ASCII_LOWER_X
        out[1] = ASCII_SINGLE_QUOTE
        var dst = 2
        for (i in 0 until DEK_LENGTH_BYTES) {
            val v = dek[i].toInt() and 0xFF
            out[dst++] = HEX_UPPER_ASCII[v ushr 4]
            out[dst++] = HEX_UPPER_ASCII[v and 0x0F]
        }
        out[RAW_KEY_LITERAL_LENGTH_BYTES - 1] = ASCII_SINGLE_QUOTE
        return out
    }

    /** Overwrites every non-null byte array in place with `0x00`. */
    fun zeroBytes(vararg arrays: ByteArray?) {
        for (array in arrays) {
            array?.fill(0)
        }
    }

    /** Returns true iff every byte in [array] equals `0x00`. */
    fun isAllZero(array: ByteArray): Boolean {
        for (b in array) {
            if (b != 0.toByte()) return false
        }
        return true
    }
}
