package com.emm.justchill.core.backup

import kotlin.time.Instant

internal class StoredSnapshot(val fileName: String, val takenAt: Instant, val hasManifest: Boolean)

internal fun storedSnapshotsNewestFirst(names: List<String>): List<StoredSnapshot> {
    val flat: List<String> = names.filterNot { it.contains('/') }
    val present: Set<String> = flat.toSet()
    return flat
        .mapNotNull { name -> parseBackupSnapshotTakenAt(name)?.let { name to it } }
        .sortedByDescending { (_, takenAt) -> takenAt }
        .map { (name, takenAt) -> StoredSnapshot(name, takenAt, hasManifest = manifestNameFor(name) in present) }
}
