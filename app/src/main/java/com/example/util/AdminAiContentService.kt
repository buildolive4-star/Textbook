package com.example.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.example.data.firebase.forceRefreshAppCheckToken
import com.example.data.firebase.installedAppCheckLabel
import com.example.data.firebase.verifyOrRefreshAppCheck
import com.example.data.model.QuestionItem
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

data class ExtractedDocFile(
    val displayName: String,
    val extractedText: String
)

data class LoadedAdminSource(
    val displayName: String,
    val mimeType: String,
    val pdfBytes: ByteArray? = null,
    val extractedText: String = "",
    val sizeBytes: Long = 0L
) {
    val isPdf: Boolean get() = mimeType == "application/pdf" && pdfBytes != null
    val sizeLabel: String
        get() {
            val kb = (sizeBytes / 1024L).coerceAtLeast(1L)
            return if (kb >= 1024L) String.format("%.1f MB", kb / 1024f) else "$kb KB"
        }
}

data class AiDraftedBlog(
    val title: String,
    val summary: String,
    val content: String,
    val readMinutes: Int
)

data class AiGeneratedStudyNote(
    val title: String,
    val chapterTitle: String,
    val description: String,
    val contentBody: String
)

data class AiCustomCreation(
    val title: String,
    val summary: String,
    val content: String,
    val suggestedTarget: String
)

private const val AI_ADMIN_TAG = "AdminAiContentService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_PDF_INLINE_BYTES = 18 * 1024 * 1024 // < 20 MB Gemini inline limit
private const val MAX_TEXT_FILE_BYTES = 8 * 1024 * 1024

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

/**
 * Admin AI Studio powered by Firebase AI Logic (`Firebase.ai`):
 * 1. Reads PDF (`.pdf` up to 18 MB multimodal inlineData), Word (`.docx`), or `.txt` files via SAF.
 * 2. Analyzes PDF/Word/Text directly with Gemini (`gemini-4-hydrogen` LOW -> `gemini-3.5-flash-lite` MINIMAL failover)
 *    to generate Mock Test MCQs, Study Notes/Summaries, Blog Articles, Textbook Chapters, or any Custom Output.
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
                    description = "All extracted or generated exam questions"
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
                "readMinutes" to Schema.integer(description = "Estimated reading time in minutes between 2 and 15")
            )
        )
    }

    private val studyNoteSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Clear study material / chapter title under 120 chars"),
                "chapterTitle" to Schema.string(description = "Short module or chapter subtitle under 80 chars"),
                "description" to Schema.string(description = "1-2 sentence summary for students under 280 chars"),
                "contentBody" to Schema.string(description = "Comprehensive, well-organized study notes, key concepts, formulas, examples, and exam takeaways")
            )
        )
    }

    private val customCreationSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Clear title for the generated output under 120 chars"),
                "summary" to Schema.string(description = "Brief 1-2 line overview under 260 chars"),
                "content" to Schema.string(description = "Complete plain-text formatted output fulfilling the admin instruction thoroughly"),
                "suggestedTarget" to Schema.enumeration(
                    values = listOf("STUDY_NOTE", "BLOG", "ANNOUNCEMENT", "TEXTBOOK_CHAPTER"),
                    description = "Best destination inside the Finzo app for this content"
                )
            )
        )
    }

    private fun structuredConfig(schema: Schema, maxTokens: Int, level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = maxTokens
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryMcqModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = structuredConfig(mcqSchema, 8192, ThinkingLevel.LOW)
        )
    }

    private val fallbackMcqModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = structuredConfig(mcqSchema, 8192, ThinkingLevel.MINIMAL)
        )
    }

    private val primaryBlogModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = structuredConfig(blogSchema, 4096, ThinkingLevel.LOW)
        )
    }

    private val fallbackBlogModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = structuredConfig(blogSchema, 4096, ThinkingLevel.MINIMAL)
        )
    }

    private val primaryStudyNoteModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = structuredConfig(studyNoteSchema, 8192, ThinkingLevel.LOW)
        )
    }

    private val fallbackStudyNoteModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = structuredConfig(studyNoteSchema, 8192, ThinkingLevel.MINIMAL)
        )
    }

    private val primaryCustomModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = structuredConfig(customCreationSchema, 8192, ThinkingLevel.LOW)
        )
    }

    private val fallbackCustomModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = structuredConfig(customCreationSchema, 8192, ThinkingLevel.MINIMAL)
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

    private suspend fun runStreamingContentWithFailover(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        promptContent: Content
    ): String {
        // Verify / refresh App Check first so provider errors are visible instead of masked dummy-token 403s
        verifyOrRefreshAppCheck().getOrThrow()

        suspend fun streamFrom(model: GenerativeModel): String {
            val sb = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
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
            if ("app check" in e.message.orEmpty().lowercase()) {
                Log.w(AI_ADMIN_TAG, "App Check rejected token ($installedAppCheckLabel); force-refreshing once", e)
                forceRefreshAppCheckToken().getOrThrow()
                try {
                    return withTimeout(PRIMARY_TIMEOUT_MS) { streamFrom(primary) }
                } catch (retryErr: Exception) {
                    throw IllegalStateException(
                        "App Check rejected ($installedAppCheckLabel): ${retryErr.localizedMessage ?: retryErr.message}",
                        retryErr
                    )
                }
            }
            if (!isTransientFailure(e)) throw e
            Log.w(AI_ADMIN_TAG, "Primary model transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { streamFrom(fallback) }
    }

    private fun schemaString(desc: String): JSONObject =
        JSONObject().put("type", "STRING").put("description", desc)

    private fun schemaInt(desc: String): JSONObject =
        JSONObject().put("type", "INTEGER").put("description", desc)

    private fun schemaEnum(values: List<String>, desc: String): JSONObject =
        JSONObject()
            .put("type", "STRING")
            .put("enum", JSONArray(values))
            .put("description", desc)

    private val mcqSchemaJson: JSONObject by lazy {
        val questionProps = JSONObject()
            .put("prompt", schemaString("The question stem"))
            .put("casePassage", schemaString("Optional case study scenario passage if present, otherwise empty string"))
            .put("type", schemaEnum(listOf("MCQ", "TRUE_FALSE", "CASE_STUDY"), "Question type"))
            .put(
                "options",
                JSONObject()
                    .put("type", "ARRAY")
                    .put("items", JSONObject().put("type", "STRING"))
                    .put("description", "2 to 4 answer options without leading A/B/C/D labels")
            )
            .put("correctIndex", schemaInt("0-based index of the correct option"))
            .put("explanation", schemaString("Concise explanation of why the correct answer is right"))
            .put("topic", schemaString("Short topic name such as Independence, Risk Management, Governance, Audit Evidence"))
            .put("marks", schemaInt("Marks for this question, default 4"))

        val questionItemObj = JSONObject()
            .put("type", "OBJECT")
            .put("properties", questionProps)
            .put("required", JSONArray(listOf("prompt", "type", "options", "correctIndex")))

        JSONObject()
            .put("type", "OBJECT")
            .put(
                "properties",
                JSONObject().put(
                    "questions",
                    JSONObject()
                        .put("type", "ARRAY")
                        .put("items", questionItemObj)
                        .put("description", "All extracted or generated exam questions")
                )
            )
            .put("required", JSONArray(listOf("questions")))
    }

    private val blogSchemaJson: JSONObject by lazy {
        JSONObject()
            .put("type", "OBJECT")
            .put(
                "properties",
                JSONObject()
                    .put("title", schemaString("Catchy, professional coaching article title under 120 chars"))
                    .put("summary", schemaString("2-sentence engaging summary under 300 chars"))
                    .put("content", schemaString("Well-structured practical coaching article with numbered tips and checklist"))
                    .put("readMinutes", schemaInt("Estimated reading time in minutes between 2 and 15"))
            )
            .put("required", JSONArray(listOf("title", "summary", "content", "readMinutes")))
    }

    private val studyNoteSchemaJson: JSONObject by lazy {
        JSONObject()
            .put("type", "OBJECT")
            .put(
                "properties",
                JSONObject()
                    .put("title", schemaString("Clear study material / chapter title under 120 chars"))
                    .put("chapterTitle", schemaString("Short module or chapter subtitle under 80 chars"))
                    .put("description", schemaString("1-2 sentence summary for students under 280 chars"))
                    .put("contentBody", schemaString("Comprehensive, well-organized study notes, key concepts, formulas, examples, and exam takeaways"))
            )
            .put("required", JSONArray(listOf("title", "chapterTitle", "description", "contentBody")))
    }

    private val customCreationSchemaJson: JSONObject by lazy {
        JSONObject()
            .put("type", "OBJECT")
            .put(
                "properties",
                JSONObject()
                    .put("title", schemaString("Clear title for the generated output under 120 chars"))
                    .put("summary", schemaString("Brief 1-2 line overview under 260 chars"))
                    .put("content", schemaString("Complete plain-text formatted output fulfilling the admin instruction thoroughly"))
                    .put(
                        "suggestedTarget",
                        schemaEnum(
                            listOf("STUDY_NOTE", "BLOG", "ANNOUNCEMENT", "TEXTBOOK_CHAPTER"),
                            "Best destination inside the Finzo app for this content"
                        )
                    )
            )
            .put("required", JSONArray(listOf("title", "summary", "content", "suggestedTarget")))
    }

    private fun isLikelyTransientMessage(message: String): Boolean {
        val lower = message.lowercase()
        return TRANSIENT_HTTP_REGEX.containsMatchIn(lower) ||
            TRANSIENT_PHRASES.any { it in lower } ||
            "temporarily busy" in lower ||
            "high traffic" in lower
    }

    private suspend fun generateJsonFromSource(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        responseSchemaJson: JSONObject,
        maxOutputTokens: Int,
        source: LoadedAdminSource?,
        fallbackRawText: String,
        instructionText: String,
        onStatus: ((String) -> Unit)? = null
    ): String {
        if (DirectGeminiApiClient.hasConfiguredApiKey()) {
            val extraText = when {
                source != null && !source.isPdf && source.extractedText.isNotBlank() ->
                    source.extractedText
                fallbackRawText.isNotBlank() ->
                    fallbackRawText
                else -> ""
            }
            val pdfBytes = if (source != null && source.isPdf) source.pdfBytes else null
            return try {
                DirectGeminiApiClient.generateStructuredJson(
                    instructionText = instructionText,
                    extraText = extraText,
                    pdfBytes = pdfBytes,
                    responseSchema = responseSchemaJson,
                    maxOutputTokens = maxOutputTokens,
                    onStatus = onStatus
                )
            } catch (e: CancellationException) {
                throw e
            } catch (directErr: Exception) {
                if (isLikelyTransientMessage(directErr.message.orEmpty())) {
                    Log.w(AI_ADMIN_TAG, "Direct Gemini hit transient spike; trying Firebase AI Logic backup pool", directErr)
                    onStatus?.invoke("Switching to backup AI pool...")
                    val promptContent = buildSourcePrompt(source, fallbackRawText, instructionText)
                    try {
                        val backupJson = runStreamingContentWithFailover(primary, fallback, promptContent)
                        if (backupJson.isNotBlank()) return backupJson
                    } catch (backupErr: CancellationException) {
                        throw backupErr
                    } catch (backupErr: Exception) {
                        Log.w(AI_ADMIN_TAG, "Firebase AI Logic backup pool also unavailable", backupErr)
                    }
                }
                throw directErr
            }
        }
        val promptContent = buildSourcePrompt(source, fallbackRawText, instructionText)
        return runStreamingContentWithFailover(primary, fallback, promptContent)
    }

    private fun buildSourcePrompt(
        source: LoadedAdminSource?,
        fallbackRawText: String,
        instructionText: String
    ): Content {
        return content {
            val pdf = source?.pdfBytes
            if (source != null && source.isPdf && pdf != null) {
                inlineData(pdf, "application/pdf")
            }
            text(
                buildString {
                    appendLine(instructionText.trim())
                    val textPayload = when {
                        source != null && !source.isPdf && source.extractedText.isNotBlank() ->
                            source.extractedText.take(20000)
                        fallbackRawText.isNotBlank() ->
                            fallbackRawText.trim().take(20000)
                        else -> ""
                    }
                    if (textPayload.isNotBlank()) {
                        appendLine()
                        appendLine("ADDITIONAL / SOURCE TEXT:")
                        append(textPayload)
                    }
                }
            )
        }
    }

    /**
     * Loads a PDF (up to 18 MB for direct Gemini multimodal analysis), `.docx` (Word), or `.txt` URI.
     */
    suspend fun loadSourceDocumentFromUri(context: Context, uri: Uri): Result<LoadedAdminSource> =
        withContext(Dispatchers.IO) {
            try {
                val fileName = queryDisplayName(context, uri) ?: "document"
                val lower = fileName.lowercase()
                val detectedMime = context.contentResolver.getType(uri).orEmpty().lowercase()

                val rawBytes = context.contentResolver.openInputStream(uri)?.use { input ->
                    val buffer = ByteArrayOutputStream()
                    val chunk = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val read = input.read(chunk)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_PDF_INLINE_BYTES) {
                            throw IllegalArgumentException("File exceeds 18 MB limit for direct AI analysis. Please upload a smaller PDF or Word file.")
                        }
                        buffer.write(chunk, 0, read)
                    }
                    buffer.toByteArray()
                } ?: return@withContext Result.failure(IllegalArgumentException("Could not open selected file."))

                if (rawBytes.isEmpty()) {
                    return@withContext Result.failure(IllegalArgumentException("Selected file \"$fileName\" is empty."))
                }

                val hasPdfMagic = rawBytes.size >= 4 &&
                    rawBytes[0] == 0x25.toByte() && // %
                    rawBytes[1] == 0x50.toByte() && // P
                    rawBytes[2] == 0x44.toByte() && // D
                    rawBytes[3] == 0x46.toByte()    // F

                if (hasPdfMagic || lower.endsWith(".pdf") || detectedMime == "application/pdf") {
                    return@withContext Result.success(
                        LoadedAdminSource(
                            displayName = if (fileName.contains(".")) fileName else "$fileName.pdf",
                            mimeType = "application/pdf",
                            pdfBytes = rawBytes,
                            extractedText = "",
                            sizeBytes = rawBytes.size.toLong()
                        )
                    )
                }

                if (rawBytes.size > MAX_TEXT_FILE_BYTES) {
                    return@withContext Result.failure(
                        IllegalArgumentException("Word/text file is larger than 8 MB. Please upload a smaller file.")
                    )
                }

                val isZip = rawBytes.size >= 2 && rawBytes[0] == 0x50.toByte() && rawBytes[1] == 0x4B.toByte()
                val text = if (lower.endsWith(".docx") || isZip) {
                    extractDocxText(rawBytes)
                } else {
                    String(rawBytes, Charsets.UTF_8)
                }.trim()

                if (text.isBlank()) {
                    return@withContext Result.failure(
                        IllegalArgumentException("No readable text found in \"$fileName\". Try saving as .pdf or .docx.")
                    )
                }
                Result.success(
                    LoadedAdminSource(
                        displayName = fileName,
                        mimeType = "text/plain",
                        pdfBytes = null,
                        extractedText = text.take(24000),
                        sizeBytes = rawBytes.size.toLong()
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_ADMIN_TAG, "Source document loading failed", e)
                Result.failure(e)
            }
        }

    /**
     * Backward-compatible `.docx`/`.txt` text extractor.
     */
    suspend fun extractTextFromDocumentUri(context: Context, uri: Uri): Result<ExtractedDocFile> =
        loadSourceDocumentFromUri(context, uri).mapCatching { loaded ->
            if (loaded.isPdf) {
                throw IllegalArgumentException("\"${loaded.displayName}\" is a PDF. Use the AI PDF & Word Studio above to analyze PDFs directly!")
            }
            ExtractedDocFile(displayName = loaded.displayName, extractedText = loaded.extractedText)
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
     * Generates or extracts the EXACT requested number of exam-grade MCQs (1 to 50)
     * from copy-pasted study content, notes, chapters, or raw questions.
     * Uses compact 5-question batches with automatic adaptive retry and model cooldown failover
     * so large 20–50 MCQ tests succeed reliably even during peak traffic.
     */
    suspend fun generateOrExtractMcqs(
        source: LoadedAdminSource?,
        fallbackRawText: String,
        defaultTopic: String,
        requestedCount: Int = 10,
        customInstructions: String = "",
        existingQuestions: List<QuestionItem> = emptyList(),
        onProgress: (generatedSoFar: Int, target: Int) -> Unit = { _, _ -> },
        onStatus: (String) -> Unit = {}
    ): Result<List<QuestionItem>> = withContext(Dispatchers.Default) {
        val textContent = when {
            fallbackRawText.trim().length >= 10 -> fallbackRawText.trim()
            source?.extractedText?.trim().orEmpty().length >= 10 -> source!!.extractedText.trim()
            else -> ""
        }
        val hasPdf = source?.isPdf == true
        if (!hasPdf && textContent.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("Please paste your study content or topic text first (at least 10 characters).")
            )
        }
        val targetCount = requestedCount.coerceIn(1, 50)
        val collected = existingQuestions.toMutableList()
        val seenPrompts = HashSet<String>().apply {
            existingQuestions.forEach { q ->
                val k = q.prompt.lowercase().replace(Regex("[^a-z0-9]"), "").take(80)
                if (k.isNotEmpty()) add(k)
            }
        }
        val newlyGeneratedAtLeastOne = existingQuestions.isNotEmpty()
        var lastTransientError: Exception? = null

        try {
            val maxBatches = ((targetCount - collected.size).coerceAtLeast(1) + 4) / 5 + 3
            var batchIndex = 0
            var shrinkNextBatch = false
            while (collected.size < targetCount && batchIndex < maxBatches) {
                currentCoroutineContext().ensureActive()
                val remaining = targetCount - collected.size
                val defaultChunk = if (shrinkNextBatch) 3 else 5
                val batchSize = remaining.coerceAtMost(defaultChunk)
                shrinkNextBatch = false
                batchIndex++

                val alreadyCoveredSummary = if (collected.isNotEmpty()) {
                    collected.takeLast(25).mapIndexed { i, q -> "${i + 1}. ${q.prompt.take(90)}" }.joinToString("\n")
                } else {
                    ""
                }

                val instruction = buildString {
                    appendLine("You are an expert exam question author for Finzo / Gmsisuccess Coaching Academy (CIA, CS, CMA, and School Boards).")
                    appendLine("Read the pasted study content carefully and generate EXACTLY $batchSize distinct, high-quality exam MCQs grounded in that content.")
                    appendLine("STRICT RULES:")
                    appendLine("- Return ONLY a valid JSON object matching: {\"questions\": [{\"prompt\": \"...\", \"casePassage\": \"\", \"type\": \"MCQ\", \"options\": [\"opt1\", \"opt2\", \"opt3\", \"opt4\"], \"correctIndex\": 0, \"explanation\": \"...\", \"topic\": \"...\", \"marks\": 4}]}")
                    appendLine("- Generate EXACTLY $batchSize items inside the \"questions\" array.")
                    appendLine("- If the pasted content already contains MCQs, extract them accurately (strip A./B./C./D. prefixes) and create additional exam MCQs if needed to reach $batchSize.")
                    appendLine("- Mix conceptual MCQ, TRUE_FALSE, and CASE_STUDY (put scenario passage in casePassage) where helpful.")
                    appendLine("- Every question MUST have 4 clear options (2 for TRUE_FALSE), an accurate 0-based correctIndex, and a crisp 1-2 sentence explanation.")
                    appendLine("- Default topic: ${defaultTopic.ifBlank { "General" }}. Default marks: 4.")
                    if (customInstructions.isNotBlank()) {
                        appendLine("- ADMIN SPECIFIC REQUEST: ${customInstructions.trim().take(500)}")
                    }
                    if (alreadyCoveredSummary.isNotBlank()) {
                        appendLine("- DO NOT REPEAT any of these already generated questions; create fresh, different questions:")
                        appendLine(alreadyCoveredSummary)
                    }
                }

                onStatus("Generating batch $batchIndex (${collected.size}/$targetCount done)...")

                val jsonStr = try {
                    generateJsonFromSource(
                        primary = primaryMcqModel,
                        fallback = fallbackMcqModel,
                        responseSchemaJson = mcqSchemaJson,
                        maxOutputTokens = 4096,
                        source = if (hasPdf) source else null,
                        fallbackRawText = textContent,
                        instructionText = instruction,
                        onStatus = onStatus
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (batchErr: Exception) {
                    if (isLikelyTransientMessage(batchErr.message.orEmpty()) && lastTransientError == null) {
                        lastTransientError = batchErr
                        onStatus("AI server busy — waiting 2s & retrying smaller batch...")
                        delay(2_200L)
                        shrinkNextBatch = true
                        continue
                    }
                    throw batchErr
                }

                if (jsonStr.isBlank()) {
                    if (collected.isNotEmpty()) break
                    return@withContext Result.failure(IllegalStateException("AI returned an empty response. Please tap Retry."))
                }

                val parsedBatch = parseMcqItemsFromJson(jsonStr, defaultTopic, limit = batchSize + 2)
                var addedInBatch = 0
                for (item in parsedBatch) {
                    if (collected.size >= targetCount) break
                    val normKey = item.prompt.lowercase().replace(Regex("[^a-z0-9]"), "").take(80)
                    if (normKey.isNotEmpty() && seenPrompts.add(normKey)) {
                        collected.add(item)
                        addedInBatch++
                    }
                }
                onProgress(collected.size, targetCount)
                if (addedInBatch == 0) break
                // Tiny pacing gap between batches prevents tripping per-minute rate limits on large 25–50 MCQ tests
                if (collected.size < targetCount) {
                    delay(450L)
                }
            }

            if (collected.isEmpty()) {
                return@withContext Result.failure(
                    lastTransientError ?: IllegalStateException("No valid MCQs could be generated. Please paste clearer study content and try again.")
                )
            }
            Result.success(collected.take(targetCount))
        } catch (e: TimeoutCancellationException) {
            Log.e(AI_ADMIN_TAG, "Text MCQ generation timed out", e)
            if (collected.isNotEmpty() || newlyGeneratedAtLeastOne) {
                Result.success(collected.take(targetCount))
            } else {
                Result.failure(Exception("AI took too long to respond. Please check your internet and tap Retry."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_ADMIN_TAG, "Text MCQ generation failed", e)
            if (collected.isNotEmpty()) {
                Result.success(collected.take(targetCount))
            } else {
                Result.failure(e)
            }
        }
    }

    private fun parseMcqItemsFromJson(
        jsonStr: String,
        defaultTopic: String,
        limit: Int
    ): List<QuestionItem> {
        val root = JSONObject(jsonStr)
        val arr = root.optJSONArray("questions") ?: return emptyList()
        val result = mutableListOf<QuestionItem>()
        for (i in 0 until arr.length().coerceAtMost(limit)) {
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
        return result
    }

    /**
     * Backward-compatible helper for raw text MCQ extraction.
     */
    suspend fun extractMcqsFromRawText(
        rawText: String,
        defaultTopic: String
    ): Result<List<QuestionItem>> = generateOrExtractMcqs(
        source = null,
        fallbackRawText = rawText,
        defaultTopic = defaultTopic,
        requestedCount = 20
    )

    /**
     * Analyzes a PDF / Word / Text source to generate structured Study Notes, Formula Sheet,
     * Revision Summary, or Textbook Chapter ready to publish in Finzo.
     */
    suspend fun generateStudyNotesFromSource(
        source: LoadedAdminSource?,
        fallbackRawText: String,
        subject: String,
        noteCategory: String,
        customInstructions: String = ""
    ): Result<AiGeneratedStudyNote> = withContext(Dispatchers.Default) {
        val hasPdf = source?.isPdf == true
        val hasText = (source?.extractedText?.isNotBlank() == true) || fallbackRawText.trim().length >= 10
        if (!hasPdf && !hasText) {
            return@withContext Result.failure(IllegalArgumentException("Please paste your topic or study content first."))
        }
        try {
            val instruction = buildString {
                appendLine("You are the Head Faculty author for Gmsisuccess / Finzo Coaching Academy.")
                appendLine("Analyze the provided study content and create high-impact $noteCategory for $subject students.")
                appendLine("Requirements:")
                appendLine("- Return ONLY a valid JSON object: {\"title\": \"...\", \"chapterTitle\": \"...\", \"description\": \"...\", \"contentBody\": \"...\"}")
                appendLine("- Output clean, readable plain text inside contentBody (no raw markdown ### or **). Use clear numbered headings and bullet points.")
                appendLine("- Capture key definitions, standards, formulas, step-by-step rules, and exam traps.")
                if (customInstructions.isNotBlank()) {
                    appendLine("- ADMIN SPECIFIC REQUEST: ${customInstructions.trim().take(500)}")
                }
            }
            val jsonStr = generateJsonFromSource(
                primary = primaryStudyNoteModel,
                fallback = fallbackStudyNoteModel,
                responseSchemaJson = studyNoteSchemaJson,
                maxOutputTokens = 8192,
                source = source,
                fallbackRawText = fallbackRawText,
                instructionText = instruction
            )
            if (jsonStr.isBlank()) {
                return@withContext Result.failure(IllegalStateException("AI returned an empty study note."))
            }
            val json = JSONObject(jsonStr)
            val title = json.optString("title", "$subject $noteCategory").trim().take(120)
            val chapterTitle = json.optString("chapterTitle", "Key Concepts & Revision").trim().take(80)
            val description = json.optString("description", "").trim().take(280)
            val body = json.optString("contentBody", "").trim().take(12000)
            if (body.length < 40) {
                return@withContext Result.failure(IllegalStateException("Generated notes were too short. Please retry."))
            }
            Result.success(
                AiGeneratedStudyNote(
                    title = title,
                    chapterTitle = chapterTitle,
                    description = description.ifBlank { body.take(180) },
                    contentBody = body
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(AI_ADMIN_TAG, "Study notes generation timed out", e)
            Result.failure(Exception("AI note generation timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_ADMIN_TAG, "Study notes generation failed", e)
            Result.failure(e)
        }
    }

    /**
     * Generates a coaching Blog article from either an uploaded PDF/Word document OR a text topic.
     */
    suspend fun draftBlogFromSource(
        source: LoadedAdminSource?,
        topicOrNotes: String,
        category: String,
        customInstructions: String = ""
    ): Result<AiDraftedBlog> = withContext(Dispatchers.Default) {
        val hasPdf = source?.isPdf == true
        val hasText = (source?.extractedText?.isNotBlank() == true) || topicOrNotes.trim().length >= 3
        if (!hasPdf && !hasText) {
            return@withContext Result.failure(IllegalArgumentException("Please paste content or enter a blog topic first."))
        }
        try {
            val instruction = buildString {
                appendLine("You are the senior academic faculty writer for Gmsisuccess / Finzo Coaching Academy (Goregaon West, Mumbai).")
                appendLine("Write a high-value, practical coaching blog article for $category exam students based on the provided content/topic.")
                appendLine("Return ONLY a valid JSON object: {\"title\": \"...\", \"summary\": \"...\", \"content\": \"...\", \"readMinutes\": 5}")
                appendLine("Make it crisp, motivating, actionable, with clear numbered sections and exam-day takeaways. Keep content plain text with clean line breaks (no raw markdown symbols like ### or **).")
                if (customInstructions.isNotBlank()) {
                    appendLine("ADMIN SPECIFIC REQUEST: ${customInstructions.trim().take(400)}")
                }
            }
            val jsonStr = generateJsonFromSource(
                primary = primaryBlogModel,
                fallback = fallbackBlogModel,
                responseSchemaJson = blogSchemaJson,
                maxOutputTokens = 4096,
                source = source,
                fallbackRawText = topicOrNotes,
                instructionText = instruction
            )
            if (jsonStr.isBlank()) {
                return@withContext Result.failure(IllegalStateException("AI returned an empty blog draft."))
            }
            val json = JSONObject(jsonStr)
            val title = json.optString("title", topicOrNotes.ifBlank { "$category Coaching Guide" }).trim().take(140)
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

    /**
     * Backward-compatible topic-based blog drafter.
     */
    suspend fun draftBlogArticleWithAi(topic: String, category: String): Result<AiDraftedBlog> =
        draftBlogFromSource(source = null, topicOrNotes = topic, category = category)

    /**
     * Custom Any-Task PDF/Text Analyzer: Admin enters any prompt (flashcards, Hinglish explanation,
     * checklist, viva Q&A, announcement, chapter summary, etc.) and Gemini builds it from the PDF.
     */
    suspend fun analyzeSourceWithCustomPrompt(
        source: LoadedAdminSource?,
        fallbackRawText: String,
        subject: String,
        adminPrompt: String
    ): Result<AiCustomCreation> = withContext(Dispatchers.Default) {
        val cleanPrompt = adminPrompt.trim()
        val hasPdf = source?.isPdf == true
        val hasText = (source?.extractedText?.isNotBlank() == true) || fallbackRawText.trim().length >= 5
        if (!hasPdf && !hasText && cleanPrompt.length < 5) {
            return@withContext Result.failure(IllegalArgumentException("Please paste study content or enter instructions for AI."))
        }
        if (cleanPrompt.length < 4) {
            return@withContext Result.failure(IllegalArgumentException("Tell AI what you want to create from this content (e.g., 'Make Hinglish revision flashcards')."))
        }
        try {
            val instruction = buildString {
                appendLine("You are the Finzo Coaching AI Studio Assistant for Gmsisuccess Coaching Academy ($subject).")
                appendLine("Follow the Admin's instruction accurately using the pasted study content.")
                appendLine("Return ONLY a valid JSON object: {\"title\": \"...\", \"summary\": \"...\", \"content\": \"...\", \"suggestedTarget\": \"STUDY_NOTE\"}")
                appendLine("Keep the output clean plain text with clear headings and bullet points (avoid raw markdown symbols like ### or **).")
                appendLine()
                appendLine("ADMIN INSTRUCTION:")
                appendLine(cleanPrompt.take(1200))
            }
            val jsonStr = generateJsonFromSource(
                primary = primaryCustomModel,
                fallback = fallbackCustomModel,
                responseSchemaJson = customCreationSchemaJson,
                maxOutputTokens = 8192,
                source = source,
                fallbackRawText = fallbackRawText,
                instructionText = instruction
            )
            if (jsonStr.isBlank()) {
                return@withContext Result.failure(IllegalStateException("AI returned an empty response. Please try again."))
            }
            val json = JSONObject(jsonStr)
            val title = json.optString("title", "$subject Custom Study Content").trim().take(120)
            val summary = json.optString("summary", "").trim().take(260)
            val content = json.optString("content", "").trim().take(12000)
            val rawTarget = json.optString("suggestedTarget", "STUDY_NOTE").uppercase()
            val target = if (rawTarget in setOf("STUDY_NOTE", "BLOG", "ANNOUNCEMENT", "TEXTBOOK_CHAPTER")) {
                rawTarget
            } else "STUDY_NOTE"

            if (content.length < 20) {
                return@withContext Result.failure(IllegalStateException("AI output was too short. Please try a clearer prompt."))
            }
            Result.success(
                AiCustomCreation(
                    title = title,
                    summary = summary.ifBlank { content.take(180) },
                    content = content,
                    suggestedTarget = target
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(AI_ADMIN_TAG, "Custom PDF analysis timed out", e)
            Result.failure(Exception("AI analysis timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_ADMIN_TAG, "Custom PDF analysis failed", e)
            Result.failure(e)
        }
    }
}
