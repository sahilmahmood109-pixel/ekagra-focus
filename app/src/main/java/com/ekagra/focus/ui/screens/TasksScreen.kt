package com.ekagra.focus.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ekagra.focus.EkagraViewModel
import com.ekagra.focus.data.TaskItem
import com.ekagra.focus.data.TaskTag
import com.ekagra.focus.ui.theme.DuoColors
import java.util.Locale

private enum class TaskFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    DONE("Done")
}

private fun tagColor(tag: TaskTag): Pair<Color, Color> = when (tag) {
    TaskTag.STUDY -> DuoColors.Blue to DuoColors.BlueDark
    TaskTag.WORK -> DuoColors.Purple to DuoColors.PurpleDark
    TaskTag.PERSONAL -> DuoColors.Orange to DuoColors.OrangeDark
    TaskTag.HEALTH -> DuoColors.Green to DuoColors.GreenDark
}

@Composable
fun TasksScreen(viewModel: EkagraViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val state = uiState.data

    var selectedFilter by remember { mutableStateOf(TaskFilter.ALL) }
    var newTaskTitle by remember { mutableStateOf("") }
    var selectedTag by remember { mutableStateOf(TaskTag.STUDY) }

    val totalCount = state.tasks.size
    val doneCount = state.tasks.count { it.done }
    val completionFraction = if (totalCount == 0) 0f else doneCount.toFloat() / totalCount.toFloat()

    val filteredTasks = remember(state.tasks, selectedFilter) {
        when (selectedFilter) {
            TaskFilter.ALL -> state.tasks
            TaskFilter.ACTIVE -> state.tasks.filter { !it.done }
            TaskFilter.DONE -> state.tasks.filter { it.done }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Daily Quest progress DuoCard
        DuoCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "DAILY QUESTS",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.4.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$doneCount of $totalCount completed",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DuoPill(backgroundColor = DuoColors.Gold.copy(alpha = 0.2f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = DuoColors.GoldDark,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "+15 XP / task",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = DuoColors.GoldDark
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            DuoProgressBar(progress = completionFraction, color = DuoColors.Gold)
        }

        // Tactile add-task DuoCard with tag chips and green 3D ADD button
        DuoCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(14.dp)
        ) {
            OutlinedTextField(
                value = newTaskTitle,
                onValueChange = { newTaskTitle = it },
                placeholder = {
                    Text(
                        text = "What's your next quest?",
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DuoColors.Blue,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedContainerColor = MaterialTheme.colorScheme.background,
                    unfocusedContainerColor = MaterialTheme.colorScheme.background
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(TaskTag.entries) { tag ->
                    val isSelected = selectedTag == tag
                    val (bg, lip) = tagColor(tag)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) lip else MaterialTheme.colorScheme.outlineVariant)
                            .padding(bottom = 3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) bg else MaterialTheme.colorScheme.surface)
                                .border(
                                    width = 2.dp,
                                    color = if (isSelected) lip else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { selectedTag = tag }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = tag.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            DuoButton(
                text = "Add Quest",
                onClick = {
                    val trimmed = newTaskTitle.trim()
                    if (trimmed.isNotEmpty()) {
                        viewModel.addTask(trimmed, selectedTag)
                        newTaskTitle = ""
                    }
                },
                enabled = newTaskTitle.trim().isNotEmpty(),
                containerColor = DuoColors.Green,
                lipColor = DuoColors.GreenDark,
                height = 46.dp,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Chunky filter pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TaskFilter.entries.forEach { filter ->
                val selected = selectedFilter == filter
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) DuoColors.BlueDark else MaterialTheme.colorScheme.outlineVariant)
                        .padding(bottom = 3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) DuoColors.Blue else MaterialTheme.colorScheme.surface)
                            .border(
                                width = 2.dp,
                                color = if (selected) DuoColors.BlueDark else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { selectedFilter = filter }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = filter.label.uppercase(Locale.getDefault()),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp
                            ),
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Task list
        if (filteredTasks.isEmpty()) {
            DuoCard(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when (selectedFilter) {
                            TaskFilter.ALL -> "No quests yet. Add your first one above!"
                            TaskFilter.ACTIVE -> "All quests complete! You crushed it!"
                            TaskFilter.DONE -> "Finish a quest to earn +15 XP."
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filteredTasks, key = { it.id }) { task ->
                    DuoTaskRow(
                        task = task,
                        isActive = state.activeTaskId == task.id,
                        onToggle = { viewModel.toggleTask(task.id) },
                        onFocus = { viewModel.selectActiveTask(task.id) },
                        onDelete = { viewModel.deleteTask(task.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DuoTaskRow(
    task: TaskItem,
    isActive: Boolean,
    onToggle: () -> Unit,
    onFocus: () -> Unit,
    onDelete: () -> Unit
) {
    val (bgTag, lipTag) = tagColor(task.tag)
    val cardBorder = if (isActive && !task.done) DuoColors.Green else MaterialTheme.colorScheme.outlineVariant
    val cardBg = if (isActive && !task.done) DuoColors.Green.copy(alpha = 0.08f)
    else MaterialTheme.colorScheme.surface

    DuoCard(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = cardBg,
        borderColor = cardBorder,
        cornerRadius = 18.dp,
        lipHeight = 3.dp,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = task.done,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(
                    checkedColor = DuoColors.Green,
                    checkmarkColor = Color.White,
                    uncheckedColor = MaterialTheme.colorScheme.outline
                )
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        textDecoration = if (task.done) TextDecoration.LineThrough else TextDecoration.None,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (task.done) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DuoPill(backgroundColor = bgTag.copy(alpha = 0.16f)) {
                        Text(
                            text = task.tag.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = lipTag
                        )
                    }
                    if (isActive && !task.done) {
                        DuoPill(backgroundColor = DuoColors.Green.copy(alpha = 0.16f)) {
                            Text(
                                text = "ACTIVE",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = DuoColors.GreenDark
                            )
                        }
                    }
                }
            }

            if (!task.done) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isActive) DuoColors.GreenDark else DuoColors.BlueDark)
                        .padding(bottom = 3.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isActive) DuoColors.Green else DuoColors.Blue)
                            .clickable { onFocus() }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CenterFocusStrong,
                            contentDescription = "Focus on task",
                            modifier = Modifier.size(14.dp),
                            tint = Color.White
                        )
                        Text(
                            text = "FOCUS",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                    }
                }
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete task",
                    modifier = Modifier.size(20.dp),
                    tint = DuoColors.Red
                )
            }
        }
    }
}
