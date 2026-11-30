# Verification Report for M4 (Location entropy and radius of gyration, pure Kotlin)

## 1. Phone State
```
List of devices attached
adb-RFCRC1V7QSP-1Yd0zW._adb-tls-connect._tcp device product:c1sxxx model:SM_N981B device:c1s transport_id:2

---
SM-N981B
---
13
---
33
---
arm64-v8a,armeabi-v7a,armeabi
---
  mWakefulness=Awake
```

## 2. Repo State
```
M gradlew
?? docs/evidence/M3.1-font-scale-diagnosis.md
---
a6adce3 (HEAD -> main, origin/main, origin/HEAD) feat(mobility): add geodesic, entropy, and ROG math
0905a03 docs: add M3.1 verification report
47cd6aa feat(baseline): scale zero-dispersion threshold by magnitude
bea2510 docs: add M3 pure-Kotlin engine verification report
6ee119b docs: add M1b device evidence artifacts and R1 scratch reports
---
m0-pass
---
 gradlew | 0
 1 file changed, 0 insertions(+), 0 deletions(-)
```

## 3. Stale Files
(Files removed. No output found)

## 4. Gradle checks and testsuite counts
`JAVA_HOME=/home/fmeso/Downloads/android-studio-rabbit2-patch3-linux/android-studio/jbr ./gradlew check --rerun-tasks`
```
> Task :app:verifyDebugNoInternetPermission
Manifest guard passed (R-002): no android.permission.INTERNET in AndroidManifest.xml

> Task :app:verifyDebugM0ManifestRules
M0 manifest check passed (R-001, R-003): allowBackup=false, backup exclusion rules set, only signature-level com.fiti.health.sensing.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION present in AndroidManifest.xml

> Task :app:verifyDesignSystemGuards
Design system guard passed (R-008): zero unauthorized color/dimension literals or gradient/blur/shadow/elevation APIs in /home/fmeso/StudioProjects/fitihealth/app/src/main/java

> Task :app:verifyReleaseNoInternetPermission
Manifest guard passed (R-002): no android.permission.INTERNET in AndroidManifest.xml

> Task :app:verifyReleaseM0ManifestRules
M0 manifest check passed (R-001, R-003): allowBackup=false, backup exclusion rules set, only signature-level com.fiti.health.sensing.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION present in AndroidManifest.xml
```

Testsuite classes (`grep -h '<testsuite ' app/build/test-results/testDebugUnitTest/TEST-*.xml | sort`):
```xml
<testsuite name="com.fiti.health.sensing.baseline.BaselineEngineUnitTest" tests="25" skipped="0" failures="0" errors="0" timestamp="2026-11-30T22:02:22.487Z" hostname="fmeso-Lat" time="0.055">
<testsuite name="com.fiti.health.sensing.baseline.DailyBaselineEvaluatorUnitTest" tests="4" skipped="0" failures="0" errors="0" timestamp="2026-11-30T22:02:22.545Z" hostname="fmeso-Lat" time="0.032">
<testsuite name="com.fiti.health.sensing.baseline.DataCompletenessUnitTest" tests="5" skipped="0" failures="0" errors="0" timestamp="2026-11-30T22:02:22.579Z" hostname="fmeso-Lat" time="0.003">
<testsuite name="com.fiti.health.sensing.DesignTokensUnitTest" tests="5" skipped="0" failures="0" errors="0" timestamp="2026-11-30T22:02:22.261Z" hostname="fmeso-Lat" time="0.182">
<testsuite name="com.fiti.health.sensing.mobility.MobilityMetricsUnitTest" tests="19" skipped="0" failures="0" errors="0" timestamp="2026-11-30T22:02:22.587Z" hostname="fmeso-Lat" time="0.052">
<testsuite name="com.fiti.health.sensing.RetentionBaselineAlignmentUnitTest" tests="1" skipped="0" failures="0" errors="0" timestamp="2026-11-30T22:02:22.447Z" hostname="fmeso-Lat" time="0.013">
<testsuite name="com.fiti.health.sensing.storage.RetentionPolicyUnitTest" tests="4" skipped="0" failures="0" errors="0" timestamp="2026-11-30T22:02:22.642Z" hostname="fmeso-Lat" time="0.002">
<testsuite name="com.fiti.health.sensing.storage.SqlCipherRawKeyFormatterUnitTest" tests="5" skipped="0" failures="0" errors="0" timestamp="2026-11-30T22:02:22.647Z" hostname="fmeso-Lat" time="0.02">
<testsuite name="com.fiti.health.sensing.storage.StorageRecoveryPolicyUnitTest" tests="9" skipped="0" failures="0" errors="0" timestamp="2026-11-30T22:02:22.670Z" hostname="fmeso-Lat" time="0.47">
<testsuite name="com.fiti.health.sensing.storage.WrappedKeyBlobCodecUnitTest" tests="6" skipped="0" failures="0" errors="0" timestamp="2026-11-30T22:02:23.154Z" hostname="fmeso-Lat" time="0.051">
<testsuite name="com.fiti.health.sensing.WcagContrastUnitTest" tests="1" skipped="0" failures="0" errors="0" timestamp="2026-11-30T22:02:22.463Z" hostname="fmeso-Lat" time="0.009">
```
*Total unit tests: 84*
*Mobility tests (`MobilityMetricsUnitTest`): 19*

## 5. Mobility Isolation
`grep -rnE 'import (android|androidx|net\.zetetic)' app/src/main/java/com/fiti/health/sensing/mobility/`
Result: `1` (No output)

`grep -rniE 'storage|baseline' app/src/main/java/com/fiti/health/sensing/mobility/`
Result: `1` (No output)

`grep -n "LOCATION" app/src/main/AndroidManifest.xml`
Result: `1` (No output)

## 6. Test-Quality Greps
a. `grep -nE '10007[0-9]|111195|20015' *.kt`
```
(empty)
```

b. `grep -nE 'shuffle|Random\(' *.kt`
```
309:        val rng = Random(seed = 20261130)
312:            val shuffled = baseInput.shuffled(rng)
313:            val result = computeLocationEntropy(shuffled) as LocationEntropyResult.Computed
314:            assertEquals("Mismatch in k at shuffle #$iteration", reference.k, result.k)
315:            assertEquals("Mismatch in entropyNats at shuffle #$iteration", reference.entropyNats, result.entropyNats, 0.0)
316:            assertEquals("Mismatch in normalizedEntropy at shuffle #$iteration", reference.normalizedEntropy, result.normalizedEntropy, 0.0)
```

c. `grep -n 'AMBIGUOUS_CENTROID' *.kt`
```
(Tests)
100:            SphericalCentroidResult.InvalidInput(MobilityInvalidInputReason.AMBIGUOUS_CENTROID),
104:            RadiusOfGyrationResult.InvalidInput(MobilityInvalidInputReason.AMBIGUOUS_CENTROID),

(Main)
GeodesicMath.kt:64: * [SphericalCentroidResult.InvalidInput] with [MobilityInvalidInputReason.AMBIGUOUS_CENTROID]
GeodesicMath.kt:117:        return SphericalCentroidResult.InvalidInput(MobilityInvalidInputReason.AMBIGUOUS_CENTROID)
MobilityTypes.kt:89:    AMBIGUOUS_CENTROID,
```

d. `grep -nE '1e-6|1e-9|1\.0' *.kt`
```
20:    private fun assertRelativeEquals(expected: Double, actual: Double, relTol: Double = 1e-9) {
41:        val actual = haversineDistanceMeters(GeoPoint(0.0, 0.0), GeoPoint(0.0, 1.0))
60:        assertEquals(expected, equatorialAntipodal, 1.0)
61:        assertEquals(expected, tiltedAntipodal, 1.0)
86:        assertEquals(180.0, abs(computed.centroid.longitudeDeg), 1e-9)
95:            WeightedGeoPoint(GeoPoint(0.0, 0.0), weight = 1.0),
96:            WeightedGeoPoint(GeoPoint(0.0, 180.0), weight = 1.0),
134:        assertEquals(1.0, pairResult.centroid.longitudeDeg, 1e-12)
138:            WeightedGeoPoint(GeoPoint(0.0, 1.0)),
139:            WeightedGeoPoint(GeoPoint(0.0, -1.0)),
140:            WeightedGeoPoint(GeoPoint(1.0, 0.0)),
141:            WeightedGeoPoint(GeoPoint(-1.0, 0.0)),
160:        val w2 = 1.0
192:        val p2 = GeoPoint(0.0, 1.0) // arc length = PI * 1_000_000 / 180 ≈ 17,453.29 m < 20,000 m
219:        assertRelativeEquals(1.0, splitEntropy.normalizedEntropy)
234:        assertRelativeEquals(1.0, twoEqual.normalizedEntropy)
239:        assertRelativeEquals(1.0, fourEqual.normalizedEntropy)
271:            listOf(WeightedGeoPoint(origin, 3.0), WeightedGeoPoint(farAway, 1.0)),
302:            WeightedGeoPoint(GeoPoint(-1.28030, 36.81510), 1.0),
333:        val valid = WeightedGeoPoint(GeoPoint(0.0, 0.0), 1.0)
351:        for (badLat in listOf(91.0, -91.0)) {
363:        for (badLon in listOf(181.0, -181.0)) {
375:        for (badWeight in listOf(0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY)) {
376:            val bad = WeightedGeoPoint(GeoPoint(1.0, 1.0), weight = badWeight)
390:                computeShannonEntropy(listOf(1.0, badEntropyWeight)),
```

e. `grep -nE '100\.0|6_371_008\.8|6371008\.8' -r app/src/main/java/com/fiti/health/sensing/mobility`
```
app/src/main/java/com/fiti/health/sensing/mobility/LocationEntropy.kt:90: * - `MobilityConfig.DEFAULT_CLUSTER_RADIUS_METERS = 100.0` is an **`UNVERIFIED` hypothesis**;
app/src/main/java/com/fiti/health/sensing/mobility/MobilityTypes.kt:56: * - [clusterRadiusMeters]: leader-clustering radius in meters. The default `100.0` is an
app/src/main/java/com/fiti/health/sensing/mobility/MobilityTypes.kt:58: *   determines the actual value. Do not treat `100.0 m` as a validated clustering radius.
app/src/main/java/com/fiti/health/sensing/mobility/MobilityTypes.kt:76:        const val DEFAULT_EARTH_RADIUS_METERS: Double = 6_371_008.8
app/src/main/java/com/fiti/health/sensing/mobility/MobilityTypes.kt:77:        const val DEFAULT_CLUSTER_RADIUS_METERS: Double = 100.0
```

## 7. Instrumented Suite on Phone

Test results from `app/build/outputs/androidTest-results/connected/debug/TEST-SM-N981B - 13.xml`:
```xml
<testsuites tests="13" failures="0" errors="0" skipped="0" time="0.000" timestamp="2026-11-30T22:05:06" hostname="localhost">
  <testsuite name="com.fiti.health.sensing.AppContextInstrumentedTest" tests="1" failures="0" errors="0" skipped="0" time="0.002" timestamp="2026-11-30T22:05:06" hostname="localhost">
    <testcase name="useAppContextMatchesPackageAndDisablesBackup" classname="com.fiti.health.sensing.AppContextInstrumentedTest" time="0.002" />
  </testsuite>
  <testsuite name="com.fiti.health.sensing.FiTiFontScaleUiTest" tests="1" failures="0" errors="0" skipped="0" time="3.264" timestamp="2026-11-30T22:05:06" hostname="localhost">
    <testcase name="keyNodesRemainDisplayedAt200PercentFontScaleOnAllScreens" classname="com.fiti.health.sensing.FiTiFontScaleUiTest" time="3.264" />
  </testsuite>
  <testsuite name="com.fiti.health.sensing.FiTiHealthUiTest" tests="3" failures="0" errors="0" skipped="0" time="6.049" timestamp="2026-11-30T22:05:06" hostname="localhost">
    <testcase name="privacySwitchesAreDisabledOffWithRoleSwitchAndButtonsAreDisabled" classname="com.fiti.health.sensing.FiTiHealthUiTest" time="1.610" />
    <testcase name="checkInSegmentedSelectorSelectsEachStepWithAmendmentA2Semantics" classname="com.fiti.health.sensing.FiTiHealthUiTest" time="2.160" />
    <testcase name="appStartsOnPrivacyAndAllTabsAndConsentAreReachable" classname="com.fiti.health.sensing.FiTiHealthUiTest" time="2.279" />
  </testsuite>
  <testsuite name="com.fiti.health.sensing.storage.EncryptedStorageInstrumentedTest" tests="8" failures="0" errors="0" skipped="0" time="2.403" timestamp="2026-11-30T22:05:06" hostname="localhost">
    <testcase name="instantWipeDeletesKeyAndAllDatabaseFiles" classname="com.fiti.health.sensing.storage.EncryptedStorageInstrumentedTest" time="0.327" />
    <testcase name="transientFailureRetriesOnceAndFailsClosedWithoutDeleting" classname="com.fiti.health.sensing.storage.EncryptedStorageInstrumentedTest" time="0.064" />
    <testcase name="recoveryOnThreeDefinitiveFailuresOnly" classname="com.fiti.health.sensing.storage.EncryptedStorageInstrumentedTest" time="1.027" />
    <testcase name="wipePendingMarkerCompletesIdempotentlyOnRestart" classname="com.fiti.health.sensing.storage.EncryptedStorageInstrumentedTest" time="0.281" />
    <testcase name="keyInfoReportsSecurityLevelAndLogsTier" classname="com.fiti.health.sensing.storage.EncryptedStorageInstrumentedTest" time="0.144" />
    <testcase name="databaseFileOnDiskIsCiphertextNotPlaintext" classname="com.fiti.health.sensing.storage.EncryptedStorageInstrumentedTest" time="0.144" />
    <testcase name="copiedPreWipeDatabaseCannotBeOpenedAfterInstantWipe" classname="com.fiti.health.sensing.storage.EncryptedStorageInstrumentedTest" time="0.166" />
    <testcase name="supportOpenHelperFactoryAccepts67ByteRawKeyAndWalReopen" classname="com.fiti.health.sensing.storage.EncryptedStorageInstrumentedTest" time="0.250" />
  </testsuite>
</testsuites>
```
*Note: No failures detected. `FiTiFontScaleUiTest` now correctly passes.*

## 8. Hashes
```
3c221bfc1985c7d4b735fdbd5a6d9c2ab4fb9293fedb5f7707d2a88e4979d373  app/src/androidTest/java/com/fiti/health/sensing/AppContextInstrumentedTest.kt
cc055fbbea722e4ef1de9aa768cf45c032463e227cd504eea03fcb9fe1f1d68a  app/src/androidTest/java/com/fiti/health/sensing/FiTiFontScaleUiTest.kt
2bd3d972f2eea1dd3108b503b49b567cb326985189ec36fd7587db175d1035b0  app/src/androidTest/java/com/fiti/health/sensing/FiTiHealthUiTest.kt
5541432ae2a357a8e8a7e92b75aff4c0ef888c4b1bbbf0beee7c29ae6eedc03f  app/src/androidTest/java/com/fiti/health/sensing/storage/EncryptedStorageInstrumentedTest.kt
5183cfa3ef13c2ee45fdd38aa4f4cc802e58300080b31d076580d690cd976e9a  app/src/main/AndroidManifest.xml
...
fb7fef4803b739dcf42f95163aae2234e21b0718d1b98a944d5c8e8fc9b7c849  docs/reference/android-compose-motion-haptics-units.md
befd304790d6e84cb70e6e24927155d3f09acb41b674e47a5c9097485895167c  docs/reference/apple-hig-layout-typography-darkmode.md
76c59d81ebb08180515ae66c284dec11c6dca86238a35c51a246ee96619bb7c4  docs/reference/apple-hig-motion-haptics-accessibility.md
c29e3125eea9967e357d54965ed9fe229f9daa50d4df605ed40be00296c91b23  docs/research/R1-sqlcipher-room-keystore.md
1ff990f385e373d41f1042a9956c930e565e80b79bebbcdf17c1995091b32622  docs/research/R2-median-mad-robust-z.md
```

## Summary Table

| Check | Command | Result |
| --- | --- | --- |
| Phone Wake/Status | `adb shell input... dumpsys power` | Connected. Screen awake. |
| Repo Status | `git status --short` etc | M4 changes present. Stale files fully removed. |
| Gradle Check & XML Counts | `./gradlew check --rerun-tasks` / `grep '<testsuite'` | Guard checks passed. Total Tests: 84. Mobility: 19. |
| Mobility Isolation | `grep -rnE 'import (android\|...)'` | Pass (exit code 1, 0 output). Zero imports. |
| Storage/Baseline Isolation | `grep -rniE 'storage\|baseline'` | Pass (exit code 1, 0 output). |
| Manifest Guard | `grep -n "LOCATION" AndroidManifest.xml` | Pass (exit code 1, 0 output). No Location perm. |
| Test Quality (Distances) | `grep -nE '10007[0-9]\\|111195\\|20015' *.kt` | Empty (No hardcoded test distances) |
| Test Quality (Shuffle) | `grep -nE 'shuffle\\|Random\\(' *.kt` | 6 matches |
| Test Quality (Centroid) | `grep -n 'AMBIGUOUS_CENTROID' *.kt` | Tests: 2 hits. Main: 3 hits. |
| Test Quality (Floats) | `grep -nE '1e-6\\|1e-9\\|1\\.0' *.kt` | 25 matches |
| Test Quality (Metrics) | `grep -nE '100\\.0\\|6_371_008\\.8\\|6371008\\.8'` | 5 matches |
| Instrumented Tests | `./gradlew connectedDebugAndroidTest` | 13 PASSED on device. |
| Hashes Verification | `sha256sum` | Successful output creation |

## NOT verifiable by an agent
- TalkBack announcements and haptic feel on a physical device.

## Not covered
- API 31/32 emulator runs.
- Android 14+ hardware.
