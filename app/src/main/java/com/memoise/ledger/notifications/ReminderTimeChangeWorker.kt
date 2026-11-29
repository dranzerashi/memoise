package com.memoise.ledger.notifications

import android.content.Context
import androidx.room.Room
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.memoise.ledger.data.database.MemoiseDatabase
import com.memoise.ledger.domain.model.EntryStatus
import java.time.LocalTime
import java.time.ZoneId

class ReminderTimeChangeWorker(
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
            val reminderDao = database.entryReminderDao()
            val entryDao = database.entryDao()
            val recurrenceDao = database.recurrenceSeriesDao()
            val now = System.currentTimeMillis()

            reminderDao.enabledDateRelativeForRescheduling().forEach { reminder ->
                val entry = entryDao.findById(reminder.entryId)
                if (
                    entry == null ||
                    entry.status == EntryStatus.COMPLETED ||
                    entry.status == EntryStatus.CANCELLED ||
                    entry.scheduledDate == null
                ) {
                    scheduler.cancel(reminder.id)
                    return@forEach
                }

                val recurrenceZoneId = entry.recurrenceSeriesId?.let { seriesId ->
                    recurrenceDao.findById(seriesId)?.timeZoneId
                }
                val recurrenceZone = recurrenceZoneId?.let { zoneId ->
                    runCatching { ZoneId.of(zoneId) }.getOrNull()
                }
                val zone = recurrenceZone ?: ZoneId.systemDefault()
                val minuteOfDay = (reminder.relativeMinuteOfDay ?: 9 * 60).coerceIn(0, 1439)
                val triggerAt = entry.scheduledDate
                    .minusDays(reminder.relativeOffsetDays!!.toLong())
                    .atTime(LocalTime.of(minuteOfDay / 60, minuteOfDay % 60))
                    .atZone(zone)
                    .toInstant()
                    .toEpochMilli()

                val updated = reminder.copy(
                    triggerAt = triggerAt,
                    relativeMinuteOfDay = minuteOfDay,
                    updatedAt = if (triggerAt == reminder.triggerAt) reminder.updatedAt else now,
                )
                if (updated != reminder) reminderDao.upsert(updated)

                if (triggerAt > now) scheduler.schedule(reminder.id, triggerAt)
                else scheduler.cancel(reminder.id)
            }

            reminderDao.enabledUpcoming(now).forEach { reminder ->
                scheduler.schedule(reminder.id, reminder.triggerAt)
            }
            return Result.success()
        } catch (error: Exception) {
            return Result.retry()
        } finally {
            database.close()
        }
    }
}
