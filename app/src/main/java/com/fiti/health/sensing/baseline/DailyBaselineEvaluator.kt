package com.fiti.health.sensing.baseline

/**
 * Pure-Kotlin multi-feature daily baseline evaluator connecting per-feature median/MAD robust Z
 * evaluation, technical-silence baseline omission, daily `data_completeness`, and per-feature
 * `window_completeness` end to end (R2 Sections 4, 5, and 6; `docs/plan.md` Section 4.3).
 *
 * Scope & safety guarantees:
 * - Zero hardcoded feature names, channel counts, or clinical/distress thresholds.
 * - Zero Android/Room/SQLCipher dependencies (`kotlin.*` only).
 * - Structurally enforces strict `[targetEpochDay - windowDays .. targetEpochDay - 1]`
 *   self-exclusion for every feature independently.
 * - Excludes historical days flagged `isTechnicalSilence = true` from baseline windows without
 *   zero-imputation (R2 Section 5.3).
 *
 * Official Kotlin API source: https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/index.html
 */

/**
 * Single calendar day's raw passive-sensing feature readings keyed by caller-defined feature IDs.
 */
data class DailyFeatureSnapshot(
    val epochDay: Long,
    val features: Map<String, Double?>,
    val isTechnicalSilence: Boolean = false,
)

/**
 * Per-feature baseline evaluation output for a single target day.
 */
data class FeatureBaselineEvaluation(
    val featureKey: String,
    val result: RobustZResult,
    val validBaselineDays: Int,
    val windowCompleteness: Double,
)

/**
 * Complete end-to-end baseline evaluation for [targetEpochDay] across all [expectedFeatureKeys].
 */
data class DailyBaselineEvaluation(
    val targetEpochDay: Long,
    val isTargetTechnicalSilence: Boolean,
    val dataCompleteness: Double,
    val featureEvaluations: Map<String, FeatureBaselineEvaluation>,
)

/**
 * Evaluates all [expectedFeatureKeys] on [targetEpochDay] against the rolling historical window
 * `[targetEpochDay - config.windowDays .. targetEpochDay - 1]`.
 *
 * @throws IllegalArgumentException if [snapshots] contains duplicate `epochDay` entries.
 */
fun evaluateDailyBaseline(
    snapshots: Collection<DailyFeatureSnapshot>,
    targetEpochDay: Long,
    expectedFeatureKeys: Set<String>,
    config: BaselineConfig = BaselineConfig(),
): DailyBaselineEvaluation {
    val byDay = HashMap<Long, DailyFeatureSnapshot>(snapshots.size)
    for (snapshot in snapshots) {
        val previous = byDay.put(snapshot.epochDay, snapshot)
        require(previous == null) {
            "Duplicate DailyFeatureSnapshot for epochDay=${snapshot.epochDay}"
        }
    }

    val targetSnapshot = byDay[targetEpochDay]
    val dataCompleteness = if (targetSnapshot == null) {
        0.0
    } else {
        computeDataCompleteness(
            observedFeatures = targetSnapshot.features,
            expectedFeatureKeys = expectedFeatureKeys,
        )
    }

    val windowStart = targetEpochDay - config.windowDays.toLong()
    val evaluations = LinkedHashMap<String, FeatureBaselineEvaluation>(expectedFeatureKeys.size)

    for (featureKey in expectedFeatureKeys) {
        val history = ArrayList<Double?>(config.windowDays)
        var validBaselineDays = 0
        for (day in windowStart until targetEpochDay) {
            val daySnapshot = byDay[day]
            val historicalValue = if (daySnapshot == null || daySnapshot.isTechnicalSilence) {
                null
            } else {
                daySnapshot.features[featureKey]
            }
            if (historicalValue != null && historicalValue.isFinite()) {
                validBaselineDays++
            }
            history.add(historicalValue)
        }

        val observed = targetSnapshot?.features?.get(featureKey)
        val result = evaluateRobustZ(
            baselineHistory = history,
            observed = observed,
            config = config,
        )
        evaluations[featureKey] = FeatureBaselineEvaluation(
            featureKey = featureKey,
            result = result,
            validBaselineDays = validBaselineDays,
            windowCompleteness = computeWindowCompleteness(
                validDays = validBaselineDays,
                windowDays = config.windowDays,
            ),
        )
    }

    return DailyBaselineEvaluation(
        targetEpochDay = targetEpochDay,
        isTargetTechnicalSilence = targetSnapshot?.isTechnicalSilence ?: false,
        dataCompleteness = dataCompleteness,
        featureEvaluations = evaluations,
    )
}
