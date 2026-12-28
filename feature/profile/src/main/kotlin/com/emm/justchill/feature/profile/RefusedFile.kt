package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.shared.backup.SnapshotFile

enum class RefusedFile { Damaged, Empty, NotACopy, FromANewerApp, TooLarge, Unreadable }

internal fun SnapshotFile.refusal(): RefusedFile? = when (this) {
    is SnapshotFile.Copy -> null
    SnapshotFile.Damaged -> RefusedFile.Damaged
    SnapshotFile.Empty -> RefusedFile.Empty
    SnapshotFile.NotACopy -> RefusedFile.NotACopy
    SnapshotFile.FromANewerApp -> RefusedFile.FromANewerApp
    SnapshotFile.TooLarge -> RefusedFile.TooLarge
}
