# Verification Report for R1b

## 1. Device Facts, Raw
```
List of devices attached
adb-RFCRC1V7QSP-1Yd0zW._adb-tls-connect._tcp device product:c1sxxx model:SM_N981B device:c1s transport_id:5

SM-N981B
13
33
arm64-v8a,armeabi-v7a,armeabi
armeabi-v7a,armeabi
arm64-v8a
feature:android.hardware.strongbox_keystore
```

## 2. Toolchain
Command run in `~/scratch/r1-probe`:
`./gradlew :app:kspDebugKotlin :app:assembleDebug`

Output:
```
> Task :app:generateDebugGlobalSynthetics
> Task :app:compressDebugJavaRes NO-SOURCE
> Task :app:mergeDebugJavaResource
> Task :app:checkDebugDuplicateClasses
> Task :app:desugarDebugFileDependencies
> Task :app:mergeExtDexDebug
> Task :app:mergeLibDexDebug
> Task :app:mapDebugSourceSetPaths
> Task :app:checkDebugAarMetadata FAILED
> Task :app:compileDebugNavigationResources

FAILURE: Build failed with an exception.

* What went wrong:
Execution failed for task ':app:checkDebugAarMetadata' (registered by plugin 'com.android.internal.application').
> A failure occurred while executing com.android.build.gradle.internal.tasks.CheckAarMetadataWorkAction
   > An issue was found when checking AAR metadata:
     
       1.  Dependency 'net.zetetic:sqlcipher-android:4.20.0' requires libraries and applications that
           depend on it to compile against version 36 or later of the
           Android APIs.
     
           :app is currently compiled against android-35.
     
           Recommended action: Update this project to use a newer compileSdk
           of at least 36, for example 37.2.
     
           Note that updating a library or application's compileSdk (which
           allows newer APIs to be used) can be done separately from updating
           targetSdk (which opts the app in to new runtime behavior) and
           minSdk (which determines which devices the app can be installed
           on).

* Try:
> Run with --stacktrace option to get the stack trace.
> Run with --info or --debug option to get more log output.
> Run with --scan to get full insights from a Build Scan (powered by Develocity).
> Get more help at https://help.gradle.org.

BUILD FAILED in 2m 55s
17 actionable tasks: 17 executed
```

## 3. R1a Design Tests
NOT RUN: Stopped execution because the toolchain step failed to compile the required dependencies without violating instructions (could not silently update compileSdk to 36).

## 4. Benchmarks
NOT RUN: Toolchain compilation failed.

## 5. 32-bit Compatibility
NOT RUN: Toolchain compilation failed.

## 6. APK Size
NOT RUN: Toolchain compilation failed.

## 7. Logcat Hygiene
NOT RUN: Toolchain compilation failed.

## 8. Emulators
NOT RUN: Toolchain compilation failed.

## Summary Table

| Check | Result | Device |
| --- | --- | --- |
| Device Facts | Complete | SM-N981B (API 33) |
| Toolchain Compilation | FAILED (compileSdk 36 required by SQLCipher) | N/A |
| R1a Design Tests | NOT RUN | N/A |
| Benchmarks | NOT RUN | N/A |
| 32-bit compilation | NOT RUN | N/A |
| APK size | NOT RUN | N/A |
| Logcat Hygiene | NOT RUN | N/A |
| Emulator runs | NOT RUN | N/A |

## NOT verifiable by an agent
- Cannot manually inspect device hardware features beyond programmatic API reports (e.g. verifying true physical presence of StrongBox).
- Physical performance feel / user experience of latency.

## Open questions
- Since `net.zetetic:sqlcipher-android:4.20.0` requires `compileSdk 36`, should we raise the probe app's `compileSdk` to 36 or 37, or should we downgrade SQLCipher to an older version that supports `compileSdk 35`?
