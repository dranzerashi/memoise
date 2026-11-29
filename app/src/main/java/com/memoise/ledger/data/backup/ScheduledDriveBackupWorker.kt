package com.memoise.ledger.data.backup

import android.content.Context
import android.net.Uri
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.memoise.ledger.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

class ScheduledDriveBackupWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result {
        val preferences = UserPreferencesRepository(applicationContext)
        val settings = preferences.driveBackupSettings.first()
        if (!settings.dailyEnabled || settings.folderUri == null) return Result.success()

        try {
            DriveBackupService(applicationContext, preferences).createBackup(Uri.parse(settings.folderUri))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // The latest result is saved for Settings; keep the daily schedule active after provider failures.
        }

        val currentSettings = preferences.driveBackupSettings.first()
        if (
            currentSettings.dailyEnabled &&
            currentSettings.folderUri == settings.folderUri &&
            currentSettings.windowStartMinute == settings.windowStartMinute &&
            currentSettings.windowEndMinute == settings.windowEndMinute
        ) {
            DriveBackupScheduler.scheduleFollowing(applicationContext, currentSettings)
        }
        return Result.success()
    }
}
