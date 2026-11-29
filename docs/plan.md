# FiTi Health: Milestone Build Plan

Android passive-sensing research prototype (Kotlin + Jetpack Compose). All raw data stays on-device. A minimal web triage board receives only a stripped summary packet.

**Purpose of this document:** build the MVP in tiny, testable milestones so coding-agent mistakes and hallucinations are caught early. Each milestone has a test defined before code is written, and research is done by an agent only at the points where it is needed, with success metrics.

**Status of the product claim:** this is a feasibility prototype of the *privacy architecture*. It is **not** validated to detect distress. Do not put it on any survivor's phone without ethics approval. Do not pitch it as detecting distress.

---

## 1. Rules for every milestone

1. One deliverable per milestone. The acceptance test is defined before the agent writes code.
2. Nothing is "done" until a test passes. Pure logic gets JVM unit tests. Anything touching Android gets an instrumented test or a documented manual check on a physical phone.
3. The agent cites an official source (developer.android.com, release notes, or the library's own repo) for every Android API it uses. Anything it cannot source is marked `UNVERIFIED`.
4. The agent may not add permissions, dependencies or files outside the milestone's scope.
5. After each pass, commit and tag (`m3-pass`). If a milestone fails, revert to the last tag. Do not patch on top of a broken base.
6. Spot-check three random claims from every research report against the primary source before accepting it.
7. `TRACEABILITY.md` is updated in the same change as any requirement, test or research claim.
8. No network code and no INTERNET permission until M12.

---

## 2. Milestones

| # | Deliverable | Done when |
|---|---|---|
| M0 | Repo, `AGENTS.md`, `TRACEABILITY.md`, empty Compose app, CI build, manifest guard | Builds and installs on your phone. `allowBackup=false`. No permissions at all. Guard fails if INTERNET is added |
| M1 | Four-screen shell (Consent, Privacy Hub, EMA, Audit Log), monochrome theme, navigation only | Screenshot tests pass. No logic |
| M2 | Room + SQLCipher + hardware-backed Keystore key, with Instant Wipe | Instrumented test: write, wipe, reopen fails; DB file is gone (needs R1) |
| M3 | Pure-Kotlin baseline engine: median/MAD robust Z, `data_completeness` | JVM tests reproduce hand-calculated values, including MAD=0 and fewer than 7 samples (needs R2) |
| M4 | Pure-Kotlin location entropy and radius of gyration | JVM tests against known test vectors |
| M5 | Screen and sleep signal (UsageStats events) | Phone log matches what you actually did: unlock at 2am and it counts (needs R3) |
| M6 | Activity recognition transitions and daily stationary/moving ratio | Walk, sit and ride; ratios move the right way (needs R4) |
| M7 | Passive coarse location, only if R5 says go | Decision memo, then a minimal implementation or a documented drop (needs R5) |
| M8 | Interaction cadence via explicit package allowlist | Counts match known app usage on your phone |
| M9 | Technical-silence logger (own connectivity, battery and boot logging) | 20h of airplane mode is flagged `technical_silence` |
| M10 | WorkManager scheduling plus OEM survival test | 72h run with at least 90% of scheduled jobs executed on a budget phone (needs R6) |
| M11 | EMA slider plus local daily feature row, end to end on-device | A full day produces one correct row |
| M12 | Outbound packet builder, JSON schema, allowlist test. INTERNET permission added **here only** | A test fails if any field outside the schema is serialized |
| M13 | FastAPI + PostgreSQL ingest, strict schema (`extra=forbid`) | Rejects any extra field; accepts valid packets |
| M14 | Triage dashboard plus "Safe-Contact Protocol Reminder" banner | Shows seeded packets sorted by `baseline_deviation_score` |
| M15 | Discreet mode and threat-model fixes | Checklist from R7 implemented and tested |
| M16 | 7-day self-audit and demo recording | Network inspector shows only schema fields |

Keeping INTERNET out until M12 is a demo point in itself: the manifest alone proves nothing could leave the phone before then.

### Realistic timeline
Plan for about 6 weeks, not 4, if OEM testing (M10) is done properly. Cut scope before cutting tests.

---

## 3. Research gates (agent-run, before the milestone that needs them)

**Baseline success metric for every report:** every claim carries a primary-source URL, a version or date, and an `UNVERIFIED` tag where it cannot be sourced. You spot-check three claims. Facts that matter get confirmed on a physical device.

| Gate | Before | Question | Success metric |
|---|---|---|---|
| R1 | M2 | Current SQLCipher-for-Android and Room integration versions. What does deleting a Keystore alias do in practice? Is StrongBox available on budget devices? | Version table with release dates. Minimal snippet confirmed by the M2 instrumented test. List of devices without StrongBox |
| R2 | M3 | How should median/MAD z-scores handle the 1.4826 scale constant, MAD of zero, and short windows? | At least 3 cited sources and 5 worked numeric examples that your tests reproduce exactly |
| R3 | M5 | Which UsageEvents types indicate unlock, screen on, and device boot/shutdown? At which API levels? How long are events retained? | Event type, API level and retention table. Each row confirmed by a log on your phone |
| R4 | M6 | Activity Recognition transition API vs Sleep API: differences, Play services dependence, known OEM behavior | Sourced comparison and a recommendation backed by an M6 device test |
| R5 | M7 | Play policy for background location. Coarse location granularity on Android 12+. When does passive mode deliver fixes? | Go/no-go memo. If no-go, mobility entropy is dropped from v1 and the demo says so |
| R6 | M10 | How do Tecno (HiOS), Infinix (XOS) and Xiaomi (HyperOS) battery managers kill background work? What must users change? | Per-OEM settings steps, each confirmed on a physical device. Measured battery use replaces the "under 2%" claim |
| R7 | M15 | Published safety-design guidance on technology-facilitated abuse (e.g. NNEDV Safety Net, Refuge): app icon, notifications, network traffic, device checks | At least 5 authoritative sources turned into a checklist of testable requirements |
| R8 | NGO pitch | Peer-reviewed evidence on passive sensing for mood or distress detection | At least 8 papers with sample size, population and reported accuracy. The 0.70 and >=4 mismatch thresholds stay config values labeled "hypothesis" until tested |
| R9 | Any real user | Kenya Data Protection Act (sensitive personal data, DPIA, ODPC registration) and ethics review (Amref ESRC, NACOSTI) | **Not an agent task.** Take to a lawyer, the ODPC and an ethics board |

---

## 4. Known corrections to the original AI plan

These are fixed in the milestones above. Do not let an agent reintroduce them.

1. `CATEGORY_COMMUNICATION` does not exist in `ApplicationInfo`. Only `CATEGORY_SOCIAL` does, and many messaging apps leave the category undefined. Use a package allowlist (M8).
2. Background location needs `ACCESS_BACKGROUND_LOCATION`, a separate permission flow that Play reviews heavily. Coarse location is blurred on Android 12+, and passive mode only delivers fixes when other apps request location. Mobility entropy will be crude and sparse (R5, M7).
3. Mahalanobis distance on a 14-day window is unstable (about 14 samples, 8 or more features, near-singular covariance). Use per-feature robust Z-scores (median/MAD), or shrinkage if going multivariate (M3).
4. WorkManager is unreliable on Tecno, Infinix and Xiaomi. Budget real time for this (M10).
5. Android cannot give connectivity or battery history after the fact, so the technical-silence filter needs its own logging (M9). Use `UsageEvents` `DEVICE_SHUTDOWN`/`DEVICE_STARTUP` rather than relying on `ACTION_SHUTDOWN`. Keep `allowBackup` off so the encrypted DB cannot sync to Google Drive.
6. The mismatch flag (`z_passive >= 0.70` with `s_ema >= 4`) is an unvalidated heuristic. Present it as a hypothesis to test, not as detecting masked distress.
7. Safety and legal gaps: app icon and sync traffic are discoverable by an abusive partner, so a discreet mode is needed. Immediate sync on a threshold breach makes the traffic itself a signal. This is sensitive personal data under Kenya's Data Protection Act, so plan a DPIA and ODPC registration.

---

## 5. Decisions made

- **No graph database (Neo4j).** On-device data is a small time series (Room is enough). The backend is one row per participant token (Postgres is enough). A relationship graph of survivors would also undermine anonymization.
- **Traceability instead:** a plain `TRACEABILITY.md` mapping requirements to milestone, test and research source, so every pitch statement traces to a passing test. Revisit a graph tool only if this outgrows a file.

---

## 6. Prompt template for later milestones

```
ROLE: You are a careful engineer. Complete ONLY Milestone M<N> below.
Do not implement anything beyond it. If something is unclear, ask me.

CONTEXT: Read AGENTS.md and TRACEABILITY.md first. Previous milestone
tag: m<N-1>-pass. Relevant research report: <R#, attached>.

DELIVERABLES
1. <one thing>
2. Tests: <exact acceptance tests>
3. TRACEABILITY.md updated (new requirement rows, test names, claim rows)

CONSTRAINTS
- No new permissions or dependencies unless listed here: <list or none>
- Cite an official source for every Android API used; mark UNVERIFIED
  anything you cannot source.

OUTPUT FORMAT
1. Files changed
2. Commands to build, test, install
3. Evidence: test output, manual-check results
4. "Assumptions and UNVERIFIED items"
Stop after M<N>. Do not propose or start M<N+1>.
```

---

## 7. M0 prompt (paste into the coding agent)

```
ROLE: You are a careful Android engineer. Complete ONLY Milestone M0 below.
Do not implement any feature beyond it. If something is unclear, ask me
instead of guessing.

PROJECT: Android app, Kotlin + Jetpack Compose. Purpose: a privacy-first
research prototype where all data stays on-device. For now it is an empty shell.

M0 DELIVERABLES
1. A new Gradle (Kotlin DSL, version catalog) Android project.
   - Package: com.fiti.health.sensing (confirm with me if you want a different one)
   - minSdk 31 (Android 12). Use the latest STABLE compileSdk/targetSdk.
     State which you chose and cite developer.android.com for it.
2. One MainActivity showing a Compose screen with the text "FiTi Health M0"
   on a black (#000000) background with white (#F5F5F7) text. Nothing else.
3. AndroidManifest rules:
   - android:allowBackup="false"
   - android:dataExtractionRules and fullBackupContent configured to
     exclude everything
   - NO permissions at all. Specifically no INTERNET.
4. AGENTS.md at the repo root containing these rules for all future agents:
   - Implement only the current milestone.
   - Cite an official source for every Android API used; mark unsourced
     claims UNVERIFIED.
   - Never add a permission or dependency without asking.
   - No network code until milestone M12.
   - Every change needs a test or a documented manual check.
   - Update TRACEABILITY.md in the same change as any requirement, test
     or research claim.
5. One unit test and one instrumented test that each pass (for example,
   the app context package name matches).
6. A GitHub Actions workflow that runs ./gradlew assembleDebug and
   ./gradlew test on push.
7. A script or Gradle task that fails the build if the merged manifest
   contains the INTERNET permission. Prove it works by showing it fail
   when INTERNET is temporarily added, then removing it.
8. TRACEABILITY.md at the repo root, a plain Markdown file with three tables:
   - Requirements: ID, statement, milestone, test or check, status.
   - Research claims: ID, claim, source URL, version/date, verified on
     device (yes/no/n.a.).
   - Pitch statements: statement, requirement IDs it depends on, passing
     (yes/no).
   Pre-fill these rows only:
   - R-001: allowBackup is disabled (M0, manifest check)
   - R-002: no INTERNET permission before M12 (M0, manifest guard)
   - R-003: no permissions at all in M0 (M0, manifest check)
   - Pitch: "No raw data can leave the device" depends on R-002 and is
     currently NOT passing (the network path is only proven once M12's
     allowlist test exists).
   Do not add any other rows or invent claims.

CONSTRAINTS
- Do not add Room, WorkManager, location, or any library not required above.
- Pin dependency versions and tell me each one and where you got it.

OUTPUT FORMAT
1. List of files created.
2. Exact commands to build, test and install on a connected phone.
3. Evidence: paste test output and the manifest-guard failure/success runs.
4. A section "Assumptions and UNVERIFIED items".
Stop after M0. Do not propose or start M1.
```

**M0 passes when:**
- The app installs on your phone.
- Unit and instrumented tests are green.
- The manifest guard fails when INTERNET is added and passes when removed.
- The merged manifest has zero permissions.
- `TRACEABILITY.md` has exactly the three pre-filled requirements and the one failing pitch row.

Tag it `m0-pass`, then move to M1.
