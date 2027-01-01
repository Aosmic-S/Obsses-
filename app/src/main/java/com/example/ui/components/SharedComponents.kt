package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.Rank
import com.example.ui.theme.FocusedGreen
import com.example.ui.theme.FreezeIce
import com.example.ui.theme.ObsessCoral
import com.example.ui.theme.ObsessGradientBrush
import com.example.ui.theme.ObsessOrange
import com.example.ui.theme.ObsessPink
import com.example.ui.theme.RankObsessedGold
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier.height(54.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = if (enabled) ObsessGradientBrush else androidx.compose.ui.graphics.SolidColor(
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                    shape = RoundedCornerShape(18.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 20.dp)
            ) {
                if (leadingIcon != null) {
                    leadingIcon()
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun AnimatedProgressRing(
    progress: Float,
    size: Dp,
    strokeWidth: Dp = 14.dp,
    reduceMotion: Boolean = false,
    showAmbientGlow: Boolean = true,
    centerContent: @Composable () -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = if (reduceMotion) tween(0) else spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "ring_progress"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)

            // Subtle warm ember radial glow behind active ring
            if (showAmbientGlow && animatedProgress > 0.01f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ObsessOrange.copy(alpha = 0.22f),
                            ObsessPink.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = this.size.minDimension * 0.62f
                    )
                )
            }

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (animatedProgress > 0f) {
                // Soft outer bloom stroke
                if (showAmbientGlow) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(ObsessOrange.copy(alpha = 0.35f), ObsessPink.copy(alpha = 0.35f), ObsessOrange.copy(alpha = 0.35f))
                        ),
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx * 1.6f, cap = StrokeCap.Round)
                    )
                }
                drawArc(
                    brush = Brush.linearGradient(
                        colors = listOf(ObsessOrange, ObsessCoral, ObsessPink),
                        start = Offset(0f, 0f),
                        end = Offset(this.size.width, this.size.height)
                    ),
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        centerContent()
    }
}

/**
 * Rounded-square orange-filled checkbox matching the sleek mockups.
 */
@Composable
fun AnimatedTaskCheck(
    checked: Boolean,
    reduceMotion: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (checked && !reduceMotion) 1.08f else 1f,
        animationSpec = if (reduceMotion) tween(0) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "task_check_scale"
    )
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onToggle),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .scale(scale)
                .clip(RoundedCornerShape(6.dp))
                .then(
                    if (checked) {
                        Modifier.background(ObsessGradientBrush)
                    } else {
                        Modifier
                            .background(Color.Transparent)
                            .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(6.dp))
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Completed",
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
fun StreakFlameBadge(
    streak: Int,
    rank: Rank,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val flameScale = if (streak > 0 && !reduceMotion) {
        val transition = rememberInfiniteTransition(label = "flame_pulse")
        transition.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "flame_scale"
        ).value
    } else 1f

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.LocalFireDepartment,
                contentDescription = "Streak flame",
                tint = if (streak > 0) ObsessOrange else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(20.dp)
                    .scale(flameScale)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "$streak Day${if (streak == 1) "" else "s"} • ",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = rank.label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = rankColor(rank)
            )
        }
    }
}

@Composable
fun WeeklyFlameStrip(
    dayStatuses: List<Pair<String, Boolean>>,
    freezeAvailable: Boolean,
    freezeUsedDate: String?,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                dayStatuses.forEach { (letter, active) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = letter,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .then(
                                    if (active) {
                                        Modifier
                                            .background(ObsessOrange.copy(alpha = 0.22f))
                                            .border(1.dp, ObsessOrange.copy(alpha = 0.7f), CircleShape)
                                    } else {
                                        Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (active) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = "Completed day",
                                    tint = ObsessOrange,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.AcUnit,
                    contentDescription = "Weekly freeze",
                    tint = if (freezeAvailable) FreezeIce else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (freezeAvailable) {
                        "1 Streak Freeze Available"
                    } else {
                        "Streak Freeze Used${freezeUsedDate?.let { " ($it)" } ?: ""}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (freezeAvailable) FreezeIce else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun rankColor(rank: Rank): Color = when (rank) {
    Rank.OBSESSED -> RankObsessedGold
    Rank.DISCIPLINED -> ObsessPink
    Rank.MOTIVATED -> ObsessOrange
    Rank.UNRANKED -> MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
fun HighestRankBadge(
    highestRank: Rank,
    modifier: Modifier = Modifier
) {
    val color = rankColor(highestRank)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.MilitaryTech,
                contentDescription = "Highest rank badge",
                tint = color,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = "Best: ${highestRank.label}",
                style = MaterialTheme.typography.labelMedium,
                color = color,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    active: Boolean,
    activeColor: Color = FocusedGreen,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (active) activeColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun RankUpConfettiOverlay(
    rank: Rank,
    reduceMotion: Boolean,
    onDismiss: () -> Unit
) {
    val progress = remember { Animatable(0f) }
    val particles = remember {
        val rng = Random(42)
        val palette = listOf(ObsessOrange, ObsessCoral, ObsessPink, RankObsessedGold, FreezeIce, FocusedGreen)
        List(48) {
            ConfettiParticle(
                angle = rng.nextFloat() * 6.283f,
                speed = 0.35f + rng.nextFloat() * 0.65f,
                radius = 6f + rng.nextFloat() * 8f,
                color = palette[rng.nextInt(palette.size)]
            )
        }
    }

    LaunchedEffect(rank) {
        if (!reduceMotion) {
            progress.animateTo(1f, animationSpec = tween(1600, easing = FastOutSlowInEasing))
        } else {
            progress.snapTo(1f)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        if (!reduceMotion) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxDist = size.minDimension * 0.55f
                val t = progress.value
                particles.forEach { p ->
                    val dist = maxDist * p.speed * t
                    val x = center.x + cos(p.angle) * dist
                    val y = center.y + sin(p.angle) * dist + (t * t * 140f)
                    drawCircle(
                        color = p.color.copy(alpha = (1f - t * 0.65f).coerceIn(0f, 1f)),
                        radius = p.radius,
                        center = Offset(x, y)
                    )
                }
            }
        }
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, rankColor(rank).copy(alpha = 0.6f)),
            modifier = Modifier
                .padding(32.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.MilitaryTech,
                    contentDescription = "Rank up",
                    tint = rankColor(rank),
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Rank Up!",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = rank.label,
                    style = MaterialTheme.typography.displayMedium,
                    color = rankColor(rank)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Your highest rank is permanently saved as your badge.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(22.dp))
                GradientButton(
                    text = "Keep Going",
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confetti_dismiss_button")
                )
            }
        }
    }
}

private data class ConfettiParticle(
    val angle: Float,
    val speed: Float,
    val radius: Float,
    val color: Color
)

@Composable
fun AskNameDialog(
    initialName: String = "",
    canDismiss: Boolean = true,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    val trimmed = name.trim()

    AlertDialog(
        onDismissRequest = { if (canDismiss) onDismiss() },
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = null,
                tint = ObsessOrange
            )
        },
        title = {
            Text(
                text = if (initialName.isBlank()) "What's your name?" else "Update your name",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Obsess uses your name to personalize your daily check-in. Stored locally on your device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 40) name = it },
                    label = { Text("Your name") },
                    placeholder = { Text("e.g., Alex") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (trimmed.isNotEmpty()) onSave(trimmed)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ask_name_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(trimmed) },
                enabled = trimmed.isNotEmpty(),
                modifier = Modifier.testTag("ask_name_save_button")
            ) {
                Text("Save", color = if (trimmed.isNotEmpty()) ObsessOrange else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("ask_name_skip_button")
            ) {
                Text(if (initialName.isBlank()) "Skip" else "Cancel")
            }
        }
    )
}
