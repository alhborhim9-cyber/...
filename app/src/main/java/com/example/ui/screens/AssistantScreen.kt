package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AiResultState
import com.example.data.model.ChatMessage
import com.example.data.model.LessonBreakdownResult
import com.example.data.model.SavedQuiz
import com.example.data.model.StudyInsightsResult
import com.example.data.model.StudyQuiz
import com.example.data.model.StudySubjects
import com.example.data.model.StudyTask
import com.example.data.model.SubTaskSuggestion
import com.example.data.model.TaskStatus
import com.example.domain.DashboardMetrics
import com.example.ui.components.GlassCard
import com.example.ui.components.PriorityBadge
import com.example.ui.components.SubjectChipBadge
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.AmberStreak
import com.example.ui.theme.CyanPrep
import com.example.ui.theme.EmeraldBreak
import com.example.ui.theme.RoseUrgent
import com.example.ui.theme.VioletPrimary
import kotlin.math.roundToInt

private enum class AssistantTab {
    COACH,
    PLANNER,
    QUIZ,
    INSIGHTS
}

@Composable
fun AssistantScreen(
    messages: List<ChatMessage>,
    chatBusy: Boolean,
    breakdownState: AiResultState<LessonBreakdownResult>,
    quizState: AiResultState<StudyQuiz>,
    insightsState: AiResultState<StudyInsightsResult>,
    metrics: DashboardMetrics,
    tasks: List<StudyTask>,
    savedQuizzes: List<SavedQuiz>,
    onSendChat: (String) -> Unit,
    onClearChat: () -> Unit,
    onBreakDownLesson: (topic: String, subject: String, minutes: Int) -> Unit,
    onAddSuggestedTask: (SubTaskSuggestion) -> Unit,
    onGenerateQuiz: (topic: String, subject: String, count: Int) -> Unit,
    onSaveQuizScore: (topic: String, subject: String, score: Int, total: Int) -> Unit,
    onResetQuiz: () -> Unit,
    onGenerateInsights: (topic: String, subject: String, activeTitles: List<String>) -> Unit
) {
    val strings = LocalStrings.current
    var selectedTab by remember { mutableStateOf(AssistantTab.COACH) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 900.dp)
            .padding(top = 14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = strings.assistantTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = strings.assistantSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (selectedTab == AssistantTab.COACH) {
                IconButton(
                    onClick = onClearChat,
                    enabled = !chatBusy,
                    modifier = Modifier.testTag("assistant_clear_chat_button")
                ) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear chat")
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        ScrollableTabRow(
            selectedTabIndex = selectedTab.ordinal,
            edgePadding = 16.dp,
            containerColor = Color.Transparent,
            divider = {}
        ) {
            AssistantTab.entries.forEach { tab ->
                val tabLabel = when (tab) {
                    AssistantTab.COACH -> strings.tabCoach
                    AssistantTab.PLANNER -> strings.tabPlanner
                    AssistantTab.QUIZ -> strings.tabQuiz
                    AssistantTab.INSIGHTS -> strings.tabInsights
                }
                Tab(
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
                    text = { Text(tabLabel, fontWeight = if (selectedTab == tab) FontWeight.Bold else FontWeight.Medium) },
                    modifier = Modifier.testTag("assistant_tab_${tab.name.lowercase()}")
                )
            }
        }

        when (selectedTab) {
            AssistantTab.COACH -> CoachChatTab(
                messages = messages,
                chatBusy = chatBusy,
                onSend = onSendChat
            )
            AssistantTab.PLANNER -> LessonPlannerTab(
                state = breakdownState,
                onGenerate = onBreakDownLesson,
                onAddTask = onAddSuggestedTask
            )
            AssistantTab.QUIZ -> QuizStudioTab(
                state = quizState,
                savedQuizzes = savedQuizzes,
                onGenerate = onGenerateQuiz,
                onSaveScore = onSaveQuizScore,
                onReset = onResetQuiz
            )
            AssistantTab.INSIGHTS -> InsightsTab(
                state = insightsState,
                metrics = metrics,
                tasks = tasks,
                onGenerate = { topic, subj ->
                    val active = tasks.filter { it.taskStatus != TaskStatus.COMPLETED }.map { it.title }
                    onGenerateInsights(topic, subj, active)
                }
            )
        }
    }
}

@Composable
private fun CoachChatTab(
    messages: List<ChatMessage>,
    chatBusy: Boolean,
    onSend: (String) -> Unit
) {
    val strings = LocalStrings.current
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (msg.fromUser) 18.dp else 4.dp,
                            bottomEnd = if (msg.fromUser) 4.dp else 18.dp
                        ),
                        color = if (msg.fromUser) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.widthIn(max = 310.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            if (msg.streaming && msg.text.isEmpty()) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (msg.fromUser) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick prompt suggestions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(strings.quickPrompt1, strings.quickPrompt2).forEach { prompt ->
                FilterChip(
                    selected = false,
                    onClick = { onSend(prompt) },
                    enabled = !chatBusy,
                    label = { Text(prompt, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text(strings.askCoachHint) },
                singleLine = false,
                maxLines = 3,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("assistant_chat_input")
            )
            Spacer(Modifier.width(8.dp))
            FilledIconButton(
                onClick = {
                    if (input.isNotBlank()) {
                        onSend(input)
                        input = ""
                    }
                },
                enabled = !chatBusy && input.isNotBlank(),
                modifier = Modifier
                    .size(50.dp)
                    .testTag("assistant_chat_send_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send message")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LessonPlannerTab(
    state: AiResultState<LessonBreakdownResult>,
    onGenerate: (topic: String, subject: String, minutes: Int) -> Unit,
    onAddTask: (SubTaskSuggestion) -> Unit
) {
    val strings = LocalStrings.current
    var topic by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf(StudySubjects.first()) }
    var minutes by remember { mutableStateOf(120f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        GlassCard {
            Text(
                text = strings.plannerHeading,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = topic,
                onValueChange = { topic = it },
                label = { Text(strings.lessonTitleLabel) },
                placeholder = { Text(strings.lessonTitleHint) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("planner_topic_input")
            )
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StudySubjects.take(6).forEach { s ->
                    FilterChip(
                        selected = subject == s,
                        onClick = { subject = s },
                        label = { Text(strings.subjectDisplay(s), style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = strings.totalTimeAvailable(minutes.roundToInt()),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Slider(
                value = minutes,
                onValueChange = { minutes = it },
                valueRange = 45f..240f,
                steps = 12
            )
            Button(
                onClick = { onGenerate(topic, subject, minutes.roundToInt()) },
                enabled = state !is AiResultState.Loading,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("planner_generate_button")
            ) {
                Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.generateStudyPlan)
            }
        }

        when (state) {
            AiResultState.Idle -> Unit
            AiResultState.Loading -> LoadingCard(strings.breakingDownLoading)
            is AiResultState.Error -> ErrorCard(state.message)
            is AiResultState.Success -> {
                GlassCard(accentBorder = VioletPrimary.copy(alpha = 0.35f)) {
                    Text(
                        text = state.data.overview,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${strings.tipPrefix} ${state.data.recommendedOrderNote}",
                        style = MaterialTheme.typography.bodySmall,
                        color = CyanPrep
                    )
                }
                state.data.tasks.forEach { sub ->
                    GlassCard(contentPadding = 16.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SubjectChipBadge(sub.subject)
                            PriorityBadge(sub.priority)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = sub.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = sub.focusTip,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "~${sub.estimatedMinutes} ${strings.minShort}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            FilledTonalButton(onClick = { onAddTask(sub) }) {
                                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.addTask)
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuizStudioTab(
    state: AiResultState<StudyQuiz>,
    savedQuizzes: List<SavedQuiz>,
    onGenerate: (topic: String, subject: String, count: Int) -> Unit,
    onSaveScore: (topic: String, subject: String, score: Int, total: Int) -> Unit,
    onReset: () -> Unit
) {
    val strings = LocalStrings.current
    var topic by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf(StudySubjects.first()) }
    var questionCount by remember { mutableIntStateOf(5) }
    val selectedAnswers = remember(state) { mutableStateMapOf<Int, Int>() }
    var scoreSubmitted by remember(state) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (state !is AiResultState.Success) {
            GlassCard {
                Text(
                    text = strings.generateQuizHeading,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text(strings.quizTopicLabel) },
                    placeholder = { Text(strings.quizTopicHint) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quiz_topic_input")
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StudySubjects.take(6).forEach { s ->
                        FilterChip(
                            selected = subject == s,
                            onClick = { subject = s },
                            label = { Text(strings.subjectDisplay(s), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 5, 7).forEach { c ->
                        FilterChip(
                            selected = questionCount == c,
                            onClick = { questionCount = c },
                            label = { Text(strings.questionsCountChip(c)) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { onGenerate(topic, subject, questionCount) },
                    enabled = state !is AiResultState.Loading,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quiz_generate_button")
                ) {
                    Icon(Icons.Rounded.Quiz, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.createQuiz)
                }
            }
        }

        when (state) {
            AiResultState.Idle -> {
                if (savedQuizzes.isNotEmpty()) {
                    Text(strings.recentQuizScores, style = MaterialTheme.typography.titleMedium)
                    savedQuizzes.take(5).forEach { q ->
                        GlassCard(contentPadding = 14.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(q.topic, style = MaterialTheme.typography.titleSmall)
                                    Text(strings.subjectDisplay(q.subject), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    text = "${q.score}/${q.totalQuestions}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = EmeraldBreak,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
            AiResultState.Loading -> LoadingCard(strings.craftingQuizLoading)
            is AiResultState.Error -> ErrorCard(state.message)
            is AiResultState.Success -> {
                val quiz = state.data
                val correctCount = quiz.questions.indices.count { idx ->
                    selectedAnswers[idx] == quiz.questions[idx].correctIndex
                }
                val allAnswered = selectedAnswers.size == quiz.questions.size
                if (allAnswered && !scoreSubmitted) {
                    LaunchedEffect(quiz) {
                        scoreSubmitted = true
                        onSaveScore(quiz.topic, quiz.subject, correctCount, quiz.questions.size)
                    }
                }

                GlassCard(accentBorder = VioletPrimary.copy(alpha = 0.4f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(quiz.topic, style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = strings.quizScoreLine(correctCount, quiz.questions.size, selectedAnswers.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = onReset) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "New quiz")
                        }
                    }
                }

                quiz.questions.forEachIndexed { qIdx, q ->
                    val chosen = selectedAnswers[qIdx]
                    GlassCard(contentPadding = 16.dp) {
                        Text(
                            text = "${qIdx + 1}. ${q.question}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(10.dp))
                        q.options.forEachIndexed { oIdx, option ->
                            val isSelected = chosen == oIdx
                            val isCorrect = oIdx == q.correctIndex
                            val bgColor = when {
                                chosen == null -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                isCorrect -> EmeraldBreak.copy(alpha = 0.2f)
                                isSelected && !isCorrect -> RoseUrgent.copy(alpha = 0.2f)
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                            }
                            val borderColor = when {
                                chosen == null -> MaterialTheme.colorScheme.outlineVariant
                                isCorrect -> EmeraldBreak
                                isSelected && !isCorrect -> RoseUrgent
                                else -> Color.Transparent
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(bgColor)
                                    .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                                    .clickable(enabled = chosen == null) { selectedAnswers[qIdx] = oIdx }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = option,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        if (chosen != null && q.explanation.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = q.explanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = CyanPrep
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InsightsTab(
    state: AiResultState<StudyInsightsResult>,
    metrics: DashboardMetrics,
    tasks: List<StudyTask>,
    onGenerate: (topic: String, subject: String) -> Unit
) {
    val strings = LocalStrings.current
    var topic by remember { mutableStateOf(tasks.firstOrNull()?.title.orEmpty()) }
    var subject by remember { mutableStateOf(tasks.firstOrNull()?.subject ?: StudySubjects.first()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        GlassCard {
            Text(
                text = strings.insightsHeading,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = strings.insightsStatsNote(metrics.todayMinutes, metrics.streakDays),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = topic,
                onValueChange = { topic = it },
                label = { Text(strings.insightsTopicLabel) },
                placeholder = { Text(strings.insightsTopicHint) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("insights_topic_input")
            )
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StudySubjects.take(6).forEach { s ->
                    FilterChip(
                        selected = subject == s,
                        onClick = { subject = s },
                        label = { Text(strings.subjectDisplay(s), style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = { onGenerate(topic, subject) },
                enabled = state !is AiResultState.Loading,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("insights_generate_button")
            ) {
                Icon(Icons.Rounded.Psychology, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.analyzeRecommend)
            }
        }

        when (state) {
            AiResultState.Idle -> Unit
            AiResultState.Loading -> LoadingCard(strings.analyzingLoading)
            is AiResultState.Error -> ErrorCard(state.message)
            is AiResultState.Success -> {
                val res = state.data
                GlassCard(accentBorder = AmberStreak.copy(alpha = 0.4f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Lightbulb, null, tint = AmberStreak)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.whatToMemorize, style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(8.dp))
                    res.toMemorize.forEach { item ->
                        Text(
                            text = "• $item",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
                GlassCard(accentBorder = CyanPrep.copy(alpha = 0.4f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Psychology, null, tint = CyanPrep)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.whatToUnderstand, style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(8.dp))
                    res.toUnderstand.forEach { item ->
                        Text(
                            text = "• $item",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
                GlassCard(accentBorder = EmeraldBreak.copy(alpha = 0.4f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = EmeraldBreak)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.progressEvaluation, style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(res.progressEvaluation, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "${strings.nextStepPrefix} ${res.nextStepRecommendation}",
                        style = MaterialTheme.typography.titleSmall,
                        color = EmeraldBreak
                    )
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun LoadingCard(text: String) {
    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(12.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ErrorCard(message: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(16.dp)
        )
    }
}
