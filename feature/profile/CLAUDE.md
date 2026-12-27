# :feature:profile — CLAUDE.md

The fifth bottom-bar tab, "Más" (ADR 022), drawn as a page (ADR 026): a `PageHeader`, a callout with the one sentence of the backup's state (`BackupCallout.kt`), then sections — `Respaldo` (only where cloud backup is available: the pending disclosure and its row, Iniciar sesión when signed out, Respaldar ahora, Verificar respaldo), `Cuenta` (signed in only), `Registro` (Categorías, Préstamos), `Datos` (Exportar mi data, Importar respaldo) and `App` (Acerca de, Privacidad) — and the commit hash row. Movimientos, Reporte del mes and Cuentas left this screen for their own tabs when ADR 022 landed. `privacy/` holds the privacy policy screen and its route. `ProfileViewModel` with its `UiState` / `Intent` / `Effect`, `ProfileRoute`, `profileEntries` and the copy mappers live in `com.emm.justchill.feature.profile`, in one source set (ADR 025 Decision 7): `src/main`. The messages (`ProfileMessage.toText()` in `ProfileMessageCopy.kt`) and the texts derived from state (`BackupRowUi.toSentence()` in `BackupSentence.kt` and the getters on `ProfileUiState`) are plain functions and getters; the static section and row labels are written in the section files. `checkComposeFreeViewModels` keeps Compose out of `*ViewModel.kt` and `*UiState.kt`, and out of no other file.

One flat package plus `privacy/`: the backup rows are fields of `ProfileUiState` and their copy mappers read its types, so a `backup/` sub-package would import the root and be imported back. The privacy screen shares nothing with them and sits on its own.

`justchill.android.feature`, plus `kotlinx-coroutines-core`, `kotlinx-datetime`, `androidx-lifecycle-runtime-compose` (`collectAsStateWithLifecycle`) and `androidx-material-icons-extended` (the row glyphs). `compose_stability.conf` declares `com.emm.justchill.**` stable: without it the compiler cannot prove `ProfileUiState` stable, because its `session`, `lastExport` and `backupRow` are sealed interfaces. Depends on `:core:ui`, `:core:presentation` and `:core:domain`, and on `:core:testing` in the tests; `checkModuleBoundaries` fails the gate on any other edge. The atoms and the tokens are `:core:ui`'s, `toUserMessage` is `:core:presentation`'s: consume them, never copy them here.

`./gradlew :feature:profile:testDebugUnitTest`. `ProfileScreenTest` and `PrivacyPolicyScreenTest` compose on Robolectric, by `:feature:loan`'s `## Composition tests` recipe. `MainDispatcherRule`, `FakeTodayFlow` and `FakeBackupAvailability` come from `:core:testing`. `ProfileViewModelBackupFailureTest` stayed in `:androidApp`'s test set under this package: it wires a real `BackupOrchestrator`, an `:androidApp` class a feature module may not see.

## Koin and the graph

`profileModule` is declared here and binds `ProfileViewModel`, nothing else; the DSL builds its constructor by hand, so every dependency is listed, `clock` included. `:androidApp`'s `wiring/ProfileWiring.kt` includes it and binds one use case of its own, `ExportTransactionsCsvUseCase`; every other port this feature injects is app-level backup, auth or category vocabulary already bound in `backupModule`, `dataModule` and `authWiring`. `ProfileViewModel` is listed in `AppGraphKoinTest`'s `EXPECTED_VIEW_MODELS`.

## Routes and cross-feature navigation

`ProfileRoute` is a `BottomBarRoute`, the `Más` tab (ADR 022) and the only way in; `PrivacyPolicyRoute` is another, pushed from this screen, the one door into `privacy/`. Both are in `profileRoutes`, which `RouteSerializationTest` concatenates. Categories, loans, the manifesto and sign-in all leave this feature, so each arrives as an `(AppNavigator) -> Unit` callback supplied by `AppEntryGraph.kt`, never as a route value. Every destination row takes `pushToTop`, never `push`, which silently does nothing on a buried route. `pushToTop` cannot strand the user here, because this tab's stack is rooted at `ProfileRoute`, which no row pushes, so a row never truncates below it. `rememberPlatformHostActions` stays in `:androidApp`'s `shell/`: the SAF launchers must be registered at the nav host root, or a picker result arriving after its entry left composition is dropped.

## Backup

- `BackupAvailability` (`:core:domain`) reaches `ProfileViewModel` injected and lands once in `ProfileUiState.isCloudBackupAvailable`: `dev` true, `prod` false. `ProfileScreen` draws `BackupSection` only when it is true, and the callout reads the same field through `backupSentence` and `backupSeverity` on `ProfileUiState`: where it is false, the sentence says that the data never leaves the phone and no row offers a cloud action. Turning it on for `prod` is a disclosure change first — see `androidApp/CLAUDE.md` `## Backup` and ADR 009.
- A backup failure never signs out and reaches the UI only as `ProfileEffect.Notify`, never `ShowError`, which would read as expired credentials. `verifyBackup` follows the same rule.
- `BackupRowUi` ranks `NeedsAccount` > `DisclosurePending` > `BackingUp`: the orchestrator raises `isBackingUp` for the whole cycle, including one about to refuse, so ranking `BackingUp` higher would flash "Respaldando…" over a device uploading nothing. `DisclosurePending` is `Warning`, never `Danger`. A failure annotates the snapshot (`Failed` carries a `LastSnapshot`); warn on the count, never on the reason.
- `severity()` and `toSentence()` stay out of composables (`BackupSentenceTest` and `ProfileViewModelBackupRowTest` pin them). The callout is `slate` in every state: a warning or a danger changes its icon and sets the sentence in semibold.
- The record of a backup is local and per account, so a missing one is no proof that the cloud holds none: after a reinstall, or in another account, it can be there. A sentence built from it says "no tengo registro", never that no backup exists.
- `:androidApp`'s `disclosureIsPending` and `resolveBackupRow` answer the same question and must agree. The first one feeds `BackupDisclosureSignal`, whose reader is `AppNavHost`'s bar: a `warning` dot on the Más slot while a signed-in account has not acknowledged the disclosure.
- `SessionUiState.Initializing` claims neither an account nor its absence: no `Cuenta` section, no Iniciar sesión row, and the callout reads "Cargando el estado de tu respaldo…". Only `SignedOut` asks to sign in.
- The acknowledgement is written regardless of the running op so it is never lost; only the follow-on cycle is gated.
- Staleness is read through `GetBackupStalenessUseCase` inside a broad catch on purpose: a frozen Perfil is the alternative, and the row falls back to an undated snapshot rather than claiming a health it could not determine. The row also recomputes on every `BackupRepository.observeLatestLocalChangeAt()` emission, so a saved movement turns it `Stale` with no session or health change; a `BackupRepository` mock in a ViewModel fixture stubs it or the row never resolves.
- `ExportHistory` (`:core:domain`) is the export watermark seam; its Settings-backed `LocalExportHistory` is `:androidApp`'s `core/backup/`. A saved export records itself only when the whole file was written. A provider that fails after the last byte reports nothing, so that file still reads "Listo".
- Restoring replaces everything, so `ImportConfirmationDialog` gates it and the file, its name and its json, arrives through `bindings.results.pickedBackup`. Both answers of the dialog settle that slot for the file it shows: a confirmation imports nothing when a newer pick took its place.

## Effects while the tab is hidden

`ProfileEntry` reports its visibility with `ScreenVisibilityChanged`, and `ProfileEffectOutbox` decides what an operation that finishes meanwhile leaves for the next visit. The question per effect is whether something that happens later can make it false before it is read.

An operation's result takes one of two paths. What its block reports goes through `ProfileEffectOutbox`. What `launchOp`'s block throws goes through `launchSafe`'s `onError` straight to the effect channel, past the outbox: `ShowError`, `ImportFailed`, `BackupVerifyFailed` and `CsvExportFailed` from a failed query wait there and are read once on return (`:androidApp`'s `AccountDeletionWhileHiddenTest`).

- Dropped: a finished success, a refused tap, and `BackupFailed`, because an automatic backup can succeed later without an event and `BackupRowUi.Failed` already shows a live failure.
- Kept: the failures only this screen can retry, and `SessionClosedLocallyOnly`. `ExportIncomplete` is kept too, but the host sends it and not the ViewModel (`:androidApp`'s `PlatformHostActions.kt`): the picked file exists and is not a backup.
- Kept and rechecked on return: `BackupNotVerified`, which a newer snapshot makes false and no row shows.
- The same list decides for a message the host holds while another screen covers Más: `ProfileEntries` hands `showMessage` the effect's `isWorthReadingLater`, which carries the predicate `verifyBackup` built (`:androidApp`'s `UnrestorableBackupMessageTest`).
- A file that was ready becomes the "No pude exportar…" notice: its picker or share sheet never opened, so nothing was saved.

## Screens

- The privacy policy screen has a `JcTopBar` with `BackBtn` over a body that scrolls. `ImportConfirmationDialog`, `DeleteAccountDialog` and `ImportBackupDialog` use `EmmDialog`.
- The screen is layout only: `ProfileScreen.kt` composes `BackupCallout.kt`, `BackupSection.kt`, `AccountSection.kt`, `DestinationsSection.kt`, `DataSection.kt`, `AppSection.kt` and `CommitFooter.kt`, one sibling file per section, over `ProfileSection.kt` and `ProfileRow.kt`.
- `commitHashUi()` is the pattern for pure UI logic: a plain function beside the screen with a test here, never logic inside a composable.
