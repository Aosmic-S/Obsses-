package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MotionPhotosOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.blocking.PermissionHelper
import com.example.data.cloud.CloudBackupSummary
import com.example.data.model.DateKeys
import com.example.data.model.PermissionStatus
import com.example.data.model.StreakSummary
import com.example.data.model.UserPreferences
import com.example.ui.CloudBackupState
import com.example.ui.components.AskNameDialog
import com.example.ui.components.GradientButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.DistractedRose
import com.example.ui.theme.EmergencyRedBg
import com.example.ui.theme.EmergencyRedBorder
import com.example.ui.theme.FocusedGreen
import com.example.ui.theme.FreezeIce
import com.example.ui.theme.ObsessGradientBrush
import com.example.ui.theme.ObsessOrange
import com.google.firebase.auth.FirebaseUser

@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    permissions: PermissionStatus,
    streak: StreakSummary,
    blockedAppsCount: Int,
    blockedDomainsCount: Int,
    currentUser: FirebaseUser?,
    cloudMetadata: CloudBackupSummary?,
    cloudState: CloudBackupState,
    onRefreshPermissions: () -> Unit,
    onSetUserName: (String) -> Unit,
    onSetDefaultStrictMode: (Boolean) -> Unit,
    onManageBlocklist: () -> Unit,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetReduceMotion: (Boolean) -> Unit,
    onSetReminder: (Boolean, Int, Int) -> Unit,
    onSetSundayReport: (Boolean) -> Unit,
    onGoogleSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onSyncBackup: (String) -> Unit,
    onRestoreBackup: (String) -> Unit,
    onClearCloudMessage: () -> Unit
) {
    val context = LocalContext.current
    var showReminderDialog by remember { mutableStateOf(false) }
    var showNameDialog by remember { mutableStateOf(false) }
    var passphraseDialogMode by remember { mutableStateOf<String?>(null) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onRefreshPermissions() }
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onRefreshPermissions() }

    val orangeSwitchColors = SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = ObsessOrange,
        uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
        uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        uncheckedBorderColor = MaterialTheme.colorScheme.outlineVariant
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header matching mockup
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                    color = ObsessOrange
                )
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        // Profile / Name card
        item {
            Surface(
                onClick = { showNameDialog = true },
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_name_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsessOrange.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = "Your name",
                            tint = ObsessOrange,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (prefs.userName.isNotBlank()) prefs.userName else "Add your name",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (prefs.userName.isNotBlank()) "Tap to change your display name"
                            else "Personalize your daily greeting",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = if (prefs.userName.isNotBlank()) "Edit" else "Set",
                        style = MaterialTheme.typography.labelLarge,
                        color = ObsessOrange
                    )
                }
            }
        }

        // Strict Mode Configuration Card matching mockup
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = ObsessOrange,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "STRICT MODE CONFIGURATION",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ObsessOrange,
                            letterSpacing = 0.8.sp
                        )
                    }

                    // Active orange highlight row for Default Strict Mode
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (prefs.defaultStrictMode) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .then(
                                if (prefs.defaultStrictMode) Modifier.background(ObsessGradientBrush)
                                else Modifier
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = if (prefs.defaultStrictMode) Color.White else ObsessOrange,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (prefs.defaultStrictMode) "STRICT MODE DEFAULT ON" else "Strict Mode by Default",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (prefs.defaultStrictMode) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Disables early unlock during new timers",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (prefs.defaultStrictMode) Color.White.copy(alpha = 0.86f)
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = prefs.defaultStrictMode,
                                onCheckedChange = onSetDefaultStrictMode,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ObsessOrange,
                                    checkedTrackColor = Color.White,
                                    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainer
                                ),
                                modifier = Modifier.testTag("settings_default_strict_switch")
                            )
                        }
                    }

                    // Emergency Contact Bypass (permanently ON for safety)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = EmergencyRedBg,
                        border = BorderStroke(1.dp, EmergencyRedBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhoneInTalk,
                                contentDescription = null,
                                tint = ObsessOrange,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Emergency Contact Bypass",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Calls & emergency dialers are NEVER blocked",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(text = "ALWAYS ON", active = true, activeColor = FocusedGreen)
                        }
                    }
                }
            }
        }

        // Blocked Apps & Websites summary card matching mockup
        item {
            Surface(
                onClick = onManageBlocklist,
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_manage_blocklist_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Blocked Apps & Websites",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MiniBlockerBadge(Icons.Rounded.Block, blockedAppsCount > 0)
                            MiniBlockerBadge(Icons.Rounded.Language, blockedDomainsCount > 0)
                            MiniBlockerBadge(Icons.Rounded.PlayCircle, prefs.blockShorts)
                            MiniBlockerBadge(Icons.Rounded.Videocam, prefs.blockReels)
                        }
                        val extraFlags = buildList {
                            if (prefs.blockHomeScreen) add("Home Locked")
                            if (prefs.alwaysBlockSelectedApps) add("24/7 Active")
                        }.joinToString(" • ")
                        Text(
                            text = "$blockedAppsCount Apps & $blockedDomainsCount Websites Blocked" +
                                if (extraFlags.isNotBlank()) " • $extraFlags" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (extraFlags.isNotBlank()) ObsessOrange else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Manage blocklist",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Focus Lock Settings card matching mockup
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Focus Lock Settings",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, tint = ObsessOrange, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("30-Second Pause", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = "Reason required to unlock non-strict timers early",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(text = "ACTIVE", active = true, activeColor = ObsessOrange)
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AcUnit,
                            contentDescription = null,
                            tint = if (streak.freezeAvailableThisWeek) FreezeIce else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Streak Freeze Available (${if (streak.freezeAvailableThisWeek) 1 else 0})",
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = "1 free non-stackable freeze used automatically per week",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = ObsessOrange, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Notifications & Reminders", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = "Daily nudge at ${DateKeys.formatMinutesOfDay(prefs.reminderHour * 60 + prefs.reminderMinute)} if pending",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = { showReminderDialog = true },
                            modifier = Modifier.testTag("edit_reminder_time_button")
                        ) {
                            Text("Edit", color = ObsessOrange)
                        }
                        Switch(
                            checked = prefs.reminderEnabled,
                            onCheckedChange = { onSetReminder(it, prefs.reminderHour, prefs.reminderMinute) },
                            colors = orangeSwitchColors
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = ObsessOrange, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Sunday Report (8:00 PM)", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = "Weekly recap updating live until midnight",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = prefs.sundayReportEnabled,
                            onCheckedChange = onSetSundayReport,
                            colors = orangeSwitchColors
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = ObsessOrange, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Dark theme", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = "Obsidian charcoal with orange-to-pink glow",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = prefs.darkTheme,
                            onCheckedChange = onSetDarkTheme,
                            colors = orangeSwitchColors,
                            modifier = Modifier.testTag("theme_dark_switch")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.MotionPhotosOff, contentDescription = null, tint = ObsessOrange, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Reduce motion", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = "Minimizes confetti, flame pulse & flip animations",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = prefs.reduceMotionOverride,
                            onCheckedChange = onSetReduceMotion,
                            colors = orangeSwitchColors,
                            modifier = Modifier.testTag("reduce_motion_switch")
                        )
                    }
                }
            }
        }

        // Permissions Health
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Permissions",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    PermissionRow("Usage Access", Icons.Rounded.BarChart, permissions.usageAccess) {
                        PermissionHelper.openUsageAccessSettings(context)
                    }
                    PermissionRow("Accessibility Blocker", Icons.Rounded.AccessibilityNew, permissions.accessibilityEnabled) {
                        PermissionHelper.openAccessibilitySettings(context)
                    }
                    PermissionRow("Notifications", Icons.Rounded.NotificationsActive, permissions.notificationsGranted) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            PermissionHelper.openAppNotificationSettings(context)
                        }
                    }
                    PermissionRow("Camera Proof", Icons.Rounded.CameraAlt, permissions.cameraGranted) {
                        cameraLauncher.launch(Manifest.permission.CAMERA)
                    }
                }
            }
        }

        // Optional Encrypted Cloud Backup
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (currentUser != null) Icons.Rounded.CloudDone else Icons.Rounded.CloudSync,
                            contentDescription = null,
                            tint = if (currentUser != null) FocusedGreen else ObsessOrange
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Account & Cloud Backup",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    Text(
                        text = "Optional. Obsess works fully offline. Sign in with Google to sync tasks, streaks, rules, and proof photos encrypted with AES-256-GCM using your passphrase.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (cloudState is CloudBackupState.Working) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = ObsessOrange)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Encrypting & syncing...", style = MaterialTheme.typography.bodyMedium)
                        }
                    } else if (cloudState is CloudBackupState.Success) {
                        StatusPill(text = cloudState.message, active = true, activeColor = FocusedGreen)
                    } else if (cloudState is CloudBackupState.Error) {
                        StatusPill(text = cloudState.message, active = true, activeColor = DistractedRose)
                    }

                    if (currentUser == null) {
                        GradientButton(
                            text = "Sign in with Google",
                            onClick = {
                                onClearCloudMessage()
                                onGoogleSignIn()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_google_signin_button")
                        )
                    } else {
                        Text(
                            text = "Signed in: ${currentUser.email ?: currentUser.displayName ?: "Google User"}",
                            style = MaterialTheme.typography.labelLarge,
                            color = FocusedGreen
                        )
                        if (cloudMetadata != null) {
                            Text(
                                text = "Cloud snapshot: ${cloudMetadata.taskCount} tasks • ${cloudMetadata.photoCount} photos • Streak ${cloudMetadata.currentStreak}d",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (prefs.lastBackupSummary.isNotBlank()) {
                            Text(
                                text = "Last: ${prefs.lastBackupSummary}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            GradientButton(
                                text = "Backup Now",
                                onClick = { passphraseDialogMode = "SYNC" },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("cloud_backup_now_button")
                            )
                            OutlinedButton(
                                onClick = { passphraseDialogMode = "RESTORE" },
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .testTag("cloud_restore_button")
                            ) {
                                Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Restore")
                            }
                        }
                        TextButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("settings_sign_out_button")
                        ) {
                            Text("Sign out", color = ObsessOrange)
                        }
                    }
                }
            }
        }
    }

    if (showReminderDialog) {
        ReminderTimeDialog(
            initialHour = prefs.reminderHour,
            initialMinute = prefs.reminderMinute,
            onDismiss = { showReminderDialog = false },
            onSave = { h, m ->
                onSetReminder(prefs.reminderEnabled, h, m)
                showReminderDialog = false
            }
        )
    }

    passphraseDialogMode?.let { mode ->
        PassphraseDialog(
            isRestore = mode == "RESTORE",
            onDismiss = { passphraseDialogMode = null },
            onConfirm = { pass ->
                passphraseDialogMode = null
                if (mode == "SYNC") onSyncBackup(pass) else onRestoreBackup(pass)
            }
        )
    }

    if (showNameDialog) {
        AskNameDialog(
            initialName = prefs.userName,
            onDismiss = { showNameDialog = false },
            onSave = { updated ->
                onSetUserName(updated)
                showNameDialog = false
            }
        )
    }
}

@Composable
private fun MiniBlockerBadge(icon: ImageVector, active: Boolean) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(
                if (active) ObsessOrange.copy(alpha = 0.18f)
                else MaterialTheme.colorScheme.surfaceContainerHigh
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) ObsessOrange else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(17.dp)
        )
    }
}

@Composable
private fun PermissionRow(
    title: String,
    icon: ImageVector,
    granted: Boolean,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (granted) FocusedGreen else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        if (granted) {
            StatusPill(text = "Granted", active = true, activeColor = FocusedGreen)
        } else {
            TextButton(onClick = onAction) { Text("Grant", color = ObsessOrange) }
        }
    }
}

@Composable
private fun ReminderTimeDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onSave: (Int, Int) -> Unit
) {
    var hourText by remember { mutableStateOf(initialHour.toString()) }
    var minuteText by remember { mutableStateOf(initialMinute.toString().padStart(2, '0')) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Evening reminder time") },
        text = {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = hourText,
                    onValueChange = { hourText = it.filter(Char::isDigit).take(2) },
                    label = { Text("Hour (0-23)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = minuteText,
                    onValueChange = { minuteText = it.filter(Char::isDigit).take(2) },
                    label = { Text("Min (0-59)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(
                    (hourText.toIntOrNull() ?: 20).coerceIn(0, 23),
                    (minuteText.toIntOrNull() ?: 0).coerceIn(0, 59)
                )
            }) { Text("Save", color = ObsessOrange) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun PassphraseDialog(
    isRestore: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var pass by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isRestore) "Decrypt & Restore" else "Encrypt & Backup") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isRestore) {
                        "Enter the passphrase used when you created your encrypted backup."
                    } else {
                        "Choose a passphrase (min 6 chars). Obsess encrypts your data locally before uploading — keep it safe."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = pass,
                    onValueChange = { pass = it },
                    label = { Text("Encryption passphrase") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("backup_passphrase_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(pass) },
                enabled = pass.length >= 6,
                modifier = Modifier.testTag("backup_passphrase_confirm")
            ) {
                Text(if (isRestore) "Restore" else "Sync", color = ObsessOrange)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
