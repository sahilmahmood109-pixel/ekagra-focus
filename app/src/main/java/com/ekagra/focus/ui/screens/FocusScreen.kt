package com.ekagra.focus.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ekagra.focus.EkagraViewModel
import com.ekagra.focus.data.TimerMode
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusScreen(
    viewModel: EkagraViewModel,
    onOpenShield: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val state = uiState.data
    val scrollState = rememberScrollState()

    val openTasks = remember(state.tasks) { state.tasks.filter { !it.done } }
    val activeTask = remember(state.tasks, state.activeTaskId) {
        state.tasks.firstOrNull { it.id == state.activeTaskId && !it.done }
    }
    var taskMenuExpanded by remember { mutableStateOf(false) }

    val progress = remember(uiState.totalSeconds, uiState.remainingSeconds) {
        if (uiState.totalSeconds <= 0) 0f
        else (1f - (uiState.remainingSeconds.toFloat() / uiState.totalSeconds.toFloat())).coerceIn(0f, 1f)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 360),
        label = "watchDialProgress"
    )

    val breathingTransition = rememberInfiniteTransition(label = "dialGlow")
    val glowPulse by breathingTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowPulse"
    )
    val dotAlpha by breathingTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "liveDotAlpha"
    )

    val goalFraction = remember(state.focusMinutesToday, state.dailyGoalMinutes) {
        if (state.dailyGoalMinutes <= 0) 0f
        else (state.focusMinutesToday.toFloat() / state.dailyGoalMinutes.toFloat()).coerceIn(0f, 1f)
    }

    val minutes = uiState.remainingSeconds / 60
    val seconds = uiState.remainingSeconds % 60
    val timeText = remember(minutes, seconds) {
        String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
    }

    val modeCaption = when (uiState.timerMode) {
        TimerMode.FOCUS -> "Deep focus"
        TimerMode.SHORT_BREAK -> "Short break"
        TimerMode.LONG_BREAK -> "Long break"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Segmented mode selector
        SegmentedPillBar(
            items = listOf(
                TimerMode.FOCUS to "Focus",
                TimerMode.SHORT_BREAK to "Short",
                TimerMode.LONG_BREAK to "Long"
            ),
            selected = uiState.timerMode,
            onSelect = { viewModel.setMode(it) }
        )

        // Precision watch-dial circular timer with ambient breathing glow
        val tickMinorColor = MaterialTheme.colorScheme.outlineVariant
        val tickMajorColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
        val arcColor = MaterialTheme.colorScheme.primary
        val effectiveGlow = if (uiState.isRunning) glowPulse else 0.06f

        Box(
            modifier = Modifier
                .size(282.dp)
                .padding(4.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val centerPt = Offset(size.width / 2f, size.height / 2f)
                val outerRadius = size.minDimension / 2f

                // Subtle radial ambient glow behind the watch dial
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            arcColor.copy(alpha = effectiveGlow),
                            arcColor.copy(alpha = effectiveGlow * 0.35f),
                            Color.Transparent
                        ),
                        center = centerPt,
                        radius = outerRadius
                    ),
                    radius = outerRadius,
                    center = centerPt
                )

                // 60 delicate watch-dial perimeter ticks
                val tickOuter = outerRadius - 6.dp.toPx()
                for (i in 0 until 60) {
                    val angleRad = ((i * 6f) - 90f) * (PI / 180.0)
                    val isMajor = i % 5 == 0
                    val tickLen = if (isMajor) 8.dp.toPx() else 4.dp.toPx()
                    val tickInner = tickOuter - tickLen
                    val start = Offset(
                        x = centerPt.x + (cos(angleRad) * tickInner).toFloat(),
                        y = centerPt.y + (sin(angleRad) * tickInner).toFloat()
                    )
                    val end = Offset(
                        x = centerPt.x + (cos(angleRad) * tickOuter).toFloat(),
                        y = centerPt.y + (sin(angleRad) * tickOuter).toFloat()
                    )
                    drawLine(
                        color = if (isMajor) tickMajorColor else tickMinorColor,
                        start = start,
                        end = end,
                        strokeWidth = if (isMajor) 1.5.dp.toPx() else 1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Refined inner progress track
                val ringRadius = outerRadius - 28.dp.toPx()
                val ringTopLeft = Offset(centerPt.x - ringRadius, centerPt.y - ringRadius)
                val ringSize = Size(ringRadius * 2f, ringRadius * 2f)

                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = ringTopLeft,
                    size = ringSize,
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )

                val sweep = (animatedProgress * 360f).coerceIn(0f, 360f)
                if (sweep > 0.5f) {
                    drawArc(
                        color = arcColor,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = ringTopLeft,
                        size = ringSize,
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 56.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = (-1.5).sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (uiState.isRunning) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = dotAlpha))
                        )
                    }
                    Text(
                        text = if (uiState.isRunning) "$modeCaption · Live" else modeCaption,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.3.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Subtle duration pills in Focus mode
        if (uiState.timerMode == TimerMode.FOCUS) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(15, 25, 45, 60).forEach { mins ->
                    val selected = uiState.focusDurationMinutes == mins
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surface.copy(alpha = 0f)
                            )
                            .clickable(enabled = !uiState.isRunning) { viewModel.setFocusDuration(mins) }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "${mins}m",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Serene capsule primary button flanked by subtle Reset and Done controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { viewModel.resetTimer() },
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Reset session",
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            MinimalPrimaryButton(
                text = if (uiState.isRunning) "Pause" else "Start session",
                onClick = { viewModel.toggleTimer() },
                leadingIcon = {
                    Icon(
                        imageVector = if (uiState.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                modifier = Modifier.width(184.dp)
            )

            Spacer(modifier = Modifier.width(16.dp))

            IconButton(
                onClick = { viewModel.completeSession() },
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Complete session",
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Whisper-clean active task selector card
        ExposedDropdownMenuBox(
            expanded = taskMenuExpanded,
            onExpandedChange = { taskMenuExpanded = !taskMenuExpanded },
            modifier = Modifier.fillMaxWidth()
        ) {
            MinimalCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        SectionEyebrow(text = "Current task")
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = activeTask?.title ?: "None selected",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = if (activeTask != null) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Select task",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            ExposedDropdownMenu(
                expanded = taskMenuExpanded,
                onDismissRequest = { taskMenuExpanded = false },
                modifier = Modifier.background(MaterialTheme.colorScheme.surface)
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "No specific task",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    onClick = {
                        viewModel.selectActiveTask(null)
                        taskMenuExpanded = false
                    }
                )
                if (openTasks.isEmpty()) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "All tasks completed",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        enabled = false,
                        onClick = {}
                    )
                } else {
                    openTasks.forEach { task ->
                        DropdownMenuItem(
                            text = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = task.title,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = task.tag.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            onClick = {
                                viewModel.selectActiveTask(task.id)
                                taskMenuExpanded = false
                            }
                        )
                    }
                }
            }
        }

        // Compact single-row daily goal progress card + Shield status link
        MinimalCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionEyebrow(text = "Daily goal")
                Text(
                    text = "${formatMinutesCompact(state.focusMinutesToday)} / ${formatMinutesCompact(state.dailyGoalMinutes)}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            MinimalProgressBar(progress = goalFraction)
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onOpenShield() }
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(
                                if (state.shieldActive) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                            )
                    )
                    Text(
                        text = if (state.shieldActive) "Focus Shield is on" else "Focus Shield is off",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Manage",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
    }
}
