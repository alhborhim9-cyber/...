package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.model.UiState
import com.example.data.repository.StudyRepository
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalStrings
import com.example.ui.i18n.StudyStrings
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.TimerScreen
import com.example.viewmodel.AssistantViewModel
import com.example.viewmodel.StudyFlowViewModel

enum class StudyDestination(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD("dashboard", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    TIMER("timer", Icons.Rounded.Timer, Icons.Outlined.Timer),
    TASKS("tasks", Icons.Rounded.Checklist, Icons.Outlined.Checklist),
    ASSISTANT("assistant", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    SETTINGS("settings", Icons.Rounded.Settings, Icons.Outlined.Settings);

    fun label(strings: StudyStrings): String = when (this) {
        DASHBOARD -> strings.navHome
        TIMER -> strings.navTimer
        TASKS -> strings.navTasks
        ASSISTANT -> strings.navAi
        SETTINGS -> strings.navSettings
    }
}

@Composable
fun StudyFlowMainApp(
    onDarkModeChanged: (Boolean) -> Unit,
    onLanguageChanged: (AppLanguage) -> Unit
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val strings = LocalStrings.current

    val studyViewModel: StudyFlowViewModel = viewModel(
        factory = viewModelFactory {
            initializer { StudyFlowViewModel(StudyRepository(appContext), appContext) }
        }
    )
    val assistantViewModel: AssistantViewModel = viewModel(
        factory = viewModelFactory {
            initializer { AssistantViewModel() }
        }
    )

    val tasksUiState by studyViewModel.tasksState.collectAsStateWithLifecycle()
    val sessionsUiState by studyViewModel.sessionsState.collectAsStateWithLifecycle()
    val preferences by studyViewModel.preferences.collectAsStateWithLifecycle()
    val metrics by studyViewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val timerState by studyViewModel.timerState.collectAsStateWithLifecycle()
    val quizzes by studyViewModel.quizzes.collectAsStateWithLifecycle()

    val chatMessages by assistantViewModel.messages.collectAsStateWithLifecycle()
    val chatBusy by assistantViewModel.chatBusy.collectAsStateWithLifecycle()
    val breakdownState by assistantViewModel.breakdownState.collectAsStateWithLifecycle()
    val quizState by assistantViewModel.quizState.collectAsStateWithLifecycle()
    val insightsState by assistantViewModel.insightsState.collectAsStateWithLifecycle()

    val tasks = (tasksUiState as? UiState.Success)?.data.orEmpty()
    val sessions = (sessionsUiState as? UiState.Success)?.data.orEmpty()

    var currentDest by rememberSaveable { mutableStateOf(StudyDestination.DASHBOARD) }
    var triggerCreateTask by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val currentLanguage = AppLanguage.fromCode(preferences.language)

    LaunchedEffect(preferences.darkMode) {
        onDarkModeChanged(preferences.darkMode)
    }

    LaunchedEffect(currentLanguage) {
        onLanguageChanged(currentLanguage)
        assistantViewModel.syncWelcomeLanguage(currentLanguage)
    }

    LaunchedEffect(studyViewModel) {
        studyViewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (currentDest != StudyDestination.DASHBOARD) {
        BackHandler { currentDest = StudyDestination.DASHBOARD }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!isWideScreen) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        StudyDestination.entries.forEach { dest ->
                            val selected = currentDest == dest
                            val label = dest.label(strings)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentDest = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWideScreen) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        header = {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(vertical = 12.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.studyflow_icon_foreground_1798065008021),
                                    contentDescription = "StudyFlow icon",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "StudyFlow",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        StudyDestination.entries.forEach { dest ->
                            val selected = currentDest == dest
                            val label = dest.label(strings)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentDest = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("rail_${dest.route}")
                            )
                        }
                    }
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    Crossfade(targetState = currentDest, label = "studyflow_nav") { dest ->
                        when (dest) {
                            StudyDestination.DASHBOARD -> DashboardScreen(
                                metrics = metrics,
                                prefs = preferences,
                                tasks = tasks,
                                recentSessions = sessions,
                                isWideScreen = isWideScreen,
                                onToggleLanguage = {
                                    val next = if (currentLanguage == AppLanguage.AR) AppLanguage.EN else AppLanguage.AR
                                    studyViewModel.savePreferences(preferences.copy(language = next.code))
                                },
                                onStartFocus = { task ->
                                    if (task != null) studyViewModel.loadTaskIntoTimer(task, null)
                                    currentDest = StudyDestination.TIMER
                                },
                                onCreateTaskClick = {
                                    triggerCreateTask = true
                                    currentDest = StudyDestination.TASKS
                                },
                                onOpenAssistantClick = {
                                    currentDest = StudyDestination.ASSISTANT
                                }
                            )

                            StudyDestination.TIMER -> TimerScreen(
                                timerState = timerState,
                                prefs = preferences,
                                tasks = tasks,
                                onStartOrResume = { studyViewModel.startOrResumeTimer() },
                                onPause = { studyViewModel.pauseTimer() },
                                onReset = { studyViewModel.resetStageTimer() },
                                onSkipNext = { studyViewModel.skipStage() },
                                onSkipPrev = { studyViewModel.previousStage() },
                                onSelectStage = { studyViewModel.selectStage(it) },
                                onSelectTask = { task ->
                                    if (task == null) studyViewModel.detachToQuickSession()
                                    else studyViewModel.loadTaskIntoTimer(task, null)
                                },
                                onToggleAutoAdvance = { enabled ->
                                    studyViewModel.savePreferences(preferences.copy(autoAdvance = enabled))
                                },
                                onToggleSound = { enabled ->
                                    studyViewModel.savePreferences(preferences.copy(soundEnabled = enabled))
                                }
                            )

                            StudyDestination.TASKS -> TasksScreen(
                                tasks = tasks,
                                prefs = preferences,
                                externalShowCreate = triggerCreateTask,
                                onExternalCreateHandled = { triggerCreateTask = false },
                                onCreateTask = { title, subject, priority, preset, notes, launch ->
                                    studyViewModel.createTaskWithPlan(title, subject, priority, preset, notes, launch)
                                    if (launch) currentDest = StudyDestination.TIMER
                                },
                                onUpdateTask = { task, title, subject, priority, preset, notes ->
                                    studyViewModel.updateTask(task, title, subject, priority, preset, notes)
                                },
                                onDeleteTask = { studyViewModel.deleteTask(it) },
                                onToggleCompleted = { studyViewModel.toggleTaskCompleted(it) },
                                onToggleStageDone = { task, idx -> studyViewModel.toggleStageDone(task, idx) },
                                onStartTaskTimer = { task, idx ->
                                    studyViewModel.loadTaskIntoTimer(task, idx)
                                    currentDest = StudyDestination.TIMER
                                }
                            )

                            StudyDestination.ASSISTANT -> AssistantScreen(
                                messages = chatMessages,
                                chatBusy = chatBusy,
                                breakdownState = breakdownState,
                                quizState = quizState,
                                insightsState = insightsState,
                                metrics = metrics,
                                tasks = tasks,
                                savedQuizzes = quizzes,
                                onSendChat = { assistantViewModel.sendChatMessage(it, currentLanguage.code) },
                                onClearChat = { assistantViewModel.clearChat(currentLanguage) },
                                onBreakDownLesson = { topic, subj, mins ->
                                    assistantViewModel.generateLessonBreakdown(topic, subj, mins, currentLanguage.code)
                                },
                                onAddSuggestedTask = { suggestion ->
                                    studyViewModel.addSuggestedSubTask(
                                        title = suggestion.title,
                                        subject = suggestion.subject,
                                        priority = suggestion.priority,
                                        estimatedMinutes = suggestion.estimatedMinutes,
                                        focusTip = suggestion.focusTip
                                    )
                                },
                                onGenerateQuiz = { topic, subj, count ->
                                    assistantViewModel.generateQuiz(topic, subj, count, currentLanguage.code)
                                },
                                onSaveQuizScore = { topic, subj, score, total ->
                                    studyViewModel.recordQuizScore(topic, subj, score, total)
                                },
                                onResetQuiz = { assistantViewModel.resetQuiz() },
                                onGenerateInsights = { topic, subj, active ->
                                    assistantViewModel.generateInsights(topic, subj, metrics, active, currentLanguage.code)
                                }
                            )

                            StudyDestination.SETTINGS -> SettingsScreen(
                                prefs = preferences,
                                onSavePreferences = { studyViewModel.savePreferences(it) }
                            )
                        }
                    }
                }
            }
        }
    }
}
