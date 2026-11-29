package com.memoise.ledger.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ReminderScheduler.ACTION_DELIVER_REMINDER) return
        val reminderId = intent.getStringExtra(ReminderNotificationWorker.KEY_REMINDER_ID) ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                ReminderNotificationDelivery.deliver(context.applicationContext, reminderId)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
