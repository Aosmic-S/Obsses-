package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ObsessRepository
import com.example.data.model.DailyEntryEntity
import com.example.data.model.DateKeys
import com.example.data.model.StreakSummary
import com.example.ui.components.WeeklyFlameStrip
import com.example.ui.theme.FocusedGreen
import com.example.ui.theme.ObsessOrange
import java.io.File
import java.util.Calendar
import kotlin.math.absoluteValue

@Composable
fun BookScreen(
    allEntries: List<DailyEntryEntity>,
    streak: StreakSummary,
    reduceMotion: Boolean,
    photoSlideTrigger: String?,
    onConsumePhotoSlide: () -> Unit
) {
    val currentYear = DateKeys.currentYear()
    val availableYears = remember(allEntries, currentYear) {
        (allEntries.map { it.year } + currentYear).distinct().sortedDescending()
    }
    var selectedYear by remember(availableYears) { mutableIntStateOf(currentYear) }

    val yearEntries = remember(allEntries, selectedYear) {
        allEntries.filter { it.year == selectedYear }.sortedBy { it.dateKey }
    }

    val pageCount = 1 + yearEntries.size
    val pagerState = rememberPagerState(initialPage = if (yearEntries.isNotEmpty()) yearEntries.size else 0) {
        pageCount
    }

    LaunchedEffect(photoSlideTrigger) {
        if (photoSlideTrigger != null && pageCount > 1) {
            if (reduceMotion) pagerState.scrollToPage(pageCount - 1)
            else pagerState.animateScrollToPage(pageCount - 1)
            onConsumePhotoSlide()
        }
    }

    val dayOfYear = remember { Calendar.getInstance().get(Calendar.DAY_OF_YEAR) }
    val entryMap = remember(allEntries) { allEntries.associateBy { it.dateKey } }
    val weekKeys = remember { DateKeys.currentWeekDateKeys() }
    val weekLetters = listOf("M", "T", "W", "T", "F", "S", "S")
    val weekStatuses = remember(weekKeys, entryMap) {
        weekKeys.mapIndexed { idx, key ->
            val e = entryMap[key]
            val ok = e != null && e.totalCount > 0 && e.completedCount >= e.totalCount && !e.photoPath.isNullOrBlank()
            weekLetters[idx] to ok
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(ObsessOrange.copy(alpha = 0.08f), Color.Transparent),
                    radius = 700f
                )
            )
            .padding(top = 14.dp, bottom = 14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Book #$selectedYear",
                    style = MaterialTheme.typography.headlineLarge,
                    color = ObsessOrange,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Day $dayOfYear / 365 (${DateKeys.shortDisplay(DateKeys.todayKey())})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Rounded.AutoStories,
                contentDescription = "Book archive",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(26.dp)
            )
        }

        if (availableYears.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                availableYears.forEach { yr ->
                    FilterChip(selected = yr == selectedYear, onClick = { selectedYear = yr }, label = { Text("Book #$yr") })
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Stacked tilted journal backing cards + interactive 3D flip pager
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            if (!reduceMotion) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 14.dp)
                        .rotate(-3f)
                ) {}
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 12.dp)
                        .rotate(2.2f)
                ) {}
            }

            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 20.dp),
                pageSpacing = 14.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("photo_book_pager")
            ) { page ->
                val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).coerceIn(-1f, 1f)
                val flipModifier = if (reduceMotion) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            cameraDistance = 16f * density
                            rotationY = pageOffset * 26f
                            val scale = 1f - (pageOffset.absoluteValue * 0.08f)
                            scaleX = scale
                            scaleY = scale
                            alpha = 1f - (pageOffset.absoluteValue * 0.25f)
                        }
                }

                Box(modifier = flipModifier) {
                    if (page == 0) {
                        BookCoverPage(year = selectedYear, proofCount = yearEntries.count { !it.photoPath.isNullOrBlank() })
                    } else {
                        val entry = yearEntries[page - 1]
                        BookDayPage(entry = entry, rankLabel = streak.currentRank.label)
                    }
                }
            }
        }

        // Pager dots
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val dotCount = pageCount.coerceAtMost(7)
            val activeDot = if (pageCount <= 7) pagerState.currentPage else (pagerState.currentPage * (dotCount - 1) / (pageCount - 1).coerceAtLeast(1))
            repeat(dotCount) { i ->
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .size(if (i == activeDot) 7.dp else 5.dp)
                        .clip(CircleShape)
                        .background(
                            if (i == activeDot) ObsessOrange else MaterialTheme.colorScheme.outline
                        )
                )
            }
        }

        // Weekly flame strip + Freeze status matching mockup
        WeeklyFlameStrip(
            dayStatuses = weekStatuses,
            freezeAvailable = streak.freezeAvailableThisWeek,
            freezeUsedDate = streak.freezeUsedDateThisWeek,
            modifier = Modifier.padding(horizontal = 18.dp)
        )
    }
}

@Composable
private fun BookCoverPage(year: Int, proofCount: Int) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_book_cover_1798791946232)
    } else null

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = Color(0xFF141418),
        border = BorderStroke(1.dp, ObsessOrange.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = R.drawable.img_book_cover_1798791946232,
                contentDescription = "Book #$year cover art",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.3f), Color.Transparent, Color.Black.copy(alpha = 0.85f))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(22.dp)
            ) {
                Text("OBSESS ARCHIVE", style = MaterialTheme.typography.labelSmall, color = ObsessOrange)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Book #$year", style = MaterialTheme.typography.displayLarge, color = Color.White)
                Text(
                    "$proofCount photo proof day${if (proofCount == 1) "" else "s"} recorded",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
private fun BookDayPage(entry: DailyEntryEntity, rankLabel: String) {
    val tasks = remember(entry.tasksSnapshotJson) {
        ObsessRepository.decodeTasksJson(entry.tasksSnapshotJson)
    }
    val hasPhoto = !entry.photoPath.isNullOrBlank() && File(entry.photoPath!!).exists()
    val focusH = entry.focusMinutes / 60
    val focusM = entry.focusMinutes % 60

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3.4f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    if (hasPhoto) {
                        AsyncImage(
                            model = File(entry.photoPath!!),
                            contentDescription = "Proof photo for ${entry.dateKey}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(34.dp))
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("No proof photo yet", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    // Bottom-right dark date timestamp badge matching mockup
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Black.copy(alpha = 0.7f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    ) {
                        val stamp = entry.proofTakenAt?.let { "${DateKeys.display(entry.dateKey)} • ${DateKeys.formatTime(it)}" }
                            ?: DateKeys.display(entry.dateKey)
                        Text(
                            text = stamp,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = ObsessOrange, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = "${entry.completedCount}/${entry.totalCount} tasks completed • ${focusH}h ${focusM}m",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Focus Lock • Rank: $rankLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (tasks.isNotEmpty()) {
                items(tasks) { (title, done) ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Icon(
                            imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = if (done) "Done" else "Missed",
                            tint = if (done) FocusedGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }
}
