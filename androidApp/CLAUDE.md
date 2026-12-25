# :androidApp — CLAUDE.md

Android entry point, app shell and composition root: `MainActivity`, `EmmApp`, the Navigation 3 host, its entry graph and the SAF host actions in `shell/`, the Koin graph in `core/AppGraph.kt` over `coreModules` and `featureWirings`, the backup orchestrator, the preference stores, the platform halves of the ports the features declare (the platform Koin module, the Crashlytics `DiagnosticsLogger` sink, `CurrentActivityHolder`, the Google sign-in launcher). Every screen, ViewModel and route belongs to a `:feature:*`.

`com.android.application` on AGP 9's built-in Kotlin, root package `com.emm.justchill`, `minSdk = 28`, `compileSdk = 37`. Depends on the eight `:feature:*` modules, `:core:ui`, `:core:presentation`, `:core:domain`, `:core:database` and `:core:backup`: `core/di/DataModule.kt` binds `SnapshotStore` and every repository but `AuthRepository`, which is in `SupabaseModule.kt`, and `AndroidPlatformModule` constructs the SQLDelight driver itself.

## The shell

- `shell/AppNavHost.kt` owns the back stack, the root `Scaffold` with its `SnackbarHostState`, the SAF launchers and the result channels (`pendingCategory` from the category form to a capture screen, `savedMonth` from the pad's save to the Movimientos list, `pendingImportJson` from the import picker to Perfil), which it hands to `shell/AppEntryGraph.kt` as one `HostResultChannels`; each is a `remember` slot read as a `() -> T`: `pendingCategory` and `savedMonth` are cleared by the entry that applies them, `pendingImportJson` when its dialog is confirmed or dismissed, and an activity recreation drops all three; that file holds the eight features' `*Entries` calls and every cross-feature route the host supplies. `rememberPlatformHostActions` (`shell/PlatformHostActions.kt`) builds the export and import SAF launchers and must be called at that root, never inside an `entry<...> { }` body, or a picker result arriving after its entry left composition is dropped. `AppNavigator` and `NavHostBindings` are `:core:ui`'s; `RouteSerializationTest` concatenates one route registry per feature.
- `HOME_ROUTE` (`shell/AppEntryGraph.kt`) is the Movimientos list, `SeeTransactionRoute`, and it is the only thing that sits at index 0 (ADR 022): the app opens on it, the manifesto's `replaceAll` lands on it, and the system back gesture exits the app from it.
- The bottom bar (`shell/AppBottomBar.kt`) has five slots, no more; a new destination swaps a tab out. `AppNavHost`'s `Scaffold` draws it only while the top of the stack is a `BottomBarRoute` (the four tab roots) and the keyboard is closed, so every pushed screen hides it and the content keeps the IME inset. A tab tap is `AppNavigator.selectTab`, which keeps the root entry and swaps what sits above it; the add key pushes `AddTransactionRoute()`. The bar never touches Koin: `AppNavHost` collects `BackupDisclosureSignal.isPending` and passes `profileNeedsAttention`, which draws a `warning` dot on the Más slot and names it `Más, requiere tu atención`. `LABEL_MIN_SCALE` is measured: at font scale 1.3, "Movimientos" fits its slot on a 360dp bar only from 0.75 of `caption` down.
- `shell/ShortcutRoutes.kt` is the launcher intent contract: `MainActivity` flattens an `Intent` into `ShortcutIntent`, `ShortcutPublisher` writes the same action and extra keys, and `ShortcutXmlActionsTest` pins them against both `shortcuts.xml` copies.

## The Koin graph

`appModules()` (`core/AppGraph.kt`) is `coreModules + featureWirings + androidPlatformModule`.

- `coreModules` (`core/di/CoreModules.kt`), one file each in `core/di/`: `dataModule` (repositories, data sources, `SnapshotStore`, the backup ports, `AppPreferences`), `backupModule` (the orchestrator, its metadata store, export history, disclosure signal, `RemoteWriteMutex`, the import and staleness use cases), `supabaseModule` (the lazy `SupabaseClient`, `AuthRepository`, `GetSessionStatusUseCase`), `clockAndIdModule` (`UniqueIdProvider`, `TodayFlow`, the only `Clock` and `TimeZone` in the graph) and `appScopeModule` (the app scope and its qualifier). None of them imports an Android type; their platform inputs come from `androidPlatformModule`, except the lifecycle flows of `core/lifecycle/LifecycleEvents.kt`, which `backupModule`, `clockAndIdModule` and `supabaseModule` call themselves, and the OkHttp engine `supabaseModule` builds.
- `featureWirings` (`wiring/`): one `<Feature>Wiring.kt` per feature that binds something, binding its use cases and `includes(<feature>Module)`. Onboarding injects nothing, so it has none.

## Platform Koin module

`androidPlatformModule` (`core/AndroidPlatformModule.kt`) supplies only genuine platform bits, including the `GoogleSignInLauncher` implementation (`core/auth/ActivityGoogleSignInLauncher.kt`) bound against `:feature:auth`'s interface. `startKoin` lives here and nowhere else: it needs `androidContext()` / `androidLogger()` from koin-android. A feature's own bindings go in its `wiring/` file, never here. `AndroidPlatformModuleTest` covers five of these bindings, `Settings`, `CommitHash`, `KeystoreSessionManager`, `SessionManager` and `ShortcutPublisher`, and none of the rest; `AppGraphKoinTest` builds the graph against `TestPlatformModule` and so cannot see any of them.

`coreModules` needs every binding below from it; `CoreGraphKoinTest` resolves `coreModules` against `coreTestPlatformModule`, which holds exactly these.

| Binding | Implementation |
|---|---|
| `SqlDriver`, `JustChillDatabase` | `provideSqlDriver(context)` |
| `Settings` | `SharedPreferencesSettings` over `justchill_prefs` |
| `SessionManager` | `KeystoreSessionManager` |
| `DiagnosticsLogger` | `CrashReportingDiagnosticsLogger` |
| `named("appVersion")` | `BuildConfig.VERSION_NAME` |
| `SupabaseConfig` | `BuildConfig` via `withOfflineFallback` |
| `BackupAvailability` | `FlavorBackupAvailability` |

It also binds `named("googleServerClientId")` and `GoogleSignInLauncher`, which only `:feature:auth` reads; `GoogleCredentialClient` and `CurrentActivityHolder`, which `ActivityGoogleSignInLauncher` takes and the second of which `EmmApp` registers for the activity callbacks; `ShortcutPublisher`, which `EmmApp` publishes through; and `CommitHash`, whose one reader is `AppNavHost`.

The handler of `EmmApp`'s startup scope logs through `Log`, not `DiagnosticsLogger`: resolving that logger is one of the lookups it catches.

## Product flavors

Dimension `tier`. `dev` adds `applicationIdSuffix = ".dev"`. `justchill.android.release` owns the version from git, R8 and the `release` signing config from `keystore.properties`; `prod` opts into that config. Crashlytics is declared for every variant, but `src/dev/AndroidManifest.xml` sets `firebase_crashlytics_collection_enabled=false`, which keeps the privacy policy's "the dev flavor is telemetry-free" claim true. Firebase Analytics is not used.

## Session

- The Supabase refresh token is the account. It persists only in the Android Keystore through platform APIs (`core/session/`); `androidx.security:security-crypto` is deprecated and stays out. `SharedPreferences` is not a secret store.
- `SessionManager` is bound once, in `AndroidPlatformModule.kt`. A credential added later inherits that backing store, so the binding is what gets reviewed, never the call site.
- `allowBackup="false"` stays. A Keystore key is device-bound and does not survive a restore, so encrypting the store does not make Auto Backup safe.
- The cleartext sweep is eager and never throws: `EmmApp` runs `sweepLegacySession` at launch under `runCatching`, because `SessionManager` is a lazy Koin `single` nothing on the startup path resolves. Moving a credential does not rotate it.
- A malformed payload is rejected in `SessionPayloadCodec`, never left to the cipher. Only `IllegalArgumentException` matches `willNeverReadBack()`; `Cipher.init` throws `InvalidAlgorithmParameterException`, which lands in the KEEP path and re-warns forever. No host test can provoke it through the cipher: the codec lets only 12 bytes through, and without that check the JVM provider still accepts other non-empty lengths.
- `:core:backup`'s `SessionAutoRefresh` owns the session, not supabase-kt: `provideSupabaseClient` (`core/di/SupabaseModule.kt`) turns `autoLoadFromStorage` and `autoSetupPlatform` off and hands it `isInForeground()`. It loads the stored session, signed in at once while its access token is live because supabase-kt reports `Initializing` until the first refresh of a token about to expire ends, stops the refresh on leaving without touching the session, and refreshes an expired one on return. The library's own `onStop` drops the session on the edge the backup starts on, and its first load can mark a refreshing session as signed out. `SessionAutoRefresh` refuses a client with either flag on. It runs on `Dispatchers.Main.immediate`, so an expired session stops reading as signed in before `ON_RESUME` starts a backup. `BackgroundBackupTest` pins it on the production client.
- `KeystoreSessionCipher.encrypt` passes no IV and no tag length: an AndroidKeyStore key refuses a caller's IV unless `setRandomizedEncryptionRequired(false)`, and its own default tag is 128 bits, which `TAG_SIZE_BITS` repeats for the decrypt.
- Host tests run `KeystoreSessionCipher` over an in-memory JCA provider; only the device check in `docs/release.md` proves the real AndroidKeyStore.

## Spend shortcuts

- The amount digits are irreducible: every entry point shortens the path to the amount pad and never adds a field, chip row or sheet to `AddTransactionScreen`.
- Which combos to surface is core logic (`GetFrequentCombosUseCase`, `:core:domain`); pushing them to the launcher is Android (`ShortcutManagerCompat`, `TileService`, Glance stay here).
- A preselection from outside the app always arrives on a cold start, before the account and category catalogs land. An id-based selection has no expiry, so it survives late data (a host test pins the ordering) and is consumed once per ViewModel (`preselectConsumed`): the entry's `LaunchedEffect(key)` restarts on rotation, theme change and pop-back, and a second firing silently reverts the user's choice.
- A combo can name a deleted account or category: resolve by id, fall back to the normal defaults, never crash, never show an empty selection.
- Flavor resources replace, never merge: `src/main/res/xml/shortcuts.xml` and `src/dev/res/xml/shortcuts.xml` are two full copies, every change lands in both, and `ShortcutXmlActionsTest` pins the action strings against both.
- Shortcut slots are one budget, manifest plus dynamic, with a platform floor of five. Prod: one static (`loans`) plus three combos; dev: two statics, exactly at the floor. A third static makes `setDynamicShortcuts` throw, the throw is swallowed, and combos quietly never appear.
- A shortcut navigates with `AppNavigator.pushToTop`, never `push`. `MainActivity` consumes the launch intent only when `savedInstanceState == null`: a rotation or a process-death restore delivers the same intent again and would pull the user back to the shortcut's route.
- `TileService#startActivityAndCollapse(Intent)` throws on target 34+; use `setActivityLaunchForClick(pendingIntent)`. A tile is adopted only through `StatusBarManager.requestAddTileService` (API 33+), version-guarded; below 33, do not offer it.
- Rejected: a `RemoteInput` notification and a notification listener reading Yape/BCP (a Play-policy minefield for a local-only app).

## Backup

The cycle lives here, in `core/backup/`; the file format and the account are `:core:backup`, the rows `:core:database`, the Perfil rows `:feature:profile`. It runs on `backgroundEvents()` and `resumeEvents()` (`core/lifecycle/LifecycleEvents.kt`), the two edges of `ProcessLifecycleOwner`. Leaving the app is the cheap moment for a snapshot: nothing on screen needs the CPU or the network.

- `startSnapshotBackup(koin)` (`core/backup/SnapshotBackupStart.kt`) is the one start: it calls `BackupOrchestrator.start()` only when `BackupAvailability.isAvailable`. `bootstrapAppGraph` calls it.
- No prod install holds a backup preference key yet (`prod` keeps backup off), so renaming one is free. Keys live in `DefaultBackupMetadataStore` over raw `Settings`. The prefixes, the `-1L` "never" value and the `'|'` separator are load-bearing. The streak count and its reason share one key (`count|REASON`) because `Settings` has no transaction. `LocalExportHistory`'s unscoped `last_local_export_at` is the one exception, and a saved export records itself only when the SAF write succeeded.
- The disclosure check comes first in `takeSnapshot`, before the due check a manual request skips; `uploader.upload` has that one call site. `DestinationUndisclosed` and `OwnerChanged` are refusals: no streak, no reason, no watermark; only a manual `OwnerChanged` emits `BackupEvent.Failed`. Failure state is booked against the captured account and published only while it is still signed in (`publishHealth`); the watermark is rechecked after upload.
- Nothing guarantees that a background upload finishes: there is no WorkManager and no service, and Android may freeze or kill the process first. The watermark is written only after the read-back, so an interrupted cycle leaves the ledger due and the next resume uploads it.
- `BackupOrchestrator.manualRequestPending` is `@Volatile`, not atomic: a manual tap that lands between `runBackup`'s read and its reset runs as an automatic cycle, with no due-check bypass and no event.
- Stale means both more than `BACKUP_STALE_AFTER_DAYS` and a ledger that moved since the last verified snapshot.
- The `SupabaseClient` is a plain `single`, built on first resolution and never with `createdAtStart`; building it with no stored session sends no request, which keeps the app usable without an account (PRD §2 Offline).
- `BackupAvailability` (`:core:domain`) is `FlavorBackupAvailability`, bound in `AndroidPlatformModule.kt` over the `SNAPSHOT_BACKUP_ENABLED` `buildConfigField` each flavor declares in `build.gradle.kts`: `dev` true, `prod` false. Its two readers, both skipping when it is false: `startSnapshotBackup`, called by `bootstrapAppGraph` at launch, leaves `BackupOrchestrator` bound and lazily resolvable without calling `start()`, and `BackupDisclosureSignal`, whose `isPending` gates to `flowOf(false)` because with the orchestrator stopped `canUploadToDestination` stays false for every account and an ungated signal would announce a gate that cannot run. Its reader is `AppNavHost`'s bar, through a `koinInject` `AppGraphKoinTest` cannot see; `singleOf` in `backupModule` is what puts it in the sweep.
- Flipping `prod` is a disclosure change first: `docs/play/privacy-policy.md`, `docs/play/listing.md`, the in-app `PrivacyPolicyScreen` and the Play Data Safety form change in the same release. It is also blocked by the verify phrase: `EmmSnackbar` draws two lines and `toPhrase()` appends table clauses in order, so the last tables' counts get cut off, and ADR 009 makes those counts part of the ship gate.

## Testing

`./gradlew :androidApp:testDevDebugUnitTest`; no instrumented source set. A feature's ViewModel suite lives with its ViewModel; what stays here is what needs a module a feature may not see. `AppGraphKoinTest`, `CoreGraphKoinTest`, `RouteSerializationTest` and `ShortcutRoutesTest` live here because the graph and the shell do; `RouteSerializationTest` concatenates each module's route registry and round-trips the union. `ProfileViewModelBackupFailureTest` and `TransactionDateEndToEndTest` sit under their feature's package here, because they wire a real `BackupOrchestrator` and a real repository over in-memory SQLite. `MainDispatcherRule` (`:core:testing`) goes in every ViewModel test that touches `viewModelScope`.

`AppGraphKoinTest` resolves the whole graph off-device against `TestPlatformModule`; a missing binding compiles clean, so it is the only net before a launch. It cannot see a definition nothing in the graph resolves: `EXPECTED_VIEW_MODELS` and `every single bootstrapAppGraph resolves is bound` plug the two ways in, and `CommitHash`, whose sole consumer is a `koinInject` in `AppNavHost`, is covered by `AndroidPlatformModuleTest` instead. With a sentinel `Clock` and `TimeZone` bound, it also asserts by identity that every `Clock` / `TimeZone` field on a `com.emm.` class is the bound instance. It and `CoreGraphKoinTest` close the graph through `closeGraph`, which cancels the Supabase client's auth scope and waits for its jobs off `Main`: one left running races `MainDispatcherRule`'s next `setMain` (#630).

The snapshot tests that run a JSON file into real SQLite live here too (`src/test/.../core/backup/`), for the same reason: only the app sees `:core:backup`, which writes the file, and `:core:database`, which owns the rows. `src/test/resources/backup/snapshot-v4-trunk.json` is what the exporter produced before the split, and `GoldenSnapshotRestoreTest` fails the day a format change stops reading it.
