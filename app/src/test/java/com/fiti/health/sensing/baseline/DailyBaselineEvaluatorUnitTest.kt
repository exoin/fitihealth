package com.fiti.health.sensing.baseline

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyBaselineEvaluatorUnitTest {

    @Test
    fun endToEndMultiFeatureRollingTimeline_handlesOutliersMadZeroTechnicalSilenceAndPartialDays() {
        val targetDay = 20_300L
        val expectedFeatures = setOf(
            "screen_unlocks",
            "sleep_hours",
            "late_night_unlocks",
            "sparse_feature",
        )

        val snapshots = mutableListOf<DailyFeatureSnapshot>()

        // Day t - 15 (outside 14-day window): extreme values must be ignored completely.
        snapshots += DailyFeatureSnapshot(
            epochDay = targetDay - 15L,
            features = mapOf(
                "screen_unlocks" to 999_999.0,
                "sleep_hours" to 999_999.0,
                "late_night_unlocks" to 999_999.0,
                "sparse_feature" to 999_999.0,
            ),
        )

        // Populate 14 historical days [t - 14 .. t - 1]:
        // - 2 full technical-silence days (t - 14, t - 13) carrying stale 0.0 values that MUST be omitted.
        // - Remaining 12 days include per-feature values matching R2 Examples 1..5 patterns.
        snapshots += DailyFeatureSnapshot(
            epochDay = targetDay - 14L,
            features = mapOf(
                "screen_unlocks" to 0.0,
                "sleep_hours" to 0.0,
                "late_night_unlocks" to 0.0,
                "sparse_feature" to 0.0,
            ),
            isTechnicalSilence = true,
        )
        snapshots += DailyFeatureSnapshot(
            epochDay = targetDay - 13L,
            features = mapOf(
                "screen_unlocks" to 0.0,
                "sleep_hours" to 0.0,
                "late_night_unlocks" to 0.0,
                "sparse_feature" to 0.0,
            ),
            isTechnicalSilence = true,
        )

        // 12 non-silent historical days [t - 12 .. t - 1]:
        // screen_unlocks: 9 valid values (Ex 1) + 2 nulls + 1 NaN -> n = 9
        val screenSeries = listOf(42.0, 45.0, null, 48.0, 50.0, 52.0, Double.NaN, 55.0, 58.0, null, 60.0, 64.0)
        // sleep_hours: 10 valid values (Ex 2 with 22.0 outlier) + 2 nulls -> n = 10
        val sleepSeries = listOf(6.8, 7.0, 7.1, 7.2, null, 7.3, 7.5, 7.6, null, 7.8, 8.0, 22.0)
        // late_night_unlocks: 8 valid values (Ex 4 MAD=0) + 4 nulls -> n = 8
        val lateNightSeries = listOf(0.0, null, 0.0, 0.0, null, 0.0, 0.0, null, 1.0, 2.0, null, 3.0)
        // sparse_feature: only 6 valid values (Ex 5 n=6 < 7) + 6 nulls -> n = 6
        val sparseSeries = listOf(40.0, null, 44.0, null, 46.0, null, 48.0, null, 50.0, null, 52.0, null)

        for (i in 0 until 12) {
            snapshots += DailyFeatureSnapshot(
                epochDay = targetDay - 12L + i.toLong(),
                features = mapOf(
                    "screen_unlocks" to screenSeries[i],
                    "sleep_hours" to sleepSeries[i],
                    "late_night_unlocks" to lateNightSeries[i],
                    "sparse_feature" to sparseSeries[i],
                ),
            )
        }

        // Target day t: 3 of 4 channels valid finite, sparse_feature is NaN (corrupt reading) -> data_completeness = 0.75.
        snapshots += DailyFeatureSnapshot(
            epochDay = targetDay,
            features = mapOf(
                "screen_unlocks" to 75.0,
                "sleep_hours" to 5.4,
                "late_night_unlocks" to 4.0,
                "sparse_feature" to Double.NaN,
            ),
        )

        // Future day t + 1 must be ignored.
        snapshots += DailyFeatureSnapshot(
            epochDay = targetDay + 1L,
            features = mapOf("screen_unlocks" to -500.0),
        )

        val evaluation = evaluateDailyBaseline(
            snapshots = snapshots,
            targetEpochDay = targetDay,
            expectedFeatureKeys = expectedFeatures,
        )

        assertEquals(targetDay, evaluation.targetEpochDay)
        assertFalse(evaluation.isTargetTechnicalSilence)
        assertEquals(0.75, evaluation.dataCompleteness, 1e-12)
        assertEquals(4, evaluation.featureEvaluations.size)

        // 1. screen_unlocks -> matches Example 1 exactly (technical-silence 0.0 days were omitted!).
        val screenEval = evaluation.featureEvaluations.getValue("screen_unlocks")
        assertEquals(9, screenEval.validBaselineDays)
        assertEquals(9.0 / 14.0, screenEval.windowCompleteness, 1e-9)
        val screenResult = screenEval.result as RobustZResult.Computed
        assertEquals(52.0, screenResult.median, 1e-9)
        assertEquals(6.0, screenResult.mad, 1e-9)
        assertEquals(2.585547911327, screenResult.robustZ, 1e-9)

        // 2. sleep_hours -> matches Example 2 exactly.
        val sleepEval = evaluation.featureEvaluations.getValue("sleep_hours")
        assertEquals(10, sleepEval.validBaselineDays)
        assertEquals(10.0 / 14.0, sleepEval.windowCompleteness, 1e-9)
        val sleepResult = sleepEval.result as RobustZResult.Computed
        assertEquals(7.4, sleepResult.median, 1e-9)
        assertEquals(0.35, sleepResult.mad, 1e-9)
        assertEquals(-3.854232911295, sleepResult.robustZ, 1e-9)

        // 3. late_night_unlocks -> matches Example 4 (MAD=0, x_t != median -> ZeroDispersionDeviation).
        val lateNightEval = evaluation.featureEvaluations.getValue("late_night_unlocks")
        assertEquals(8, lateNightEval.validBaselineDays)
        assertEquals(8.0 / 14.0, lateNightEval.windowCompleteness, 1e-9)
        val lateNightResult = lateNightEval.result as RobustZResult.ZeroDispersionDeviation
        assertEquals(4.0, lateNightResult.delta, 1e-12)
        assertNull(lateNightResult.robustZOrNull())

        // 4. sparse_feature -> observed is NaN -> InvalidInput(OBSERVED_NON_FINITE), windowCompleteness still exact (6/14).
        val sparseEval = evaluation.featureEvaluations.getValue("sparse_feature")
        assertEquals(6, sparseEval.validBaselineDays)
        assertEquals(0.428571429, sparseEval.windowCompleteness, 1e-9)
        assertEquals(
            RobustZResult.InvalidInput(InvalidInputReason.OBSERVED_NON_FINITE),
            sparseEval.result,
        )
    }

    @Test
    fun missingTargetSnapshot_reportsZeroCompletenessAndObservedNullPerFeature() {
        val targetDay = 20_400L
        val snapshots = (1L..10L).map { offset ->
            DailyFeatureSnapshot(
                epochDay = targetDay - offset,
                features = mapOf("screen_unlocks" to (40.0 + offset)),
            )
        }

        val evaluation = evaluateDailyBaseline(
            snapshots = snapshots,
            targetEpochDay = targetDay,
            expectedFeatureKeys = setOf("screen_unlocks"),
        )

        assertFalse(evaluation.isTargetTechnicalSilence)
        assertEquals(0.0, evaluation.dataCompleteness, 1e-12)
        val screenEval = evaluation.featureEvaluations.getValue("screen_unlocks")
        assertEquals(10, screenEval.validBaselineDays)
        assertEquals(10.0 / 14.0, screenEval.windowCompleteness, 1e-9)
        assertEquals(RobustZResult.InvalidInput(InvalidInputReason.OBSERVED_NULL), screenEval.result)
    }

    @Test
    fun emptyExpectedFeatures_returnsZeroCompletenessWithoutNaN() {
        val evaluation = evaluateDailyBaseline(
            snapshots = listOf(DailyFeatureSnapshot(epochDay = 20_000L, features = mapOf("a" to 1.0))),
            targetEpochDay = 20_000L,
            expectedFeatureKeys = emptySet(),
        )

        assertTrue(evaluation.dataCompleteness.isFinite())
        assertEquals(0.0, evaluation.dataCompleteness, 1e-12)
        assertTrue(evaluation.featureEvaluations.isEmpty())
    }

    @Test(expected = IllegalArgumentException::class)
    fun duplicateEpochDaySnapshots_areRejected() {
        val dupes = listOf(
            DailyFeatureSnapshot(epochDay = 20_000L, features = mapOf("a" to 1.0)),
            DailyFeatureSnapshot(epochDay = 20_000L, features = mapOf("a" to 2.0)),
        )
        evaluateDailyBaseline(
            snapshots = dupes,
            targetEpochDay = 20_001L,
            expectedFeatureKeys = setOf("a"),
        )
    }
}
