package com.example.data.repository

import android.util.Log
import com.example.data.model.LessonBreakdownResult
import com.example.data.model.QuizQuestion
import com.example.data.model.StudyInsightsResult
import com.example.data.model.StudyQuiz
import com.example.data.model.SubTaskSuggestion
import com.example.data.model.TaskPriority
import com.example.domain.DashboardMetrics
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "StudyAiRepo"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class StudyAiRepository {

    private val coachSystemInstruction = content {
        text(
            "You are StudyFlow's Smart Study Assistant, an encouraging, concise, practical academic tutor. " +
                "Help students break down lessons, use the Pomodoro Technique effectively, understand core concepts, " +
                "and retain key facts. Keep answers well-structured with short bullet points and clear next steps."
        )
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = coachSystemInstruction
        )

    private val primaryChatModel by lazy {
        createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private val breakdownSchema = Schema.obj(
        properties = mapOf(
            "overview" to Schema.string(description = "Brief motivating summary of the study plan"),
            "recommendedOrderNote" to Schema.string(description = "Short tip on sequencing the tasks"),
            "tasks" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Concise actionable study task title"),
                        "subject" to Schema.string(description = "Academic subject label"),
                        "priority" to Schema.enumeration(listOf("HIGH", "MEDIUM", "LOW")),
                        "estimatedMinutes" to Schema.integer(description = "Estimated study minutes between 25 and 180"),
                        "focusTip" to Schema.string(description = "One sentence tip for mastering this chunk")
                    )
                ),
                description = "3 to 5 smaller study tasks breaking down the lesson"
            )
        )
    )

    private fun createBreakdownModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = breakdownSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryBreakdownModel by lazy { createBreakdownModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackBreakdownModel by lazy { createBreakdownModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private val quizSchema = Schema.obj(
        properties = mapOf(
            "topic" to Schema.string(),
            "subject" to Schema.string(),
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string(),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Exactly 4 concise answer options"
                        ),
                        "correctIndex" to Schema.integer(description = "Zero-based index 0 to 3"),
                        "explanation" to Schema.string(description = "Short clear explanation of the right answer")
                    )
                )
            )
        )
    )

    private fun createQuizModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = quizSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryQuizModel by lazy { createQuizModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackQuizModel by lazy { createQuizModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private val insightsSchema = Schema.obj(
        properties = mapOf(
            "toMemorize" to Schema.array(
                items = Schema.string(),
                description = "3 to 5 key formulas, dates, definitions, or rules to memorize"
            ),
            "toUnderstand" to Schema.array(
                items = Schema.string(),
                description = "3 to 5 deep concepts, principles, or cause-effect ideas to understand"
            ),
            "progressEvaluation" to Schema.string(description = "Encouraging 2-3 sentence evaluation of the student's current progress"),
            "nextStepRecommendation" to Schema.string(description = "Concrete next action to take right now")
        )
    )

    private fun createInsightsModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = insightsSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryInsightsModel by lazy { createInsightsModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackInsightsModel by lazy { createInsightsModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient failure; falling back to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun languageInstruction(languageCode: String): String =
        if (languageCode == "ar") "Respond entirely in clear, natural Modern Standard Arabic (العربية الفصحى)."
        else "Respond in clear, natural English."

    suspend fun streamChatReply(
        history: List<Content>,
        userMessage: String,
        languageCode: String = "en",
        onPartial: (String) -> Unit
    ): String = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
        val chat = model.startChat(history = history)
        val buffer = StringBuilder()
        val prompt = if (languageCode == "ar") {
            "أجب باللغة العربية بأسلوب واضح ومنظم ومختصر:\n$userMessage"
        } else {
            userMessage
        }
        chat.sendMessageStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
                onPartial(buffer.toString())
            }
        }
        buffer.toString()
    }

    suspend fun breakDownLesson(
        lessonTopic: String,
        subject: String,
        availableMinutes: Int,
        languageCode: String = "en"
    ): LessonBreakdownResult {
        val prompt = """
            ${languageInstruction(languageCode)}
            Break this lesson into 3 to 5 clear, bite-sized study tasks suitable for Pomodoro sessions.
            Lesson: $lessonTopic
            Subject: $subject
            Total available time: $availableMinutes minutes
            Keep priority values strictly as HIGH, MEDIUM, or LOW.
            Keep titles concise (under 60 chars) and practical.
        """.trimIndent()

        val jsonStr = runWithFallback(primaryBreakdownModel, fallbackBreakdownModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonStr.isBlank()) throw IllegalStateException("AI returned an empty study plan.")

        val root = JSONObject(jsonStr)
        val tasksJson = root.optJSONArray("tasks")
            ?: throw IllegalStateException("AI response was missing study tasks.")
        val tasks = (0 until tasksJson.length()).mapNotNull { idx ->
            val obj = tasksJson.optJSONObject(idx) ?: return@mapNotNull null
            val taskTitle = obj.optString("title").trim()
            if (taskTitle.isEmpty()) return@mapNotNull null
            SubTaskSuggestion(
                title = taskTitle,
                subject = obj.optString("subject", subject).ifBlank { subject },
                priority = TaskPriority.fromRaw(obj.optString("priority", "MEDIUM")),
                estimatedMinutes = obj.optInt("estimatedMinutes", 60).coerceIn(25, 180),
                focusTip = obj.optString("focusTip", "")
            )
        }
        if (tasks.isEmpty()) throw IllegalStateException("AI returned no usable study tasks.")
        return LessonBreakdownResult(
            overview = root.optString("overview", ""),
            tasks = tasks,
            recommendedOrderNote = root.optString("recommendedOrderNote", "")
        )
    }

    suspend fun generateQuiz(
        topic: String,
        subject: String,
        questionCount: Int = 5,
        languageCode: String = "en"
    ): StudyQuiz {
        val safeCount = questionCount.coerceIn(3, 8)
        val prompt = """
            ${languageInstruction(languageCode)}
            Create a $safeCount-question multiple-choice practice quiz for a student.
            Topic: $topic
            Subject: $subject
            Each question must have exactly 4 concise options and a clear short explanation.
        """.trimIndent()

        val jsonStr = runWithFallback(primaryQuizModel, fallbackQuizModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonStr.isBlank()) throw IllegalStateException("AI returned an empty quiz.")

        val root = JSONObject(jsonStr)
        val qArray = root.optJSONArray("questions")
            ?: throw IllegalStateException("AI response was missing quiz questions.")
        val questions = (0 until qArray.length()).mapNotNull { idx ->
            val obj = qArray.optJSONObject(idx) ?: return@mapNotNull null
            val optsJson = obj.optJSONArray("options") ?: return@mapNotNull null
            val opts = (0 until optsJson.length()).mapNotNull { i ->
                optsJson.optString(i).takeIf { it.isNotBlank() }
            }
            val qText = obj.optString("question").trim()
            if (qText.isEmpty() || opts.size < 2) null
            else QuizQuestion(
                question = qText,
                options = opts.take(4),
                correctIndex = obj.optInt("correctIndex", 0).coerceIn(0, opts.take(4).lastIndex),
                explanation = obj.optString("explanation", "")
            )
        }
        if (questions.isEmpty()) throw IllegalStateException("Could not generate valid quiz questions.")
        return StudyQuiz(
            topic = root.optString("topic", topic).ifBlank { topic },
            subject = root.optString("subject", subject).ifBlank { subject },
            questions = questions
        )
    }

    suspend fun generateInsights(
        topic: String,
        subject: String,
        metrics: DashboardMetrics,
        activeTaskTitles: List<String>,
        languageCode: String = "en"
    ): StudyInsightsResult {
        val activeSummary = if (activeTaskTitles.isEmpty()) "none" else activeTaskTitles.take(5).joinToString("; ")
        val prompt = """
            ${languageInstruction(languageCode)}
            Analyze this study topic and the student's current progress.
            Topic to analyze: $topic (Subject: $subject)
            Student stats:
            - Today's study time: ${metrics.todayMinutes} minutes across ${metrics.todaySessions} sessions
            - Completed tasks: ${metrics.completedTasks} of ${metrics.totalTasks}
            - Daily study streak: ${metrics.streakDays} days
            - Weekly total: ${metrics.totalWeeklyMinutes} minutes
            - Active tasks: $activeSummary

            Provide:
            1) What to MEMORIZE (facts, formulas, grammar rules, dates)
            2) What to UNDERSTAND (concepts, reasoning, relationships)
            3) An honest, motivating evaluation of their current progress
            4) One concrete next step they should take immediately.
        """.trimIndent()

        val jsonStr = runWithFallback(primaryInsightsModel, fallbackInsightsModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonStr.isBlank()) throw IllegalStateException("AI returned empty study insights.")

        val root = JSONObject(jsonStr)
        val memArr = root.optJSONArray("toMemorize")
        val undArr = root.optJSONArray("toUnderstand")
        val toMemorize = if (memArr != null) (0 until memArr.length()).mapNotNull { memArr.optString(it).takeIf(String::isNotBlank) } else emptyList()
        val toUnderstand = if (undArr != null) (0 until undArr.length()).mapNotNull { undArr.optString(it).takeIf(String::isNotBlank) } else emptyList()
        return StudyInsightsResult(
            toMemorize = toMemorize,
            toUnderstand = toUnderstand,
            progressEvaluation = root.optString("progressEvaluation", ""),
            nextStepRecommendation = root.optString("nextStepRecommendation", "")
        )
    }
}
