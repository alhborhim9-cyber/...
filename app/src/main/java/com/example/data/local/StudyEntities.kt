package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.SavedQuiz
import com.example.data.model.StudySessionLog
import com.example.data.model.StudyStage
import com.example.data.model.StudyTask
import com.example.data.model.TimerPreferences
import com.google.firebase.Timestamp
import org.json.JSONArray
import org.json.JSONObject
import java.util.Date

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subject: String,
    val priority: String,
    val status: String,
    val targetMinutes: Int,
    val currentStageIndex: Int,
    val completedStagesCount: Int,
    val stagesJson: String,
    val notes: String?,
    val createdAtMs: Long,
    val updatedAtMs: Long
) {
    fun toModel(): StudyTask = StudyTask(
        id = id,
        userId = "local",
        title = title,
        subject = subject,
        priority = priority,
        status = status,
        targetMinutes = targetMinutes,
        currentStageIndex = currentStageIndex,
        completedStagesCount = completedStagesCount,
        stages = decodeStages(stagesJson),
        notes = notes,
        createdAt = Timestamp(Date(createdAtMs)),
        updatedAt = Timestamp(Date(updatedAtMs))
    )
}

@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey val id: String,
    val taskId: String?,
    val taskTitle: String,
    val subject: String,
    val stageType: String,
    val durationMinutes: Int,
    val dayKey: String,
    val createdAtMs: Long
) {
    fun toModel(): StudySessionLog = StudySessionLog(
        id = id,
        userId = "local",
        taskId = taskId,
        taskTitle = taskTitle,
        subject = subject,
        stageType = stageType,
        durationMinutes = durationMinutes,
        dayKey = dayKey,
        createdAt = Timestamp(Date(createdAtMs))
    )
}

@Entity(tableName = "preferences")
data class PreferencesEntity(
    @PrimaryKey val id: Int = 1,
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
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    fun toModel(): TimerPreferences = TimerPreferences(
        userId = "local",
        prepMinutes = prepMinutes,
        studyMinutes = studyMinutes,
        shortBreakMinutes = shortBreakMinutes,
        longBreakMinutes = longBreakMinutes,
        reviewMinutes = reviewMinutes,
        dailyGoalMinutes = dailyGoalMinutes,
        autoAdvance = autoAdvance,
        soundEnabled = soundEnabled,
        darkMode = darkMode,
        language = language,
        updatedAt = Timestamp(Date(updatedAtMs))
    )
}

@Entity(tableName = "quizzes")
data class QuizEntity(
    @PrimaryKey val id: String,
    val topic: String,
    val subject: String,
    val score: Int,
    val totalQuestions: Int,
    val createdAtMs: Long
) {
    fun toModel(): SavedQuiz = SavedQuiz(
        id = id,
        userId = "local",
        topic = topic,
        subject = subject,
        score = score,
        totalQuestions = totalQuestions,
        createdAt = Timestamp(Date(createdAtMs))
    )
}

fun encodeStages(stages: List<StudyStage>): String {
    val array = JSONArray()
    stages.forEach { st ->
        array.put(
            JSONObject().apply {
                put("id", st.id)
                put("title", st.title)
                put("description", st.description)
                put("durationMinutes", st.durationMinutes)
                put("type", st.type)
                put("done", st.done)
            }
        )
    }
    return array.toString()
}

fun decodeStages(json: String): List<StudyStage> {
    if (json.isBlank()) return emptyList()
    return try {
        val array = JSONArray(json)
        (0 until array.length()).map { idx ->
            val obj = array.getJSONObject(idx)
            StudyStage(
                id = obj.optString("id", "st_$idx"),
                title = obj.optString("title", "Study Session"),
                description = obj.optString("description", ""),
                durationMinutes = obj.optInt("durationMinutes", 25),
                type = obj.optString("type", "STUDY"),
                done = obj.optBoolean("done", false)
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}
