package com.sporttracker.app.core.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sporttracker.app.core.config.AppEditionConfig

class BirthdayNotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (!AppEditionConfig.ENABLE_GIRLFRIEND_NOTIFICATIONS) {
            BirthdayNotificationScheduler.cancelAll(context)
            return
        }

        when (intent?.action) {
            Intent.ACTION_BOOT_COMPLETED -> {
                BirthdayNotificationScheduler.syncSchedule(context)
            }

            BirthdayNotificationScheduler.ACTION_SHOW_BIRTHDAY_NOTIFICATION -> {
                val eventId = intent.getStringExtra(BirthdayNotificationScheduler.EXTRA_EVENT_ID)
                BirthdayNotificationScheduler.showNotificationForEvent(context, eventId)
                val event = BirthdayNotificationScheduler.loadEvents(context)
                    .firstOrNull { it.id == eventId }
                if (event != null && event.repeatYearly) {
                    BirthdayNotificationScheduler.scheduleEvent(context, event)
                }
            }
        }
    }
}
