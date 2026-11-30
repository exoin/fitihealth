package com.fiti.health.sensing.mobility

import kotlin.math.ln
import kotlin.math.max

/**
 * Computes discrete Shannon entropy in nats (`H = -sum(p_i * ln(p_i))`) and normalized entropy
 * (`H_norm = if (k <= 1) 0.0 else H / ln(k)` clamped to `[0.0, 1.0]`) over strictly positive
 * [weights], where `k` is the count of strictly positive weights only.
 *
 * Rules:
 * - Zero weights (`0.0`) are ignored.
 * - Negative, `NaN`, or infinite weights return [EntropyResult.InvalidInput].
 * - Empty or all-zero weight collections return [EntropyResult.InsufficientData].
 *
 * Primary source: Shannon, C. E. (1948). "A Mathematical Theory of Communication."
 * *Bell System Technical Journal*, 27(3), 379–423,
 * https://doi.org/10.1002/j.1538-7305.1948.tb01338.x.
 * Official Kotlin math source: https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.math/ln.html
 */
fun computeShannonEntropy(
    weights: Collection<Double>,
): EntropyResult {
    val positiveWeights = ArrayList<Double>(weights.size)
    var totalWeight = 0.0

    for (weight in weights) {
        if (!weight.isFinite() || weight < 0.0) {
            return EntropyResult.InvalidInput(MobilityInvalidInputReason.INVALID_WEIGHT)
        }
        if (weight > 0.0) {
            positiveWeights.add(weight)
            totalWeight += weight
        }
    }

    if (positiveWeights.isEmpty()) {
        return EntropyResult.InsufficientData
    }
    if (!totalWeight.isFinite() || totalWeight <= 0.0) {
        return EntropyResult.InvalidInput(MobilityInvalidInputReason.NUMERIC_OVERFLOW)
    }

    val k = positiveWeights.size
    if (k == 1) {
        return EntropyResult.Computed(
            k = 1,
            entropyNats = 0.0,
            normalizedEntropy = 0.0,
        )
    }

    var entropyNats = 0.0
    for (weight in positiveWeights) {
        val probability = weight / totalWeight
        if (probability > 0.0) {
            entropyNats -= probability * ln(probability)
        }
    }

    if (!entropyNats.isFinite()) {
        return EntropyResult.InvalidInput(MobilityInvalidInputReason.NUMERIC_OVERFLOW)
    }

    val clampedEntropy = normalizeZero(max(0.0, entropyNats))
    val maxEntropy = ln(k.toDouble())
    val normalized = normalizeZero((clampedEntropy / maxEntropy).coerceIn(0.0, 1.0))

    if (!normalized.isFinite()) {
        return EntropyResult.InvalidInput(MobilityInvalidInputReason.NUMERIC_OVERFLOW)
    }

    return EntropyResult.Computed(
        k = k,
        entropyNats = clampedEntropy,
        normalizedEntropy = normalized,
    )
}

/**
 * Computes location entropy over weighted geographic points using deterministic leader clustering:
 * 1. Sort points ascending by `(latitudeDeg, longitudeDeg, weight)` for order independence.
 * 2. Each point joins the **nearest** existing leader whose Haversine distance is
 *    `<= config.clusterRadiusMeters` (ties broken in favor of the earlier leader); otherwise it
 *    starts a new leader. Leaders never move.
 * 3. Each cluster's weight is the sum of its member weights.
 * 4. Compute Shannon entropy ([computeShannonEntropy]) over the cluster weights.
 *
 * Methodological caveats:
 * - `MobilityConfig.DEFAULT_CLUSTER_RADIUS_METERS = 100.0` is an **`UNVERIFIED` hypothesis**;
 *   Android 12+ coarse location is much coarser, so Research Gate R5 determines the actual radius.
 * - Weights are generic positive doubles (visit counts or dwell time); sparse passive fixes bias
 *   both interpretations (`UNVERIFIED` pending R5/M7).
 * - Invalid coordinates or non-finite/non-positive weights return [LocationEntropyResult.InvalidInput]
 *   and are never dropped silently.
 * - No clinical or distress-detection interpretation is implied (`docs/plan.md` Section 4.6).
 */
fun computeLocationEntropy(
    points: List<WeightedGeoPoint>,
    config: MobilityConfig = MobilityConfig(),
): LocationEntropyResult {
    if (points.isEmpty()) {
        return LocationEntropyResult.InsufficientData
    }

    var totalWeight = 0.0
    for (entry in points) {
        val coordFailure = entry.point.validationFailureOrNull()
        if (coordFailure != null) {
            return LocationEntropyResult.InvalidInput(coordFailure)
        }
        val weight = entry.weight
        if (!weight.isFinite() || weight <= 0.0) {
            return LocationEntropyResult.InvalidInput(MobilityInvalidInputReason.INVALID_WEIGHT)
        }
        totalWeight += weight
    }
    if (!totalWeight.isFinite() || totalWeight <= 0.0) {
        return LocationEntropyResult.InvalidInput(MobilityInvalidInputReason.NUMERIC_OVERFLOW)
    }

    val sortedPoints = points.sortedWith(
        compareBy<WeightedGeoPoint>(
            { it.point.latitudeDeg },
            { it.point.longitudeDeg },
            { it.weight },
        ),
    )

    val clusters = ArrayList<LeaderCluster>()
    for (entry in sortedPoints) {
        var nearestIndex = -1
        var nearestDistance = Double.POSITIVE_INFINITY

        for (index in clusters.indices) {
            val distance = haversineDistanceMeters(
                a = entry.point,
                b = clusters[index].leader,
                earthRadiusMeters = config.earthRadiusMeters,
            )
            // Strict `< nearestDistance` preserves the earlier leader on exact distance ties.
            if (distance <= config.clusterRadiusMeters && distance < nearestDistance) {
                nearestDistance = distance
                nearestIndex = index
            }
        }

        if (nearestIndex >= 0) {
            val updatedWeight = clusters[nearestIndex].totalWeight + entry.weight
            if (!updatedWeight.isFinite()) {
                return LocationEntropyResult.InvalidInput(MobilityInvalidInputReason.NUMERIC_OVERFLOW)
            }
            clusters[nearestIndex].totalWeight = updatedWeight
        } else {
            clusters.add(
                LeaderCluster(
                    leader = entry.point,
                    totalWeight = entry.weight,
                ),
            )
        }
    }

    val clusterWeights = clusters.map { it.totalWeight }
    return when (val entropy = computeShannonEntropy(clusterWeights)) {
        is EntropyResult.InsufficientData -> LocationEntropyResult.InsufficientData
        is EntropyResult.InvalidInput -> LocationEntropyResult.InvalidInput(entropy.reason)
        is EntropyResult.Computed -> LocationEntropyResult.Computed(
            k = entropy.k,
            entropyNats = entropy.entropyNats,
            normalizedEntropy = entropy.normalizedEntropy,
            pointCount = points.size,
            totalWeight = totalWeight,
        )
    }
}

private class LeaderCluster(
    val leader: GeoPoint,
    var totalWeight: Double,
)
