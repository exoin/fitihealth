package com.fiti.health.sensing.baseline

import kotlin.math.abs
import kotlin.math.max

/**
 * Pure-Kotlin median/MAD personal baseline engine implementing
 * `docs/research/R2-median-mad-robust-z.md`.
 *
 * Scope & safety guarantees:
 * - Zero Android/Room/SQLCipher dependencies (`kotlin.*` only).
 * - Never zero-imputes missing (`null`) or non-finite baseline entries.
 * - Uses magnitude-scaled zero-dispersion tolerance `config.zeroEpsilon * max(1.0, abs(median))`
 *   (R2 Section 6.1).
 * - Never returns `NaN` or `±Infinity`.
 * - Contains no clinical or distress-detection thresholds (`docs/plan.md` Section 4.6).
 *
 * Official Kotlin sources:
 * - https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/is-finite.html
 * - https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.math/abs.html
 * - https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.math/max.html
 * - https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/sorted.html
 */

/**
 * Evaluates a signed median/MAD robust Z-score for [observed] (`x_t`) against [baselineHistory].
 *
 * Caller is responsible for excluding day `t` from [baselineHistory]; prefer [evaluateForDay]
 * when working with epoch-day keyed maps so strict `[t - windowDays .. t - 1]` self-exclusion
 * is enforced structurally.
 */
fun evaluateRobustZ(
    baselineHistory: List<Double?>,
    observed: Double?,
    config: BaselineConfig = BaselineConfig(),
): RobustZResult {
    if (observed == null) {
        return RobustZResult.InvalidInput(InvalidInputReason.OBSERVED_NULL)
    }
    if (!observed.isFinite()) {
        return RobustZResult.InvalidInput(InvalidInputReason.OBSERVED_NON_FINITE)
    }

    val validSamples = baselineHistory.mapNotNull { value ->
        if (value != null && value.isFinite()) value else null
    }
    val validCount = validSamples.size
    if (validCount < config.minValidSamples) {
        return RobustZResult.InsufficientBaseline(
            validSampleCount = validCount,
            requiredSampleCount = config.minValidSamples,
        )
    }

    val sortedValues = validSamples.sorted()
    val median = computeMedianOfSorted(sortedValues)
    if (!median.isFinite()) {
        return RobustZResult.InvalidInput(InvalidInputReason.NUMERIC_OVERFLOW)
    }

    val absDeviations = ArrayList<Double>(validCount)
    for (value in sortedValues) {
        val dev = abs(value - median)
        if (!dev.isFinite()) {
            return RobustZResult.InvalidInput(InvalidInputReason.NUMERIC_OVERFLOW)
        }
        absDeviations.add(dev)
    }
    absDeviations.sort()

    val mad = computeMedianOfSorted(absDeviations)
    val scaledMad = config.consistencyConstant * mad
    val rawDelta = observed - median

    if (!mad.isFinite() || !scaledMad.isFinite() || !rawDelta.isFinite()) {
        return RobustZResult.InvalidInput(InvalidInputReason.NUMERIC_OVERFLOW)
    }

    val delta = normalizeSignedZero(rawDelta)
    val normalizedMedian = normalizeSignedZero(median)
    val normalizedObserved = normalizeSignedZero(observed)

    val tolerance = config.zeroEpsilon * max(1.0, abs(median))
    if (!tolerance.isFinite()) {
        return RobustZResult.InvalidInput(InvalidInputReason.NUMERIC_OVERFLOW)
    }

    if (scaledMad <= tolerance) {
        return if (abs(delta) <= tolerance) {
            RobustZResult.ZeroDispersionAtMedian(
                median = normalizedMedian,
                observed = normalizedObserved,
                validSampleCount = validCount,
            )
        } else {
            RobustZResult.ZeroDispersionDeviation(
                median = normalizedMedian,
                observed = normalizedObserved,
                delta = delta,
                validSampleCount = validCount,
            )
        }
    }

    val rawRobustZ = delta / scaledMad
    if (!rawRobustZ.isFinite()) {
        return RobustZResult.InvalidInput(InvalidInputReason.NUMERIC_OVERFLOW)
    }

    return RobustZResult.Computed(
        median = normalizedMedian,
        mad = normalizeSignedZero(mad),
        scaledMad = normalizeSignedZero(scaledMad),
        delta = delta,
        robustZ = normalizeSignedZero(rawRobustZ),
        validSampleCount = validCount,
    )
}

/**
 * Evaluates a signed median/MAD robust Z-score for [targetEpochDay] (`day t`) against the strictly
 * historical rolling window `[targetEpochDay - config.windowDays .. targetEpochDay - 1]`.
 *
 * [targetEpochDay] is structurally excluded from its own baseline window to prevent
 * self-contamination/masking (R2 Section 4.2), and [targetEpochDay] matches M2's
 * `DailyFeatureEntity.epochDay: Long` key without importing Room.
 */
fun evaluateForDay(
    dailyValuesByEpochDay: Map<Long, Double?>,
    targetEpochDay: Long,
    config: BaselineConfig = BaselineConfig(),
): RobustZResult {
    val windowStart = targetEpochDay - config.windowDays.toLong()
    val baselineHistory = ArrayList<Double?>(config.windowDays)
    for (day in windowStart until targetEpochDay) {
        baselineHistory.add(dailyValuesByEpochDay[day])
    }
    return evaluateRobustZ(
        baselineHistory = baselineHistory,
        observed = dailyValuesByEpochDay[targetEpochDay],
        config = config,
    )
}

/**
 * Exact textbook sample median of a non-empty pre-sorted list of finite doubles (R2 Section 1.1).
 *
 * Uses overflow-safe midpoint `low + (high - low) / 2.0`, falling back to `(low / 2.0) + (high / 2.0)`
 * only when `high - low` overflows IEEE-754 `Double` on opposite-sign extreme magnitudes.
 */
internal fun computeMedianOfSorted(sorted: List<Double>): Double {
    require(sorted.isNotEmpty()) { "Cannot compute median of an empty list" }
    val size = sorted.size
    val mid = size / 2
    if (size % 2 == 1) {
        return sorted[mid]
    }
    val low = sorted[mid - 1]
    val high = sorted[mid]
    val halfDiff = (high - low) / 2.0
    return if (halfDiff.isFinite()) {
        low + halfDiff
    } else {
        (low / 2.0) + (high / 2.0)
    }
}

private fun normalizeSignedZero(value: Double): Double = if (value == 0.0) 0.0 else value
