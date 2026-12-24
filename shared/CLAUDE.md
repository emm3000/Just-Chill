# :shared — CLAUDE.md

The KMP module (`justchill.kmp.library`) that wires the core modules and the features for `:androidApp`, its one consumer, until it dissolves into it (ADR 025 Decision 6). Root package `com.emm.justchill.core`, the one `:androidApp` used for these files before they moved, so its test suites over them stayed where they were.

## What it holds

- Its `api` dependencies are 11 modules: `:core:{domain, presentation, database, backup}` and the seven KMP features (`account`, `auth`, `category`, `loan`, `profile`, `report`, `transaction`). `:feature:onboarding` has no ViewModel and no Koin module, so it stays `com.android.library` and outside this module.
- `commonMain`, `core/di/`: `kitModules` = `dataModule` (repositories, data sources, `SnapshotStore`, the backup ports), `backupModule` (the orchestrator, its metadata store, export history, disclosure signal), `supabaseModule` (the lazy `SupabaseClient`, `AuthRepository`, `GetSessionStatusUseCase`), `sharedModule` (`UniqueIdProvider`, `TodayFlow`, the only `Clock` and `TimeZone` in the graph) and `commonCoreModule` (`AppPreferences`, the app scope). A kit module never names a platform type; its platform inputs come from the app's platform module.
- `commonMain`, `wiring/` (package `com.emm.justchill.wiring`): one `<Feature>Wiring.kt` per feature that binds something, binding its use cases and `includes(<feature>Module)`, collected in `featureWirings`. `:androidApp`'s `appModules()` is `kitModules + featureWirings + androidPlatformModule`.
- `commonMain`, the rest: `BackupOrchestrator`, `DefaultBackupMetadataStore`, `LocalExportHistory`, `BackupDisclosureSignal`, `AppPreferences`, `SupabaseConfig`, `DefaultUniqueIdProvider`, `ioDispatcher`, and `backgroundEvents()` / `resumeEvents()` as `expect`.
- `androidMain`: the two lifecycle edges over `ProcessLifecycleOwner`.

## What the platform module supplies

Every binding below must come from `androidPlatformModule`; `KitGraphKoinTest` resolves `kitModules` against a test platform module holding exactly these.

| Binding | Android |
|---|---|
| `SqlDriver`, `JustChillDatabase` | `provideSqlDriver(context)` |
| `Settings` | `SharedPreferencesSettings` over `justchill_prefs` |
| `SessionManager` | `KeystoreSessionManager` |
| `DiagnosticsLogger` | `CrashReportingDiagnosticsLogger` |
| `named("appVersion")` | `BuildConfig.VERSION_NAME` |
| `SupabaseConfig` | `BuildConfig` via `withOfflineFallback` |
| `BackupAvailability` | `FlavorBackupAvailability` |

`androidPlatformModule` also binds `named("googleServerClientId")` and `GoogleSignInLauncher`, which only `:feature:auth` reads, and `CommitHash`, whose one reader is `AppNavHost`.

## Backup

- `startSnapshotBackup(koin)` (`commonMain`, `core/backup/SnapshotBackupStart.kt`) is the one start: it calls `BackupOrchestrator.start()` only when `BackupAvailability.isAvailable`. `:androidApp`'s `bootstrapAppGraph` calls it.
- No prod install holds a backup preference key yet (`prod` keeps backup off), so renaming one is free. Keys live in `DefaultBackupMetadataStore` over raw `Settings`. The prefixes, the `-1L` "never" value and the `'|'` separator are load-bearing. The streak count and its reason share one key (`count|REASON`) because `Settings` has no transaction. `LocalExportHistory`'s unscoped `last_local_export_at` is the one exception, and a saved export records itself only when the SAF write succeeded.
- The disclosure check comes first in `takeSnapshot`, before the due check a manual request skips; `uploader.upload` has that one call site. `DestinationUndisclosed` and `OwnerChanged` are refusals: no streak, no reason, no watermark; only a manual `OwnerChanged` emits `BackupEvent.Failed`. Failure state is booked against the captured account and published only while it is still signed in (`publishHealth`); the watermark is rechecked after upload.
- Stale means both more than `BACKUP_STALE_AFTER_DAYS` and a ledger that moved since the last verified snapshot.
- The `SupabaseClient` is a plain `single`, built on first resolution and never with `createdAtStart`; building it with no stored session sends no request, which keeps the app usable without an account (PRD §2 Offline).

## Build and test

- `./gradlew :shared:testAndroidHostTest` runs `KitGraphKoinTest`. The suites over the moved classes stay in `:androidApp` (`src/test/.../core/`), which alone sees every module they wire.
