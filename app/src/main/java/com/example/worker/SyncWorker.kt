package com.example.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.CampusFlowApp
import com.example.widget.WidgetUpdater
import java.util.concurrent.TimeUnit

class SyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? CampusFlowApp ?: return Result.failure()
        val moodleRes = app.container.syncEngine.syncAllConfigured()
        WidgetUpdater.refreshAll(applicationContext)
        return if (moodleRes?.isFailure == true) Result.retry() else Result.success()
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "campusflow_periodic_sync"

        fun schedule(context: Context, enabled: Boolean, intervalHours: Int, wifiOnly: Boolean = false) {
            runCatching {
                val manager = WorkManager.getInstance(context.applicationContext)
                if (!enabled) {
                    manager.cancelUniqueWork(UNIQUE_WORK_NAME)
                    return
                }
                val safeHours = intervalHours.coerceAtLeast(1).toLong()
                val networkType = if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED
                val constraints = Constraints.Builder()
                    .setRequiredNetworkType(networkType)
                    .build()
                val request = PeriodicWorkRequestBuilder<SyncWorker>(safeHours, TimeUnit.HOURS)
                    .setConstraints(constraints)
                    .build()
                manager.enqueueUniquePeriodicWork(
                    UNIQUE_WORK_NAME,
                    ExistingPeriodicWorkPolicy.UPDATE,
                    request
                )
            }
        }
    }
}
