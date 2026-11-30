package com.fiti.health.sensing.storage

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WrappedKeyBlobCodecUnitTest {

    @Test
    fun encodeAndParseValidBlobRoundTripsExactly() {
        val iv = ByteArray(WrappedKeyBlobCodec.EXPECTED_IV_BYTES) { (it + 1).toByte() }
        val ciphertextWithTag =
            ByteArray(WrappedKeyBlobCodec.EXPECTED_CIPHERTEXT_WITH_TAG_BYTES) { (it + 0x20).toByte() }

        val encoded = WrappedKeyBlobCodec.encode(iv = iv, ciphertextWithTag = ciphertextWithTag)
        assertEquals(WrappedKeyBlobCodec.TOTAL_BLOB_BYTES, encoded.size)
        assertEquals(WrappedKeyBlobCodec.FORMAT_VERSION, encoded[0])
        assertEquals(WrappedKeyBlobCodec.EXPECTED_IV_BYTES.toByte(), encoded[1])

        val parsed = WrappedKeyBlobCodec.parse(encoded)
        assertTrue(parsed is WrappedKeyBlobCodec.ParseResult.Valid)
        val blob = (parsed as WrappedKeyBlobCodec.ParseResult.Valid).blob
        assertEquals(WrappedKeyBlobCodec.FORMAT_VERSION, blob.version)
        assertArrayEquals(iv, blob.iv)
        assertArrayEquals(ciphertextWithTag, blob.ciphertextWithTag)

        // Ensure toString() never leaks raw byte contents.
        val text = blob.toString()
        assertFalse(text.contains("202122"))
        assertTrue(text.contains("ivBytes=12"))
        assertTrue(text.contains("ciphertextBytes=48"))
    }

    @Test
    fun parseRejectsWrongVersionAsMalformed() {
        val raw = validEncodedBlob()
        raw[0] = 0x02

        val parsed = WrappedKeyBlobCodec.parse(raw)
        assertEquals(
            WrappedKeyBlobCodec.ParseResult.Malformed("BLOB_UNSUPPORTED_VERSION"),
            parsed,
        )
    }

    @Test
    fun parseRejectsWrongIvLengthAsMalformed() {
        val raw = validEncodedBlob()
        raw[1] = 16

        val parsed = WrappedKeyBlobCodec.parse(raw)
        assertEquals(
            WrappedKeyBlobCodec.ParseResult.Malformed("BLOB_INVALID_IV_LENGTH"),
            parsed,
        )
    }

    @Test
    fun parseRejectsTruncatedAndOversizedBlobsAsMalformed() {
        val empty = WrappedKeyBlobCodec.parse(ByteArray(0))
        val shortOne = WrappedKeyBlobCodec.parse(byteArrayOf(0x01))
        val shortSixtyOne = WrappedKeyBlobCodec.parse(validEncodedBlob().copyOf(61))
        val oversizedSixtyThree = WrappedKeyBlobCodec.parse(validEncodedBlob().copyOf(63))

        val expected = WrappedKeyBlobCodec.ParseResult.Malformed("BLOB_INVALID_LENGTH")
        assertEquals(expected, empty)
        assertEquals(expected, shortOne)
        assertEquals(expected, shortSixtyOne)
        assertEquals(expected, oversizedSixtyThree)
    }

    @Test(expected = IllegalArgumentException::class)
    fun encodeRejectsInvalidIvSize() {
        WrappedKeyBlobCodec.encode(
            iv = ByteArray(11),
            ciphertextWithTag = ByteArray(WrappedKeyBlobCodec.EXPECTED_CIPHERTEXT_WITH_TAG_BYTES),
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun encodeRejectsInvalidCiphertextSize() {
        WrappedKeyBlobCodec.encode(
            iv = ByteArray(WrappedKeyBlobCodec.EXPECTED_IV_BYTES),
            ciphertextWithTag = ByteArray(32),
        )
    }

    private fun validEncodedBlob(): ByteArray = WrappedKeyBlobCodec.encode(
        iv = ByteArray(WrappedKeyBlobCodec.EXPECTED_IV_BYTES) { 0x11 },
        ciphertextWithTag = ByteArray(WrappedKeyBlobCodec.EXPECTED_CIPHERTEXT_WITH_TAG_BYTES) { 0x22 },
    )
}
