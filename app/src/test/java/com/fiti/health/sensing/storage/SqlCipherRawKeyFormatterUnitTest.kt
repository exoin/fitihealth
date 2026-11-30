package com.fiti.health.sensing.storage

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SqlCipherRawKeyFormatterUnitTest {

    @Test
    fun formatRawKeyBytesProducesExact67ByteAsciiHexLiteral() {
        val dek = ByteArray(32) { it.toByte() }
        val formatted = SqlCipherRawKeyFormatter.formatRawKeyBytes(dek)

        assertEquals(67, formatted.size)
        assertEquals('x'.code.toByte(), formatted[0])
        assertEquals('\''.code.toByte(), formatted[1])
        assertEquals('\''.code.toByte(), formatted[66])

        val expectedAscii =
            "x'000102030405060708090A0B0C0D0E0F101112131415161718191A1B1C1D1E1F'"
                .toByteArray(Charsets.US_ASCII)
        assertArrayEquals(expectedAscii, formatted)
    }

    @Test
    fun formatRawKeyBytesHandlesAllZeroAndAllFfBoundaryBytes() {
        val allZero = ByteArray(32) { 0x00 }
        val zeroFormatted = SqlCipherRawKeyFormatter.formatRawKeyBytes(allZero)
        assertEquals(67, zeroFormatted.size)
        assertArrayEquals(
            ("x'" + "00".repeat(32) + "'").toByteArray(Charsets.US_ASCII),
            zeroFormatted,
        )

        val allFf = ByteArray(32) { 0xFF.toByte() }
        val ffFormatted = SqlCipherRawKeyFormatter.formatRawKeyBytes(allFf)
        assertEquals(67, ffFormatted.size)
        assertArrayEquals(
            ("x'" + "FF".repeat(32) + "'").toByteArray(Charsets.US_ASCII),
            ffFormatted,
        )
    }

    @Test
    fun zeroBytesClearsBothDekAnd67ByteRawKeyArraysToAllZeros() {
        val dek = ByteArray(32) { (it + 7).toByte() }
        val rawKey = SqlCipherRawKeyFormatter.formatRawKeyBytes(dek)

        assertFalse(SqlCipherRawKeyFormatter.isAllZero(dek))
        assertFalse(SqlCipherRawKeyFormatter.isAllZero(rawKey))

        SqlCipherRawKeyFormatter.zeroBytes(dek, rawKey, null)

        assertTrue(SqlCipherRawKeyFormatter.isAllZero(dek))
        assertTrue(SqlCipherRawKeyFormatter.isAllZero(rawKey))
    }

    @Test(expected = IllegalArgumentException::class)
    fun formatRawKeyBytesRejectsShortDek() {
        SqlCipherRawKeyFormatter.formatRawKeyBytes(ByteArray(31))
    }

    @Test(expected = IllegalArgumentException::class)
    fun formatRawKeyBytesRejectsLongDek() {
        SqlCipherRawKeyFormatter.formatRawKeyBytes(ByteArray(33))
    }
}
