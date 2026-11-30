package com.fiti.health.sensing.baseline

/**
 * Configuration for the pure-Kotlin rolling median/MAD personal baseline engine.
 *
 * Defaults follow `docs/research/R2-median-mad-robust-z.md` Sections 2, 4, and 6:
 * - [windowDays] = `14`: preceding calendar days `[t - 14 .. t - 1]` (strictly excluding day `t`).
 * - [minValidSamples] = `7`: minimum finite baseline samples required (`docs/plan.md` M3; UNVERIFIED as a clinical optimum).
 * - [consistencyConstant] = `1.4826`: standard asymptotic normal scale factor for MAD (R2 Section 2.3).
 * - [zeroEpsilon] = `1e-12`: base IEEE-754 zero-dispersion tolerance factor, scaled by
 *   `max(1.0, abs(median))` so binary rounding dust at large magnitudes does not produce
 *   spurious extreme Z-scores (R2 Section 6.1).
 *
 * Official Kotlin API source: https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/require.html
 */
data class BaselineConfig(
    val windowDays: Int = DEFAULT_WINDOW_DAYS,
    val minValidSamples: Int = DEFAULT_MIN_VALID_SAMPLES,
    val consistencyConstant: Double = DEFAULT_CONSISTENCY_CONSTANT,
    val zeroEpsilon: Double = DEFAULT_ZERO_EPSILON,
) {
    init {
        require(windowDays > 0) { "windowDays must be > 0, was $windowDays" }
        require(minValidSamples in 1..windowDays) {
            "minValidSamples must be in 1..$windowDays, was $minValidSamples"
        }
        require(consistencyConstant.isFinite() && consistencyConstant > 0.0) {
            "consistencyConstant must be finite and > 0.0, was $consistencyConstant"
        }
        require(zeroEpsilon.isFinite() && zeroEpsilon >= 0.0) {
            "zeroEpsilon must be finite and >= 0.0, was $zeroEpsilon"
        }
    }

    companion object {
        const val DEFAULT_WINDOW_DAYS: Int = 14
        const val DEFAULT_MIN_VALID_SAMPLES: Int = 7
        const val DEFAULT_CONSISTENCY_CONSTANT: Double = 1.4826
        const val DEFAULT_ZERO_EPSILON: Double = 1e-12
    }
}
