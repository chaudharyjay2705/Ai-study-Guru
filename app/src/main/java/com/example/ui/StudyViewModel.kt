package com.example.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.AiStreamUpdate
import com.example.data.AiStudyService
import com.example.data.AppLanguage
import com.example.data.ChatMessage
import com.example.data.GeneratedQuiz
import com.example.data.NoteType
import com.example.data.PreferencesManager
import com.example.data.QuizAttempt
import com.example.data.QuizMode
import com.example.data.SavedNote
import com.example.data.StudyLog
import com.example.data.StudyRepository
import com.example.data.StudyTask
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.todayDateKey
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "StudyViewModel"

class StudyViewModel(
    private val uid: String,
    private val initialDisplayName: String,
    private val initialEmail: String = "",
    private val initialPhotoUrl: String = "",
    private val repository: StudyRepository,
    private val aiService: AiStudyService,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessages: SharedFlow<String> = _messages.asSharedFlow()

    // Reactive Firestore streams with two-tier CancellationException unwrapping
    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile(uid)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error -> emit(unwrapFirestoreUiError(error, "Failed to load profile")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val notesState: StateFlow<UiState<List<SavedNote>>> = repository.observeNotes(uid)
        .map<List<SavedNote>, UiState<List<SavedNote>>> { UiState.Success(it) }
        .catch { error -> emit(unwrapFirestoreUiError(error, "Failed to load saved notes")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val quizAttemptsState: StateFlow<UiState<List<QuizAttempt>>> = repository.observeQuizAttempts(uid)
        .map<List<QuizAttempt>, UiState<List<QuizAttempt>>> { UiState.Success(it) }
        .catch { error -> emit(unwrapFirestoreUiError(error, "Failed to load quiz history")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val studyTasksState: StateFlow<UiState<List<StudyTask>>> = repository.observeStudyTasks(uid)
        .map<List<StudyTask>, UiState<List<StudyTask>>> { UiState.Success(it) }
        .catch { error -> emit(unwrapFirestoreUiError(error, "Failed to load study planner")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val studyLogsState: StateFlow<UiState<List<StudyLog>>> = repository.observeStudyLogs(uid)
        .map<List<StudyLog>, UiState<List<StudyLog>>> { UiState.Success(it) }
        .catch { error -> emit(unwrapFirestoreUiError(error, "Failed to load study progress")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    // AI Question Solver state
    private val _solverState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val solverState: StateFlow<UiState<String>> = _solverState.asStateFlow()

    // AI Notes Generator state
    private val _notesGenState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val notesGenState: StateFlow<UiState<String>> = _notesGenState.asStateFlow()

    // AI Quiz & Mock Test state
    private val _quizGenState = MutableStateFlow<UiState<GeneratedQuiz>>(UiState.Idle)
    val quizGenState: StateFlow<UiState<GeneratedQuiz>> = _quizGenState.asStateFlow()

    // AI Study Plan generator busy state
    private val _isGeneratingPlan = MutableStateFlow(false)
    val isGeneratingPlan: StateFlow<Boolean> = _isGeneratingPlan.asStateFlow()

    // AI Assistant multi-turn chat state
    private val _chatMessages = MutableStateFlow(
        listOf(
            ChatMessage(
                isUser = false,
                text = "## Namaste! I'm AI Study Guru\nAsk me anything — homework doubts, formulas, essays, revision tips, or exam strategies in **English** or **हिंदी**!"
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isChatBusy = MutableStateFlow(false)
    val isChatBusy: StateFlow<Boolean> = _isChatBusy.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    // Pre-filled prompt when user taps "Ask AI Anything" on Home
    private val _pendingAssistantPrompt = MutableStateFlow<String?>(null)
    val pendingAssistantPrompt: StateFlow<String?> = _pendingAssistantPrompt.asStateFlow()

    init {
        viewModelScope.launch {
            val res = repository.ensureUserProfile(
                displayName = initialDisplayName,
                email = initialEmail,
                photoUrl = initialPhotoUrl,
                preferredLanguage = AppLanguage.ENGLISH,
                darkMode = false
            )
            res.onFailure { err ->
                Log.w(TAG, "Profile initialization failed: ${err.message}")
            }
        }
        // Mirror profile preferences into local DataStore cache for instant startup theming
        viewModelScope.launch {
            profileState.collect { state ->
                if (state is UiState.Success && state.data != null) {
                    val profile = state.data
                    preferencesManager.setDarkMode(profile.darkMode)
                    preferencesManager.setPreferredLanguage(AppLanguage.fromRaw(profile.preferredLanguage))
                }
            }
        }
    }

    private fun unwrapFirestoreUiError(error: Throwable, fallbackMessage: String): UiState.Error {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        return UiState.Error(root.message ?: fallbackMessage)
    }

    private fun emitMessage(message: String) {
        _messages.tryEmit(message)
    }

    private fun formatAiError(error: Exception, fallback: String): String {
        val raw = error.localizedMessage?.trim().orEmpty()
        val lower = raw.lowercase()
        return when {
            "app check" in lower || "appcheck" in lower || "attestation" in lower -> {
                if (BuildConfig.DEBUG) {
                    "Firebase App Check token is invalid. Register this device's debug token from Logcat " +
                        "(tag: DebugAppCheckProvider) in Firebase Console → App Check → Manage debug tokens, then restart the app."
                } else {
                    "App verification failed. Please ensure this app is installed from Google Play with an active internet connection and try again."
                }
            }
            "unable to resolve host" in lower || "network" in lower || "failed to connect" in lower ->
                "Network error. Please check your internet connection and try again."
            raw.isNotBlank() -> raw
            else -> fallback
        }
    }

    // --- Profile & Preferences ---
    fun updateLanguage(language: AppLanguage) {
        viewModelScope.launch {
            preferencesManager.setPreferredLanguage(language)
            repository.updateProfilePreferences(preferredLanguage = language)
                .onFailure { emitMessage(it.localizedMessage ?: "Could not save language preference.") }
        }
    }

    fun updateDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setDarkMode(enabled)
            repository.updateProfilePreferences(darkMode = enabled)
                .onFailure { emitMessage(it.localizedMessage ?: "Could not save theme preference.") }
        }
    }

    fun updateProfileDetails(displayName: String, educationLevel: String, dailyGoalMinutes: Long) {
        viewModelScope.launch {
            repository.updateProfilePreferences(
                displayName = displayName,
                educationLevel = educationLevel,
                dailyGoalMinutes = dailyGoalMinutes
            ).onSuccess {
                emitMessage("Profile updated!")
            }.onFailure {
                emitMessage(it.localizedMessage ?: "Could not update profile.")
            }
        }
    }

    // --- AI Question Solver ---
    fun solveQuestion(
        image: Bitmap?,
        additionalText: String,
        subject: String,
        language: AppLanguage
    ) {
        if (image == null && additionalText.isBlank()) {
            _solverState.value = UiState.Error("Please upload/capture a question image or type your question.")
            return
        }
        if (_solverState.value is UiState.Loading || _solverState.value is UiState.Streaming) return
        viewModelScope.launch {
            _solverState.value = UiState.Loading
            try {
                aiService.solveQuestion(image, additionalText, subject, language).collect { update ->
                    when (update) {
                        is AiStreamUpdate.Chunk -> _solverState.value = UiState.Streaming(update.fullText)
                        is AiStreamUpdate.Complete -> _solverState.value = UiState.Success(update.fullText)
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Question solver timed out", e)
                _solverState.value = UiState.Error("Solving timed out. Please try again with a clearer image.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Question solver failed", e)
                _solverState.value = UiState.Error(formatAiError(e, "Could not solve this question right now."))
            }
        }
    }

    fun resetSolver() {
        _solverState.value = UiState.Idle
    }

    // --- AI Notes Generator ---
    fun generateNotes(
        topic: String,
        subject: String,
        educationLevel: String,
        detailed: Boolean,
        language: AppLanguage
    ) {
        if (topic.isBlank()) {
            _notesGenState.value = UiState.Error("Please enter a topic or chapter to generate notes.")
            return
        }
        if (_notesGenState.value is UiState.Loading || _notesGenState.value is UiState.Streaming) return
        viewModelScope.launch {
            _notesGenState.value = UiState.Loading
            try {
                aiService.generateNotes(topic, subject, educationLevel, detailed, language).collect { update ->
                    when (update) {
                        is AiStreamUpdate.Chunk -> _notesGenState.value = UiState.Streaming(update.fullText)
                        is AiStreamUpdate.Complete -> _notesGenState.value = UiState.Success(update.fullText)
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Notes generation timed out", e)
                _notesGenState.value = UiState.Error("Notes generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Notes generation failed", e)
                _notesGenState.value = UiState.Error(formatAiError(e, "Could not generate notes."))
            }
        }
    }

    fun saveNoteToLibrary(
        title: String,
        subject: String,
        topic: String,
        educationLevel: String,
        noteType: NoteType,
        language: AppLanguage,
        content: String
    ) {
        viewModelScope.launch {
            repository.saveNote(
                title = title,
                subject = subject,
                topic = topic,
                educationLevel = educationLevel,
                noteType = noteType,
                language = language,
                content = content
            ).onSuccess {
                emitMessage("Saved to your study library!")
            }.onFailure {
                emitMessage(it.localizedMessage ?: "Failed to save note.")
            }
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            repository.deleteNote(noteId)
                .onSuccess { emitMessage("Note removed.") }
                .onFailure { emitMessage(it.localizedMessage ?: "Could not delete note.") }
        }
    }

    // --- AI Quiz & Mock Test ---
    fun generateQuiz(
        topic: String,
        subject: String,
        questionCount: Int,
        language: AppLanguage,
        mode: QuizMode
    ) {
        val effectiveTopic = topic.trim().ifBlank { subject }
        if (_quizGenState.value is UiState.Loading) return
        viewModelScope.launch {
            _quizGenState.value = UiState.Loading
            try {
                val quiz = aiService.generateQuiz(effectiveTopic, subject, questionCount, language, mode)
                _quizGenState.value = UiState.Success(quiz)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Quiz generation timed out", e)
                _quizGenState.value = UiState.Error("Quiz generation timed out. Please try fewer questions or retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Quiz generation failed", e)
                _quizGenState.value = UiState.Error(formatAiError(e, "Failed to generate quiz."))
            }
        }
    }

    fun resetQuizState() {
        _quizGenState.value = UiState.Idle
    }

    fun saveQuizAttempt(
        mode: QuizMode,
        topic: String,
        subject: String,
        score: Int,
        totalQuestions: Int,
        timeSpentSeconds: Int,
        language: AppLanguage
    ) {
        viewModelScope.launch {
            repository.recordQuizAttempt(
                mode = mode,
                topic = topic,
                subject = subject,
                score = score,
                totalQuestions = totalQuestions,
                timeSpentSeconds = timeSpentSeconds,
                language = language
            ).onFailure {
                emitMessage(it.localizedMessage ?: "Could not save quiz score.")
            }
        }
    }

    // --- AI Assistant Multi-turn Chat ---
    fun queueAssistantPrompt(prompt: String) {
        _pendingAssistantPrompt.value = prompt
    }

    fun consumePendingAssistantPrompt(): String? {
        val p = _pendingAssistantPrompt.value
        _pendingAssistantPrompt.value = null
        return p
    }

    fun sendChatMessage(text: String, language: AppLanguage) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || _isChatBusy.value) return
        val priorHistory = _chatMessages.value
        val userMsg = ChatMessage(isUser = true, text = trimmed)
        val placeholderAiId = java.util.UUID.randomUUID().toString()
        val placeholderAi = ChatMessage(id = placeholderAiId, isUser = false, text = "", isStreaming = true)
        _chatMessages.value = priorHistory + userMsg + placeholderAi
        _isChatBusy.value = true
        _chatError.value = null

        viewModelScope.launch {
            try {
                aiService.sendChatMessage(priorHistory, trimmed, language).collect { update ->
                    val content = when (update) {
                        is AiStreamUpdate.Chunk -> update.fullText
                        is AiStreamUpdate.Complete -> update.fullText
                    }
                    val streaming = update is AiStreamUpdate.Chunk
                    _chatMessages.value = _chatMessages.value.map { msg ->
                        if (msg.id == placeholderAiId) {
                            msg.copy(text = content, isStreaming = streaming)
                        } else msg
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out", e)
                _chatMessages.value = _chatMessages.value.filterNot { it.id == placeholderAiId && it.text.isBlank() }
                _chatError.value = "Response timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat failed", e)
                _chatMessages.value = _chatMessages.value.filterNot { it.id == placeholderAiId && it.text.isBlank() }
                _chatError.value = formatAiError(e, "Failed to get AI response.")
            } finally {
                _isChatBusy.value = false
            }
        }
    }

    fun clearChat() {
        _chatError.value = null
        _chatMessages.value = listOf(
            ChatMessage(
                isUser = false,
                text = "## Fresh chat started!\nWhat topic or question should we explore together?"
            )
        )
    }

    // --- Study Planner ---
    fun addStudyTask(title: String, subject: String, dueDate: String, durationMinutes: Int) {
        viewModelScope.launch {
            repository.addStudyTask(title, subject, dueDate, durationMinutes)
                .onSuccess { emitMessage("Study task added!") }
                .onFailure { emitMessage(it.localizedMessage ?: "Could not add task.") }
        }
    }

    fun toggleStudyTask(task: StudyTask) {
        viewModelScope.launch {
            repository.toggleStudyTaskCompleted(task)
                .onFailure { emitMessage(it.localizedMessage ?: "Could not update task.") }
        }
    }

    fun deleteStudyTask(taskId: String) {
        viewModelScope.launch {
            repository.deleteStudyTask(taskId)
                .onSuccess { emitMessage("Task deleted.") }
                .onFailure { emitMessage(it.localizedMessage ?: "Could not delete task.") }
        }
    }

    fun generateAiStudyPlan(goal: String, subjects: String, dailyMinutes: Int, language: AppLanguage) {
        if (goal.isBlank() || _isGeneratingPlan.value) return
        viewModelScope.launch {
            _isGeneratingPlan.value = true
            try {
                val tasks = aiService.generateStudyPlan(goal, subjects.ifBlank { "Core Subjects" }, dailyMinutes, language)
                tasks.forEach { suggested ->
                    repository.addStudyTask(
                        title = suggested.title,
                        subject = suggested.subject,
                        dueDate = todayDateKey(suggested.dayOffset),
                        durationMinutes = suggested.durationMinutes
                    )
                }
                emitMessage("Added ${tasks.size} AI-planned study tasks!")
            } catch (e: TimeoutCancellationException) {
                emitMessage("Study plan generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Study plan generation failed", e)
                emitMessage(formatAiError(e, "Could not generate study plan."))
            } finally {
                _isGeneratingPlan.value = false
            }
        }
    }
}
