package com.emm.drivetry

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

private val WITH_NETWORK: Constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

class BackgroundCopy(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {

    override suspend fun doWork(): Result {
        val lab: Lab = (applicationContext as DriveTryApp).lab
        val order: String = if (tags.contains(AFTER_LEAVING)) "encargo al salir" else "encargo de cada 15 min"
        return if (lab.copyInBackground(order)) Result.success() else Result.retry()
    }
}

private const val AFTER_LEAVING: String = "after-leaving"

fun copyEveryQuarterHour(context: Context) {
    val order = PeriodicWorkRequestBuilder<BackgroundCopy>(15, TimeUnit.MINUTES).setConstraints(WITH_NETWORK).build()
    WorkManager.getInstance(context).enqueueUniquePeriodicWork("every-quarter-hour", ExistingPeriodicWorkPolicy.KEEP, order)
}

fun copyOneMinuteAfterLeaving(context: Context) {
    val order = OneTimeWorkRequestBuilder<BackgroundCopy>()
        .setConstraints(WITH_NETWORK)
        .setInitialDelay(1, TimeUnit.MINUTES)
        .addTag(AFTER_LEAVING)
        .build()
    WorkManager.getInstance(context).enqueueUniqueWork(AFTER_LEAVING, ExistingWorkPolicy.REPLACE, order)
}
