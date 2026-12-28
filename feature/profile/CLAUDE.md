# :feature:profile — CLAUDE.md

The fifth bottom-bar tab, "Más" (ADR 022), titled Ajustes: a `ScreenHeader`, `BackupNotice` only when the copy needs attention, then `MonthSection` (Categorías, Con qué pagas, Deudas), `DataSection` (the cloud copy where it is available, the file, the import), `AppSection` (Privacidad), `IdentitySection` (signed in, cloud copy available) and the version. The actions of the cloud copy and of the account are in `BackupSheet` and `IdentitySheet`. `privacy/` holds Privacidad, its notes (`privacyNotes`) and the link to the full policy. `ProfileViewModel` with its `UiState` / `Intent` / `Effect`, `ProfileRoute`, `profileEntries` and the copy mappers live in `com.emm.justchill.feature.profile`, in one source set (ADR 025 Decision 7): `src/main`. The messages (`ProfileMessage.toText()` in `ProfileMessageCopy.kt`) and the texts derived from state (`BackupRowUi.toText()` and `toLine()` in `BackupText.kt` and the getters on `ProfileUiState`) are plain functions and getters; the static section and row labels are written in the section files. `checkComposeFreeViewModels` keeps Compose out of `*ViewModel.kt` and `*UiState.kt`, and out of no other file.

One flat package plus `privacy/`: the backup rows are fields of `ProfileUiState` and their copy mappers read its types, so a `backup/` sub-package would import the root and be imported back. The privacy screen shares nothing with them and sits on its own.

`justchill.android.feature`, plus `kotlinx-coroutines-core`, `kotlinx-datetime`, `androidx-lifecycle-runtime-compose` (`collectAsStateWithLifecycle`) and `androidx-material-icons-extended` (the row glyphs). `compose_stability.conf` declares `com.emm.justchill.**` stable: without it the compiler cannot prove `ProfileUiState` stable, because its `session`, `lastExport` and `backupRow` are sealed interfaces. Depends on `:core:ui`, `:core:presentation` and `:core:domain`, and on `:core:testing` in the tests; `checkModuleBoundaries` fails the gate on any other edge. The atoms and the tokens are `:core:ui`'s, `toUserMessage` is `:core:presentation`'s: consume them, never copy them here.

`./gradlew :feature:profile:testDebugUnitTest`. `ProfileScreenTest`, `ProfileScreenFitTest`, `ProfileSheetsTest`, `ExportSheetTest` and `PrivacyPolicyScreenTest` compose on Robolectric, by `:feature:loan`'s `## Composition tests` recipe. `MainDispatcherRule`, `FakeTodayFlow` and `FakeBackupAvailability` come from `:core:testing`. `ProfileViewModelBackupFailureTest` stayed in `:androidApp`'s test set under this package: it wires a real `BackupOrchestrator`, an `:androidApp` class a feature module may not see.

## Koin and the graph

`profileModule` is declared here and binds `ProfileViewModel`, nothing else; the DSL builds its constructor by hand, so every dependency is listed, `clock` included. `:androidApp`'s `wiring/ProfileWiring.kt` includes it and binds one use case of its own, `ExportTransactionsCsvUseCase`; every other port this feature injects is app-level backup, auth, account or category vocabulary already bound in `backupModule`, `dataModule` and `authWiring`. `ProfileViewModel` is listed in `AppGraphKoinTest`'s `EXPECTED_VIEW_MODELS`.

## Routes and cross-feature navigation

`ProfileRoute` is a `BottomBarRoute`, the `Más` tab (ADR 022) and the only way in; `PrivacyPolicyRoute` is another, pushed from this screen, the one door into `privacy/`. Both are in `profileRoutes`, which `RouteSerializationTest` concatenates. Categories, accounts, loans and sign-in all leave this feature, so each arrives as an `(AppNavigator) -> Unit` callback supplied by `AppEntryGraph.kt`, never as a route value. Categorías and Deudas take `pushToTop`, never `push`, which silently does nothing on a buried route. `pushToTop` cannot strand the user here, because this tab's stack is rooted at `ProfileRoute`, which no row pushes, so a row never truncates below it. Con qué pagas takes `selectTab`, because Cuentas is a tab. `rememberPlatformHostActions` stays in `:androidApp`'s `shell/`: the SAF launchers must be registered at the nav host root, or a picker result arriving after its entry left composition is dropped.

## Backup

- `BackupAvailability` (`:core:domain`) reaches `ProfileViewModel` injected and lands once in `ProfileUiState.isCloudBackupAvailable`: `dev` true, `prod` false. Where it is false nothing speaks of the cloud: no notice, no row, no account section. Turning it on for `prod` is a disclosure change first — see `androidApp/CLAUDE.md` `## Backup` and ADR 009.
- A backup failure never signs out and reaches the UI only as `ProfileEffect.Notify`, never `ShowError`, which would read as expired credentials. `verifyBackup` follows the same rule.
- `BackupRowUi` ranks `NeedsAccount` > `DisclosurePending` > `BackingUp`: the orchestrator raises `isBackingUp` for the whole cycle, including one about to refuse, so ranking `BackingUp` higher would flash "Respaldando…" over a device uploading nothing. `DisclosurePending` is `Warning`, never `Danger`. A failure annotates the snapshot (`Failed` carries a `LastSnapshot`); warn on the count, never on the reason.
- `severity()` and `toText()` stay out of composables (`BackupTextTest` and `ProfileViewModelBackupRowTest` pin them). `BackupNotice` draws nothing at `Normal`.
- The record of a backup is local and per account, so a missing one is no proof that the cloud holds none: after a reinstall, or in another account, it can be there. A sentence built from it says "No tenemos registro", never that no backup exists.
- `:androidApp`'s `disclosureIsPending` and `ProfileViewModel`'s `resolveBackupRow` answer the same question and must agree. The first one feeds `BackupDisclosureSignal`, whose reader is `AppNavHost`'s bar: a `warning` dot on the Más slot while a signed-in account has not acknowledged the disclosure.
- `SessionUiState.Initializing` claims neither an account nor its absence: no account section, no sign-in, and the cloud row reads "Viendo cómo está tu copia…". Only `SignedOut` asks to sign in.
- The acknowledgement is written regardless of the running op so it is never lost; only the follow-on cycle is gated.
- Staleness is read through `GetBackupStalenessUseCase` inside a broad catch on purpose: a frozen Perfil is the alternative, and the row falls back to an undated snapshot rather than claiming a health it could not determine. The row also recomputes on every `BackupRepository.observeLatestLocalChangeAt()` emission, so a saved movement turns it `Stale` with no session or health change; a `BackupRepository` mock in a ViewModel fixture stubs it or the row never resolves.
- `ExportHistory` (`:core:domain`) is the export watermark seam; its Settings-backed `LocalExportHistory` is `:androidApp`'s `core/backup/`. A saved export records itself only when the whole file was written. A provider that fails after the file was closed, such as an upload to the cloud, reports nothing, so that file still reads "Listo".
- Restoring replaces everything, so `ImportConfirmationDialog` gates it and the file, its name and its json, arrives through `bindings.results.pickedBackup`. Both answers of the dialog settle that slot for the file it shows: a confirmation imports nothing when a newer pick took its place.

## Effects while the tab is hidden

`ProfileEntry` reports its visibility with `ScreenVisibilityChanged`, and `ProfileEffectOutbox` decides what an operation that finishes meanwhile leaves for the next visit. The question per effect is whether something that happens later can make it false before it is read.

An operation's result takes one of two paths. What its block reports goes through `ProfileEffectOutbox`. What `launchOp`'s block throws, the CSV export's apart, goes through `launchSafe`'s `onError` straight to the effect channel, past the outbox: `ShowError`, `ImportFailed` and `BackupVerifyFailed` from a failed query wait there and are read once on return (`:androidApp`'s `AccountDeletionWhileHiddenTest`).

A CSV that fails under the open export sheet is `ProfileUiState.csvFailure`, drawn under its row, because the page's snackbar is behind the sheet. The sheet confirms it with `CsvFailureShown` once it is staying open. A failure not yet shown when no sheet is open goes to the page through the outbox, so it is told in one place and lost only with the process (`updateStateThenTellCsvFailureWithNoSheet`).

- Dropped: a finished success, a refused tap, and `BackupFailed`, because an automatic backup can succeed later without an event and `BackupRowUi.Failed` already shows a live failure. `ShowReadError` too: coming back reads the categories again. A failed read of the accounts sends no effect: its row says it.
- Kept: the failures only this screen can retry, and `SessionClosedLocallyOnly`. `ExportIncomplete` is kept too, but the host sends it and not the ViewModel (`:androidApp`'s `PlatformHostActions.kt`): the picked file exists and is not a backup.
- Kept and rechecked on return: `BackupNotVerified`, which a newer snapshot makes false and no row shows.
- The same list decides for a message the host holds while another screen covers Más: `ProfileEntries` hands `showMessage` the effect's `isWorthReadingLater`, which carries the predicate `verifyBackup` built (`:androidApp`'s `UnrestorableBackupMessageTest`).
- A file that was ready becomes the "No pude exportar…" notice: its picker or share sheet never opened, so nothing was saved.

## Screens

- `ImportConfirmationDialog`, `DeleteAccountDialog` and `ImportBackupDialog` use `EmmDialog`.
- `ProfileScreen.kt` is layout only, one sibling file per section. The sections draw `SettingsRow`; `ProfileRow` is left to `ExportSheet`.
- An intent that signs out, deletes the account, backs up, verifies the copy or accepts its destination is an `ActionOfADialog`: the ViewModel closes the dialog before it runs, because the message is drawn behind a sheet. The export sheet's CSV buttons leave it open, and its file button and the import dialogs close the dialog themselves, so theirs are not. `DialogChange` opens or closes one, and opens none while an operation runs. Signing out closes the ones that need a session (`withSession`).
