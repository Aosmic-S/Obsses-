package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.R
import java.util.Calendar

object ReminderScheduler {
    const val CHANNEL_REMINDERS = "obsess_reminders"
    const val CHANNEL_REPORTS = "obsess_reports"
    const val CHANNEL_FOCUS = "obsess_focus"

    const val ACTION_EVENING_REMINDER = "com.example.obsess.EVENING_REMINDER"
    const val ACTION_SUNDAY_REPORT = "com.example.obsess.SUNDAY_REPORT"

    private const val REQ_EVENING = 4101
    private const val REQ_SUNDAY = 4102

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val reminders = NotificationChannel(
            CHANNEL_REMINDERS,
            context.getString(R.string.notification_channel_reminders),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Evening nudge when today's tasks are still pending."
        }
        val reports = NotificationChannel(
            CHANNEL_REPORTS,
            context.getString(R.string.notification_channel_reports),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Weekly Sunday Report delivered at 8:00 PM."
        }
        val focus = NotificationChannel(
            CHANNEL_FOCUS,
            context.getString(R.string.notification_channel_focus),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Focus Lock session status updates."
        }
        nm.createNotificationChannels(listOf(reminders, reports, focus))
    }

    fun scheduleEveningReminder(context: Context, enabled: Boolean, hour: Int, minute: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = pendingIntent(context, ACTION_EVENING_REMINDER, REQ_EVENING)
        am.cancel(pi)
        if (!enabled) return

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis() + 5_000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        scheduleInexactOrExact(am, cal.timeInMillis, pi)
    }

    fun scheduleSundayReport(context: Context, enabled: Boolean) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = pendingIntent(context, ACTION_SUNDAY_REPORT, REQ_SUNDAY)
        am.cancel(pi)
        if (!enabled) return

        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
            set(Calendar.HOUR_OF_DAY, 20)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis() + 5_000L) {
                add(Calendar.WEEK_OF_YEAR, 1)
            }
        }
        scheduleInexactOrExact(am, cal.timeInMillis, pi)
    }

    private fun scheduleInexactOrExact(am: AlarmManager, triggerMillis: Long, pi: PendingIntent) {
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        runCatching {
            if (canExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pi)
            }
        }.onFailure {
            am.set(AlarmManager.RTC_WAKEUP, triggerMillis, pi)
        }
    }

    private fun pendingIntent(context: Context, action: String, reqCode: Int): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply { this.action = action }
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
