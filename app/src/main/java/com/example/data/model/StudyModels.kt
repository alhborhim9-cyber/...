package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class StageType(val label: String, val isBreak: Boolean) {
    PREP("Preparation", false),
    STUDY("Study Session", false),
    SHORT_BREAK("Short Break", true),
    LONG_BREAK("Long Break", true),
    REVIEW("Final Review", false);

    companion object {
        fun fromRaw(raw: String?): StageType =
            entries.firstOrNull { it.name == raw } ?: STUDY
    }
}

enum class TaskPriority(val label: String) {
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low");

    companion object {
        fun fromRaw(raw: String?): TaskPriority =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class TaskStatus(val label: String) {
    TODO("To Do"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed");

    companion object {
        fun fromRaw(raw: String?): TaskStatus =
            entries.firstOrNull { it.name == raw } ?: TODO
    }
}

@Keep
@IgnoreExtraProperties
data class StudyStage(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val durationMinutes: Int = 25,
    val type: String = StageType.STUDY.name,
    val done: Boolean = false
) {
    val stageType: StageType
        get() = StageType.fromRaw(type)

    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "title" to title,
        "description" to description,
        "durationMinutes" to durationMinutes,
        "type" to type,
        "done" to done
    )
}

@Keep
@IgnoreExtraProperties
data class StudyTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = "General",
    val priority: String = TaskPriority.MEDIUM.name,
    val status: String = TaskStatus.TODO.name,
    val targetMinutes: Int = 112,
    val currentStageIndex: Int = 0,
    val completedStagesCount: Int = 0,
    val stages: List<StudyStage> = emptyList(),
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val taskPriority: TaskPriority
        get() = TaskPriority.fromRaw(priority)

    val taskStatus: TaskStatus
        get() = TaskStatus.fromRaw(status)

    val progressFraction: Float
        get() = if (stages.isEmpty()) 0f else (completedStagesCount.toFloat() / stages.size.toFloat()).coerceIn(0f, 1f)

    val currentStage: StudyStage?
        get() = stages.getOrNull(currentStageIndex.coerceIn(0, (stages.size - 1).coerceAtLeast(0)))
}

@Keep
@IgnoreExtraProperties
data class StudySessionLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val taskId: String? = null,
    val taskTitle: String = "",
    val subject: String = "General",
    val stageType: String = StageType.STUDY.name,
    val durationMinutes: Int = 25,
    val dayKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val resolvedStageType: StageType
        get() = StageType.fromRaw(stageType)
}

@Keep
@IgnoreExtraProperties
data class TimerPreferences(
    val userId: String = "",
    val prepMinutes: Int = 2,
    val studyMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val reviewMinutes: Int = 10,
    val dailyGoalMinutes: Int = 120,
    val autoAdvance: Boolean = true,
    val soundEnabled: Boolean = true,
    val darkMode: Boolean = true,
    val language: String = "en",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedQuiz(
    @DocumentId val id: String = "",
    val userId: String = "",
    val topic: String = "",
    val subject: String = "General",
    val score: Int = 0,
    val totalQuestions: Int = 5,
    @ServerTimestamp val createdAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiResultState<out T> {
    data object Idle : AiResultState<Nothing>
    data object Loading : AiResultState<Nothing>
    data class Success<T>(val data: T) : AiResultState<T>
    data class Error(val message: String) : AiResultState<Nothing>
}

data class SubTaskSuggestion(
    val title: String,
    val subject: String,
    val priority: TaskPriority,
    val estimatedMinutes: Int,
    val focusTip: String
)

data class LessonBreakdownResult(
    val overview: String,
    val tasks: List<SubTaskSuggestion>,
    val recommendedOrderNote: String
)

data class QuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class StudyQuiz(
    val topic: String,
    val subject: String,
    val questions: List<QuizQuestion>
)

data class StudyInsightsResult(
    val toMemorize: List<String>,
    val toUnderstand: List<String>,
    val progressEvaluation: String,
    val nextStepRecommendation: String
)

data class ChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val streaming: Boolean = false
)

val StudySubjects = listOf(
    "Mathematics",
    "Physics",
    "Arabic",
    "History",
    "Biology",
    "Chemistry",
    "English",
    "Computer Science",
    "Literature",
    "General"
)
