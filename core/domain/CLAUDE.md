# :core:domain — CLAUDE.md

Kotlin JVM library (`justchill.jvm.library`, ADR 025 Decision 5) and the bottom of the graph: no module dependencies at all, on `kotlinx-coroutines-core` and `kotlinx-datetime` alone. `checkModuleBoundaries` fails any plugin but `justchill.jvm.library` and any project dependency here, and on that plugin an `android.*` import does not compile. A `java.*` import does compile and stays out by review, as SQLDelight does: `rg -n '^import (java|javax)\.' core/domain/src/main` prints nothing.

Root package `com.emm.justchill.core.domain.<entity>`: one directory per entity plus `shared/` and `time/`. Read the directory instead of a list. Naming and the use-case admission rule: `.claude/rules/naming.md`, `.claude/rules/architecture.md`. The vocabulary: `CONTEXT.md` at the repo root.

`time/` holds `TodayFlow` and `ClockTodayFlow`, the one way a ViewModel derives the date; its `delay` loop schedules against `SystemClock.uptimeMillis()`, so `distinctUntilChanged` swallows a late post-doze wake.

## Error model

Sealed `DomainException` in `shared/error/` is the canonical failure type for every repository and use case. Read the sealed class for the current subtypes; a list here goes stale silently and already did.

## Deletion integrity

Deletes are soft, and foreign keys fire only on a physical `DELETE`, so each entity answers integrity here or in its data source:

- `DeleteAccountUseCase` refuses the last live Account, then one with live transactions. `AccountLocalDataSource.softDelete` refuses the last one again inside its transaction.
- Deleting a category has no use case and no rule, on purpose: `CategoryRepository.delete` marks it, and its movements keep their link.
- Deleting a loan has no use case; the cascade soft-delete of its payments is `LoanLocalDataSource.softDelete`'s transaction, and `LoanRepository.delete` owes it.
- `TransactionUndoRepository`, `LoanUndoRepository` and `LoanPaymentUndoRepository` delete with a way back (`deleteWithUndo`) and take back a save (`undoSave`), for ADR 028 Decision 4. A deletion is undone only while nothing in the ledger has changed since. A save is taken back only while its row is as saved, a Transaction's Account and Category are live and a Loan has no live payment. Otherwise they throw `DomainException.UndoRefused` and write nothing.

Account names are trimmed, and one already taken is refused, ignoring capitals. An Account keeps its own name on an edit, so names repeated before this rule stay.

Category names are trimmed, and one already taken in the same type is refused, ignoring capitals and accents but telling `ñ` from `n`. "Sin categoría" is refused, because it names the movements without one. A Category keeps its own name on an edit.

## A payment for a Person

`PersonPayment` shares one amount among a Person's Loans in one direction, from the oldest (ADR 030 Decision 5). `parts` is the one place that says which Loan the money goes to, and `refusal` why its amount cannot be saved. `RegisterPersonPaymentUseCase` writes one Payment per part and returns them as `LoanPaymentUndoRepository.undoSave` takes them. The caller chooses the id of the first one, so a repeated save is refused (`PaymentAlreadyNoted`).

## Backup

The app is local-first; a backup is a snapshot, **one device at a time** (ADR 006, ADR 009). The ports live in `shared/backup/`. Every restore goes through `SnapshotStore.restore`, which gives null and writes nothing when the ledger is not the one that was previewed (`RestoreOutcome.PhoneChanged`). `LedgerCopier` makes the copy in Drive and `DriveCopyMemory` is what the phone remembers of it (ADR 034). A copy is pending while copies are on, the latest local change is not older than the reading of the last copy, and the ledger is not untouched. A last copy read later than now was made with the clock ahead: it does not count, or it would hide every change until that hour. `lastReadingThatCounts` is that rule, for the copier and for the notice of Inicio. `FindStoppedCopiesUseCase` says when copies have stopped (ADR 034 Decision 8): a day of waiting counts from the oldest change that no copy holds, never from the last copy, which would accuse who has just written after ten days, nor from the latest change, which would never tell who writes every day. While a copy is going up it answers nothing. `DriveCopyName` is the only place that writes or reads the name of a copy. `SnapshotRetention` keeps every copy of the last 24 hours, counted from now and not by calendar day, so a good copy is safe for a day, even if a mistake is sent after it. Later the mistake can be the newest of its day, and the good copy goes. Deleting every copy is `LedgerCopier`'s, because it cannot run beside an upload. It turns copies off before anything else, so one that stops half way is not followed by a new copy, and it forgets the last copy only once it has the list. Turning copies on forgets the last failure, because it always follows a permission. After a restore, `RestoreSnapshotUseCase` forgets the last copy, or one made with the clock ahead would hide the new ledger later, and turns copies on when the ledger came from Drive. Both run even if the caller is cancelled.

## Testing

`./gradlew :core:domain:test`: the MockK and JUnit4 suite in `src/test`, which the gate runs. Use cases are the primary test surface; a behavior test for every rule, fixture locals named by role.

- Collect `ClockTodayFlow` on `backgroundScope`: its delay always reschedules, so a foreground collector makes `advanceUntilIdle` spin forever.
