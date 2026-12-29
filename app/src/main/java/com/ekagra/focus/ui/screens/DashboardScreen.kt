package com.ekagra.focus.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ekagra.focus.BuildConfig
import com.ekagra.focus.EkagraViewModel
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(viewModel: EkagraViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val state = uiState.data
    val scrollState = rememberScrollState()

    val tasksDone = remember(state.tasks) { state.tasks.count { it.done } }
    val goalFraction = remember(state.focusMinutesToday, state.dailyGoalMinutes) {
        if (state.dailyGoalMinutes <= 0) 0f
        else (state.focusMinutesToday.toFloat() / state.dailyGoalMinutes.toFloat()).coerceIn(0f, 1f)
    }
    val dayLabels = remember { listOf("M", "T", "W", "T", "F", "S", "Today") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 24.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Screen header
        Text(
            text = "Insights",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.6).sp
            ),
            color = MaterialTheme.colorScheme.onBackground
        )

        // Hero MinimalCard: Focus Today + Goal bar + 3-column mini-stats
        MinimalCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(20.dp)
        ) {
            SectionEyebrow(text = "Focus today")
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = formatMinutesCompact(state.focusMinutesToday),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.Light,
                        letterSpacing = (-1).sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "of ${formatMinutesCompact(state.dailyGoalMinutes)} goal",
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 5.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            MinimalProgressBar(progress = goalFraction)
            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(thickness = 0.75.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MiniStat(
                    label = "Sessions",
                    value = "${state.sessionsToday}",
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .width(0.75.dp)
                        .height(34.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
                MiniStat(
                    label = "Tasks",
                    value = "$tasksDone/${state.tasks.size}",
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .width(0.75.dp)
                        .height(34.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
                MiniStat(
                    label = "Streak",
                    value = "${state.streakDays}d",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Weekly Focus Trend MinimalCard
        MinimalCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionEyebrow(text = "Last 7 days")
                Text(
                    text = "Goal ${formatMinutesCompact(state.dailyGoalMinutes)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            MinimalWeeklyBarChart(
                values = state.weeklyMinutes,
                goalMinutes = state.dailyGoalMinutes,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                dayLabels.forEachIndexed { index, label ->
                    val isToday = index == dayLabels.lastIndex
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = if (isToday) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(thickness = 0.75.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Daily goal",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatMinutesCompact(state.dailyGoalMinutes),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Slider(
                value = state.dailyGoalMinutes.toFloat().coerceIn(30f, 300f),
                onValueChange = { raw ->
                    val snapped = ((raw / 15f).roundToInt() * 15).coerceIn(30, 300)
                    viewModel.setDailyGoal(snapped)
                },
                valueRange = 30f..300f,
                steps = 17,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant
                )
            )
        }

        // Updates MinimalCard
        MinimalCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(20.dp)
        ) {
            SectionEyebrow(text = "Updates")
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ekagra v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = uiState.updateStatusText ?: "Up to date",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            MinimalOutlinedButton(
                text = if (uiState.isCheckingUpdate) "Checking..." else "Check for updates",
                onClick = { viewModel.checkForUpdates(manual = true) },
                enabled = !uiState.isCheckingUpdate && !uiState.isDownloadingUpdate,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Recent Sessions MinimalCard
        MinimalCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 18.dp)
        ) {
            SectionEyebrow(
                text = "Recent sessions",
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (state.recentSessions.isEmpty()) {
                Text(
                    text = "Completed sessions will appear here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                )
            } else {
                state.recentSessions.forEachIndexed { index, session ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = session.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "${session.minutes}m · ${session.timeLabel}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (index < state.recentSessions.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 20.dp),
                            thickness = 0.75.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun MiniStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MinimalWeeklyBarChart(
    values: List<Int>,
    goalMinutes: Int,
    modifier: Modifier = Modifier
) {
    val barColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.24f)
    val todayBarColor = MaterialTheme.colorScheme.primary
    val goalLineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)

    val displayValues = if (values.size == 7) values else List(7) { idx -> values.getOrElse(idx) { 0 } }
    val maxVal = max(displayValues.maxOrNull() ?: 60, max(goalMinutes, 60)).toFloat() * 1.15f

    Canvas(modifier = modifier) {
        val barCount = 7
        val slotWidth = size.width / barCount
        val barWidth = (slotWidth * 0.40f).coerceAtMost(22.dp.toPx())
        val chartHeight = size.height

        displayValues.forEachIndexed { index, mins ->
            val ratio = (mins.toFloat() / maxVal).coerceIn(0f, 1f)
            val barHeight = max(ratio * chartHeight, 6.dp.toPx())
            val x = slotWidth * index + (slotWidth - barWidth) / 2f
            val y = chartHeight - barHeight

            if (index == barCount - 1) {
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(todayBarColor, todayBarColor.copy(alpha = 0.6f)),
                        startY = y,
                        endY = chartHeight
                    ),
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
            } else {
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
            }
        }

        val goalRatio = (goalMinutes.toFloat() / maxVal).coerceIn(0f, 1f)
        val goalY = chartHeight - (goalRatio * chartHeight)
        drawLine(
            color = goalLineColor,
            start = Offset(0f, goalY),
            end = Offset(size.width, goalY),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
        )
    }
}
