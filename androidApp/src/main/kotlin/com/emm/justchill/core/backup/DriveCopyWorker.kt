package com.emm.justchill.core.backup

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.emm.justchill.core.domain.shared.backup.LedgerCopier
import com.emm.justchill.core.domain.shared.error.DomainException
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class DriveCopyWorker(context: Context, parameters: WorkerParameters) :
    CoroutineWorker(context, parameters),
    KoinComponent {

    private val copier: LedgerCopier by inject()

    override suspend fun doWork(): Result = try {
        copier.copyIfPending()
        Result.success()
    } catch (_: DomainException.DriveAccessLost) {
        Result.failure()
    } catch (_: DomainException.DriveFull) {
        Result.failure()
    } catch (_: DomainException) {
        Result.retry()
    }
}
