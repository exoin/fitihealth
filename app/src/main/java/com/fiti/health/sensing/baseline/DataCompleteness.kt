package com.fiti.health.sensing.baseline

/**
 * Deterministic completeness ratio helpers implementing `docs/research/R2-median-mad-robust-z.md`
 * Section 5.
 *
 * Official Kotlin source: https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.ranges/coerce-in.html
 */

/**
 * Computes daily feature `data_completeness` strictly in `[0.0, 1.0]`.
 *
 * - Returns `0.0` when [expectedChannels] `<= 0` (never `NaN` or `±Infinity`).
 * - Clamps [observedChannels] to `0..expectedChannels` so out-of-bounds counts never escape `[0.0, 1.0]`.
 */
fun computeDataCompleteness(
    observedChannels: Int,
    expectedChannels: Int,
): Double {
    if (expectedChannels <= 0) return 0.0
    val clampedObserved = observedChannels.coerceIn(0, expectedChannels)
    return clampedObserved.toDouble() / expectedChannels.toDouble()
}

/**
 * Computes daily feature `data_completeness` directly from raw channel readings in
 * [observedFeatures] against [expectedFeatureKeys] (R2 Section 5.1).
 *
 * Only keys present in [expectedFeatureKeys] whose value is non-null and finite (`isFinite()`)
 * count as observed; `null`, `NaN`, `±Infinity`, and unexpected extra keys are excluded.
 * Returns `0.0` when [expectedFeatureKeys] is empty (never `NaN`).
 */
fun computeDataCompleteness(
    observedFeatures: Map<String, Double?>,
    expectedFeatureKeys: Set<String>,
): Double {
    if (expectedFeatureKeys.isEmpty()) return 0.0
    var validObserved = 0
    for (key in expectedFeatureKeys) {
        val value = observedFeatures[key]
        if (value != null && value.isFinite()) {
            validObserved++
        }
    }
    return computeDataCompleteness(
        observedChannels = validObserved,
        expectedChannels = expectedFeatureKeys.size,
    )
}

/**
 * Companion metric computing rolling baseline window coverage strictly in `[0.0, 1.0]`.
 *
 * - Returns `0.0` when [windowDays] `<= 0` (never `NaN` or `±Infinity`).
 * - Clamps [validDays] to `0..windowDays`.
 */
fun computeWindowCompleteness(
    validDays: Int,
    windowDays: Int = BaselineConfig.DEFAULT_WINDOW_DAYS,
): Double {
    if (windowDays <= 0) return 0.0
    val clampedValid = validDays.coerceIn(0, windowDays)
    return clampedValid.toDouble() / windowDays.toDouble()
}
