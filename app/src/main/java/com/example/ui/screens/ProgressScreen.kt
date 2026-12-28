package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.QuizAttempt
import com.example.data.QuizMode
import com.example.data.StudyLog
import com.example.data.UserProfile
import com.example.data.formatDurationSeconds
import com.example.data.shortDayLabel
import com.example.data.todayDateKey
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StudyCard
import com.example.ui.theme.DarkCharcoal
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.PastelButter
import com.example.ui.theme.PastelButterDark
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelMintDark
import com.example.ui.theme.PastelPurple
import com.example.ui.theme.PastelPurpleSoft
import com.example.ui.theme.PastelSky
import com.example.ui.theme.PastelSkyDark
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PrimaryPurpleDeep

@Composable
fun ProgressScreen(
    profile: UserProfile?,
    attempts: List<QuizAttempt>,
    logs: List<StudyLog>,
    darkMode: Boolean
) {
    val weekKeys = remember { (-6..0).map { todayDateKey(it) } }
    val logsByDate = remember(logs) { logs.associateBy { it.dateKey } }
    val weekMinutes = weekKeys.map { key -> (logsByDate[key]?.minutesStudied ?: 0L).toInt() }
    val maxMinutes = maxOf(profile?.dailyGoalMinutes?.toInt() ?: 45, weekMinutes.maxOrNull() ?: 45, 30)
    val avgScore = remember(attempts) {
        if (attempts.isEmpty()) 0 else attempts.map { it.accuracyPercent }.average().toInt()
    }
    val totalMinutes = (profile?.totalMinutesStudied ?: 0L).toInt()
    val totalLessons = (profile?.totalLessonsCompleted ?: 0L).toInt()
    val streak = (profile?.streakDays ?: 1L).toInt()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Your Progress",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Track your growth and stay consistent every day",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Weekly Learning Activity Chart (diagonal-hatched pill bars matching references 2 & 6)
        item {
            StudyCard(elevationDp = 3, cornerDp = 28) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Weekly Learning Activity",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val avgDaily = if (weekMinutes.isEmpty()) 0 else weekMinutes.sum() / 7
                            Text(
                                text = "Avg $avgDaily min per day",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "${weekMinutes.sum()}m total",
                                style = MaterialTheme.typography.labelMedium,
                                color = PrimaryPurpleDeep,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    val hatchColor = if (darkMode) Color.White.copy(alpha = 0.14f) else PastelPurple.copy(alpha = 0.55f)
                    val trackColor = if (darkMode) Color.White.copy(alpha = 0.06f) else PastelPurpleSoft.copy(alpha = 0.5f)
                    val todayColor = PrimaryPurpleDeep
                    val activeColor = PrimaryPurple

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(155.dp)
                    ) {
                        val barCount = weekKeys.size
                        val slotWidth = size.width / barCount
                        val barWidth = (slotWidth * 0.56f).coerceAtMost(36.dp.toPx())
                        val maxHeight = size.height

                        weekKeys.forEachIndexed { idx, _ ->
                            val mins = weekMinutes[idx]
                            val x = slotWidth * idx + (slotWidth - barWidth) / 2f
                            val radius = CornerRadius(barWidth / 2f, barWidth / 2f)

                            // Background hatched pill slot
                            val clipPath = Path().apply {
                                addRoundRect(
                                    androidx.compose.ui.geometry.RoundRect(
                                        left = x,
                                        top = 0f,
                                        right = x + barWidth,
                                        bottom = maxHeight,
                                        cornerRadius = radius
                                    )
                                )
                            }
                            drawRoundRect(
                                color = trackColor,
                                topLeft = Offset(x, 0f),
                                size = Size(barWidth, maxHeight),
                                cornerRadius = radius
                            )
                            clipPath(clipPath) {
                                val step = 10.dp.toPx()
                                var y = -barWidth
                                while (y < maxHeight + barWidth) {
                                    drawLine(
                                        color = hatchColor,
                                        start = Offset(x, y),
                                        end = Offset(x + barWidth, y + barWidth),
                                        strokeWidth = 2.dp.toPx()
                                    )
                                    y += step
                                }
                            }

                            // Active value bar
                            val ratio = (mins.toFloat() / maxMinutes.toFloat()).coerceIn(0f, 1f)
                            val barH = if (mins > 0) (ratio * maxHeight).coerceAtLeast(barWidth) else 0f
                            if (barH > 0f) {
                                drawRoundRect(
                                    color = if (idx == barCount - 1) todayColor else activeColor,
                                    topLeft = Offset(x, maxHeight - barH),
                                    size = Size(barWidth, barH),
                                    cornerRadius = radius
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        weekKeys.forEachIndexed { idx, key ->
                            Text(
                                text = shortDayLabel(key),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (idx == weekKeys.lastIndex) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (idx == weekKeys.lastIndex) PrimaryPurpleDeep else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Current Streak Hero Card (matching reference image 3)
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
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Current Streak",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Text(
                            text = "$streak ${if (streak == 1) "Day" else "Days"}",
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White
                        )
                        Text(
                            text = "You're building an unstoppable study habit!",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.LocalFireDepartment,
                            contentDescription = "Streak",
                            tint = Color(0xFFFFD56B),
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }
        }

        // 2x2 Pastel Stat Tiles
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ProgressStatTile(
                        title = "Lessons",
                        value = "$totalLessons",
                        icon = Icons.Rounded.Description,
                        lightBg = PastelMint,
                        accent = PastelMintDark,
                        darkMode = darkMode,
                        modifier = Modifier.weight(1f)
                    )
                    ProgressStatTile(
                        title = "Study Time",
                        value = if (totalMinutes >= 60) "${totalMinutes / 60}h ${totalMinutes % 60}m" else "${totalMinutes}m",
                        icon = Icons.Rounded.Schedule,
                        lightBg = PastelButter,
                        accent = PastelButterDark,
                        darkMode = darkMode,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ProgressStatTile(
                        title = "Quizzes",
                        value = "${attempts.size}",
                        icon = Icons.Rounded.Quiz,
                        lightBg = PastelSky,
                        accent = PastelSkyDark,
                        darkMode = darkMode,
                        modifier = Modifier.weight(1f)
                    )
                    ProgressStatTile(
                        title = "Avg Score",
                        value = "$avgScore%",
                        icon = Icons.Rounded.TrendingUp,
                        lightBg = PastelPurpleSoft,
                        accent = PrimaryPurpleDeep,
                        darkMode = darkMode,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Study & Quiz History
        item {
            Text(
                text = "Quiz & Mock Test History",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (attempts.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.AutoGraph,
                    title = "No quiz history yet",
                    subtitle = "Complete a quiz or mock test to see your accuracy trends and history here."
                )
            }
        } else {
            items(attempts, key = { it.id }) { attempt ->
                StudyCard(elevationDp = 1, cornerDp = 20, contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(attempt.topic, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${QuizMode.fromRaw(attempt.mode).label} · ${attempt.subject} · ${formatDurationSeconds(attempt.timeSpentSeconds.toInt())}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "${attempt.score}/${attempt.totalQuestions}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = PrimaryPurpleDeep
                            )
                            Text(
                                "${attempt.accuracyPercent}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressStatTile(
    title: String,
    value: String,
    icon: ImageVector,
    lightBg: Color,
    accent: Color,
    darkMode: Boolean,
    modifier: Modifier = Modifier
) {
    StudyCard(
        modifier = modifier,
        containerColor = if (darkMode) DarkSurfaceElevated else lightBg,
        elevationDp = 1,
        cornerDp = 24,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (darkMode) accent.copy(alpha = 0.25f) else Color.White),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = if (darkMode) Color.White else accent, modifier = Modifier.size(20.dp))
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = if (darkMode) MaterialTheme.colorScheme.onSurface else DarkCharcoal
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = if (darkMode) MaterialTheme.colorScheme.onSurfaceVariant else DarkCharcoal.copy(alpha = 0.7f)
            )
        }
    }
}
