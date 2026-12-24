package com.example.data.repository

import android.content.Context
import com.example.data.local.PreferencesEntity
import com.example.data.local.QuizEntity
import com.example.data.local.SessionEntity
import com.example.data.local.StudyDao
import com.example.data.local.StudyDatabase
import com.example.data.local.TaskEntity
import com.example.data.local.encodeStages
import com.example.data.model.SavedQuiz
import com.example.data.model.StageType
import com.example.data.model.StudySessionLog
import com.example.data.model.StudyStage
import com.example.data.model.StudyTask
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.data.model.TimerPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class StudyRepository(private val dao: StudyDao) {

    constructor(context: Context) : this(StudyDatabase.getInstance(context).studyDao())

    fun observeTasks(): Flow<List<StudyTask>> =
        dao.observeTasks().map { list -> list.map { it.toModel() } }

    fun observeSessions(): Flow<List<StudySessionLog>> =
        dao.observeSessions().map { list -> list.map { it.toModel() } }

    fun observePreferences(): Flow<TimerPreferences> =
        dao.observePreferences().map { it?.toModel() ?: TimerPreferences(userId = "local") }

    fun observeQuizzes(): Flow<List<SavedQuiz>> =
        dao.observeQuizzes().map { list -> list.map { it.toModel() } }

    suspend fun createTask(
        title: String,
        subject: String,
        priority: TaskPriority,
        stages: List<StudyStage>,
        notes: String? = null
    ): Result<String> {
        return try {
            val cleanTitle = title.trim().take(120)
            val cleanSubject = subject.trim().ifBlank { "General" }.take(40)
            require(cleanTitle.isNotEmpty()) { "Task title cannot be empty." }
            val boundedStages = stages.take(20)
            val now = System.currentTimeMillis()
            val id = UUID.randomUUID().toString()
            val entity = TaskEntity(
                id = id,
                title = cleanTitle,
                subject = cleanSubject,
                priority = priority.name,
                status = TaskStatus.TODO.name,
                targetMinutes = boundedStages.sumOf { it.durationMinutes }.coerceIn(10, 480),
                currentStageIndex = 0,
                completedStagesCount = 0,
                stagesJson = encodeStages(boundedStages),
                notes = notes?.trim()?.takeIf { it.isNotEmpty() }?.take(1000),
                createdAtMs = now,
                updatedAtMs = now
            )
            dao.upsertTask(entity)
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateTaskDetails(
        taskId: String,
        title: String,
        subject: String,
        priority: TaskPriority,
        stages: List<StudyStage>,
        notes: String?
    ): Result<Unit> {
        return try {
            val existing = dao.getTaskById(taskId)
                ?: return Result.failure(IllegalStateException("Task not found."))
            val cleanTitle = title.trim().take(120)
            val cleanSubject = subject.trim().ifBlank { "General" }.take(40)
            require(cleanTitle.isNotEmpty()) { "Task title cannot be empty." }
            val boundedStages = stages.take(20)
            val doneCount = boundedStages.count { it.done }.coerceIn(0, 20)
            val nextIdx = boundedStages.indexOfFirst { !it.done }
                .let { if (it == -1) (boundedStages.size - 1).coerceAtLeast(0) else it }
            val newStatus = when {
                boundedStages.isNotEmpty() && doneCount == boundedStages.size -> TaskStatus.COMPLETED
                doneCount > 0 -> TaskStatus.IN_PROGRESS
                else -> TaskStatus.TODO
            }
            dao.upsertTask(
                existing.copy(
                    title = cleanTitle,
                    subject = cleanSubject,
                    priority = priority.name,
                    targetMinutes = boundedStages.sumOf { it.durationMinutes }.coerceIn(10, 480),
                    stagesJson = encodeStages(boundedStages),
                    completedStagesCount = doneCount,
                    currentStageIndex = nextIdx,
                    status = newStatus.name,
                    notes = notes?.trim()?.take(1000),
                    updatedAtMs = System.currentTimeMillis()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateTaskStagesProgress(
        taskId: String,
        stages: List<StudyStage>,
        currentStageIndex: Int,
        forcedStatus: TaskStatus? = null
    ): Result<Unit> {
        return try {
            val existing = dao.getTaskById(taskId) ?: return Result.success(Unit)
            val bounded = stages.take(20)
            val doneCount = bounded.count { it.done }.coerceIn(0, 20)
            val computedStatus = forcedStatus ?: when {
                bounded.isNotEmpty() && doneCount >= bounded.size -> TaskStatus.COMPLETED
                doneCount > 0 -> TaskStatus.IN_PROGRESS
                else -> TaskStatus.TODO
            }
            dao.upsertTask(
                existing.copy(
                    stagesJson = encodeStages(bounded),
                    completedStagesCount = doneCount,
                    currentStageIndex = currentStageIndex.coerceIn(0, 20),
                    status = computedStatus.name,
                    updatedAtMs = System.currentTimeMillis()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteTask(taskId: String): Result<Unit> {
        return try {
            dao.deleteTaskById(taskId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun logSession(
        taskId: String?,
        taskTitle: String,
        subject: String,
        stageType: StageType,
        durationMinutes: Int,
        dayKey: String
    ): Result<Unit> {
        return try {
            dao.insertSession(
                SessionEntity(
                    id = UUID.randomUUID().toString(),
                    taskId = taskId,
                    taskTitle = taskTitle.trim().ifBlank { "Focus Session" }.take(120),
                    subject = subject.trim().ifBlank { "General" }.take(40),
                    stageType = stageType.name,
                    durationMinutes = durationMinutes.coerceIn(1, 180),
                    dayKey = dayKey,
                    createdAtMs = System.currentTimeMillis()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun savePreferences(prefs: TimerPreferences): Result<Unit> {
        return try {
            dao.upsertPreferences(
                PreferencesEntity(
                    id = 1,
                    prepMinutes = prefs.prepMinutes.coerceIn(1, 15),
                    studyMinutes = prefs.studyMinutes.coerceIn(5, 90),
                    shortBreakMinutes = prefs.shortBreakMinutes.coerceIn(1, 30),
                    longBreakMinutes = prefs.longBreakMinutes.coerceIn(5, 60),
                    reviewMinutes = prefs.reviewMinutes.coerceIn(2, 30),
                    dailyGoalMinutes = prefs.dailyGoalMinutes.coerceIn(15, 600),
                    autoAdvance = prefs.autoAdvance,
                    soundEnabled = prefs.soundEnabled,
                    darkMode = prefs.darkMode,
                    language = prefs.language,
                    updatedAtMs = System.currentTimeMillis()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveQuizResult(topic: String, subject: String, score: Int, total: Int): Result<Unit> {
        return try {
            val boundedTotal = total.coerceIn(1, 20)
            dao.insertQuiz(
                QuizEntity(
                    id = UUID.randomUUID().toString(),
                    topic = topic.trim().ifBlank { "Practice Quiz" }.take(120),
                    subject = subject.trim().ifBlank { "General" }.take(40),
                    score = score.coerceIn(0, boundedTotal),
                    totalQuestions = boundedTotal,
                    createdAtMs = System.currentTimeMillis()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
