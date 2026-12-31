package com.emm.justchill.core.backup

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.Operation
import androidx.work.WorkManager
import com.emm.justchill.core.domain.shared.backup.LedgerCopier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private const val ORDERS: String = "copy-to-drive"

class DriveCopyOnLeaving(
    private val copier: LedgerCopier,
    private val workManager: WorkManager,
    private val scope: CoroutineScope,
) : DefaultLifecycleObserver {

    override fun onStop(owner: LifecycleOwner) {
        scope.launch { if (copier.isCopyPending()) orderCopy() }
    }

    private fun orderCopy() {
        val order: OneTimeWorkRequest = OneTimeWorkRequestBuilder<DriveCopyWorker>()
            .setConstraints(Constraints(requiredNetworkType = NetworkType.CONNECTED))
            .build()
        val _: Operation = workManager.enqueueUniqueWork(ORDERS, ExistingWorkPolicy.APPEND_OR_REPLACE, order)
    }
}
