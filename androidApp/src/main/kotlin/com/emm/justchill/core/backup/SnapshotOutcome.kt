package com.emm.justchill.core.backup

import kotlin.time.Instant

internal sealed interface SnapshotOutcome {
    data class Recorded(val takenAt: Instant) : SnapshotOutcome
    data object NotDue : SnapshotOutcome
    data object OwnerChanged : SnapshotOutcome
    data object DestinationUndisclosed : SnapshotOutcome
    data object LedgerUntouched : SnapshotOutcome
    data object CopiesUndecided : SnapshotOutcome
}
