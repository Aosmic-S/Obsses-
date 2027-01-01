package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.blocking.PermissionHelper
import com.example.data.model.AppRuleEntity
import com.example.data.model.BlockedChannelEntity
import com.example.data.model.BlockedDomainEntity
import com.example.data.model.ChannelMode
import com.example.data.model.DateKeys
import com.example.data.model.InstalledAppInfo
import com.example.data.model.PermissionStatus
import com.example.data.model.ScheduleEntity
import com.example.data.model.UserPreferences
import com.example.ui.components.AnimatedProgressRing
import com.example.ui.components.GradientButton
import com.example.ui.theme.EmergencyRedBg
import com.example.ui.theme.EmergencyRedBorder
import com.example.ui.theme.FocusedGreen
import com.example.ui.theme.ObsessCoral
import com.example.ui.theme.ObsessGradientBrush
import com.example.ui.theme.ObsessOrange
import com.example.ui.theme.ObsessPink
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun FocusScreen(
    prefs: UserPreferences,
    remainingFocusSeconds: Long,
    elapsedStopwatchSeconds: Long,
    permissions: PermissionStatus,
    installedApps: List<InstalledAppInfo>,
    appRules: List<AppRuleEntity>,
    domains: List<BlockedDomainEntity>,
    channels: List<BlockedChannelEntity>,
    schedules: List<ScheduleEntity>,
    reduceMotion: Boolean,
    onStartFocus: (Int, Boolean) -> Unit,
    onUnlockEarly: (String) -> Unit,
    onSetStopwatchMode: (Boolean) -> Unit,
    onStartStopwatch: () -> Unit,
    onPauseStopwatch: () -> Unit,
    onFinishStopwatch: () -> Unit,
    onResetStopwatch: () -> Unit,
    onToggleAppBlocked: (String, String, Boolean) -> Unit,
    onSetAppDailyLimit: (String, String, Int) -> Unit,
    onAddDomain: (String) -> Unit,
    onToggleDomain: (BlockedDomainEntity) -> Unit,
    onDeleteDomain: (BlockedDomainEntity) -> Unit,
    onAddChannel: (String) -> Unit,
    onToggleChannel: (BlockedChannelEntity) -> Unit,
    onDeleteChannel: (BlockedChannelEntity) -> Unit,
    onSetBlockerToggles: (Boolean, Boolean, ChannelMode) -> Unit,
    onSetBlockHomeScreen: (Boolean) -> Unit,
    onSetAlwaysBlockSelectedApps: (Boolean) -> Unit,
    onAddSchedule: (String, String, Int, Int, Int, Boolean) -> Unit,
    onToggleSchedule: (ScheduleEntity) -> Unit,
    onDeleteSchedule: (ScheduleEntity) -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    var section by remember { mutableIntStateOf(0) } // 0=Lock, 1=Apps & Limits, 2=Blocklist
    var selectedMinutes by remember { mutableIntStateOf(25) }
    var strictMode by remember(prefs.defaultStrictMode) { mutableStateOf(prefs.defaultStrictMode) }
    var showUnlockDialog by remember { mutableStateOf(false) }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var limitTargetApp by remember { mutableStateOf<Pair<String, String>?>(null) }
    var appSearchQuery by remember { mutableStateOf("") }

    val timerActive = remainingFocusSeconds > 0L
    val stopwatchRunning = prefs.stopwatchRunning
    val stopwatchHasElapsed = elapsedStopwatchSeconds > 0L
    val rulesMap = remember(appRules) { appRules.associateBy { it.packageName } }
    val blockedAppsCount = remember(appRules) { appRules.count { it.isBlockedDuringFocus } }
    val enabledDomainsCount = remember(domains) { domains.count { it.enabled } }

    val isStopwatchTab = prefs.useStopwatchMode

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        ObsessOrange.copy(alpha = 0.09f),
                        ObsessPink.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    radius = 750f
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Mockup-style top bar: flame + Obsess + FOCUS LOCK on left, gear on right
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = ObsessOrange, modifier = Modifier.size(26.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Obsess",
                                style = MaterialTheme.typography.headlineLarge,
                                color = ObsessOrange,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = if (isStopwatchTab) "STOPWATCH FOCUS" else "FOCUS LOCK",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("focus_settings_shortcut")) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            if (!permissions.accessibilityEnabled) {
                item {
                    Surface(
                        onClick = { PermissionHelper.openAccessibilitySettings(context) },
                        shape = RoundedCornerShape(18.dp),
                        color = WarningAmber.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("focus_accessibility_prompt")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = WarningAmber)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Enable Accessibility Blocker to enforce app & website blocking.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Section pills (Focus / Apps / Blocklist)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactTabPill("Focus", section == 0, Modifier.weight(1f)) { section = 0 }
                    CompactTabPill("Apps ($blockedAppsCount)", section == 1, Modifier.weight(1f)) { section = 1 }
                    CompactTabPill("Blocklist", section == 2, Modifier.weight(1f)) { section = 2 }
                }
            }

            when (section) {
                0 -> {
                    // Timer | Stopwatch segmented switch!
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(4.dp)) {
                                ModeSegment(
                                    label = "Timer",
                                    selected = !isStopwatchTab,
                                    onClick = { onSetStopwatchMode(false) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("focus_mode_timer")
                                )
                                ModeSegment(
                                    label = "Stopwatch",
                                    selected = isStopwatchTab,
                                    onClick = { onSetStopwatchMode(true) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("focus_mode_stopwatch")
                                )
                            }
                        }
                    }

                    // Active status pill (matching mockup's glowing pink STRICT MODE ACTIVE pill)
                    if ((timerActive && prefs.activeFocusStrict) || stopwatchRunning) {
                        item {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.Transparent,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(ObsessGradientBrush)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (stopwatchRunning) Icons.Rounded.Timer else Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (stopwatchRunning) "OPEN FOCUS ACTIVE" else "STRICT MODE ACTIVE",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Hero glowing ring (Timer countdown OR Stopwatch count-up!)
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isStopwatchTab) {
                                StopwatchHeroRing(
                                    elapsedSeconds = elapsedStopwatchSeconds,
                                    isRunning = stopwatchRunning,
                                    reduceMotion = reduceMotion
                                )
                            } else {
                                val totalSecs = (prefs.activeFocusPlannedMinutes.coerceAtLeast(1) * 60L).toFloat()
                                val progress = if (timerActive) 1f - (remainingFocusSeconds / totalSecs) else 0.72f
                                AnimatedProgressRing(
                                    progress = progress,
                                    size = 246.dp,
                                    strokeWidth = 14.dp,
                                    reduceMotion = reduceMotion,
                                    showAmbientGlow = true
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        val mins = if (timerActive) remainingFocusSeconds / 60 else selectedMinutes.toLong()
                                        val secs = if (timerActive) remainingFocusSeconds % 60 else 0L
                                        Text(
                                            text = String.format(Locale.US, "%02d:%02d", mins, secs),
                                            fontSize = 48.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            style = MaterialTheme.typography.displayLarge
                                        )
                                        Text(
                                            text = if (timerActive) {
                                                if (prefs.activeFocusStrict) "REMAINING • STRICT LOCK" else "REMAINING • DEEP STUDY"
                                            } else {
                                                "READY • DEEP FOCUS"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Controls depending on Timer vs Stopwatch
                    if (isStopwatchTab) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (!stopwatchRunning && !stopwatchHasElapsed) {
                                    GradientButton(
                                        text = "Start Open Focus",
                                        leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White) },
                                        onClick = onStartStopwatch,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("stopwatch_start_button")
                                    )
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        GradientButton(
                                            text = if (stopwatchRunning) "Pause" else "Resume",
                                            leadingIcon = {
                                                Icon(
                                                    if (stopwatchRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                    contentDescription = null,
                                                    tint = Color.White
                                                )
                                            },
                                            onClick = { if (stopwatchRunning) onPauseStopwatch() else onStartStopwatch() },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("stopwatch_toggle_button")
                                        )
                                        Surface(
                                            onClick = onFinishStopwatch,
                                            shape = RoundedCornerShape(18.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                            border = BorderStroke(1.dp, FocusedGreen.copy(alpha = 0.55f)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(54.dp)
                                                .testTag("stopwatch_finish_button")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                Icon(Icons.Rounded.Check, contentDescription = null, tint = FocusedGreen)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Finish & Save", style = MaterialTheme.typography.titleMedium, color = FocusedGreen)
                                            }
                                        }
                                    }
                                    if (!stopwatchRunning && stopwatchHasElapsed) {
                                        TextButton(
                                            onClick = onResetStopwatch,
                                            modifier = Modifier
                                                .align(Alignment.CenterHorizontally)
                                                .testTag("stopwatch_reset_button")
                                        ) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Discard & Reset")
                                        }
                                    }
                                }
                                Text(
                                    text = "Focus freely with no countdown limit. Distracting apps stay blocked while running; sessions 1m+ save to Stats & Book.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    } else {
                        item {
                            if (!timerActive) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        listOf(15, 25, 45, 60, 90).forEach { m ->
                                            FilterChip(
                                                selected = selectedMinutes == m,
                                                onClick = { selectedMinutes = m },
                                                label = { Text("${m}m") },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Strict Mode", style = MaterialTheme.typography.titleMedium)
                                                Text(
                                                    "No early unlock until timer finishes.",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Switch(
                                                checked = strictMode,
                                                onCheckedChange = { strictMode = it },
                                                modifier = Modifier.testTag("strict_mode_switch")
                                            )
                                        }
                                    }
                                    GradientButton(
                                        text = "Start Focus Lock",
                                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color.White) },
                                        onClick = { onStartFocus(selectedMinutes, strictMode) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("start_focus_lock_button")
                                    )
                                }
                            } else if (!prefs.activeFocusStrict) {
                                // Mockup-style 30-Second Pause row
                                Surface(
                                    onClick = { showUnlockDialog = true },
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("unlock_focus_early_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.Pause, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("30-Second Pause", style = MaterialTheme.typography.titleMedium)
                                            Text("(Type Reason)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }

                    // Mockup-style "Blocking X distracting apps & websites" summary card
                    item {
                        val extras = buildList {
                            if (prefs.blockHomeScreen) add("Home Screen")
                            if (prefs.alwaysBlockSelectedApps) add("24/7")
                            if (prefs.blockShorts) add("Shorts")
                            if (prefs.blockReels) add("Reels")
                            add("Web")
                        }.joinToString(", ")

                        Surface(
                            onClick = { section = 1 },
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                1.dp,
                                if (prefs.blockHomeScreen || prefs.alwaysBlockSelectedApps) ObsessOrange.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Blocking $blockedAppsCount distracting app${if (blockedAppsCount == 1) "" else "s"} & $enabledDomainsCount website${if (enabledDomainsCount == 1) "" else "s"}",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "($extras) • Tap to customize",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (prefs.blockHomeScreen || prefs.alwaysBlockSelectedApps) ObsessOrange
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Mockup-style Emergency Red-bordered Card (always clickable to open phone dialer!)
                    item {
                        Surface(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:")))
                                }
                            },
                            shape = RoundedCornerShape(18.dp),
                            color = EmergencyRedBg,
                            border = BorderStroke(1.dp, EmergencyRedBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("focus_emergency_card")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Warning, contentDescription = "Emergency", tint = ObsessOrange)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "EMERGENCY: Calls and emergency contacts are NEVER blocked",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFFFD8D0)
                                )
                            }
                        }
                    }

                    // Study & Sleep Schedules
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Study & Sleep Schedules", style = MaterialTheme.typography.titleLarge)
                            TextButton(onClick = { showScheduleDialog = true }, modifier = Modifier.testTag("add_schedule_button")) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add")
                            }
                        }
                    }

                    if (schedules.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "No automatic schedules yet. Add a Study or Sleep lock window to block selected apps automatically.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(schedules, key = { it.id }) { schedule ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (schedule.type == "SLEEP") Icons.Rounded.Bedtime else Icons.Rounded.Schedule,
                                        contentDescription = schedule.type,
                                        tint = ObsessOrange
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(schedule.name, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "${DateKeys.formatMinutesOfDay(schedule.startMinutes)} – ${DateKeys.formatMinutesOfDay(schedule.endMinutes)}" +
                                                if (schedule.strictMode) " • Strict" else "",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(checked = schedule.enabled, onCheckedChange = { onToggleSchedule(schedule) })
                                    IconButton(onClick = { onDeleteSchedule(schedule) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete schedule")
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = if (prefs.alwaysBlockSelectedApps) ObsessOrange else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Block selected apps now (24/7)",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "Enforces selected apps immediately, even outside a timer or schedule.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = prefs.alwaysBlockSelectedApps,
                                        onCheckedChange = onSetAlwaysBlockSelectedApps,
                                        modifier = Modifier.testTag("always_block_selected_switch")
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Home,
                                        contentDescription = null,
                                        tint = if (prefs.blockHomeScreen) ObsessOrange else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Block Home Screen",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "Locks your phone launcher while Focus Lock, Stopwatch, Schedule, or 24/7 Block is active. Phone & Emergency Call stay accessible.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = prefs.blockHomeScreen,
                                        onCheckedChange = onSetBlockHomeScreen,
                                        modifier = Modifier.testTag("block_home_screen_switch")
                                    )
                                }
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = appSearchQuery,
                            onValueChange = { appSearchQuery = it },
                            placeholder = { Text("Search installed apps...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("apps_search_input")
                        )
                    }

                    val filteredApps = installedApps
                        .filter {
                            appSearchQuery.isBlank() ||
                                it.label.contains(appSearchQuery.trim(), ignoreCase = true) ||
                                it.packageName.contains(appSearchQuery.trim(), ignoreCase = true)
                        }
                        .sortedWith(
                            compareByDescending<InstalledAppInfo> { rulesMap[it.packageName]?.isBlockedDuringFocus == true }
                                .thenBy { it.isEmergencyExcluded }
                                .thenBy { it.label.lowercase() }
                        )

                    items(filteredApps, key = { it.packageName }) { app ->
                        val rule = rulesMap[app.packageName]
                        val isBlocked = rule?.isBlockedDuringFocus ?: false
                        val limitMins = rule?.dailyLimitMinutes ?: 0

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.label, style = MaterialTheme.typography.titleMedium)
                                    if (app.isEmergencyExcluded) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = FocusedGreen, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Never blocked (Emergency safe)", style = MaterialTheme.typography.labelSmall, color = FocusedGreen)
                                        }
                                    } else {
                                        Text(
                                            text = if (limitMins > 0) "Daily limit: ${limitMins}m" else "No daily limit",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (!app.isEmergencyExcluded) {
                                    TextButton(onClick = { limitTargetApp = app.packageName to app.label }) {
                                        Text(if (limitMins > 0) "${limitMins}m" else "Limit")
                                    }
                                    Switch(
                                        checked = isBlocked,
                                        onCheckedChange = { onToggleAppBlocked(app.packageName, app.label, it) }
                                    )
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Short-Form Video Blockers", style = MaterialTheme.typography.titleLarge)
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Block YouTube Shorts", style = MaterialTheme.typography.titleMedium)
                                        Text("Navigates back when Shorts opens", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(
                                        checked = prefs.blockShorts,
                                        onCheckedChange = { onSetBlockerToggles(it, prefs.blockReels, prefs.channelMode) },
                                        modifier = Modifier.testTag("block_shorts_switch")
                                    )
                                }
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Block Instagram Reels", style = MaterialTheme.typography.titleMedium)
                                        Text("Blocks Reels feed tab when active", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(
                                        checked = prefs.blockReels,
                                        onCheckedChange = { onSetBlockerToggles(prefs.blockShorts, it, prefs.channelMode) },
                                        modifier = Modifier.testTag("block_reels_switch")
                                    )
                                }
                            }
                        }
                    }
                    item {
                        DomainBlockerCard(domains, onAddDomain, onToggleDomain, onDeleteDomain)
                    }
                    item {
                        YouTubeChannelCard(
                            mode = prefs.channelMode,
                            channels = channels,
                            onModeChange = { onSetBlockerToggles(prefs.blockShorts, prefs.blockReels, it) },
                            onAddChannel = onAddChannel,
                            onToggle = onToggleChannel,
                            onDelete = onDeleteChannel
                        )
                    }
                }
            }
        }
    }

    if (showUnlockDialog) {
        EarlyUnlockDialog(
            onDismiss = { showUnlockDialog = false },
            onConfirmUnlock = { reason ->
                onUnlockEarly(reason)
                showUnlockDialog = false
            }
        )
    }

    if (showScheduleDialog) {
        AddScheduleDialog(
            onDismiss = { showScheduleDialog = false },
            onSave = { name, type, startMins, endMins, strict ->
                onAddSchedule(name, type, startMins, endMins, 0b1111111, strict)
                showScheduleDialog = false
            }
        )
    }

    limitTargetApp?.let { (pkg, label) ->
        DailyLimitDialog(
            appLabel = label,
            initialMinutes = rulesMap[pkg]?.dailyLimitMinutes ?: 0,
            onDismiss = { limitTargetApp = null },
            onSave = { mins ->
                onSetAppDailyLimit(pkg, label, mins)
                limitTargetApp = null
            }
        )
    }
}

@Composable
private fun StopwatchHeroRing(
    elapsedSeconds: Long,
    isRunning: Boolean,
    reduceMotion: Boolean
) {
    val sweepRotation = if (isRunning && !reduceMotion) {
        val inf = rememberInfiniteTransition(label = "stopwatch_sweep")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(60_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "stopwatch_angle"
        ).value
    } else {
        ((elapsedSeconds % 60L) / 60f) * 360f
    }

    val hours = elapsedSeconds / 3600L
    val mins = (elapsedSeconds % 3600L) / 60L
    val secs = elapsedSeconds % 60L
    val display = if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    Box(modifier = Modifier.size(246.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 14.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ObsessOrange.copy(alpha = if (isRunning) 0.24f else 0.1f),
                        ObsessPink.copy(alpha = if (isRunning) 0.08f else 0.02f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.minDimension * 0.62f
                )
            )
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            val arcSweep = if (isRunning) 110f else if (elapsedSeconds > 0L) ((elapsedSeconds % 60L) / 60f * 360f).coerceAtLeast(18f) else 36f
            val arcStart = if (isRunning) sweepRotation - 90f else -90f
            drawArc(
                brush = Brush.linearGradient(colors = listOf(ObsessOrange, ObsessCoral, ObsessPink)),
                startAngle = arcStart,
                sweepAngle = arcSweep,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = display,
                fontSize = if (hours > 0L) 38.sp else 48.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.displayLarge
            )
            Text(
                text = when {
                    isRunning -> "ELAPSED • OPEN FOCUS"
                    elapsedSeconds > 0L -> "PAUSED"
                    else -> "READY • NO TIME LIMIT"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (isRunning) ObsessOrange else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CompactTabPill(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) ObsessOrange.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (selected) ObsessOrange.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.height(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) ObsessOrange else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ModeSegment(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .then(
                if (selected) Modifier.background(ObsessGradientBrush)
                else Modifier.background(Color.Transparent)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DomainBlockerCard(
    domains: List<BlockedDomainEntity>,
    onAddDomain: (String) -> Unit,
    onToggle: (BlockedDomainEntity) -> Unit,
    onDelete: (BlockedDomainEntity) -> Unit
) {
    var input by remember { mutableStateOf("") }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Distracting Websites", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Read from Chrome, Firefox, Edge, Brave, and Samsung Internet URL bars locally on-device.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("reddit.com") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("domain_input")
                )
                IconButton(
                    onClick = {
                        onAddDomain(input)
                        input = ""
                    },
                    modifier = Modifier.testTag("add_domain_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add domain", tint = ObsessOrange)
                }
            }
            domains.forEach { d ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Block, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(d.domain, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Switch(checked = d.enabled, onCheckedChange = { onToggle(d) })
                    IconButton(onClick = { onDelete(d) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove domain")
                    }
                }
            }
        }
    }
}

@Composable
private fun YouTubeChannelCard(
    mode: ChannelMode,
    channels: List<BlockedChannelEntity>,
    onModeChange: (ChannelMode) -> Unit,
    onAddChannel: (String) -> Unit,
    onToggle: (BlockedChannelEntity) -> Unit,
    onDelete: (BlockedChannelEntity) -> Unit
) {
    var input by remember { mutableStateOf("") }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("YouTube Channels", style = MaterialTheme.typography.titleLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FilterChip(
                    selected = mode == ChannelMode.BLOCK_LIST,
                    onClick = { onModeChange(ChannelMode.BLOCK_LIST) },
                    label = { Text("Block listed") },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = mode == ChannelMode.ALLOW_ONLY,
                    onClick = { onModeChange(ChannelMode.ALLOW_ONLY) },
                    label = { Text("Allow only listed") },
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = if (mode == ChannelMode.ALLOW_ONLY) {
                    "Only channels below can play on YouTube watch screens. YouTube UI updates may affect node detection."
                } else {
                    "Videos matching blocked channel names/handles will be paused."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Channel name or @handle") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("channel_input")
                )
                IconButton(
                    onClick = {
                        onAddChannel(input)
                        input = ""
                    },
                    modifier = Modifier.testTag("add_channel_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add channel", tint = ObsessOrange)
                }
            }
            channels.forEach { c ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(c.channelName, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Switch(checked = c.enabled, onCheckedChange = { onToggle(c) })
                    IconButton(onClick = { onDelete(c) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove channel")
                    }
                }
            }
        }
    }
}

@Composable
private fun EarlyUnlockDialog(onDismiss: () -> Unit, onConfirmUnlock: (String) -> Unit) {
    var secondsLeft by remember { mutableIntStateOf(30) }
    var reason by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pause & Reflect") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    if (secondsLeft > 0) "Wait ${secondsLeft}s before unlocking." else "Write your honest reason to unlock Focus Lock early.",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Why are you unlocking?") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("unlock_reason_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirmUnlock(reason) },
                enabled = secondsLeft == 0 && reason.trim().length >= 5,
                modifier = Modifier.testTag("confirm_unlock_button")
            ) { Text(if (secondsLeft > 0) "Wait ${secondsLeft}s" else "Unlock") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Stay Focused") } }
    )
}

@Composable
private fun AddScheduleDialog(onDismiss: () -> Unit, onSave: (String, String, Int, Int, Boolean) -> Unit) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("STUDY") }
    var startHour by remember { mutableStateOf("22") }
    var endHour by remember { mutableStateOf("6") }
    var strict by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Schedule") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Schedule name") }, placeholder = { Text(if (type == "SLEEP") "Sleep Lock" else "Deep Study") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = type == "STUDY", onClick = { type = "STUDY" }, label = { Text("Study") })
                    FilterChip(selected = type == "SLEEP", onClick = { type = "SLEEP" }, label = { Text("Sleep") })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = startHour, onValueChange = { startHour = it.filter(Char::isDigit).take(2) }, label = { Text("Start hr (0-23)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = endHour, onValueChange = { endHour = it.filter(Char::isDigit).take(2) }, label = { Text("End hr (0-23)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Strict mode", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = strict, onCheckedChange = { strict = it })
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(name, type, (startHour.toIntOrNull() ?: 9).coerceIn(0, 23) * 60, (endHour.toIntOrNull() ?: 17).coerceIn(0, 23) * 60, strict)
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun DailyLimitDialog(appLabel: String, initialMinutes: Int, onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    var minutesText by remember { mutableStateOf(if (initialMinutes > 0) initialMinutes.toString() else "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Daily limit • $appLabel") },
        text = {
            OutlinedTextField(value = minutesText, onValueChange = { minutesText = it.filter(Char::isDigit).take(3) }, label = { Text("Minutes per day (0 = unlimited)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        },
        confirmButton = { TextButton(onClick = { onSave(minutesText.toIntOrNull() ?: 0) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
