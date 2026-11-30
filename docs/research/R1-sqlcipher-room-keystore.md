# R1a Research Report: Encrypted Local Storage (SQLCipher + Room + Android Keystore)

**Milestone:** R1a (Research Gate — no app code, no Gradle changes)
**Date:** 2026-11-29
**Project Context:** FiTi Health Android prototype — AGP `9.5.3` (built-in Kotlin), Kotlin `2.4.21`, `minSdk 31`, Compose BOM `2026.11.01`, offline-first (no `INTERNET` permission before M12), `allowBackup="false"`. Stores 14 days of small daily feature rows locally. Target fleet includes budget Tecno, Infinix, Xiaomi, and Samsung A-series devices in Nairobi, including 32-bit (`armeabi-v7a`) phones.

**Verification Tag Legend (permitted tags for R1a):**
- `SOURCE-VERIFIED` — Directly confirmed in primary documentation, Maven POM/AAR metadata, or inspected library source code.
- `NEEDS-DEVICE` — Cannot be proven from static sources alone; requires execution on physical target hardware (or an emulator/device verification pass in R1b/M2).
- `UNVERIFIED` — Not explicitly confirmed in primary sources or dependent on untested version combinations.

---

## 1. Dependencies, Versions, and AGP 9 Code-Generation Compatibility

### 1.1 Dependency Version Table

All Maven coordinates and publication dates were retrieved live from Maven Central (`repo1.maven.org`), Google Maven (`dl.google.com`), GitHub Releases, and official Android Jetpack release notes on `2026-11-29`.

| Role | Maven Coordinates | Latest Stable Version | Release Date | Primary Maven / Source URL | Tag |
| --- | --- | --- | --- | --- | --- |
| Encrypted SQLite engine (Community) | `net.zetetic:sqlcipher-android` | `4.20.0` | 2026-10-27 | https://repo1.maven.org/maven2/net/zetetic/sqlcipher-android/4.20.0/ ; https://github.com/sqlcipher/sqlcipher-android/releases/tag/v4.20.0 | `SOURCE-VERIFIED` |
| Room runtime (includes Kotlin extensions) | `androidx.room:room-runtime` | `2.8.5` | 2026-09-09 | https://dl.google.com/dl/android/maven2/androidx/room/room-runtime/2.8.5/ ; https://developer.android.com/jetpack/androidx/releases/room | `SOURCE-VERIFIED` |
| Room annotation processor | `androidx.room:room-compiler` | `2.8.5` | 2026-09-09 | https://dl.google.com/dl/android/maven2/androidx/room/room-compiler/2.8.5/ ; https://developer.android.com/jetpack/androidx/releases/room | `SOURCE-VERIFIED` |
| SupportSQLite API (transitive via SQLCipher `4.20.0` = `2.7.0`; latest stable = `2.7.1`) | `androidx.sqlite:sqlite` | `2.7.0` (transitive) / `2.7.1` (latest stable) | 2026-09-09 (`2.7.1`) | https://dl.google.com/dl/android/maven2/androidx/sqlite/sqlite/2.7.1/ ; https://repo1.maven.org/maven2/net/zetetic/sqlcipher-android/4.20.0/sqlcipher-android-4.20.0.pom | `SOURCE-VERIFIED` |
| Room code-gen Gradle plugin (KSP) | `com.google.devtools.ksp:symbol-processing-gradle-plugin` | `2.3.14` | 2026-11-13 | https://repo1.maven.org/maven2/com/google/devtools/ksp/symbol-processing-gradle-plugin/2.3.14/ ; https://github.com/google/ksp/releases/tag/2.3.14 | `SOURCE-VERIFIED` |

Notes on pre-releases and transitive alignment:
- `androidx.room:room-ktx` is intentionally omitted: Room's release notes (`2.7.0-alpha01`) state that `room-ktx` was merged into `room-runtime` and is now a blank artifact, so projects on Room `2.7+` should depend only on `room-runtime` and `room-compiler` (https://developer.android.com/jetpack/androidx/releases/room) [`SOURCE-VERIFIED`].
- `net.zetetic:sqlcipher-android` also lists pre-release `v5.0.0-beta.1` (2026-10-22; https://github.com/sqlcipher/sqlcipher-android/releases/tag/v5.0.0-beta.1) — **do not use** a beta for sensitive research data; stay on stable `4.20.0` (SQLite `3.54.1` baseline) [`SOURCE-VERIFIED`].
- `androidx.room:room-runtime:2.8.5` declares transitive `androidx.sqlite:sqlite:2.6.2` (`room-runtime-2.8.5.pom`, 2026-09-09), whereas `net.zetetic:sqlcipher-android:4.20.0` declares runtime dependency `androidx.sqlite:sqlite:2.7.0` (`sqlcipher-android-4.20.0.pom`, 2026-10-27). Gradle resolves the higher version (`2.7.0`). The `sqlcipher-android` README documents the `androidx.sqlite:sqlite:2.7.0` pairing in its `4.19.1` example (https://github.com/sqlcipher/sqlcipher-android/blob/master/README.md), and the `4.20.0` pairing comes from the `4.20.0` POM only (https://repo1.maven.org/maven2/net/zetetic/sqlcipher-android/4.20.0/sqlcipher-android-4.20.0.pom) [`SOURCE-VERIFIED`].
- Room `2.8.5` specifically fixes suspending queries and invalidation tracker operations throwing `IllegalStateException` after `close()` (`b/543076356`, https://developer.android.com/jetpack/androidx/releases/room, 2026-09-09), which is directly helpful during Instant Wipe [`SOURCE-VERIFIED`].

### 1.2 Code Generator Under AGP `9.5.3` Built-in Kotlin + Kotlin `2.4.21`: KSP vs KAPT

- **Use KSP (`com.google.devtools.ksp`), NOT KAPT:**
  - Under AGP 9 built-in Kotlin, the legacy `org.jetbrains.kotlin.kapt` plugin is **incompatible** and breaks builds (https://developer.android.com/build/migrate-to-built-in-kotlin, 2026) [`SOURCE-VERIFIED`].
  - Android provides `com.android.legacy-kapt` solely as a temporary compatibility bridge for processors that lack KSP support; `androidx.room:room-compiler` natively ships a KSP `SymbolProcessorProvider`, so Android documentation instructs migrating Room to KSP (https://developer.android.com/build/migrate-to-built-in-kotlin, 2026) [`SOURCE-VERIFIED`].
- **KSP `2.3.14` compatibility status with AGP `9.5.3` and Kotlin `2.4.21`:**
  - Starting at KSP `2.3.0`, KSP decoupled its version numbering from exact Kotlin patch versions (standalone KSP2) (https://github.com/google/ksp/releases, 2025–2026) [`SOURCE-VERIFIED`].
  - KSP `2.3.1` (2025-11-04) explicitly added support for AGP 9.0 and built-in Kotlin (`#2674`, https://github.com/google/ksp/releases/tag/2.3.1) [`SOURCE-VERIFIED`].
  - KSP `2.3.10` (2026-07-09) explicitly fixed Kotlin `2.4.0` default module name `:` sanitization (`#2964`) and AGP 9 built-in Kotlin `R`-class resolution (`#2857`, https://github.com/google/ksp/releases/tag/2.3.10) [`SOURCE-VERIFIED`].
  - KSP `2.3.14` (2026-11-13) is the latest stable 2.3.x maintenance release (https://github.com/google/ksp/releases/tag/2.3.14) [`SOURCE-VERIFIED`].
  - **Honest gap:** Neither KSP `2.3.14`'s release notes nor AGP `9.5.3` release notes explicitly enumerate the exact tuple `(AGP 9.5.3, Kotlin 2.4.21, KSP 2.3.14, room-compiler 2.8.5)` as a tested matrix row. Exact Gradle sync and `kspDebugKotlin` compilation of that tuple is **`UNVERIFIED`** until tested in R1b/M2.

---

## 2. SQLCipher + Room Integration, Passphrase Lifecycle, and Licensing

### 2.1 Supported Room Attachment Mechanism

- **Native library load:** Before touching any Room/SQLCipher class, the process must execute `System.loadLibrary("sqlcipher")` (https://github.com/sqlcipher/sqlcipher-android/blob/master/README.md, `4.20.0`, inspected 2026-11-29) [`SOURCE-VERIFIED`].
- **Disable default Java client Logcat output:** By default `sqlcipher-android` routes `Logger` calls (including `Database keying operation returned:0` in `SQLiteConnection.java:234`) to Logcat. Call `Logger.setTarget(NoopTarget())` at initialization so SQLCipher emits no operational logs to Logcat (https://github.com/sqlcipher/sqlcipher-android/blob/master/README.md ; `sqlcipher-android-4.20.0-sources.jar`, `SQLiteConnection.java:234`, 2026-10-27) [`SOURCE-VERIFIED`].
- **OpenHelperFactory for Room `2.8.5`:**
  - `net.zetetic:sqlcipher-android:4.20.0` exposes two Room entry points: `SupportOpenHelperFactory` (for Room 2.x) and `SQLCipherDriver` (for Room 3.x) (https://github.com/sqlcipher/sqlcipher-android/blob/master/README.md, 2026-10-27) [`SOURCE-VERIFIED`].
  - Because current stable Room is `2.8.5` (Room 2.x), attach SQLCipher via `SupportOpenHelperFactory(passphraseBytes)` passed to `Room.databaseBuilder(context, AppDatabase::class.java, dbName).openHelperFactory(factory).build()` [`SOURCE-VERIFIED`].

### 2.2 How the Passphrase Is Passed and Cleared from Memory (Critical Source Finding)

Direct inspection of `sqlcipher-android-4.20.0-sources.jar` (https://repo1.maven.org/maven2/net/zetetic/sqlcipher-android/4.20.0/sqlcipher-android-4.20.0-sources.jar, 2026-10-27) reveals a critical behavioral difference from the legacy, deprecated `android-database-sqlcipher` library [`SOURCE-VERIFIED`]:

1. `SupportOpenHelperFactory(byte[] password, ...)` assigns `this.password = password;` directly — it does **not** clone the array and has **no `clearPassphrase` boolean option** (`SupportOpenHelperFactory.java:10–25`) [`SOURCE-VERIFIED`].
2. `SupportHelper` passes that same `byte[]` reference to `SQLiteOpenHelper`, which stores `mPassword = password;` (`SQLiteOpenHelper.java:214`) and forwards it to `SQLiteDatabase.openDatabase(...)` (`SQLiteOpenHelper.java:360`), which stores `this.password = password;` in `SQLiteDatabaseConfiguration` (`SQLiteDatabaseConfiguration.java:134, 175`) [`SOURCE-VERIFIED`].
3. `SQLiteConnection.open()` passes `mConfiguration.password` into `nativeKey(mConnectionPtr, mConfiguration.password)` whenever a connection is opened (`SQLiteConnection.java:232–235`) [`SOURCE-VERIFIED`].
4. Neither `SupportOpenHelperFactory`, `SupportHelper`, `SQLiteOpenHelper.close()`, nor `SQLiteDatabase` ever calls `Arrays.fill(..., 0)` on `password` (`sqlcipher-android-4.20.0-sources.jar`, 2026-10-27) [`SOURCE-VERIFIED`].

**Engineering rules derived from this source behavior:**
- **Never pass a `String` passphrase** (immutable JVM/ART `String` instances cannot be overwritten in place). Pass a single mutable `ByteArray` created by unwrapping the DEK from Keystore [`SOURCE-VERIFIED`].
- **Do NOT zero `passphraseBytes` immediately after `Room.databaseBuilder(...).build()`:** Room opens the database lazily, and WAL mode's `SQLiteConnectionPool` may open additional reader connections later that call `SQLiteConnection.open()` -> `nativeKey(mConnectionPtr, mConfiguration.password)`. Zeroing the shared `ByteArray` while the DB is open will break subsequent pool connections [`SOURCE-VERIFIED`].
- **Zero on close / Instant Wipe:** Because `SupportOpenHelperFactory`, `SQLiteOpenHelper`, and `SQLiteDatabaseConfiguration` all hold the **exact same `ByteArray` reference**, the app's single `DatabaseSessionManager` holds that reference, closes Room (`db.close()`), and immediately overwrites the array with `passphraseBytes.fill(0)` [`SOURCE-VERIFIED`].
- **Honest memory-clearing caveat:** In ART/JVM, compacting garbage collection can relocate a `ByteArray` and leave an unzeroed stale copy in free heap pages until overwritten; native SQLCipher C-heap key material is freed on `sqlite3_close()`. Therefore, `passphraseBytes.fill(0)` is **best-effort defense-in-depth**, not a formal guarantee against live-RAM forensic extraction of an active or recently active process [`UNVERIFIED` for ART heap remnants; `NEEDS-DEVICE` to validate zero-crash lifecycle under WAL pool reopening].

### 2.3 SQLCipher License Terms and Required In-App Attribution

- **SQLCipher Community Edition license:** BSD-3-Clause-style license (`Copyright (c) 2008-2023, ZETETIC LLC`, https://raw.githubusercontent.com/sqlcipher/sqlcipher-android/master/LICENSE ; https://www.zetetic.net/sqlcipher/license/, inspected 2026-11-29) [`SOURCE-VERIFIED`].
  - Permitted for open-source and commercial/research distribution.
  - **Mandatory condition:** Binary redistributions must reproduce the Zetetic copyright notice, the three license conditions, and the warranty disclaimer in a **user-accessible location** (e.g., an in-app "Open-source licenses" screen or linked product documentation). Because FiTi Health has no `INTERNET` permission before M12, the attribution **must be bundled offline inside the app UI** (e.g., a static read-only "Licenses" screen reachable from the Audit or Privacy screen in a later milestone) [`SOURCE-VERIFIED`].
- **Bundled subcomponents inside `net.zetetic:sqlcipher-android:4.20.0`:**
  - **SQLite (`3.54.1`)** and **SQLite Android Bindings** — Public Domain (https://www.zetetic.net/sqlcipher/license/ ; https://github.com/sqlcipher/sqlcipher-android/releases/tag/v4.20.0, 2026-10-27) [`SOURCE-VERIFIED`].
  - **LibTomCrypt** (crypto backend compiled via JNI submodule `sqlcipher/src/main/jni/libtomcrypt/src`, https://raw.githubusercontent.com/sqlcipher/sqlcipher-android/master/.gitmodules, inspected 2026-11-29) — The LibTom License / Public Domain / Unlicense (https://raw.githubusercontent.com/sqlcipher/libtomcrypt/develop/LICENSE, inspected 2026-11-29). Note: Community `sqlcipher-android:4.20.0` builds against LibTomCrypt rather than OpenSSL [`SOURCE-VERIFIED`].
  - **AOSP Android SQLite Java wrapper code** (`SQLiteOpenHelper.java`, `SQLiteDatabase.java` headers inside `sqlcipher-android-4.20.0-sources.jar`) — Apache License, Version 2.0 (`Copyright (C) 2007 The Android Open Source Project`) [`SOURCE-VERIFIED`].
- **Minimum required offline legal notice bundle:** Zetetic BSD-3-Clause full text + Apache 2.0 notice (AOSP SQLite bindings + Jetpack Room/SQLite) + SQLite & LibTomCrypt public-domain attributions [`SOURCE-VERIFIED`].

---

## 3. APK Size and ABI Strategy (Including 32-Bit Budget Phones)

### 3.1 Measured Per-ABI Native Library Sizes (`sqlcipher-android-4.20.0.aar`)

Directly measured by inspecting `sqlcipher-android-4.20.0.aar` from Maven Central (https://repo1.maven.org/maven2/net/zetetic/sqlcipher-android/4.20.0/sqlcipher-android-4.20.0.aar, 2026-10-27; total AAR size = `3.9 MiB`) [`SOURCE-VERIFIED`]:

| Archive Entry | Uncompressed Size | Deflated (ZIP) Size | Target Devices |
| --- | --- | --- | --- |
| `jni/arm64-v8a/libsqlcipher.so` | `2,110,992 B` (`2.01 MiB`) | `1,032,865 B` (`0.99 MiB`) | 64-bit ARM phones (modern Samsung A-series, Xiaomi, Tecno/Infinix) |
| `jni/armeabi-v7a/libsqlcipher.so` | `1,057,676 B` (`1.01 MiB`) | `673,014 B` (`0.64 MiB`) | 32-bit ARM / 32-bit userspace budget phones (entry-level Tecno/Infinix/Android Go) |
| `jni/x86/libsqlcipher.so` | `2,260,832 B` (`2.16 MiB`) | `1,111,033 B` (`1.06 MiB`) | 32-bit x86 emulators (obsolete on Android 12+ phones) |
| `jni/x86_64/libsqlcipher.so` | `2,249,352 B` (`2.15 MiB`) | `1,105,051 B` (`1.05 MiB`) | 64-bit x86_64 Android emulators |
| `classes.jar` | `134,816 B` (`0.13 MiB`) | `126,332 B` (`0.12 MiB`) | All ABIs (Java bindings) |
| **All 4 ABIs combined (`.so` only)** | **`7,678,852 B` (`7.32 MiB`)** | **`3,921,963 B` (`3.74 MiB`)** | Universal unfiltered APK |
| **ARM-only (`arm64-v8a` + `armeabi-v7a`)** | **`3,168,668 B` (`3.02 MiB`)** | **`1,705,879 B` (`1.63 MiB`)** | All physical ARM phones (32-bit + 64-bit) |

**Packaging nuance on `minSdk 31`:** With AGP's default `packaging.jniLibs.useLegacyPackaging = false` (`android:extractNativeLibs="false"`), `.so` files are stored **uncompressed** and page-aligned inside the APK so Android can memory-map them directly without extracting a duplicate copy to `/data/app/.../lib/` (https://developer.android.com/build/releases/past-releases/agp-3-6-0-release-notes#extractNativeLibs, 2020–2026) [`SOURCE-VERIFIED`]. Consequently, unfiltered x86/x86_64 binaries add **`4.30 MiB` of wasted uncompressed APK size** on every phone.

### 3.2 Recommended `abiFilters` Decision

- **Release / field-distribution APK (`release` build type):** Set `ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }` (or emit per-ABI APKs via `splits.abi` / Play App Bundle `.aab` if distributing via Play Store).
  - **Rationale:** Budget Tecno, Infinix, and entry-level Samsung A-series devices sold in Nairobi frequently ship with 64-bit SoCs running **32-bit Android Go / 32-bit userspace** (`armeabi-v7a` only). Dropping `armeabi-v7a` would cause `UnsatisfiedLinkError` on `System.loadLibrary("sqlcipher")` on those phones; keeping both `arm64-v8a` and `armeabi-v7a` covers 100% of ARM phones while saving `4.30 MiB` uncompressed (`2.11 MiB` compressed) over unfiltered builds [`SOURCE-VERIFIED`].
- **Debug / CI build type:** Do **not** restrict `debug` to ARM-only (keep `x86_64`, or gate `abiFilters` behind release builds) so x86_64 emulator instrumentation tests still run without native link failure [`SOURCE-VERIFIED`].
- **What must be measured (R1b / M2):**
  1. Final release APK size delta vs M1b baseline (universal ARM APK, and optional `armeabi-v7a` vs `arm64-v8a` split APKs) [`NEEDS-DEVICE` / R1b build measurement].
  2. Room + SQLCipher + SQLite DEX method/byte delta after R8 minification [`NEEDS-DEVICE` / R1b build measurement].
  3. On-device install footprint (`pm path` + APK size) on at least one `armeabi-v7a` and one `arm64-v8a` phone [`NEEDS-DEVICE`].

---

## 4. Key Architecture, Hardware Backing Detection, and OEM Failure Modes

### 4.1 Recommended Key Design (Single Design)

**Recommended architecture: Envelope-wrapped 32-byte random Database Encryption Key (DEK), protected by a non-exportable Android Keystore AES-256-GCM Key Encryption Key (KEK).**

1. **DEK generation:** Generate 32 cryptographically random bytes (`256 bits`) via `java.security.SecureRandom` (which uses BoringSSL/OS CSPRNG on Android 12+; https://developer.android.com/reference/java/security/SecureRandom) [`SOURCE-VERIFIED`].
2. **KEK generation in `AndroidKeyStore` (`alias = "com.fiti.health.sensing.db_kek.v1"`):**
   - Algorithm: `KeyProperties.KEY_ALGORITHM_AES`, `256`-bit key size.
   - Purposes: `KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT`.
   - Mode & Padding: `KeyProperties.BLOCK_MODE_GCM`, `KeyProperties.ENCRYPTION_PADDING_NONE`, `setRandomizedEncryptionRequired(true)` (Android Keystore generates a fresh 96-bit IV internally on every encrypt call; https://developer.android.com/reference/android/security/keystore/KeyGenParameterSpec.Builder, API 23+) [`SOURCE-VERIFIED`].
   - **User authentication binding:** `setUserAuthenticationRequired(false)` and `setInvalidatedByBiometricEnrollment(false)` (only applies when user auth is required).
     - *Rationale:* FiTi Health will collect passive background sensor features (screen/sleep, location, activity, interaction in future milestones) while the device is locked or between user interactions. A KEK requiring biometric/lockscreen auth (`setUserAuthenticationRequired(true)`) fails whenever a background worker opens the DB while locked, and triggers `KeyPermanentlyInvalidatedException` whenever a user enrolls a new fingerprint or changes lockscreen settings (https://developer.android.com/privacy-and-security/keystore#UserAuthentication, 2026) [`SOURCE-VERIFIED`].
     - *Trade-off accepted:* An attacker with an already-unlocked device and root/app-UID execution can invoke Keystore while the key exists, until Instant Wipe is triggered. This matches the FiTi threat model (fast, discreet local wipe + encrypted storage at rest, without breaking passive collection or crashing on fingerprint re-enrollment).
   - **Opportunistic StrongBox with TEE fallback:** Query `context.packageManager.hasSystemFeature(PackageManager.FEATURE_STRONGBOX_KEYSTORE)` (API 28+, https://developer.android.com/reference/android/content/pm/PackageManager#FEATURE_STRONGBOX_KEYSTORE) and attempt `setIsStrongBoxBacked(true)`. Catch `StrongBoxUnavailableException` (API 28+, https://developer.android.com/reference/android/security/keystore/StrongBoxUnavailableException) — plus general `ProviderException` for buggy OEM HALs — and retry key generation without StrongBox so Keystore falls back to TEE [`SOURCE-VERIFIED`].
   - **Do NOT set `setUnlockedDeviceRequired(true)`** on API 31+ unless future milestones explicitly pause all background DB writes while locked, because `setUnlockedDeviceRequired(true)` rejects decrypt while the screen is locked (https://developer.android.com/reference/android/security/keystore/KeyGenParameterSpec.Builder#setUnlockedDeviceRequired(boolean), API 28+) [`SOURCE-VERIFIED`].
3. **Wrapped DEK storage:**
   - Encrypt the 32-byte DEK with `Cipher.getInstance("AES/GCM/NoPadding")` (`128`-bit GCM authentication tag).
   - Store a versioned binary blob `[1-byte format version (0x01) || 1-byte IV length (12) || 12-byte IV || 48-byte ciphertext+GCM-tag]` atomically (write temp file + `fsync` + atomic rename) in `File(context.noBackupFilesDir, "fiti_db_key.bin")`.
   - *Why `noBackupFilesDir`:* Explicitly excluded from Android Auto Backup and device-to-device backup even if manifest backup rules were ever misconfigured (https://developer.android.com/reference/android/content/Context#getNoBackupFilesDir(), API 21+; reinforces `R-001` `allowBackup="false"`) [`SOURCE-VERIFIED`].
4. **DEK usage:** On DB open, read `fiti_db_key.bin`, decrypt DEK in memory via Keystore KEK (`GCMParameterSpec(128, iv)`), pass `dekBytes` to `SupportOpenHelperFactory(dekBytes)` (or raw-key formatted bytes — see Section 7), and keep `dekBytes` only inside the singleton `DatabaseSessionManager` until `close()` + `dekBytes.fill(0)`.

### 4.2 Rejected Alternatives (With Sourced Reasons)

| Rejected Alternative | Reason for Rejection | Primary Source & Tag |
| --- | --- | --- |
| `androidx.security:security-crypto` (`EncryptedSharedPreferences` / `EncryptedFile`) | Officially **deprecated** starting `1.1.0-alpha07` / `1.1.0`; known for blocking main-thread I/O and frequent Tink keyset corruption (`AEADBadTagException` / `InvalidProtocolBufferException`) on OEM devices. Adds Tink dependency weight for a single 32-byte blob. | https://developer.android.com/jetpack/androidx/releases/security (`1.1.0-alpha07` / `1.1.0`, 2025–2026) [`SOURCE-VERIFIED`] |
| User-chosen passphrase (PBKDF2 only, no Keystore) | High UX friction for vulnerable participants; cannot unlock DB during passive background sensing; weak human passphrases risk offline brute-force; cannot support one-tap discreet Instant Wipe without leaving user-memorizable derivation path. | https://www.zetetic.net/sqlcipher/design/ [`SOURCE-VERIFIED`] |
| Hardcoded / obfuscated key or device-ID derived key | Trivially extractable via APK reverse engineering (`jadx`/strings); Instant Wipe cannot revoke a static key, so historical flash copies remain permanently decryptable. | https://developer.android.com/privacy-and-security/keystore [`SOURCE-VERIFIED`] |
| Keystore key with `setUserAuthenticationRequired(true)` | Fails in background sensing workers when device is locked; permanently invalidated (`KeyPermanentlyInvalidatedException`) on biometric enrollment changes or lockscreen removal, causing silent data loss on budget phones. | https://developer.android.com/privacy-and-security/keystore#UserAuthentication [`SOURCE-VERIFIED`] |
| Plain unencrypted Room relying solely on Android File-Based Encryption (FBE) | FBE protects against powered-off disk theft, NOT against unlocked-device extraction or Instant Wipe revocation (Android FBE keys remain valid until factory reset, so deleted SQLite pages on flash remain readable under FBE until overwritten). | https://source.android.com/docs/security/features/encryption/file-based [`SOURCE-VERIFIED`] |

### 4.3 Detecting Secure Hardware Backing (`KeyInfo`) and StrongBox

For a symmetric `SecretKey` (AES-256), use **`SecretKeyFactory`** (NOT `KeyFactory`, which is for asymmetric `PrivateKey` only) (https://developer.android.com/reference/android/security/keystore/KeyInfo, API 23+ / `getSecurityLevel()` API 31+) [`SOURCE-VERIFIED`]:

```kotlin
// Reference pattern only (no app code written in R1a)
val factory = SecretKeyFactory.getInstance(secretKey.algorithm, "AndroidKeyStore")
val keyInfo = factory.getKeySpec(secretKey, KeyInfo::class.java) as KeyInfo
val level = keyInfo.securityLevel // Added in API 31 (minSdk is 31; isInsideSecureHardware() deprecated in API 31)
```

`KeyProperties` constants returned by `KeyInfo.getSecurityLevel()` on API 31+ (https://developer.android.com/reference/android/security/keystore/KeyProperties, API 31+) [`SOURCE-VERIFIED`]:
- `SECURITY_LEVEL_STRONGBOX` (`2`) — Isolated dedicated secure element / StrongBox KeyMint hardware.
- `SECURITY_LEVEL_TRUSTED_ENVIRONMENT` (`1`) — Main-SoC TEE (e.g., ARM TrustZone) Keymaster/KeyMint hardware.
- `SECURITY_LEVEL_SOFTWARE` (`0`) — Software-only Keystore (no hardware isolation; keyblob encrypted/handled in OS userspace/software).
- `SECURITY_LEVEL_UNKNOWN` (`-2`) / `SECURITY_LEVEL_UNKNOWN_SECURE` (`-1`) — Unknown or unspecified secure hardware tier.

**Policy for FiTi Health:** Record the detected `securityLevel` internally (in-memory diagnostic / test assertion, never fake UI) so R1b/M2 device testing knows whether each target Nairobi phone uses StrongBox, TEE, or Software. On budget devices, **TEE (`SECURITY_LEVEL_TRUSTED_ENVIRONMENT`)** is the realistic hardware baseline; **StrongBox** is opportunistic; **Software (`SECURITY_LEVEL_SOFTWARE`)** must be flagged in verification reports because cryptographic-erasure strength drops significantly (see Section 5) [`SOURCE-VERIFIED`].

### 4.4 What `KeyStore.deleteEntry(alias)` Does and Does NOT Guarantee

- **What it DOES:**
  - Invokes Android `keystore2` daemon deletion and (for hardware-backed KeyMint/Keymaster keys) `IKeyMintDevice::deleteKey(keyBlob)` (https://source.android.com/docs/security/features/keystore/implementer-ref#delete_key ; https://developer.android.com/reference/java/security/KeyStore#deleteEntry(java.lang.String)) [`SOURCE-VERIFIED`].
  - Removes the key metadata and encrypted keyblob from `keystore2`'s SQLite database (`/data/misc/keystore/`), making the alias immediately unusable through the Android Keystore API by the app [`SOURCE-VERIFIED`].
  - **Only if** the KeyMint/Keymaster hardware supports `Tag::ROLLBACK_RESISTANCE` (typically via Replay Protected Memory Block / RPMB or StrongBox monotonic non-volatile storage), the hardware invalidates the deleted key's per-key state so even a raw flash rollback of `/data/misc/keystore/` cannot resurrect the deleted keyblob (https://source.android.com/docs/security/features/keystore/tags#rollback_resistance, AOSP) [`SOURCE-VERIFIED`].
- **What it DOES NOT guarantee:**
  - **Rollback resistance is NOT guaranteed on all Android devices:** `Tag::ROLLBACK_RESISTANCE` is optional in Keymaster/KeyMint implementations when RPMB space is absent or exhausted; without rollback resistance, `IKeyMintDevice::deleteKey` is a no-op inside the TEE and relies on `keystore2` deleting the encrypted keyblob from flash — meaning a forensic attacker with a **prior** physical flash dump (taken *before* wipe) plus the ability to boot/invoke the device's TEE could potentially replay an old keyblob (https://source.android.com/docs/security/features/keystore/implementer-ref#delete_key) [`SOURCE-VERIFIED`].
  - **Software-backed Keystore (`SECURITY_LEVEL_SOFTWARE`):** If an OEM falls back to software Keystore, the key material resided in normal OS memory/flash rather than TEE/StrongBox, so `deleteEntry` only unlinks the software keystore entry on flash (subject to flash wear-leveling) [`SOURCE-VERIFIED`].
  - **Does NOT wipe the wrapped blob (`fiti_db_key.bin`), database files, or live RAM:** The app must explicitly close the DB, zero in-memory `dekBytes`, and delete both the wrapped blob and all SQLite files [`SOURCE-VERIFIED`].

### 4.5 Known OEM Keystore Failures (Samsung, Xiaomi, Tecno/Infinix / MediaTek)

| OEM / SoC Segment | Observed / Documented Keystore Failure Modes | Mitigation in FiTi Health | Source & Tag |
| --- | --- | --- | --- |
| **Tecno / Infinix (Transsion, MediaTek Helio/Dimensity) & budget Android Go** | Typically lack StrongBox (`StrongBoxUnavailableException`), or occasionally advertise `FEATURE_STRONGBOX_KEYSTORE` while failing keygen/cipher init with `ProviderException` / `KeyStoreException`. Aggressive background memory killers (HiOS / XOS) can terminate writes mid-flight, corrupting un-fsynced key files (`AEADBadTagException` on next read). | Opportunistic StrongBox wrapped in `try/catch(StrongBoxUnavailableException, ProviderException)` falling back to TEE. Write `fiti_db_key.bin` via write-temp + `FileDescriptor.sync()` + atomic `renameTo`. | https://developer.android.com/reference/android/security/keystore/StrongBoxUnavailableException [`SOURCE-VERIFIED` for API]; OEM ROM quirks [`NEEDS-DEVICE`] |
| **Xiaomi (MIUI / HyperOS)** | Historically reported `KeyStoreException` / `UnrecoverableKeyException` / `AEADBadTagException` after MIUI/HyperOS system updates, Dual Apps / Second Space container transitions, or lockscreen credential changes; occasional KeyMint timeout under heavy CPU load. | Avoid `setUserAuthenticationRequired(true)`; serialize Keystore calls off main thread with single-retry on transient `KeyStoreException` (only before declaring key lost); handle unrecoverable key cleanly (Section 6). | https://developer.android.com/privacy-and-security/keystore [`SOURCE-VERIFIED` for exception classes]; MIUI/HyperOS specifics [`NEEDS-DEVICE`] |
| **Samsung A-series (One UI / Knox)** | Samsung Knox / TrustZone TEE is generally solid on mid-range A-series, while budget A0x/A1x (MediaTek/Exynos entry models) often omit StrongBox. Known issue across Samsung updates/Secure Folder restores: Keystore entries do not transfer with Smart Switch backups, causing `AEADBadTagException` or missing alias if app files were migrated. | `allowBackup="false"` (`R-001`) + `noBackupFilesDir` for `fiti_db_key.bin`; detect missing alias or `AEADBadTagException` and execute clean recovery (Section 6). | https://developer.android.com/privacy-and-security/keystore ; https://developer.android.com/identity/data/autobackup [`SOURCE-VERIFIED`]; Samsung A-series Smart Switch behavior [`NEEDS-DEVICE`] |

---

## 5. Instant Wipe Semantics and Honest Cryptographic Claims

### 5.1 Required Wipe Order (Key-First Sequence)

**Status:** Design recommendation, not a sourced fact [`UNVERIFIED` until the R1b probe tests pass].

To minimize the window during which key material remains recoverable if the process is killed mid-wipe (e.g., by an OEM low-memory killer or battery removal) and to prevent background writers from re-creating state mid-wipe, execute a **key-first** sequence:

1. **Write a `"wipe pending"` marker file in `noBackupFilesDir`:** Atomically create and `fsync` `File(context.noBackupFilesDir, "fiti_wipe.pending")` before mutating keys or files.
2. **Block new database writers:** Acquire an exclusive process-wide wipe lock (`Mutex`), cancel/suspend active DB coroutines and workers, and reject any new DB opens while wiping.
3. **Delete the Keystore KEK alias:** Call `keyStore.deleteEntry(KEK_ALIAS)` and verify `!keyStore.containsAlias(KEK_ALIAS)`.
4. **Overwrite then delete the wrapped key blob:** Overwrite `fiti_db_key.bin` in place with zeros (`FileOutputStream` + `fd.sync()`, best-effort on flash) and `delete()` it (plus any `.tmp` file).
5. **Close Room and zero the passphrase array(s):** Call `roomDb.close()` (closing `SQLiteConnectionPool` and triggering `sqlite3_close()` to release native `codec_ctx`), then overwrite the shared passphrase `ByteArray` (and the 67-byte raw-key `ByteArray` if raw-key mode is used) with `fill(0)` and drop references (`db = null`, key array references `= null`).
6. **Delete `.db`, `-wal`, `-shm`, and `-journal` and verify they are gone:** Call `SQLiteDatabase.deleteDatabase(dbFile)` and explicitly delete `fiti.db`, `fiti.db-wal`, `fiti.db-shm`, and `fiti.db-journal`, asserting `!file.exists()` for all four.
7. **Delete the marker:** Remove `fiti_wipe.pending` from `noBackupFilesDir`.

**Idempotency requirement:** The wipe must be idempotent. On the next app launch, before opening or initializing any key or database, check for the `"wipe pending"` marker in `noBackupFilesDir`; if the marker exists, finish steps 3 to 7 before anything else. Do **not** automatically recreate a new key or database at the end of a wipe until a new session explicitly starts.

### 5.2 Honest Claim Boundary (Flash Wear-Leveling & Cryptographic Erasure)

- **Why file overwriting alone is insufficient on phones:** Modern Android eMMC / UFS flash uses a Flash Translation Layer (FTL) with wear-leveling, bad-block remapping, and over-provisioning. Overwriting a file from userspace writes to *newly mapped* physical flash pages, leaving prior ciphertext blocks untouched until controller garbage collection reclaims them (NIST SP 800-88 Rev. 1, *Guidelines for Media Sanitization*, https://csrc.nist.gov/publications/detail/sp/800-88/rev-1/final, 2014) [`SOURCE-VERIFIED`].
- **What cryptographic erasure achieves (and its exact preconditions):**
  - Under NIST SP 800-88, **Cryptographic Erasure (CE)** renders ciphertext unrecoverable *only* if (a) all plaintext was encrypted with strong authenticated encryption (SQLCipher AES-256-CBC + HMAC-SHA512) using a high-entropy random DEK, (b) the DEK never touched persistent storage in plaintext, and (c) the wrapping KEK (and every copy of the wrapped DEK) is permanently destroyed (https://csrc.nist.gov/publications/detail/sp/800-88/rev-1/final ; https://www.zetetic.net/sqlcipher/design/) [`SOURCE-VERIFIED`].
  - **Honest claim FiTi Health IS allowed to make (ONLY when `KeyInfo.getSecurityLevel()` is `TRUSTED_ENVIRONMENT` or `STRONGBOX`):**
    > *"Local research data is encrypted with a random 256-bit key wrapped by the device's hardware-backed Android Keystore (TEE or StrongBox). Instant Wipe closes the database, deletes the Keystore wrapping key, deletes the wrapped key blob, and removes all database files (`db`, `-wal`, `-shm`, `-journal`). On devices with hardware-backed Keystore, standard app-level and filesystem recovery cannot decrypt residual flash blocks without the deleted Keystore key."*
  - **Claims FiTi Health MUST NOT make:**
    - Do **NOT** claim unconditional NIST "Purge" or nation-state forensic unrecoverability across all phones:
      1. If `KeyInfo.getSecurityLevel() == SECURITY_LEVEL_SOFTWARE`, the wrapping key was not isolated in secure hardware; residual key material may persist in flash wear-leveling blocks.
      2. Even with TEE hardware backing, if the device lacks KeyMint `Tag::ROLLBACK_RESISTANCE`, `deleteKey()` cannot guarantee resistance against a forensic attacker who captured a **pre-wipe** raw physical flash image of `/data/misc/keystore/` and can replay it to the same device's TEE (https://source.android.com/docs/security/features/keystore/implementer-ref#delete_key) [`SOURCE-VERIFIED`].
      3. Live-memory (RAM) remnants from ART GC compaction cannot be guaranteed zeroed before process exit [`UNVERIFIED`].

---

## 6. Failure Modes and Safe Recovery

### 6.1 Key-Loss & Unreadable-Database Scenarios

| Failure Mode | Mechanism | Observable Exception / Signal |
| --- | --- | --- |
| **Backup restore / OEM device migration** (e.g., Samsung Smart Switch, ADB backup, Xiaomi Mi Mover) | Android Keystore keys are non-exportable and never backed up (https://developer.android.com/privacy-and-security/keystore). If an OEM tool copies `.db` or `fiti_db_key.bin` despite `allowBackup="false"` and `noBackupFilesDir`, the Keystore alias is missing or belongs to a different key. | `keyStore.getKey(alias, null) == null` OR `AEADBadTagException` on DEK unwrap OR `SQLiteDatabaseCorruptException` / `SQLiteException` (`file is not a database`, error code `26` `SQLITE_NOTADB`) on `SQLiteConnection.open()` (`SELECT COUNT(*) FROM sqlite_schema;`). |
| **App-data clear (Settings -> Clear Storage)** | Android wipes `/data/data/<pkg>/` AND clears app Keystore entries. | Neither `fiti_db_key.bin` nor `fiti.db` nor KEK alias exists — clean fresh-install state. |
| **OEM Keystore reset / firmware update / hardware HAL reset** | Keystore alias disappears or returns corrupted/invalidated handle while `fiti_db_key.bin` and `fiti.db` remain on disk. | `UnrecoverableKeyException`, `KeyPermanentlyInvalidatedException`, `InvalidKeyException`, `AEADBadTagException`, or `KeyStoreException`. |
| **Lockscreen change / biometric re-enrollment** | Mitigated by `setUserAuthenticationRequired(false)` so normal lockscreen/fingerprint changes should **not** invalidate the KEK. However, a few OEM ROMs reportedly reset Keystore on full credential-storage wipe ("Clear credentials" in Security settings). | Missing KEK alias or `AEADBadTagException` -> handled by the same recovery path. |
| **Partial/corrupt write during crash or low-memory kill** | Truncated `fiti_db_key.bin` or corrupt SQLite WAL/header. | Malformed blob header/length check fails, `AEADBadTagException`, or `SQLiteException` / `SQLiteDatabaseCorruptException`. |

### 6.2 Deterministic Detection and Non-Crashing, Non-Leaking Recovery Protocol

1. **Detect before UI crashes (and finish pending wipes first):** Perform DB/key initialization inside a dedicated `StorageBootstrap` layer returning a sealed result (`Ready`, `RecoveredAfterReset(eventName)`, `HardwareError`) rather than throwing uncaught exceptions on the main thread. If the Section 5.1 `"wipe pending"` marker exists in `noBackupFilesDir`, complete steps 3 to 7 of Section 5.1 before anything else.
2. **No destructive reset on transient failures:** A destructive reset **must not** run on a transient or ambiguous failure. **Only three definitive failures** trigger a destructive reset (running the Section 5.1 key-first wipe sequence, then generating a fresh KEK + DEK + empty DB, and returning `RecoveredAfterReset`):
   - **Definitive failure 1 — Alias missing:** `fiti.db` or `fiti_db_key.bin` exists on disk, and `!keyStore.containsAlias(KEK_ALIAS)` / `keyStore.getKey(KEK_ALIAS, null) == null`.
   - **Definitive failure 2 — `AEADBadTagException` on a well-formed blob:** `fiti_db_key.bin` passes format validation (expected version byte, IV length, and total byte length), and Keystore GCM decryption throws `AEADBadTagException`.
   - **Definitive failure 3 — Unreadable database header after a successful unwrap:** The DEK unwrapped cleanly via Keystore, and opening/verifying the database (`SELECT COUNT(*) FROM sqlite_schema;`) fails with an unreadable/corrupt database header (`SQLiteDatabaseCorruptException` or `SQLiteException` indicating `SQLITE_NOTADB` / not a database).
3. **All other exceptions — retry once, then fail closed without deleting:** For any other exception (such as `KeyStoreException`, `ProviderException`, `UnrecoverableKeyException`, `IOException`, malformed/truncated blob reads, or `SQLiteDatabaseLockedException`), **retry once** off the main thread. If the retry also fails, **fail closed (`HardwareError`) without deleting anything** (keep the Keystore alias, wrapped blob, and database files intact). Never fall back to an unencrypted database.
4. **Audit Log recording and zero-leak rule:**
   - Any destructive reset must be recorded as an **event name only (no payload)** for the future Audit Log (for example, `STORAGE_RESET_ALIAS_MISSING`, `STORAGE_RESET_BLOB_AUTH_FAILED`, or `STORAGE_RESET_DB_HEADER_UNREADABLE`).
   - Never log or store the DEK, KEK alias contents, ciphertext bytes, exception details containing file contents, SQL query parameters, or row payloads (`Logger.setTarget(NoopTarget())`), and present calm, non-alarming UI status consistent with `DESIGN.md`.

---

## 7. Performance Overhead and Benchmark Plan

### 7.1 Expected SQLCipher Overhead

- **Steady-state read/write overhead:** Zetetic's published SQLCipher performance guidance reports **~5–15% overhead** over plain SQLite for typical indexed read/write workloads, because SQLCipher encrypts/authenticates transparently at the 4,096-byte page level (`AES-256-CBC` + `HMAC-SHA512`) rather than decrypting the whole file at once (https://www.zetetic.net/sqlcipher/sqlcipher-performance/, inspected 2026-11-29) [`SOURCE-VERIFIED`].
- **FiTi Health workload profile:** 14 days of small daily feature rows (~14–100 rows total, a few kilobytes of active data — easily fitting inside a handful of 4 KiB SQLite pages). Steady-state query/insert cost will be dominated by SQLite fsync/transaction commits rather than page crypto (`< 10 ms` per write expected, `NEEDS-DEVICE`).
- **Primary latency pitfall — cold DB open PBKDF2 cost:**
  - SQLCipher v4 defaults to **256,000 iterations of PBKDF2-HMAC-SHA512** on every new DB connection open when given a regular passphrase (`PRAGMA kdf_iter = 256000`, https://www.zetetic.net/sqlcipher/sqlcipher-api/#kdf_iter) [`SOURCE-VERIFIED`].
  - On 32-bit budget MediaTek CPUs (`armeabi-v7a` without ARMv8 Crypto Extensions), 256,000 PBKDF2-SHA512 rounds can take **hundreds of milliseconds** (exact latency `NEEDS-DEVICE`).
  - **Two mitigations (combine both if needed):**
    1. **Singleton Room instance:** Open Room once per process lifetime (never open/close per query) (https://www.zetetic.net/sqlcipher/sqlcipher-performance/) [`SOURCE-VERIFIED`].
    2. **Raw 256-bit key format (`x'<64-hex-chars>'`):** Because FiTi Health's DEK is already a full-entropy 256-bit random key from `SecureRandom` (NOT a human password), PBKDF2 stretching adds zero entropy while adding cold-start CPU cost. Raw-key mode uses the 67-byte ASCII `"x'<64 hex>'"` blob constructed and held in a mutable `ByteArray` — **never a `String`** — which instructs `sqlite3_key()` to bypass PBKDF2 completely (https://www.zetetic.net/sqlcipher/sqlcipher-api/#key, `SOURCE-VERIFIED`). This 67-byte `ByteArray` must be zeroed (`fill(0)`) together with the 32-byte unwrapped passphrase `ByteArray` during close / Instant Wipe (and verifying that `SupportOpenHelperFactory` accepts this form cleanly with WAL reopen is an explicit R1b check, `NEEDS-DEVICE`).

### 7.2 Concrete Benchmark Plan (For R1b / M2 On-Device Profiling)

Run an instrumented benchmark test on both a **64-bit phone (`arm64-v8a`)** and a **32-bit budget phone (`armeabi-v7a`, e.g., Tecno/Infinix/Samsung A0x)** with 10 warm-up / 50 measured runs (reporting median p50 and p95 in ms):

1. **Cold open (passphrase mode — 256,000 PBKDF2 iterations):** Time from `Room.databaseBuilder(...).build()` through first `SELECT COUNT(*)`.
2. **Cold open (raw-key `x'<64-hex>'` mode — 0 PBKDF2 iterations):** Same measurement; compare delta against PBKDF2 mode.
3. **Keystore unwrap latency:** Time to load `AndroidKeyStore`, read `fiti_db_key.bin`, and AES-256-GCM decrypt 32 bytes (measure separately on TEE vs StrongBox — StrongBox is noticeably slower per op than TEE).
4. **14-day daily feature insert batch:** Insert 14 daily feature rows (and 100-row stress batch) inside a single Room `@Transaction`, measuring wall-clock ms.
5. **14-day read query:** Query all 14 daily feature rows ordered by date; measure wall-clock ms.
6. **Instant Wipe end-to-end latency:** Time from `wipe()` call to `close()` + `fill(0)` + `deleteEntry()` + file deletion completion (target `< 250 ms` so UI confirmation feels instantaneous).

---

## 8. Proposed M2 Instrumented Test List (Wipe, Encryption, and Recovery)

All tests below are proposed for `app/src/androidTest/` in **M2** (zero code written in R1a):

1. `databaseFileOnDiskIsCiphertextNotPlaintext`: Insert a distinctive sentinel string (e.g., `"FITI_SENTINEL_2026_DAY01"`), checkpoint WAL (`PRAGMA wal_checkpoint(TRUNCATE)`), close DB, read raw bytes of `fiti.db`, `fiti.db-wal`, `fiti.db-shm`, and assert the sentinel UTF-8 bytes do **not** appear anywhere in any file.
2. `keyInfoReportsSecurityLevelAndLogsTier`: Inspect `KeyInfo.getSecurityLevel()` via `SecretKeyFactory` on the generated KEK; assert it is not `SECURITY_LEVEL_UNKNOWN`, record exact tier (`STRONGBOX` / `TRUSTED_ENVIRONMENT` / `SOFTWARE`) in test instrumentation output, and verify StrongBox fallback succeeds without crashing on devices lacking `FEATURE_STRONGBOX_KEYSTORE`.
3. `walConcurrentReaderPoolWorksWhileDatabaseOpen`: Open DB in WAL mode, run concurrent read + write coroutines to verify `SQLiteConnectionPool` secondary connections open cleanly using the shared `byte[]` passphrase without premature zeroing failure.
4. `instantWipeDeletesKeyAndAllDatabaseFiles`: Write 14 rows, invoke `instantWipe()`, assert:
   - Room DB reports closed (`!isOpen`),
   - In-memory DEK array is all `0x00`,
   - `!keyStore.containsAlias(KEK_ALIAS)`,
   - `!fiti_db_key.bin.exists()`,
   - None of `fiti.db`, `fiti.db-wal`, `fiti.db-shm`, `fiti.db-journal` exist.
5. `copiedPreWipeDatabaseCannotBeOpenedAfterInstantWipe`: Write 14 rows, checkpoint WAL, copy `fiti.db` + `fiti_db_key.bin` to a temporary test directory *before* wipe, run `instantWipe()`, copy the pre-wipe files back into app storage, and assert:
   - Attempting to unwrap `fiti_db_key.bin` fails (missing alias),
   - Attempting to open the copied `fiti.db` with a newly generated key fails with `SQLiteException` (`SQLITE_NOTADB` / corrupt),
   - Zero rows from pre-wipe data can be read.
6. `recoveryWhenKeystoreAliasDeleted`: Write rows, close DB, manually call `keyStore.deleteEntry(KEK_ALIAS)` (simulating OEM Keystore reset / backup restore), re-run `StorageBootstrap.open()`, assert no crash, returns `RecoveredAfterReset`, old DB is purged, and fresh DB accepts new writes.
7. `recoveryWhenWrappedBlobCorrupted`: Write rows, close DB, flip bytes in `fiti_db_key.bin` (triggering `AEADBadTagException`), re-run `StorageBootstrap.open()`, assert no crash, returns `RecoveredAfterReset`, and fresh DB works.
8. `recoveryWhenDatabaseHeaderCorrupted`: Write rows, close DB, overwrite first 100 bytes of `fiti.db`, re-run `StorageBootstrap.open()`, assert no crash, returns `RecoveredAfterReset`, and fresh DB works.
9. `noInternetOrExtraPermissionsAdded`: Existing M0 manifest guards (`:app:verifyDebugM0ManifestRules`, `:app:verifyDebugNoInternetPermission`) continue passing after Room + SQLCipher are added in M2.

---

## 9. Checks for the Verification Agent (R1b)

Execute these checks in R1b (or the R1b/M2 spike branch) on real hardware / build environment before committing M2 production code. **No check below is claimed passing in R1a.**

1. **Toolchain Compatibility Check (`AGP 9.5.3` + `Kotlin 2.4.21` + `KSP 2.3.14` + `Room 2.8.5`):**
   - *Procedure:* In a spike/M2 branch, apply `com.google.devtools.ksp` `2.3.14` alongside `room-runtime` and `room-compiler` `2.8.5` (no `room-ktx`) and `sqlcipher-android` `4.20.0`, add a minimal `@Entity`/`@Dao`/`@Database`, and run `./gradlew :app:kspDebugKotlin :app:assembleDebug :app:testDebugUnitTest`.
   - *Pass criteria:* Zero Gradle plugin resolution errors, zero KSP/Kotlin 2.4.21 ABI mismatch errors, generated `*_Impl.java`/`kt` compiles cleanly, and `:app:verifyDebugM0ManifestRules` + `:app:verifyDebugNoInternetPermission` still pass with zero new permissions.
2. **ABI & APK Size Check:**
   - *Procedure:* Build release APK with `abiFilters += listOf("arm64-v8a", "armeabi-v7a")`, inspect `unzip -l app-release.apk | grep libsqlcipher.so`, and measure delta vs M1b baseline APK.
   - *Pass criteria:* Only `arm64-v8a` and `armeabi-v7a` `.so` files are present (no `x86`/`x86_64`), SQLCipher `.so` total is within expected `~3.02 MiB` uncompressed (`~1.63 MiB` compressed), and APK installs & executes `System.loadLibrary("sqlcipher")` cleanly on both a 64-bit (`arm64-v8a`) and a 32-bit (`armeabi-v7a`) device.
3. **Hardware Security Level Audit on Target OEM Devices:**
   - *Procedure:* Run `keyInfoReportsSecurityLevelAndLogsTier` on at least one physical device from the target cohort (Samsung A-series, Xiaomi, Tecno/Infinix) and save raw `adb shell am instrument` output under `docs/evidence/`.
   - *Pass criteria:* StrongBox fallback does not crash when `FEATURE_STRONGBOX_KEYSTORE` is absent or throws; `KeyInfo.getSecurityLevel()` is logged explicitly for each tested model; any device reporting `SECURITY_LEVEL_SOFTWARE` is recorded as a known risk limitation in project docs.
4. **Raw-Key vs PBKDF2 Cold-Open & Wipe Latency Benchmark:**
   - *Procedure:* Run the Section 7.2 benchmark suite on a physical budget phone (preferring 32-bit `armeabi-v7a` MediaTek if available), passing the 67-byte `"x'<64 hex>'"` `ByteArray` to `SupportOpenHelperFactory`.
   - *Pass criteria:* Verify `SupportOpenHelperFactory` accepts this form (67-byte `"x'<64 hex>'"` `ByteArray`) cleanly including WAL reader-pool reopen on `sqlcipher-android:4.20.0`; choose raw-key mode if PBKDF2 cold-open p95 exceeds `250 ms`; confirm 14-row transaction insert `< 50 ms` and Instant Wipe p95 `< 250 ms`.
5. **End-to-End Wipe, Ciphertext, and Corruption-Recovery Device Verification:**
   - *Procedure:* Run proposed M2 instrumented tests #1–#8 on physical device(s) and archive raw output in `docs/evidence/`.
   - *Pass criteria:* All 8 tests pass (`OK (8 tests)`), sentinel plaintext is absent from all on-disk files, pre-wipe DB copy fails to open after wipe, and all three corruption/key-loss scenarios recover without unhandled crash.
6. **Logcat Hygiene Verification:**
   - *Procedure:* Capture `adb logcat` filtered to app PID during DB creation, read/write, and wipe with `Logger.setTarget(NoopTarget())` enabled.
   - *Pass criteria:* Zero `net.zetetic` key/passphrase strings, zero row payload text, and zero SQLCipher Java client `INFO` logs appear in Logcat.

---

## 10. Primary Sources Index

1. Maven Central — `net.zetetic:sqlcipher-android:4.20.0` (AAR, POM, `-sources.jar`, 2026-10-27): https://repo1.maven.org/maven2/net/zetetic/sqlcipher-android/4.20.0/
2. SQLCipher for Android GitHub Repository (`v4.20.0` release, `README.md`, `LICENSE`, `.gitmodules`, 2026-10-27): https://github.com/sqlcipher/sqlcipher-android
3. Zetetic LLC — SQLCipher License & Performance Documentation: https://www.zetetic.net/sqlcipher/license/ ; https://www.zetetic.net/sqlcipher/sqlcipher-performance/ ; https://www.zetetic.net/sqlcipher/sqlcipher-api/
4. LibTomCrypt License (bundled JNI crypto submodule in `sqlcipher-android`): https://raw.githubusercontent.com/sqlcipher/libtomcrypt/develop/LICENSE
5. Google Maven & Android Jetpack — Room `2.8.5` (2026-09-09) and SQLite `2.7.1` (2026-09-09): https://dl.google.com/dl/android/maven2/androidx/room/room-runtime/2.8.5/ ; https://developer.android.com/jetpack/androidx/releases/room ; https://dl.google.com/dl/android/maven2/androidx/sqlite/sqlite/2.7.1/
6. Google KSP — `symbol-processing-gradle-plugin:2.3.14` (2026-11-13) and Releases (`2.3.1`, `2.3.10`, `2.3.14`): https://repo1.maven.org/maven2/com/google/devtools/ksp/symbol-processing-gradle-plugin/2.3.14/ ; https://github.com/google/ksp/releases/tag/2.3.14 ; https://github.com/google/ksp/releases/tag/2.3.10 ; https://github.com/google/ksp/releases/tag/2.3.1
7. Android Developers — Migrate to AGP 9 Built-in Kotlin (KSP vs `legacy-kapt`): https://developer.android.com/build/migrate-to-built-in-kotlin
8. Android Developers — Android Keystore System, `KeyInfo.getSecurityLevel()` (API 31), `KeyProperties`, `KeyGenParameterSpec.Builder`, `StrongBoxUnavailableException`, `Context.getNoBackupFilesDir()`: https://developer.android.com/privacy-and-security/keystore ; https://developer.android.com/reference/android/security/keystore/KeyInfo ; https://developer.android.com/reference/android/security/keystore/KeyProperties ; https://developer.android.com/reference/android/security/keystore/StrongBoxUnavailableException ; https://developer.android.com/reference/android/content/Context#getNoBackupFilesDir()
9. Android Open Source Project — Keystore / KeyMint `deleteKey` and `ROLLBACK_RESISTANCE`: https://source.android.com/docs/security/features/keystore/implementer-ref#delete_key ; https://source.android.com/docs/security/features/keystore/tags#rollback_resistance
10. Android Jetpack Security Release Notes (`androidx.security:security-crypto` deprecation): https://developer.android.com/jetpack/androidx/releases/security
11. NIST SP 800-88 Rev. 1 — *Guidelines for Media Sanitization* (Flash wear-leveling & Cryptographic Erasure): https://csrc.nist.gov/publications/detail/sp/800-88/rev-1/final
