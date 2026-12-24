package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AiResultState
import com.example.data.model.ChatMessage
import com.example.data.model.LessonBreakdownResult
import com.example.data.model.StudyInsightsResult
import com.example.data.model.StudyQuiz
import com.example.data.repository.StudyAiRepository
import com.example.domain.DashboardMetrics
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.stringsFor
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "AssistantViewModel"

class AssistantViewModel(
    private val aiRepository: StudyAiRepository = StudyAiRepository()
) : ViewModel() {

    private val chatHistory = mutableListOf<Content>()

    private val _messages = MutableStateFlow(
        listOf(
            ChatMessage(
                id = "welcome",
                fromUser = false,
                text = stringsFor(AppLanguage.EN).welcomeChatMessage
            )
        )
    )
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _chatBusy = MutableStateFlow(false)
    val chatBusy: StateFlow<Boolean> = _chatBusy.asStateFlow()

    private val _breakdownState = MutableStateFlow<AiResultState<LessonBreakdownResult>>(AiResultState.Idle)
    val breakdownState: StateFlow<AiResultState<LessonBreakdownResult>> = _breakdownState.asStateFlow()

    private val _quizState = MutableStateFlow<AiResultState<StudyQuiz>>(AiResultState.Idle)
    val quizState: StateFlow<AiResultState<StudyQuiz>> = _quizState.asStateFlow()

    private val _insightsState = MutableStateFlow<AiResultState<StudyInsightsResult>>(AiResultState.Idle)
    val insightsState: StateFlow<AiResultState<StudyInsightsResult>> = _insightsState.asStateFlow()

    fun syncWelcomeLanguage(language: AppLanguage) {
        val cur = _messages.value
        if (cur.size == 1 && cur.first().id == "welcome") {
            _messages.value = listOf(
                cur.first().copy(text = stringsFor(language).welcomeChatMessage)
            )
        }
    }

    fun sendChatMessage(rawText: String, languageCode: String = "en") {
        val text = rawText.trim()
        if (text.isEmpty() || _chatBusy.value) return

        val userMsgId = UUID.randomUUID().toString()
        val aiMsgId = UUID.randomUUID().toString()

        _messages.update {
            it + ChatMessage(id = userMsgId, fromUser = true, text = text) +
                ChatMessage(id = aiMsgId, fromUser = false, text = "", streaming = true)
        }
        _chatBusy.value = true

        viewModelScope.launch {
            try {
                val reply = aiRepository.streamChatReply(
                    history = chatHistory.toList(),
                    userMessage = text,
                    languageCode = languageCode,
                    onPartial = { partial ->
                        _messages.update { list ->
                            list.map { if (it.id == aiMsgId) it.copy(text = partial, streaming = true) else it }
                        }
                    }
                )
                if (reply.isNotBlank()) {
                    chatHistory.add(content("user") { text(text) })
                    chatHistory.add(content("model") { text(reply) })
                    _messages.update { list ->
                        list.map { if (it.id == aiMsgId) it.copy(text = reply, streaming = false) else it }
                    }
                } else {
                    _messages.update { list ->
                        list.map {
                            if (it.id == aiMsgId) {
                                it.copy(
                                    text = if (languageCode == "ar") "وصلت استجابة فارغة، حاول مرة أخرى."
                                    else "I received an empty response. Please try asking again.",
                                    streaming = false
                                )
                            } else it
                        }
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out", e)
                replaceAiError(aiMsgId, if (languageCode == "ar") "انتهت مهلة الطلب. حاول مجدداً." else "The request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat failed", e)
                replaceAiError(aiMsgId, formatAiError(e, languageCode, "Couldn't reach the Study Assistant."))
            } finally {
                _chatBusy.value = false
            }
        }
    }

    private fun formatAiError(e: Exception, languageCode: String, fallback: String): String {
        val raw = e.localizedMessage?.trim().orEmpty()
        val lower = raw.lowercase()
        return when {
            e is ResponseStoppedException -> {
                if (languageCode == "ar") "تم إيقاف الرد قبل اكتماله ($raw). حاول بطلب أقصر."
                else "The response stopped early ($raw). Try a shorter prompt."
            }
            "app check" in lower || "403" in lower -> {
                if (languageCode == "ar") "فشل التحقق من خدمة الذكاء الاصطناعي (App Check / 403): $raw"
                else "AI service authentication failed (App Check / 403): $raw"
            }
            raw.isNotEmpty() -> raw
            else -> fallback
        }
    }

    private fun replaceAiError(aiMsgId: String, message: String) {
        _messages.update { list ->
            list.map {
                if (it.id == aiMsgId) it.copy(text = message, streaming = false) else it
            }
        }
    }

    fun clearChat(language: AppLanguage = AppLanguage.EN) {
        if (_chatBusy.value) return
        chatHistory.clear()
        _messages.value = listOf(
            ChatMessage(
                id = UUID.randomUUID().toString(),
                fromUser = false,
                text = stringsFor(language).freshChatMessage
            )
        )
    }

    fun generateLessonBreakdown(lesson: String, subject: String, minutes: Int, languageCode: String = "en") {
        val clean = lesson.trim()
        if (clean.isEmpty()) {
            _breakdownState.value = AiResultState.Error(
                if (languageCode == "ar") "أدخل عنوان الدرس أو الفصل أولاً." else "Enter a lesson or chapter topic first."
            )
            return
        }
        _breakdownState.value = AiResultState.Loading
        viewModelScope.launch {
            try {
                val result = aiRepository.breakDownLesson(clean, subject, minutes, languageCode)
                _breakdownState.value = AiResultState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Lesson breakdown timed out", e)
                _breakdownState.value = AiResultState.Error(
                    if (languageCode == "ar") "انتهت مهلة توليد الخطة. حاول مجدداً." else "Plan generation timed out. Please retry."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Lesson breakdown failed", e)
                _breakdownState.value = AiResultState.Error(
                    formatAiError(e, languageCode, "Failed to break down lesson.")
                )
            }
        }
    }

    fun generateQuiz(topic: String, subject: String, count: Int, languageCode: String = "en") {
        val clean = topic.trim()
        if (clean.isEmpty()) {
            _quizState.value = AiResultState.Error(
                if (languageCode == "ar") "أدخل موضوعاً لإنشاء الاختبار." else "Enter a topic to generate practice questions."
            )
            return
        }
        _quizState.value = AiResultState.Loading
        viewModelScope.launch {
            try {
                val quiz = aiRepository.generateQuiz(clean, subject, count, languageCode)
                _quizState.value = AiResultState.Success(quiz)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Quiz generation timed out", e)
                _quizState.value = AiResultState.Error(
                    if (languageCode == "ar") "انتهت مهلة إنشاء الاختبار. حاول مجدداً." else "Quiz generation timed out. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Quiz generation failed", e)
                _quizState.value = AiResultState.Error(
                    formatAiError(e, languageCode, "Failed to generate quiz.")
                )
            }
        }
    }

    fun resetQuiz() {
        _quizState.value = AiResultState.Idle
    }

    fun generateInsights(
        topic: String,
        subject: String,
        metrics: DashboardMetrics,
        activeTaskTitles: List<String>,
        languageCode: String = "en"
    ) {
        val clean = topic.trim()
        if (clean.isEmpty()) {
            _insightsState.value = AiResultState.Error(
                if (languageCode == "ar") "أدخل درساً أو موضوعاً لتحليله." else "Enter a lesson or topic to analyze."
            )
            return
        }
        _insightsState.value = AiResultState.Loading
        viewModelScope.launch {
            try {
                val result = aiRepository.generateInsights(clean, subject, metrics, activeTaskTitles, languageCode)
                _insightsState.value = AiResultState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Insights generation timed out", e)
                _insightsState.value = AiResultState.Error(
                    if (languageCode == "ar") "انتهت مهلة التحليل. حاول مجدداً." else "Analysis timed out. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Insights generation failed", e)
                _insightsState.value = AiResultState.Error(
                    formatAiError(e, languageCode, "Failed to analyze study topic.")
                )
            }
        }
    }
}
