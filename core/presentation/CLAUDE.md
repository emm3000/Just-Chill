# :core:presentation — CLAUDE.md

The Compose-free half of the shared UI vocabulary (ADR 024 Decision 2): the MVI base in `mvi/`, the error copy in `error/` (`DomainException.toUserMessage()`, `ValidationCode.toUserMessage()`), the Spanish money and date formatters in `format/`, and the presentation models the ViewModels build — `SelectableCategory` with `toSelectable`, the icon catalog (`CategoryIcon` ids, Spanish names and keywords, `AppIconCatalog.search`) and `selectableColorIds` with `colorLabel` in `category/`, `TransactionUi` with its `toUi` in `transaction/`, `personInitial` in `loan/`, what an amount pad is typing (`TypedAmount`, `KeypadKey`, `Money.toTypedAmount()`) and the wait before a tap notes another one (`onceAlreadyNotedIsRead`: each pad says when its words are on screen, this counts the 1.5 s) in `amount/`, how the write of an edit page is going (`EditorWriting`, with the failures of each feature) in `editor/`, the Months a sheet offers (`pickableMonths`) in `month/`, the Accounts offered with one tap (`accountSuggestions`, `suggestionsMissingFrom`) in `account/`, the rule of what a note can be (`canChangeNote`, `noteAfterClosing`) in `note/`, how saving a file ended (`FileSaveResult`) in `file/`, and the theme choice (`ThemeChoice`) in `theme/`. Rendering them is `:core:ui`'s job: `CategoryResolve.kt`, `AccountSuggestionChips`.

`justchill.android.library` (ADR 025 Decision 4), with no Compose plugin, and no dependency brings `androidx.compose`, so a Compose import does not compile and Compose-freedom is the module boundary. Namespace `com.emm.justchill.core.presentation`, `minSdk = 28`. It depends on `:core:domain` and nothing else (`checkModuleBoundaries`), plus `:core:testing` as `testImplementation`; `androidx.lifecycle:lifecycle-viewmodel` (catalog `androidx-lifecycle-viewmodel`), `kotlinx-coroutines-core` and `kotlinx-datetime` are `api`, because `MviViewModel` publishes `ViewModel` and `StateFlow` and the formatters publish `kotlinx.datetime`. `:core:ui`, `:androidApp` and every feature (through `justchill.android.feature`) depend on it.

## MVI base

- `MviViewModel<S, I, E>` owns the state flow, the buffered effect channel and the two error funnels. The contract each feature owes: `.claude/rules/architecture.md` `## MVI contract`.
- An effect handed to a collector that is cancelled before it resumes, as when the activity is recreated in that moment, goes back to the channel for the next collector (`onUndeliveredElement`). Without it the effect is lost.
- `launchSafe` catches once per job; `launchSafeIn` retries a failed collector three times with a doubling delay, counted since the last value it delivered, because a dead collector stays dead unless the ViewModel starts a new one. The retry is for SQLite lock contention, gone before a user could act on a snackbar; a persistent failure still reaches `onError`, which may return null to send no effect. `RestartableRead` holds a collected read, stops it, and starts it again only if it stopped.
- `DefectReports` is where the funnel reports a `DomainException` whose `isDefect` is true, once, after the last retry and after `onError`. `bootstrapAppGraph` fills it; a test that fills it calls `sendTo(null)` when it ends.
- Rethrow `CancellationException` before any broad catch, or every cancelled job turns into an error effect.

## Formatters

- `NumberFormatEs` and `SpanishDateFormat` are hand-rolled to match, byte for byte, what the JVM `es` / `es-PE` formatters produce. `SpanishFormatGoldenTest` pins every string; a drift there is a UX change, not a test fix.
- Grouping is `,` and the decimal mark is `.` — es-PE, the reverse of conventional Spanish.
- `integerRounded` rounds HALF_EVEN, `compactSoles` rounds HALF_UP. They are not interchangeable.
- `SpanishDateFormat` holds the only Spanish month table in the app; `MonthLabelsTest` fails the build when a second one appears.
- `NumberFormatEs.cents()` takes an absolute value, so anything that can be negative branches on the sign first (`CurrencyFormat`).
- The money entry point is `Money.format()` in `MoneyFormatter.kt`.

## Testing

`./gradlew :core:presentation:testDebugUnitTest`, which the gate runs. Pure `kotlin.test` suites plus `MviViewModelTest`, which takes `:core:testing`'s `MainDispatcherRule`.
