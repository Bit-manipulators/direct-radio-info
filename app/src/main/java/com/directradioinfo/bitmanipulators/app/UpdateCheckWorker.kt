package com.directradioinfo.bitmanipulators.app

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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class UpdateCheckWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val result = UpdateChecker.checkLatestRelease()
        UpdatePrefs.setLastCheckMs(applicationContext, System.currentTimeMillis())

        when (result) {
            is UpdateCheckResult.UpdateAvailable -> {
                val lastNotified = UpdatePrefs.getLastNotifiedVersion(applicationContext)
                if (lastNotified != result.release.version) {
                    val posted = UpdateNotifier.showUpdateNotification(
                        applicationContext,
                        result.release,
                    )
                    if (posted) {
                        UpdatePrefs.setLastNotifiedVersion(
                            applicationContext,
                            result.release.version,
                        )
                    }
                }
                Result.success()
            }
            is UpdateCheckResult.UpToDate -> Result.success()
            is UpdateCheckResult.Error -> {
                if (runAttemptCount < 2) Result.retry() else Result.success()
            }
        }
    }
}

object UpdateCheckScheduler {

    private const val PERIODIC_WORK_NAME = "direct_radio_info_periodic_update_check"
    private const val IMMEDIATE_WORK_NAME = "direct_radio_info_immediate_update_check"
    private val CHECK_COOLDOWN_MS = TimeUnit.HOURS.toMillis(6)

    private fun connectedConstraints(): Constraints =
        Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

    fun schedulePeriodic(context: Context) {
        val request = PeriodicWorkRequestBuilder<UpdateCheckWorker>(24, TimeUnit.HOURS)
            .setConstraints(connectedConstraints())
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    fun enqueueImmediateIfDue(context: Context) {
        val appContext = context.applicationContext
        val now = System.currentTimeMillis()
        val lastCheck = UpdatePrefs.getLastCheckMs(appContext)
        if (now - lastCheck < CHECK_COOLDOWN_MS) {
            return
        }

        val request = OneTimeWorkRequestBuilder<UpdateCheckWorker>()
            .setConstraints(connectedConstraints())
            .build()

        WorkManager.getInstance(appContext).enqueueUniqueWork(
            IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            request,
        )
    }
}
