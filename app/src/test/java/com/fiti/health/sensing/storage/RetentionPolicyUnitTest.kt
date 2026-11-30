package com.fiti.health.sensing.storage

import org.junit.Assert.assertEquals
import org.junit.Test

class RetentionPolicyUnitTest {

    @Test
    fun default14DayCutoffRetainsWindowDaysPlusOneInclusiveDays() {
        val today = 20_000L
        val windowDays = RetentionPolicy.DEFAULT_RETENTION_WINDOW_DAYS
        val cutoff = RetentionPolicy.retentionCutoffEpochDay(today)

        // Kept range: [t - 14 .. t] = 19_986..20_000 -> 15 inclusive days (14 prior baseline days + today).
        assertEquals(today - windowDays, cutoff)
        assertEquals(19_986L, cutoff)
        assertEquals(windowDays + 1L, today - cutoff + 1L)
    }

    @Test
    fun customWindowDaysRetainsWindowDaysPlusOneInclusiveDays() {
        val today = 20_000L

        // windowDays = 1 keeps [today - 1, today] (2 inclusive days).
        assertEquals(19_999L, RetentionPolicy.retentionCutoffEpochDay(today, windowDays = 1L))
        // windowDays = 7 keeps [today - 7 .. today] (8 inclusive days).
        val sevenDayCutoff = RetentionPolicy.retentionCutoffEpochDay(today, windowDays = 7L)
        assertEquals(19_993L, sevenDayCutoff)
        assertEquals(8L, today - sevenDayCutoff + 1L)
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
