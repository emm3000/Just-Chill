# :feature:profile — CLAUDE.md

Ajustes, the page that Inicio's gear opens, and the pages behind it. The root holds Ajustes, laid out in `ProfileScreen.kt` with one sibling file per section, and the page that brings a copy (`BringCopy*`). `cloud/` is the page of the cloud copy, `choose/` the list of the account's copies, `replace/` the question before a copy replaces the ledger, `identity/` Cuenta, `privacy/` Privacidad and `phrase/` the words they share. The texts derived from state are plain functions, outside composables; the static labels are written in the section files. `checkComposeFreeViewModels` keeps Compose out of `*ViewModel.kt` and `*UiState.kt`, and out of no other file.

The packages import one way: the root imports the rest and none imports the root; `choose/` imports `cloud/`, `identity/`, `phrase/` and `replace/`; `cloud/` imports `identity/` and `phrase/`; `replace/` imports `phrase/`.

`justchill.android.feature`, plus `kotlinx-coroutines-core`, `kotlinx-datetime`, `androidx-activity-compose`, `androidx-lifecycle-runtime-compose` (`collectAsStateWithLifecycle`) and `androidx-material-icons-extended` (the row glyphs). `compose_stability.conf` declares `com.emm.justchill.**` stable: without it the compiler cannot prove `ProfileUiState` stable, because it holds sealed interfaces. Depends on `:core:ui`, `:core:presentation` and `:core:domain`, and on `:core:testing` in the tests; `checkModuleBoundaries` fails the gate on any other edge. The atoms and the tokens are `:core:ui`'s, `toUserMessage` is `:core:presentation`'s: consume them, never copy them here.

`./gradlew :feature:profile:testDebugUnitTest`. Every `*ScreenTest`, `*FitTest` and `*SheetTest` composes on Robolectric, by `:feature:loan`'s `## Composition tests` recipe. `MainDispatcherRule`, `FakeTodayFlow` and `FakeBackupAvailability` come from `:core:testing`. `ProfileViewModelBackupFailureTest` is in `:androidApp`'s test set under this package: it wires a real `BackupOrchestrator`, an `:androidApp` class a feature module may not see.

## Koin and the graph

`profileModule` is declared here and binds the five ViewModels, `CloudCopyReader`, `ProfileRowsReader`, `PhoneFileExport` and `PhoneFileWriter`. `ChooseCopyViewModel` takes its route as a parameter. `:androidApp`'s `wiring/ProfileWiring.kt` includes it and binds one use case of its own, `ExportTransactionsCsvUseCase`, and `ThemeSetting`, this feature's port of the theme choice, to `:androidApp`'s `ThemePreference`; `ThemeSheet` picks it. Every other port this feature injects is app-level backup, auth, account or category vocabulary already bound in `backupModule`, `dataModule`, `supabaseModule` and `authWiring`. Every ViewModel here is listed in `AppGraphKoinTest`'s `EXPECTED_VIEW_MODELS`.

## Routes and cross-feature navigation

Every route here is a plain `AppRoute`, listed in `profileRoutes`, which `RouteSerializationTest` concatenates. The limit, the categories, the accounts and sign-in all leave this feature, so each arrives as an `(AppNavigator) -> Unit` callback supplied by `AppEntryGraph.kt`, never as a route value. `rememberPlatformHostActions` stays in `:androidApp`'s `shell/`: the SAF launchers must be registered at the nav host root, or a picker result arriving after its entry left composition is dropped.

## Backup

- A file saved from the list of copies that fails after the page closes is told by the entry (`ChooseCopyEntry.kt`), on the page that is open.
- `BackupAvailability` (`:core:domain`) reaches `ProfileViewModel` and `BringCopyViewModel` injected and lands once in the `isCloudBackupAvailable` of each state: `dev` true, `prod` false. Where it is false nothing speaks of the cloud: `BringCopyRoute`, which Ajustes, Inicio and Bienvenida open, offers only the file. Turning it on for `prod` is a disclosure change first — see `androidApp/CLAUDE.md` `## Backup` and ADR 009.
- `hasIdentitySection` asks only for a session, never for `isCloudBackupAvailable`: where the cloud copy is off, an account made with an older version keeps its row, to sign out and to delete it. Its texts come in two sets: `identity/IdentityText.kt` has most of them, `IdentityUiState.signOutLine` the sign-out line, and `IdentityNotice.kt` the notices of a sign-out or a deletion that worked, the same in both. With the cloud copy off they speak of the account and never of a copy.
- A backup failure never signs out and is never a message: it is `CloudCopyStatus.Failed`, which Ajustes and the page of the cloud both show.
- `CloudCopyReader` says how the last copy is from the record of this phone and never lists the account. So `EarlierCopy.LastKnown` names a copy by its day, and its text never says that it is still there. `UpToDate` ends with `FORK_RULE`: nothing looks for a second phone (ADR 031).
- `CloudCopyReader` gives one `CloudCopyStatus`, which Ajustes and the page of the cloud copy both read; its words are in `CloudCopyText.kt`, the button of the page in `CloudCopyAction.kt` and its look in `CloudCopyStatusLook.kt`. The notice of Ajustes has one label, `OPEN_CLOUD_COPY`, and only opens the page. `ConsentPending` ranks over `Uploading`: the orchestrator raises `isBackingUp` for the whole cycle, including one about to refuse, so the other order would say that a phone uploading nothing is uploading. `ConsentPending` is a warning, never danger.
- The record of a backup is local and per account, so a missing one is no proof that the cloud holds none: after a reinstall, or in another account, it can be there. A sentence built from it speaks of this phone, never of the cloud.
- `rememberSignInDoor` remembers that sign-in was opened from the page of the cloud and reports the return. `BeforeTheFirstUpload` then waits for the session and offers the account's copies when `CheckCopiesFromElsewhereUseCase` finds one or cannot tell; otherwise it asks for the consent if it is missing. The wait lives in the ViewModel of that page and ends with it.
- While the session is `Initializing` the status is `Loading`, which claims neither an account nor its absence. Only a signed-out session asks to sign in.
- A ledger that cannot be read gives `CloudCopyStatus.Unreadable`, from a broad catch on purpose: a frozen Ajustes is the alternative. Ajustes reads it again on coming back; the page has a button. The status is worked out again on every `observeLatestLocalChangeAt()` emission, so a saved movement turns it `Stale` with no change of session or health; a `BackupRepository` mock in a ViewModel fixture stubs it or the status never resolves.
- `ExportHistory` (`:core:domain`) is the export watermark seam; its Settings-backed `LocalExportHistory` is `:androidApp`'s `core/backup/`. A saved export records itself only when the whole file was written. A provider that fails after the file was closed, such as an upload to the cloud, reports nothing, so that file still reads "Listo".
- A copy replaces everything, so `ReplaceSheet` asks first, with both sides in figures; only an Untouched ledger takes the copy with no question, and only when every row that is counted could be read (`unreadRowsOfCopy`). The file arrives through `bindings.results.pickedFile`, which only `BringCopyEntry` takes, and which is cleared as soon as it is taken, and `CopyReplacement` keeps the copy in hand until the question is answered or closed.
- The question is about the ledger it shows. `RestoreSnapshotUseCase` compares the whole ledger with it and writes nothing when they differ, and the question comes back with the new figures (`ReplaceFailure.PhoneChanged`). It is checked when it is answered and after saving the phone first, never on coming back to the page.
- `BringCopyViewModel.launchInTurn` makes a file, a save and a confirm wait for each other and for an upload. Ajustes holds its row "Traer una copia" while it saves a file (`ProfileUiState.isSavingFile`), because a phone replaced before its file is whole could be lost.

## Effects while the page is covered

`ProfileEntry` reports its visibility with `ScreenVisibilityChanged`, and `ProfileEffectOutbox` decides what an operation that finishes meanwhile leaves for the next visit. `ScreenVisibilityChanged` also reads the last export again, because the page that brings a copy saves files too. The question per effect is whether something that happens later can make it false before it is read.

An operation's result takes one of two paths. What its block reports goes through `ProfileEffectOutbox`. What `launchOp`'s block throws, the CSV export's apart, goes through `launchSafe`'s `onError` straight to the effect channel, past the outbox: `ShowError` waits there and is read once on return. The page that brings a copy has no outbox, and its `ImportFailed` waits in its own channel.

A CSV that fails under the open export sheet is `ProfileUiState.csvFailure`, drawn under its row, because the page's snackbar is behind the sheet. The sheet confirms it with `CsvFailureShown` once it is staying open. A failure not yet shown when no sheet is open goes to the page through the outbox, so it is told in one place and lost only with the process (`updateStateThenTellCsvFailureWithNoSheet`).

- Dropped: a finished success and a refused tap. `ShowReadError` too: coming back reads the categories again. A failed read of the accounts sends no effect: its row says it.
- Kept: the failures only this screen can retry. A landed copy is no message of Ajustes: it is `BringCopyEffect.CopyLanded`, which waits in the channel of its page. `ExportIncomplete` is one of those failures: the picked file existed and was no copy. The ViewModel tells how an export ended from the host's `FileSaveResult`; the host itself tells only the `ExportFailed` of an export whose request was lost with the process (`:androidApp`'s `PlatformHostActions.kt`).
- The same list decides for a message the host holds while a pad or an edit page covers Ajustes: `ProfileEffectHandling.kt` hands `showMessage` the effect's `isWorthReadingLater`.
- A file that was ready becomes the "No pude exportar…" notice: its picker or share sheet never opened, so nothing was saved.

## Screens

- In Ajustes, Copia en la nube and `BringCopyEntry`, a tap that opens a sheet or the file picker ("Tema", "Guardar en un archivo", "Revisar") is `dropUnlessResumed`; what a sheet sends does not (`SheetTappedWhileAjustesLeavesTest` and `SheetWhileThePhoneIsPausedTest` in `:androidApp`).
- `ReplaceSheet` and `FileRefusedSheet` use `AskSheet`, and `BringCopyScreen` draws both.
- The table row of the export sheet leaves it open and its copy row closes it itself; the answers of `ReplaceSheet` leave it open to say how they ended. `DialogChange` opens or closes one, and opens none while an operation runs.
- Cuenta leaves by itself, once, when the session ends (`hasLeft`).
- A failed deletion is told through `toIdentityMessage`, never `toUserMessage` alone, which names the copies.
