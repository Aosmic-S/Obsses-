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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.blocking.PermissionHelper
import com.example.data.model.PermissionStatus
import com.example.ui.components.GradientButton
import com.example.ui.theme.FocusedGreen
import com.example.ui.theme.ObsessGradientBrush
import com.example.ui.theme.ObsessOrange

@Composable
fun OnboardingScreen(
    permissions: PermissionStatus,
    initialName: String = "",
    onSaveName: (String) -> Unit,
    onRefreshPermissions: () -> Unit,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    var step by remember { mutableIntStateOf(0) } // 0=welcome+name, 1=usage, 2=accessibility, 3=notifications, 4=camera
    var nameInput by remember(initialName) { mutableStateOf(initialName) }
    var deniedNote by remember { mutableStateOf<String?>(null) }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        deniedNote = if (granted) null else "Notifications skipped. Evening nudges and Sunday Reports will stay quiet until enabled in Settings."
        onRefreshPermissions()
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        deniedNote = if (granted) null else "Camera skipped. You can grant it later before capturing your daily photo proof."
        onRefreshPermissions()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top step indicator
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                repeat(5) { idx ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .then(
                                if (idx <= step) Modifier.background(ObsessGradientBrush)
                                else Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            )
                    )
                }
            }

            // Body content for each permission screen
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (step) {
                    0 -> {
                        PermissionStepBody(
                            icon = Icons.Rounded.LocalFireDepartment,
                            eyebrow = "OBSESS FOCUS SYSTEM",
                            title = "Turn discipline into visible proof.",
                            description = "Plan your daily tasks, lock distractions, capture in-app photo proof, and fill Book #2027 one page at a time.",
                            disclosure = "Works 100% offline. No account required. Your data stays on your phone unless you enable optional encrypted cloud backup.",
                            isGranted = false,
                            grantedLabel = ""
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { if (it.length <= 40) nameInput = it },
                            label = { Text("What should we call you?") },
                            placeholder = { Text("Enter your name") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = ObsessOrange
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Done
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_name_input")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                1 -> PermissionStepBody(
                    icon = Icons.Rounded.BarChart,
                    eyebrow = "PERMISSION 1 OF 4",
                    title = "Usage Access",
                    description = "Reads daily per-app foreground time so Obsess can enforce daily app limits and calculate your real Focus Score.",
                    disclosure = "Privacy: Usage totals stay strictly on your device. Obsess never reads message contents, passwords, or keystrokes.",
                    isGranted = permissions.usageAccess,
                    grantedLabel = "Usage Access enabled"
                )

                2 -> PermissionStepBody(
                    icon = Icons.Rounded.AccessibilityNew,
                    eyebrow = "PERMISSION 2 OF 4",
                    title = "Accessibility Service",
                    description = "Detects when you open a blocked app, distracting website, YouTube Shorts, Instagram Reels, or restricted channel so Focus Lock can step in.",
                    disclosure = "Privacy & Safety: Processed 100% locally on your phone. Zero browsing data leaves your device. Phone calls, emergency dialers, and emergency contacts are never blocked.",
                    isGranted = permissions.accessibilityEnabled,
                    grantedLabel = "Accessibility Blocker enabled"
                )

                3 -> PermissionStepBody(
                    icon = Icons.Rounded.NotificationsActive,
                    eyebrow = "PERMISSION 3 OF 4",
                    title = "Notifications",
                    description = "Sends your editable evening nudge when tasks are still pending and your Sunday Report every week at 8:00 PM.",
                    disclosure = "Privacy: Notifications are scheduled locally with AlarmManager. No tracking or marketing pushes.",
                    isGranted = permissions.notificationsGranted,
                    grantedLabel = "Notifications allowed"
                )

                4 -> PermissionStepBody(
                    icon = Icons.Rounded.CameraAlt,
                    eyebrow = "PERMISSION 4 OF 4",
                    title = "Camera Proof",
                    description = "When all of today's tasks are done, capture a live in-app photo proof (no gallery uploads) to count your streak day and add a page to Book #2027.",
                    disclosure = "Privacy: Photos are saved in Obsess's private app storage. Never shared or uploaded unless you enable encrypted cloud backup.",
                    isGranted = permissions.cameraGranted,
                    grantedLabel = "Camera allowed"
                )
                }
            }

            // Footer actions
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (deniedNote != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Text(
                            text = deniedNote!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                when (step) {
                    0 -> {
                        GradientButton(
                            text = "Start Setup",
                            onClick = {
                                deniedNote = null
                                val trimmed = nameInput.trim()
                                if (trimmed.isNotEmpty()) {
                                    onSaveName(trimmed)
                                }
                                step = 1
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_start_button")
                        )
                    }

                    1 -> {
                        GradientButton(
                            text = if (permissions.usageAccess) "Continue" else "Grant Usage Access",
                            onClick = {
                                deniedNote = null
                                if (permissions.usageAccess) step = 2
                                else PermissionHelper.openUsageAccessSettings(context)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_usage_button")
                        )
                        TextButton(
                            onClick = {
                                deniedNote = null
                                onRefreshPermissions()
                                step = 2
                            },
                            modifier = Modifier.testTag("onboarding_usage_skip")
                        ) {
                            Text(if (permissions.usageAccess) "Next step" else "Skip for now")
                        }
                    }

                    2 -> {
                        GradientButton(
                            text = if (permissions.accessibilityEnabled) "Continue" else "Enable Accessibility",
                            onClick = {
                                deniedNote = null
                                if (permissions.accessibilityEnabled) step = 3
                                else PermissionHelper.openAccessibilitySettings(context)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_accessibility_button")
                        )
                        TextButton(
                            onClick = {
                                deniedNote = null
                                onRefreshPermissions()
                                step = 3
                            },
                            modifier = Modifier.testTag("onboarding_accessibility_skip")
                        ) {
                            Text(if (permissions.accessibilityEnabled) "Next step" else "Skip for now")
                        }
                    }

                    3 -> {
                        GradientButton(
                            text = if (permissions.notificationsGranted) "Continue" else "Allow Notifications",
                            onClick = {
                                deniedNote = null
                                if (permissions.notificationsGranted) {
                                    step = 4
                                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    PermissionHelper.openAppNotificationSettings(context)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_notifications_button")
                        )
                        TextButton(
                            onClick = {
                                deniedNote = null
                                step = 4
                            },
                            modifier = Modifier.testTag("onboarding_notifications_skip")
                        ) {
                            Text(if (permissions.notificationsGranted) "Next step" else "Skip for now")
                        }
                    }

                    4 -> {
                        GradientButton(
                            text = if (permissions.cameraGranted) "Enter Obsess" else "Allow Camera",
                            onClick = {
                                if (permissions.cameraGranted) {
                                    onFinish()
                                } else {
                                    cameraLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_camera_button")
                        )
                        TextButton(
                            onClick = onFinish,
                            modifier = Modifier.testTag("onboarding_finish_button")
                        ) {
                            Text(if (permissions.cameraGranted) "Done" else "Continue without camera")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionStepBody(
    icon: ImageVector,
    eyebrow: String,
    title: String,
    description: String,
    disclosure: String,
    isGranted: Boolean,
    grantedLabel: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(92.dp)
                .clip(CircleShape)
                .background(ObsessGradientBrush),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isGranted) Icons.Rounded.CheckCircle else icon,
                contentDescription = title,
                tint = Color.White,
                modifier = Modifier.size(44.dp)
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = eyebrow,
            style = MaterialTheme.typography.labelSmall,
            color = ObsessOrange
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (isGranted) {
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = FocusedGreen.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, FocusedGreen.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = FocusedGreen, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(grantedLabel, style = MaterialTheme.typography.labelLarge, color = FocusedGreen)
                }
            }
        }
        Spacer(modifier = Modifier.height(22.dp))
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Rounded.PrivacyTip,
                    contentDescription = "Privacy disclosure",
                    tint = ObsessOrange,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = disclosure,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
