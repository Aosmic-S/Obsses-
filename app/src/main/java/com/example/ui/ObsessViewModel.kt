package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ObsessApp
import com.example.blocking.PermissionHelper
import com.example.data.cloud.CloudBackupSummary
import com.example.data.model.AppCategory
import com.example.data.model.AppRuleEntity
import com.example.data.model.BlockedChannelEntity
import com.example.data.model.BlockedDomainEntity
import com.example.data.model.ChannelMode
import com.example.data.model.DailyEntryEntity
import com.example.data.model.DateKeys
import com.example.data.model.FocusSessionEntity
import com.example.data.model.InstalledAppInfo
import com.example.data.model.PermissionStatus
import com.example.data.model.Rank
import com.example.data.model.RepeatRule
import com.example.data.model.ScheduleEntity
import com.example.data.model.ScreenTimeSummary
import com.example.data.model.StreakSummary
import com.example.data.model.SundayReportData
import com.example.data.model.TaskEntity
import com.example.data.model.UserPreferences
import com.example.notifications.ReminderScheduler
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface CloudBackupState {
    data object Idle : CloudBackupState
    data object Working : CloudBackupState
    data class Success(val message: String) : CloudBackupState
    data class Error(val message: String) : CloudBackupState
}

class ObsessViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {

    private val app = application as ObsessApp
    private val repository = app.container.repository
    private val screenTimeProvider = app.container.screenTimeProvider
    private val cloudRepo = app.container.cloudBackupRepository

    val todayKey: StateFlow<String> = MutableStateFlow(DateKeys.todayKey())

    val preferences: StateFlow<UserPreferences> = repository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val todayTasks: StateFlow<List<TaskEntity>> = repository.observeTasksForDate(DateKeys.todayKey())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTasks: StateFlow<List<TaskEntity>> = repository.observeAllTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allEntries: StateFlow<List<DailyEntryEntity>> = repository.observeAllEntries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val appRules: StateFlow<List<AppRuleEntity>> = repository.observeAppRules()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val blockedDomains: StateFlow<List<BlockedDomainEntity>> = repository.observeBlockedDomains()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val blockedChannels: StateFlow<List<BlockedChannelEntity>> = repository.observeBlockedChannels()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val schedules: StateFlow<List<ScheduleEntity>> = repository.observeSchedules()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentSessions: StateFlow<List<FocusSessionEntity>> = repository.observeRecentSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _streakSummary = MutableStateFlow(StreakSummary())
    val streakSummary: StateFlow<StreakSummary> = _streakSummary.asStateFlow()

    private val _permissions = MutableStateFlow(PermissionHelper.status(app))
    val permissions: StateFlow<PermissionStatus> = _permissions.asStateFlow()

    private val _systemReduceMotion = MutableStateFlow(PermissionHelper.isSystemReduceMotionEnabled(app))
    val reduceMotion: StateFlow<Boolean> = combine(_systemReduceMotion, preferences) { sys, prefs ->
        sys || prefs.reduceMotionOverride
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _screenTime = MutableStateFlow(ScreenTimeSummary())
    val screenTime: StateFlow<ScreenTimeSummary> = _screenTime.asStateFlow()

    private val _sundayReport = MutableStateFlow<SundayReportData?>(null)
    val sundayReport: StateFlow<SundayReportData?> = _sundayReport.asStateFlow()

    private val _remainingFocusSeconds = MutableStateFlow(0L)
    val remainingFocusSeconds: StateFlow<Long> = _remainingFocusSeconds.asStateFlow()

    private val _elapsedStopwatchSeconds = MutableStateFlow(0L)
    val elapsedStopwatchSeconds: StateFlow<Long> = _elapsedStopwatchSeconds.asStateFlow()

    private val _rankUpCelebration = MutableStateFlow<Rank?>(null)
    val rankUpCelebration: StateFlow<Rank?> = _rankUpCelebration.asStateFlow()

    private val _photoSlideTrigger = MutableStateFlow<String?>(null)
    val photoSlideTrigger: StateFlow<String?> = _photoSlideTrigger.asStateFlow()

    private val _currentUser = MutableStateFlow<FirebaseUser?>(null)
    val currentUser: StateFlow<FirebaseUser?> = _currentUser.asStateFlow()

    private val _cloudMetadata = MutableStateFlow<CloudBackupSummary?>(null)
    val cloudMetadata: StateFlow<CloudBackupSummary?> = _cloudMetadata.asStateFlow()

    private val _cloudState = MutableStateFlow<CloudBackupState>(CloudBackupState.Idle)
    val cloudState: StateFlow<CloudBackupState> = _cloudState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureDailyMaintenance()
            refreshStreakAndReport()
            refreshInstalledApps()
            refreshScreenTime()
            val prefs = repository.preferencesStore.current()
            ReminderScheduler.scheduleEveningReminder(app, prefs.reminderEnabled, prefs.reminderHour, prefs.reminderMinute)
            ReminderScheduler.scheduleSundayReport(app, prefs.sundayReportEnabled)
        }

        viewModelScope.launch {
            cloudRepo.authStateFlow().collect { user ->
                _currentUser.value = user
                if (user != null) {
                    _cloudMetadata.value = cloudRepo.fetchBackupMetadata()
                } else {
                    _cloudMetadata.value = null
                }
            }
        }

        // Live ticker for both countdown Focus Lock and open-ended Stopwatch mode
        viewModelScope.launch {
            while (true) {
                val prefs = preferences.value
                val end = prefs.activeFocusEndMillis
                val now = System.currentTimeMillis()
                if (end > now) {
                    _remainingFocusSeconds.value = (end - now) / 1000L
                } else {
                    if (end > 0L) {
                        repository.recordFocusSession(
                            startMillis = prefs.activeFocusStartMillis,
                            endMillis = end,
                            plannedMinutes = prefs.activeFocusPlannedMinutes,
                            strictMode = prefs.activeFocusStrict,
                            endedEarlyReason = null
                        )
                        repository.preferencesStore.clearActiveFocus()
                        refreshStreakAndReport()
                    }
                    _remainingFocusSeconds.value = 0L
                }

                if (prefs.stopwatchRunning && prefs.stopwatchSegmentStartMillis > 0L) {
                    val segSecs = ((now - prefs.stopwatchSegmentStartMillis) / 1000L).coerceAtLeast(0L)
                    _elapsedStopwatchSeconds.value = prefs.stopwatchAccumulatedSeconds + segSecs
                } else {
                    _elapsedStopwatchSeconds.value = prefs.stopwatchAccumulatedSeconds
                }
                delay(1000L)
            }
        }
    }

    fun refreshPermissionsAndUsage() {
        _permissions.value = PermissionHelper.status(app)
        _systemReduceMotion.value = PermissionHelper.isSystemReduceMotionEnabled(app)
        viewModelScope.launch {
            repository.ensureDailyMaintenance()
            refreshInstalledApps()
            refreshScreenTime()
            refreshStreakAndReport()
        }
    }

    fun refreshStreakAndReport() {
        viewModelScope.launch {
            val summary = repository.computeAndPersistStreak()
            _streakSummary.value = summary
            _sundayReport.value = repository.buildSundayReport(summary)
        }
    }

    private suspend fun refreshInstalledApps() {
        val list = withContext(Dispatchers.IO) {
            screenTimeProvider.queryInstalledLauncherApps()
        }
        _installedApps.value = list
    }

    fun refreshScreenTime() {
        viewModelScope.launch {
            val rulesMap = repository.appRuleDao.getAllRules().associateBy { it.packageName }
            val summary = withContext(Dispatchers.IO) {
                screenTimeProvider.loadScreenTimeSummary(rulesMap)
            }
            _screenTime.value = summary
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            repository.preferencesStore.setOnboardingCompleted(true)
            refreshPermissionsAndUsage()
        }
    }

    // ---- Tasks ----
    fun addTask(title: String, notes: String, repeatRule: RepeatRule) {
        viewModelScope.launch {
            repository.addTask(title, notes, repeatRule)
            refreshStreakAndReport()
        }
    }

    fun updateTask(task: TaskEntity, title: String, notes: String, repeatRule: RepeatRule) {
        viewModelScope.launch {
            repository.updateTask(task, title, notes, repeatRule)
            refreshStreakAndReport()
        }
    }

    fun toggleTask(task: TaskEntity) {
        viewModelScope.launch {
            repository.toggleTaskCompleted(task)
            refreshStreakAndReport()
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            repository.deleteTask(task)
            refreshStreakAndReport()
        }
    }

    fun moveTask(fromIndex: Int, toIndex: Int) {
        val snapshot = todayTasks.value
        viewModelScope.launch {
            repository.moveTask(snapshot, fromIndex, toIndex)
        }
    }

    // ---- Camera Proof & Book ----
    fun proofPhotoTargetFile() = repository.proofPhotoFile(DateKeys.todayKey())

    fun onProofPhotoCaptured(photoPath: String, onDone: () -> Unit) {
        viewModelScope.launch {
            val prevRank = _streakSummary.value.currentRank
            val newRank = repository.saveProofPhoto(DateKeys.todayKey(), photoPath)
            val updated = repository.computeAndPersistStreak()
            _streakSummary.value = updated
            _sundayReport.value = repository.buildSundayReport(updated)
            _photoSlideTrigger.value = photoPath
            if (newRank.ordinal > prevRank.ordinal && newRank != Rank.UNRANKED) {
                _rankUpCelebration.value = newRank
            }
            onDone()
        }
    }

    fun clearRankCelebration() {
        _rankUpCelebration.value = null
    }

    fun clearPhotoSlideTrigger() {
        _photoSlideTrigger.value = null
    }

    // ---- Focus Lock & Blocking ----
    fun startFocusSession(minutes: Int, strict: Boolean) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val end = now + minutes.coerceIn(1, 240) * 60_000L
            repository.preferencesStore.setActiveFocus(now, end, minutes, strict)
            _remainingFocusSeconds.value = (end - now) / 1000L
        }
    }

    fun unlockFocusEarlyWithReason(reason: String) {
        viewModelScope.launch {
            val prefs = repository.preferencesStore.current()
            if (prefs.activeFocusStrict) return@launch
            if (prefs.activeFocusEndMillis > 0L) {
                repository.recordFocusSession(
                    startMillis = prefs.activeFocusStartMillis,
                    endMillis = System.currentTimeMillis(),
                    plannedMinutes = prefs.activeFocusPlannedMinutes,
                    strictMode = false,
                    endedEarlyReason = reason.trim().ifBlank { "Manual unlock" }
                )
            }
            repository.preferencesStore.clearActiveFocus()
            _remainingFocusSeconds.value = 0L
            refreshStreakAndReport()
        }
    }

    fun setDefaultStrictMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferencesStore.setDefaultStrictMode(enabled)
        }
    }

    fun setStopwatchMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferencesStore.setUseStopwatchMode(enabled)
        }
    }

    fun startOrResumeStopwatch() {
        viewModelScope.launch {
            val prefs = repository.preferencesStore.current()
            if (prefs.stopwatchRunning) return@launch
            repository.preferencesStore.setStopwatchState(
                running = true,
                segmentStartMillis = System.currentTimeMillis(),
                accumulatedSeconds = prefs.stopwatchAccumulatedSeconds
            )
        }
    }

    fun pauseStopwatch() {
        viewModelScope.launch {
            val prefs = repository.preferencesStore.current()
            if (!prefs.stopwatchRunning) return@launch
            val segSecs = if (prefs.stopwatchSegmentStartMillis > 0L) {
                ((System.currentTimeMillis() - prefs.stopwatchSegmentStartMillis) / 1000L).coerceAtLeast(0L)
            } else 0L
            val total = prefs.stopwatchAccumulatedSeconds + segSecs
            repository.preferencesStore.setStopwatchState(
                running = false,
                segmentStartMillis = 0L,
                accumulatedSeconds = total
            )
            _elapsedStopwatchSeconds.value = total
        }
    }

    fun finishAndSaveStopwatch() {
        viewModelScope.launch {
            val prefs = repository.preferencesStore.current()
            val now = System.currentTimeMillis()
            val segSecs = if (prefs.stopwatchRunning && prefs.stopwatchSegmentStartMillis > 0L) {
                ((now - prefs.stopwatchSegmentStartMillis) / 1000L).coerceAtLeast(0L)
            } else 0L
            val totalSecs = prefs.stopwatchAccumulatedSeconds + segSecs
            if (totalSecs >= 60L) {
                val mins = (totalSecs / 60L).toInt().coerceAtLeast(1)
                repository.recordFocusSession(
                    startMillis = now - totalSecs * 1000L,
                    endMillis = now,
                    plannedMinutes = mins,
                    strictMode = false,
                    endedEarlyReason = null
                )
            }
            repository.preferencesStore.clearStopwatch()
            _elapsedStopwatchSeconds.value = 0L
            refreshStreakAndReport()
        }
    }

    fun resetStopwatch() {
        viewModelScope.launch {
            repository.preferencesStore.clearStopwatch()
            _elapsedStopwatchSeconds.value = 0L
        }
    }

    fun setAppBlockedDuringFocus(pkg: String, label: String, blocked: Boolean) {
        viewModelScope.launch {
            repository.setAppBlockedDuringFocus(pkg, label, blocked)
            refreshScreenTime()
        }
    }

    fun setAppDailyLimit(pkg: String, label: String, limitMinutes: Int) {
        viewModelScope.launch {
            repository.setAppDailyLimit(pkg, label, limitMinutes)
            refreshScreenTime()
        }
    }

    fun setAppCategory(pkg: String, label: String, category: AppCategory) {
        viewModelScope.launch {
            repository.setAppCategory(pkg, label, category)
            refreshScreenTime()
        }
    }

    fun addDomain(domain: String) {
        viewModelScope.launch { repository.addBlockedDomain(domain) }
    }

    fun toggleDomain(domain: BlockedDomainEntity) {
        viewModelScope.launch { repository.toggleDomain(domain) }
    }

    fun deleteDomain(domain: BlockedDomainEntity) {
        viewModelScope.launch { repository.deleteDomain(domain) }
    }

    fun addChannel(name: String) {
        viewModelScope.launch { repository.addBlockedChannel(name) }
    }

    fun toggleChannel(channel: BlockedChannelEntity) {
        viewModelScope.launch { repository.toggleChannel(channel) }
    }

    fun deleteChannel(channel: BlockedChannelEntity) {
        viewModelScope.launch { repository.deleteChannel(channel) }
    }

    fun setBlockerToggles(blockShorts: Boolean, blockReels: Boolean, mode: ChannelMode) {
        viewModelScope.launch {
            repository.preferencesStore.setBlockerToggles(blockShorts, blockReels, mode)
        }
    }

    fun setBlockHomeScreen(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferencesStore.setBlockHomeScreen(enabled)
        }
    }

    fun setAlwaysBlockSelectedApps(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferencesStore.setAlwaysBlockSelectedApps(enabled)
        }
    }

    fun addSchedule(name: String, type: String, startMinutes: Int, endMinutes: Int, daysMask: Int, strict: Boolean) {
        viewModelScope.launch {
            repository.addSchedule(
                ScheduleEntity(
                    name = name.trim().ifBlank { if (type == "SLEEP") "Sleep Lock" else "Study Block" },
                    type = type,
                    startMinutes = startMinutes,
                    endMinutes = endMinutes,
                    daysMask = daysMask,
                    enabled = true,
                    strictMode = strict
                )
            )
        }
    }

    fun toggleSchedule(schedule: ScheduleEntity) {
        viewModelScope.launch { repository.toggleSchedule(schedule) }
    }

    fun deleteSchedule(schedule: ScheduleEntity) {
        viewModelScope.launch { repository.deleteSchedule(schedule) }
    }

    // ---- Settings ----
    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { repository.preferencesStore.setDarkTheme(enabled) }
    }

    fun setReduceMotionOverride(enabled: Boolean) {
        viewModelScope.launch { repository.preferencesStore.setReduceMotionOverride(enabled) }
    }

    fun setReminder(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            repository.preferencesStore.setReminder(enabled, hour, minute)
            ReminderScheduler.scheduleEveningReminder(app, enabled, hour, minute)
        }
    }

    fun setSundayReportEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferencesStore.setSundayReportEnabled(enabled)
            ReminderScheduler.scheduleSundayReport(app, enabled)
        }
    }

    fun setUserName(name: String) {
        viewModelScope.launch {
            repository.preferencesStore.setUserName(name)
        }
    }

    fun dismissNamePrompt() {
        viewModelScope.launch {
            repository.preferencesStore.setNamePromptDismissed(true)
        }
    }

    // ---- Optional Cloud Backup ----
    fun signInWithGoogle(activityContext: Context) {
        viewModelScope.launch {
            _cloudState.value = CloudBackupState.Working
            val result = cloudRepo.signInWithGoogle(activityContext)
            result.fold(
                onSuccess = {
                    _cloudMetadata.value = cloudRepo.fetchBackupMetadata()
                    _cloudState.value = CloudBackupState.Success("Signed in as ${it.email ?: it.displayName ?: "Google User"}")
                },
                onFailure = { e ->
                    _cloudState.value = CloudBackupState.Error(e.localizedMessage ?: "Sign-in cancelled or failed.")
                }
            )
        }
    }

    fun signOut(activityContext: Context) {
        viewModelScope.launch {
            cloudRepo.signOut(activityContext)
            _cloudState.value = CloudBackupState.Idle
        }
    }

    fun syncEncryptedBackup(passphrase: String) {
        viewModelScope.launch {
            _cloudState.value = CloudBackupState.Working
            val result = cloudRepo.uploadEncryptedBackup(passphrase)
            result.fold(
                onSuccess = { msg ->
                    _cloudMetadata.value = cloudRepo.fetchBackupMetadata()
                    _cloudState.value = CloudBackupState.Success(msg)
                },
                onFailure = { e ->
                    _cloudState.value = CloudBackupState.Error(e.localizedMessage ?: "Backup failed.")
                }
            )
        }
    }

    fun restoreEncryptedBackup(passphrase: String) {
        viewModelScope.launch {
            _cloudState.value = CloudBackupState.Working
            val result = cloudRepo.restoreEncryptedBackup(passphrase)
            result.fold(
                onSuccess = { msg ->
                    refreshStreakAndReport()
                    refreshScreenTime()
                    _cloudState.value = CloudBackupState.Success(msg)
                },
                onFailure = { e ->
                    _cloudState.value = CloudBackupState.Error(e.localizedMessage ?: "Restore failed.")
                }
            )
        }
    }

    fun clearCloudMessage() {
        _cloudState.value = CloudBackupState.Idle
    }
}
