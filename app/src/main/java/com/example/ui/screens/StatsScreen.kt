package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.blocking.PermissionHelper
import com.example.data.model.AppCategory
import com.example.data.model.DailyBarItem
import com.example.data.model.DailyEntryEntity
import com.example.data.model.DateKeys
import com.example.data.model.FocusSessionEntity
import com.example.data.model.HabitConsistencyItem
import com.example.data.model.Rank
import com.example.data.model.ScreenTimeSummary
import com.example.data.model.StreakSummary
import com.example.data.model.SundayReportData
import com.example.data.model.TaskEntity
import com.example.ui.components.AnimatedProgressRing
import com.example.ui.components.GradientButton
import com.example.ui.components.HighestRankBadge
import com.example.ui.theme.DistractedRose
import com.example.ui.theme.FocusedGreen
import com.example.ui.theme.NeutralSlate
import com.example.ui.theme.ObsessCoral
import com.example.ui.theme.ObsessGradientBrush
import com.example.ui.theme.ObsessOrange
import com.example.ui.theme.ObsessPink
import com.example.ui.theme.RankObsessedGold
import com.example.ui.theme.WarningAmber
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun StatsScreen(
    screenTime: ScreenTimeSummary,
    streak: StreakSummary,
    allEntries: List<DailyEntryEntity>,
    allTasks: List<TaskEntity>,
    recentSessions: List<FocusSessionEntity>,
    sundayReport: SundayReportData?,
    reduceMotion: Boolean,
    onRefresh: () -> Unit,
    onReclassifyApp: (String, String, AppCategory) -> Unit,
    onOpenSundayReport: () -> Unit
) {
    val context = LocalContext.current
    val score = screenTime.focusScore
    val todayKey = remember { DateKeys.todayKey() }
    val weekKeys = remember(todayKey) { DateKeys.currentWeekDateKeys(todayKey) }

    val weekFocusMinutes = remember(recentSessions, weekKeys) {
        val set = weekKeys.toSet()
        recentSessions.filter { it.dateKey in set }.sumOf { it.completedMinutes }
    }
    val weeklyBars = remember(recentSessions, weekKeys, todayKey) {
        val letters = listOf("M", "T", "W", "T", "F", "S", "S")
        weekKeys.mapIndexed { idx, key ->
            DailyBarItem(
                dayLetter = letters[idx],
                dateKey = key,
                minutes = recentSessions.filter { it.dateKey == key }.sumOf { it.completedMinutes },
                isToday = key == todayKey
            )
        }
    }
    val habitItems = remember(allTasks) {
        val grouped = allTasks.groupBy { it.title.trim().lowercase(Locale.US) }
            .filterKeys { it.isNotBlank() }
        grouped.values
            .map { group ->
                val displayTitle = group.first().title.trim()
                val byDate = group.groupBy { it.dateKey }
                val totalDays = byDate.size
                val doneDays = byDate.values.count { dayTasks -> dayTasks.all { it.completed } }
                HabitConsistencyItem(title = displayTitle, doneDays = doneDays, totalDays = totalDays)
            }
            .sortedWith(compareByDescending<HabitConsistencyItem> { it.totalDays }.thenByDescending { it.percent })
            .take(4)
    }

    val monthYearLabel = remember {
        SimpleDateFormat("MMM yyyy", Locale.US).format(Calendar.getInstance().time)
    }
    val weekOfYear = remember {
        Calendar.getInstance().apply { firstDayOfWeek = Calendar.MONDAY }.get(Calendar.WEEK_OF_YEAR)
    }

    val totalScreenMins = screenTime.focusedMinutes + screenTime.distractedMinutes + screenTime.neutralMinutes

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
                Column {
                    Text(
                        text = "Stats",
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                        color = ObsessOrange
                    )
                    Text(
                        text = "${monthYearLabel.uppercase(Locale.US)} • WEEK $weekOfYear • ${streak.currentStreak}-DAY STREAK",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 0.8.sp
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("stats_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh screen time",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Hero ring + total focus time card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val ringProgress = if (score != null) {
                        score / 100f
                    } else {
                        (weekFocusMinutes / 420f).coerceIn(0f, 1f)
                    }
                    AnimatedProgressRing(
                        progress = ringProgress,
                        size = 86.dp,
                        strokeWidth = 9.dp,
                        reduceMotion = reduceMotion,
                        showAmbientGlow = true
                    ) {
                        Text(
                            text = if (score == null) "—" else "$score%",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.width(18.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        val hrs = weekFocusMinutes / 60
                        val mins = weekFocusMinutes % 60
                        Text(
                            text = "${hrs}h ${mins.toString().padStart(2, '0')}m",
                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "TOTAL FOCUS TIME (THIS WEEK)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            letterSpacing = 0.6.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (score == null) {
                                "Focus Score: No data yet today"
                            } else {
                                "Focus Score: $score% today"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (score == null) MaterialTheme.colorScheme.onSurfaceVariant else ObsessOrange
                        )
                    }
                }
            }
        }

        // Streak Calendar Card
        item {
            StreakCalendarCard(
                allEntries = allEntries,
                todayKey = todayKey,
                streak = streak,
                monthYearLabel = monthYearLabel
            )
        }

        // Weekly Activity Vertical Bar Chart
        item {
            WeeklyActivityCard(bars = weeklyBars)
        }

        // Category Breakdown 2-column grid
        item {
            CategoryBreakdownCard(
                screenTime = screenTime,
                totalScreenMins = totalScreenMins
            )
        }

        // Habit Consistency Horizontal Progress Bars
        item {
            HabitConsistencyCard(items = habitItems)
        }

        // Streak Achievements Row
        item {
            StreakAchievementsCard(streak = streak)
        }

        // Sunday Report preview card
        item {
            Surface(
                onClick = onOpenSundayReport,
                shape = RoundedCornerShape(22.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(ObsessGradientBrush)
                    .testTag("open_sunday_report_card")
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Assessment,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sunday Report • 8 PM",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = if (sundayReport?.isLiveSundayWindow == true) {
                                "Live now — updates until midnight"
                            } else {
                                "${sundayReport?.tasksDone ?: 0}/${sundayReport?.tasksPlanned ?: 0} tasks done this week • Tap to view"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }

        // Per-app usage section
        item {
            Text(
                text = "App Usage Today",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (!screenTime.hasUsagePermission) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = WarningAmber.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = WarningAmber)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Usage Access required", style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Obsess reads real foreground app usage from Android UsageStatsManager. Grant Usage Access to sort your apps into Focused, Distracted, and Neutral.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        GradientButton(
                            text = "Open Usage Access",
                            onClick = { PermissionHelper.openUsageAccessSettings(context) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("stats_grant_usage_button")
                        )
                    }
                }
            }
        } else if (screenTime.apps.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BarChart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No data yet today", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Android hasn't recorded foreground app usage of 1+ min yet today.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            val maxMins = screenTime.apps.maxOfOrNull { it.minutesToday }?.coerceAtLeast(1) ?: 1
            items(screenTime.apps, key = { it.packageName }) { app ->
                val color = when (app.category) {
                    AppCategory.FOCUSED -> FocusedGreen
                    AppCategory.DISTRACTED -> DistractedRose
                    AppCategory.NEUTRAL -> NeutralSlate
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = app.appLabel,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${app.minutesToday}m",
                                style = MaterialTheme.typography.titleMedium,
                                color = color,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { app.minutesToday.toFloat() / maxMins.toFloat() },
                            color = color,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AppCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = app.category == cat,
                                    onClick = { onReclassifyApp(app.packageName, app.appLabel, cat) },
                                    label = { Text(cat.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ObsessOrange.copy(alpha = 0.2f),
                                        selectedLabelColor = ObsessOrange
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StreakCalendarCard(
    allEntries: List<DailyEntryEntity>,
    todayKey: String,
    streak: StreakSummary,
    monthYearLabel: String
) {
    val qualifiedKeys = remember(allEntries) {
        allEntries.filter {
            !it.photoPath.isNullOrBlank() && it.totalCount > 0 && it.completedCount >= it.totalCount
        }.map { it.dateKey }.toSet()
    }

    val calendarData = remember(todayKey) {
        val cal = Calendar.getInstance()
        val todayDay = cal.get(Calendar.DAY_OF_MONTH)
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val firstOfMonth = cal.clone() as Calendar
        firstOfMonth.set(Calendar.DAY_OF_MONTH, 1)
        val leadingEmpty = DateKeys.dayBitMondayZero(firstOfMonth)
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        Triple(leadingEmpty, daysInMonth, Triple(year, month, todayDay))
    }

    val (leadingEmpty, daysInMonth, ymd) = calendarData
    val (year, month, todayDay) = ymd
    val totalCells = leadingEmpty + daysInMonth
    val rows = (totalCells + 6) / 7
    val dayHeaders = listOf("M", "T", "W", "T", "F", "S", "S")

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Streak Calendar",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(modifier = Modifier.fillMaxWidth()) {
                dayHeaders.forEach { d ->
                    Text(
                        text = d,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (r in 0 until rows) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (c in 0..6) {
                            val cellIndex = r * 7 + c
                            val dayNum = cellIndex - leadingEmpty + 1
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (dayNum in 1..daysInMonth) {
                                    val key = String.format(Locale.US, "%04d-%02d-%02d", year, month, dayNum)
                                    val isQualified = key in qualifiedKeys
                                    val isToday = dayNum == todayDay
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .then(
                                                when {
                                                    isQualified -> Modifier
                                                        .background(ObsessOrange.copy(alpha = 0.22f))
                                                        .border(1.dp, ObsessOrange.copy(alpha = 0.75f), CircleShape)
                                                    isToday -> Modifier
                                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                                        .border(1.2.dp, MaterialTheme.colorScheme.onSurfaceVariant, CircleShape)
                                                    else -> Modifier
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isQualified) {
                                            Icon(
                                                imageVector = Icons.Rounded.LocalFireDepartment,
                                                contentDescription = "Qualified day $dayNum",
                                                tint = ObsessOrange,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        } else {
                                            Text(
                                                text = "$dayNum",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                                                ),
                                                color = if (isToday) MaterialTheme.colorScheme.onSurface
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Text(
                text = "${streak.currentStreak}-Day Unbroken Streak • $monthYearLabel",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun WeeklyActivityCard(bars: List<DailyBarItem>) {
    val maxMinutes = remember(bars) { bars.maxOfOrNull { it.minutes }?.coerceAtLeast(1) ?: 1 }
    val hasAny = remember(bars) { bars.any { it.minutes > 0 } }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column {
                Text(
                    text = "Weekly Activity",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Focus Minutes • Mon–Sun",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                bars.forEach { bar ->
                    val fraction = if (bar.minutes == 0) 0.05f else (bar.minutes.toFloat() / maxMinutes.toFloat()).coerceIn(0.12f, 1f)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.68f)
                                .weight(1f),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(fraction)
                                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                                    .then(
                                        if (bar.minutes > 0) {
                                            Modifier.background(
                                                Brush.verticalGradient(
                                                    colors = listOf(ObsessOrange, ObsessCoral, ObsessPink)
                                                )
                                            )
                                        } else {
                                            Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        }
                                    )
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = bar.dayLetter,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (bar.isToday) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = if (bar.isToday) ObsessOrange else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (!hasAny) {
                Text(
                    text = "Complete a Focus Timer or Stopwatch session to light up your week.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CategoryBreakdownCard(
    screenTime: ScreenTimeSummary,
    totalScreenMins: Int
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Category Breakdown",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            if (totalScreenMins == 0) {
                Text(
                    text = "No screen time data recorded today yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val pctFocused = (screenTime.focusedMinutes * 100) / totalScreenMins
                val pctDistracted = (screenTime.distractedMinutes * 100) / totalScreenMins
                val pctNeutral = (screenTime.neutralMinutes * 100) / totalScreenMins
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BreakdownTile("Focused", "${screenTime.focusedMinutes}m", "$pctFocused%", FocusedGreen, Modifier.weight(1f))
                    BreakdownTile("Distracted", "${screenTime.distractedMinutes}m", "$pctDistracted%", DistractedRose, Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BreakdownTile("Neutral", "${screenTime.neutralMinutes}m", "$pctNeutral%", NeutralSlate, Modifier.weight(1f))
                    val scoreLabel = screenTime.focusScore?.let { "$it%" } ?: "No data"
                    BreakdownTile("Focus Score", scoreLabel, "Today", ObsessOrange, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun BreakdownTile(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = accent
                )
            }
            Text(
                text = sub,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun HabitConsistencyCard(items: List<HabitConsistencyItem>) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Habit Consistency",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            if (items.isEmpty()) {
                Text(
                    text = "Add tasks on Today to track your consistency percentage.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                items.forEach { item ->
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${item.percent}%",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = ObsessOrange
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth((item.percent / 100f).coerceIn(0f, 1f))
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(ObsessGradientBrush)
                            )
                        }
                        Text(
                            text = "${item.doneDays} / ${item.totalDays} days completed",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StreakAchievementsCard(streak: StreakSummary) {
    Surface(
        shape = RoundedCornerShape(24.dp),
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Streak Achievements",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                HighestRankBadge(streak.highestRank)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AchievementTile(
                    icon = Icons.Rounded.Whatshot,
                    title = "7 Days",
                    subtitle = "Motivated",
                    unlocked = streak.longestStreak >= 7 || streak.currentStreak >= 7,
                    accent = ObsessOrange,
                    modifier = Modifier.weight(1f)
                )
                AchievementTile(
                    icon = Icons.Rounded.MilitaryTech,
                    title = "10 Days",
                    subtitle = "Disciplined",
                    unlocked = streak.highestRank.ordinal >= Rank.DISCIPLINED.ordinal,
                    accent = ObsessPink,
                    modifier = Modifier.weight(1f)
                )
                AchievementTile(
                    icon = Icons.Rounded.EmojiEvents,
                    title = "31 Days",
                    subtitle = "Obsessed",
                    unlocked = streak.highestRank.ordinal >= Rank.OBSESSED.ordinal,
                    accent = RankObsessedGold,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun AchievementTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    unlocked: Boolean,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (unlocked) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = 1.dp,
            color = if (unlocked) accent.copy(alpha = 0.55f) else Color.Transparent
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (unlocked) icon else Icons.Rounded.Lock,
                contentDescription = subtitle,
                tint = if (unlocked) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (unlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (unlocked) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
fun SundayReportScreen(
    report: SundayReportData,
    onRefresh: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (report.isLiveSundayWindow) "LIVE • UPDATES UNTIL MIDNIGHT" else "WEEKLY PREVIEW",
                            style = MaterialTheme.typography.labelSmall,
                            color = ObsessOrange
                        )
                        Text(
                            text = "Sunday Report",
                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                            color = ObsessOrange
                        )
                        Text(
                            text = report.weekLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onClose, modifier = Modifier.testTag("sunday_report_close_button")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close Sunday Report")
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ReportMetricCard("Tasks Done", "${report.tasksDone}/${report.tasksPlanned}", Modifier.weight(1f))
                    ReportMetricCard("Focus Hours", String.format(Locale.US, "%.1fh", report.focusHours), Modifier.weight(1f))
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ReportMetricCard("Best Day", "${report.bestDayLabel}\n(${report.bestDayTasks} done)", Modifier.weight(1f))
                    ReportMetricCard("Streak & Rank", "${report.streak}d • ${report.rank.label}", Modifier.weight(1f))
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Proof Collage", style = MaterialTheme.typography.titleLarge)
                    HighestRankBadge(report.highestRank)
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (report.photoPaths.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No proof photos captured this week yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(report.photoPaths, key = { it.first }) { (dateKey, path) ->
                            AsyncImage(
                                model = File(path),
                                contentDescription = "Proof photo from $dateKey",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(120.dp)
                                    .aspectRatio(3f / 4f)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                        }
                    }
                }
            }

            item {
                Text("Missed Tasks (${report.missedTasks.size})", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(6.dp))
                if (report.missedTasks.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = FocusedGreen.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Zero missed tasks this week. Unstoppable!",
                            style = MaterialTheme.typography.bodyLarge,
                            color = FocusedGreen,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            report.missedTasks.forEach { item ->
                                Text("• $item", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Last updated at ${report.updatedAtLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = onRefresh) {
                        Text("Refresh")
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportMetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = ObsessOrange)
            Spacer(modifier = Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
