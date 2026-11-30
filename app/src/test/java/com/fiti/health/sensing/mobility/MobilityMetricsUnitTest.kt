package com.fiti.health.sensing.mobility

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.nextDown
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MobilityMetricsUnitTest {

    private val defaultRadius = MobilityConfig.DEFAULT_EARTH_RADIUS_METERS

    private fun assertRelativeEquals(expected: Double, actual: Double, relTol: Double = 1e-9) {
        val tol = abs(expected) * relTol
        assertEquals(
            "Expected $expected ± $tol (rel=$relTol), got $actual",
            expected,
            actual,
            tol,
        )
    }

    // --- 1. Haversine known vectors ---

    @Test
    fun haversine_identicalPointsReturnZero() {
        val p = GeoPoint(latitudeDeg = -1.2921, longitudeDeg = 36.8219)
        assertEquals(0.0, haversineDistanceMeters(p, p), 0.0)
    }

    @Test
    fun haversine_oneDegreeAlongEquatorMatchesClosedForm() {
        val expected = PI * defaultRadius / 180.0
        val actual = haversineDistanceMeters(GeoPoint(0.0, 0.0), GeoPoint(0.0, 1.0))
        assertRelativeEquals(expected, actual)
    }

    @Test
    fun haversine_equatorToNorthPoleMatchesQuarterCircumference() {
        val expected = PI * defaultRadius / 2.0
        val actual = haversineDistanceMeters(GeoPoint(0.0, 0.0), GeoPoint(90.0, 0.0))
        assertRelativeEquals(expected, actual)
    }

    @Test
    fun haversine_antipodalPointsMatchHalfCircumferenceWithoutNaN() {
        val expected = PI * defaultRadius
        val equatorialAntipodal = haversineDistanceMeters(GeoPoint(0.0, 0.0), GeoPoint(0.0, 180.0))
        val tiltedAntipodal = haversineDistanceMeters(GeoPoint(37.0, 10.0), GeoPoint(-37.0, -170.0))

        assertTrue(equatorialAntipodal.isFinite())
        assertTrue(tiltedAntipodal.isFinite())
        assertEquals(expected, equatorialAntipodal, 1.0)
        assertEquals(expected, tiltedAntipodal, 1.0)
    }

    // --- 2. Antimeridian and antipodal centroid handling ---

    @Test
    fun antimeridianPair_centroidNear180AndExactRadiusOfGyration() {
        val points = listOf(
            WeightedGeoPoint(GeoPoint(0.0, 179.0)),
            WeightedGeoPoint(GeoPoint(0.0, -179.0)),
        )

        val result = computeRadiusOfGyration(points)
        assertTrue("Expected Computed, got $result", result is RadiusOfGyrationResult.Computed)
        val computed = result as RadiusOfGyrationResult.Computed

        // Centroid must lie within 1e-3 m of (0, +180) (equivalent to (0, -180) on the sphere).
        val distToAntimeridian = haversineDistanceMeters(
            computed.centroid,
            GeoPoint(0.0, 180.0),
        )
        assertTrue(
            "Expected centroid within 1e-3 m of (0, 180), distance was $distToAntimeridian m (centroid=${computed.centroid})",
            distToAntimeridian <= 1e-3,
        )
        assertEquals(180.0, abs(computed.centroid.longitudeDeg), 1e-9)

        val expectedRg = PI * defaultRadius / 180.0
        assertRelativeEquals(expectedRg, computed.radiusOfGyrationMeters)
    }

    @Test
    fun exactAntipodalBalancedPair_returnsAmbiguousCentroid() {
        val antipodal = listOf(
            WeightedGeoPoint(GeoPoint(0.0, 0.0), weight = 1.0),
            WeightedGeoPoint(GeoPoint(0.0, 180.0), weight = 1.0),
        )

        assertEquals(
            SphericalCentroidResult.InvalidInput(MobilityInvalidInputReason.AMBIGUOUS_CENTROID),
            computeSphericalCentroid(antipodal),
        )
        assertEquals(
            RadiusOfGyrationResult.InvalidInput(MobilityInvalidInputReason.AMBIGUOUS_CENTROID),
            computeRadiusOfGyration(antipodal),
        )
    }

    // --- 3. Radius of gyration known vectors ---

    @Test
    fun radiusOfGyration_singlePointAndIdenticalPointsReturnZero() {
        val single = listOf(WeightedGeoPoint(GeoPoint(-1.2921, 36.8219), weight = 5.0))
        val singleResult = computeRadiusOfGyration(single) as RadiusOfGyrationResult.Computed
        assertEquals(0.0, singleResult.radiusOfGyrationMeters, 0.0)
        assertEquals(1, singleResult.pointCount)

        val repeated = List(6) { WeightedGeoPoint(GeoPoint(-1.2921, 36.8219), weight = 2.0) }
        val repeatedResult = computeRadiusOfGyration(repeated) as RadiusOfGyrationResult.Computed
        assertEquals(0.0, repeatedResult.radiusOfGyrationMeters, 0.0)
        assertEquals(6, repeatedResult.pointCount)
    }

    @Test
    fun radiusOfGyration_equatorialPairAndFourCardinalPointsMatchClosedForm() {
        val expectedOneDeg = PI * defaultRadius / 180.0

        val equatorialPair = listOf(
            WeightedGeoPoint(GeoPoint(0.0, 0.0)),
            WeightedGeoPoint(GeoPoint(0.0, 2.0)),
        )
        val pairResult = computeRadiusOfGyration(equatorialPair) as RadiusOfGyrationResult.Computed
        assertEquals(0.0, pairResult.centroid.latitudeDeg, 1e-12)
        assertEquals(1.0, pairResult.centroid.longitudeDeg, 1e-12)
        assertRelativeEquals(expectedOneDeg, pairResult.radiusOfGyrationMeters)

        val fourCardinal = listOf(
            WeightedGeoPoint(GeoPoint(0.0, 1.0)),
            WeightedGeoPoint(GeoPoint(0.0, -1.0)),
            WeightedGeoPoint(GeoPoint(1.0, 0.0)),
            WeightedGeoPoint(GeoPoint(-1.0, 0.0)),
        )
        val cardinalResult = computeRadiusOfGyration(fourCardinal) as RadiusOfGyrationResult.Computed
        assertEquals(0.0, cardinalResult.centroid.latitudeDeg, 1e-12)
        assertEquals(0.0, cardinalResult.centroid.longitudeDeg, 1e-12)
        assertRelativeEquals(expectedOneDeg, cardinalResult.radiusOfGyrationMeters)
    }

    @Test
    fun radiusOfGyration_weightedEquatorialPointsMatchIndependentClosedForm() {
        // All points lie on the equator (latitude = 0), where cos(lat) = 1 and sin(lat) = 0.
        // Therefore:
        // 1. The 3D unit-vector mean lies strictly in the equatorial plane (z = 0), so centroid
        //    latitude is 0 and centroid longitude is exactly atan2(sum(w * sin(lon)), sum(w * cos(lon))).
        // 2. All points and the centroid share the same great circle (the equator), so great-circle
        //    distance equals exact equatorial arc length R * |lon_i - lon_c| (in radians), making
        //    r_g = sqrt(sum(w_i * (R * dLon_i)^2) / sum(w_i)) an exact independent closed form.
        val degToRad = PI / 180.0
        val w1 = 3.0
        val w2 = 1.0
        val lon1Rad = 0.0 * degToRad
        val lon2Rad = 4.0 * degToRad

        val expectedLonRad = atan2(
            w1 * sin(lon1Rad) + w2 * sin(lon2Rad),
            w1 * cos(lon1Rad) + w2 * cos(lon2Rad),
        )
        val d1 = defaultRadius * abs(lon1Rad - expectedLonRad)
        val d2 = defaultRadius * abs(lon2Rad - expectedLonRad)
        val expectedRg = sqrt((w1 * d1 * d1 + w2 * d2 * d2) / (w1 + w2))

        val points = listOf(
            WeightedGeoPoint(GeoPoint(0.0, 0.0), weight = w1),
            WeightedGeoPoint(GeoPoint(0.0, 4.0), weight = w2),
        )
        val result = computeRadiusOfGyration(points) as RadiusOfGyrationResult.Computed

        assertEquals(0.0, result.centroid.latitudeDeg, 1e-12)
        assertRelativeEquals(expectedLonRad * 180.0 / PI, result.centroid.longitudeDeg)
        assertRelativeEquals(expectedRg, result.radiusOfGyrationMeters)
        assertEquals(4.0, result.totalWeight, 1e-12)
    }

    @Test
    fun customMobilityConfig_overridesEarthRadiusAndClusterRadiusWithoutHardcoding() {
        val customRadius = 1_000_000.0
        val customConfig = MobilityConfig(
            earthRadiusMeters = customRadius,
            clusterRadiusMeters = 20_000.0,
        )
        val p1 = GeoPoint(0.0, 0.0)
        val p2 = GeoPoint(0.0, 1.0) // arc length = PI * 1_000_000 / 180 ≈ 17,453.29 m < 20,000 m

        val rgResult = computeRadiusOfGyration(
            points = listOf(WeightedGeoPoint(p1), WeightedGeoPoint(p2)),
            config = customConfig,
        ) as RadiusOfGyrationResult.Computed
        assertRelativeEquals(PI * customRadius / 360.0, rgResult.radiusOfGyrationMeters)

        // Under customConfig (20 km radius on a 1,000 km sphere), p1 and p2 merge into 1 cluster.
        val mergedEntropy = computeLocationEntropy(
            points = listOf(WeightedGeoPoint(p1), WeightedGeoPoint(p2)),
            config = customConfig,
        ) as LocationEntropyResult.Computed
        assertEquals(1, mergedEntropy.k)
        assertEquals(0.0, mergedEntropy.entropyNats, 0.0)

        // Under smaller cluster radius (10 km on the same sphere), p1 and p2 split into 2 clusters.
        val splitConfig = MobilityConfig(
            earthRadiusMeters = customRadius,
            clusterRadiusMeters = 10_000.0,
        )
        val splitEntropy = computeLocationEntropy(
            points = listOf(WeightedGeoPoint(p1), WeightedGeoPoint(p2)),
            config = splitConfig,
        ) as LocationEntropyResult.Computed
        assertEquals(2, splitEntropy.k)
        assertRelativeEquals(ln(2.0), splitEntropy.entropyNats)
        assertRelativeEquals(1.0, splitEntropy.normalizedEntropy)
    }

    // --- 4. Shannon entropy known vectors ---

    @Test
    fun shannonEntropy_singleEqualAndSkewedVectorsMatchClosedFormAndIgnoreZeros() {
        val single = computeShannonEntropy(listOf(42.0)) as EntropyResult.Computed
        assertEquals(1, single.k)
        assertEquals(0.0, single.entropyNats, 0.0)
        assertEquals(0.0, single.normalizedEntropy, 0.0)

        val twoEqual = computeShannonEntropy(listOf(0.5, 0.5)) as EntropyResult.Computed
        assertEquals(2, twoEqual.k)
        assertRelativeEquals(ln(2.0), twoEqual.entropyNats)
        assertRelativeEquals(1.0, twoEqual.normalizedEntropy)

        val fourEqual = computeShannonEntropy(listOf(0.25, 0.25, 0.25, 0.25)) as EntropyResult.Computed
        assertEquals(4, fourEqual.k)
        assertRelativeEquals(ln(4.0), fourEqual.entropyNats)
        assertRelativeEquals(1.0, fourEqual.normalizedEntropy)

        val expectedSkewedH = -(0.75 * ln(0.75) + 0.25 * ln(0.25))
        val expectedSkewedNorm = expectedSkewedH / ln(2.0)
        val skewed = computeShannonEntropy(listOf(0.75, 0.25)) as EntropyResult.Computed
        assertEquals(2, skewed.k)
        assertRelativeEquals(expectedSkewedH, skewed.entropyNats)
        assertRelativeEquals(expectedSkewedNorm, skewed.normalizedEntropy)

        // Zero weights are ignored and do not increment k.
        val withZeros = computeShannonEntropy(listOf(0.0, 0.75, 0.0, 0.25, 0.0)) as EntropyResult.Computed
        assertEquals(2, withZeros.k)
        assertRelativeEquals(expectedSkewedH, withZeros.entropyNats)
        assertRelativeEquals(expectedSkewedNorm, withZeros.normalizedEntropy)
    }

    // --- 5. Deterministic leader clustering and boundary (<=) ---

    @Test
    fun locationEntropy_withinRadiusMergesBeyondRadiusSplitsAndExactBoundaryJoins() {
        val origin = GeoPoint(0.0, 0.0)
        val nearby = GeoPoint(0.0, 0.0005) // ~55.6 m at equator (< 100 m default)
        val farAway = GeoPoint(0.0, 0.01) // ~1,111.95 m at equator (> 100 m default)

        val merged = computeLocationEntropy(
            listOf(WeightedGeoPoint(origin, 2.0), WeightedGeoPoint(nearby, 3.0)),
        ) as LocationEntropyResult.Computed
        assertEquals(1, merged.k)
        assertEquals(0.0, merged.entropyNats, 0.0)
        assertEquals(0.0, merged.normalizedEntropy, 0.0)

        val split = computeLocationEntropy(
            listOf(WeightedGeoPoint(origin, 3.0), WeightedGeoPoint(farAway, 1.0)),
        ) as LocationEntropyResult.Computed
        val expectedH = -(0.75 * ln(0.75) + 0.25 * ln(0.25))
        assertEquals(2, split.k)
        assertRelativeEquals(expectedH, split.entropyNats)
        assertRelativeEquals(expectedH / ln(2.0), split.normalizedEntropy)

        // Exact boundary test: clusterRadiusMeters == haversineDistanceMeters(origin, farAway)
        // must join via <= (k = 1), whereas 1 ULP below (nextDown) must split (k = 2).
        val exactBoundaryDistance = haversineDistanceMeters(origin, farAway)
        val atBoundary = computeLocationEntropy(
            points = listOf(WeightedGeoPoint(origin), WeightedGeoPoint(farAway)),
            config = MobilityConfig(clusterRadiusMeters = exactBoundaryDistance),
        ) as LocationEntropyResult.Computed
        assertEquals("Point at exact clusterRadiusMeters must join (<=)", 1, atBoundary.k)
        assertEquals(0.0, atBoundary.entropyNats, 0.0)

        val justUnderBoundary = computeLocationEntropy(
            points = listOf(WeightedGeoPoint(origin), WeightedGeoPoint(farAway)),
            config = MobilityConfig(clusterRadiusMeters = exactBoundaryDistance.nextDown()),
        ) as LocationEntropyResult.Computed
        assertEquals("Point 1 ULP beyond clusterRadiusMeters must form new cluster", 2, justUnderBoundary.k)
        assertRelativeEquals(ln(2.0), justUnderBoundary.entropyNats)
    }

    @Test
    fun locationEntropy_orderIndependenceAcrossTwentyFixedSeedShuffles() {
        val baseInput = listOf(
            WeightedGeoPoint(GeoPoint(-1.29210, 36.82190), 2.0),
            WeightedGeoPoint(GeoPoint(-1.29240, 36.82200), 1.5),
            WeightedGeoPoint(GeoPoint(-1.28000, 36.81500), 4.0),
            WeightedGeoPoint(GeoPoint(-1.28030, 36.81510), 1.0),
            WeightedGeoPoint(GeoPoint(-1.31000, 36.84000), 3.0),
            WeightedGeoPoint(GeoPoint(-1.31020, 36.84020), 0.5),
            WeightedGeoPoint(GeoPoint(-1.25000, 36.80000), 2.5),
        )

        val reference = computeLocationEntropy(baseInput) as LocationEntropyResult.Computed
        val rng = Random(seed = 20261130)

        repeat(20) { iteration ->
            val shuffled = baseInput.shuffled(rng)
            val result = computeLocationEntropy(shuffled) as LocationEntropyResult.Computed
            assertEquals("Mismatch in k at shuffle #$iteration", reference.k, result.k)
            assertEquals("Mismatch in entropyNats at shuffle #$iteration", reference.entropyNats, result.entropyNats, 0.0)
            assertEquals("Mismatch in normalizedEntropy at shuffle #$iteration", reference.normalizedEntropy, result.normalizedEntropy, 0.0)
        }
    }

    // --- 6. Safety and invalid-input cases ---

    @Test
    fun safety_emptyAndAllZeroInputsReturnInsufficientData() {
        assertEquals(SphericalCentroidResult.InsufficientData, computeSphericalCentroid(emptyList()))
        assertEquals(RadiusOfGyrationResult.InsufficientData, computeRadiusOfGyration(emptyList()))
        assertEquals(LocationEntropyResult.InsufficientData, computeLocationEntropy(emptyList()))
        assertEquals(EntropyResult.InsufficientData, computeShannonEntropy(emptyList()))
        assertEquals(EntropyResult.InsufficientData, computeShannonEntropy(listOf(0.0, 0.0, 0.0)))
    }

    @Test
    fun safety_invalidCoordinatesAndWeightsReturnInvalidInput() {
        val valid = WeightedGeoPoint(GeoPoint(0.0, 0.0), 1.0)

        val nonFinitePoints = listOf(
            WeightedGeoPoint(GeoPoint(Double.NaN, 0.0)),
            WeightedGeoPoint(GeoPoint(0.0, Double.POSITIVE_INFINITY)),
            WeightedGeoPoint(GeoPoint(Double.NEGATIVE_INFINITY, 0.0)),
        )
        for (bad in nonFinitePoints) {
            assertEquals(
                RadiusOfGyrationResult.InvalidInput(MobilityInvalidInputReason.NON_FINITE_COORDINATE),
                computeRadiusOfGyration(listOf(valid, bad)),
            )
            assertEquals(
                LocationEntropyResult.InvalidInput(MobilityInvalidInputReason.NON_FINITE_COORDINATE),
                computeLocationEntropy(listOf(valid, bad)),
            )
        }

        for (badLat in listOf(91.0, -91.0)) {
            val bad = WeightedGeoPoint(GeoPoint(badLat, 0.0))
            assertEquals(
                RadiusOfGyrationResult.InvalidInput(MobilityInvalidInputReason.LATITUDE_OUT_OF_RANGE),
                computeRadiusOfGyration(listOf(valid, bad)),
            )
            assertEquals(
                LocationEntropyResult.InvalidInput(MobilityInvalidInputReason.LATITUDE_OUT_OF_RANGE),
                computeLocationEntropy(listOf(valid, bad)),
            )
        }

        for (badLon in listOf(181.0, -181.0)) {
            val bad = WeightedGeoPoint(GeoPoint(0.0, badLon))
            assertEquals(
                RadiusOfGyrationResult.InvalidInput(MobilityInvalidInputReason.LONGITUDE_OUT_OF_RANGE),
                computeRadiusOfGyration(listOf(valid, bad)),
            )
            assertEquals(
                LocationEntropyResult.InvalidInput(MobilityInvalidInputReason.LONGITUDE_OUT_OF_RANGE),
                computeLocationEntropy(listOf(valid, bad)),
            )
        }

        for (badWeight in listOf(0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY)) {
            val bad = WeightedGeoPoint(GeoPoint(1.0, 1.0), weight = badWeight)
            assertEquals(
                RadiusOfGyrationResult.InvalidInput(MobilityInvalidInputReason.INVALID_WEIGHT),
                computeRadiusOfGyration(listOf(valid, bad)),
            )
            assertEquals(
                LocationEntropyResult.InvalidInput(MobilityInvalidInputReason.INVALID_WEIGHT),
                computeLocationEntropy(listOf(valid, bad)),
            )
        }

        for (badEntropyWeight in listOf(-0.1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY)) {
            assertEquals(
                EntropyResult.InvalidInput(MobilityInvalidInputReason.INVALID_WEIGHT),
                computeShannonEntropy(listOf(1.0, badEntropyWeight)),
            )
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun mobilityConfig_rejectsZeroEarthRadius() {
        MobilityConfig(earthRadiusMeters = 0.0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun mobilityConfig_rejectsNaNEarthRadius() {
        MobilityConfig(earthRadiusMeters = Double.NaN)
    }

    @Test(expected = IllegalArgumentException::class)
    fun mobilityConfig_rejectsNegativeClusterRadius() {
        MobilityConfig(clusterRadiusMeters = -10.0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun mobilityConfig_rejectsInfiniteClusterRadius() {
        MobilityConfig(clusterRadiusMeters = Double.POSITIVE_INFINITY)
    }
}
