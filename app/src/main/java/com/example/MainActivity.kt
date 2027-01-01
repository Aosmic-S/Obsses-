package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.ObsessTab
import com.example.ui.ObsessViewModel
import com.example.ui.components.AskNameDialog
import com.example.ui.components.RankUpConfettiOverlay
import com.example.ui.screens.BookScreen
import com.example.ui.screens.CameraProofScreen
import com.example.ui.screens.FocusScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.screens.SundayReportScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.ObsessOrange
import com.example.ui.theme.ObsessTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val openSundayFromIntent = intent?.getBooleanExtra(EXTRA_OPEN_SUNDAY_REPORT, false) == true

        setContent {
            val vm: ObsessViewModel = viewModel()
            val prefs by vm.preferences.collectAsStateWithLifecycle()

            ObsessTheme(darkTheme = prefs.darkTheme) {
                ObsessRootApp(
                    vm = vm,
                    initialOpenSundayReport = openSundayFromIntent
                )
            }
        }
    }

    companion object {
        const val EXTRA_OPEN_SUNDAY_REPORT = "extra_open_sunday_report"
    }
}

@Composable
private fun ObsessRootApp(
    vm: ObsessViewModel,
    initialOpenSundayReport: Boolean
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val prefs by vm.preferences.collectAsStateWithLifecycle()
    val todayKey by vm.todayKey.collectAsStateWithLifecycle()
    val todayTasks by vm.todayTasks.collectAsStateWithLifecycle()
    val allTasks by vm.allTasks.collectAsStateWithLifecycle()
    val allEntries by vm.allEntries.collectAsStateWithLifecycle()
    val recentSessions by vm.recentSessions.collectAsStateWithLifecycle()
    val streak by vm.streakSummary.collectAsStateWithLifecycle()
    val permissions by vm.permissions.collectAsStateWithLifecycle()
    val reduceMotion by vm.reduceMotion.collectAsStateWithLifecycle()
    val remainingFocusSeconds by vm.remainingFocusSeconds.collectAsStateWithLifecycle()
    val elapsedStopwatchSeconds by vm.elapsedStopwatchSeconds.collectAsStateWithLifecycle()
    val installedApps by vm.installedApps.collectAsStateWithLifecycle()
    val appRules by vm.appRules.collectAsStateWithLifecycle()
    val domains by vm.blockedDomains.collectAsStateWithLifecycle()
    val channels by vm.blockedChannels.collectAsStateWithLifecycle()
    val schedules by vm.schedules.collectAsStateWithLifecycle()
    val screenTime by vm.screenTime.collectAsStateWithLifecycle()
    val sundayReport by vm.sundayReport.collectAsStateWithLifecycle()
    val rankUp by vm.rankUpCelebration.collectAsStateWithLifecycle()
    val photoSlideTrigger by vm.photoSlideTrigger.collectAsStateWithLifecycle()
    val currentUser by vm.currentUser.collectAsStateWithLifecycle()
    val cloudMetadata by vm.cloudMetadata.collectAsStateWithLifecycle()
    val cloudState by vm.cloudState.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(ObsessTab.TODAY) }
    var showCameraProof by remember { mutableStateOf(false) }
    var showSundayReport by remember { mutableStateOf(initialOpenSundayReport) }

    // Refresh permissions & real screen time whenever returning from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.refreshPermissionsAndUsage()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val todayEntry = remember(allEntries, todayKey) {
        allEntries.firstOrNull { it.dateKey == todayKey }
    }
    val blockedAppsCount = remember(appRules) { appRules.count { it.isBlockedDuringFocus } }
    val blockedDomainsCount = remember(domains) { domains.count { it.enabled } }

    if (!prefs.onboardingCompleted) {
        OnboardingScreen(
            permissions = permissions,
            initialName = prefs.userName,
            onSaveName = vm::setUserName,
            onRefreshPermissions = { vm.refreshPermissionsAndUsage() },
            onFinish = { vm.completeOnboarding() }
        )
        return
    }

    if (showCameraProof) {
        CameraProofScreen(
            outputFile = vm.proofPhotoTargetFile(),
            onCapturedConfirm = { path ->
                vm.onProofPhotoCaptured(path) {
                    showCameraProof = false
                    currentTab = ObsessTab.BOOK
                }
            },
            onBack = { showCameraProof = false }
        )
        return
    }

    if (showSundayReport && sundayReport != null) {
        SundayReportScreen(
            report = sundayReport!!,
            onRefresh = { vm.refreshStreakAndReport() },
            onClose = { showSundayReport = false }
        )
        return
    }

    val navBarColor = if (prefs.darkTheme) Color(0xFF111116) else MaterialTheme.colorScheme.surface
    val navDividerColor = if (prefs.darkTheme) Color(0xFF23232C) else MaterialTheme.colorScheme.outlineVariant

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 700.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (!useRail) {
                        Column {
                            HorizontalDivider(thickness = 1.dp, color = navDividerColor)
                            NavigationBar(
                                containerColor = navBarColor,
                                tonalElevation = 0.dp
                            ) {
                                ObsessTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = tabIcon(tab, selected),
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tab.label,
                                                maxLines = 1,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = ObsessOrange,
                                            selectedTextColor = ObsessOrange,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            indicatorColor = Color.Transparent
                                        ),
                                        modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(containerColor = navBarColor) {
                            ObsessTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(tabIcon(tab, selected), contentDescription = tab.label)
                                    },
                                    label = { Text(tab.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = ObsessOrange,
                                        selectedTextColor = ObsessOrange,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        indicatorColor = Color.Transparent
                                    ),
                                    modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 680.dp)
                                .fillMaxSize()
                        ) {
                            when (currentTab) {
                                ObsessTab.TODAY -> TodayScreen(
                                    todayKey = todayKey,
                                    tasks = todayTasks,
                                    allEntries = allEntries,
                                    todayEntry = todayEntry,
                                    streak = streak,
                                    screenTime = screenTime,
                                    reduceMotion = reduceMotion,
                                    userName = prefs.userName,
                                    onAddTask = vm::addTask,
                                    onEditTask = vm::updateTask,
                                    onToggleTask = vm::toggleTask,
                                    onDeleteTask = vm::deleteTask,
                                    onMoveTask = vm::moveTask,
                                    onOpenCameraProof = { showCameraProof = true },
                                    onOpenBook = { currentTab = ObsessTab.BOOK },
                                    onOpenNotifications = { currentTab = ObsessTab.SETTINGS }
                                )

                                ObsessTab.FOCUS -> FocusScreen(
                                    prefs = prefs,
                                    remainingFocusSeconds = remainingFocusSeconds,
                                    elapsedStopwatchSeconds = elapsedStopwatchSeconds,
                                    permissions = permissions,
                                    installedApps = installedApps,
                                    appRules = appRules,
                                    domains = domains,
                                    channels = channels,
                                    schedules = schedules,
                                    reduceMotion = reduceMotion,
                                    onStartFocus = vm::startFocusSession,
                                    onUnlockEarly = vm::unlockFocusEarlyWithReason,
                                    onSetStopwatchMode = vm::setStopwatchMode,
                                    onStartStopwatch = vm::startOrResumeStopwatch,
                                    onPauseStopwatch = vm::pauseStopwatch,
                                    onFinishStopwatch = vm::finishAndSaveStopwatch,
                                    onResetStopwatch = vm::resetStopwatch,
                                    onToggleAppBlocked = vm::setAppBlockedDuringFocus,
                                    onSetAppDailyLimit = vm::setAppDailyLimit,
                                    onAddDomain = vm::addDomain,
                                    onToggleDomain = vm::toggleDomain,
                                    onDeleteDomain = vm::deleteDomain,
                                    onAddChannel = vm::addChannel,
                                    onToggleChannel = vm::toggleChannel,
                                    onDeleteChannel = vm::deleteChannel,
                                    onSetBlockerToggles = vm::setBlockerToggles,
                                    onSetBlockHomeScreen = vm::setBlockHomeScreen,
                                    onSetAlwaysBlockSelectedApps = vm::setAlwaysBlockSelectedApps,
                                    onAddSchedule = vm::addSchedule,
                                    onToggleSchedule = vm::toggleSchedule,
                                    onDeleteSchedule = vm::deleteSchedule,
                                    onOpenSettings = { currentTab = ObsessTab.SETTINGS }
                                )

                                ObsessTab.BOOK -> BookScreen(
                                    allEntries = allEntries,
                                    streak = streak,
                                    reduceMotion = reduceMotion,
                                    photoSlideTrigger = photoSlideTrigger,
                                    onConsumePhotoSlide = vm::clearPhotoSlideTrigger
                                )

                                ObsessTab.STATS -> StatsScreen(
                                    screenTime = screenTime,
                                    streak = streak,
                                    allEntries = allEntries,
                                    allTasks = allTasks,
                                    recentSessions = recentSessions,
                                    sundayReport = sundayReport,
                                    reduceMotion = reduceMotion,
                                    onRefresh = {
                                        vm.refreshScreenTime()
                                        vm.refreshStreakAndReport()
                                    },
                                    onReclassifyApp = vm::setAppCategory,
                                    onOpenSundayReport = {
                                        vm.refreshStreakAndReport()
                                        showSundayReport = true
                                    }
                                )

                                ObsessTab.SETTINGS -> SettingsScreen(
                                    prefs = prefs,
                                    permissions = permissions,
                                    streak = streak,
                                    blockedAppsCount = blockedAppsCount,
                                    blockedDomainsCount = blockedDomainsCount,
                                    currentUser = currentUser,
                                    cloudMetadata = cloudMetadata,
                                    cloudState = cloudState,
                                    onRefreshPermissions = vm::refreshPermissionsAndUsage,
                                    onSetUserName = vm::setUserName,
                                    onSetDefaultStrictMode = vm::setDefaultStrictMode,
                                    onManageBlocklist = { currentTab = ObsessTab.FOCUS },
                                    onSetDarkTheme = vm::setDarkTheme,
                                    onSetReduceMotion = vm::setReduceMotionOverride,
                                    onSetReminder = vm::setReminder,
                                    onSetSundayReport = vm::setSundayReportEnabled,
                                    onGoogleSignIn = { vm.signInWithGoogle(context) },
                                    onSignOut = { vm.signOut(context) },
                                    onSyncBackup = vm::syncEncryptedBackup,
                                    onRestoreBackup = vm::restoreEncryptedBackup,
                                    onClearCloudMessage = vm::clearCloudMessage
                                )
                            }
                        }
                    }
                }
            }
        }

        rankUp?.let { newRank ->
            RankUpConfettiOverlay(
                rank = newRank,
                reduceMotion = reduceMotion,
                onDismiss = vm::clearRankCelebration
            )
        }

        if (prefs.userName.isBlank() && !prefs.namePromptDismissed) {
            AskNameDialog(
                initialName = "",
                canDismiss = true,
                onDismiss = vm::dismissNamePrompt,
                onSave = vm::setUserName
            )
        }
    }
}

private fun tabIcon(tab: ObsessTab, selected: Boolean) = when (tab) {
    ObsessTab.TODAY -> if (selected) Icons.Rounded.CalendarToday else Icons.Outlined.CalendarToday
    ObsessTab.FOCUS -> if (selected) Icons.Rounded.Timer else Icons.Outlined.Timer
    ObsessTab.BOOK -> if (selected) Icons.Rounded.AutoStories else Icons.Outlined.AutoStories
    ObsessTab.STATS -> if (selected) Icons.Rounded.BarChart else Icons.Outlined.BarChart
    ObsessTab.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
}
