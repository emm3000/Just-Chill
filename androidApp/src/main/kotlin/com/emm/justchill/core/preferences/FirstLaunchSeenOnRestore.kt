package com.emm.justchill.core.preferences

import com.emm.justchill.core.domain.shared.backup.ImportStats
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.shared.backup.SnapshotStore
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

internal class FirstLaunchSeenOnRestore(private val store: SnapshotStore, private val preferences: AppPreferences) :
    SnapshotStore by store {

    override suspend fun restore(snapshot: LocalSnapshot, replacing: LocalSnapshot): ImportStats? =
        withContext(NonCancellable) {
            val restored: ImportStats? = store.restore(snapshot, replacing)
            if (restored != null) preferences.firstLaunchSeen = true
            restored
        }
}
