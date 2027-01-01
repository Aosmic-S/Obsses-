package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.ObsessApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        val app = context.applicationContext as? ObsessApp
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (app != null) {
                    val prefs = app.container.repository.preferencesStore.current()
                    ReminderScheduler.ensureChannels(context)
                    ReminderScheduler.scheduleEveningReminder(
                        context,
                        prefs.reminderEnabled,
                        prefs.reminderHour,
                        prefs.reminderMinute
                    )
                    ReminderScheduler.scheduleSundayReport(context, prefs.sundayReportEnabled)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
