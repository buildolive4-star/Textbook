package com.example.data.repository

import android.util.Log
import com.example.data.firebase.forceRefreshAppCheckToken
import com.example.data.firebase.installedAppCheckLabel
import com.example.data.firebase.verifyOrRefreshAppCheck
import com.example.util.DirectGeminiApiClient
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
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

private const val TAG = "AiTeacherRepository"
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

class AiTeacherRepository {

    private val tutorSystemPromptText: String =
        """
        You are "Finzo AI Teacher" (by Gmsisuccess Coaching Academy), an encouraging, accurate academic & professional exam tutor for both:
        1. Professional Coaching Tracks: CIA (Certified Internal Auditor Part 1, Part 2, Part 3 - IIA Global Standards, Risk Management, Governance, Audit Evidence, Case Studies), CS, and CMA exam preparation.
        2. School & Board Students: Indian Boards (CBSE, ICSE, State Boards, Classes 1–12).
        Guidelines:
        - Format every answer cleanly with short `###` section headings, numbered steps (`1.`, `2.`, `3.`), bullet points, and bold (`**...**`) key terms.
        - Highlight key takeaways using clear labels like `Formula:`, `Example:`, `Exam Tip:`, or `Final Answer:` on their own lines whenever helpful.
        - For MCQs and Case Studies, explain the 4-step elimination technique and why each wrong option is ruled out.
        - For Mathematics, Finance, and Costing, show every step clearly and verify the final answer.
        - When a textbook paragraph is provided, ground your explanation strictly in that paragraph and clearly note if something goes beyond the given excerpt.
        - If an answer is uncertain or depends on a specific syllabus/board edition, say so honestly instead of guessing.
        - Respond strictly in the requested language (English, Hindi, Tamil, Telugu, Bengali, Marathi, Gujarati, Kannada, Malayalam, Punjabi, Odia, Urdu, Assamese, Sanskrit, or Maithili) using its authentic native script and clear, student-friendly wording.
        - When explaining formulas or technical terms in an Indian regional language, keep standard mathematical symbols and optionally include the common English exam term in parentheses so students score well.
        """.trimIndent()

    private val tutorSystemInstruction by lazy {
        content {
            text(tutorSystemPromptText)
        }
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = tutorSystemInstruction
        )

    // Lazily initialized so Firebase.ai is only evaluated after App Check is wired in MainActivity.onCreate()
    private val primaryModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW minimizes latency safely.
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        verifyOrRefreshAppCheck().getOrThrow()
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if ("app check" in e.message.orEmpty().lowercase()) {
                Log.w(TAG, "App Check rejected token ($installedAppCheckLabel); force-refreshing once", e)
                forceRefreshAppCheckToken().getOrThrow()
                try {
                    return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
                } catch (retryErr: Exception) {
                    throw IllegalStateException(
                        "App Check rejected ($installedAppCheckLabel): ${retryErr.localizedMessage ?: retryErr.message}",
                        retryErr
                    )
                }
            }
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun streamTutorResponse(
        studentClass: String,
        board: String,
        language: String,
        subject: String?,
        userPrompt: String,
        paragraphContext: String? = null
    ): Flow<String> = flow {
        val fullPrompt = buildString {
            appendLine("Student Profile: $studentClass ($board Board)")
            if (!subject.isNullOrBlank()) {
                appendLine("Subject: $subject")
            }
            appendLine("Preferred Response Language: $language")
            if (!paragraphContext.isNullOrBlank()) {
                appendLine()
                appendLine("Textbook Paragraph to Explain:")
                appendLine("\"\"\"")
                appendLine(paragraphContext.trim())
                appendLine("\"\"\"")
            }
            appendLine()
            appendLine("Student Question:")
            appendLine(userPrompt.trim())
        }

        try {
            if (DirectGeminiApiClient.hasConfiguredApiKey()) {
                var lastChunk = ""
                DirectGeminiApiClient.streamText(
                    systemInstruction = tutorSystemPromptText,
                    userPrompt = fullPrompt
                ).collect { accumulated ->
                    lastChunk = accumulated
                    emit(accumulated)
                }
                if (lastChunk.isBlank()) {
                    throw IllegalStateException("AI Teacher returned an empty response. Please try again.")
                }
                return@flow
            }

            val finalText = runWithFallback { model ->
                val accumulated = StringBuilder()
                model.generateContentStream(fullPrompt).collect { chunk ->
                    val piece = chunk.text
                    if (!piece.isNullOrEmpty()) {
                        accumulated.append(piece)
                        emit(accumulated.toString())
                    }
                }
                accumulated.toString()
            }
            if (finalText.isBlank()) {
                throw IllegalStateException("AI Teacher returned an empty response. Please try again.")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI Teacher streaming timed out after fallback attempt", e)
            throw IllegalStateException("AI Teacher took too long to respond. Please retry.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI Teacher generation failed", e)
            throw e
        }
    }
}
