package com.example.notifications

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.ObsessApp
import com.example.R
import com.example.blocking.PermissionHelper
import com.example.data.model.DateKeys
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val app = context.applicationContext as? ObsessApp
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (app == null) return@launch
                val prefs = app.container.repository.preferencesStore.current()
                ReminderScheduler.ensureChannels(context)

                when (intent.action) {
                    ReminderScheduler.ACTION_EVENING_REMINDER -> {
                        val today = DateKeys.todayKey()
                        val tasks = app.container.repository.taskDao.getTasksForDate(today)
                        val pending = tasks.count { !it.completed }
                        val entry = app.container.repository.dailyEntryDao.getEntry(today)
                        val needsPhoto = tasks.isNotEmpty() && pending == 0 && entry?.photoPath.isNullOrBlank()

                        if ((pending > 0 || needsPhoto) && PermissionHelper.hasNotificationPermission(context)) {
                            val title = if (needsPhoto) "Take your photo proof" else "$pending task${if (pending == 1) "" else "s"} left today"
                            val body = if (needsPhoto) {
                                "All tasks are checked! Capture today's photo to lock your streak."
                            } else {
                                "Finish strong and keep your Obsess streak alive."
                            }
                            showNotification(context, 7001, ReminderScheduler.CHANNEL_REMINDERS, title, body, openSunday = false)
                        }
                        ReminderScheduler.scheduleEveningReminder(
                            context,
                            prefs.reminderEnabled,
                            prefs.reminderHour,
                            prefs.reminderMinute
                        )
                    }

                    ReminderScheduler.ACTION_SUNDAY_REPORT -> {
                        if (prefs.sundayReportEnabled && PermissionHelper.hasNotificationPermission(context)) {
                            val streak = app.container.repository.computeAndPersistStreak()
                            val report = app.container.repository.buildSundayReport(streak)
                            showNotification(
                                context,
                                7002,
                                ReminderScheduler.CHANNEL_REPORTS,
                                "Your Sunday Report is live",
                                "${report.tasksDone}/${report.tasksPlanned} tasks done • Streak ${report.streak} days. Updates until midnight.",
                                openSunday = true
                            )
                        }
                        ReminderScheduler.scheduleSundayReport(context, prefs.sundayReportEnabled)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun showNotification(
        context: Context,
        id: Int,
        channelId: String,
        title: String,
        body: String,
        openSunday: Boolean
    ) {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (openSunday) putExtra(MainActivity.EXTRA_OPEN_SUNDAY_REPORT, true)
        }
        val pi = PendingIntent.getActivity(
            context,
            id,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(id, notif) }
    }
}
