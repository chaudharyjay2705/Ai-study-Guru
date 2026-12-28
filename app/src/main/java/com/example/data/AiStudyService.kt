package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiStudyService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

sealed interface AiStreamUpdate {
    data class Chunk(val fullText: String) : AiStreamUpdate
    data class Complete(val fullText: String) : AiStreamUpdate
}

class AiStudyService {

    private val primaryTextModel by lazy { createTextModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackTextModel by lazy { createTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private val quizSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string(description = "Clear multiple choice question text"),
                        "options" to Schema.array(
                            items = Schema.string(description = "One concise answer option without A/B/C/D prefix"),
                            description = "Exactly 4 answer choices"
                        ),
                        "correctIndex" to Schema.integer(description = "Zero-based index of the single correct option (0, 1, 2, or 3)"),
                        "explanation" to Schema.string(description = "Concise, student-friendly explanation of why the correct option is right")
                    )
                ),
                description = "List of generated multiple-choice questions"
            )
        )
    )

    private val studyPlanSchema = Schema.obj(
        properties = mapOf(
            "tasks" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Actionable study task title under 10 words"),
                        "subject" to Schema.string(description = "Academic subject label"),
                        "durationMinutes" to Schema.integer(description = "Estimated study minutes between 15 and 90"),
                        "dayOffset" to Schema.integer(description = "Day offset starting from 0 (today) up to 6")
                    )
                ),
                description = "Actionable study tasks covering the upcoming week"
            )
        )
    )

    private val primaryQuizModel by lazy {
        createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, quizSchema, maxTokens = 8192)
    }
    private val fallbackQuizModel by lazy {
        createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, quizSchema, maxTokens = 8192)
    }

    private val primaryPlanModel by lazy {
        createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, studyPlanSchema, maxTokens = 4096)
    }
    private val fallbackPlanModel by lazy {
        createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, studyPlanSchema, maxTokens = 4096)
    }

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are AI Study Guru, a warm, crystal-clear, encouraging personal tutor for students. " +
                        "Structure answers cleanly using short headings (prefix headings with ##), bold key terms with **term**, " +
                        "and clear bullet points starting with '- '. Keep explanations intuitive, accurate, and exam-ready."
                )
            }
        )

    private fun createJsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int
    ): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = maxTokens
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun solveQuestion(
        image: Bitmap?,
        additionalText: String,
        subject: String,
        language: AppLanguage
    ): Flow<AiStreamUpdate> = flow {
        val instruction = buildString {
            appendLine("Subject: $subject")
            appendLine("Respond strictly in: ${language.promptName}")
            if (image != null) {
                appendLine("1. First extract the exact question text you see in the image under heading: ## Extracted Question")
                appendLine("2. Solve it clearly step-by-step under heading: ## Step-by-Step Solution")
                appendLine("3. Give the final answer clearly under heading: ## Final Answer")
                appendLine("4. Add a simple easy-to-remember concept tip under heading: ## Easy Explanation")
            } else {
                appendLine("1. Restate the question clearly under heading: ## Question")
                appendLine("2. Solve it clearly step-by-step under heading: ## Step-by-Step Solution")
                appendLine("3. Give the final answer clearly under heading: ## Final Answer")
                appendLine("4. Add a simple easy-to-remember concept tip under heading: ## Easy Explanation")
            }
            if (additionalText.isNotBlank()) {
                appendLine("Student's question / notes: $additionalText")
            }
        }

        val promptContent = content {
            if (image != null) {
                image(image)
            }
            text(instruction)
        }

        val fullText = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    emit(AiStreamUpdate.Chunk(sb.toString()))
                }
            }
            sb.toString()
        }

        if (fullText.isBlank()) {
            throw IllegalStateException("AI Study Guru returned an empty response. Please try again.")
        }
        emit(AiStreamUpdate.Complete(fullText))
    }

    fun generateNotes(
        topic: String,
        subject: String,
        educationLevel: String,
        detailed: Boolean,
        language: AppLanguage
    ): Flow<AiStreamUpdate> = flow {
        val lengthGuidance = if (detailed) {
            "Provide comprehensive, detailed revision notes with deep intuition, worked examples, formulas/dates where relevant, common mistakes to avoid, and a quick recap."
        } else {
            "Provide crisp, high-yield short revision notes ideal for quick exam review before a test."
        }

        val prompt = """
            Create well-structured study notes for a student.
            Subject: $subject
            Topic: $topic
            Education Level: $educationLevel
            Language: ${language.promptName}
            Depth: $lengthGuidance

            Format with clean headings (##):
            ## Overview
            ## Key Definitions
            ## Core Concepts & Examples
            ## Important Points to Remember
            ## Quick Self-Check Tip
        """.trimIndent()

        val fullText = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    emit(AiStreamUpdate.Chunk(sb.toString()))
                }
            }
            sb.toString()
        }

        if (fullText.isBlank()) {
            throw IllegalStateException("Could not generate notes right now. Please try again.")
        }
        emit(AiStreamUpdate.Complete(fullText))
    }

    suspend fun generateQuiz(
        topic: String,
        subject: String,
        questionCount: Int,
        language: AppLanguage,
        mode: QuizMode
    ): GeneratedQuiz {
        val safeCount = questionCount.coerceIn(3, 20)
        val prompt = """
            Generate exactly $safeCount multiple-choice questions for a ${mode.label.lowercase()}.
            Subject: $subject
            Topic: $topic
            Language: ${language.promptName}

            Rules:
            - Each question must have exactly 4 distinct options.
            - Provide correctIndex as 0, 1, 2, or 3.
            - Provide a clear, educational explanation for the correct answer.
            - Mix conceptual understanding and application questions suitable for students.
        """.trimIndent()

        val jsonString = runWithFallback(primaryQuizModel, fallbackQuizModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Quiz generation returned empty output. Please try again.")
        }

        val root = JSONObject(jsonString)
        val arr = root.getJSONArray("questions")
        val questions = mutableListOf<QuizQuestion>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val optsArr = obj.getJSONArray("options")
            val options = (0 until optsArr.length()).map { optsArr.getString(it) }
            if (options.size < 2) continue
            val correctIdx = obj.optInt("correctIndex", 0).coerceIn(0, options.lastIndex)
            questions.add(
                QuizQuestion(
                    question = obj.getString("question"),
                    options = options,
                    correctIndex = correctIdx,
                    explanation = obj.optString("explanation", "Review this concept for deeper understanding.")
                )
            )
        }
        if (questions.isEmpty()) {
            throw IllegalStateException("Unable to parse generated quiz questions. Please retry.")
        }
        return GeneratedQuiz(
            topic = topic.ifBlank { subject },
            subject = subject,
            mode = mode,
            language = language,
            questions = questions
        )
    }

    fun sendChatMessage(
        history: List<ChatMessage>,
        newMessage: String,
        language: AppLanguage
    ): Flow<AiStreamUpdate> = flow {
        val chatHistory = history
            .filter { it.text.isNotBlank() && !it.isStreaming }
            .takeLast(14)
            .map { msg ->
                content(if (msg.isUser) "user" else "model") {
                    text(msg.text)
                }
            }

        val promptWithLang = "Respond in ${language.promptName}. Student asks: $newMessage"

        val fullText = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val chat = model.startChat(history = chatHistory)
            val sb = StringBuilder()
            chat.sendMessageStream(promptWithLang).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    emit(AiStreamUpdate.Chunk(sb.toString()))
                }
            }
            sb.toString()
        }

        if (fullText.isBlank()) {
            throw IllegalStateException("AI tutor returned an empty reply. Please try again.")
        }
        emit(AiStreamUpdate.Complete(fullText))
    }

    suspend fun generateStudyPlan(
        goal: String,
        subjects: String,
        dailyMinutes: Int,
        language: AppLanguage
    ): List<SuggestedTask> {
        val prompt = """
            Create 5 practical, motivating study tasks spread across the next 5 days.
            Student goal: $goal
            Subjects to cover: $subjects
            Target daily time: $dailyMinutes minutes
            Language for titles: ${language.promptName}
            Keep durationMinutes between 15 and 90, and dayOffset between 0 and 4.
        """.trimIndent()

        val jsonString = runWithFallback(primaryPlanModel, fallbackPlanModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Study plan generation returned empty output.")
        }
        val root = JSONObject(jsonString)
        val arr = root.getJSONArray("tasks")
        return (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            SuggestedTask(
                title = obj.optString("title", "Review key chapter").take(140),
                subject = obj.optString("subject", "General").take(60),
                durationMinutes = obj.optInt("durationMinutes", 30).coerceIn(15, 90),
                dayOffset = obj.optInt("dayOffset", i).coerceIn(0, 6)
            )
        }
    }
}
