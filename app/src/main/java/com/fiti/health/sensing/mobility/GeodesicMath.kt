package com.fiti.health.sensing.mobility

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

private const val DEG_TO_RAD: Double = PI / 180.0
private const val RAD_TO_DEG: Double = 180.0 / PI
internal const val CENTROID_MIN_RESULTANT_NORM: Double = 1e-9

/**
 * Computes great-circle Haversine distance in meters between valid geographic points [a] and [b]
 * on a sphere of radius [earthRadiusMeters].
 *
 * The inner `asin(sqrt(...))` argument is clamped to `[0.0, 1.0]` so IEEE-754 rounding near
 * antipodal points never yields `NaN`.
 *
 * Official Kotlin math source: https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.math/
 */
fun haversineDistanceMeters(
    a: GeoPoint,
    b: GeoPoint,
    earthRadiusMeters: Double = MobilityConfig.DEFAULT_EARTH_RADIUS_METERS,
): Double {
    require(earthRadiusMeters.isFinite() && earthRadiusMeters > 0.0) {
        "earthRadiusMeters must be finite and > 0.0, was $earthRadiusMeters"
    }
    require(a.isValid()) { "Invalid GeoPoint a: $a" }
    require(b.isValid()) { "Invalid GeoPoint b: $b" }

    if (a.latitudeDeg == b.latitudeDeg && a.longitudeDeg == b.longitudeDeg) {
        return 0.0
    }

    val lat1 = a.latitudeDeg * DEG_TO_RAD
    val lat2 = b.latitudeDeg * DEG_TO_RAD
    val dLat = (b.latitudeDeg - a.latitudeDeg) * DEG_TO_RAD
    val dLon = (b.longitudeDeg - a.longitudeDeg) * DEG_TO_RAD

    val sinHalfLat = sin(dLat / 2.0)
    val sinHalfLon = sin(dLon / 2.0)
    val haversine = sinHalfLat * sinHalfLat + cos(lat1) * cos(lat2) * sinHalfLon * sinHalfLon
    val clamped = haversine.coerceIn(0.0, 1.0)
    val distance = 2.0 * earthRadiusMeters * asin(sqrt(clamped))
    return if (distance == 0.0) 0.0 else distance
}

/**
 * Computes the weighted spherical centroid by averaging 3D unit vectors
 * `(cos φ cos λ, cos φ sin λ, sin φ)` and projecting the normalized resultant vector back to
 * `(latitudeDeg, longitudeDeg)`.
 *
 * Methodological note (`UNVERIFIED` equivalence): this 3D unit-vector mean is a documented
 * spherical definition that avoids `±180°` antimeridian wrap artifacts; it is **not** the
 * geodesic Fréchet/Karcher point that minimizes weighted squared great-circle distance, and it is
 * **not** claimed identical to González, Hidalgo, & Barabási's (2008,
 * https://doi.org/10.1038/nature06958) planar center-of-mass formulation.
 *
 * Near-zero resultant vector (`norm < 1e-9`, e.g., balanced exact antipodal points) returns
 * [SphericalCentroidResult.InvalidInput] with [MobilityInvalidInputReason.AMBIGUOUS_CENTROID]
 * instead of throwing or returning `NaN`.
 *
 * Official Kotlin math source: https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.math/
 */
fun computeSphericalCentroid(
    points: List<WeightedGeoPoint>,
): SphericalCentroidResult {
    if (points.isEmpty()) {
        return SphericalCentroidResult.InsufficientData
    }

    var totalWeight = 0.0
    var sumX = 0.0
    var sumY = 0.0
    var sumZ = 0.0

    for (entry in points) {
        val coordFailure = entry.point.validationFailureOrNull()
        if (coordFailure != null) {
            return SphericalCentroidResult.InvalidInput(coordFailure)
        }
        val weight = entry.weight
        if (!weight.isFinite() || weight <= 0.0) {
            return SphericalCentroidResult.InvalidInput(MobilityInvalidInputReason.INVALID_WEIGHT)
        }

        val latRad = entry.point.latitudeDeg * DEG_TO_RAD
        val lonRad = entry.point.longitudeDeg * DEG_TO_RAD
        val cosLat = cos(latRad)

        totalWeight += weight
        sumX += weight * cosLat * cos(lonRad)
        sumY += weight * cosLat * sin(lonRad)
        sumZ += weight * sin(latRad)
    }

    if (!totalWeight.isFinite() || totalWeight <= 0.0 ||
        !sumX.isFinite() || !sumY.isFinite() || !sumZ.isFinite()
    ) {
        return SphericalCentroidResult.InvalidInput(MobilityInvalidInputReason.NUMERIC_OVERFLOW)
    }

    val meanX = sumX / totalWeight
    val meanY = sumY / totalWeight
    val meanZ = sumZ / totalWeight
    val horizontalNorm = hypot(meanX, meanY)
    val resultantNorm = hypot(horizontalNorm, meanZ)

    if (!resultantNorm.isFinite()) {
        return SphericalCentroidResult.InvalidInput(MobilityInvalidInputReason.NUMERIC_OVERFLOW)
    }
    if (resultantNorm < CENTROID_MIN_RESULTANT_NORM) {
        return SphericalCentroidResult.InvalidInput(MobilityInvalidInputReason.AMBIGUOUS_CENTROID)
    }

    val centroidLatDeg = normalizeZero(
        (atan2(meanZ, horizontalNorm) * RAD_TO_DEG).coerceIn(
            GeoPoint.MIN_LATITUDE_DEG,
            GeoPoint.MAX_LATITUDE_DEG,
        ),
    )
    val centroidLonDeg = normalizeZero(
        (atan2(meanY, meanX) * RAD_TO_DEG).coerceIn(
            GeoPoint.MIN_LONGITUDE_DEG,
            GeoPoint.MAX_LONGITUDE_DEG,
        ),
    )

    return SphericalCentroidResult.Computed(
        centroid = GeoPoint(latitudeDeg = centroidLatDeg, longitudeDeg = centroidLonDeg),
        resultantNorm = resultantNorm,
        pointCount = points.size,
    )
}

internal fun normalizeZero(value: Double): Double = if (value == 0.0) 0.0 else value
