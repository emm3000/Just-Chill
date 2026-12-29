# :core:testing — CLAUDE.md

Test-fixture module, a Kotlin JVM library (`justchill.jvm.library`, ADR 025 Decision 5). `com.emm.justchill.core.testing`. Depends on `:core:domain` only.

- `FakeTodayFlow` — a controllable `TodayFlow`; use in place of `ClockTodayFlow`, whose self-rescheduling `delay` hangs `runTest`.
- `RecoveringRead` — a read that fails until `isReadable` is set and counts its `attempts`; use it for a page that reads again after a failure.
- `FakeBackupAvailability` — a fixed `BackupAvailability`; pass `true` or `false` to pin the snapshot backup door.
- `FakePersonBalanceRepository` — a `PersonBalanceRepository` over a `read` the test can replace.
- `FakePersonLoansRepository` — a `PersonLoansRepository` over a `read` that is given the person's key.
- `FakeMonthLedgerRepository` — a `MonthLedgerRepository` over the `transactions` the test sets, through `monthLedgerOf(month, transactions)`. `isReadable` false fails the read, `isHeld` holds its values back and `reads` counts them.
- `FakePersonPaymentRepository` — keeps the `LoanBalance`s it is given in `balances`, which a test can change under an open pad. A save lowers what is left and is recorded in `savedTogether`; one whose shown Loans differ from the stored ones is refused with `LoansChangedMeanwhile`, and one whose id it already saved with `PaymentAlreadyNoted`. `brokenRead` replaces the read and `refusal` fails the save.
- `FakeTransactionUndoRepository`, `FakeLoanUndoRepository`, `FakeLoanPaymentUndoRepository` — keep what was taken back in `undoneSaves` and the last deletion's `RecordingUndo` of each id in `undoOfDeletes`. They refuse a second undo, and a second deletion of what is still deleted. They fail with `refusal` when it is set.
- `FakeSnapshotStore` — keeps one `ledger` and restores only over the `replacing` it is given, counted in `restoreCount`. `readFailure` and `restoreFailure` fail it, `writing` holds a restore after it wrote, and `onRead` runs on each read.
- `FakeCloudSnapshots` — the copies of an account, all with one `content`. `listing` and `download` hold each step, `listFailure` and `verifyFailure` fail it, `verified` lists what was asked for and `listings` counts the lists. `cloudSnapshotTakenAt(takenAt, userId)` builds one copy.
- `FakeCopyDecisionStore` — a `CopyDecisionStore` in memory, per account. `FakeCopyOwnershipStore` is the same for a `CopyOwnershipStore`.
- `FakeMonthlyLimits` — a `MonthlyLimitRepository` over `changes`. `isReadable` false fails the read, `refusal` and `heldWrite` fail and hold a write, and `writes` counts them.
- `LedgerFixtures.kt` — `EMPTY_LEDGER`, and `touchedLedgerCheck()` and `untouchedLedgerCheck()`, a `CheckUntouchedLedgerUseCase` that always gives that answer.
- `FakeLiveLedger` — a `LiveLedger` whose `ledger` the test sets. `FakeSnapshotReader` gives one `DatedSnapshot`, or its `failure` when set.
- `NoOpDiagnosticsLogger` — a `DiagnosticsLogger` that drops every warning, for a graph that must resolve one and never asserts on logs.
- `PadWarnings` — a `DiagnosticsLogger` that keeps the cause of every warning in `causes`, for a pad that reports a read it can do without.
- `ReadFixtures.kt` — `unfinishedRead()`, `failedRead()` and `readThatFailsAfter(first)`: the flow of a read that never ends, one that fails, and one that fails after its first value.
- `HandRunDispatcher` — runs what is queued only on `runQueued()`; use it to cancel a collector between being handed a value and resuming.
- `MainDispatcherRule` — a JUnit4 `TestWatcher` that swaps the main dispatcher for tests touching `viewModelScope`. JUnit4 is an `api` dependency for it.

A module gets it through `testImplementation`, never `implementation`; `justchill.android.feature` adds it to every feature. Production code never depends on `:core:testing`; the gate's boundary check allows the edge only from a test configuration, which keeps JUnit4 off every production classpath. It has no tests of its own: `test` is on the gate and runs none.
