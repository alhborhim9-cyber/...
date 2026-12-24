package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.StageType
import com.example.data.model.StudyTask
import com.example.data.model.TaskStatus
import com.example.data.model.TimerPreferences
import com.example.ui.components.GlassCard
import com.example.ui.components.SubjectChipBadge
import com.example.ui.components.stageAccentColor
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.TimerDisplayStyle
import com.example.viewmodel.ActiveTimerState

@Composable
fun TimerScreen(
    timerState: ActiveTimerState,
    prefs: TimerPreferences,
    tasks: List<StudyTask>,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onReset: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrev: () -> Unit,
    onSelectStage: (Int) -> Unit,
    onSelectTask: (StudyTask?) -> Unit,
    onToggleAutoAdvance: (Boolean) -> Unit,
    onToggleSound: (Boolean) -> Unit
) {
    val strings = LocalStrings.current
    val stage = timerState.currentStage
    val activeDisplayTitle = if (timerState.activeTaskId == null) strings.quickFocusSession else timerState.activeTaskTitle
    val currentBlockNumber = timerState.stages
        .take(timerState.currentStageIndex + 1)
        .count { it.stageType == StageType.STUDY }
        .coerceAtLeast(1)
    val currentStageTitle = strings.stageTitle(stage.stageType, currentBlockNumber)
    val currentStageDesc = strings.stageDesc(stage.stageType, timerState.activeSubject, activeDisplayTitle, currentBlockNumber)
    val accentColor by animateColorAsState(
        targetValue = stageAccentColor(stage.stageType),
        animationSpec = tween(400),
        label = "stage_accent"
    )
    var showTaskPicker by remember { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.14f,
        targetValue = 0.34f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    val mins = timerState.remainingSeconds / 60
    val secs = timerState.remainingSeconds % 60
    val formattedTime = String.format("%02d:%02d", mins, secs)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Active task selector header
            item {
                GlassCard(contentPadding = 16.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SubjectChipBadge(timerState.activeSubject)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = strings.stageRatio(timerState.currentStageIndex + 1, timerState.stages.size),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = activeDisplayTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box {
                            TextButton(
                                onClick = { showTaskPicker = true },
                                modifier = Modifier.testTag("timer_switch_task_button")
                            ) {
                                Icon(Icons.Rounded.SwapHoriz, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.switchTask)
                            }
                            DropdownMenu(
                                expanded = showTaskPicker,
                                onDismissRequest = { showTaskPicker = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(strings.quickFocusSession) },
                                    onClick = {
                                        showTaskPicker = false
                                        onSelectTask(null)
                                    }
                                )
                                tasks.filter { it.taskStatus != TaskStatus.COMPLETED }.forEach { task ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "${task.title} (${strings.subjectDisplay(task.subject)})",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        onClick = {
                                            showTaskPicker = false
                                            onSelectTask(task)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Immersive Glowing Circular Countdown
            item {
                Box(
                    modifier = Modifier
                        .size(286.dp)
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val strokePx = 15.dp.toPx()
                        val radius = (size.minDimension - strokePx) / 2f

                        // Ambient glow ring while running
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    accentColor.copy(alpha = if (timerState.running) pulseAlpha else 0.08f),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = radius * 1.15f
                            ),
                            radius = radius * 1.15f,
                            center = center
                        )

                        // Background track
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(strokePx / 2f, strokePx / 2f),
                            size = Size(size.width - strokePx, size.height - strokePx),
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )

                        // Elapsed arc
                        val sweep = (1f - timerState.progressFraction) * 360f
                        if (sweep > 0.5f) {
                            drawArc(
                                brush = Brush.sweepGradient(
                                    colors = listOf(
                                        accentColor,
                                        accentColor.copy(alpha = 0.65f),
                                        accentColor
                                    )
                                ),
                                startAngle = -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = Offset(strokePx / 2f, strokePx / 2f),
                                size = Size(size.width - strokePx, size.height - strokePx),
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(accentColor.copy(alpha = 0.16f))
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = currentStageTitle.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = accentColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = formattedTime,
                            style = TimerDisplayStyle,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.testTag("timer_countdown_text")
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = currentStageDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Transport Controls
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalIconButton(
                        onClick = onSkipPrev,
                        enabled = timerState.currentStageIndex > 0,
                        modifier = Modifier
                            .size(50.dp)
                            .testTag("timer_prev_button")
                    ) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous stage")
                    }
                    Spacer(Modifier.width(12.dp))
                    FilledTonalIconButton(
                        onClick = onReset,
                        modifier = Modifier
                            .size(50.dp)
                            .testTag("timer_reset_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reset stage")
                    }
                    Spacer(Modifier.width(14.dp))
                    Button(
                        onClick = { if (timerState.running) onPause() else onStartOrResume() },
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .height(58.dp)
                            .widthIn(min = 140.dp)
                            .testTag("timer_play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (timerState.running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = when {
                                timerState.running -> strings.pause
                                timerState.paused -> strings.resume
                                timerState.cycleCompleted -> strings.restart
                                else -> strings.start
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    FilledTonalIconButton(
                        onClick = onSkipNext,
                        enabled = timerState.currentStageIndex < timerState.stages.lastIndex,
                        modifier = Modifier
                            .size(50.dp)
                            .testTag("timer_next_button")
                    ) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next stage")
                    }
                }
            }

            // Quick toggles (Auto-advance & Sound)
            item {
                GlassCard(contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onToggleSound(!prefs.soundEnabled) },
                                modifier = Modifier.testTag("timer_sound_toggle")
                            ) {
                                Icon(
                                    imageVector = if (prefs.soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                                    contentDescription = if (prefs.soundEnabled) strings.soundOn else strings.muted,
                                    tint = if (prefs.soundEnabled) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = if (prefs.soundEnabled) strings.soundOn else strings.muted,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = strings.autoAdvance,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.width(8.dp))
                            Switch(
                                checked = prefs.autoAdvance,
                                onCheckedChange = onToggleAutoAdvance,
                                modifier = Modifier.testTag("timer_auto_advance_switch")
                            )
                        }
                    }
                }
            }

            // Study Plan Stage Timeline
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.studyPlanTimeline,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = strings.doneRatio(timerState.stages.count { it.done }, timerState.stages.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            itemsIndexed(timerState.stages, key = { idx, st -> "${st.id}_$idx" }) { idx, st ->
                val isCurrent = idx == timerState.currentStageIndex
                val stColor = stageAccentColor(st.stageType)
                val blockNum = timerState.stages
                    .take(idx + 1)
                    .count { it.stageType == StageType.STUDY }
                    .coerceAtLeast(1)
                val stTitle = strings.stageTitle(st.stageType, blockNum)
                val stDesc = strings.stageDesc(st.stageType, timerState.activeSubject, activeDisplayTitle, blockNum)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isCurrent) stColor.copy(alpha = 0.14f)
                    else MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .border(
                            width = 1.dp,
                            color = if (isCurrent) stColor.copy(alpha = 0.65f)
                            else MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable { onSelectStage(idx) }
                        .testTag("timer_stage_row_$idx")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        st.done -> stColor.copy(alpha = 0.2f)
                                        isCurrent -> stColor
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (st.done) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = "Completed",
                                    tint = stColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isCurrent) Color.White
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isCurrent) MaterialTheme.colorScheme.onBackground
                                else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${st.durationMinutes} ${strings.minShort}",
                            style = MaterialTheme.typography.labelLarge,
                            color = stColor
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
