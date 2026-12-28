package com.emm.justchill.core.preferences

import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.shared.backup.RestoredLedger
import com.emm.justchill.core.domain.shared.backup.SnapshotStore
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

internal class FirstLaunchSeenOnRestore(private val store: SnapshotStore, private val preferences: AppPreferences) :
    SnapshotStore by store {

    override suspend fun restore(snapshot: LocalSnapshot, replacing: LocalSnapshot): RestoredLedger? =
        withContext(NonCancellable) {
            val restored: RestoredLedger? = store.restore(snapshot, replacing)
            if (restored != null) preferences.firstLaunchSeen = true
            restored
        }
}
