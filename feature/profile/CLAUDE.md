# :feature:profile — CLAUDE.md

Ajustes, the page that Inicio's gear opens, and the pages behind it. The root holds Ajustes, laid out in `ProfileScreen.kt` with one sibling file per section, and the page that brings a copy (`BringCopy*`). `replace/` is the question before a copy replaces the ledger, `drive/` the page of the copy in Google Drive, `privacy/` Privacidad and `phrase/` the words they share. The texts derived from state are plain functions, outside composables; the static labels are written in the section files. `checkComposeFreeViewModels` keeps Compose out of `*ViewModel.kt` and `*UiState.kt`, and out of no other file.

The packages import one way: the root imports the rest and none imports the root; `replace/` imports `phrase/`, and `drive/` imports `replace/` for the words of a date. The page that brings a copy takes its list from `drive/`.

`justchill.android.feature`, plus `kotlinx-coroutines-core`, `kotlinx-datetime`, `androidx-lifecycle-runtime-compose` (`collectAsStateWithLifecycle`) and `androidx-material-icons-extended` (the row glyphs). `compose_stability.conf` declares `com.emm.justchill.**` stable: without it the compiler cannot prove `ProfileUiState` stable, because it holds sealed interfaces. Depends on `:core:ui`, `:core:presentation` and `:core:domain`, and on `:core:testing` in the tests; `checkModuleBoundaries` fails the gate on any other edge. The atoms and the tokens are `:core:ui`'s, `toUserMessage` is `:core:presentation`'s: consume them, never copy them here.

`./gradlew :feature:profile:testDebugUnitTest`. Every `*ScreenTest`, `*FitTest` and `*SheetTest` composes on Robolectric, by `:feature:loan`'s `## Composition tests` recipe. `MainDispatcherRule` and `FakeTodayFlow` come from `:core:testing`.

## Koin and the graph

`profileModule` is declared here and binds the three ViewModels, `ProfileRowsReader`, `PhoneFileExport` and `DriveCopyCatalog`. `:androidApp`'s `wiring/ProfileWiring.kt` includes it and binds one use case of its own, `ExportTransactionsCsvUseCase`, and `ThemeSetting`, this feature's port of the theme choice, to `:androidApp`'s `ThemePreference`; `ThemeSheet` picks it. Every other port this feature injects is app-level backup, account or category vocabulary already bound in `backupModule` and `dataModule`. Every ViewModel here is listed in `AppGraphKoinTest`'s `EXPECTED_VIEW_MODELS`. `GoogleDriveAccess` is this feature's port of Google's permission; `androidPlatformModule` binds it to `DrivePermissionAccess`.

## Routes and cross-feature navigation

Every route here is a plain `AppRoute`, listed in `profileRoutes`, which `RouteSerializationTest` concatenates. The limit, the categories, the accounts all leave this feature, so each arrives as an `(AppNavigator) -> Unit` callback supplied by `AppEntryGraph.kt`, never as a route value. `rememberPlatformHostActions` stays in `:androidApp`'s `shell/`: the SAF launchers must be registered at the nav host root, or a picker result arriving after its entry left composition is dropped.

## Backup

- `ExportHistory` (`:core:domain`) is the export watermark seam; its Settings-backed `LocalExportHistory` is `:androidApp`'s `core/backup/`. A saved export records itself only when the whole file was written. A provider that fails after the file was closed, such as an upload to the cloud, reports nothing, so that file still reads "Listo".
- A copy replaces everything, so `ReplaceSheet` asks first, with both sides in figures; only an Untouched ledger takes the copy with no question, and only when every row that is counted could be read (`unreadRowsOfCopy`). The file arrives through `bindings.results.pickedFile`, which only `BringCopyEntry` takes, and which is cleared as soon as it is taken, and `CopyReplacement` keeps the copy in hand until the question is answered or closed.
- The question is about the ledger it shows. `RestoreSnapshotUseCase` compares the whole ledger with it and writes nothing when they differ, and the question comes back with the new figures (`ReplaceFailure.PhoneChanged`). It is checked when it is answered and after saving the phone first, never on coming back to the page.
- `BringCopyViewModel.launchInTurn` makes a file, a save and a confirm wait for each other. Ajustes holds its row "Traer una copia" while it saves a file (`ProfileUiState.isSavingFile`), because a phone replaced before its file is whole could be lost.
- A copy from Drive and a picked file both become a `SnapshotFile` and share `BringCopyViewModel.bring`. `CopySource` travels with the copy only for the way out of a refusal, the last message and turning copies on.
- `DriveCopyCatalog` leaves out a file whose name `DriveCopyName` cannot read: it has no day or hour to show.
- `DriveCopiesSection` draws what `DriveSearch` found. A copy with another code says "De otro teléfono, o de antes de reinstalar", because an app installed again has a new code.
- After Google's screen closes the page asks again, in a new process too, and a refusal keeps what was there.

## The copy in Google Drive

- `DriveCopyPage` says "Al día" only from `LedgerCopier.isCopyPending`. The row of Ajustes exists only where `BackupAvailability` is on.
- After Google's screen closes the page asks again and believes that answer, not the result code.
- A copy and a deletion run in the app scope, so leaving the page does not cut them.
- Counting before "Borrar mis copias" and finding none forgets the last copy, so the page stops saying "Al día" and the next leaving sends one.
- The row "Traer una copia" of Ajustes names Google Drive only where `BackupAvailability` is on, known by `ProfileUiState.driveCopyLine`.

## Effects while the page is covered

`ProfileEntry` reports its visibility with `ScreenVisibilityChanged`, and `ProfileEffectOutbox` decides what an operation that finishes meanwhile leaves for the next visit. `ScreenVisibilityChanged` also reads the last export again, because the page that brings a copy saves files too. The question per effect is whether something that happens later can make it false before it is read.

An operation's result takes one of two paths. What its block reports goes through `ProfileEffectOutbox`. What `launchExport`'s block throws, the CSV export's apart, goes through `launchSafe`'s `onError` straight to the effect channel, past the outbox: `ShowError` waits there and is read once on return. The page that brings a copy has no outbox, and its `ImportFailed` waits in its own channel.

A CSV that fails under the open export sheet is `ProfileUiState.csvFailure`, drawn under its row, because the page's snackbar is behind the sheet. The sheet confirms it with `CsvFailureShown` once it is staying open. A failure not yet shown when no sheet is open goes to the page through the outbox, so it is told in one place and lost only with the process (`updateStateThenTellCsvFailureWithNoSheet`).

- Dropped: a finished success and a refused tap. `ShowReadError` too: coming back reads the categories again. A failed read of the accounts sends no effect: its row says it.
- Kept: the failures only this screen can retry. A landed copy is no message of Ajustes: it is `BringCopyEffect.CopyLanded`, which waits in the channel of its page. `ExportIncomplete` is one of those failures: the picked file existed and was no copy. The ViewModel tells how an export ended from the host's `FileSaveResult`; the host itself tells only the `ExportFailed` of an export whose request was lost with the process (`:androidApp`'s `PlatformHostActions.kt`).
- The same list decides for a message the host holds while a pad or an edit page covers Ajustes: `ProfileEffectHandling.kt` hands `showMessage` the effect's `isWorthReadingLater`.
- A file that was ready becomes the "No pude exportar…" notice: its picker or share sheet never opened, so nothing was saved.

## Screens

- In Ajustes and `BringCopyEntry`, a tap that opens a sheet or the file picker ("Tema", "Guardar en un archivo") is `dropUnlessResumed`; what a sheet sends does not (`SheetTappedWhileAjustesLeavesTest` and `SheetWhileThePhoneIsPausedTest` in `:androidApp`).
- `ReplaceSheet` and `FileRefusedSheet` use `AskSheet`, and `BringCopyScreen` draws both.
- The table row of the export sheet leaves it open and its copy row closes it itself; the answers of `ReplaceSheet` leave it open to say how they ended. `DialogChange` opens or closes one, and opens none while an operation runs.
