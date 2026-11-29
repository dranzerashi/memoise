package com.memoise.ledger.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class ReminderNotificationWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result {
        val reminderId = inputData.getString(KEY_REMINDER_ID) ?: return Result.failure()
        return if (ReminderNotificationDelivery.deliver(applicationContext, reminderId)) {
            Result.success()
        } else {
            Result.retry()
        }
    }

    companion object {
        const val KEY_REMINDER_ID = "reminder_id"
    }
}
