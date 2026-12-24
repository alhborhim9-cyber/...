package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.StageType
import com.example.data.model.StudySubjects
import com.example.data.model.StudyTask
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.data.model.TimerPreferences
import com.example.domain.PlanPreset
import com.example.domain.StudyAnalytics
import com.example.domain.StudyPlanGenerator
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.components.PriorityBadge
import com.example.ui.components.SubjectChipBadge
import com.example.ui.components.stageAccentColor
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.EmeraldBreak
import com.example.ui.theme.VioletPrimary

private enum class TaskFilter {
    ALL,
    ACTIVE,
    COMPLETED
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    tasks: List<StudyTask>,
    prefs: TimerPreferences,
    externalShowCreate: Boolean,
    onExternalCreateHandled: () -> Unit,
    onCreateTask: (title: String, subject: String, priority: TaskPriority, preset: PlanPreset, notes: String?, launchTimer: Boolean) -> Unit,
    onUpdateTask: (task: StudyTask, title: String, subject: String, priority: TaskPriority, preset: PlanPreset?, notes: String?) -> Unit,
    onDeleteTask: (String) -> Unit,
    onToggleCompleted: (StudyTask) -> Unit,
    onToggleStageDone: (StudyTask, Int) -> Unit,
    onStartTaskTimer: (StudyTask, Int?) -> Unit
) {
    val strings = LocalStrings.current
    var searchQuery by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(TaskFilter.ALL) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<StudyTask?>(null) }
    var viewingPlanTaskId by remember { mutableStateOf<String?>(null) }
    var taskPendingDelete by remember { mutableStateOf<StudyTask?>(null) }

    if (externalShowCreate && !showCreateDialog) {
        showCreateDialog = true
        onExternalCreateHandled()
    }

    val filteredTasks = remember(tasks, searchQuery, filter, strings) {
        tasks.filter { task ->
            val matchesFilter = when (filter) {
                TaskFilter.ALL -> true
                TaskFilter.ACTIVE -> task.taskStatus != TaskStatus.COMPLETED
                TaskFilter.COMPLETED -> task.taskStatus == TaskStatus.COMPLETED
            }
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                task.title.contains(q, ignoreCase = true) ||
                task.subject.contains(q, ignoreCase = true) ||
                strings.subjectDisplay(task.subject).contains(q, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    val viewingTask = viewingPlanTaskId?.let { id -> tasks.firstOrNull { it.id == id } }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 880.dp),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column {
                        Text(
                            text = strings.tasksTitle,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = strings.tasksSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(strings.searchTasksHint) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tasks_search_input")
                    )
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TaskFilter.entries.forEach { f ->
                            val label = when (f) {
                                TaskFilter.ALL -> strings.filterAll
                                TaskFilter.ACTIVE -> strings.filterActive
                                TaskFilter.COMPLETED -> strings.filterCompleted
                            }
                            FilterChip(
                                selected = filter == f,
                                onClick = { filter = f },
                                label = { Text(label) },
                                modifier = Modifier.testTag("task_filter_${f.name.lowercase()}")
                            )
                        }
                    }
                }

                if (filteredTasks.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Rounded.TaskAlt,
                            title = if (tasks.isEmpty()) strings.emptyTasksTitle else strings.emptyFilteredTitle,
                            subtitle = if (tasks.isEmpty()) {
                                strings.emptyTasksSubtitle
                            } else {
                                strings.emptyFilteredSubtitle
                            },
                            action = {
                                Button(
                                    onClick = { showCreateDialog = true },
                                    modifier = Modifier.testTag("empty_create_task_button")
                                ) {
                                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.newStudyPlan)
                                }
                            }
                        )
                    }
                } else {
                    items(filteredTasks, key = { it.id }) { task ->
                        val isCompleted = task.taskStatus == TaskStatus.COMPLETED
                        GlassCard(
                            onClick = { viewingPlanTaskId = task.id },
                            contentPadding = 16.dp,
                            modifier = Modifier.testTag("task_card_${task.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    IconButton(
                                        onClick = { onToggleCompleted(task) },
                                        modifier = Modifier.testTag("task_toggle_${task.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (isCompleted) Icons.Rounded.CheckCircle
                                            else Icons.Rounded.RadioButtonUnchecked,
                                            contentDescription = if (isCompleted) "Mark incomplete" else "Mark complete",
                                            tint = if (isCompleted) EmeraldBreak
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = task.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            textDecoration = if (isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                            color = if (isCompleted) MaterialTheme.colorScheme.onSurfaceVariant
                                            else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            SubjectChipBadge(task.subject)
                                            PriorityBadge(task.taskPriority)
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = { onStartTaskTimer(task, null) },
                                    modifier = Modifier.testTag("task_play_${task.id}")
                                ) {
                                    Icon(
                                        Icons.Rounded.PlayArrow,
                                        contentDescription = "Start Pomodoro for this task",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { task.progressFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = if (isCompleted) EmeraldBreak else VioletPrimary,
                                trackColor = MaterialTheme.colorScheme.outlineVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${strings.stagesDoneRatio(task.completedStagesCount, task.stages.size)} • ${StudyAnalytics.formatDuration(task.targetMinutes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row {
                                    IconButton(
                                        onClick = { editingTask = task },
                                        modifier = Modifier.testTag("task_edit_${task.id}")
                                    ) {
                                        Icon(
                                            Icons.Rounded.Edit,
                                            contentDescription = "Edit task",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { taskPendingDelete = task },
                                        modifier = Modifier.testTag("task_delete_${task.id}")
                                    ) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = "Delete task",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("create_task_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Create study task")
        }
    }

    if (showCreateDialog) {
        TaskEditorDialog(
            existingTask = null,
            prefs = prefs,
            onDismiss = { showCreateDialog = false },
            onSave = { title, subject, priority, preset, notes, launch ->
                showCreateDialog = false
                onCreateTask(title, subject, priority, preset ?: PlanPreset.FULL, notes, launch)
            }
        )
    }

    editingTask?.let { task ->
        TaskEditorDialog(
            existingTask = task,
            prefs = prefs,
            onDismiss = { editingTask = null },
            onSave = { title, subject, priority, preset, notes, _ ->
                editingTask = null
                onUpdateTask(task, title, subject, priority, preset, notes)
            }
        )
    }

    viewingTask?.let { task ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { viewingPlanTaskId = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SubjectChipBadge(task.subject)
                    PriorityBadge(task.taskPriority)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!task.notes.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = task.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = {
                        viewingPlanTaskId = null
                        onStartTaskTimer(task, null)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sheet_start_timer_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, null)
                    Spacer(Modifier.width(6.dp))
                    Text(strings.launchPomodoroTimer)
                }
                Spacer(Modifier.height(14.dp))
                LazyColumn(
                    modifier = Modifier.height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(task.stages, key = { i, s -> "${s.id}_$i" }) { idx, stage ->
                        val color = stageAccentColor(stage.stageType)
                        val blockNum = task.stages
                            .take(idx + 1)
                            .count { it.stageType == StageType.STUDY }
                            .coerceAtLeast(1)
                        val stTitle = strings.stageTitle(stage.stageType, blockNum)
                        val stDesc = strings.stageDesc(stage.stageType, task.subject, task.title, blockNum)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { onToggleStageDone(task, idx) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (stage.done) Icons.Rounded.CheckCircle
                                else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = "Toggle stage",
                                tint = if (stage.done) EmeraldBreak else color,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${idx + 1}. $stTitle",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textDecoration = if (stage.done) TextDecoration.LineThrough else TextDecoration.None
                                )
                                Text(
                                    text = stDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${stage.durationMinutes} ${strings.minShort}",
                                style = MaterialTheme.typography.labelLarge,
                                color = color
                            )
                        }
                    }
                }
            }
        }
    }

    taskPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { taskPendingDelete = null },
            title = { Text(strings.deleteTaskTitle) },
            text = { Text(strings.deleteTaskMessage(target.title)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTask(target.id)
                        taskPendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_task_button")
                ) {
                    Text(strings.delete, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { taskPendingDelete = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskEditorDialog(
    existingTask: StudyTask?,
    prefs: TimerPreferences,
    onDismiss: () -> Unit,
    onSave: (title: String, subject: String, priority: TaskPriority, preset: PlanPreset?, notes: String?, launchTimer: Boolean) -> Unit
) {
    val strings = LocalStrings.current
    val language = LocalAppLanguage.current
    var title by remember { mutableStateOf(existingTask?.title.orEmpty()) }
    var subject by remember { mutableStateOf(existingTask?.subject ?: StudySubjects.first()) }
    var priority by remember { mutableStateOf(existingTask?.taskPriority ?: TaskPriority.MEDIUM) }
    var selectedPreset by remember { mutableStateOf<PlanPreset?>(if (existingTask == null) PlanPreset.FULL else null) }
    var notes by remember { mutableStateOf(existingTask?.notes.orEmpty()) }

    val previewStages = remember(title, subject, selectedPreset, prefs, language) {
        selectedPreset?.let {
            StudyPlanGenerator.generate(
                taskTitle = title.ifBlank { "..." },
                subject = subject,
                studyBlocks = it.studyBlocks,
                prefs = prefs,
                language = language
            )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existingTask == null) strings.newStudyPlan else strings.editStudyTask) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(120) },
                    label = { Text(strings.whatToStudyLabel) },
                    placeholder = { Text(strings.whatToStudyHint) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_title_input")
                )

                Text(strings.subjectLabel, style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StudySubjects.take(8).forEach { subj ->
                        FilterChip(
                            selected = subject == subj,
                            onClick = { subject = subj },
                            label = { Text(strings.subjectDisplay(subj), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Text(strings.priorityLabel, style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TaskPriority.entries.forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(strings.priorityLabelOf(p)) }
                        )
                    }
                }

                Text(
                    if (existingTask == null) strings.planDurationLabel else strings.regeneratePlanLabel,
                    style = MaterialTheme.typography.labelMedium
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PlanPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = selectedPreset == preset,
                            onClick = {
                                selectedPreset = if (existingTask != null && selectedPreset == preset) null else preset
                            },
                            label = {
                                Text(
                                    "${strings.presetLabelOf(preset)} (${preset.estimatedTotalMinutes(prefs)} ${strings.minShort})",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }

                if (!previewStages.isNullOrEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = strings.autoGeneratedPlanPrefix(previewStages.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        previewStages.forEachIndexed { idx, st ->
                            Text(
                                text = "${idx + 1}. ${st.title} (${st.durationMinutes} ${strings.minShort})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(1000) },
                    label = { Text(strings.notesOptionalLabel) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (existingTask == null) {
                    TextButton(
                        enabled = title.trim().isNotEmpty(),
                        onClick = { onSave(title, subject, priority, selectedPreset, notes, true) }
                    ) {
                        Text(strings.saveAndStart)
                    }
                }
                Button(
                    enabled = title.trim().isNotEmpty(),
                    onClick = { onSave(title, subject, priority, selectedPreset, notes, false) },
                    modifier = Modifier.testTag("save_task_button")
                ) {
                    Text(strings.save)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}
