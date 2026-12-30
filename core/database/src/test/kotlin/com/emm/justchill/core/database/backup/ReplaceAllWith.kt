package com.emm.justchill.core.database.backup

import com.emm.justchill.core.domain.shared.backup.ImportStats
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.shared.backup.SnapshotStore

internal suspend fun SnapshotStore.replaceAllWith(snapshot: LocalSnapshot): ImportStats =
    checkNotNull(restore(snapshot, replacing = export()))
