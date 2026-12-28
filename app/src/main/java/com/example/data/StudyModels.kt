package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class AppLanguage(val label: String, val nativeLabel: String, val promptName: String) {
    ENGLISH("English", "English", "English"),
    HINDI("Hindi", "हिंदी", "Hindi (Devanagari script, easy student-friendly language)");

    companion object {
        fun fromRaw(raw: String?): AppLanguage =
            entries.firstOrNull { it.name == raw } ?: ENGLISH
    }
}

enum class NoteType(val label: String) {
    SHORT("Short Notes"),
    DETAILED("Detailed Notes"),
    SOLVED_QUESTION("Solved Q&A");

    companion object {
        fun fromRaw(raw: String?): NoteType =
            entries.firstOrNull { it.name == raw } ?: SHORT
    }
}

enum class QuizMode(val label: String) {
    QUIZ("Quiz"),
    MOCK_TEST("Mock Test");

    companion object {
        fun fromRaw(raw: String?): QuizMode =
            entries.firstOrNull { it.name == raw } ?: QUIZ
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Student",
    val email: String = "",
    val photoUrl: String = "",
    val educationLevel: String = "Class 10",
    val preferredLanguage: String = AppLanguage.ENGLISH.name,
    val darkMode: Boolean = false,
    val dailyGoalMinutes: Long = 45L,
    val streakDays: Long = 1L,
    val totalLessonsCompleted: Long = 0L,
    val totalMinutesStudied: Long = 0L,
    val lastStudyDate: String = todayDateKey(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedNote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = "General",
    val topic: String = "",
    val educationLevel: String = "Class 10",
    val noteType: String = NoteType.SHORT.name,
    val language: String = AppLanguage.ENGLISH.name,
    val content: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuizAttempt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mode: String = QuizMode.QUIZ.name,
    val topic: String = "",
    val subject: String = "General",
    val score: Long = 0L,
    val totalQuestions: Long = 1L,
    val timeSpentSeconds: Long = 0L,
    val language: String = AppLanguage.ENGLISH.name,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val accuracyPercent: Int
        get() = if (totalQuestions <= 0L) 0 else ((score * 100L) / totalQuestions).toInt().coerceIn(0, 100)
}

@Keep
@IgnoreExtraProperties
data class StudyTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = "General",
    val dueDate: String = todayDateKey(),
    val durationMinutes: Long = 30L,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = todayDateKey(),
    val minutesStudied: Long = 0L,
    val lessonsCompleted: Long = 0L,
    val quizzesCompleted: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class QuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class GeneratedQuiz(
    val topic: String,
    val subject: String,
    val mode: QuizMode,
    val language: AppLanguage,
    val questions: List<QuizQuestion>
)

data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val isStreaming: Boolean = false
)

data class SuggestedTask(
    val title: String,
    val subject: String,
    val durationMinutes: Int,
    val dayOffset: Int
)

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Streaming(val text: String) : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

object StudyCatalog {
    val subjects = listOf(
        "Mathematics",
        "Physics",
        "Chemistry",
        "Biology",
        "Computer Science",
        "History",
        "Geography",
        "English",
        "Economics"
    )

    val educationLevels = listOf(
        "Class 6-8",
        "Class 9",
        "Class 10",
        "Class 11",
        "Class 12",
        "College / UG",
        "Competitive Exams"
    )
}

fun todayDateKey(offsetDays: Int = 0): String {
    val cal = Calendar.getInstance()
    if (offsetDays != 0) cal.add(Calendar.DAY_OF_YEAR, offsetDays)
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return sdf.format(cal.time)
}

fun shortDayLabel(dateKey: String): String {
    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val parsed = parser.parse(dateKey) ?: Date()
        SimpleDateFormat("EEE", Locale.US).format(parsed)
    } catch (_: Exception) {
        dateKey.takeLast(2)
    }
}

fun formatDurationSeconds(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
