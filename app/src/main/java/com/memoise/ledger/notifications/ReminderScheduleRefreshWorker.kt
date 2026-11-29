package com.memoise.ledger.notifications

import android.content.Context
import androidx.room.Room
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.memoise.ledger.data.database.MemoiseDatabase

class ReminderScheduleRefreshWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result {
        val database = Room.databaseBuilder(
            applicationContext,
            MemoiseDatabase::class.java,
            "memoise-ledger.db",
        ).addMigrations(*MemoiseDatabase.ALL_MIGRATIONS).build()
        val scheduler = ReminderScheduler(applicationContext)

        try {
            database.entryReminderDao().enabledUpcoming(System.currentTimeMillis())
                .forEach { scheduler.schedule(it.id, it.triggerAt) }
            return Result.success()
        } catch (_: Exception) {
            return Result.retry()
        } finally {
            database.close()
        }
    }
}
