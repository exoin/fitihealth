package com.fiti.health.sensing

import com.fiti.health.sensing.baseline.BaselineConfig
import com.fiti.health.sensing.baseline.RobustZResult
import com.fiti.health.sensing.baseline.evaluateForDay
import com.fiti.health.sensing.storage.RetentionPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Cross-package JVM verification test (M3.1, R-018) confirming that pruning a daily series with
 * [RetentionPolicy.retentionCutoffEpochDay] retains the full 14-day historical baseline
 * `[t - 14 .. t - 1]` plus day `t` itself for [evaluateForDay].
 */
class RetentionBaselineAlignmentUnitTest {

    @Test
    fun retentionCutoffPreservesFull14DayBaselineForTargetDay() {
        val config = BaselineConfig()
        val targetDay = 20_100L

        // Build a 20-day series [t - 19 .. t]:
        // - Days [t - 19 .. t - 15] are older than retention cutoff and should be pruned.
        // - Days [t - 14 .. t - 1] form a 14-day baseline: [10, 12, 14, ..., 36].
        //   Sorted (n = 14): median = (22 + 24) / 2 = 23.0;
        //   absDevs = [1, 1, 3, 3, 5, 5, 7, 7, 9, 9, 11, 11, 13, 13] -> MAD = (7 + 7) / 2 = 7.0;
        //   scaledMad = 1.4826 * 7.0 = 10.3782.
        // - Day t has observed = 44.0 -> delta = 21.0, robustZ = 21.0 / 10.3782 = 2.0234722784297855.
        val fullSeries = mutableMapOf<Long, Double?>()
        for (offset in 19L downTo 15L) {
            fullSeries[targetDay - offset] = 9_999.0
        }
        for (index in 0 until config.windowDays) {
            val day = targetDay - config.windowDays.toLong() + index.toLong()
            fullSeries[day] = 10.0 + (2.0 * index)
        }
        fullSeries[targetDay] = 44.0

        val cutoff = RetentionPolicy.retentionCutoffEpochDay(
            todayEpochDay = targetDay,
            windowDays = config.windowDays.toLong(),
        )
        val retainedSeries = fullSeries.filterKeys { epochDay -> epochDay >= cutoff }

        assertEquals(config.windowDays + 1, retainedSeries.size)
        assertTrue(retainedSeries.containsKey(targetDay - config.windowDays.toLong()))
        assertTrue(retainedSeries.containsKey(targetDay))

        val result = evaluateForDay(
            dailyValuesByEpochDay = retainedSeries,
            targetEpochDay = targetDay,
            config = config,
        )

        assertTrue("Expected Computed with full 14-day baseline, got $result", result is RobustZResult.Computed)
        val computed = result as RobustZResult.Computed
        assertEquals(14, computed.validSampleCount)
        assertEquals(23.0, computed.median, 1e-9)
        assertEquals(7.0, computed.mad, 1e-9)
        assertEquals(10.3782, computed.scaledMad, 1e-9)
        assertEquals(21.0, computed.delta, 1e-9)
        assertEquals(21.0 / 10.3782, computed.robustZ, 1e-9)
    }
}
