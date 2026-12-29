package com.ekagra.focus.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ekagra.focus.EkagraViewModel
import com.ekagra.focus.data.TimerMode
import com.ekagra.focus.ui.theme.DuoColors
import java.util.Locale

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
        animationSpec = tween(durationMillis = 350),
        label = "duoTimerProgress"
    )

    val modeAccent = when (uiState.timerMode) {
        TimerMode.FOCUS -> DuoColors.Green
        TimerMode.SHORT_BREAK -> DuoColors.Blue
        TimerMode.LONG_BREAK -> DuoColors.Purple
    }
    val modeLip = when (uiState.timerMode) {
        TimerMode.FOCUS -> DuoColors.GreenDark
        TimerMode.SHORT_BREAK -> DuoColors.BlueDark
        TimerMode.LONG_BREAK -> DuoColors.PurpleDark
    }

    val goalFraction = remember(state.focusMinutesToday, state.dailyGoalMinutes) {
        if (state.dailyGoalMinutes <= 0) 0f
        else (state.focusMinutesToday.toFloat() / state.dailyGoalMinutes.toFloat()).coerceIn(0f, 1f)
    }

    val minutes = uiState.remainingSeconds / 60
    val seconds = uiState.remainingSeconds % 60
    val timeText = remember(minutes, seconds) {
        String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Playful mode selector pills: Focus = Green, Short = Blue, Long = Purple
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val modes = listOf(
                Triple(TimerMode.FOCUS, "Focus", DuoColors.Green to DuoColors.GreenDark),
                Triple(TimerMode.SHORT_BREAK, "Short", DuoColors.Blue to DuoColors.BlueDark),
                Triple(TimerMode.LONG_BREAK, "Long", DuoColors.Purple to DuoColors.PurpleDark)
            )
            modes.forEach { (mode, label, colors) ->
                val selected = uiState.timerMode == mode
                val (bg, lip) = colors
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) lip else MaterialTheme.colorScheme.outlineVariant)
                        .padding(bottom = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) bg else MaterialTheme.colorScheme.surface)
                            .border(
                                width = 2.dp,
                                color = if (selected) lip else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { viewModel.setMode(mode) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label.uppercase(Locale.getDefault()),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp
                            ),
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Thick 16.dp circular progress ring with bold readout
        val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        val innerSurface = MaterialTheme.colorScheme.surface

        Box(
            modifier = Modifier
                .size(260.dp)
                .padding(6.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 16.dp.toPx()
                val diameter = size.minDimension - strokeWidth
                val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                val arcSize = Size(diameter, diameter)

                // Crisp circular card center
                drawCircle(
                    color = innerSurface,
                    radius = (diameter - strokeWidth) / 2f,
                    center = center
                )

                // Track
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                // Progress arc
                val sweep = (animatedProgress * 360f).coerceIn(0f, 360f)
                if (sweep > 0.5f) {
                    drawArc(
                        color = modeAccent,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                DuoPill(backgroundColor = modeAccent.copy(alpha = 0.16f)) {
                    Text(
                        text = uiState.timerMode.label.uppercase(Locale.getDefault()),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp
                        ),
                        color = modeLip
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 54.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum",
                        letterSpacing = (-1).sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = when {
                        uiState.isRunning && uiState.timerMode == TimerMode.FOCUS -> "You've got this!"
                        uiState.isRunning -> "Recharge your mind"
                        uiState.timerMode == TimerMode.FOCUS -> "Ready to earn +${uiState.focusDurationMinutes * 2} XP"
                        else -> "Take a gentle breather"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Tactile quick duration pills (15m / 25m / 45m / 60m) in Focus mode
        if (uiState.timerMode == TimerMode.FOCUS) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val durations = listOf(15, 25, 45, 60)
                durations.forEach { mins ->
                    val selected = uiState.focusDurationMinutes == mins
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) DuoColors.BlueDark else MaterialTheme.colorScheme.outlineVariant)
                            .padding(bottom = 3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) DuoColors.Blue else MaterialTheme.colorScheme.surface)
                                .border(
                                    width = 2.dp,
                                    color = if (selected) DuoColors.BlueDark else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable(enabled = !uiState.isRunning) { viewModel.setFocusDuration(mins) }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "${mins}m",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Chunky 3D DuoButton controls
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DuoButton(
                text = if (uiState.isRunning) "Pause" else "Start Focus",
                onClick = { viewModel.toggleTimer() },
                containerColor = modeAccent,
                lipColor = modeLip,
                height = 54.dp,
                leadingIcon = {
                    Icon(
                        imageVector = if (uiState.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DuoButton(
                    text = "Reset",
                    onClick = { viewModel.resetTimer() },
                    containerColor = MaterialTheme.colorScheme.surface,
                    lipColor = MaterialTheme.colorScheme.outlineVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    height = 46.dp,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier.weight(1f)
                )

                DuoButton(
                    text = "Done",
                    onClick = { viewModel.completeSession() },
                    containerColor = DuoColors.Blue,
                    lipColor = DuoColors.BlueDark,
                    height = 46.dp,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Active task DuoCard dropdown
        ExposedDropdownMenuBox(
            expanded = taskMenuExpanded,
            onExpandedChange = { taskMenuExpanded = !taskMenuExpanded },
            modifier = Modifier.fillMaxWidth()
        ) {
            DuoCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(DuoColors.Green.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TaskAlt,
                            contentDescription = null,
                            tint = DuoColors.GreenDark,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ACTIVE QUEST",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = activeTask?.title ?: "Pick a task to focus on",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (activeTask != null) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Choose task",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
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
                            fontWeight = FontWeight.Medium,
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
                                text = "All tasks completed!",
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
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = task.tag.label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = DuoColors.Blue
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

        // Daily Goal Progress Card
        DuoCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TODAY'S GOAL",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${state.focusMinutesToday} / ${state.dailyGoalMinutes} min",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = DuoColors.GreenDark
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            DuoProgressBar(progress = goalFraction, color = DuoColors.Green)
        }

        // Bottom summary row: Streak + XP + Shield
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DuoCard(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    tint = DuoColors.Orange,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${state.streakDays}d",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = DuoColors.OrangeDark
                )
                Text(
                    text = "Streak",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            DuoCard(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = DuoColors.Gold,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${state.xpPoints}",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = DuoColors.GoldDark
                )
                Text(
                    text = "Total XP",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            DuoCard(
                modifier = Modifier.weight(1f),
                backgroundColor = if (state.shieldActive) DuoColors.Green.copy(alpha = 0.14f)
                else MaterialTheme.colorScheme.surface,
                borderColor = if (state.shieldActive) DuoColors.Green
                else MaterialTheme.colorScheme.outlineVariant,
                contentPadding = PaddingValues(12.dp),
                onClick = onOpenShield
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = if (state.shieldActive) DuoColors.Green else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (state.shieldActive) "ON" else "OFF",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (state.shieldActive) DuoColors.GreenDark else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Manage",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = DuoColors.Blue
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}
