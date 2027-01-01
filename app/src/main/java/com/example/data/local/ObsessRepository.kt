package com.example.data.local

import android.content.Context
import com.example.data.model.AppCategory
import com.example.data.model.AppRuleEntity
import com.example.data.model.BlockedChannelEntity
import com.example.data.model.BlockedDomainEntity
import com.example.data.model.ChannelMode
import com.example.data.model.DailyEntryEntity
import com.example.data.model.DateKeys
import com.example.data.model.FocusSessionEntity
import com.example.data.model.Rank
import com.example.data.model.RepeatRule
import com.example.data.model.ScheduleEntity
import com.example.data.model.StreakFreezeEntity
import com.example.data.model.StreakSummary
import com.example.data.model.SundayReportData
import com.example.data.model.TaskEntity
import com.example.data.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Calendar
import java.util.Locale

class ObsessRepository(
    private val context: Context,
    private val db: ObsessDatabase,
    val preferencesStore: PreferencesStore
) {
    val taskDao = db.taskDao()
    val dailyEntryDao = db.dailyEntryDao()
    val appRuleDao = db.appRuleDao()
    val blockedDomainDao = db.blockedDomainDao()
    val blockedChannelDao = db.blockedChannelDao()
    val scheduleDao = db.scheduleDao()
    val focusSessionDao = db.focusSessionDao()
    val streakFreezeDao = db.streakFreezeDao()

    val preferencesFlow: Flow<UserPreferences> = preferencesStore.preferencesFlow

    fun observeTasksForDate(dateKey: String): Flow<List<TaskEntity>> = taskDao.observeTasksForDate(dateKey)
    fun observeAllTasks(): Flow<List<TaskEntity>> = taskDao.observeAllTasks()
    fun observeAllEntries(): Flow<List<DailyEntryEntity>> = dailyEntryDao.observeAllEntries()
    fun observeEntriesForYear(year: Int): Flow<List<DailyEntryEntity>> = dailyEntryDao.observeEntriesForYear(year)
    fun observeAppRules(): Flow<List<AppRuleEntity>> = appRuleDao.observeAllRules()
    fun observeBlockedDomains(): Flow<List<BlockedDomainEntity>> = blockedDomainDao.observeAll()
    fun observeBlockedChannels(): Flow<List<BlockedChannelEntity>> = blockedChannelDao.observeAll()
    fun observeSchedules(): Flow<List<ScheduleEntity>> = scheduleDao.observeAll()
    fun observeRecentSessions(): Flow<List<FocusSessionEntity>> = focusSessionDao.observeRecent()
    fun observeStreakFreezes(): Flow<List<StreakFreezeEntity>> = streakFreezeDao.observeAll()

    fun proofPhotosDir(): File = File(context.filesDir, "proof_photos").apply { mkdirs() }

    fun proofPhotoFile(dateKey: String): File = File(proofPhotosDir(), "$dateKey.jpg")

    suspend fun ensureDailyMaintenance() {
        val today = DateKeys.todayKey()
        val prefs = preferencesStore.current()

        // Seed default distracting domains once on fresh install (user can toggle/delete)
        if (blockedDomainDao.getAll().isEmpty()) {
            val defaults = listOf(
                "reddit.com", "tiktok.com", "twitter.com", "x.com",
                "instagram.com", "facebook.com", "netflix.com", "twitch.tv"
            ).map { BlockedDomainEntity(it, enabled = true) }
            blockedDomainDao.upsertAll(defaults)
        }

        // Materialize repeating tasks for today once per day
        if (prefs.lastSeededDateKey != today) {
            materializeRepeatingTasks(today)
            preferencesStore.setLastSeededDate(today)
        }

        // Sync today's DailyEntry snapshot
        syncDailyEntrySnapshot(today)
    }

    private suspend fun materializeRepeatingTasks(todayKey: String) {
        val existingToday = taskDao.getTasksForDate(todayKey)
        val existingTitles = existingToday.map { it.title.trim().lowercase(Locale.US) }.toSet()
        val todayCal = DateKeys.parseDateKey(todayKey)
        val dayOfWeek = todayCal.get(Calendar.DAY_OF_WEEK)
        val isWeekday = dayOfWeek in Calendar.MONDAY..Calendar.FRIDAY
        val isWeekend = dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY

        val templates = taskDao.getRepeatingTemplatesBefore(todayKey)
        val seenTitles = mutableSetOf<String>()
        var nextOrder = (existingToday.maxOfOrNull { it.sortOrder } ?: -1) + 1

        templates.forEach { t ->
            val key = t.title.trim().lowercase(Locale.US)
            if (key in existingTitles || !seenTitles.add(key)) return@forEach
            val rule = RepeatRule.entries.firstOrNull { it.name == t.repeatRule } ?: RepeatRule.NONE
            val templateCal = DateKeys.parseDateKey(t.dateKey)
            val shouldRepeat = when (rule) {
                RepeatRule.NONE -> false
                RepeatRule.DAILY -> true
                RepeatRule.WEEKDAYS -> isWeekday
                RepeatRule.WEEKENDS -> isWeekend
                RepeatRule.WEEKLY -> templateCal.get(Calendar.DAY_OF_WEEK) == dayOfWeek
            }
            if (shouldRepeat) {
                taskDao.insert(
                    TaskEntity(
                        title = t.title,
                        notes = t.notes,
                        dateKey = todayKey,
                        completed = false,
                        repeatRule = t.repeatRule,
                        sortOrder = nextOrder++
                    )
                )
            }
        }
    }

    suspend fun addTask(title: String, notes: String, repeatRule: RepeatRule, dateKey: String = DateKeys.todayKey()) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        val current = taskDao.getTasksForDate(dateKey)
        val maxOrder = (current.maxOfOrNull { it.sortOrder } ?: -1) + 1
        taskDao.insert(
            TaskEntity(
                title = trimmed,
                notes = notes.trim(),
                dateKey = dateKey,
                completed = false,
                repeatRule = repeatRule.name,
                sortOrder = maxOrder
            )
        )
        syncDailyEntrySnapshot(dateKey)
    }

    suspend fun updateTask(task: TaskEntity, newTitle: String, newNotes: String, newRepeat: RepeatRule) {
        val trimmed = newTitle.trim()
        if (trimmed.isEmpty()) return
        taskDao.update(
            task.copy(
                title = trimmed,
                notes = newNotes.trim(),
                repeatRule = newRepeat.name
            )
        )
        syncDailyEntrySnapshot(task.dateKey)
    }

    suspend fun toggleTaskCompleted(task: TaskEntity) {
        taskDao.update(task.copy(completed = !task.completed))
        syncDailyEntrySnapshot(task.dateKey)
    }

    suspend fun deleteTask(task: TaskEntity) {
        taskDao.delete(task)
        syncDailyEntrySnapshot(task.dateKey)
    }

    suspend fun moveTask(tasks: List<TaskEntity>, fromIndex: Int, toIndex: Int) {
        if (fromIndex !in tasks.indices || toIndex !in tasks.indices || fromIndex == toIndex) return
        val mutable = tasks.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        val updated = mutable.mapIndexed { idx, entity -> entity.copy(sortOrder = idx) }
        taskDao.updateAll(updated)
    }

    suspend fun saveProofPhoto(dateKey: String, photoPath: String): Rank {
        val tasks = taskDao.getTasksForDate(dateKey)
        val existing = dailyEntryDao.getEntry(dateKey)
        val focusMins = focusSessionDao.getCompletedMinutesForDate(dateKey)
        val updated = DailyEntryEntity(
            dateKey = dateKey,
            year = DateKeys.yearOf(dateKey),
            photoPath = photoPath,
            completedCount = tasks.count { it.completed },
            totalCount = tasks.size,
            tasksSnapshotJson = encodeTasksJson(tasks),
            proofTakenAt = System.currentTimeMillis(),
            focusMinutes = maxOf(existing?.focusMinutes ?: 0, focusMins),
            freezeUsed = existing?.freezeUsed ?: false
        )
        dailyEntryDao.upsert(updated)
        val streak = computeAndPersistStreak()
        return streak.currentRank
    }

    suspend fun syncDailyEntrySnapshot(dateKey: String) {
        val tasks = taskDao.getTasksForDate(dateKey)
        val existing = dailyEntryDao.getEntry(dateKey)
        val focusMins = focusSessionDao.getCompletedMinutesForDate(dateKey)
        if (tasks.isEmpty() && existing?.photoPath == null && focusMins == 0) {
            // Keep existing row only if it already existed; otherwise skip empty day
            if (existing != null) {
                dailyEntryDao.upsert(
                    existing.copy(
                        completedCount = 0,
                        totalCount = 0,
                        tasksSnapshotJson = "[]",
                        focusMinutes = focusMins
                    )
                )
            }
            return
        }
        dailyEntryDao.upsert(
            DailyEntryEntity(
                dateKey = dateKey,
                year = DateKeys.yearOf(dateKey),
                photoPath = existing?.photoPath,
                completedCount = tasks.count { it.completed },
                totalCount = tasks.size,
                tasksSnapshotJson = encodeTasksJson(tasks),
                proofTakenAt = existing?.proofTakenAt,
                focusMinutes = focusMins,
                freezeUsed = existing?.freezeUsed ?: false
            )
        )
    }

    /**
     * Computes streak deterministically:
     * - A day counts ONLY when totalCount > 0, completedCount == totalCount, AND photoPath != null.
     * - A day with no tasks counts as missed.
     * - One free streak freeze per calendar week is applied automatically (non-stackable).
     * - Otherwise the streak resets to 0.
     */
    suspend fun computeAndPersistStreak(todayKey: String = DateKeys.todayKey()): StreakSummary {
        val entries = dailyEntryDao.getAllEntries().associateBy { it.dateKey }
        val existingFreezes = streakFreezeDao.getAll().associateBy { it.weekKey }.toMutableMap()

        fun isQualified(entry: DailyEntryEntity?): Boolean {
            return entry != null &&
                entry.totalCount > 0 &&
                entry.completedCount >= entry.totalCount &&
                !entry.photoPath.isNullOrBlank()
        }

        val totalProofDays = entries.values.count { isQualified(it) }
        val earliestKey = entries.keys.minOrNull()

        var longest = 0
        var current = 0
        var missedYesterday = false

        if (earliestKey != null) {
            val startCal = DateKeys.parseDateKey(earliestKey)
            val endCal = DateKeys.parseDateKey(todayKey)
            val runningFreezes = existingFreezes.toMutableMap()

            while (!startCal.after(endCal)) {
                val key = DateKeys.formatDateKey(startCal)
                val entry = entries[key]
                val qualified = isQualified(entry)

                if (qualified) {
                    current += 1
                    if (current > longest) longest = current
                } else if (key == todayKey) {
                    // Today is still in progress: don't reset or consume freeze yet
                } else {
                    val weekKey = DateKeys.weekKey(key)
                    val freeze = runningFreezes[weekKey]
                    val alreadyFrozenToday = freeze?.usedOnDateKey == key
                    if (current > 0 && (freeze == null || alreadyFrozenToday)) {
                        if (freeze == null) {
                            val newFreeze = StreakFreezeEntity(weekKey = weekKey, usedOnDateKey = key)
                            streakFreezeDao.insertIgnore(newFreeze)
                            runningFreezes[weekKey] = newFreeze
                            if (entry != null && !entry.freezeUsed) {
                                dailyEntryDao.upsert(entry.copy(freezeUsed = true))
                            }
                        }
                        if (key == DateKeys.previousDayKey(todayKey)) missedYesterday = true
                        // Streak is preserved via weekly freeze (not incremented)
                    } else {
                        current = 0
                        if (key == DateKeys.previousDayKey(todayKey)) missedYesterday = true
                    }
                }
                startCal.add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val currentRank = Rank.fromStreak(current)
        preferencesStore.updateHighestRankIfHigher(currentRank)
        val persistedHighest = preferencesStore.current().highestRank
        val thisWeekKey = DateKeys.weekKey(todayKey)
        val thisWeekFreeze = streakFreezeDao.getForWeek(thisWeekKey)

        return StreakSummary(
            currentStreak = current,
            longestStreak = maxOf(longest, current),
            currentRank = currentRank,
            highestRank = persistedHighest,
            freezeAvailableThisWeek = thisWeekFreeze == null,
            freezeUsedDateThisWeek = thisWeekFreeze?.usedOnDateKey,
            missedYesterday = missedYesterday,
            totalProofDays = totalProofDays
        )
    }

    suspend fun recordFocusSession(
        startMillis: Long,
        endMillis: Long,
        plannedMinutes: Int,
        strictMode: Boolean,
        endedEarlyReason: String?
    ) {
        val elapsedMins = (((endMillis - startMillis).coerceAtLeast(0L)) / 60_000L).toInt()
        val dateKey = DateKeys.todayKey()
        focusSessionDao.insert(
            FocusSessionEntity(
                startTimeMillis = startMillis,
                endTimeMillis = endMillis,
                plannedMinutes = plannedMinutes,
                completedMinutes = elapsedMins,
                strictMode = strictMode,
                endedEarlyReason = endedEarlyReason,
                dateKey = dateKey
            )
        )
        syncDailyEntrySnapshot(dateKey)
    }

    suspend fun setAppCategory(packageName: String, label: String, category: AppCategory) {
        val existing = appRuleDao.getRule(packageName)
        appRuleDao.upsert(
            (existing ?: AppRuleEntity(packageName = packageName, appLabel = label)).copy(
                appLabel = label,
                category = category.name
            )
        )
    }

    suspend fun setAppBlockedDuringFocus(packageName: String, label: String, blocked: Boolean) {
        val existing = appRuleDao.getRule(packageName)
        appRuleDao.upsert(
            (existing ?: AppRuleEntity(packageName = packageName, appLabel = label)).copy(
                appLabel = label,
                isBlockedDuringFocus = blocked
            )
        )
    }

    suspend fun setAppDailyLimit(packageName: String, label: String, limitMinutes: Int) {
        val existing = appRuleDao.getRule(packageName)
        appRuleDao.upsert(
            (existing ?: AppRuleEntity(packageName = packageName, appLabel = label)).copy(
                appLabel = label,
                dailyLimitMinutes = limitMinutes.coerceAtLeast(0)
            )
        )
    }

    suspend fun addBlockedDomain(rawDomain: String) {
        val cleaned = rawDomain.trim()
            .lowercase(Locale.US)
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
            .substringBefore("/")
        if (cleaned.isNotBlank() && cleaned.contains(".")) {
            blockedDomainDao.upsert(BlockedDomainEntity(cleaned, enabled = true))
        }
    }

    suspend fun toggleDomain(item: BlockedDomainEntity) {
        blockedDomainDao.upsert(item.copy(enabled = !item.enabled))
    }

    suspend fun deleteDomain(item: BlockedDomainEntity) {
        blockedDomainDao.delete(item)
    }

    suspend fun addBlockedChannel(name: String) {
        val cleaned = name.trim()
        if (cleaned.isNotBlank()) {
            blockedChannelDao.upsert(BlockedChannelEntity(cleaned, enabled = true))
        }
    }

    suspend fun toggleChannel(item: BlockedChannelEntity) {
        blockedChannelDao.upsert(item.copy(enabled = !item.enabled))
    }

    suspend fun deleteChannel(item: BlockedChannelEntity) {
        blockedChannelDao.delete(item)
    }

    suspend fun addSchedule(schedule: ScheduleEntity) {
        scheduleDao.insert(schedule)
    }

    suspend fun toggleSchedule(schedule: ScheduleEntity) {
        scheduleDao.update(schedule.copy(enabled = !schedule.enabled))
    }

    suspend fun deleteSchedule(schedule: ScheduleEntity) {
        scheduleDao.delete(schedule)
    }

    suspend fun buildSundayReport(streakSummary: StreakSummary): SundayReportData {
        val weekKeys = DateKeys.currentWeekDateKeys()
        val startKey = weekKeys.first()
        val endKey = weekKeys.last()

        val tasks = taskDao.getTasksInRange(startKey, endKey)
        val entries = dailyEntryDao.getEntriesInRange(startKey, endKey)
        val sessions = focusSessionDao.getSessionsInRange(startKey, endKey)

        val tasksDone = tasks.count { it.completed }
        val tasksPlanned = tasks.size
        val focusMinutes = sessions.sumOf { it.completedMinutes }
        val focusHours = focusMinutes / 60.0

        val doneByDay = tasks.filter { it.completed }.groupingBy { it.dateKey }.eachCount()
        val bestPair = doneByDay.maxByOrNull { it.value }
        val bestDayLabel = bestPair?.let { DateKeys.display(it.key) } ?: "No completed day yet"
        val bestDayTasks = bestPair?.value ?: 0

        val todayKey = DateKeys.todayKey()
        val missedTasks = tasks
            .filter { !it.completed && it.dateKey <= todayKey }
            .map { "${DateKeys.shortDisplay(it.dateKey)}: ${it.title}" }
            .take(12)

        val photos = entries
            .filter { !it.photoPath.isNullOrBlank() && File(it.photoPath).exists() }
            .map { it.dateKey to it.photoPath!! }

        return SundayReportData(
            weekLabel = "${DateKeys.shortDisplay(startKey)} – ${DateKeys.shortDisplay(endKey)}",
            tasksDone = tasksDone,
            tasksPlanned = tasksPlanned,
            focusHours = focusHours,
            bestDayLabel = bestDayLabel,
            bestDayTasks = bestDayTasks,
            streak = streakSummary.currentStreak,
            rank = streakSummary.currentRank,
            highestRank = streakSummary.highestRank,
            photoPaths = photos,
            missedTasks = missedTasks,
            updatedAtLabel = DateKeys.formatTime(System.currentTimeMillis()),
            isLiveSundayWindow = DateKeys.isSundayReportWindow()
        )
    }

    suspend fun exportBackupJson(): JSONObject {
        val prefs = preferencesStore.current()
        val tasksArr = JSONArray()
        taskDao.getAllTasks().forEach { t ->
            tasksArr.put(
                JSONObject()
                    .put("title", t.title)
                    .put("notes", t.notes)
                    .put("dateKey", t.dateKey)
                    .put("completed", t.completed)
                    .put("repeatRule", t.repeatRule)
                    .put("sortOrder", t.sortOrder)
                    .put("createdAt", t.createdAt)
            )
        }
        val entriesArr = JSONArray()
        dailyEntryDao.getAllEntries().forEach { e ->
            entriesArr.put(
                JSONObject()
                    .put("dateKey", e.dateKey)
                    .put("year", e.year)
                    .put("hasPhoto", !e.photoPath.isNullOrBlank())
                    .put("completedCount", e.completedCount)
                    .put("totalCount", e.totalCount)
                    .put("tasksSnapshotJson", e.tasksSnapshotJson)
                    .put("proofTakenAt", e.proofTakenAt ?: 0L)
                    .put("focusMinutes", e.focusMinutes)
                    .put("freezeUsed", e.freezeUsed)
            )
        }
        val freezesArr = JSONArray()
        streakFreezeDao.getAll().forEach { f ->
            freezesArr.put(JSONObject().put("weekKey", f.weekKey).put("usedOnDateKey", f.usedOnDateKey))
        }
        val domainsArr = JSONArray()
        blockedDomainDao.getAll().forEach { d ->
            domainsArr.put(JSONObject().put("domain", d.domain).put("enabled", d.enabled))
        }
        val channelsArr = JSONArray()
        blockedChannelDao.getAll().forEach { c ->
            channelsArr.put(JSONObject().put("channelName", c.channelName).put("enabled", c.enabled))
        }
        val schedulesArr = JSONArray()
        scheduleDao.getAll().forEach { s ->
            schedulesArr.put(
                JSONObject()
                    .put("name", s.name)
                    .put("type", s.type)
                    .put("startMinutes", s.startMinutes)
                    .put("endMinutes", s.endMinutes)
                    .put("daysMask", s.daysMask)
                    .put("enabled", s.enabled)
                    .put("strictMode", s.strictMode)
            )
        }
        val rulesArr = JSONArray()
        appRuleDao.getAllRules().forEach { r ->
            rulesArr.put(
                JSONObject()
                    .put("packageName", r.packageName)
                    .put("appLabel", r.appLabel)
                    .put("category", r.category)
                    .put("isBlockedDuringFocus", r.isBlockedDuringFocus)
                    .put("dailyLimitMinutes", r.dailyLimitMinutes)
            )
        }

        return JSONObject()
            .put("version", 1)
            .put("highestRank", prefs.highestRank.name)
            .put("blockShorts", prefs.blockShorts)
            .put("blockReels", prefs.blockReels)
            .put("channelMode", prefs.channelMode.name)
            .put("reminderEnabled", prefs.reminderEnabled)
            .put("reminderHour", prefs.reminderHour)
            .put("reminderMinute", prefs.reminderMinute)
            .put("tasks", tasksArr)
            .put("entries", entriesArr)
            .put("freezes", freezesArr)
            .put("domains", domainsArr)
            .put("channels", channelsArr)
            .put("schedules", schedulesArr)
            .put("appRules", rulesArr)
    }

    suspend fun importBackupJson(root: JSONObject, restoredPhotoPaths: Map<String, String>) {
        val tasksArr = root.optJSONArray("tasks") ?: JSONArray()
        val tasks = (0 until tasksArr.length()).map { i ->
            val o = tasksArr.getJSONObject(i)
            TaskEntity(
                title = o.optString("title"),
                notes = o.optString("notes"),
                dateKey = o.optString("dateKey"),
                completed = o.optBoolean("completed"),
                repeatRule = o.optString("repeatRule", RepeatRule.NONE.name),
                sortOrder = o.optInt("sortOrder", i),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }
        taskDao.clearAll()
        if (tasks.isNotEmpty()) taskDao.insertAll(tasks)

        val entriesArr = root.optJSONArray("entries") ?: JSONArray()
        val entries = (0 until entriesArr.length()).map { i ->
            val o = entriesArr.getJSONObject(i)
            val dateKey = o.optString("dateKey")
            val photoPath = restoredPhotoPaths[dateKey] ?: proofPhotoFile(dateKey).takeIf { it.exists() }?.absolutePath
            val proofTaken = o.optLong("proofTakenAt", 0L).takeIf { it > 0L }
            DailyEntryEntity(
                dateKey = dateKey,
                year = o.optInt("year", DateKeys.yearOf(dateKey)),
                photoPath = photoPath,
                completedCount = o.optInt("completedCount", 0),
                totalCount = o.optInt("totalCount", 0),
                tasksSnapshotJson = o.optString("tasksSnapshotJson", "[]"),
                proofTakenAt = proofTaken,
                focusMinutes = o.optInt("focusMinutes", 0),
                freezeUsed = o.optBoolean("freezeUsed", false)
            )
        }
        dailyEntryDao.clearAll()
        if (entries.isNotEmpty()) dailyEntryDao.upsertAll(entries)

        val freezesArr = root.optJSONArray("freezes") ?: JSONArray()
        val freezes = (0 until freezesArr.length()).map { i ->
            val o = freezesArr.getJSONObject(i)
            StreakFreezeEntity(o.optString("weekKey"), o.optString("usedOnDateKey"))
        }
        streakFreezeDao.clearAll()
        if (freezes.isNotEmpty()) streakFreezeDao.upsertAll(freezes)

        val domainsArr = root.optJSONArray("domains") ?: JSONArray()
        if (domainsArr.length() > 0) {
            blockedDomainDao.clearAll()
            blockedDomainDao.upsertAll(
                (0 until domainsArr.length()).map { i ->
                    val o = domainsArr.getJSONObject(i)
                    BlockedDomainEntity(o.optString("domain"), o.optBoolean("enabled", true))
                }
            )
        }

        val channelsArr = root.optJSONArray("channels") ?: JSONArray()
        blockedChannelDao.clearAll()
        if (channelsArr.length() > 0) {
            blockedChannelDao.upsertAll(
                (0 until channelsArr.length()).map { i ->
                    val o = channelsArr.getJSONObject(i)
                    BlockedChannelEntity(o.optString("channelName"), o.optBoolean("enabled", true))
                }
            )
        }

        val schedulesArr = root.optJSONArray("schedules") ?: JSONArray()
        scheduleDao.clearAll()
        if (schedulesArr.length() > 0) {
            scheduleDao.insertAll(
                (0 until schedulesArr.length()).map { i ->
                    val o = schedulesArr.getJSONObject(i)
                    ScheduleEntity(
                        name = o.optString("name"),
                        type = o.optString("type", "STUDY"),
                        startMinutes = o.optInt("startMinutes", 540),
                        endMinutes = o.optInt("endMinutes", 720),
                        daysMask = o.optInt("daysMask", 0b1111111),
                        enabled = o.optBoolean("enabled", true),
                        strictMode = o.optBoolean("strictMode", false)
                    )
                }
            )
        }

        val rulesArr = root.optJSONArray("appRules") ?: JSONArray()
        if (rulesArr.length() > 0) {
            appRuleDao.clearAll()
            appRuleDao.upsertAll(
                (0 until rulesArr.length()).map { i ->
                    val o = rulesArr.getJSONObject(i)
                    AppRuleEntity(
                        packageName = o.optString("packageName"),
                        appLabel = o.optString("appLabel"),
                        category = o.optString("category", AppCategory.NEUTRAL.name),
                        isBlockedDuringFocus = o.optBoolean("isBlockedDuringFocus", false),
                        dailyLimitMinutes = o.optInt("dailyLimitMinutes", 0)
                    )
                }
            )
        }

        preferencesStore.setHighestRankExact(Rank.safeValueOf(root.optString("highestRank")))
        preferencesStore.setBlockerToggles(
            blockShorts = root.optBoolean("blockShorts", true),
            blockReels = root.optBoolean("blockReels", true),
            mode = ChannelMode.safeValueOf(root.optString("channelMode"))
        )
        preferencesStore.setReminder(
            enabled = root.optBoolean("reminderEnabled", true),
            hour = root.optInt("reminderHour", 20),
            minute = root.optInt("reminderMinute", 0)
        )
        computeAndPersistStreak()
    }

    companion object {
        fun encodeTasksJson(tasks: List<TaskEntity>): String {
            val arr = JSONArray()
            tasks.forEach { t ->
                arr.put(
                    JSONObject()
                        .put("title", t.title)
                        .put("completed", t.completed)
                )
            }
            return arr.toString()
        }

        fun decodeTasksJson(json: String): List<Pair<String, Boolean>> {
            return runCatching {
                val arr = JSONArray(json)
                (0 until arr.length()).map { idx ->
                    val o = arr.getJSONObject(idx)
                    o.optString("title") to o.optBoolean("completed")
                }
            }.getOrDefault(emptyList())
        }
    }
}
