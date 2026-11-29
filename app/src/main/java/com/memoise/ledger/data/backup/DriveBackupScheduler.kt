package com.memoise.ledger.data.backup

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.memoise.ledger.data.preferences.DriveBackupSettings
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

object DriveBackupScheduler {
    private const val WORK_NAME = "memoise-daily-drive-backup"

    fun configure(context: Context, settings: DriveBackupSettings) {
        if (!settings.dailyEnabled || settings.folderUri == null) {
            cancel(context)
            return
        }
        enqueue(context, settings, ExistingWorkPolicy.REPLACE, allowCurrentWindow = true)
    }

    fun scheduleFollowing(context: Context, settings: DriveBackupSettings) {
        if (settings.dailyEnabled && settings.folderUri != null) {
            enqueue(context, settings, ExistingWorkPolicy.APPEND_OR_REPLACE, allowCurrentWindow = false)
        }
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    private fun enqueue(
        context: Context,
        settings: DriveBackupSettings,
        policy: ExistingWorkPolicy,
        allowCurrentWindow: Boolean,
    ) {
        val request = OneTimeWorkRequestBuilder<ScheduledDriveBackupWorker>()
            .setInitialDelay(
                millisUntilWindow(settings.windowStartMinute, settings.windowEndMinute, allowCurrentWindow),
                TimeUnit.MILLISECONDS,
            )
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build(),
            )
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, policy, request)
    }

    private fun millisUntilWindow(startMinute: Int, endMinute: Int, allowCurrentWindow: Boolean): Long {
        val zone = ZoneId.systemDefault()
        val now = LocalDateTime.now(zone)
        val currentMinute = now.toLocalTime().let { it.hour * 60 + it.minute }
        val withinWindow = if (startMinute < endMinute) {
            currentMinute in startMinute until endMinute
        } else {
            currentMinute >= startMinute || currentMinute < endMinute
        }
        if (withinWindow && allowCurrentWindow) return 0L

        var nextStart = LocalDate.now(zone).atTime(LocalTime.of(startMinute / 60, startMinute % 60)).atZone(zone)
        if (!nextStart.isAfter(now.atZone(zone))) nextStart = nextStart.plusDays(1)
        return Duration.between(now.atZone(zone), nextStart).toMillis().coerceAtLeast(0L)
    }
}
