package com.fiti.health.sensing.baseline

/**
 * Reason an evaluation could not produce a baseline result due to invalid or overflowing input.
 *
 * Specification: `docs/research/R2-median-mad-robust-z.md` Section 6.2 & 6.4.
 */
enum class InvalidInputReason {
    OBSERVED_NULL,
    OBSERVED_NON_FINITE,
    NUMERIC_OVERFLOW,
}

/**
 * Sealed result contract for median/MAD robust Z-score evaluation.
 *
 * Global invariant: no property on any variant ever holds `NaN` or `±Infinity`.
 * Robust Z-scores quantify statistical deviation from an individual's rolling baseline only and
 * do not represent a clinically validated distress measure (`docs/plan.md` Section 4.6).
 *
 * Specification: `docs/research/R2-median-mad-robust-z.md` Sections 3.3, 6.2, and 6.4.
 * Official Kotlin source: https://kotlinlang.org/docs/sealed-classes.html
 */
sealed interface RobustZResult {

    /**
     * Standard signed robust Z-score computed with non-zero scaled MAD
     * (`scaledMad > tolerance`, where `tolerance = config.zeroEpsilon * max(1.0, abs(median))`).
     */
    data class Computed(
        val median: Double,
        val mad: Double,
        val scaledMad: Double,
        val delta: Double,
        val robustZ: Double,
        val validSampleCount: Int,
    ) : RobustZResult

    /**
     * Zero-dispersion baseline (`scaledMad <= tolerance`) where today's observation matches the
     * baseline median within `tolerance = config.zeroEpsilon * max(1.0, abs(median))`.
     * Unambiguously represents zero deviation (`robustZ = 0.0`).
     */
    data class ZeroDispersionAtMedian(
        val median: Double,
        val observed: Double,
        val validSampleCount: Int,
    ) : RobustZResult {
        val robustZ: Double get() = 0.0
    }

    /**
     * Zero-dispersion baseline (`scaledMad <= tolerance`) where today's observation departs from
     * the constant baseline median (`abs(delta) > tolerance`, where
     * `tolerance = config.zeroEpsilon * max(1.0, abs(median))`). Preserves the signed [delta]
     * without fabricating a MeanAD-based or infinite Z-score.
     */
    data class ZeroDispersionDeviation(
        val median: Double,
        val observed: Double,
        val delta: Double,
        val validSampleCount: Int,
    ) : RobustZResult

    /**
     * Fewer than [requiredSampleCount] finite baseline samples were available in the rolling window
     * after omitting missing/null and non-finite entries without zero-imputation.
     */
    data class InsufficientBaseline(
        val validSampleCount: Int,
        val requiredSampleCount: Int,
    ) : RobustZResult

    /**
     * Target observation was missing/non-finite or intermediate IEEE-754 arithmetic overflowed.
     */
    data class InvalidInput(
        val reason: InvalidInputReason,
    ) : RobustZResult
}

/**
 * Returns a finite signed robust Z-score for [RobustZResult.Computed] and
 * [RobustZResult.ZeroDispersionAtMedian], or `null` for all other variants.
 */
fun RobustZResult.robustZOrNull(): Double? = when (this) {
    is RobustZResult.Computed -> robustZ
    is RobustZResult.ZeroDispersionAtMedian -> robustZ
    is RobustZResult.ZeroDispersionDeviation -> null
    is RobustZResult.InsufficientBaseline -> null
    is RobustZResult.InvalidInput -> null
}
