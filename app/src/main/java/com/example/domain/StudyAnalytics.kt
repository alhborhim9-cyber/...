package com.example.domain

import com.example.data.model.StageType
import com.example.data.model.StudySessionLog
import com.example.data.model.StudyTask
import com.example.data.model.TaskStatus
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DailyStat(
    val dayKey: String,
    val shortLabel: String,
    val minutes: Int,
    val sessions: Int
)

data class SubjectStat(
    val subject: String,
    val minutes: Int,
    val share: Float
)

data class DashboardMetrics(
    val todayMinutes: Int = 0,
    val todaySessions: Int = 0,
    val totalSessions: Int = 0,
    val completedTasks: Int = 0,
    val activeTasks: Int = 0,
    val totalTasks: Int = 0,
    val streakDays: Int = 0,
    val overallProgress: Float = 0f,
    val weeklyStats: List<DailyStat> = emptyList(),
    val subjectBreakdown: List<SubjectStat> = emptyList(),
    val totalWeeklyMinutes: Int = 0
)

object StudyAnalytics {

    fun dayKeyFor(date: Date = Date()): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)

    fun compute(
        tasks: List<StudyTask>,
        sessions: List<StudySessionLog>
    ): DashboardMetrics {
        val studySessions = sessions.filter { log ->
            log.resolvedStageType == StageType.STUDY ||
                log.resolvedStageType == StageType.PREP ||
                log.resolvedStageType == StageType.REVIEW
        }

        val todayKey = dayKeyFor()
        val todayLogs = studySessions.filter { it.dayKey == todayKey }
        val todayMinutes = todayLogs.sumOf { it.durationMinutes }
        val todaySessions = todayLogs.size

        val completedTasks = tasks.count { it.taskStatus == TaskStatus.COMPLETED }
        val activeTasks = tasks.count { it.taskStatus != TaskStatus.COMPLETED }

        val overallProgress = if (tasks.isEmpty()) {
            0f
        } else {
            val totalStages = tasks.sumOf { it.stages.size.coerceAtLeast(1) }
            val doneStages = tasks.sumOf {
                if (it.taskStatus == TaskStatus.COMPLETED) it.stages.size.coerceAtLeast(1)
                else it.completedStagesCount.coerceAtMost(it.stages.size)
            }
            (doneStages.toFloat() / totalStages.toFloat()).coerceIn(0f, 1f)
        }

        // Last 7 days bar chart data
        val dayFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val labelFormat = SimpleDateFormat("EEE", Locale.US)
        val groupedByDay = studySessions.groupBy { it.dayKey }

        val weeklyStats = (6 downTo 0).map { daysAgo ->
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
            val key = dayFormat.format(cal.time)
            val label = labelFormat.format(cal.time).take(3)
            val logs = groupedByDay[key].orEmpty()
            DailyStat(
                dayKey = key,
                shortLabel = label,
                minutes = logs.sumOf { it.durationMinutes },
                sessions = logs.size
            )
        }

        // Streak calculation counting backwards from today (or yesterday if not studied yet today)
        val studiedDays = studySessions.map { it.dayKey }.toSet()
        val streakDays = computeStreak(studiedDays)

        // Subject breakdown
        val totalMinutesAll = studySessions.sumOf { it.durationMinutes }.coerceAtLeast(1)
        val subjectBreakdown = studySessions
            .groupBy { it.subject.ifBlank { "General" } }
            .map { (subject, logs) ->
                val mins = logs.sumOf { it.durationMinutes }
                SubjectStat(
                    subject = subject,
                    minutes = mins,
                    share = (mins.toFloat() / totalMinutesAll.toFloat()).coerceIn(0f, 1f)
                )
            }
            .sortedByDescending { it.minutes }
            .take(5)

        return DashboardMetrics(
            todayMinutes = todayMinutes,
            todaySessions = todaySessions,
            totalSessions = studySessions.size,
            completedTasks = completedTasks,
            activeTasks = activeTasks,
            totalTasks = tasks.size,
            streakDays = streakDays,
            overallProgress = overallProgress,
            weeklyStats = weeklyStats,
            subjectBreakdown = subjectBreakdown,
            totalWeeklyMinutes = weeklyStats.sumOf { it.minutes }
        )
    }

    private fun computeStreak(studiedDays: Set<String>): Int {
        if (studiedDays.isEmpty()) return 0
        val dayFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        val today = dayFormat.format(cal.time)

        if (!studiedDays.contains(today)) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
            val yesterday = dayFormat.format(cal.time)
            if (!studiedDays.contains(yesterday)) return 0
        }

        var streak = 0
        while (true) {
            val key = dayFormat.format(cal.time)
            if (studiedDays.contains(key)) {
                streak++
                cal.add(Calendar.DAY_OF_YEAR, -1)
            } else {
                break
            }
        }
        return streak
    }

    fun formatDuration(minutes: Int): String {
        if (minutes <= 0) return "0m"
        val hours = minutes / 60
        val rem = minutes % 60
        return when {
            hours == 0 -> "${rem}m"
            rem == 0 -> "${hours}h"
            else -> "${hours}h ${rem}m"
        }
    }
}
