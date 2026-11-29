# Traceability

## Requirements

| ID | statement | milestone | test or check | status |
| --- | --- | --- | --- | --- |
| R-001 | allowBackup is disabled | M0 | manifest check (`:app:verifyDebugM0ManifestRules`, `AppContextInstrumentedTest`) | passing (build check; device test pending phone run) |
| R-002 | no INTERNET permission before M12 | M0 | manifest guard (`:app:verifyDebugNoInternetPermission`) | passing |
| R-003 | no permissions at all in M0 | M0 | manifest check (`:app:verifyDebugM0ManifestRules`) | passing |

## Research claims

| ID | claim | source URL | version/date | verified on device (yes/no/n.a.) |
| --- | --- | --- | --- | --- |

## Pitch statements

| statement | requirement IDs it depends on | passing (yes/no) |
| --- | --- | --- |
| No raw data can leave the device | R-002 | no |
