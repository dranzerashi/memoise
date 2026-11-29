package com.memoise.ledger.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.room.Room
import com.memoise.ledger.MainActivity
import com.memoise.ledger.data.database.EntryActivityEntity
import com.memoise.ledger.data.database.MemoiseDatabase
import com.memoise.ledger.domain.model.EntryStatus
import java.util.UUID

internal object ReminderNotificationDelivery {
    suspend fun deliver(context: Context, reminderId: String): Boolean {
        val database = Room.databaseBuilder(
            context,
            MemoiseDatabase::class.java,
            "memoise-ledger.db",
        ).addMigrations(*MemoiseDatabase.ALL_MIGRATIONS).build()

        try {
            val reminderDao = database.entryReminderDao()
            val reminder = reminderDao.findById(reminderId) ?: return true
            if (!reminder.enabled) return true
            if (reminder.triggerAt > System.currentTimeMillis()) {
                ReminderScheduler(context).schedule(reminder.id, reminder.triggerAt)
                return true
            }

            val entry = database.entryDao().findById(reminder.entryId) ?: return true
            if (entry.status == EntryStatus.COMPLETED || entry.status == EntryStatus.CANCELLED) {
                reminderDao.upsert(reminder.copy(enabled = false, updatedAt = System.currentTimeMillis()))
                return true
            }
            if (
                Build.VERSION.SDK_INT >= 33 &&
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                return true
            }

            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                manager.createNotificationChannel(
                    NotificationChannel(CHANNEL_ID, "Ledger reminders", NotificationManager.IMPORTANCE_DEFAULT),
                )
            }
            val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Notification.Builder(context, CHANNEL_ID)
            } else {
                @Suppress("DEPRECATION")
                Notification.Builder(context)
            }
            val openEntryIntent = Intent(context, MainActivity::class.java).apply {
                action = MainActivity.ACTION_OPEN_ENTRY
                putExtra(MainActivity.EXTRA_ENTRY_ID, entry.id)
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val contentIntent = PendingIntent.getActivity(
                context,
                reminderId.hashCode(),
                openEntryIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val notification = builder
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(entry.title)
                .setContentText("A reminder from your Memoise ledger")
                .setContentIntent(contentIntent)
                .setAutoCancel(true)
                .build()
            try {
                manager.notify(reminderId.hashCode(), notification)
            } catch (_: SecurityException) {
                return true
            }

            val sentAt = System.currentTimeMillis()
            reminderDao.upsert(reminder.copy(enabled = false, updatedAt = sentAt))
            database.entryActivityDao().insert(
                EntryActivityEntity(
                    id = UUID.randomUUID().toString(),
                    entryId = entry.id,
                    action = "Reminder sent",
                    details = null,
                    occurredAt = sentAt,
                ),
            )
            return true
        } catch (_: Exception) {
            return false
        } finally {
            database.close()
        }
    }

    private const val CHANNEL_ID = "memoise_ledger_reminders"
}
