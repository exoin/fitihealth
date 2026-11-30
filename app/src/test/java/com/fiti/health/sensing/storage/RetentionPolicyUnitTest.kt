package com.fiti.health.sensing.storage

import org.junit.Assert.assertEquals
import org.junit.Test

class RetentionPolicyUnitTest {

    @Test
    fun default14DayCutoffRetainsExactly14InclusiveDays() {
        val today = 20_000L
        val cutoff = RetentionPolicy.retentionCutoffEpochDay(today)

        // Kept range: 19_987..20_000 -> 20_000 - 19_987 + 1 = 14 days inclusive.
        assertEquals(19_987L, cutoff)
        assertEquals(14L, today - cutoff + 1L)
    }

    @Test
    fun singleDayWindowReturnsTodayAsCutoff() {
        assertEquals(20_000L, RetentionPolicy.retentionCutoffEpochDay(20_000L, windowDays = 1L))
    }

    @Test(expected = IllegalArgumentException::class)
    fun zeroWindowDaysIsRejected() {
        RetentionPolicy.retentionCutoffEpochDay(20_000L, windowDays = 0L)
    }

    @Test(expected = IllegalArgumentException::class)
    fun negativeWindowDaysIsRejected() {
        RetentionPolicy.retentionCutoffEpochDay(20_000L, windowDays = -5L)
    }
}
