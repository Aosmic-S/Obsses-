package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ChannelMode
import com.example.data.model.Rank
import com.example.data.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.obsessDataStore: DataStore<Preferences> by preferencesDataStore(name = "obsess_prefs")

class PreferencesStore(private val context: Context) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val REDUCE_MOTION_OVERRIDE = booleanPreferencesKey("reduce_motion_override")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val SUNDAY_REPORT_ENABLED = booleanPreferencesKey("sunday_report_enabled")
        val BLOCK_SHORTS = booleanPreferencesKey("block_shorts")
        val BLOCK_REELS = booleanPreferencesKey("block_reels")
        val BLOCK_HOME_SCREEN = booleanPreferencesKey("block_home_screen")
        val ALWAYS_BLOCK_SELECTED_APPS = booleanPreferencesKey("always_block_selected_apps")
        val CHANNEL_MODE = stringPreferencesKey("channel_mode")
        val HIGHEST_RANK = stringPreferencesKey("highest_rank")
        val ACTIVE_FOCUS_END = longPreferencesKey("active_focus_end")
        val ACTIVE_FOCUS_START = longPreferencesKey("active_focus_start")
        val ACTIVE_FOCUS_MINUTES = intPreferencesKey("active_focus_minutes")
        val ACTIVE_FOCUS_STRICT = booleanPreferencesKey("active_focus_strict")
        val DEFAULT_STRICT_MODE = booleanPreferencesKey("default_strict_mode")
        val USE_STOPWATCH_MODE = booleanPreferencesKey("use_stopwatch_mode")
        val STOPWATCH_RUNNING = booleanPreferencesKey("stopwatch_running")
        val STOPWATCH_SEGMENT_START = longPreferencesKey("stopwatch_segment_start")
        val STOPWATCH_ACCUMULATED = longPreferencesKey("stopwatch_accumulated")
        val LAST_BACKUP_AT = longPreferencesKey("last_backup_at")
        val LAST_BACKUP_SUMMARY = stringPreferencesKey("last_backup_summary")
        val LAST_SEEDED_DATE = stringPreferencesKey("last_seeded_date")
        val USER_NAME = stringPreferencesKey("user_name")
        val NAME_PROMPT_DISMISSED = booleanPreferencesKey("name_prompt_dismissed")
    }

    val preferencesFlow: Flow<UserPreferences> = context.obsessDataStore.data.map { prefs ->
        UserPreferences(
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            reduceMotionOverride = prefs[Keys.REDUCE_MOTION_OVERRIDE] ?: false,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            reminderEnabled = prefs[Keys.REMINDER_ENABLED] ?: true,
            reminderHour = prefs[Keys.REMINDER_HOUR] ?: 20,
            reminderMinute = prefs[Keys.REMINDER_MINUTE] ?: 0,
            sundayReportEnabled = prefs[Keys.SUNDAY_REPORT_ENABLED] ?: true,
            blockShorts = prefs[Keys.BLOCK_SHORTS] ?: true,
            blockReels = prefs[Keys.BLOCK_REELS] ?: true,
            blockHomeScreen = prefs[Keys.BLOCK_HOME_SCREEN] ?: false,
            alwaysBlockSelectedApps = prefs[Keys.ALWAYS_BLOCK_SELECTED_APPS] ?: false,
            channelMode = ChannelMode.safeValueOf(prefs[Keys.CHANNEL_MODE]),
            highestRank = Rank.safeValueOf(prefs[Keys.HIGHEST_RANK]),
            activeFocusEndMillis = prefs[Keys.ACTIVE_FOCUS_END] ?: 0L,
            activeFocusStartMillis = prefs[Keys.ACTIVE_FOCUS_START] ?: 0L,
            activeFocusPlannedMinutes = prefs[Keys.ACTIVE_FOCUS_MINUTES] ?: 25,
            activeFocusStrict = prefs[Keys.ACTIVE_FOCUS_STRICT] ?: false,
            defaultStrictMode = prefs[Keys.DEFAULT_STRICT_MODE] ?: false,
            useStopwatchMode = prefs[Keys.USE_STOPWATCH_MODE] ?: false,
            stopwatchRunning = prefs[Keys.STOPWATCH_RUNNING] ?: false,
            stopwatchSegmentStartMillis = prefs[Keys.STOPWATCH_SEGMENT_START] ?: 0L,
            stopwatchAccumulatedSeconds = prefs[Keys.STOPWATCH_ACCUMULATED] ?: 0L,
            lastBackupAtMillis = prefs[Keys.LAST_BACKUP_AT] ?: 0L,
            lastBackupSummary = prefs[Keys.LAST_BACKUP_SUMMARY] ?: "",
            lastSeededDateKey = prefs[Keys.LAST_SEEDED_DATE] ?: "",
            userName = prefs[Keys.USER_NAME] ?: "",
            namePromptDismissed = prefs[Keys.NAME_PROMPT_DISMISSED] ?: false
        )
    }

    suspend fun current(): UserPreferences = preferencesFlow.first()

    suspend fun setDarkTheme(enabled: Boolean) {
        context.obsessDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setReduceMotionOverride(enabled: Boolean) {
        context.obsessDataStore.edit { it[Keys.REDUCE_MOTION_OVERRIDE] = enabled }
    }

    suspend fun setOnboardingCompleted(done: Boolean) {
        context.obsessDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = done }
    }

    suspend fun setReminder(enabled: Boolean, hour: Int, minute: Int) {
        context.obsessDataStore.edit {
            it[Keys.REMINDER_ENABLED] = enabled
            it[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
            it[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setSundayReportEnabled(enabled: Boolean) {
        context.obsessDataStore.edit { it[Keys.SUNDAY_REPORT_ENABLED] = enabled }
    }

    suspend fun setBlockerToggles(blockShorts: Boolean, blockReels: Boolean, mode: ChannelMode) {
        context.obsessDataStore.edit {
            it[Keys.BLOCK_SHORTS] = blockShorts
            it[Keys.BLOCK_REELS] = blockReels
            it[Keys.CHANNEL_MODE] = mode.name
        }
    }

    suspend fun setBlockHomeScreen(enabled: Boolean) {
        context.obsessDataStore.edit { it[Keys.BLOCK_HOME_SCREEN] = enabled }
    }

    suspend fun setAlwaysBlockSelectedApps(enabled: Boolean) {
        context.obsessDataStore.edit { it[Keys.ALWAYS_BLOCK_SELECTED_APPS] = enabled }
    }

    suspend fun updateHighestRankIfHigher(rank: Rank) {
        context.obsessDataStore.edit {
            val existing = Rank.safeValueOf(it[Keys.HIGHEST_RANK])
            if (rank.ordinal > existing.ordinal) {
                it[Keys.HIGHEST_RANK] = rank.name
            }
        }
    }

    suspend fun setHighestRankExact(rank: Rank) {
        context.obsessDataStore.edit { it[Keys.HIGHEST_RANK] = rank.name }
    }

    suspend fun setActiveFocus(startMillis: Long, endMillis: Long, plannedMinutes: Int, strict: Boolean) {
        context.obsessDataStore.edit {
            it[Keys.ACTIVE_FOCUS_START] = startMillis
            it[Keys.ACTIVE_FOCUS_END] = endMillis
            it[Keys.ACTIVE_FOCUS_MINUTES] = plannedMinutes
            it[Keys.ACTIVE_FOCUS_STRICT] = strict
        }
    }

    suspend fun clearActiveFocus() {
        context.obsessDataStore.edit {
            it[Keys.ACTIVE_FOCUS_START] = 0L
            it[Keys.ACTIVE_FOCUS_END] = 0L
            it[Keys.ACTIVE_FOCUS_STRICT] = false
        }
    }

    suspend fun setDefaultStrictMode(enabled: Boolean) {
        context.obsessDataStore.edit { it[Keys.DEFAULT_STRICT_MODE] = enabled }
    }

    suspend fun setUseStopwatchMode(enabled: Boolean) {
        context.obsessDataStore.edit { it[Keys.USE_STOPWATCH_MODE] = enabled }
    }

    suspend fun setStopwatchState(running: Boolean, segmentStartMillis: Long, accumulatedSeconds: Long) {
        context.obsessDataStore.edit {
            it[Keys.STOPWATCH_RUNNING] = running
            it[Keys.STOPWATCH_SEGMENT_START] = segmentStartMillis
            it[Keys.STOPWATCH_ACCUMULATED] = accumulatedSeconds.coerceAtLeast(0L)
        }
    }

    suspend fun clearStopwatch() {
        context.obsessDataStore.edit {
            it[Keys.STOPWATCH_RUNNING] = false
            it[Keys.STOPWATCH_SEGMENT_START] = 0L
            it[Keys.STOPWATCH_ACCUMULATED] = 0L
        }
    }

    suspend fun setLastBackup(timestampMillis: Long, summary: String) {
        context.obsessDataStore.edit {
            it[Keys.LAST_BACKUP_AT] = timestampMillis
            it[Keys.LAST_BACKUP_SUMMARY] = summary
        }
    }

    suspend fun setLastSeededDate(dateKey: String) {
        context.obsessDataStore.edit { it[Keys.LAST_SEEDED_DATE] = dateKey }
    }

    suspend fun setUserName(name: String) {
        val cleaned = name.trim().take(40)
        context.obsessDataStore.edit {
            it[Keys.USER_NAME] = cleaned
            if (cleaned.isNotEmpty()) {
                it[Keys.NAME_PROMPT_DISMISSED] = true
            }
        }
    }

    suspend fun setNamePromptDismissed(dismissed: Boolean) {
        context.obsessDataStore.edit { it[Keys.NAME_PROMPT_DISMISSED] = dismissed }
    }
}
