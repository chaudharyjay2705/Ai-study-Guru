package com.example.ui

sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object Learn : Screen("learn")
    data object Assistant : Screen("assistant")
    data object Progress : Screen("progress")
    data object Profile : Screen("profile")
    data object Solver : Screen("solver")
    data object Notes : Screen("notes")
    data object Quiz : Screen("quiz")
    data object MockTest : Screen("mock_test")
    data object Planner : Screen("planner")
    data object NoteDetail : Screen("note_detail/{noteId}") {
        fun createRoute(noteId: String): String = "note_detail/$noteId"
    }
}

val topLevelRoutes = setOf(
    Screen.Home.route,
    Screen.Learn.route,
    Screen.Assistant.route,
    Screen.Progress.route,
    Screen.Profile.route
)
