package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.SavedQuiz
import com.example.data.model.StageType
import com.example.data.model.StudySessionLog
import com.example.data.model.StudyStage
import com.example.data.model.StudyTask
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.data.model.TimerPreferences
import com.example.data.model.UiState
import com.example.data.repository.StudyRepository
import com.example.domain.DashboardMetrics
import com.example.domain.PlanPreset
import com.example.domain.StudyAnalytics
import com.example.domain.StudyPlanGenerator
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.StudyStrings
import com.example.ui.i18n.stringsFor
import com.example.util.StudySoundNotifier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ActiveTimerState(
    val activeTaskId: String? = null,
    val activeTaskTitle: String = "Quick Focus Session",
    val activeSubject: String = "General",
    val stages: List<StudyStage> = StudyPlanGenerator.generate("Quick Focus Session", "General", 3),
    val currentStageIndex: Int = 0,
    val remainingSeconds: Int = 2 * 60,
    val totalStageSeconds: Int = 2 * 60,
    val running: Boolean = false,
    val paused: Boolean = false,
    val cycleCompleted: Boolean = false,
    val lastCompletedMessage: String? = null
) {
    val currentStage: StudyStage
        get() = stages.getOrElse(currentStageIndex) {
            StudyStage(
                id = "default",
                title = "Study Session 1",
                description = "Focused study block.",
                durationMinutes = 25,
                type = StageType.STUDY.name
            )
        }

    val progressFraction: Float
        get() = if (totalStageSeconds <= 0) 0f
        else ((totalStageSeconds - remainingSeconds).toFloat() / totalStageSeconds.toFloat()).coerceIn(0f, 1f)
}

class StudyFlowViewModel(
    private val repository: StudyRepository,
    private val appContext: Context
) : ViewModel() {

    private var timerJob: Job? = null

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private fun currentLanguage(): AppLanguage = AppLanguage.fromCode(preferences.value.language)
    private fun currentStrings(): StudyStrings = stringsFor(currentLanguage())

    val tasksState: StateFlow<UiState<List<StudyTask>>> = repository.observeTasks()
        .map<List<StudyTask>, UiState<List<StudyTask>>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(UiState.Error(error.message ?: "Failed to load study tasks."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val sessionsState: StateFlow<UiState<List<StudySessionLog>>> = repository.observeSessions()
        .map<List<StudySessionLog>, UiState<List<StudySessionLog>>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(UiState.Error(error.message ?: "Failed to load study sessions."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val preferences: StateFlow<TimerPreferences> = repository.observePreferences()
        .catch { error ->
            if (error is CancellationException) throw error
            emit(TimerPreferences())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), TimerPreferences())

    val quizzes: StateFlow<List<SavedQuiz>> = repository.observeQuizzes()
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(tasksState, sessionsState) { tState, sState ->
        val tasks = (tState as? UiState.Success)?.data.orEmpty()
        val sessions = (sState as? UiState.Success)?.data.orEmpty()
        StudyAnalytics.compute(tasks, sessions)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DashboardMetrics())

    private val _timerState = MutableStateFlow(ActiveTimerState())
    val timerState: StateFlow<ActiveTimerState> = _timerState.asStateFlow()

    init {
        // Keep quick focus timer durations synced with user preferences when idle and detached from a task
        viewModelScope.launch {
            preferences.collect { prefs ->
                val cur = _timerState.value
                if (!cur.running && !cur.paused && cur.activeTaskId == null) {
                    val lang = AppLanguage.fromCode(prefs.language)
                    val s = stringsFor(lang)
                    val freshStages = StudyPlanGenerator.generate(s.quickFocusSession, "General", 3, prefs, lang)
                    val safeIdx = cur.currentStageIndex.coerceIn(0, freshStages.lastIndex)
                    val durSec = freshStages[safeIdx].durationMinutes * 60
                    _timerState.value = cur.copy(
                        activeTaskTitle = s.quickFocusSession,
                        stages = freshStages,
                        currentStageIndex = safeIdx,
                        remainingSeconds = durSec,
                        totalStageSeconds = durSec
                    )
                }
            }
        }
    }

    fun loadTaskIntoTimer(task: StudyTask, stageIndex: Int? = null) {
        timerJob?.cancel()
        val stages = task.stages.ifEmpty {
            StudyPlanGenerator.generate(task.title, task.subject, 3, preferences.value)
        }
        val firstPending = stages.indexOfFirst { !it.done }.let { if (it == -1) 0 else it }
        val targetIdx = (stageIndex ?: firstPending).coerceIn(0, stages.lastIndex)
        val seconds = stages[targetIdx].durationMinutes.coerceAtLeast(1) * 60

        _timerState.value = ActiveTimerState(
            activeTaskId = task.id,
            activeTaskTitle = task.title,
            activeSubject = task.subject,
            stages = stages,
            currentStageIndex = targetIdx,
            remainingSeconds = seconds,
            totalStageSeconds = seconds,
            running = false,
            paused = false,
            cycleCompleted = false,
            lastCompletedMessage = null
        )
    }

    fun detachToQuickSession() {
        timerJob?.cancel()
        val prefs = preferences.value
        val lang = AppLanguage.fromCode(prefs.language)
        val s = stringsFor(lang)
        val stages = StudyPlanGenerator.generate(s.quickFocusSession, "General", 3, prefs, lang)
        val seconds = stages.first().durationMinutes * 60
        _timerState.value = ActiveTimerState(
            activeTaskId = null,
            activeTaskTitle = s.quickFocusSession,
            activeSubject = "General",
            stages = stages,
            currentStageIndex = 0,
            remainingSeconds = seconds,
            totalStageSeconds = seconds
        )
    }

    fun startOrResumeTimer() {
        val state = _timerState.value
        if (state.running) return
        val effectiveRemaining = if (state.remainingSeconds <= 0) state.totalStageSeconds else state.remainingSeconds
        _timerState.update {
            it.copy(
                running = true,
                paused = false,
                cycleCompleted = false,
                remainingSeconds = effectiveRemaining,
                lastCompletedMessage = null
            )
        }
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val current = _timerState.value
                if (!current.running) break
                val next = current.remainingSeconds - 1
                if (next <= 0) {
                    _timerState.update { it.copy(remainingSeconds = 0, running = false, paused = false) }
                    onStageFinished()
                    break
                } else {
                    _timerState.update { it.copy(remainingSeconds = next) }
                }
            }
        }
    }

    fun pauseTimer() {
        timerJob?.cancel()
        _timerState.update {
            if (it.running) it.copy(running = false, paused = true) else it
        }
    }

    fun resetStageTimer() {
        timerJob?.cancel()
        _timerState.update {
            it.copy(
                running = false,
                paused = false,
                cycleCompleted = false,
                remainingSeconds = it.totalStageSeconds
            )
        }
    }

    fun selectStage(index: Int) {
        timerJob?.cancel()
        _timerState.update { cur ->
            val safeIdx = index.coerceIn(0, cur.stages.lastIndex.coerceAtLeast(0))
            val sec = cur.stages[safeIdx].durationMinutes.coerceAtLeast(1) * 60
            cur.copy(
                currentStageIndex = safeIdx,
                remainingSeconds = sec,
                totalStageSeconds = sec,
                running = false,
                paused = false,
                cycleCompleted = false
            )
        }
    }

    fun skipStage() {
        val cur = _timerState.value
        if (cur.currentStageIndex < cur.stages.lastIndex) {
            selectStage(cur.currentStageIndex + 1)
        } else {
            _events.tryEmit(currentStrings().alreadyFinalStageToast)
        }
    }

    fun previousStage() {
        val cur = _timerState.value
        if (cur.currentStageIndex > 0) {
            selectStage(cur.currentStageIndex - 1)
        }
    }

    private suspend fun onStageFinished() {
        val cur = _timerState.value
        val prefs = preferences.value
        val finishedStage = cur.currentStage
        val isBreak = finishedStage.stageType.isBreak

        StudySoundNotifier.notifyStageCompleted(
            context = appContext,
            playSound = prefs.soundEnabled,
            isBreak = isBreak
        )

        // Persist session log
        repository.logSession(
            taskId = cur.activeTaskId,
            taskTitle = cur.activeTaskTitle,
            subject = cur.activeSubject,
            stageType = finishedStage.stageType,
            durationMinutes = finishedStage.durationMinutes.coerceAtLeast(1),
            dayKey = StudyAnalytics.dayKeyFor()
        )

        // Mark stage done in local list and persist to Firestore task if attached
        val updatedStages = cur.stages.mapIndexed { idx, stage ->
            if (idx == cur.currentStageIndex) stage.copy(done = true) else stage
        }
        val nextIndex = cur.currentStageIndex + 1
        val isCycleDone = nextIndex >= updatedStages.size

        if (cur.activeTaskId != null) {
            val safeNextIdx = nextIndex.coerceAtMost(updatedStages.lastIndex)
            repository.updateTaskStagesProgress(
                taskId = cur.activeTaskId,
                stages = updatedStages,
                currentStageIndex = safeNextIdx
            )
        }

        val s = stringsFor(AppLanguage.fromCode(prefs.language))
        val displayTitle = if (cur.activeTaskId == null) s.quickFocusSession else cur.activeTaskTitle
        val finishedBlock = updatedStages.take(cur.currentStageIndex + 1).count { it.stageType == StageType.STUDY }.coerceAtLeast(1)
        val finishedLabel = s.stageTitle(finishedStage.stageType, finishedBlock)
        val message = if (isCycleDone) {
            s.cycleCompleteMsg(displayTitle)
        } else {
            val nextBlock = updatedStages.take(nextIndex + 1).count { it.stageType == StageType.STUDY }.coerceAtLeast(1)
            val nextLabel = s.stageTitle(updatedStages[nextIndex].stageType, nextBlock)
            s.stageFinishedMsg(finishedLabel, nextLabel)
        }
        _events.tryEmit(message)

        if (isCycleDone) {
            _timerState.value = cur.copy(
                stages = updatedStages,
                running = false,
                paused = false,
                cycleCompleted = true,
                lastCompletedMessage = message
            )
        } else {
            val nextSec = updatedStages[nextIndex].durationMinutes.coerceAtLeast(1) * 60
            _timerState.value = cur.copy(
                stages = updatedStages,
                currentStageIndex = nextIndex,
                remainingSeconds = nextSec,
                totalStageSeconds = nextSec,
                running = false,
                paused = false,
                cycleCompleted = false,
                lastCompletedMessage = message
            )
            if (prefs.autoAdvance) {
                delay(650L)
                startOrResumeTimer()
            }
        }
    }

    fun createTaskWithPlan(
        title: String,
        subject: String,
        priority: TaskPriority,
        preset: PlanPreset,
        notes: String?,
        launchTimer: Boolean = false
    ) {
        viewModelScope.launch {
            val lang = currentLanguage()
            val s = stringsFor(lang)
            val stages = StudyPlanGenerator.generate(
                taskTitle = title.trim(),
                subject = subject,
                studyBlocks = preset.studyBlocks,
                prefs = preferences.value,
                language = lang
            )
            val result = repository.createTask(
                title = title,
                subject = subject,
                priority = priority,
                stages = stages,
                notes = notes
            )
            result.onSuccess { newId ->
                _events.tryEmit(s.planCreatedToast(stages.size))
                if (launchTimer) {
                    val tempTask = StudyTask(
                        id = newId,
                        title = title.trim(),
                        subject = subject,
                        priority = priority.name,
                        status = TaskStatus.TODO.name,
                        targetMinutes = stages.sumOf { it.durationMinutes },
                        stages = stages,
                        notes = notes
                    )
                    loadTaskIntoTimer(tempTask, 0)
                }
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Could not save task.")
            }
        }
    }

    fun addSuggestedSubTask(
        title: String,
        subject: String,
        priority: TaskPriority,
        estimatedMinutes: Int,
        focusTip: String
    ) {
        viewModelScope.launch {
            val prefs = preferences.value
            val lang = AppLanguage.fromCode(prefs.language)
            val s = stringsFor(lang)
            val blocks = StudyPlanGenerator.blocksForTargetMinutes(estimatedMinutes, prefs)
            val stages = StudyPlanGenerator.generate(title, subject, blocks, prefs, lang)
            val result = repository.createTask(
                title = title,
                subject = subject,
                priority = priority,
                stages = stages,
                notes = focusTip
            )
            result.onSuccess {
                _events.tryEmit(s.addedTaskToast(title))
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Failed to add task.")
            }
        }
    }

    fun updateTask(
        task: StudyTask,
        newTitle: String,
        newSubject: String,
        newPriority: TaskPriority,
        newPreset: PlanPreset?,
        newNotes: String?
    ) {
        viewModelScope.launch {
            val lang = currentLanguage()
            val s = stringsFor(lang)
            val stagesToSave = if (newPreset != null) {
                StudyPlanGenerator.generate(
                    taskTitle = newTitle.trim(),
                    subject = newSubject,
                    studyBlocks = newPreset.studyBlocks,
                    prefs = preferences.value,
                    language = lang
                )
            } else {
                task.stages
            }
            repository.updateTaskDetails(
                taskId = task.id,
                title = newTitle,
                subject = newSubject,
                priority = newPriority,
                stages = stagesToSave,
                notes = newNotes
            ).onSuccess {
                _events.tryEmit(s.taskUpdatedToast)
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Failed to update task.")
            }
        }
    }

    fun toggleStageDone(task: StudyTask, stageIndex: Int) {
        viewModelScope.launch {
            if (stageIndex !in task.stages.indices) return@launch
            val updated = task.stages.mapIndexed { idx, s ->
                if (idx == stageIndex) s.copy(done = !s.done) else s
            }
            val nextIdx = updated.indexOfFirst { !it.done }.let { if (it == -1) updated.lastIndex else it }
            repository.updateTaskStagesProgress(
                taskId = task.id,
                stages = updated,
                currentStageIndex = nextIdx
            ).onFailure { err ->
                _events.tryEmit(err.message ?: "Could not update stage.")
            }
            // Keep active timer synced if this task is loaded
            if (_timerState.value.activeTaskId == task.id) {
                _timerState.update { it.copy(stages = updated) }
            }
        }
    }

    fun toggleTaskCompleted(task: StudyTask) {
        viewModelScope.launch {
            val markDone = task.taskStatus != TaskStatus.COMPLETED
            val updatedStages = task.stages.map { it.copy(done = markDone) }
            repository.updateTaskStagesProgress(
                taskId = task.id,
                stages = updatedStages,
                currentStageIndex = if (markDone) updatedStages.lastIndex.coerceAtLeast(0) else 0,
                forcedStatus = if (markDone) TaskStatus.COMPLETED else TaskStatus.TODO
            ).onSuccess {
                val s = currentStrings()
                _events.tryEmit(if (markDone) s.taskCompletedToast else s.taskReopenedToast)
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Failed to update task.")
            }
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            repository.deleteTask(taskId)
                .onSuccess {
                    if (_timerState.value.activeTaskId == taskId) {
                        detachToQuickSession()
                    }
                    _events.tryEmit(currentStrings().taskDeletedToast)
                }
                .onFailure { err ->
                    _events.tryEmit(err.message ?: "Failed to delete task.")
                }
        }
    }

    fun savePreferences(updated: TimerPreferences) {
        viewModelScope.launch {
            val s = stringsFor(AppLanguage.fromCode(updated.language))
            repository.savePreferences(updated)
                .onSuccess { _events.tryEmit(s.prefsSavedToast) }
                .onFailure { err -> _events.tryEmit(err.message ?: "Failed to save preferences.") }
        }
    }

    fun recordQuizScore(topic: String, subject: String, score: Int, total: Int) {
        viewModelScope.launch {
            repository.saveQuizResult(topic, subject, score, total)
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }
}
