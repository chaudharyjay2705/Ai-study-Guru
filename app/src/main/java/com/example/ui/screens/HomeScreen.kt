package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.NoteType
import com.example.data.QuizAttempt
import com.example.data.SavedNote
import com.example.data.StudyLog
import com.example.data.StudyTask
import com.example.data.UserProfile
import com.example.data.todayDateKey
import com.example.ui.Screen
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LocalArtworkImage
import com.example.ui.components.StudyCard
import com.example.ui.components.UserAvatarImage
import com.example.ui.theme.DarkCharcoal
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.PastelBlush
import com.example.ui.theme.PastelBlushDark
import com.example.ui.theme.PastelButter
import com.example.ui.theme.PastelButterDark
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelMintDark
import com.example.ui.theme.PastelPeach
import com.example.ui.theme.PastelPeachDark
import com.example.ui.theme.PastelPurpleSoft
import com.example.ui.theme.PastelSky
import com.example.ui.theme.PastelSkyDark
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PrimaryPurpleDeep

private data class HomeFeatureTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val lightBg: Color,
    val accent: Color,
    val route: Screen,
    val testTag: String
)

private val homeFeatureTiles = listOf(
    HomeFeatureTile(
        "AI Question Solver",
        "Snap photo & solve step-by-step",
        Icons.Rounded.CameraAlt,
        PastelPurpleSoft,
        PrimaryPurpleDeep,
        Screen.Solver,
        "feature_solver"
    ),
    HomeFeatureTile(
        "AI Notes Generator",
        "Short & detailed study notes",
        Icons.Rounded.Description,
        PastelMint,
        PastelMintDark,
        Screen.Notes,
        "feature_notes"
    ),
    HomeFeatureTile(
        "AI Quiz Maker",
        "Instant MCQ quizzes & feedback",
        Icons.Rounded.Quiz,
        PastelSky,
        PastelSkyDark,
        Screen.Quiz,
        "feature_quiz"
    ),
    HomeFeatureTile(
        "Mock Tests",
        "Timed exams & score analysis",
        Icons.Rounded.Timer,
        PastelButter,
        PastelButterDark,
        Screen.MockTest,
        "feature_mock_test"
    ),
    HomeFeatureTile(
        "Study Planner",
        "Daily goals & AI schedules",
        Icons.Rounded.CalendarMonth,
        PastelBlush,
        PastelBlushDark,
        Screen.Planner,
        "feature_planner"
    ),
    HomeFeatureTile(
        "Progress Tracker",
        "Charts, streaks & history",
        Icons.Rounded.TrendingUp,
        PastelPeach,
        PastelPeachDark,
        Screen.Progress,
        "feature_progress"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    profile: UserProfile?,
    photoUrl: String? = null,
    notes: List<SavedNote>,
    attempts: List<QuizAttempt>,
    tasks: List<StudyTask>,
    logs: List<StudyLog>,
    darkMode: Boolean,
    onNavigate: (Screen) -> Unit,
    onOpenNote: (String) -> Unit,
    onAskAiPrompt: (String) -> Unit
) {
    var quickPrompt by remember { mutableStateOf("") }
    var showNotifications by remember { mutableStateOf(false) }

    val firstName = (profile?.displayName ?: "Student")
        .trim()
        .substringBefore(" ")
        .ifBlank { "Student" }
    val todayKey = remember { todayDateKey() }
    val todayLog = logs.firstOrNull { it.dateKey == todayKey }
    val todayMinutes = (todayLog?.minutesStudied ?: 0L).toInt()
    val goalMinutes = (profile?.dailyGoalMinutes ?: 45L).toInt().coerceAtLeast(10)
    val goalProgress = (todayMinutes.toFloat() / goalMinutes.toFloat()).coerceIn(0f, 1f)
    val streak = (profile?.streakDays ?: 1L).toInt()
    val pendingTasksToday = tasks.count { !it.completed && it.dueDate == todayKey }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Greeting Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        modifier = Modifier
                            .size(50.dp)
                            .clickable { onNavigate(Screen.Profile) },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primaryContainer),
                        shadowElevation = 3.dp
                    ) {
                        UserAvatarImage(
                            photoUrl = photoUrl,
                            contentDescription = "Student avatar",
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    }
                    Column {
                        Text(
                            text = "Hello, $firstName!",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = Color(0xFFFF7A29),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "$streak day streak · ${profile?.educationLevel ?: "Student"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                IconButton(
                    onClick = { showNotifications = true },
                    modifier = Modifier.testTag("notifications_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Notifications,
                            contentDescription = "Notifications",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(21.dp)
                        )
                        if (pendingTasksToday > 0) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .align(Alignment.TopEnd)
                                    .padding(0.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE9526A))
                            )
                        }
                    }
                }
            }
        }

        // Hero Heading + Daily Study Progress Card
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Your Learning Progress\nToday",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(PrimaryPurpleDeep, PrimaryPurple)
                            )
                        )
                        .clickable { onNavigate(Screen.Progress) }
                        .padding(20.dp)
                        .testTag("daily_progress_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = "Daily Goal · $goalMinutes min",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = if (todayMinutes >= goalMinutes) "Goal Achieved!" else "$todayMinutes of $goalMinutes min",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White
                            )
                            Text(
                                text = "${todayLog?.lessonsCompleted ?: 0} notes · ${todayLog?.quizzesCompleted ?: 0} quizzes today",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }

                        // Circular Progress Ring
                        Box(
                            modifier = Modifier.size(86.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val percent = (goalProgress * 100).toInt()
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = 9.dp.toPx()
                                drawArc(
                                    color = Color.White.copy(alpha = 0.25f),
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = Color.White,
                                    startAngle = -90f,
                                    sweepAngle = 360f * goalProgress,
                                    useCenter = false,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                )
                            }
                            Text(
                                text = "$percent%",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Ask AI Anything Card
        item {
            StudyCard(
                containerColor = MaterialTheme.colorScheme.surface,
                elevationDp = 3,
                cornerDp = 26,
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LocalArtworkImage(
                            resId = R.drawable.img_ai_tutor_avatar_1798442041841,
                            contentDescription = "Ask AI Guru",
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ask AI Anything",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Instant answers in English or हिंदी",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = quickPrompt,
                            onValueChange = { quickPrompt = it },
                            placeholder = {
                                Text(
                                    "Type any question or topic...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(50),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                unfocusedBorderColor = Color.Transparent,
                                focusedBorderColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_ask_ai_input")
                        )
                        IconButton(
                            onClick = {
                                val prompt = quickPrompt.trim()
                                quickPrompt = ""
                                onAskAiPrompt(prompt)
                            },
                            modifier = Modifier.testTag("home_ask_ai_send")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(PrimaryPurpleDeep),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Ask AI",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    val starters = listOf("Newton's Laws", "Photosynthesis", "Quadratic Formula")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(starters) { topic ->
                            Surface(
                                onClick = { onAskAiPrompt("Explain $topic simply with an example.") },
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = topic,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6 Study Feature Cards in pastel 2-column grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Study Tools",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )

                val chunked = homeFeatureTiles.chunked(2)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    chunked.forEach { rowTiles ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowTiles.forEach { tile ->
                                FeatureGridCard(
                                    tile = tile,
                                    darkMode = darkMode,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onNavigate(tile.route) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recently Studied Topics
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recently Studied",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "See all",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onNavigate(Screen.Learn) }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }

                if (notes.isEmpty() && attempts.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Rounded.Description,
                        title = "Ready for your first topic?",
                        subtitle = "Generate AI notes, solve a question, or take a quick quiz to build your study feed.",
                        actionLabel = "Generate Notes",
                        onAction = { onNavigate(Screen.Notes) }
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        notes.take(3).forEach { note ->
                            RecentNoteCard(note = note, onClick = { onOpenNote(note.id) })
                        }
                        if (notes.size < 3) {
                            attempts.take(3 - notes.size).forEach { attempt ->
                                RecentQuizCard(attempt = attempt, onClick = { onNavigate(Screen.Progress) })
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNotifications) {
        ModalBottomSheet(
            onDismissRequest = { showNotifications = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Study Reminders",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                StudyCard(containerColor = MaterialTheme.colorScheme.surfaceVariant, elevationDp = 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = Color(0xFFFF7A29))
                        Text(
                            text = "You're on a $streak-day streak! Study ${maxOf(0, goalMinutes - todayMinutes)} more minutes today to hit your goal.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                StudyCard(containerColor = MaterialTheme.colorScheme.surfaceVariant, elevationDp = 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = if (pendingTasksToday > 0) {
                                "$pendingTasksToday planner task(s) scheduled for today."
                            } else {
                                "All today's study tasks are clear! Want to plan tomorrow?"
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun FeatureGridCard(
    tile: HomeFeatureTile,
    darkMode: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = if (darkMode) DarkSurfaceElevated else tile.lightBg
    val fg = if (darkMode) MaterialTheme.colorScheme.onSurface else DarkCharcoal
    val subFg = if (darkMode) MaterialTheme.colorScheme.onSurfaceVariant else DarkCharcoal.copy(alpha = 0.68f)

    StudyCard(
        modifier = modifier
            .height(144.dp)
            .testTag(tile.testTag),
        containerColor = bg,
        border = BorderStroke(
            1.dp,
            if (darkMode) tile.accent.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.65f)
        ),
        elevationDp = 2,
        cornerDp = 24,
        onClick = onClick,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (darkMode) tile.accent.copy(alpha = 0.25f) else Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = tile.icon,
                        contentDescription = tile.title,
                        tint = if (darkMode) Color.White else tile.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(if (darkMode) Color.White.copy(alpha = 0.1f) else Color.White.copy(alpha = 0.72f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = tile.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tile.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = subFg,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun RecentNoteCard(note: SavedNote, onClick: () -> Unit) {
    val typeLabel = NoteType.fromRaw(note.noteType).label
    StudyCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        elevationDp = 1,
        cornerDp = 20,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Description,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = note.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${note.subject} · $typeLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "Open note",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun RecentQuizCard(attempt: QuizAttempt, onClick: () -> Unit) {
    StudyCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        elevationDp = 1,
        cornerDp = 20,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(PastelSky),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Quiz,
                    contentDescription = null,
                    tint = PastelSkyDark,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = attempt.topic,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${attempt.subject} · Score ${attempt.score}/${attempt.totalQuestions}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "${attempt.accuracyPercent}%",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}
