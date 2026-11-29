package com.memoise.ledger.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun schedule(reminderId: String, triggerAt: Long) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        if (canScheduleExactAlarms(alarmManager)) {
            runCatching {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    alarmPendingIntent(reminderId),
                )
            }.onSuccess {
                WorkManager.getInstance(context).cancelUniqueWork(workName(reminderId))
                return
            }
        }

        alarmManager.cancel(alarmPendingIntent(reminderId))
        val request = OneTimeWorkRequestBuilder<ReminderNotificationWorker>()
            .setInitialDelay((triggerAt - System.currentTimeMillis()).coerceAtLeast(0L), TimeUnit.MILLISECONDS)
            .setInputData(Data.Builder().putString(ReminderNotificationWorker.KEY_REMINDER_ID, reminderId).build())
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            workName(reminderId),
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    fun cancel(reminderId: String) {
        alarmManager().cancel(alarmPendingIntent(reminderId))
        WorkManager.getInstance(context).cancelUniqueWork(workName(reminderId))
    }

    private fun alarmManager() = context.getSystemService(AlarmManager::class.java)

    private fun canScheduleExactAlarms(alarmManager: AlarmManager): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    private fun alarmPendingIntent(reminderId: String) = PendingIntent.getBroadcast(
        context,
        reminderId.hashCode(),
        Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ACTION_DELIVER_REMINDER
            data = Uri.parse("memoise://reminder/$reminderId")
            putExtra(ReminderNotificationWorker.KEY_REMINDER_ID, reminderId)
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun workName(reminderId: String) = "memoise-reminder-$reminderId"

    companion object {
        const val ACTION_DELIVER_REMINDER = "com.memoise.ledger.action.DELIVER_REMINDER"
    }
}
