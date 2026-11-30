package com.fiti.health.sensing.mobility

import kotlin.math.sqrt

/**
 * Computes weighted radius of gyration in meters:
 * `r_g = sqrt(sum(w_i * d(p_i, centroid)^2) / sum(w_i))`
 * where `centroid` is the 3D unit-vector spherical centroid ([computeSphericalCentroid]) and
 * `d` is great-circle Haversine distance ([haversineDistanceMeters]).
 *
 * Primary source for radius of gyration in human mobility:
 * González, M. C., Hidalgo, C. A., & Barabási, A.-L. (2008). "Understanding individual human
 * mobility patterns." *Nature*, 453, 779–782, https://doi.org/10.1038/nature06958.
 *
 * Methodological notes:
 * - The spherical 3D unit-vector centroid used here is a documented definition, not the point
 *   minimizing squared geodesic distance, and is not claimed identical to González et al.'s
 *   planar formulation (`UNVERIFIED`).
 * - Weights are generic positive doubles (visit counts or dwell time); sparse passive fixes bias
 *   both interpretations (`UNVERIFIED` pending R5/M7).
 * - Invalid coordinates or non-finite/non-positive weights return [RadiusOfGyrationResult.InvalidInput]
 *   and are never dropped silently.
 * - Single-point (`N = 1`) and all-identical-coordinate inputs return `0.0 m`.
 * - No clinical or distress-detection interpretation is attached (`docs/plan.md` Section 4.6).
 *
 * Official Kotlin math source: https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.math/sqrt.html
 */
fun computeRadiusOfGyration(
    points: List<WeightedGeoPoint>,
    config: MobilityConfig = MobilityConfig(),
): RadiusOfGyrationResult {
    if (points.isEmpty()) {
        return RadiusOfGyrationResult.InsufficientData
    }

    val centroidResult = computeSphericalCentroid(points)
    val centroid = when (centroidResult) {
        is SphericalCentroidResult.InsufficientData -> return RadiusOfGyrationResult.InsufficientData
        is SphericalCentroidResult.InvalidInput -> return RadiusOfGyrationResult.InvalidInput(centroidResult.reason)
        is SphericalCentroidResult.Computed -> centroidResult.centroid
    }

    var totalWeight = 0.0
    for (entry in points) {
        totalWeight += entry.weight
    }
    if (!totalWeight.isFinite() || totalWeight <= 0.0) {
        return RadiusOfGyrationResult.InvalidInput(MobilityInvalidInputReason.NUMERIC_OVERFLOW)
    }

    val firstPoint = points[0].point
    if (points.size == 1 || points.all { it.point == firstPoint }) {
        return RadiusOfGyrationResult.Computed(
            radiusOfGyrationMeters = 0.0,
            centroid = firstPoint,
            pointCount = points.size,
            totalWeight = totalWeight,
        )
    }

    var weightedSquaredDistanceSum = 0.0
    for (entry in points) {
        val distanceMeters = haversineDistanceMeters(
            a = entry.point,
            b = centroid,
            earthRadiusMeters = config.earthRadiusMeters,
        )
        weightedSquaredDistanceSum += entry.weight * distanceMeters * distanceMeters
    }

    if (!weightedSquaredDistanceSum.isFinite()) {
        return RadiusOfGyrationResult.InvalidInput(MobilityInvalidInputReason.NUMERIC_OVERFLOW)
    }

    val meanSquaredDistance = weightedSquaredDistanceSum / totalWeight
    val radiusOfGyration = sqrt(meanSquaredDistance)
    if (!radiusOfGyration.isFinite()) {
        return RadiusOfGyrationResult.InvalidInput(MobilityInvalidInputReason.NUMERIC_OVERFLOW)
    }

    return RadiusOfGyrationResult.Computed(
        radiusOfGyrationMeters = normalizeZero(radiusOfGyration),
        centroid = centroid,
        pointCount = points.size,
        totalWeight = totalWeight,
    )
}
