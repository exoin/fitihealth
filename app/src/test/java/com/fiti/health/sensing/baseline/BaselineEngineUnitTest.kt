package com.fiti.health.sensing.baseline

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.nextUp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BaselineEngineUnitTest {

    @Test
    fun workedExample1_oddBaselineNormalSpread_matchesHandCalculatedPositiveZ() {
        val baseline = listOf(42.0, 45.0, 48.0, 50.0, 52.0, 55.0, 58.0, 60.0, 64.0)

        val result = evaluateRobustZ(baselineHistory = baseline, observed = 75.0)

        assertTrue("Expected Computed, got $result", result is RobustZResult.Computed)
        val computed = result as RobustZResult.Computed
        assertEquals(52.0, computed.median, 1e-9)
        assertEquals(6.0, computed.mad, 1e-9)
        assertEquals(8.8956, computed.scaledMad, 1e-9)
        assertEquals(23.0, computed.delta, 1e-9)
        assertEquals(2.585547911327, computed.robustZ, 1e-9)
        assertEquals(2.585547911327, result.robustZOrNull()!!, 1e-9)
        assertEquals(9, computed.validSampleCount)
    }

    @Test
    fun workedExample2_evenBaselineWithExtremeOutlier_resistsOutlierAndMatchesNegativeZ() {
        val baseline = listOf(6.8, 7.0, 7.1, 7.2, 7.3, 7.5, 7.6, 7.8, 8.0, 22.0)

        val result = evaluateRobustZ(baselineHistory = baseline, observed = 5.4)

        assertTrue("Expected Computed, got $result", result is RobustZResult.Computed)
        val computed = result as RobustZResult.Computed
        assertEquals(7.4, computed.median, 1e-9)
        assertEquals(0.35, computed.mad, 1e-9)
        assertEquals(0.51891, computed.scaledMad, 1e-9)
        assertEquals(-2.0, computed.delta, 1e-9)
        assertEquals(-3.854232911295, computed.robustZ, 1e-9)
        assertEquals(-3.854232911295, result.robustZOrNull()!!, 1e-9)
        assertEquals(10, computed.validSampleCount)
    }

    @Test
    fun workedExample3_madZeroAtMedian_returnsZeroDispersionAtMedianWithZeroZ() {
        val baseline = listOf(0.0, 0.0, 0.0, 0.0, 0.0, 1.0, 2.0, 3.0)

        val result = evaluateRobustZ(baselineHistory = baseline, observed = 0.0)

        assertTrue("Expected ZeroDispersionAtMedian, got $result", result is RobustZResult.ZeroDispersionAtMedian)
        val zeroAtMedian = result as RobustZResult.ZeroDispersionAtMedian
        assertEquals(0.0, zeroAtMedian.median, 1e-12)
        assertEquals(0.0, zeroAtMedian.observed, 1e-12)
        assertEquals(0.0, zeroAtMedian.robustZ, 1e-12)
        assertEquals(0.0, result.robustZOrNull()!!, 1e-12)
        assertEquals(8, zeroAtMedian.validSampleCount)
    }

    @Test
    fun workedExample4_madZeroAwayFromMedian_returnsZeroDispersionDeviationWithoutInfinityOrNaN() {
        val baseline = listOf(0.0, 0.0, 0.0, 0.0, 0.0, 1.0, 2.0, 3.0)

        val result = evaluateRobustZ(baselineHistory = baseline, observed = 4.0)

        assertTrue("Expected ZeroDispersionDeviation, got $result", result is RobustZResult.ZeroDispersionDeviation)
        val deviation = result as RobustZResult.ZeroDispersionDeviation
        assertEquals(0.0, deviation.median, 1e-12)
        assertEquals(4.0, deviation.observed, 1e-12)
        assertEquals(4.0, deviation.delta, 1e-12)
        assertEquals(8, deviation.validSampleCount)
        assertNull(result.robustZOrNull())
    }

    @Test
    fun workedExample5_shortWindowSixValidOutOfFourteen_returnsInsufficientBaselineWithoutZeroImputation() {
        val raw14DayWindow = listOf(
            null, 40.0, null, 44.0, null, null, 46.0,
            48.0, null, 50.0, null, null, 52.0, null,
        )

        val result = evaluateRobustZ(baselineHistory = raw14DayWindow, observed = 65.0)

        assertEquals(
            RobustZResult.InsufficientBaseline(validSampleCount = 6, requiredSampleCount = 7),
            result,
        )
        assertNull(result.robustZOrNull())
    }

    @Test
    fun boundary_emptyBaseline_n0_returnsInsufficientBaseline() {
        val result = evaluateRobustZ(baselineHistory = emptyList(), observed = 10.0)

        assertEquals(
            RobustZResult.InsufficientBaseline(validSampleCount = 0, requiredSampleCount = 7),
            result,
        )
        assertNull(result.robustZOrNull())
    }

    @Test
    fun boundary_singleSample_n1_returnsInsufficientBaseline() {
        val result = evaluateRobustZ(baselineHistory = listOf(10.0), observed = 12.0)

        assertEquals(
            RobustZResult.InsufficientBaseline(validSampleCount = 1, requiredSampleCount = 7),
            result,
        )
        assertNull(result.robustZOrNull())
    }

    @Test
    fun boundary_sixVsSevenSamples_exactMinimumThreshold() {
        val sixSamples = listOf(10.0, 12.0, 14.0, 16.0, 18.0, 20.0)
        val sevenSamples = sixSamples + 22.0

        val underThreshold = evaluateRobustZ(baselineHistory = sixSamples, observed = 28.0)
        assertEquals(
            RobustZResult.InsufficientBaseline(validSampleCount = 6, requiredSampleCount = 7),
            underThreshold,
        )

        val atThreshold = evaluateRobustZ(baselineHistory = sevenSamples, observed = 28.0)
        assertTrue("Expected Computed at n=7, got $atThreshold", atThreshold is RobustZResult.Computed)
        val computed = atThreshold as RobustZResult.Computed
        // Sorted: [10, 12, 14, 16, 18, 20, 22] -> median = 16, absDevs = [0, 2, 2, 4, 4, 6, 6] -> MAD = 4.
        assertEquals(16.0, computed.median, 1e-9)
        assertEquals(4.0, computed.mad, 1e-9)
        assertEquals(1.4826 * 4.0, computed.scaledMad, 1e-9)
        assertEquals(12.0 / (1.4826 * 4.0), computed.robustZ, 1e-9)
        assertEquals(7, computed.validSampleCount)
    }

    @Test
    fun baselineOrderInvariance_shuffledInputProducesIdenticalResult() {
        val sortedEx1 = listOf(42.0, 45.0, 48.0, 50.0, 52.0, 55.0, 58.0, 60.0, 64.0)
        val shuffledEx1 = listOf(60.0, 42.0, 55.0, 48.0, 64.0, 50.0, 58.0, 45.0, 52.0)

        val sortedEx2 = listOf(6.8, 7.0, 7.1, 7.2, 7.3, 7.5, 7.6, 7.8, 8.0, 22.0)
        val shuffledEx2 = listOf(22.0, 7.3, 6.8, 7.8, 7.1, 8.0, 7.0, 7.6, 7.2, 7.5)

        assertEquals(
            evaluateRobustZ(sortedEx1, 75.0),
            evaluateRobustZ(shuffledEx1, 75.0),
        )
        assertEquals(
            evaluateRobustZ(sortedEx2, 5.4),
            evaluateRobustZ(shuffledEx2, 5.4),
        )
    }

    @Test
    fun selfExclusion_targetDayExcludedFromRolling14DayWindow() {
        val targetDay = 20_100L
        val baselineValues = listOf(42.0, 45.0, 48.0, 50.0, 52.0, 55.0, 58.0, 60.0, 64.0)
        val dailyMap = mutableMapOf<Long, Double?>()

        // Out-of-window older day (t - 15) must be ignored.
        dailyMap[targetDay - 15L] = 99_999.0
        // Populate 9 valid days strictly inside [t - 14 .. t - 1].
        baselineValues.forEachIndexed { index, value ->
            dailyMap[targetDay - 14L + index.toLong()] = value
        }
        // Extreme target day value on day t must NOT contaminate its own baseline.
        dailyMap[targetDay] = 10_000.0
        // Future day (t + 1) must be ignored.
        dailyMap[targetDay + 1L] = -99_999.0

        val result = evaluateForDay(dailyValuesByEpochDay = dailyMap, targetEpochDay = targetDay)

        assertTrue("Expected Computed, got $result", result is RobustZResult.Computed)
        val computed = result as RobustZResult.Computed
        assertEquals(52.0, computed.median, 1e-9)
        assertEquals(6.0, computed.mad, 1e-9)
        assertEquals(9, computed.validSampleCount)
        assertEquals(10_000.0 - 52.0, computed.delta, 1e-9)
        assertEquals((10_000.0 - 52.0) / (1.4826 * 6.0), computed.robustZ, 1e-9)
    }

    @Test
    fun signedSymmetry_positiveAndNegativeEquidistantObservationsHaveOppositeSigns() {
        val baseline = listOf(42.0, 45.0, 48.0, 50.0, 52.0, 55.0, 58.0, 60.0, 64.0) // median = 52.0
        val offset = 15.0

        val positive = evaluateRobustZ(baseline, 52.0 + offset) as RobustZResult.Computed
        val negative = evaluateRobustZ(baseline, 52.0 - offset) as RobustZResult.Computed

        assertTrue(positive.robustZ > 0.0)
        assertTrue(negative.robustZ < 0.0)
        assertEquals(positive.robustZ, -negative.robustZ, 1e-12)
    }

    @Test
    fun nonFiniteObserved_nullNaNPosInfNegInf_returnsInvalidInput() {
        val baseline = listOf(42.0, 45.0, 48.0, 50.0, 52.0, 55.0, 58.0, 60.0, 64.0)

        assertEquals(
            RobustZResult.InvalidInput(InvalidInputReason.OBSERVED_NULL),
            evaluateRobustZ(baseline, null),
        )
        assertEquals(
            RobustZResult.InvalidInput(InvalidInputReason.OBSERVED_NON_FINITE),
            evaluateRobustZ(baseline, Double.NaN),
        )
        assertEquals(
            RobustZResult.InvalidInput(InvalidInputReason.OBSERVED_NON_FINITE),
            evaluateRobustZ(baseline, Double.POSITIVE_INFINITY),
        )
        assertEquals(
            RobustZResult.InvalidInput(InvalidInputReason.OBSERVED_NON_FINITE),
            evaluateRobustZ(baseline, Double.NEGATIVE_INFINITY),
        )
        assertNull(evaluateRobustZ(baseline, Double.NaN).robustZOrNull())
    }

    @Test
    fun nonFiniteBaselineEntries_filteredOutBeforeCountingAndSorting() {
        val sufficientAfterFilter = listOf(
            Double.NaN, 42.0, Double.POSITIVE_INFINITY, 45.0, 48.0, 50.0,
            Double.NEGATIVE_INFINITY, 52.0, 55.0, 58.0, 60.0, 64.0, null,
        )
        val computed = evaluateRobustZ(sufficientAfterFilter, 75.0)
        assertTrue("Expected Computed, got $computed", computed is RobustZResult.Computed)
        assertEquals(9, (computed as RobustZResult.Computed).validSampleCount)
        assertEquals(2.585547911327, computed.robustZ, 1e-9)

        val insufficientAfterFilter = listOf(
            42.0, 45.0, 48.0, 50.0, 52.0, 55.0,
            Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, null,
        )
        val insufficient = evaluateRobustZ(insufficientAfterFilter, 75.0)
        assertEquals(
            RobustZResult.InsufficientBaseline(validSampleCount = 6, requiredSampleCount = 7),
            insufficient,
        )
    }

    @Test
    fun ieee754FloatingPointDust_constantBaselineWithRoundingError_treatedAsZeroDispersion() {
        val dustyConstant = listOf(
            0.3, 0.3, 0.3, 0.3,
            0.1 + 0.2, 0.1 + 0.2, 0.1 + 0.2, 0.1 + 0.2,
        )

        val awayResult = evaluateRobustZ(dustyConstant, observed = 0.5)
        assertTrue("Expected ZeroDispersionDeviation, got $awayResult", awayResult is RobustZResult.ZeroDispersionDeviation)
        val deviation = awayResult as RobustZResult.ZeroDispersionDeviation
        assertEquals(0.2, deviation.delta, 1e-12)
        assertNull(awayResult.robustZOrNull())

        val atMedianResult = evaluateRobustZ(dustyConstant, observed = 0.3)
        assertTrue("Expected ZeroDispersionAtMedian, got $atMedianResult", atMedianResult is RobustZResult.ZeroDispersionAtMedian)
        assertEquals(0.0, atMedianResult.robustZOrNull()!!, 1e-12)
    }

    @Test
    fun numericOverflowGuard_extremeFiniteInputsReturnInvalidInputInsteadOfInfinity() {
        // MAD = 1e-10 (above zeroEpsilon = 1e-12), while observed - median = Double.MAX_VALUE -> division overflows to +Infinity.
        val tinySpreadBaseline = listOf(
            -1e-10, -1e-10, -1e-10, 0.0, 1e-10, 1e-10, 1e-10,
        )

        val divisionOverflow = evaluateRobustZ(tinySpreadBaseline, observed = Double.MAX_VALUE)
        assertEquals(
            RobustZResult.InvalidInput(InvalidInputReason.NUMERIC_OVERFLOW),
            divisionOverflow,
        )
        assertNull(divisionOverflow.robustZOrNull())

        // Extreme opposite-sign values whose subtraction overflows Double.MAX_VALUE.
        val deltaOverflowBaseline = listOf(
            -1e308, -1e308, -1e308, -1e308, -1e308, -1e308, -1e308,
        )
        val deltaOverflow = evaluateRobustZ(deltaOverflowBaseline, observed = 1e308)
        assertEquals(
            RobustZResult.InvalidInput(InvalidInputReason.NUMERIC_OVERFLOW),
            deltaOverflow,
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun baselineConfig_rejectsZeroWindowDays() {
        BaselineConfig(windowDays = 0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun baselineConfig_rejectsMinValidSamplesExceedingWindowDays() {
        BaselineConfig(windowDays = 7, minValidSamples = 8)
    }

    @Test(expected = IllegalArgumentException::class)
    fun baselineConfig_rejectsNonPositiveOrNonFiniteConsistencyConstant() {
        BaselineConfig(consistencyConstant = 0.0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun baselineConfig_rejectsNaNConsistencyConstant() {
        BaselineConfig(consistencyConstant = Double.NaN)
    }

    @Test(expected = IllegalArgumentException::class)
    fun baselineConfig_rejectsNegativeZeroEpsilon() {
        BaselineConfig(zeroEpsilon = -1e-12)
    }

    @Test
    fun customBaselineConfig_overridesWindowMinSamplesConstantAndEpsilonWithoutHardcoding() {
        val customConfig = BaselineConfig(
            windowDays = 10,
            minValidSamples = 5,
            consistencyConstant = 1.482602218505602,
            zeroEpsilon = 1e-6,
        )
        val targetDay = 20_500L
        val dailyMap = mutableMapOf<Long, Double?>()
        // Day t - 11 is outside the custom 10-day window and must be excluded.
        dailyMap[targetDay - 11L] = 50_000.0
        // 5 valid samples inside [t - 10 .. t - 1]: [10, 12, 14, 16, 18] -> median = 14, MAD = 2.
        listOf(10.0, 12.0, 14.0, 16.0, 18.0).forEachIndexed { idx, value ->
            dailyMap[targetDay - 10L + idx.toLong()] = value
        }
        dailyMap[targetDay] = 20.0

        val result = evaluateForDay(dailyMap, targetDay, customConfig)
        assertTrue("Expected Computed with custom minValidSamples=5, got $result", result is RobustZResult.Computed)
        val computed = result as RobustZResult.Computed
        assertEquals(5, computed.validSampleCount)
        assertEquals(14.0, computed.median, 1e-12)
        assertEquals(2.0, computed.mad, 1e-12)
        val expectedScaledMad = 1.482602218505602 * 2.0
        assertEquals(expectedScaledMad, computed.scaledMad, 1e-12)
        assertEquals(6.0 / expectedScaledMad, computed.robustZ, 1e-12)

        // Verify custom zeroEpsilon = 1e-6 treats scaledMad ~ 1.4826e-7 as zero dispersion.
        val nearZeroBaseline = listOf(1.0, 1.0, 1.0, 1.0 - 1e-7, 1.0 + 1e-7)
        val zeroDisp = evaluateRobustZ(nearZeroBaseline, observed = 2.0, config = customConfig)
        assertTrue("Expected ZeroDispersionDeviation under custom zeroEpsilon, got $zeroDisp", zeroDisp is RobustZResult.ZeroDispersionDeviation)
    }

    @Test
    fun evaluateForDay_missingTargetDayReturnsObservedNull() {
        val targetDay = 20_200L
        val dailyMap = (1L..14L).associate { offset -> (targetDay - offset) to (50.0 + offset) }

        val result = evaluateForDay(dailyMap, targetDay)

        assertEquals(RobustZResult.InvalidInput(InvalidInputReason.OBSERVED_NULL), result)
    }

    @Test
    fun scaleAwareTolerance_oneUlpDustAt3e5_classifiedAsZeroDispersionAtAndAwayFromMedian() {
        val base = 3.0e5
        val oneUlpAbove = base.nextUp()
        // 8 entries around 3.0e5 differing only by 1 ULP (~5.82e-11).
        val oneUlpBaseline = listOf(
            base, base, base, base,
            oneUlpAbove, oneUlpAbove, oneUlpAbove, oneUlpAbove,
        )

        val atMedian = evaluateRobustZ(baselineHistory = oneUlpBaseline, observed = base)
        assertFalse("1-ULP dust at median must not return Computed", atMedian is RobustZResult.Computed)
        assertTrue("Expected ZeroDispersionAtMedian, got $atMedian", atMedian is RobustZResult.ZeroDispersionAtMedian)
        assertEquals(0.0, atMedian.robustZOrNull()!!, 1e-12)

        val awayFromMedian = evaluateRobustZ(baselineHistory = oneUlpBaseline, observed = base + 10.0)
        assertFalse("1-ULP dust away from median must not return Computed", awayFromMedian is RobustZResult.Computed)
        assertTrue("Expected ZeroDispersionDeviation, got $awayFromMedian", awayFromMedian is RobustZResult.ZeroDispersionDeviation)
        val deviation = awayFromMedian as RobustZResult.ZeroDispersionDeviation
        assertEquals(base, deviation.median, 1e-9)
        assertEquals(10.0, deviation.delta, 1e-9)
        assertNull(awayFromMedian.robustZOrNull())
    }

    @Test
    fun scaleAwareTolerance_genuineSpreadAt3e5_stillComputesExactRobustZ() {
        // Genuine spread at magnitude ~3.0e5 (entries differing by 1.0 or more):
        // median = 300_005.0, absDevs = [1, 1, 3, 3, 4, 4, 5, 5], MAD = 3.5, scaledMad = 5.1891.
        val baseline = listOf(
            300_000.0, 300_001.0, 300_002.0, 300_004.0,
            300_006.0, 300_008.0, 300_009.0, 300_010.0,
        )

        val result = evaluateRobustZ(baselineHistory = baseline, observed = 300_020.0)

        assertTrue("Expected Computed for genuine spread at 3.0e5, got $result", result is RobustZResult.Computed)
        val computed = result as RobustZResult.Computed
        assertEquals(300_005.0, computed.median, 1e-9)
        assertEquals(3.5, computed.mad, 1e-9)
        assertEquals(5.1891, computed.scaledMad, 1e-9)
        assertEquals(15.0, computed.delta, 1e-9)
        assertEquals(2.890674683471, computed.robustZ, 1e-9)
        assertEquals(8, computed.validSampleCount)
    }

    @Test
    fun scaleAwareTolerance_explicitlyShowsOldAbsoluteRuleMisclassifiedOneUlpDustAt3e5() {
        val config = BaselineConfig()
        val base = 3.0e5
        val oneUlpAbove = base.nextUp()
        val oneUlpBaseline = listOf(
            base, base, base, base,
            oneUlpAbove, oneUlpAbove, oneUlpAbove, oneUlpAbove,
        )
        val sorted = oneUlpBaseline.sorted()
        val median = computeMedianOfSorted(sorted)
        val absDevs = sorted.map { abs(it - median) }.sorted()
        val mad = computeMedianOfSorted(absDevs)
        val scaledMad = config.consistencyConstant * mad

        // Old absolute rule: scaledMad (~4.315e-11) > config.zeroEpsilon (1e-12), so it failed
        // to detect zero dispersion and would emit a spurious Z (~2.32e11) for delta = 10.0.
        val oldAbsoluteIsZeroDispersion = scaledMad <= config.zeroEpsilon
        assertFalse(
            "Old absolute epsilon (1e-12) misclassified 1-ULP dust at 3.0e5 as non-zero dispersion (scaledMad=$scaledMad)",
            oldAbsoluteIsZeroDispersion,
        )
        val spuriousOldZ = (base + 10.0 - median) / scaledMad
        assertTrue("Spurious Z under old rule exceeded 1e11, was $spuriousOldZ", spuriousOldZ > 1e11)

        // New scale-aware rule: tolerance = zeroEpsilon * max(1.0, abs(median)) = 3.0e-7.
        val scaleAwareTolerance = config.zeroEpsilon * max(1.0, abs(median))
        assertTrue(
            "Scale-aware tolerance ($scaleAwareTolerance) must classify scaledMad ($scaledMad) as zero dispersion",
            scaledMad <= scaleAwareTolerance,
        )

        // Confirm the live engine uses the scale-aware rule and does not return Computed.
        val liveResult = evaluateRobustZ(baselineHistory = oneUlpBaseline, observed = base + 10.0, config = config)
        assertTrue("Expected ZeroDispersionDeviation, got $liveResult", liveResult is RobustZResult.ZeroDispersionDeviation)
    }
}
