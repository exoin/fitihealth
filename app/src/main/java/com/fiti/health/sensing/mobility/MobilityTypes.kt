package com.fiti.health.sensing.mobility

/**
 * Geographic coordinate in WGS84/GRS80-style decimal degrees.
 *
 * Official Kotlin API source: https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/is-finite.html
 */
data class GeoPoint(
    val latitudeDeg: Double,
    val longitudeDeg: Double,
) {
    /**
     * Returns `true` iff both coordinates are finite and within standard geographic bounds:
     * latitude in `[-90.0, 90.0]` and longitude in `[-180.0, 180.0]`.
     */
    fun isValid(): Boolean = validationFailureOrNull() == null

    /**
     * Returns the first validation failure reason, or `null` when this point is valid.
     */
    fun validationFailureOrNull(): MobilityInvalidInputReason? = when {
        !latitudeDeg.isFinite() || !longitudeDeg.isFinite() ->
            MobilityInvalidInputReason.NON_FINITE_COORDINATE
        latitudeDeg < MIN_LATITUDE_DEG || latitudeDeg > MAX_LATITUDE_DEG ->
            MobilityInvalidInputReason.LATITUDE_OUT_OF_RANGE
        longitudeDeg < MIN_LONGITUDE_DEG || longitudeDeg > MAX_LONGITUDE_DEG ->
            MobilityInvalidInputReason.LONGITUDE_OUT_OF_RANGE
        else -> null
    }

    companion object {
        const val MIN_LATITUDE_DEG: Double = -90.0
        const val MAX_LATITUDE_DEG: Double = 90.0
        const val MIN_LONGITUDE_DEG: Double = -180.0
        const val MAX_LONGITUDE_DEG: Double = 180.0
    }
}

/**
 * A geographic fix paired with a generic positive [weight] (e.g., visit count or dwell duration).
 *
 * Important caveat (`UNVERIFIED` pending R5/M7): sparse passive location fixes bias both
 * visit-count and dwell-time weight interpretations because unrecorded intervals are absent
 * rather than uniformly sampled.
 */
data class WeightedGeoPoint(
    val point: GeoPoint,
    val weight: Double = 1.0,
)

/**
 * Parameter-driven configuration for pure-Kotlin mobility metrics.
 *
 * - [earthRadiusMeters]: spherical Earth radius in meters. Defaults to the IUGG/GRS80 arithmetic
 *   mean radius `6,371,008.8 m` (Moritz, 2000, *Journal of Geodesy*, 74(1), 128–133).
 * - [clusterRadiusMeters]: leader-clustering radius in meters. The default `100.0` is an
 *   **`UNVERIFIED` hypothesis** — Android 12+ coarse location is much coarser, so Research Gate R5
 *   determines the actual value. Do not treat `100.0 m` as a validated clustering radius.
 *
 * Official Kotlin API source: https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/require.html
 */
data class MobilityConfig(
    val earthRadiusMeters: Double = DEFAULT_EARTH_RADIUS_METERS,
    val clusterRadiusMeters: Double = DEFAULT_CLUSTER_RADIUS_METERS,
) {
    init {
        require(earthRadiusMeters.isFinite() && earthRadiusMeters > 0.0) {
            "earthRadiusMeters must be finite and > 0.0, was $earthRadiusMeters"
        }
        require(clusterRadiusMeters.isFinite() && clusterRadiusMeters > 0.0) {
            "clusterRadiusMeters must be finite and > 0.0, was $clusterRadiusMeters"
        }
    }

    companion object {
        const val DEFAULT_EARTH_RADIUS_METERS: Double = 6_371_008.8
        const val DEFAULT_CLUSTER_RADIUS_METERS: Double = 100.0
    }
}

/**
 * Reason a mobility or entropy calculation rejected invalid or degenerate input.
 */
enum class MobilityInvalidInputReason {
    NON_FINITE_COORDINATE,
    LATITUDE_OUT_OF_RANGE,
    LONGITUDE_OUT_OF_RANGE,
    INVALID_WEIGHT,
    AMBIGUOUS_CENTROID,
    NUMERIC_OVERFLOW,
}

/**
 * Sealed result for spherical centroid computation.
 */
sealed interface SphericalCentroidResult {
    data class Computed(
        val centroid: GeoPoint,
        val resultantNorm: Double,
        val pointCount: Int,
    ) : SphericalCentroidResult

    data object InsufficientData : SphericalCentroidResult

    data class InvalidInput(
        val reason: MobilityInvalidInputReason,
    ) : SphericalCentroidResult
}

/**
 * Sealed result for radius of gyration (`r_g`) computation in meters.
 *
 * Computed values are strictly finite and represent spatial dispersion only — no clinical or
 * distress-detection interpretation is implied (`docs/plan.md` Section 4.6).
 */
sealed interface RadiusOfGyrationResult {
    data class Computed(
        val radiusOfGyrationMeters: Double,
        val centroid: GeoPoint,
        val pointCount: Int,
        val totalWeight: Double,
    ) : RadiusOfGyrationResult

    data object InsufficientData : RadiusOfGyrationResult

    data class InvalidInput(
        val reason: MobilityInvalidInputReason,
    ) : RadiusOfGyrationResult
}

/**
 * Sealed result for discrete Shannon entropy computation (Shannon, 1948,
 * https://doi.org/10.1002/j.1538-7305.1948.tb01338.x).
 *
 * Computed values are strictly finite, with [normalizedEntropy] in `[0.0, 1.0]` and [k] counting
 * strictly positive weights only.
 */
sealed interface EntropyResult {
    data class Computed(
        val k: Int,
        val entropyNats: Double,
        val normalizedEntropy: Double,
    ) : EntropyResult

    data object InsufficientData : EntropyResult

    data class InvalidInput(
        val reason: MobilityInvalidInputReason,
    ) : EntropyResult
}

/**
 * Sealed result for coordinate-based location entropy using deterministic leader clustering.
 *
 * Computed values are strictly finite and carry no clinical or distress interpretation
 * (`docs/plan.md` Section 4.6).
 */
sealed interface LocationEntropyResult {
    data class Computed(
        val k: Int,
        val entropyNats: Double,
        val normalizedEntropy: Double,
        val pointCount: Int,
        val totalWeight: Double,
    ) : LocationEntropyResult

    data object InsufficientData : LocationEntropyResult

    data class InvalidInput(
        val reason: MobilityInvalidInputReason,
    ) : LocationEntropyResult
}
