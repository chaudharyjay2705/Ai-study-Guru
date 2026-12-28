package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.AiStudyService
import com.example.data.AppLanguage
import com.example.data.PreferencesManager
import com.example.data.QuizMode
import com.example.data.StudyRepository
import com.example.data.UiState
import com.example.data.configureAppCheck
import com.example.ui.Screen
import com.example.ui.StudyViewModel
import com.example.ui.components.StudyBottomBar
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LearnScreen
import com.example.ui.screens.NoteDetailScreen
import com.example.ui.screens.NotesGeneratorScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.QuestionSolverScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.screens.StudyPlannerScreen
import com.example.ui.signOutUser
import com.example.ui.theme.AiStudyGuruTheme
import com.example.ui.topLevelRoutes
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE Compose UI, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val preferencesManager = remember(context) { PreferencesManager(context.applicationContext) }
            val onboardingDone by preferencesManager.onboardingDone.collectAsStateWithLifecycle(initialValue = null)
            val cachedDarkMode by preferencesManager.darkMode.collectAsStateWithLifecycle(initialValue = false)

            var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
            DisposableEffect(Unit) {
                val listener = FirebaseAuth.AuthStateListener { auth ->
                    currentUser = auth.currentUser
                }
                Firebase.auth.addAuthStateListener(listener)
                onDispose { Firebase.auth.removeAuthStateListener(listener) }
            }

            val scope = rememberCoroutineScope()

            AiStudyGuruTheme(darkTheme = cachedDarkMode) {
                when {
                    onboardingDone == null -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background)
                        )
                    }
                    onboardingDone == false -> {
                        OnboardingScreen(
                            onFinished = {
                                scope.launch { preferencesManager.setOnboardingDone(true) }
                            }
                        )
                    }
                    currentUser == null -> {
                        AuthScreen(
                            onAuthSuccess = {
                                currentUser = Firebase.auth.currentUser
                            }
                        )
                    }
                    else -> {
                        val user = currentUser!!
                        key(user.uid) {
                            AuthenticatedStudyApp(
                                uid = user.uid,
                                initialDisplayName = user.displayName ?: "Student",
                                userEmail = user.email,
                                initialPhotoUrl = user.photoUrl?.toString().orEmpty(),
                                preferencesManager = preferencesManager,
                                cachedDarkMode = cachedDarkMode
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureAppCheck(this, intent)
    }
}

@Composable
private fun AuthenticatedStudyApp(
    uid: String,
    initialDisplayName: String,
    userEmail: String?,
    initialPhotoUrl: String,
    preferencesManager: PreferencesManager,
    cachedDarkMode: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: StudyViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                StudyViewModel(
                    uid = uid,
                    initialDisplayName = initialDisplayName,
                    initialEmail = userEmail.orEmpty(),
                    initialPhotoUrl = initialPhotoUrl,
                    repository = StudyRepository(context.applicationContext),
                    aiService = AiStudyService(),
                    preferencesManager = preferencesManager
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val notesState by viewModel.notesState.collectAsStateWithLifecycle()
    val attemptsState by viewModel.quizAttemptsState.collectAsStateWithLifecycle()
    val tasksState by viewModel.studyTasksState.collectAsStateWithLifecycle()
    val logsState by viewModel.studyLogsState.collectAsStateWithLifecycle()

    val solverState by viewModel.solverState.collectAsStateWithLifecycle()
    val notesGenState by viewModel.notesGenState.collectAsStateWithLifecycle()
    val quizGenState by viewModel.quizGenState.collectAsStateWithLifecycle()
    val isGeneratingPlan by viewModel.isGeneratingPlan.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isChatBusy by viewModel.isChatBusy.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
    val pendingPrompt by viewModel.pendingAssistantPrompt.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val notes = (notesState as? UiState.Success)?.data.orEmpty()
    val attempts = (attemptsState as? UiState.Success)?.data.orEmpty()
    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val logs = (logsState as? UiState.Success)?.data.orEmpty()

    val activeDarkMode = profile?.darkMode ?: cachedDarkMode
    val activeLanguage = AppLanguage.fromRaw(profile?.preferredLanguage)
    val educationLevel = profile?.educationLevel ?: "Class 10"
    val avatarPhotoUrl = profile?.photoUrl?.takeIf { it.isNotBlank() }
        ?: initialPhotoUrl.takeIf { it.isNotBlank() }
    val resolvedEmail = userEmail?.takeIf { it.isNotBlank() }
        ?: profile?.email?.takeIf { it.isNotBlank() }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = currentRoute in topLevelRoutes

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.toastMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun navigateToTopLevel(screen: Screen) {
        navController.navigate(screen.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    AiStudyGuruTheme(darkTheme = activeDarkMode) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 780.dp)
                    .align(Alignment.Center)
                    .windowInsetsPadding(WindowInsets.statusBars),
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .navigationBarsPadding()
                            .padding(bottom = if (showBottomBar) 78.dp else 12.dp)
                    )
                },
                bottomBar = {
                    if (showBottomBar) {
                        StudyBottomBar(
                            currentRoute = currentRoute,
                            onNavigate = { target -> navigateToTopLevel(target) }
                        )
                    }
                }
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = Screen.Home.route,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = innerPadding.calculateTopPadding()),
                    enterTransition = { fadeIn(tween(180)) },
                    exitTransition = { fadeOut(tween(140)) }
                ) {
                    composable(Screen.Home.route) {
                        HomeScreen(
                            profile = profile,
                            photoUrl = avatarPhotoUrl,
                            notes = notes,
                            attempts = attempts,
                            tasks = tasks,
                            logs = logs,
                            darkMode = activeDarkMode,
                            onNavigate = { target ->
                                if (target.route in topLevelRoutes) {
                                    navigateToTopLevel(target)
                                } else {
                                    navController.navigate(target.route)
                                }
                            },
                            onOpenNote = { noteId ->
                                navController.navigate(Screen.NoteDetail.createRoute(noteId))
                            },
                            onAskAiPrompt = { prompt ->
                                if (prompt.isNotBlank()) {
                                    viewModel.queueAssistantPrompt(prompt)
                                }
                                navigateToTopLevel(Screen.Assistant)
                            }
                        )
                    }

                    composable(Screen.Learn.route) {
                        LearnScreen(
                            notes = notes,
                            darkMode = activeDarkMode,
                            onNavigate = { target ->
                                if (target.route in topLevelRoutes) navigateToTopLevel(target)
                                else navController.navigate(target.route)
                            },
                            onOpenNote = { noteId ->
                                navController.navigate(Screen.NoteDetail.createRoute(noteId))
                            },
                            onDeleteNote = { viewModel.deleteNote(it) }
                        )
                    }

                    composable(Screen.Assistant.route) {
                        AiAssistantScreen(
                            messages = chatMessages,
                            isBusy = isChatBusy,
                            errorMessage = chatError,
                            defaultLanguage = activeLanguage,
                            educationLevel = educationLevel,
                            pendingPrompt = pendingPrompt,
                            onConsumePendingPrompt = { viewModel.consumePendingAssistantPrompt() },
                            onSendMessage = { text, lang -> viewModel.sendChatMessage(text, lang) },
                            onSaveAsNote = { title, subject, topic, lvl, type, lang, content ->
                                viewModel.saveNoteToLibrary(title, subject, topic, lvl, type, lang, content)
                            },
                            onClearChat = { viewModel.clearChat() }
                        )
                    }

                    composable(Screen.Progress.route) {
                        ProgressScreen(
                            profile = profile,
                            attempts = attempts,
                            logs = logs,
                            darkMode = activeDarkMode
                        )
                    }

                    composable(Screen.Profile.route) {
                        ProfileScreen(
                            profile = profile,
                            userEmail = resolvedEmail,
                            photoUrl = avatarPhotoUrl,
                            savedNotesCount = notes.size,
                            quizHistoryCount = attempts.size,
                            darkMode = activeDarkMode,
                            language = activeLanguage,
                            onToggleDarkMode = { viewModel.updateDarkMode(it) },
                            onSelectLanguage = { viewModel.updateLanguage(it) },
                            onUpdateProfile = { name, lvl, goal ->
                                viewModel.updateProfileDetails(name, lvl, goal)
                            },
                            onNavigate = { target -> navigateToTopLevel(target) },
                            onSignOut = {
                                signOutUser(credentialManager = credentialManager, scope = scope)
                            }
                        )
                    }

                    composable(Screen.Solver.route) {
                        Box(modifier = Modifier.navigationBarsPadding()) {
                            QuestionSolverScreen(
                                solverState = solverState,
                                defaultLanguage = activeLanguage,
                                educationLevel = educationLevel,
                                onBack = { navController.popBackStack() },
                                onSolve = { bitmap, text, subject, lang ->
                                    viewModel.solveQuestion(bitmap, text, subject, lang)
                                },
                                onSaveSolution = { title, subject, topic, lvl, type, lang, content ->
                                    viewModel.saveNoteToLibrary(title, subject, topic, lvl, type, lang, content)
                                },
                                onReset = { viewModel.resetSolver() }
                            )
                        }
                    }

                    composable(Screen.Notes.route) {
                        Box(modifier = Modifier.navigationBarsPadding()) {
                            NotesGeneratorScreen(
                                notesState = notesGenState,
                                defaultLanguage = activeLanguage,
                                defaultEducationLevel = educationLevel,
                                onBack = { navController.popBackStack() },
                                onGenerate = { topic, subject, lvl, detailed, lang ->
                                    viewModel.generateNotes(topic, subject, lvl, detailed, lang)
                                },
                                onSaveNote = { title, subject, topic, lvl, type, lang, content ->
                                    viewModel.saveNoteToLibrary(title, subject, topic, lvl, type, lang, content)
                                }
                            )
                        }
                    }

                    composable(Screen.Quiz.route) {
                        Box(modifier = Modifier.navigationBarsPadding()) {
                            QuizScreen(
                                mode = QuizMode.QUIZ,
                                quizState = quizGenState,
                                recentAttempts = attempts,
                                defaultLanguage = activeLanguage,
                                onBack = { navController.popBackStack() },
                                onGenerate = { topic, subject, count, lang, mode ->
                                    viewModel.generateQuiz(topic, subject, count, lang, mode)
                                },
                                onReset = { viewModel.resetQuizState() },
                                onRecordAttempt = { mode, topic, subject, score, total, secs, lang ->
                                    viewModel.saveQuizAttempt(mode, topic, subject, score, total, secs, lang)
                                }
                            )
                        }
                    }

                    composable(Screen.MockTest.route) {
                        Box(modifier = Modifier.navigationBarsPadding()) {
                            QuizScreen(
                                mode = QuizMode.MOCK_TEST,
                                quizState = quizGenState,
                                recentAttempts = attempts,
                                defaultLanguage = activeLanguage,
                                onBack = { navController.popBackStack() },
                                onGenerate = { topic, subject, count, lang, mode ->
                                    viewModel.generateQuiz(topic, subject, count, lang, mode)
                                },
                                onReset = { viewModel.resetQuizState() },
                                onRecordAttempt = { mode, topic, subject, score, total, secs, lang ->
                                    viewModel.saveQuizAttempt(mode, topic, subject, score, total, secs, lang)
                                }
                            )
                        }
                    }

                    composable(Screen.Planner.route) {
                        Box(modifier = Modifier.navigationBarsPadding()) {
                            StudyPlannerScreen(
                                tasks = tasks,
                                isGeneratingPlan = isGeneratingPlan,
                                language = activeLanguage,
                                onBack = { navController.popBackStack() },
                                onAddTask = { title, subject, dueDate, duration ->
                                    viewModel.addStudyTask(title, subject, dueDate, duration)
                                },
                                onToggleTask = { viewModel.toggleStudyTask(it) },
                                onDeleteTask = { viewModel.deleteStudyTask(it) },
                                onGenerateAiPlan = { goal, subjects, mins, lang ->
                                    viewModel.generateAiStudyPlan(goal, subjects, mins, lang)
                                }
                            )
                        }
                    }

                    composable(
                        route = Screen.NoteDetail.route,
                        arguments = listOf(navArgument("noteId") { type = NavType.StringType })
                    ) { backStack ->
                        val noteId = backStack.arguments?.getString("noteId").orEmpty()
                        val note = notes.firstOrNull { it.id == noteId }
                        Box(modifier = Modifier.navigationBarsPadding()) {
                            NoteDetailScreen(
                                note = note,
                                onBack = { navController.popBackStack() },
                                onDelete = { viewModel.deleteNote(it) }
                            )
                        }
                    }
                }
            }
        }
    }
}
