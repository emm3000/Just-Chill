# :feature:profile — CLAUDE.md

Ajustes, the page that Inicio's gear opens, and the pages behind it. The root holds Ajustes, laid out in `ProfileScreen.kt` with one sibling file per section, and the page that brings a copy (`BringCopy*`). `cloud/` is the page of the cloud copy, `choose/` the list of the account's copies, `replace/` the question before a copy replaces the ledger, `identity/` Cuenta, `privacy/` Privacidad and `phrase/` the words they share. The texts derived from state are plain functions, outside composables; the static labels are written in the section files. `checkComposeFreeViewModels` keeps Compose out of `*ViewModel.kt` and `*UiState.kt`, and out of no other file.

The packages import one way: the root imports the rest and none imports the root; `choose/` imports `cloud/`, `identity/`, `phrase/` and `replace/`; `cloud/` imports `identity/` and `phrase/`; `replace/` imports `phrase/`.

`justchill.android.feature`, plus `kotlinx-coroutines-core`, `kotlinx-datetime`, `androidx-activity-compose`, `androidx-lifecycle-runtime-compose` (`collectAsStateWithLifecycle`) and `androidx-material-icons-extended` (the row glyphs). `compose_stability.conf` declares `com.emm.justchill.**` stable: without it the compiler cannot prove `ProfileUiState` stable, because it holds sealed interfaces. Depends on `:core:ui`, `:core:presentation` and `:core:domain`, and on `:core:testing` in the tests; `checkModuleBoundaries` fails the gate on any other edge. The atoms and the tokens are `:core:ui`'s, `toUserMessage` is `:core:presentation`'s: consume them, never copy them here.

`./gradlew :feature:profile:testDebugUnitTest`. Every `*ScreenTest`, `*FitTest` and `*SheetTest` composes on Robolectric, by `:feature:loan`'s `## Composition tests` recipe. `MainDispatcherRule`, `FakeTodayFlow` and `FakeBackupAvailability` come from `:core:testing`. `ProfileViewModelBackupFailureTest` is in `:androidApp`'s test set under this package: it wires a real `BackupOrchestrator`, an `:androidApp` class a feature module may not see.

## Koin and the graph

`profileModule` is declared here and binds the four ViewModels, `CloudCopyReader`, `ProfileRowsReader`, `PhoneFileExport` and `PhoneFileWriter`. `ChooseCopyViewModel` takes its route as a parameter. `:androidApp`'s `wiring/ProfileWiring.kt` includes it and binds one use case of its own, `ExportTransactionsCsvUseCase`, and `ThemeSetting`, this feature's port of the theme choice, to `:androidApp`'s `ThemePreference`; `ThemeSheet` picks it. Every other port this feature injects is app-level backup, auth, account or category vocabulary already bound in `backupModule`, `dataModule` and `authWiring`. Every ViewModel here is listed in `AppGraphKoinTest`'s `EXPECTED_VIEW_MODELS`.

## Routes and cross-feature navigation

Every route here is a plain `AppRoute`, listed in `profileRoutes`, which `RouteSerializationTest` concatenates. The limit, the categories, the accounts and sign-in all leave this feature, so each arrives as an `(AppNavigator) -> Unit` callback supplied by `AppEntryGraph.kt`, never as a route value. Categorías takes `pushToTop`, never `push`, which silently does nothing on a buried route. `rememberPlatformHostActions` stays in `:androidApp`'s `shell/`: the SAF launchers must be registered at the nav host root, or a picker result arriving after its entry left composition is dropped.

## Backup

- A file saved from the list of copies that fails after the page closes is told by the entry (`ChooseCopyEntry.kt`), on the page that is open.
- `BackupAvailability` (`:core:domain`) reaches `ProfileViewModel` injected and lands once in `ProfileUiState.isCloudBackupAvailable`: `dev` true, `prod` false. Where it is false nothing speaks of the cloud, and bringing a copy opens the file picker instead of `BringCopyRoute`. Turning it on for `prod` is a disclosure change first — see `androidApp/CLAUDE.md` `## Backup` and ADR 009.
- `hasIdentitySection` asks only for a session, never for `isCloudBackupAvailable`: where the cloud copy is off, an account made with an older version keeps its row, to sign out and to delete it. Its texts come in two sets: `identity/IdentityText.kt` has most of them, `IdentityUiState.signOutLine` the sign-out line, and `IdentityNotice.kt` the notices of a sign-out or a deletion that worked, the same in both. With the cloud copy off they speak of the account and never of a copy.
- A backup failure never signs out and reaches the UI only as `ProfileEffect.Notify`, never `ShowError`, which would read as expired credentials.
- `CloudCopyReader` looks for the last copy in the account through `CopyLookup`, once each time its page is resumed and never while it is paused. It says `Loading` until the first answer and keeps the last one for the same copy until the next. `UpToDate` needs the copy to have been seen in the list. One that was not seen is `TakenByAnotherPhone`, which says it is gone, only when a later copy of another phone is there; else, if nothing worse is known (`withRecord` holds the order), it is `NotConfirmed`, never lost.
- `CloudCopyReader` gives one `CloudCopyStatus`, which Ajustes and the page of the cloud copy both read; its words are in `CloudCopyText.kt`, its button in `CloudCopyAction.kt` and its look in `CloudCopyStatusLook.kt`. `ConsentPending` ranks over `Uploading`: the orchestrator raises `isBackingUp` for the whole cycle, including one about to refuse, so the other order would say that a phone uploading nothing is uploading. `ConsentPending` is a warning, never danger.
- The record of a backup is local and per account, so a missing one is no proof that the cloud holds none: after a reinstall, or in another account, it can be there. A sentence built from it speaks of this phone, never of the cloud.
- `rememberSignInDoor` remembers that sign-in was opened from here and reports the return. `BeforeTheFirstUpload` then waits for the session and offers the account's copies when `CheckCopiesFromElsewhereUseCase` finds one or cannot tell; otherwise it asks for the consent if it is missing. A page that covers Ajustes cancels the wait and closes the consent (`PageCovered`).
- While the session is `Initializing` the status is `Loading`, which claims neither an account nor its absence. Only a signed-out session asks to sign in.
- The consent is written whatever operation runs, so it is never lost; only the cycle that follows is gated.
- A ledger that cannot be read gives `CloudCopyStatus.Unreadable`, from a broad catch on purpose: a frozen Ajustes is the alternative. The status is worked out again on every `observeLatestLocalChangeAt()` emission, so a saved movement turns it `Stale` with no change of session or health; a `BackupRepository` mock in a ViewModel fixture stubs it or the status never resolves.
- `ExportHistory` (`:core:domain`) is the export watermark seam; its Settings-backed `LocalExportHistory` is `:androidApp`'s `core/backup/`. A saved export records itself only when the whole file was written. A provider that fails after the file was closed, such as an upload to the cloud, reports nothing, so that file still reads "Listo".
- A copy replaces everything, so `ReplaceSheet` asks first, with both sides in figures; only an Untouched ledger takes the copy with no question. The file arrives through `bindings.results.pickedFile`, cleared as soon as it is taken, and `CopyReplacement` keeps the copy in hand until the question is answered or closed.
- The question is about the ledger it shows. `RestoreSnapshotUseCase` compares the whole ledger with it and writes nothing when they differ, and the question comes back with the new figures (`ReplaceFailure.PhoneChanged`). It is checked on coming back to the page and after saving the phone first too.
- `BringCopyHost` runs the flow on another feature's page: the welcome page and the empty Inicio. There only what is about the copy is told (`ProfileEffect.isAboutTheCopy`). `isBringing` stays on until `ImportDone` has been shown (`hasCopyToTell`), because the operation ends before its message is read and a page that left earlier would lose it.

## Effects while the page is covered

`ProfileEntry` reports its visibility with `ScreenVisibilityChanged`, and `ProfileEffectOutbox` decides what an operation that finishes meanwhile leaves for the next visit. The question per effect is whether something that happens later can make it false before it is read.

An operation's result takes one of two paths. What its block reports goes through `ProfileEffectOutbox`. What `launchOp`'s block throws, the CSV export's apart, goes through `launchSafe`'s `onError` straight to the effect channel, past the outbox: `ShowError` and `ImportFailed` wait there and are read once on return.

A CSV that fails under the open export sheet is `ProfileUiState.csvFailure`, drawn under its row, because the page's snackbar is behind the sheet. The sheet confirms it with `CsvFailureShown` once it is staying open. A failure not yet shown when no sheet is open goes to the page through the outbox, so it is told in one place and lost only with the process (`updateStateThenTellCsvFailureWithNoSheet`).

- Dropped: a finished success, a refused tap, and `BackupFailed`, because an automatic backup can succeed later without an event and `CloudCopyStatus.Failed` already shows a live failure. `ShowReadError` too: coming back reads the categories again. A failed read of the accounts sends no effect: its row says it.
- Kept: the failures only this screen can retry, and `ImportDone`, because nothing later makes it false. `ExportIncomplete` is one of those failures: the picked file existed and was no copy. The ViewModel tells how an export ended from the host's `FileSaveResult`; the host itself tells only the `ExportFailed` of an export whose request was lost with the process (`:androidApp`'s `PlatformHostActions.kt`).
- The same list decides for a message the host holds while another screen covers Ajustes: `ProfileEntries` hands `showMessage` the effect's `isWorthReadingLater`.
- A file that was ready becomes the "No pude exportar…" notice: its picker or share sheet never opened, so nothing was saved.

## Screens

- In Ajustes, Copia en la nube and `BringFileHost`, a tap that opens a sheet or the file picker ("Tema", "Guardar en un archivo", "Revisar") goes through `rememberTapsWhenResumed`; what a sheet sends does not (`SheetTappedWhileAjustesLeavesTest` and `SheetWhileThePhoneIsPausedTest` in `:androidApp`).
- `ReplaceSheet` and `FileRefusedSheet` use `AskSheet`.
- An `ActionOfADialog` is an intent whose dialog the ViewModel closes before it runs, because the message is drawn behind a sheet. The export sheet's table row leaves it open and its copy row closes it itself, so neither is one; nor are the answers of `ReplaceSheet`, which stays open to say how they ended. `DialogChange` opens or closes one, and opens none while an operation runs.
- Cuenta leaves by itself, once, when the session ends (`hasLeft`).
- A failed deletion is told through `toIdentityMessage`, never `toUserMessage` alone, which names the copies.
