# :core:backup — CLAUDE.md

Android library (`justchill.android.library`, ADR 025 Decision 7) holding the snapshot file: the export DTOs and their frozen older generations, the payload decoder, the readers and the export. It depends on `:core:domain` and nothing else (`checkModuleBoundaries`), never on `:core:database`, plus `:core:testing` as `testImplementation`. Rows reach it through `SnapshotStore`, the port `:core:domain` declares, `:core:database` implements and `:androidApp`'s `core/di/DataModule.kt` binds.

Root package `com.emm.justchill.core.backup`, `minSdk = 28`. Every production source sits in `src/main` and every test in `src/test`.

`shared/` holds this module's own copies of the date-text and enum-parsing helpers `:core:database` also carries. The duplication is the point: the file format is frozen for every snapshot already on a disk, and the database's storage format has to stay free to move.

## Backup

- The export format version is not the DB schema version. Version gates are frozen literals (`BACKUP_RECURRING_SINCE_VERSION`, `BACKUP_SCHEMA_VERSION_V2`, `BACKUP_LOANS_SINCE_VERSION`, `BACKUP_MONTHLY_LIMITS_SINCE_VERSION`, `BACKUP_BORROWED_LOANS_SINCE_VERSION`), never the live `BACKUP_SCHEMA_VERSION`, which moves in the commit that changes the shape. Each format version gets a frozen type, a hand-written fixture and a `BackupV*CompatibilityTest` first, its file in `:androidApp`'s `FrozenFiles.kt`, and its row in `WhatEachVersionReplacesTest`, `RestorePreviewOfAFileTest` and `DeclaredVersionOfAFileTest`, which run every rule once per version; gate on `declaredVersion`, never on an empty array. `BackupPayloadDecoder` refuses an unknown version, a newer one as `BackupVersionUnsupported` and one below 1 as `BackupFileInvalid`, so a new one is unreadable on older builds.
- A `LocalSnapshot` carries a null list for a table the file's version predates, and `SqlDelightSnapshotStore` leaves that table untouched. An empty list is the opposite instruction and does empty the table; the two must never be confused. Loans and payments have no null list: `loanDirections` holds the directions the file's version could carry, none before 4, `Lent` in 4 and 5, both from 6.
- `SnapshotReader` fails on a file it cannot read, and `DefaultSnapshotFileReader` turns that into the reason a picked file is refused (`SnapshotFile`).
- A row that cannot be read is dropped and counted: `CountedRows.kt` compares the rows of the file with the ones of the `LocalSnapshot`, and the difference is `DatedSnapshot.unreadRows`. Recurring movements are not counted (ADR 023), nor is a payment whose debt could not be read, which the store leaves out. A new section goes in both lists of that file.
- A debt whose direction the app cannot read is never dropped: the whole file is refused, because `LoanDirectionDto` is an enum with no default.
- The message of an exception that decodes JSON quotes the file, with its amounts and names, so it never reaches the log. `parseSnapshotJson` keeps it as the cause, so never log what it throws.
- A table reaches a snapshot only when wired end to end: an `ExportPayloadDto` field, a `*_SINCE_VERSION` gate, a DTO mapper both ways, the `LocalSnapshot` field, both lists of `CountedRows.kt`, and the read and replace in `:core:database`'s `SqlDelightSnapshotStore`. An unwired table dies with the device and goes stale on restore.

## Testing

`./gradlew :core:backup:testDebugUnitTest`, which the gate runs: JUnit4 + MockK over the DTO mappers, the decoder and the two readers. The tests that carry a snapshot all the way into real SQLite live in `:androidApp` (`androidApp/src/test/.../core/backup/`), the only module that sees this one and `:core:database` at once.
