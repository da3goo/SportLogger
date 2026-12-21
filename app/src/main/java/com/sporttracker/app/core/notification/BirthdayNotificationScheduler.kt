package com.sporttracker.app.core.notification

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.sporttracker.app.MainActivity
import com.sporttracker.app.R
import com.sporttracker.app.core.config.AppEditionConfig
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.MonthDay
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs

@Serializable
data class GirlfriendNotificationsConfig(
    val events: List<GirlfriendNotificationEvent> = emptyList(),
)

@Serializable
data class GirlfriendNotificationEvent(
    val id: String,
    val title: String,
    val date: String,
    val time: String,
    val repeatYearly: Boolean = true,
    val messages: List<String> = emptyList(),
)

object BirthdayNotificationScheduler {

    const val ACTION_SHOW_BIRTHDAY_NOTIFICATION = "com.sporttracker.app.action.BIRTHDAY_SURPRISE"
    const val EXTRA_EVENT_ID = "extra_event_id"

    private const val ASSETS_FILE_NAME = "tomygirl.json"
    private const val CHANNEL_ID = "birthday_surprise_channel"
    private const val CHANNEL_NAME = "Особые уведомления"
    private const val BASE_REQUEST_CODE = 8200
    private const val CONTENT_REQUEST_CODE = 8299

    private val json = Json {
        ignoreUnknownKeys = true
    }

    fun syncSchedule(context: Context) {
        val events = loadEvents(context)
        if (!AppEditionConfig.ENABLE_GIRLFRIEND_NOTIFICATIONS) {
            cancelAll(context, events)
            return
        }
        ensureChannel(context)
        val now = ZonedDateTime.now(ZoneId.systemDefault())
        events.forEach { event ->
            scheduleEvent(context, event, now)
        }
    }

    fun loadEvents(context: Context): List<GirlfriendNotificationEvent> {
        return try {
            val raw = context.assets.open(ASSETS_FILE_NAME).bufferedReader().use { it.readText() }
            json.decodeFromString(GirlfriendNotificationsConfig.serializer(), raw).events
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun computeNextTriggerMillis(
        event: GirlfriendNotificationEvent,
        now: ZonedDateTime = ZonedDateTime.now(ZoneId.systemDefault()),
    ): Long? {
        val monthDay = runCatching { MonthDay.parse("--${event.date.trim()}") }.getOrNull() ?: return null
        val localTime = runCatching { LocalTime.parse(event.time.trim()) }.getOrNull() ?: return null

        var candidateDate = runCatching { monthDay.atYear(now.year) }.getOrNull()
            ?: return null
        var candidate = ZonedDateTime.of(candidateDate, localTime, now.zone)

        if (!candidate.isAfter(now)) {
            if (!event.repeatYearly) return null
            val nextYearDate = runCatching { monthDay.atYear(now.year + 1) }.getOrNull() ?: return null
            candidate = ZonedDateTime.of(nextYearDate, localTime, now.zone)
        }
        return candidate.toInstant().toEpochMilli()
    }

    fun scheduleEvent(
        context: Context,
        event: GirlfriendNotificationEvent,
        now: ZonedDateTime = ZonedDateTime.now(ZoneId.systemDefault()),
    ) {
        if (!AppEditionConfig.ENABLE_GIRLFRIEND_NOTIFICATIONS) {
            cancelEvent(context, event.id)
            return
        }
        val triggerAtMillis = computeNextTriggerMillis(event, now)
        if (triggerAtMillis == null) {
            cancelEvent(context, event.id)
            return
        }
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = createAlarmPendingIntent(context, event.id)

        try {
            val canScheduleExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }
            if (canScheduleExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent,
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent,
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent,
            )
        }
    }

    fun cancelAll(context: Context, events: List<GirlfriendNotificationEvent> = loadEvents(context)) {
        events.forEach { cancelEvent(context, it.id) }
        // Also cancel any legacy request code without eventId
        cancelPendingIntent(context, BASE_REQUEST_CODE, null)
    }

    fun cancelEvent(context: Context, eventId: String) {
        cancelPendingIntent(context, requestCodeForEvent(eventId), eventId)
    }

    private fun cancelPendingIntent(context: Context, requestCode: Int, eventId: String?) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, BirthdayNotificationReceiver::class.java).apply {
            action = ACTION_SHOW_BIRTHDAY_NOTIFICATION
            if (eventId != null) {
                putExtra(EXTRA_EVENT_ID, eventId)
            }
        }
        val existing = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (existing != null) {
            alarmManager.cancel(existing)
            existing.cancel()
        }
    }

    fun showNotificationForEvent(context: Context, eventId: String?) {
        if (!AppEditionConfig.ENABLE_GIRLFRIEND_NOTIFICATIONS) return
        val events = loadEvents(context)
        val event = if (eventId != null) {
            events.firstOrNull { it.id == eventId }
        } else {
            events.firstOrNull()
        } ?: return

        val message = event.messages.filter { it.isNotBlank() }.randomOrNull() ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        ensureChannel(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            CONTENT_REQUEST_CODE,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_timer_notification)
            .setContentTitle(event.title)
            .setContentText(message)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(event.title)
                    .bigText(message),
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        manager.notify(requestCodeForEvent(event.id), notification)
    }

    private fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }

    private fun createAlarmPendingIntent(context: Context, eventId: String): PendingIntent {
        val intent = Intent(context, BirthdayNotificationReceiver::class.java).apply {
            action = ACTION_SHOW_BIRTHDAY_NOTIFICATION
            putExtra(EXTRA_EVENT_ID, eventId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCodeForEvent(eventId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun requestCodeForEvent(eventId: String): Int =
        BASE_REQUEST_CODE + (abs(eventId.hashCode()) % 1000)
}
