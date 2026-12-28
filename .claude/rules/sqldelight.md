---
paths:
  - "core/database/src/main/sqldelight/**"
  - "core/database/src/androidTest/**/Migration*Test.kt"
---

# SQLDelight schema rules

`JustChillDatabase` on device is the source of truth. Every schema change is a migration unit with its own falsifier. Why `3.sqm` and `4.sqm` are destructive: `core/database/CLAUDE.md`. The category/type composite key: ADR 008 and the header of `transactions.sq`.

## The snapshot is part of the diff

- A change to any `.sq` that alters a `CREATE` statement ships three artifacts in the same commit: the `.sq` edit, `com/emm/justchill/core/database/N.sqm` where `N` is the version before the bump, and `databases/(N+1).db`.
- Generate the snapshot with `./gradlew :core:database:generateDebugJustChillDatabaseSchema`. It writes the current version to `databases/`.
- `./gradlew :core:database:verifySqlDelightMigration` replays every `.sqm` over the snapshots and runs on `qualityGate`. It cannot notice a snapshot that was never written; `checkSqlDelightSnapshots`, also on `qualityGate`, fails when the pinned floor `.db` is gone, when an `N.sqm` at or above the floor has no `(N+1).db`, when a `.db` has no migration behind it, when a module with schema sources pins no floor, or when a module that pins a floor has neither a `.sqm` nor a `.db`.
- The floor is pinned in `core/database/build.gradle.kts` (`sqlDelightSnapshots { floor.set(3) }`), never derived from the files present, so deleting a committed `.db` fails the check instead of moving the baseline up. Retiring the oldest migrations means raising two digits, a visible edit in the diff: that `floor.set(3)` and `OLDEST_SNAPSHOT_VERSION` in `ShippedCallbackUpgradeTest`, the first version its range opens.
- Never delete or regenerate a committed `.db`, and never reset the schema. Each one is the exact schema a shipped build wrote to disk, and the author's device holds the oldest real data: a missing migration only fires there.
- Files move freely but never rename: a `.sqm` digit is the version it migrates from (mirrored by its test's `oldVersion`), a `.sq` name is its generated `<Name>Queries` class.

## Writing the migration

- Additive only: `ALTER TABLE ... ADD COLUMN` appended last, nullable or with a default. A column that stores an enum defaults to the constant's name as it is written, `'Lent'` and not `'lent'`: a row whose value matches no name is dropped when it is read. Renames, drops and new constraints go through a new table plus a copy, with the data repaired before the copy when foreign keys could reject rows (`4.sqm` is the pattern).
- **The new column goes at the END of `CREATE TABLE` too.** `ADD COLUMN` appends, so a column placed mid-table leaves a fresh install and a migrated install disagreeing on column order; `verifySqlDelightMigration` reports it as an `ordinalPosition - CHANGED` mismatch.
- A new table carries `createdAt`, `updatedAt` and `deletedAt`, and neither `userId` nor `syncState`, which only the removed sync engine read. Its primary key is the domain's own when it has one, a Month for `monthly_limits`, and a UUID otherwise (ADR 029 Decision 5). The six tables that have the sync columns keep them (ADR 009 Decision 9).
- Deletes are soft (`deletedAt`, plus `syncState = 'Pending'` where the table has it) and every read query filters `deletedAt IS NULL`. Foreign-key clauses fire only on physical `DELETE`; deletion integrity lives above the schema.
- `transactions.occurredAt` is ISO local text with no zone; `createdAt` / `updatedAt` / `deletedAt` are epoch millis. Keep that split.

## The migration test

- Coverage is **one instrumented test per starting version** under `core/database/src/androidTest/`, each migrating to `JustChillDatabase.Schema.version`, never to the next step: a device opens once and runs the whole chain in one `Schema.migrate` call.
- Set-up and in-chain reads use raw SQL against the historical schema (`driver.execute`, `driver.executeQuery` returning `QueryResult`); generated queries match only the current schema and work for assertions once the chain reaches it. `MigrationV1ToV2Test` is the pattern.
- Never use `Schema.create` in a migration test: it builds the latest schema and skips the migration under test.
- `kotlin.assert()` is a no-op on ART; use `kotlin.test.assertTrue`.
- Prove the test is not vacuous before trusting it: set its `oldVersion` to the current schema version so the migration is skipped, watch it fail on the missing column, restore it.
- Foreign keys: `installedDatabaseCallback()`'s `onOpen` turns them on only after the upgrade chain ran (they cannot be switched on inside `SQLiteOpenHelper`'s upgrade transaction), and SQLite never re-checks rows already written, so an FK-violating row written by a migration is silent on device forever. Only the migration tests check the chain's writes against the keys. Each enables foreign keys in its own `onOpen` and then calls `Schema.migrate`, except `MigrationV4ToV5Test`: it seeds an orphan the v4 key already rejects, so it opens with them off, reads `PRAGMA foreign_key_check` after the chain, and flips them on before it for the case where `4.sqm`'s statement order matters. Never drop that `onOpen`: `MigrationV1ToV2Test`, `MigrationV2ToV3Test` and `MigrationV3ToV4Test` stay green without it while proving less.
- Run the migration suite before shipping any schema change: `./gradlew :core:database:connectedDebugAndroidTest` on `justchill-api36`. It does not run on the gate, which only compiles it.

## The restore drill

The suite proves a migration keeps rows already on the device, never that a snapshot written before the bump still restores after it. Before shipping a bump, run it on `justchill-api36` with the dev flavor (`com.emm.justchill.dev`), never on a second AVD and never with a seeded database file:

1. Install the pre-bump build (`./gradlew installDevDebug` from `trunk`), import the latest production snapshot through the app, and record every `ImportStats` count, one per kind of row the file carries.
2. The owner wipes the dev app's data. Agents are denied `adb uninstall` and `adb shell pm clear`, so this step is always the owner's.
3. Install the post-bump build, import the same file, and compare those counts. Any count that moved is a failure.

Restore is the only way back from a migration that loses data, so a bump never restored from is untested.
