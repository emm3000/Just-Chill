# :core:domain — CLAUDE.md

Kotlin JVM library (`justchill.jvm.library`, ADR 025 Decision 5) and the bottom of the graph: no module dependencies at all, on `kotlinx-coroutines-core` and `kotlinx-datetime` alone. `checkModuleBoundaries` fails any plugin but `justchill.jvm.library` and any project dependency here, and on that plugin an `android.*` import does not compile. A `java.*` import does compile and stays out by review, as SQLDelight, Supabase and Ktor do: `rg -n '^import (java|javax)\.' core/domain/src/main` prints nothing.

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

## Backup and session

The app is local-first; backup is a snapshot, **one device at a time** (ADR 006, ADR 009). The ports live in `shared/backup/`, the auth ports in `auth/`. `shared/RemoteWriteMutex.kt` is shared by `DeleteUserAccountUseCase`, `:androidApp`'s `SnapshotCycle`, `RestoreSnapshotUseCase` and `RestoreCloudSnapshotUseCase`, so an account deletion, a backup upload and a restore never race each other. It must stay one instance per process, which `AppGraphKoinTest` pins: an upload that lands after the deletion's sweep leaves a snapshot nobody can delete, and its token still passes RLS. It bounds only the acquisition (30s, then `DomainException.Busy`; a backup that gets it leaves the mark as it was, so a later due cycle uploads), never the work: `delete_account` is irreversible once it returns. `settledUserId` (`auth/SettledUserId.kt`) resolves the session once, for the deletion and for the cloud restore; `DefaultAuthRepository.deleteAccount` must not wait again inside the lock. `hasLocalChangesSince` is the single predicate for "is there anything to back up": the cycle gate and the UI warning must not be able to disagree. It takes the `BackupMark`, and one that does not hold the whole ledger always counts as a Local change. Every restore goes through `SnapshotStore.restore`, which gives null and writes nothing when the ledger is not the one that was previewed (`RestoreOutcome.PhoneChanged`). One that lands tells it, through `LedgerReplacementListener` for a file and `BackupMarkRecorder` for a copy of the cloud.

## Testing

`./gradlew :core:domain:test`: the MockK and JUnit4 suite in `src/test`, which the gate runs. Use cases are the primary test surface; a behavior test for every rule, fixture locals named by role.

- `RemoteWriteMutexTest`'s race cases need real threads: on one thread or virtual time the leak never reproduces.
- Collect `ClockTodayFlow` on `backgroundScope`: its delay always reschedules, so a foreground collector makes `advanceUntilIdle` spin forever.
