# :core:backup — CLAUDE.md

Android library (`justchill.android.library`, ADR 025 Decision 7) holding the snapshot file: the export DTOs and their frozen older generations, the payload decoder, the readers and the export, and the copies in Google Drive (`drive/`). Of the app's modules it depends on `:core:domain` alone (`checkModuleBoundaries`), never on `:core:database`, plus `:core:testing` as `testImplementation`. Rows reach it through `SnapshotStore`, the port `:core:domain` declares, `:core:database` implements and `:androidApp`'s `core/di/DataModule.kt` binds.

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

## Drive

`drive/` keeps the copies in the hidden folder that Drive gives the app (ADR 034). `DefaultDriveCopies` holds the four things a copy needs, `DriveRequests` sends each one with a token and turns a refusal into a `DomainException`, and `DrivePermission` asks Google for the token.

- A 401 clears the token and asks for another once. A second 401, or a permission that needs a screen, is `DriveAccessLost`.
- The message of a failure can reach the log, so it never carries the token or the content of a copy. A refusal says only Google's status, never its answer. A list that cannot be read keeps the message of the JSON exception, which can quote the ids and names of the copies. `DriveAccess.Granted` is not a data class, so that nothing prints its token.
- `setFixedLengthStreamingMode` keeps Android from sending an upload again by itself, which would leave two copies with one name. No host test can see it.
- `DriveLedgerCopier` writes down a copy after it went up and before the clean-up, so a process that dies in between makes it again. It remembers the hour before the reading, never the one of arriving. It is a `single`, because its lock keeps two copies from going up together. `DriveCleanUp` deletes only what carries the code of the phone; when it fails, the copy still counts as made. `isCopying` turns false only after the result is written down, so whoever hears it can read `DriveCopyMemory`.
- `DefaultDriveCopyReader` hands the text of a copy to `SnapshotFileReader`, the reader of a picked file. One that cannot be decompressed is `SnapshotFile.Damaged`.
- The tests run against `LocalDrive`, a server on 127.0.0.1. `isReturnDefaultValues` is on because Google's `Scope` calls `TextUtils`.

## Testing

`./gradlew :core:backup:testDebugUnitTest`, which the gate runs: JUnit4 + MockK over the DTO mappers, the decoder and the two readers. The tests that carry a snapshot all the way into real SQLite live in `:androidApp` (`androidApp/src/test/.../core/backup/`), the only module that sees this one and `:core:database` at once.
