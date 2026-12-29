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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ekagra.focus.BuildConfig
import com.ekagra.focus.EkagraViewModel
import com.ekagra.focus.ui.theme.DuoColors
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(viewModel: EkagraViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val state = uiState.data
    val scrollState = rememberScrollState()
    val dayLabels = remember { listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Today") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Colorful 2x2 Duolingo KPI grid
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DuoKpiCard(
                    title = "Day Streak",
                    value = "${state.streakDays}",
                    subtitle = "Keep it lit!",
                    icon = Icons.Rounded.LocalFireDepartment,
                    accent = DuoColors.Orange,
                    accentDark = DuoColors.OrangeDark,
                    modifier = Modifier.weight(1f)
                )
                DuoKpiCard(
                    title = "Total XP",
                    value = "${state.xpPoints}",
                    subtitle = "Rising fast",
                    icon = Icons.Rounded.Star,
                    accent = DuoColors.Gold,
                    accentDark = DuoColors.GoldDark,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DuoKpiCard(
                    title = "Focus Today",
                    value = "${state.focusMinutesToday}m",
                    subtitle = "Goal ${state.dailyGoalMinutes}m",
                    icon = Icons.Rounded.Schedule,
                    accent = DuoColors.Green,
                    accentDark = DuoColors.GreenDark,
                    modifier = Modifier.weight(1f)
                )
                DuoKpiCard(
                    title = "Sessions",
                    value = "${state.sessionsToday}",
                    subtitle = "${state.distractionsCaught} blocked",
                    icon = Icons.Rounded.History,
                    accent = DuoColors.Blue,
                    accentDark = DuoColors.BlueDark,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Weekly Focus Trend DuoCard
        DuoCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "WEEKLY FOCUS",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.4.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Minutes focused each day",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DuoPill(backgroundColor = DuoColors.Green.copy(alpha = 0.16f)) {
                    Text(
                        text = "GOAL ${state.dailyGoalMinutes}M",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = DuoColors.GreenDark
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            DuoWeeklyBarChart(
                values = state.weeklyMinutes,
                goalMinutes = state.dailyGoalMinutes,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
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
                            fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Bold
                        ),
                        color = if (isToday) DuoColors.GreenDark
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Daily Goal",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${state.dailyGoalMinutes} min",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = DuoColors.GreenDark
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
                    thumbColor = DuoColors.Green,
                    activeTrackColor = DuoColors.Green,
                    inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant
                )
            )
        }

        // App Updates DuoCard
        DuoCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(DuoColors.Blue.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = DuoColors.BlueDark,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "APP UPDATES",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.4.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = uiState.updateStatusText ?: "Current version: v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                DuoPill(backgroundColor = DuoColors.Blue.copy(alpha = 0.15f)) {
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = DuoColors.BlueDark
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            DuoButton(
                text = if (uiState.isCheckingUpdate) "Checking..." else "Check for Updates",
                onClick = { viewModel.checkForUpdates(manual = true) },
                enabled = !uiState.isCheckingUpdate && !uiState.isDownloadingUpdate,
                containerColor = DuoColors.Blue,
                lipColor = DuoColors.BlueDark,
                height = 46.dp,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Recent Focus Sessions DuoCard
        DuoCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "RECENT SESSIONS",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.4.sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (state.recentSessions.isEmpty()) {
                Text(
                    text = "Complete a focus session to see it here!",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                state.recentSessions.forEachIndexed { index, session ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = session.label,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = session.timeLabel,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        DuoPill(backgroundColor = DuoColors.Green.copy(alpha = 0.16f)) {
                            Text(
                                text = "${session.minutes}m · +${session.minutes * 2} XP",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = DuoColors.GreenDark
                            )
                        }
                    }
                    if (index < state.recentSessions.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun DuoKpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    accentDark: Color,
    modifier: Modifier = Modifier
) {
    DuoCard(
        modifier = modifier,
        borderColor = accent.copy(alpha = 0.55f),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.5.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = accentDark
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                fontFeatureSettings = "tnum"
            ),
            color = accentDark
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DuoWeeklyBarChart(
    values: List<Int>,
    goalMinutes: Int,
    modifier: Modifier = Modifier
) {
    val barColor = DuoColors.Blue
    val todayBarColor = DuoColors.Green
    val goalLineColor = DuoColors.Orange
    val baseLineColor = MaterialTheme.colorScheme.outlineVariant

    val displayValues = if (values.size == 7) values else List(7) { idx -> values.getOrElse(idx) { 0 } }
    val maxVal = max(displayValues.maxOrNull() ?: 60, max(goalMinutes, 60)).toFloat() * 1.15f

    Canvas(modifier = modifier) {
        val barCount = 7
        val slotWidth = size.width / barCount
        val barWidth = (slotWidth * 0.54f).coerceAtMost(32.dp.toPx())
        val chartHeight = size.height - 6.dp.toPx()

        drawLine(
            color = baseLineColor,
            start = Offset(0f, chartHeight),
            end = Offset(size.width, chartHeight),
            strokeWidth = 2.dp.toPx()
        )

        displayValues.forEachIndexed { index, mins ->
            val ratio = (mins.toFloat() / maxVal).coerceIn(0f, 1f)
            val barHeight = max(ratio * chartHeight, 8.dp.toPx())
            val x = slotWidth * index + (slotWidth - barWidth) / 2f
            val y = chartHeight - barHeight

            drawRoundRect(
                color = if (index == barCount - 1) todayBarColor else barColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
            )
        }

        val goalRatio = (goalMinutes.toFloat() / maxVal).coerceIn(0f, 1f)
        val goalY = chartHeight - (goalRatio * chartHeight)
        drawLine(
            color = goalLineColor,
            start = Offset(0f, goalY),
            end = Offset(size.width, goalY),
            strokeWidth = 2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
        )
    }
}
