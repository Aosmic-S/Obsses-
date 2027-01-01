package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.DailyEntryEntity
import com.example.data.model.DateKeys
import com.example.data.model.RepeatRule
import com.example.data.model.ScreenTimeSummary
import com.example.data.model.StreakSummary
import com.example.data.model.TaskEntity
import com.example.ui.components.AnimatedProgressRing
import com.example.ui.components.AnimatedTaskCheck
import com.example.ui.components.rankColor
import com.example.ui.theme.FocusedGreen
import com.example.ui.theme.ObsessGradientBrush
import com.example.ui.theme.ObsessOrange
import com.example.ui.theme.ObsessPink
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    todayKey: String,
    tasks: List<TaskEntity>,
    allEntries: List<DailyEntryEntity>,
    todayEntry: DailyEntryEntity?,
    streak: StreakSummary,
    screenTime: ScreenTimeSummary,
    reduceMotion: Boolean,
    userName: String = "",
    onAddTask: (String, String, RepeatRule) -> Unit,
    onEditTask: (TaskEntity, String, String, RepeatRule) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    onMoveTask: (Int, Int) -> Unit,
    onOpenCameraProof: () -> Unit,
    onOpenBook: () -> Unit,
    onOpenNotifications: () -> Unit
) {
    var showTaskDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }

    val completedCount = tasks.count { it.completed }
    val totalCount = tasks.size
    val allDone = totalCount > 0 && completedCount == totalCount
    val hasProofPhoto = !todayEntry?.photoPath.isNullOrBlank() && File(todayEntry!!.photoPath!!).exists()
    val taskProgress = if (totalCount == 0) 0f else completedCount.toFloat() / totalCount.toFloat()
    val focusScore = screenTime.focusScore
    val ringProgress = if (focusScore != null) focusScore / 100f else taskProgress

    val weekKeys = remember(todayKey) { DateKeys.currentWeekDateKeys(todayKey) }
    val entryMap = remember(allEntries) { allEntries.associateBy { it.dateKey } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        ObsessOrange.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    radius = 700f
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Mockup-style top bar: flame + Obsess + date on left, bell on right
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = ObsessOrange,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Obsess",
                                style = MaterialTheme.typography.headlineLarge,
                                color = ObsessOrange,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = if (userName.isNotBlank()) "Hey, $userName • ${DateKeys.display(todayKey)}"
                            else "Today • ${DateKeys.display(todayKey)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("today_notifications_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsNone,
                            contentDescription = "Reminders & Reports",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Sleek streak bar with 7 glowing mini pill segments
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = "Streak",
                                tint = ObsessOrange,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${streak.currentStreak} Day${if (streak.currentStreak == 1) "" else "s"}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = " • ${streak.currentRank.label.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = rankColor(streak.currentRank)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            weekKeys.forEach { key ->
                                val e = entryMap[key]
                                val qualified = e != null && e.totalCount > 0 &&
                                    e.completedCount >= e.totalCount && !e.photoPath.isNullOrBlank()
                                Box(
                                    modifier = Modifier
                                        .width(8.dp)
                                        .height(18.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .then(
                                            if (qualified) Modifier.background(
                                                Brush.verticalGradient(listOf(ObsessOrange, ObsessPink))
                                            )
                                            else Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        )
                                )
                            }
                        }
                    }
                }
            }

            // Focus Score / Progress hero card (matching mockup 88% ring card)
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedProgressRing(
                            progress = ringProgress,
                            size = 94.dp,
                            strokeWidth = 10.dp,
                            reduceMotion = reduceMotion,
                            showAmbientGlow = true
                        ) {
                            Text(
                                text = if (focusScore != null) "$focusScore%" else "${(taskProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (focusScore != null) "$focusScore%" else "No data",
                                style = MaterialTheme.typography.displayMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Focus Score",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (focusScore != null) {
                                    "${screenTime.focusedMinutes}m focused • ${screenTime.distractedMinutes}m distracted"
                                } else {
                                    "Tasks: $completedCount of $totalCount done today"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (focusScore != null && focusScore >= 70) FocusedGreen
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Single grouped Today's Tasks card matching the reference mockup
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Today's Tasks",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = ObsessOrange
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "($completedCount of $totalCount done)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = {
                                    editingTask = null
                                    showTaskDialog = true
                                },
                                modifier = Modifier.testTag("add_task_fab")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(2.dp))
                                Text("Add")
                            }
                        }

                        if (tasks.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "No tasks added for today",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Days with no tasks count as missed. Tap Add to plan today.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            tasks.forEachIndexed { index, task ->
                                val repeat = RepeatRule.entries.firstOrNull { it.name == task.repeatRule } ?: RepeatRule.NONE
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            editingTask = task
                                            showTaskDialog = true
                                        }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                        .testTag("task_item_card_${task.id}"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AnimatedTaskCheck(
                                        checked = task.completed,
                                        reduceMotion = reduceMotion,
                                        onToggle = { onToggleTask(task) }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = task.title,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = if (task.completed) MaterialTheme.colorScheme.onSurface
                                            else MaterialTheme.colorScheme.onSurface,
                                            textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (repeat != RepeatRule.NONE || task.notes.isNotBlank()) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                if (repeat != RepeatRule.NONE) {
                                                    Icon(
                                                        Icons.Rounded.Repeat,
                                                        contentDescription = "Repeats",
                                                        tint = ObsessOrange,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Text(
                                                        text = repeat.label,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = ObsessOrange
                                                    )
                                                }
                                                if (repeat != RepeatRule.NONE && task.notes.isNotBlank()) {
                                                    Text(" • ", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                                                }
                                                if (task.notes.isNotBlank()) {
                                                    Text(
                                                        text = task.notes,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (tasks.size > 1) {
                                        IconButton(
                                            onClick = { onMoveTask(index, index - 1) },
                                            enabled = index > 0,
                                            modifier = Modifier.testTag("task_move_up_${task.id}")
                                        ) {
                                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(
                                            onClick = { onMoveTask(index, index + 1) },
                                            enabled = index < tasks.lastIndex,
                                            modifier = Modifier.testTag("task_move_down_${task.id}")
                                        ) {
                                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                                if (index < tasks.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                    )
                                }
                            }
                        }

                        // Final row: Take Photo Proof status
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = allDone || hasProofPhoto) {
                                    if (hasProofPhoto) onOpenBook() else onOpenCameraProof()
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (hasProofPhoto) Icons.Rounded.CheckCircle else Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                tint = when {
                                    hasProofPhoto -> FocusedGreen
                                    allDone -> ObsessOrange
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = when {
                                    hasProofPhoto -> "Take Photo Proof (Locked In)"
                                    allDone -> "Take Photo Proof (Ready!)"
                                    else -> "Take Photo Proof (Pending)"
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = when {
                                    hasProofPhoto -> FocusedGreen
                                    allDone -> ObsessOrange
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }

            // Bottom PHOTO PROOF REQUIRED / Preview card matching reference mockup
            item {
                if (hasProofPhoto) {
                    Surface(
                        onClick = onOpenBook,
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, FocusedGreen.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("today_proof_preview_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = File(todayEntry!!.photoPath!!),
                                contentDescription = "Today's proof photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "PROOF SECURED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FocusedGreen
                                )
                                Text(
                                    text = "Saved to Book #${DateKeys.yearOf(todayKey)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            TextButton(onClick = onOpenCameraProof, modifier = Modifier.testTag("retake_photo_button")) {
                                Text("Retake")
                            }
                        }
                    }
                } else {
                    val remaining = (totalCount - completedCount).coerceAtLeast(0)
                    Surface(
                        onClick = { if (allDone) onOpenCameraProof() },
                        shape = RoundedCornerShape(20.dp),
                        color = if (allDone) Color.Transparent else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            1.dp,
                            if (allDone) ObsessOrange.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .then(if (allDone) Modifier.background(ObsessGradientBrush) else Modifier)
                            .testTag("take_photo_proof_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (allDone) Color.White.copy(alpha = 0.2f) else ObsessOrange.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CameraAlt,
                                    contentDescription = "Photo proof",
                                    tint = if (allDone) Color.White else ObsessOrange,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (allDone) "TAP TO CAPTURE PROOF" else "PHOTO PROOF REQUIRED",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (allDone) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = when {
                                        allDone -> "Open in-app camera (no gallery) to lock today's streak."
                                        totalCount == 0 -> "Add and complete tasks to unlock live camera proof."
                                        else -> "Finish $remaining task${if (remaining == 1) "" else "s"} to capture today's proof & secure your streak."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (allDone) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTaskDialog) {
        TaskEditorDialog(
            initialTask = editingTask,
            onDismiss = { showTaskDialog = false },
            onSave = { title, notes, repeat ->
                val target = editingTask
                if (target == null) onAddTask(title, notes, repeat)
                else onEditTask(target, title, notes, repeat)
                showTaskDialog = false
            },
            onDelete = editingTask?.let { target ->
                {
                    onDeleteTask(target)
                    showTaskDialog = false
                }
            }
        )
    }
}

@Composable
private fun TaskEditorDialog(
    initialTask: TaskEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, RepeatRule) -> Unit,
    onDelete: (() -> Unit)?
) {
    var title by remember { mutableStateOf(initialTask?.title ?: "") }
    var notes by remember { mutableStateOf(initialTask?.notes ?: "") }
    var repeat by remember {
        mutableStateOf(
            RepeatRule.entries.firstOrNull { it.name == initialTask?.repeatRule } ?: RepeatRule.NONE
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialTask == null) "New Task" else "Edit Task") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task title") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_title_input")
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_notes_input")
                )
                Text("Repeat", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(RepeatRule.NONE, RepeatRule.DAILY, RepeatRule.WEEKDAYS).forEach { rule ->
                        FilterChip(
                            selected = repeat == rule,
                            onClick = { repeat = rule },
                            label = { Text(rule.label, maxLines = 1) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(RepeatRule.WEEKENDS, RepeatRule.WEEKLY).forEach { rule ->
                        FilterChip(
                            selected = repeat == rule,
                            onClick = { repeat = rule },
                            label = { Text(rule.label, maxLines = 1) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(title, notes, repeat) },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("save_task_button")
            ) { Text("Save") }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_task_button")) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete task",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}
