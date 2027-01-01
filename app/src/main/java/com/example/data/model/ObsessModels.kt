package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class RepeatRule(val label: String) {
    NONE("Once"),
    DAILY("Daily"),
    WEEKDAYS("Weekdays"),
    WEEKENDS("Weekends"),
    WEEKLY("Weekly")
}

enum class Rank(val label: String, val minDays: Int, val maxDays: Int?) {
    UNRANKED("Starting", 0, 0),
    MOTIVATED("Motivated", 1, 9),
    DISCIPLINED("Disciplined", 10, 30),
    OBSESSED("Obsessed", 31, null);

    companion object {
        fun fromStreak(streak: Int): Rank = when {
            streak >= 31 -> OBSESSED
            streak >= 10 -> DISCIPLINED
            streak >= 1 -> MOTIVATED
            else -> UNRANKED
        }

        fun safeValueOf(raw: String?): Rank =
            entries.firstOrNull { it.name == raw } ?: UNRANKED
    }
}

enum class AppCategory(val label: String) {
    FOCUSED("Focused"),
    DISTRACTED("Distracted"),
    NEUTRAL("Neutral");

    companion object {
        fun safeValueOf(raw: String?): AppCategory =
            entries.firstOrNull { it.name == raw } ?: NEUTRAL
    }
}

enum class ChannelMode(val label: String) {
    BLOCK_LIST("Block listed channels"),
    ALLOW_ONLY("Allow only listed channels");

    companion object {
        fun safeValueOf(raw: String?): ChannelMode =
            entries.firstOrNull { it.name == raw } ?: BLOCK_LIST
    }
}

enum class ObsessTab(val label: String) {
    TODAY("Today"),
    FOCUS("Focus"),
    BOOK("Book"),
    STATS("Stats"),
    SETTINGS("Settings")
}

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val dateKey: String,
    val completed: Boolean = false,
    val repeatRule: String = RepeatRule.NONE.name,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_entries")
data class DailyEntryEntity(
    @PrimaryKey val dateKey: String,
    val year: Int,
    val photoPath: String? = null,
    val completedCount: Int = 0,
    val totalCount: Int = 0,
    val tasksSnapshotJson: String = "[]",
    val proofTakenAt: Long? = null,
    val focusMinutes: Int = 0,
    val freezeUsed: Boolean = false
)

@Entity(tableName = "app_rules")
data class AppRuleEntity(
    @PrimaryKey val packageName: String,
    val appLabel: String,
    val category: String = AppCategory.NEUTRAL.name,
    val isBlockedDuringFocus: Boolean = false,
    val dailyLimitMinutes: Int = 0
)

@Entity(tableName = "blocked_domains")
data class BlockedDomainEntity(
    @PrimaryKey val domain: String,
    val enabled: Boolean = true
)

@Entity(tableName = "blocked_channels")
data class BlockedChannelEntity(
    @PrimaryKey val channelName: String,
    val enabled: Boolean = true
)

@Entity(tableName = "schedules")
data class ScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String = "STUDY", // STUDY or SLEEP
    val startMinutes: Int, // 0..1439
    val endMinutes: Int,   // 0..1439
    val daysMask: Int = 0b1111111, // bit 0=Mon .. bit 6=Sun
    val enabled: Boolean = true,
    val strictMode: Boolean = false
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val plannedMinutes: Int,
    val completedMinutes: Int,
    val strictMode: Boolean,
    val endedEarlyReason: String? = null,
    val dateKey: String
)

@Entity(tableName = "streak_freezes")
data class StreakFreezeEntity(
    @PrimaryKey val weekKey: String, // e.g., 2027-W01
    val usedOnDateKey: String
)

data class StreakSummary(
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val currentRank: Rank = Rank.UNRANKED,
    val highestRank: Rank = Rank.UNRANKED,
    val freezeAvailableThisWeek: Boolean = true,
    val freezeUsedDateThisWeek: String? = null,
    val missedYesterday: Boolean = false,
    val totalProofDays: Int = 0
)

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val isEmergencyExcluded: Boolean = false
)

data class AppUsageStat(
    val packageName: String,
    val appLabel: String,
    val minutesToday: Int,
    val category: AppCategory,
    val dailyLimitMinutes: Int,
    val isBlockedDuringFocus: Boolean
)

data class ScreenTimeSummary(
    val apps: List<AppUsageStat> = emptyList(),
    val focusedMinutes: Int = 0,
    val distractedMinutes: Int = 0,
    val neutralMinutes: Int = 0,
    val hasUsagePermission: Boolean = false
) {
    val focusScore: Int?
        get() {
            val denom = focusedMinutes + distractedMinutes
            return if (denom == 0) null else ((focusedMinutes.toDouble() / denom) * 100.0).toInt()
        }
}

data class SundayReportData(
    val weekLabel: String,
    val tasksDone: Int,
    val tasksPlanned: Int,
    val focusHours: Double,
    val bestDayLabel: String,
    val bestDayTasks: Int,
    val streak: Int,
    val rank: Rank,
    val highestRank: Rank,
    val photoPaths: List<Pair<String, String>>,
    val missedTasks: List<String>,
    val updatedAtLabel: String,
    val isLiveSundayWindow: Boolean
)

data class DailyBarItem(
    val dayLetter: String,
    val dateKey: String,
    val minutes: Int,
    val isToday: Boolean
)

data class HabitConsistencyItem(
    val title: String,
    val doneDays: Int,
    val totalDays: Int
) {
    val percent: Int get() = if (totalDays == 0) 0 else ((doneDays * 100f) / totalDays).toInt().coerceIn(0, 100)
}

data class UserPreferences(
    val darkTheme: Boolean = true,
    val reduceMotionOverride: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val reminderEnabled: Boolean = true,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val sundayReportEnabled: Boolean = true,
    val blockShorts: Boolean = true,
    val blockReels: Boolean = true,
    val blockHomeScreen: Boolean = false,
    val alwaysBlockSelectedApps: Boolean = false,
    val channelMode: ChannelMode = ChannelMode.BLOCK_LIST,
    val highestRank: Rank = Rank.UNRANKED,
    val activeFocusEndMillis: Long = 0L,
    val activeFocusPlannedMinutes: Int = 25,
    val activeFocusStrict: Boolean = false,
    val activeFocusStartMillis: Long = 0L,
    val defaultStrictMode: Boolean = false,
    val useStopwatchMode: Boolean = false,
    val stopwatchRunning: Boolean = false,
    val stopwatchSegmentStartMillis: Long = 0L,
    val stopwatchAccumulatedSeconds: Long = 0L,
    val lastBackupAtMillis: Long = 0L,
    val lastBackupSummary: String = "",
    val lastSeededDateKey: String = "",
    val userName: String = "",
    val namePromptDismissed: Boolean = false
)

data class PermissionStatus(
    val usageAccess: Boolean = false,
    val accessibilityEnabled: Boolean = false,
    val notificationsGranted: Boolean = false,
    val cameraGranted: Boolean = false
)

object DateKeys {
    private val keyFormat get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayFormat get() = SimpleDateFormat("EEE, MMM d", Locale.US)
    private val monthDayFormat get() = SimpleDateFormat("MMM d", Locale.US)
    private val timeFormat get() = SimpleDateFormat("h:mm a", Locale.US)

    fun todayKey(): String = keyFormat.format(Date())

    fun yearOf(dateKey: String): Int =
        dateKey.take(4).toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)

    fun currentYear(): Int = Calendar.getInstance().get(Calendar.YEAR)

    fun formatDateKey(cal: Calendar): String = keyFormat.format(cal.time)

    fun parseDateKey(dateKey: String): Calendar {
        val cal = Calendar.getInstance()
        val parsed = runCatching { keyFormat.parse(dateKey) }.getOrNull()
        if (parsed != null) cal.time = parsed
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal
    }

    fun display(dateKey: String): String = displayFormat.format(parseDateKey(dateKey).time)

    fun shortDisplay(dateKey: String): String = monthDayFormat.format(parseDateKey(dateKey).time)

    fun formatTime(millis: Long): String = timeFormat.format(Date(millis))

    fun weekKey(dateKey: String): String {
        val cal = parseDateKey(dateKey)
        cal.firstDayOfWeek = Calendar.MONDAY
        cal.minimalDaysInFirstWeek = 4
        val week = cal.get(Calendar.WEEK_OF_YEAR)
        val year = cal.get(Calendar.YEAR)
        return String.format(Locale.US, "%d-W%02d", year, week)
    }

    fun dayBitMondayZero(cal: Calendar): Int {
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            else -> 6
        }
    }

    fun previousDayKey(dateKey: String): String {
        val cal = parseDateKey(dateKey)
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return formatDateKey(cal)
    }

    fun formatMinutesOfDay(minutes: Int): String {
        val h24 = (minutes / 60) % 24
        val m = minutes % 60
        val amPm = if (h24 < 12) "AM" else "PM"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return String.format(Locale.US, "%d:%02d %s", h12, m, amPm)
    }

    fun currentWeekDateKeys(referenceKey: String = todayKey()): List<String> {
        val cal = parseDateKey(referenceKey)
        cal.firstDayOfWeek = Calendar.MONDAY
        while (cal.get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        return (0..6).map { offset ->
            val day = cal.clone() as Calendar
            day.add(Calendar.DAY_OF_YEAR, offset)
            formatDateKey(day)
        }
    }

    fun isSundayReportWindow(): Boolean {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY && cal.get(Calendar.HOUR_OF_DAY) >= 20
    }
}
