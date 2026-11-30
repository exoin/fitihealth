package com.fiti.health.sensing.baseline

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DataCompletenessUnitTest {

    @Test
    fun dataCompleteness_nominalFractionsAndUnitBounds() {
        assertEquals(0.75, computeDataCompleteness(observedChannels = 3, expectedChannels = 4), 1e-12)
        assertEquals(1.0, computeDataCompleteness(observedChannels = 4, expectedChannels = 4), 1e-12)
        assertEquals(0.0, computeDataCompleteness(observedChannels = 0, expectedChannels = 4), 1e-12)
    }

    @Test
    fun dataCompleteness_zeroAndNegativeExpectedChannelsReturnZeroWithoutNaN() {
        val zeroExpected = computeDataCompleteness(observedChannels = 0, expectedChannels = 0)
        assertTrue(zeroExpected.isFinite())
        assertEquals(0.0, zeroExpected, 1e-12)

        assertEquals(0.0, computeDataCompleteness(observedChannels = 2, expectedChannels = 0), 1e-12)
        assertEquals(0.0, computeDataCompleteness(observedChannels = 2, expectedChannels = -1), 1e-12)
    }

    @Test
    fun dataCompleteness_outOfBoundsObservedChannelsAreClampedToUnitInterval() {
        assertEquals(0.0, computeDataCompleteness(observedChannels = -1, expectedChannels = 4), 1e-12)
        assertEquals(1.0, computeDataCompleteness(observedChannels = 6, expectedChannels = 4), 1e-12)
    }

    @Test
    fun windowCompleteness_nominalAndEdgeCases() {
        assertEquals(0.428571429, computeWindowCompleteness(validDays = 6, windowDays = 14), 1e-9)
        assertEquals(1.0, computeWindowCompleteness(validDays = 14, windowDays = 14), 1e-12)
        assertEquals(0.0, computeWindowCompleteness(validDays = 0, windowDays = 0), 1e-12)
        assertEquals(0.0, computeWindowCompleteness(validDays = 3, windowDays = -7), 1e-12)
        assertEquals(0.0, computeWindowCompleteness(validDays = -2, windowDays = 14), 1e-12)
        assertEquals(1.0, computeWindowCompleteness(validDays = 20, windowDays = 14), 1e-12)
    }

    @Test
    fun dataCompleteness_mapOverloadIgnoresNullNonFiniteAndUnexpectedKeys() {
        val expected = setOf("screen", "sleep", "activity", "interaction")
        val readings = mapOf(
            "screen" to 50.0,
            "sleep" to Double.NaN,
            "activity" to Double.POSITIVE_INFINITY,
            "interaction" to 12.0,
            "unexpected_extra" to 99.0,
        )

        // Only "screen" and "interaction" are expected and finite -> 2 / 4 = 0.5.
        assertEquals(0.5, computeDataCompleteness(readings, expected), 1e-12)
        assertEquals(0.0, computeDataCompleteness(readings, emptySet()), 1e-12)
        assertEquals(0.0, computeDataCompleteness(emptyMap(), expected), 1e-12)
    }
}
