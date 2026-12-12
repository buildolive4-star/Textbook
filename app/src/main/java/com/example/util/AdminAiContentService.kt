package com.example.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.example.data.model.QuestionItem
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

data class ExtractedDocFile(
    val displayName: String,
    val extractedText: String
)

data class AiDraftedBlog(
    val title: String,
    val summary: String,
    val content: String,
    val readMinutes: Int
)

private const val AI_ADMIN_TAG = "AdminAiContentService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

/**
 * Admin AI tools powered by Firebase AI Logic (`Firebase.ai`):
 * 1. On-device `.docx` (Word) / `.txt` text extractor via Storage Access Framework URI.
 * 2. Gemini structured JSON MCQ parser (auto-converts Word/Text into ready-to-publish Mock Test questions).
 * 3. Gemini Blog article drafter for Gmsisuccess / Finzo coaching articles.
 */
object AdminAiContentService {

    private val mcqSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "questions" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "prompt" to Schema.string(description = "The question stem"),
                            "casePassage" to Schema.string(description = "Optional case study scenario passage if present, otherwise empty string"),
                            "type" to Schema.enumeration(
                                values = listOf("MCQ", "TRUE_FALSE", "CASE_STUDY"),
                                description = "Question type"
                            ),
                            "options" to Schema.array(
                                items = Schema.string(),
                                description = "2 to 4 answer options without leading A/B/C/D labels"
                            ),
                            "correctIndex" to Schema.integer(description = "0-based index of the correct option"),
                            "explanation" to Schema.string(description = "Concise explanation of why the correct answer is right"),
                            "topic" to Schema.string(description = "Short topic name such as Independence, Risk Management, Governance, Audit Evidence"),
                            "marks" to Schema.integer(description = "Marks for this question, default 4")
                        ),
                        optionalProperties = listOf("casePassage", "explanation", "topic", "marks")
                    ),
                    description = "All extracted exam questions"
                )
            )
        )
    }

    private val blogSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Catchy, professional coaching article title under 120 chars"),
                "summary" to Schema.string(description = "2-sentence engaging summary under 300 chars"),
                "content" to Schema.string(description = "Well-structured practical coaching article with numbered tips and checklist"),
                "readMinutes" to Schema.integer(description = "Estimated reading time in minutes between 2 and 12")
            )
        )
    }

    private fun mcqConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = mcqSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun blogConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = blogSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryMcqModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = mcqConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackMcqModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = mcqConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primaryBlogModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = blogConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackBlogModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = blogConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun runStreamingJsonWithFailover(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: String
    ): String {
        suspend fun streamFrom(model: GenerativeModel): String {
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                }
            }
            return sb.toString()
        }

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { streamFrom(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_ADMIN_TAG, "Primary model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(AI_ADMIN_TAG, "Primary model transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { streamFrom(fallback) }
    }

    /**
     * Reads text from a `.docx` (Microsoft Word OpenXML) or plain `.txt` / `.csv` document URI
     * selected via zero-permission Storage Access Framework (`OpenDocument`).
     */
    suspend fun extractTextFromDocumentUri(context: Context, uri: Uri): Result<ExtractedDocFile> =
        withContext(Dispatchers.IO) {
            try {
                val fileName = queryDisplayName(context, uri) ?: "document.docx"
                val lower = fileName.lowercase()
                val rawBytes = context.contentResolver.openInputStream(uri)?.use { input ->
                    val buffer = ByteArrayOutputStream()
                    val chunk = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val read = input.read(chunk)
                        if (read <= 0) break
                        total += read
                        if (total > 8 * 1024 * 1024) {
                            throw IllegalArgumentException("File is larger than 8 MB. Please upload a smaller Word/text file.")
                        }
                        buffer.write(chunk, 0, read)
                    }
                    buffer.toByteArray()
                } ?: return@withContext Result.failure(IllegalArgumentException("Could not open selected file."))

                val isZip = rawBytes.size >= 2 && rawBytes[0] == 0x50.toByte() && rawBytes[1] == 0x4B.toByte()
                val text = if (lower.endsWith(".docx") || isZip) {
                    extractDocxText(rawBytes)
                } else {
                    String(rawBytes, Charsets.UTF_8)
                }.trim()

                if (text.isBlank()) {
                    return@withContext Result.failure(
                        IllegalArgumentException("No readable text found in \"$fileName\". If it is an older .doc file, save it as .docx or copy-paste the text below.")
                    )
                }
                Result.success(ExtractedDocFile(displayName = fileName, extractedText = text.take(24000)))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_ADMIN_TAG, "Document extraction failed", e)
                Result.failure(e)
            }
        }

    private fun extractDocxText(bytes: ByteArray): String {
        val xmlBuilder = StringBuilder()
        ZipInputStream(bytes.inputStream()).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                if (entry.name == "word/document.xml") {
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(4096)
                    while (true) {
                        val r = zis.read(buf)
                        if (r <= 0) break
                        out.write(buf, 0, r)
                    }
                    xmlBuilder.append(out.toString(Charsets.UTF_8.name()))
                    break
                }
            }
        }
        val xml = xmlBuilder.toString()
        if (xml.isBlank()) return ""
        return xml
            .replace(Regex("</w:p>"), "\n")
            .replace(Regex("<w:tab[^>]*/?>"), "    ")
            .replace(Regex("<w:br[^>]*/?>"), "\n")
            .replace(Regex("<[^>]+>"), "")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace(Regex("[ \\t]+\\n"), "\n")
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Converts raw Word/Text MCQ content into clean, Firestore-ready [QuestionItem] objects
     * using Firebase AI Logic structured JSON output.
     */
    suspend fun extractMcqsFromRawText(
        rawText: String,
        defaultTopic: String
    ): Result<List<QuestionItem>> = withContext(Dispatchers.Default) {
        val cleanInput = rawText.trim().take(18000)
        if (cleanInput.length < 15) {
            return@withContext Result.failure(IllegalArgumentException("Please upload a Word file or paste MCQ questions first."))
        }
        try {
            val prompt = buildString {
                appendLine("You are an expert exam question parser for CIA, CS, CMA, and Board coaching mock tests.")
                appendLine("Extract EVERY multiple-choice, True/False, or Case Study question from the source document below.")
                appendLine("Rules:")
                appendLine("1. Preserve exact wording of each question and its options (strip leading A./B./C./D. prefixes from options).")
                appendLine("2. If an answer key is present in the text, set correctIndex (0-based) accurately. If not explicitly given, infer the single most accurate answer.")
                appendLine("3. Provide a clear, concise 1-2 sentence explanation for every question.")
                appendLine("4. Use type 'TRUE_FALSE' for True/False questions, 'CASE_STUDY' if there is a scenario/passage (put scenario in casePassage), otherwise 'MCQ'.")
                appendLine("5. Default topic if unclear: ${defaultTopic.ifBlank { "General" }}. Default marks: 4.")
                appendLine("6. Extract up to 25 questions cleanly.")
                appendLine()
                appendLine("SOURCE CONTENT:")
                append(cleanInput)
            }

            val jsonStr = runStreamingJsonWithFailover(primaryMcqModel, fallbackMcqModel, prompt)
            if (jsonStr.isBlank()) {
                return@withContext Result.failure(IllegalStateException("AI returned an empty response. Please try again."))
            }

            val root = JSONObject(jsonStr)
            val arr = root.optJSONArray("questions")
                ?: return@withContext Result.failure(IllegalStateException("Could not find any questions in the document."))

            val result = mutableListOf<QuestionItem>()
            for (i in 0 until arr.length().coerceAtMost(30)) {
                val obj = arr.optJSONObject(i) ?: continue
                val promptText = obj.optString("prompt", "").trim().take(480)
                if (promptText.length < 4) continue
                val optsJson = obj.optJSONArray("options")
                val options = mutableListOf<String>()
                if (optsJson != null) {
                    for (j in 0 until optsJson.length().coerceAtMost(4)) {
                        val opt = optsJson.optString(j, "").trim().take(180)
                        if (opt.isNotBlank()) options.add(opt)
                    }
                }
                if (options.size < 2) continue
                val rawType = obj.optString("type", "MCQ").uppercase()
                val safeType = if (rawType in setOf("MCQ", "TRUE_FALSE", "CASE_STUDY")) rawType else "MCQ"
                val safeCorrect = obj.optInt("correctIndex", 0).coerceIn(0, options.lastIndex)
                val casePassage = obj.optString("casePassage", "").trim().take(1200)
                val explanation = obj.optString("explanation", "Review the relevant standard/concept carefully.").trim().take(580)
                val topic = obj.optString("topic", defaultTopic).trim().ifBlank { defaultTopic.ifBlank { "General" } }.take(60)
                val marks = obj.optInt("marks", 4).coerceIn(1, 20)

                result.add(
                    QuestionItem(
                        prompt = promptText,
                        type = safeType,
                        casePassage = casePassage,
                        options = options,
                        correctIndex = safeCorrect.toLong(),
                        explanation = explanation,
                        topic = topic,
                        marks = marks.toLong()
                    )
                )
            }

            if (result.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("No valid MCQs could be parsed. Make sure each question has options."))
            }
            Result.success(result)
        } catch (e: TimeoutCancellationException) {
            Log.e(AI_ADMIN_TAG, "MCQ extraction timed out", e)
            Result.failure(Exception("AI extraction timed out. Try uploading fewer questions at once (10-20 per batch)."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_ADMIN_TAG, "MCQ extraction failed", e)
            Result.failure(e)
        }
    }

    /**
     * Generates a complete ready-to-publish coaching blog draft for Admin review.
     */
    suspend fun draftBlogArticleWithAi(topic: String, category: String): Result<AiDraftedBlog> =
        withContext(Dispatchers.Default) {
            val cleanTopic = topic.trim().take(160)
            if (cleanTopic.length < 3) {
                return@withContext Result.failure(IllegalArgumentException("Enter a blog topic first (e.g. 'How to crack CIA Part 1 in 60 days')."))
            }
            try {
                val prompt = buildString {
                    appendLine("You are the senior academic faculty writer for Gmsisuccess / Finzo Coaching Academy (Goregaon West, Mumbai).")
                    appendLine("Write a high-value, practical coaching blog article for $category exam students.")
                    appendLine("Topic: $cleanTopic")
                    appendLine("Make it crisp, motivating, actionable, with clear numbered sections and exam-day takeaways. Keep content plain text with clean line breaks (no raw markdown symbols like ### or **).")
                }
                val jsonStr = runStreamingJsonWithFailover(primaryBlogModel, fallbackBlogModel, prompt)
                if (jsonStr.isBlank()) {
                    return@withContext Result.failure(IllegalStateException("AI returned an empty blog draft."))
                }
                val json = JSONObject(jsonStr)
                val title = json.optString("title", cleanTopic).trim().take(140)
                val summary = json.optString("summary", "").trim().take(380)
                val content = json.optString("content", "").trim().take(7500)
                val readMinutes = json.optInt("readMinutes", 5).coerceIn(2, 15)
                if (content.length < 40) {
                    return@withContext Result.failure(IllegalStateException("Draft content was too short. Please try again."))
                }
                Result.success(
                    AiDraftedBlog(
                        title = title,
                        summary = summary.ifBlank { content.take(180) },
                        content = content,
                        readMinutes = readMinutes
                    )
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_ADMIN_TAG, "Blog draft timed out", e)
                Result.failure(Exception("AI blog drafting timed out. Please try again."))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_ADMIN_TAG, "Blog draft failed", e)
                Result.failure(e)
            }
        }
}
