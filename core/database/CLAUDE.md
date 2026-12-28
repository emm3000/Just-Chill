# :core:database — CLAUDE.md

Android library (`justchill.android.library`, ADR 025 Decision 7) implementing the `:core:domain` repository interfaces. SQLDelight is the local source of truth and the only framework here: Supabase, Ktor and the snapshot file live in `:core:backup`, which reaches these tables through the `SnapshotStore` port. The row-replication sync engine is gone (ADR 009); read `## Snapshots` before touching `backup/`.

Root package `com.emm.justchill.core.database.<entity>`, `minSdk = 28`. Depends on `:core:domain` only. Repositories funnel I/O through `shared/SafeCall.kt` (`safeDbRead`, `safeDbWrite`, `catchAsDomainException`), never throwing raw SQLDelight errors. An update that changes no live row is a failure: the repository passes the changed-row count to `shared/EnsureRowChanged.kt`, which throws `DomainException.NotFound`. A delete and a restore may touch nothing, and `updateAmount` of a split relies on `ensureUnchanged` in the same transaction.

`SqlDelightSnapshotStore` is the one deliberate exception to the `Default{Entity}Repository` → `{Entity}LocalDataSource` shape: an export and a restore are each a single transaction spanning every table, and per-entity data sources cannot share one, so it drives `JustChillDatabase` and its `*Queries` directly.

`split/SpendSplitLocalDataSource` keeps that shape and is the one data source that writes both `transactions` and `loans`: it splits a Spend (ADR 027) in one transaction and reads the Spend again inside it.

## Persistence

Schema, migrations and snapshots live under `core/database/src/main/sqldelight/`, and `JustChillDatabase` is generated from them into `core/database/build/generated/sqldelight/`; `justchill.sqldelight` configures the database with `verifyMigrations` on. The rules a change must honour, the FK-on test and the restore drill: `.claude/rules/sqldelight.md`.

Two migrations are destructive, and they are why the instrumented suite exists. `3.sqm` rebuilds `transactions` because SQLite cannot change a column's type. `4.sqm` rebuilds `transactions` and `recurring_movements` because SQLite cannot add a table constraint, and it repairs the data first: with foreign keys on, `INSERT INTO transactions_new SELECT` is checked against the new key as it copies, so a repair afterwards would fix rows that never crossed. `MigrationV3ToV4Test` and `MigrationV4ToV5Test` guard them.

What this module exports: `app.cash.sqldelight:coroutines-extensions` is `implementation` (the `LocalDataSource`s use it for `asFlow()`) and does NOT reach consumers. Only the Android driver is `api`-exposed, for the `SqlDriver` `:androidApp` builds.

`DatabaseDriver.kt` holds `DATABASE_NAME`, `provideSqlDriver(context)` and `installedDatabaseCallback()`, the open callback of the installed app; `DefaultCategoriesSeed.kt` holds the category seed that callback writes when it creates the database.

## Snapshots

`backup/` holds this module's half of ADR 009: `SqlDelightSnapshotStore` reads the seven tables into a `LocalSnapshot` and replaces them from one, and `SnapshotRestore.kt` writes a row at a time. The file, its versions and Supabase are `:core:backup`'s; read `core/backup/CLAUDE.md` before either side.

- The sync schema stays so a future engine plugs in without re-migrating: never drop `userId` / `syncState` / `deletedAt`, never change the UUID keys, never return to hard deletes. `claimAll:` / `unclaimAll:` / `countUnclaimed:` and `updateFromRemote:` in the `.sq` files, except `recurring_movements.sq`, frozen by ADR 023, have no production caller and are that engine's re-entry point: a dead-code sweep leaves them.
- Rows are not stamped with a `userId` and no read query filters by one. One SQLite file per device, no wipe on sign-out: the next account inherits the ledger and backs it up. The 23 seeded categories carry the same UUIDs on every install.
- A `LocalSnapshot`'s null list means the file predates that table, and the restore leaves it alone; an empty list empties it. Loans and payments have no null list: `loanDirections` names the directions the restore replaces, and it leaves the others alone (ADR 030 Decision 7). A table joins a snapshot only when both halves are wired: the `:core:backup` field and gate, and here `softDeleteAllLive` (`softDeleteLiveInDirection` for loans and payments) plus `insertOrIgnoreFromBackup` / `restoreFromBackup` inside `replaceWith`'s transaction, with its count in `ImportStats`. `monthly_limits` has neither of those two queries: a restore and a change of the limit write a row the same way, through `limit/MonthlyLimitSaving.kt`.
- `clearCategoryOnTypeChange` runs on every restore, and the recurring templates go after the categories so they read the ones the same restore just wrote. A payment whose loan the snapshot dropped is skipped, not detached: `loan_payments.loanId` is NOT NULL and the insert would abort the whole transaction. A template whose account the restore does not hold live is skipped the same way (`recurring_movements.accountId` is NOT NULL), and so stays tombstoned if the device already had it. `ImportStats.loanPayments` and `ImportStats.recurring` count the rows written, not the rows the file carried.
- Accounts restore with the one currency the ledger has, the same literal every other insert writes. The column is older than the product decision and nothing reads it.

## Testing

- Host tests (JUnit4 + MockK) in `core/database/src/test/kotlin/`: mappers, enum parsing, the snapshot store, plus plain `kotlin.test` suites. `./gradlew :core:database:testDebugUnitTest`. A snapshot test that starts from a JSON file lives in `:androidApp`, the only module that sees `:core:backup` too.
- Instrumented tests in `core/database/src/androidTest/`: the `MigrationV*Test`s, `DeleteUseCasesE2ETest`, `RecurringMovementFkTest`, and the two that open a database through `installedDatabaseCallback()` itself: `ShippedCallbackUpgradeTest`, from each committed `N.db` older than the current version, and `ShippedCallbackFreshInstallTest`. `./gradlew :core:database:connectedDebugAndroidTest` on `justchill-api36`; the only thing that exercises migrations against the real `AndroidSqliteDriver`.
