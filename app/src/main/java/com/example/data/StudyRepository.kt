package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class StudyRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to save and sync your study data.")
    }

    private fun <T> Flow<T>.wrapFirestoreErrors(
        uid: String,
        operationType: OperationType,
        path: String
    ): Flow<T> = this.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    fun observeProfile(uid: String): Flow<UserProfile?> = flow {
        if (uid.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .wrapFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observeNotes(uid: String): Flow<List<SavedNote>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/notes"
        emitAll(
            db.collection("users").document(uid).collection("notes")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        SavedNote::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .wrapFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeQuizAttempts(uid: String): Flow<List<QuizAttempt>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/quiz_attempts"
        emitAll(
            db.collection("users").document(uid).collection("quiz_attempts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        QuizAttempt::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .wrapFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeStudyTasks(uid: String): Flow<List<StudyTask>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/study_tasks"
        emitAll(
            db.collection("users").document(uid).collection("study_tasks")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        StudyTask::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .wrapFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeStudyLogs(uid: String): Flow<List<StudyLog>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/study_logs"
        emitAll(
            db.collection("users").document(uid).collection("study_logs")
                .orderBy("dateKey", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        StudyLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .wrapFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun ensureUserProfile(
        displayName: String,
        email: String = "",
        photoUrl: String = "",
        preferredLanguage: AppLanguage,
        darkMode: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val safeName = displayName.trim().ifBlank { "Student" }.take(80)
            val safeEmail = email.trim().take(254)
            val rawPhoto = photoUrl.trim().take(1000)
            val safePhotoUrl = if (rawPhoto.startsWith("https://")) rawPhoto else ""
            val snapshot = ref.get().await()
            if (!snapshot.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "photoUrl" to safePhotoUrl,
                    "educationLevel" to "Class 10",
                    "preferredLanguage" to preferredLanguage.name,
                    "darkMode" to darkMode,
                    "dailyGoalMinutes" to 45L,
                    "streakDays" to 1L,
                    "totalLessonsCompleted" to 0L,
                    "totalMinutesStudied" to 0L,
                    "lastStudyDate" to todayDateKey(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>()
                val storedEmail = snapshot.getString("email")
                val storedPhotoUrl = snapshot.getString("photoUrl")
                val storedName = snapshot.getString("displayName")
                if (safeEmail.isNotEmpty() && storedEmail != safeEmail) {
                    updates["email"] = safeEmail
                } else if (storedEmail == null) {
                    updates["email"] = safeEmail
                }
                if (safePhotoUrl.isNotEmpty() && storedPhotoUrl != safePhotoUrl) {
                    updates["photoUrl"] = safePhotoUrl
                } else if (storedPhotoUrl == null) {
                    updates["photoUrl"] = safePhotoUrl
                }
                if (storedName.isNullOrBlank() && safeName != "Student") {
                    updates["displayName"] = safeName
                }
                if (updates.isNotEmpty()) {
                    updates["updatedAt"] = FieldValue.serverTimestamp()
                    ref.update(updates).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfilePreferences(
        displayName: String? = null,
        educationLevel: String? = null,
        preferredLanguage: AppLanguage? = null,
        darkMode: Boolean? = null,
        dailyGoalMinutes: Long? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            displayName?.let { updates["displayName"] = it.trim().ifBlank { "Student" }.take(80) }
            educationLevel?.let { updates["educationLevel"] = it.trim().ifBlank { "Class 10" }.take(60) }
            preferredLanguage?.let { updates["preferredLanguage"] = it.name }
            darkMode?.let { updates["darkMode"] = it }
            dailyGoalMinutes?.let { updates["dailyGoalMinutes"] = it.coerceIn(10L, 720L) }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveNote(
        title: String,
        subject: String,
        topic: String,
        educationLevel: String,
        noteType: NoteType,
        language: AppLanguage,
        content: String,
        minutesSpent: Long = 10L
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notes"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("notes").document()
            docPath = ref.path
            val safeTitle = title.trim().ifBlank { "Study Note" }.take(200)
            val safeSubject = subject.trim().ifBlank { "General" }.take(80)
            val safeTopic = topic.trim().take(200)
            val safeLevel = educationLevel.trim().take(60)
            val safeContent = content.trim().take(29500)
            require(safeContent.isNotEmpty()) { "Note content cannot be empty." }

            val payload = mapOf(
                "userId" to uid,
                "title" to safeTitle,
                "subject" to safeSubject,
                "topic" to safeTopic,
                "educationLevel" to safeLevel,
                "noteType" to noteType.name,
                "language" to language.name,
                "content" to safeContent,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            recordStudyActivity(minutesDelta = minutesSpent, lessonsDelta = 1L, quizzesDelta = 0L)
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteNote(noteId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notes/$noteId"
        return try {
            val uid = requireUserId()
            require(noteId.isNotBlank()) { "Note ID must not be blank." }
            val ref = db.collection("users").document(uid).collection("notes").document(noteId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordQuizAttempt(
        mode: QuizMode,
        topic: String,
        subject: String,
        score: Int,
        totalQuestions: Int,
        timeSpentSeconds: Int,
        language: AppLanguage
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/quiz_attempts"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("quiz_attempts").document()
            docPath = ref.path
            val safeTotal = totalQuestions.coerceIn(1, 200)
            val safeScore = score.coerceIn(0, safeTotal)
            val safeSeconds = timeSpentSeconds.coerceIn(0, 18000)
            val payload = mapOf(
                "userId" to uid,
                "mode" to mode.name,
                "topic" to topic.trim().ifBlank { subject }.take(200),
                "subject" to subject.trim().ifBlank { "General" }.take(80),
                "score" to safeScore.toLong(),
                "totalQuestions" to safeTotal.toLong(),
                "timeSpentSeconds" to safeSeconds.toLong(),
                "language" to language.name,
                "createdAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            val minutes = (safeSeconds / 60).coerceAtLeast(3).toLong()
            recordStudyActivity(minutesDelta = minutes, lessonsDelta = 0L, quizzesDelta = 1L)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addStudyTask(
        title: String,
        subject: String,
        dueDate: String,
        durationMinutes: Int
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/study_tasks"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("study_tasks").document()
            docPath = ref.path
            val safeTitle = title.trim().take(160)
            require(safeTitle.isNotEmpty()) { "Task title cannot be empty." }
            val payload = mapOf(
                "userId" to uid,
                "title" to safeTitle,
                "subject" to subject.trim().ifBlank { "General" }.take(80),
                "dueDate" to dueDate.trim().ifBlank { todayDateKey() }.take(20),
                "durationMinutes" to durationMinutes.coerceIn(5, 480).toLong(),
                "completed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleStudyTaskCompleted(task: StudyTask): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/study_tasks/${task.id}"
        return try {
            val uid = requireUserId()
            require(task.id.isNotBlank()) { "Task ID must not be blank." }
            val newCompleted = !task.completed
            val ref = db.collection("users").document(uid).collection("study_tasks").document(task.id)
            docPath = ref.path
            ref.update(
                mapOf(
                    "completed" to newCompleted,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (newCompleted) {
                recordStudyActivity(
                    minutesDelta = task.durationMinutes.coerceIn(5L, 180L),
                    lessonsDelta = 1L,
                    quizzesDelta = 0L
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteStudyTask(taskId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/study_tasks/$taskId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("study_tasks").document(taskId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordStudyActivity(
        minutesDelta: Long,
        lessonsDelta: Long,
        quizzesDelta: Long
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/study_logs"
        return try {
            val uid = requireUserId()
            val today = todayDateKey()
            val yesterday = todayDateKey(-1)
            val logRef = db.collection("users").document(uid).collection("study_logs").document(today)
            docPath = logRef.path
            val logSnap = logRef.get().await()
            if (!logSnap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "dateKey" to today,
                    "minutesStudied" to minutesDelta.coerceIn(0L, 1440L),
                    "lessonsCompleted" to lessonsDelta.coerceIn(0L, 200L),
                    "quizzesCompleted" to quizzesDelta.coerceIn(0L, 200L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                logRef.set(payload).await()
            } else {
                val existingMins = (logSnap.get("minutesStudied") as? Number)?.toLong() ?: 0L
                val existingLessons = (logSnap.get("lessonsCompleted") as? Number)?.toLong() ?: 0L
                val existingQuizzes = (logSnap.get("quizzesCompleted") as? Number)?.toLong() ?: 0L
                logRef.update(
                    mapOf(
                        "minutesStudied" to (existingMins + minutesDelta).coerceIn(0L, 1440L),
                        "lessonsCompleted" to (existingLessons + lessonsDelta).coerceIn(0L, 200L),
                        "quizzesCompleted" to (existingQuizzes + quizzesDelta).coerceIn(0L, 200L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Update aggregate profile metrics & streak safely
            val profileRef = db.collection("users").document(uid)
            docPath = profileRef.path
            val profileSnap = profileRef.get().await()
            if (profileSnap.exists()) {
                val lastDate = profileSnap.getString("lastStudyDate") ?: ""
                val currentStreak = (profileSnap.get("streakDays") as? Number)?.toLong() ?: 1L
                val totalLessons = (profileSnap.get("totalLessonsCompleted") as? Number)?.toLong() ?: 0L
                val totalMinutes = (profileSnap.get("totalMinutesStudied") as? Number)?.toLong() ?: 0L
                val nextStreak = when (lastDate) {
                    today -> currentStreak.coerceAtLeast(1L)
                    yesterday -> (currentStreak + 1L).coerceAtMost(3650L)
                    else -> 1L
                }
                profileRef.update(
                    mapOf(
                        "streakDays" to nextStreak,
                        "totalLessonsCompleted" to (totalLessons + lessonsDelta).coerceIn(0L, 100000L),
                        "totalMinutesStudied" to (totalMinutes + minutesDelta).coerceIn(0L, 1000000L),
                        "lastStudyDate" to today,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
