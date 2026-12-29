package com.emm.justchill.core.backup

internal sealed interface SnapshotOutcome {
    data object Recorded : SnapshotOutcome
    data object NotDue : SnapshotOutcome
    data object OwnerChanged : SnapshotOutcome
    data object DestinationUndisclosed : SnapshotOutcome
    data object LedgerUntouched : SnapshotOutcome
    data object CopiesUndecided : SnapshotOutcome
}
