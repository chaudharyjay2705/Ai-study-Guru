package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.GeneratedQuiz
import com.example.data.QuizAttempt
import com.example.data.QuizMode
import com.example.data.StudyCatalog
import com.example.data.UiState
import com.example.data.formatDurationSeconds
import com.example.ui.components.AiPulseLoader
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LanguageSegmentedToggle
import com.example.ui.components.StudyCard
import com.example.ui.components.SubScreenHeader
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.ErrorCoralSoft
import com.example.ui.theme.PastelPurpleSoft
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PrimaryPurpleDeep
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenSoft
import kotlinx.coroutines.delay

@Composable
fun QuizScreen(
    mode: QuizMode,
    quizState: UiState<GeneratedQuiz>,
    recentAttempts: List<QuizAttempt>,
    defaultLanguage: AppLanguage,
    onBack: () -> Unit,
    onGenerate: (String, String, Int, AppLanguage, QuizMode) -> Unit,
    onReset: () -> Unit,
    onRecordAttempt: (QuizMode, String, String, Int, Int, Int, AppLanguage) -> Unit
) {
    var topic by remember { mutableStateOf("") }
    var selectedSubject by remember { mutableStateOf(StudyCatalog.subjects.first()) }
    var questionCount by remember { mutableIntStateOf(if (mode == QuizMode.MOCK_TEST) 10 else 5) }
    var timerEnabled by remember { mutableStateOf(mode == QuizMode.MOCK_TEST) }
    var timerMinutes by remember { mutableIntStateOf(if (mode == QuizMode.MOCK_TEST) 10 else 5) }
    var language by remember(defaultLanguage) { mutableStateOf(defaultLanguage) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenHeader(
            title = if (mode == QuizMode.MOCK_TEST) "Mock Tests" else "AI Quiz Maker",
            subtitle = if (mode == QuizMode.MOCK_TEST) "Timed practice & performance analysis" else "Instant feedback & clear explanations",
            onBack = {
                onReset()
                onBack()
            }
        )

        when (quizState) {
            is UiState.Idle, is UiState.Loading, is UiState.Error, is UiState.Streaming -> {
                QuizSetupContent(
                    mode = mode,
                    topic = topic,
                    onTopicChange = { topic = it },
                    selectedSubject = selectedSubject,
                    onSubjectChange = { selectedSubject = it },
                    questionCount = questionCount,
                    onQuestionCountChange = { questionCount = it },
                    timerEnabled = timerEnabled,
                    onTimerToggle = { timerEnabled = it },
                    timerMinutes = timerMinutes,
                    onTimerMinutesChange = { timerMinutes = it },
                    language = language,
                    onLanguageChange = { language = it },
                    quizState = quizState,
                    recentAttempts = recentAttempts.filter { it.mode == mode.name }.take(3),
                    onGenerate = {
                        onGenerate(topic, selectedSubject, questionCount, language, mode)
                    }
                )
            }
            is UiState.Success -> {
                ActiveQuizRunner(
                    quiz = quizState.data,
                    timerEnabled = timerEnabled,
                    totalTimerSeconds = timerMinutes * 60,
                    onRetry = {
                        onReset()
                    },
                    onDone = {
                        onReset()
                        onBack()
                    },
                    onFinished = { score, total, elapsedSeconds ->
                        onRecordAttempt(
                            mode,
                            quizState.data.topic,
                            quizState.data.subject,
                            score,
                            total,
                            elapsedSeconds,
                            quizState.data.language
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun QuizSetupContent(
    mode: QuizMode,
    topic: String,
    onTopicChange: (String) -> Unit,
    selectedSubject: String,
    onSubjectChange: (String) -> Unit,
    questionCount: Int,
    onQuestionCountChange: (Int) -> Unit,
    timerEnabled: Boolean,
    onTimerToggle: (Boolean) -> Unit,
    timerMinutes: Int,
    onTimerMinutesChange: (Int) -> Unit,
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    quizState: UiState<GeneratedQuiz>,
    recentAttempts: List<QuizAttempt>,
    onGenerate: () -> Unit
) {
    val isLoading = quizState is UiState.Loading

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Banner (inspired by reference image 5)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(Brush.linearGradient(listOf(PrimaryPurpleDeep, PrimaryPurple)))
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (mode == QuizMode.MOCK_TEST) "Ace Your Next Exam" else "Test Your Knowledge",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                        Text(
                            text = if (mode == QuizMode.MOCK_TEST) {
                                "Pick a subject, configure timer & questions, and analyze your accuracy."
                            } else {
                                "Generate custom MCQs from any topic with step-by-step explanations."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (mode == QuizMode.MOCK_TEST) Icons.Rounded.Timer else Icons.Rounded.Quiz,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }
        }

        // Configuration Card
        item {
            StudyCard(elevationDp = 3, cornerDp = 26) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Choose Subject", style = MaterialTheme.typography.titleSmall)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(StudyCatalog.subjects) { subject ->
                                FilterChip(
                                    selected = selectedSubject == subject,
                                    onClick = { onSubjectChange(subject) },
                                    label = { Text(subject) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                                    )
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = topic,
                        onValueChange = onTopicChange,
                        label = { Text("Topic (optional — defaults to subject)") },
                        placeholder = { Text("e.g., Kinematics, Genetics, Trigonometry") },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedBorderColor = Color.Transparent,
                            focusedBorderColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quiz_topic_input")
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Number of Questions", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5, 10, 15, 20).forEach { count ->
                                FilterChip(
                                    selected = questionCount == count,
                                    onClick = { onQuestionCountChange(count) },
                                    label = { Text("$count") },
                                    modifier = Modifier.testTag("quiz_count_$count"),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Countdown Timer", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (timerEnabled) "$timerMinutes minutes limit" else "No time limit",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = timerEnabled,
                            onCheckedChange = onTimerToggle,
                            modifier = Modifier.testTag("quiz_timer_switch")
                        )
                    }

                    if (timerEnabled) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5, 10, 15, 20, 30).forEach { mins ->
                                FilterChip(
                                    selected = timerMinutes == mins,
                                    onClick = { onTimerMinutesChange(mins) },
                                    label = { Text("${mins}m") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                                    )
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Language", style = MaterialTheme.typography.titleSmall)
                        LanguageSegmentedToggle(selected = language, onSelect = onLanguageChange)
                    }

                    Button(
                        onClick = onGenerate,
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("quiz_start_button"),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurpleDeep)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isLoading) "Generating Questions..." else "Start ${mode.label}",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }

        if (isLoading) {
            item {
                AiPulseLoader(label = "Generating $questionCount tailored ${mode.label.lowercase()} questions...")
            }
        }

        if (quizState is UiState.Error) {
            item {
                ErrorStateCard(message = quizState.message, onRetry = onGenerate)
            }
        }

        if (recentAttempts.isNotEmpty()) {
            item {
                Text(
                    text = "Recent ${mode.label}s",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            items(recentAttempts, key = { it.id }) { attempt ->
                StudyCard(elevationDp = 1, cornerDp = 20, contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(attempt.topic, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${attempt.subject} · ${attempt.score}/${attempt.totalQuestions} · ${formatDurationSeconds(attempt.timeSpentSeconds.toInt())}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (attempt.accuracyPercent >= 70) SuccessGreenSoft else PastelPurpleSoft
                        ) {
                            Text(
                                "${attempt.accuracyPercent}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (attempt.accuracyPercent >= 70) SuccessGreen else PrimaryPurpleDeep,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(28.dp)) }
    }
}

@Composable
private fun ActiveQuizRunner(
    quiz: GeneratedQuiz,
    timerEnabled: Boolean,
    totalTimerSeconds: Int,
    onRetry: () -> Unit,
    onDone: () -> Unit,
    onFinished: (score: Int, total: Int, elapsedSeconds: Int) -> Unit
) {
    var currentIndex by remember(quiz) { mutableIntStateOf(0) }
    val selectedAnswers = remember(quiz) { mutableStateMapOf<Int, Int>() }
    var submitted by remember(quiz) { mutableStateOf(false) }
    var elapsedSeconds by remember(quiz) { mutableIntStateOf(0) }
    var remainingSeconds by remember(quiz) { mutableIntStateOf(totalTimerSeconds) }
    var savedResult by remember(quiz) { mutableStateOf(false) }

    val totalQuestions = quiz.questions.size
    val isMockTest = quiz.mode == QuizMode.MOCK_TEST

    fun finishAssessment() {
        if (!submitted) {
            submitted = true
            if (!savedResult) {
                savedResult = true
                val score = quiz.questions.indices.count { i ->
                    selectedAnswers[i] == quiz.questions[i].correctIndex
                }
                onFinished(score, totalQuestions, elapsedSeconds)
            }
        }
    }

    LaunchedEffect(quiz, submitted) {
        while (!submitted) {
            delay(1000L)
            elapsedSeconds += 1
            if (timerEnabled) {
                remainingSeconds = (totalTimerSeconds - elapsedSeconds).coerceAtLeast(0)
                if (remainingSeconds == 0) {
                    finishAssessment()
                }
            }
        }
    }

    if (submitted) {
        val score = quiz.questions.indices.count { i ->
            selectedAnswers[i] == quiz.questions[i].correctIndex
        }
        val accuracy = if (totalQuestions == 0) 0 else (score * 100) / totalQuestions
        QuizResultsView(
            quiz = quiz,
            selectedAnswers = selectedAnswers,
            score = score,
            accuracy = accuracy,
            elapsedSeconds = elapsedSeconds,
            onRetry = onRetry,
            onDone = onDone
        )
        return
    }

    val question = quiz.questions[currentIndex]
    val chosenIdx = selectedAnswers[currentIndex]
    val showInstantFeedback = !isMockTest && chosenIdx != null
    val letters = listOf("a", "b", "c", "d")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Question Counter + Circular Timer (matching reference image 5)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Question",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${currentIndex + 1}/$totalQuestions",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Box(
                    modifier = Modifier.size(62.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val progress = if (timerEnabled && totalTimerSeconds > 0) {
                        remainingSeconds.toFloat() / totalTimerSeconds.toFloat()
                    } else {
                        (currentIndex + 1).toFloat() / totalQuestions.toFloat()
                    }
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 5.dp.toPx()
                        drawArc(
                            color = PastelPurpleSoft,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(stroke, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = if (timerEnabled && remainingSeconds < 30) ErrorCoral else PrimaryPurpleDeep,
                            startAngle = -90f,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            style = Stroke(stroke, cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = if (timerEnabled) formatDurationSeconds(remainingSeconds) else formatDurationSeconds(elapsedSeconds),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (timerEnabled && remainingSeconds < 30) ErrorCoral else MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        item {
            LinearProgressIndicator(
                progress = { (currentIndex + 1).toFloat() / totalQuestions.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50)),
                color = PrimaryPurpleDeep,
                trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            )
        }

        // Lavender Question Card
        item {
            StudyCard(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                elevationDp = 2,
                cornerDp = 26,
                contentPadding = PaddingValues(22.dp)
            ) {
                Text(
                    text = question.question,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }

        // Answer Options
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                question.options.forEachIndexed { idx, optText ->
                    val isSelected = chosenIdx == idx
                    val isCorrect = idx == question.correctIndex
                    val bg by animateColorAsState(
                        when {
                            showInstantFeedback && isCorrect -> SuccessGreenSoft
                            showInstantFeedback && isSelected && !isCorrect -> ErrorCoralSoft
                            isSelected -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surface
                        },
                        label = "opt_bg"
                    )
                    val borderColor by animateColorAsState(
                        when {
                            showInstantFeedback && isCorrect -> SuccessGreen
                            showInstantFeedback && isSelected && !isCorrect -> ErrorCoral
                            isSelected -> PrimaryPurpleDeep
                            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                        },
                        label = "opt_border"
                    )

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(enabled = !showInstantFeedback) {
                                selectedAnswers[currentIndex] = idx
                            }
                            .testTag("quiz_option_$idx"),
                        shape = RoundedCornerShape(18.dp),
                        color = bg,
                        border = BorderStroke(1.5.dp, borderColor)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            showInstantFeedback && isCorrect -> SuccessGreen
                                            showInstantFeedback && isSelected && !isCorrect -> ErrorCoral
                                            isSelected -> PrimaryPurpleDeep
                                            else -> MaterialTheme.colorScheme.surfaceVariant
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = letters.getOrElse(idx) { "${idx + 1}" },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected || (showInstantFeedback && isCorrect)) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = optText,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (showInstantFeedback && isCorrect) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = "Correct", tint = SuccessGreen)
                            } else if (showInstantFeedback && isSelected && !isCorrect) {
                                Icon(Icons.Rounded.Cancel, contentDescription = "Incorrect", tint = ErrorCoral)
                            }
                        }
                    }
                }
            }
        }

        // Instant Explanation (Quiz mode)
        if (showInstantFeedback) {
            item {
                StudyCard(
                    containerColor = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    elevationDp = 1
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (chosenIdx == question.correctIndex) "Great job! Explanation:" else "Explanation:",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (chosenIdx == question.correctIndex) SuccessGreen else PrimaryPurpleDeep
                        )
                        Text(
                            text = question.explanation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Navigation Buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (currentIndex > 0) {
                    OutlinedButton(
                        onClick = { currentIndex -= 1 },
                        modifier = Modifier
                            .weight(0.42f)
                            .height(52.dp),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text("Previous")
                    }
                }
                val isLast = currentIndex == totalQuestions - 1
                Button(
                    onClick = {
                        if (isLast) finishAssessment() else currentIndex += 1
                    },
                    enabled = isMockTest || chosenIdx != null,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("quiz_next_or_submit_button"),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurpleDeep)
                ) {
                    Text(
                        text = if (isLast) "Submit ${quiz.mode.label}" else "Next Question",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }

        item { Spacer(Modifier.height(28.dp)) }
    }
}

@Composable
private fun QuizResultsView(
    quiz: GeneratedQuiz,
    selectedAnswers: Map<Int, Int>,
    score: Int,
    accuracy: Int,
    elapsedSeconds: Int,
    onRetry: () -> Unit,
    onDone: () -> Unit
) {
    val total = quiz.questions.size
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            StudyCard(
                containerColor = MaterialTheme.colorScheme.surface,
                elevationDp = 4,
                cornerDp = 30
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .background(PastelPurpleSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = "Score trophy",
                            tint = PrimaryPurpleDeep,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                    Text(
                        text = "Your Score",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$score / $total",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = when {
                            accuracy >= 85 -> "Congratulations! Outstanding mastery!"
                            accuracy >= 60 -> "Great effort! Keep practicing to hit 100%."
                            else -> "Good start! Review the explanations below."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ResultStatChip("Accuracy", "$accuracy%")
                        ResultStatChip("Time", formatDurationSeconds(elapsedSeconds))
                        ResultStatChip("Correct", "$score")
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onRetry,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("quiz_retry_button"),
                    shape = RoundedCornerShape(50)
                ) {
                    Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Retry Quiz")
                }
                Button(
                    onClick = onDone,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("quiz_done_button"),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurpleDeep)
                ) {
                    Text("Back to Home")
                }
            }
        }

        item {
            Text(
                text = "Answer Explanations",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        items(quiz.questions.indices.toList()) { idx ->
            val q = quiz.questions[idx]
            val userAns = selectedAnswers[idx]
            val isCorrect = userAns == q.correctIndex
            StudyCard(elevationDp = 1, cornerDp = 22) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                            contentDescription = null,
                            tint = if (isCorrect) SuccessGreen else ErrorCoral,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Q${idx + 1}. ${q.question}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "Correct answer: ${q.options.getOrElse(q.correctIndex) { "" }}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = SuccessGreen
                    )
                    if (userAns != null && !isCorrect) {
                        Text(
                            text = "Your answer: ${q.options.getOrElse(userAns) { "" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ErrorCoral
                        )
                    }
                    Text(
                        text = q.explanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item { Spacer(Modifier.height(28.dp)) }
    }
}

@Composable
private fun ResultStatChip(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryPurpleDeep)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
