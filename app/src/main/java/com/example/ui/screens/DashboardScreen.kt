package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.StudySessionLog
import com.example.data.model.StudyTask
import com.example.data.model.TaskStatus
import com.example.data.model.TimerPreferences
import com.example.domain.DashboardMetrics
import com.example.domain.StudyAnalytics
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.components.PriorityBadge
import com.example.ui.components.StudyProgressRing
import com.example.ui.components.SubjectChipBadge
import com.example.ui.components.WeeklyBarChart
import com.example.ui.components.stageAccentColor
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.AmberStreak
import com.example.ui.theme.CyanPrep
import com.example.ui.theme.EmeraldBreak
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.VioletDeep
import com.example.ui.theme.VioletPrimary
import com.example.ui.theme.VioletVibrant

@Composable
fun DashboardScreen(
    metrics: DashboardMetrics,
    prefs: TimerPreferences,
    tasks: List<StudyTask>,
    recentSessions: List<StudySessionLog>,
    isWideScreen: Boolean,
    onToggleLanguage: () -> Unit,
    onStartFocus: (StudyTask?) -> Unit,
    onCreateTaskClick: () -> Unit,
    onOpenAssistantClick: () -> Unit
) {
    val strings = LocalStrings.current
    val lang = LocalAppLanguage.current
    val nextTask = tasks.firstOrNull { it.taskStatus != TaskStatus.COMPLETED }
    val dailyGoalFraction = if (prefs.dailyGoalMinutes <= 0) 0f
    else (metrics.todayMinutes.toFloat() / prefs.dailyGoalMinutes.toFloat()).coerceIn(0f, 1f)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 980.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.welcomeTitle,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = strings.dailyGoalSubtitle(
                                StudyAnalytics.formatDuration(metrics.todayMinutes),
                                StudyAnalytics.formatDuration(prefs.dailyGoalMinutes)
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // One-tap Arabic/English switch
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f))
                                .clickable(onClick = onToggleLanguage)
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("dashboard_language_toggle"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = "Switch language",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (lang == AppLanguage.AR) "EN" else "عربي",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        // Streak pill
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(AmberStreak.copy(alpha = 0.16f))
                                .padding(horizontal = 11.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = strings.kpiStreak,
                                tint = AmberStreak,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = strings.streakBadge(metrics.streakDays),
                                style = MaterialTheme.typography.labelMedium,
                                color = AmberStreak,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Hero Quick-Start Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(VioletDeep, IndigoAccent, Color(0xFF1F2A5E))
                            )
                        )
                        .padding(22.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (nextTask != null) strings.nextFocusLabel else strings.readyToFocusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = nextTask?.title ?: strings.heroEmptyTitle,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (nextTask != null) {
                                    val st = nextTask.currentStage
                                    val stLabel = st?.let { strings.stageLabel(it.stageType) } ?: strings.start
                                    "${strings.subjectDisplay(nextTask.subject)} • $stLabel (${st?.durationMinutes ?: prefs.studyMinutes}${strings.minShort})"
                                } else {
                                    strings.heroEmptyDesc
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Spacer(Modifier.height(16.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { onStartFocus(nextTask) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White,
                                        contentColor = VioletDeep
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.testTag("hero_start_focus_button")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (nextTask != null) strings.startFocus else strings.openTimer)
                                }
                                FilledTonalButton(
                                    onClick = onOpenAssistantClick,
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = Color.White.copy(alpha = 0.16f),
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.testTag("hero_ai_assistant_button")
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.aiPlan)
                                }
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        StudyProgressRing(
                            progress = dailyGoalFraction,
                            size = 86.dp,
                            strokeWidth = 8.dp,
                            primaryColor = Color.White,
                            secondaryColor = CyanPrep
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${(dailyGoalFraction * 100).toInt()}%",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.goalWord,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                            }
                        }
                    }
                }
            }

            // 4 KPI Cards
            item {
                if (isWideScreen) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        KpiMetricCard(
                            icon = Icons.Rounded.Schedule,
                            accent = VioletPrimary,
                            label = strings.kpiTodayShort,
                            value = StudyAnalytics.formatDuration(metrics.todayMinutes),
                            subtext = strings.sessionsCount(metrics.todaySessions),
                            modifier = Modifier.weight(1f)
                        )
                        KpiMetricCard(
                            icon = Icons.Rounded.Timer,
                            accent = CyanPrep,
                            label = strings.kpiSessions,
                            value = "${metrics.totalSessions}",
                            subtext = strings.kpiTotalCompleted,
                            modifier = Modifier.weight(1f)
                        )
                        KpiMetricCard(
                            icon = Icons.Rounded.TaskAlt,
                            accent = EmeraldBreak,
                            label = strings.kpiTasksDone,
                            value = "${metrics.completedTasks}",
                            subtext = strings.kpiRemaining(metrics.activeTasks),
                            modifier = Modifier.weight(1f)
                        )
                        KpiMetricCard(
                            icon = Icons.Rounded.LocalFireDepartment,
                            accent = AmberStreak,
                            label = strings.kpiStreak,
                            value = "${metrics.streakDays}",
                            subtext = strings.kpiDayStreak,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            KpiMetricCard(
                                icon = Icons.Rounded.Schedule,
                                accent = VioletPrimary,
                                label = strings.kpiToday,
                                value = StudyAnalytics.formatDuration(metrics.todayMinutes),
                                subtext = strings.sessionsToday(metrics.todaySessions),
                                modifier = Modifier.weight(1f)
                            )
                            KpiMetricCard(
                                icon = Icons.Rounded.Timer,
                                accent = CyanPrep,
                                label = strings.kpiCompleted,
                                value = "${metrics.totalSessions}",
                                subtext = strings.kpiTotalCompleted,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            KpiMetricCard(
                                icon = Icons.Rounded.TaskAlt,
                                accent = EmeraldBreak,
                                label = strings.kpiTasksDone,
                                value = "${metrics.completedTasks}",
                                subtext = strings.kpiActive(metrics.activeTasks),
                                modifier = Modifier.weight(1f)
                            )
                            KpiMetricCard(
                                icon = Icons.Rounded.LocalFireDepartment,
                                accent = AmberStreak,
                                label = strings.kpiStreak,
                                value = "${metrics.streakDays}",
                                subtext = strings.kpiKeepGoing,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Weekly Productivity + Overall Progress
            item {
                if (isWideScreen) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        WeeklyChartCard(metrics, Modifier.weight(1.4f))
                        OverallProgressCard(metrics, Modifier.weight(1f))
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        WeeklyChartCard(metrics, Modifier.fillMaxWidth())
                        OverallProgressCard(metrics, Modifier.fillMaxWidth())
                    }
                }
            }

            // Active tasks quick list
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.upNext,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    FilledTonalButton(
                        onClick = onCreateTaskClick,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("dashboard_add_task_button")
                    ) {
                        Text(strings.newPlan)
                    }
                }
            }

            if (tasks.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.CheckCircle,
                        title = strings.noStudyPlansTitle,
                        subtitle = strings.noStudyPlansSubtitle
                    )
                }
            } else {
                items(tasks.filter { it.taskStatus != TaskStatus.COMPLETED }.take(3), key = { it.id }) { task ->
                    GlassCard(
                        onClick = { onStartFocus(task) },
                        contentPadding = 16.dp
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
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { task.progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = VioletPrimary,
                            trackColor = MaterialTheme.colorScheme.outlineVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = strings.stagesDoneRatio(task.completedStagesCount, task.stages.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = StudyAnalytics.formatDuration(task.targetMinutes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Recent Activity
            if (recentSessions.isNotEmpty()) {
                item {
                    Text(
                        text = strings.recentSessions,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                items(recentSessions.take(4), key = { it.id }) { log ->
                    GlassCard(contentPadding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(stageAccentColor(log.resolvedStageType))
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = log.taskTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${strings.subjectDisplay(log.subject)} • ${strings.stageLabel(log.resolvedStageType)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = "${log.durationMinutes}${strings.minShort}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun KpiMetricCard(
    icon: ImageVector,
    accent: Color,
    label: String,
    value: String,
    subtext: String,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier, contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = subtext,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun WeeklyChartCard(metrics: DashboardMetrics, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    GlassCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.weeklyProductivity,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = StudyAnalytics.formatDuration(metrics.totalWeeklyMinutes),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.height(14.dp))
        WeeklyBarChart(stats = metrics.weeklyStats)
    }
}

@Composable
private fun OverallProgressCard(metrics: DashboardMetrics, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    GlassCard(modifier = modifier) {
        Text(
            text = strings.overallProgress,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StudyProgressRing(
                progress = metrics.overallProgress,
                size = 84.dp,
                strokeWidth = 9.dp
            ) {
                Text(
                    text = "${(metrics.overallProgress * 100).toInt()}%",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (metrics.subjectBreakdown.isEmpty()) {
                    Text(
                        text = strings.completeToSeeSubjects,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    metrics.subjectBreakdown.take(3).forEach { subj ->
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = strings.subjectDisplay(subj.subject),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${subj.minutes}${strings.minShort}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            LinearProgressIndicator(
                                progress = { subj.share },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = VioletVibrant,
                                trackColor = MaterialTheme.colorScheme.outlineVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
