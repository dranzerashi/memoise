package com.memoise.ledger.data.backup

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.memoise.ledger.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.first

class DriveBackupScheduleRefreshWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result {
        val settings = UserPreferencesRepository(applicationContext).driveBackupSettings.first()
        DriveBackupScheduler.configure(applicationContext, settings)
        return Result.success()
    }
}
