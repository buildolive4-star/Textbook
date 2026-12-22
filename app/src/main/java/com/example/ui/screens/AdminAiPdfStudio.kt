package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CatalogHierarchy
import com.example.data.model.QuestionItem
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.EmeraldSecondary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FinzoCharcoal
import com.example.ui.theme.FinzoYellow
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SubjectComputerColor
import com.example.util.AdminAiContentService
import com.example.util.ContentShareHelper
import kotlinx.coroutines.launch

private enum class StudioOutputGoal(val label: String) {
    MOCK_TEST("Mock Test (MCQs)"),
    STUDY_NOTES("Study Notes"),
    BLOG("Blog Article"),
    TEXTBOOK("Textbook Chapter"),
    CUSTOM("Custom (Jo Chahe)")
}

@Composable
fun AdminAiPdfStudioCard(
    cloudName: String,
    uploadPreset: String,
    subjects: List<String>,
    categories: List<String>,
    courseSubjects: Map<String, List<String>> = emptyMap(),
    defaultAuthor: String,
    onPublishFullAssessment: (
        title: String, subject: String, classLevel: String, mode: String,
        category: String, durationMinutes: Int, instructions: String,
        questions: List<QuestionItem>, onDone: () -> Unit
    ) -> Unit,
    onPublishStudyMaterial: (
        title: String, category: String, subject: String, classLevel: String,
        chapterTitle: String, description: String, contentBody: String,
        videoUrl: String, videoDurationMinutes: Int, premiumOnly: Boolean,
        allowDownload: Boolean, thumbnailUrl: String, showOnHome: Boolean, onDone: () -> Unit
    ) -> Unit,
    onPublishBlog: (
        title: String, category: String, summary: String, content: String,
        author: String, readMinutes: Int, onDone: () -> Unit
    ) -> Unit,
    onPublishTextbook: (
        title: String, subject: String, classLevel: String, category: String,
        board: String, medium: String, description: String, premiumOnly: Boolean,
        chapterTitle: String, chapterBody: String, coverImageUrl: String,
        bookPdfUrl: String, allowDownload: Boolean, onDone: () -> Unit
    ) -> Unit,
    onPublishAnnouncement: (
        title: String, body: String, category: String, audience: String, onDone: () -> Unit
    ) -> Unit
) {
    // Keep signature compatible with AdminPanelScreen; copy-paste AI Studio does not upload PDFs
    @Suppress("UNUSED_VARIABLE") val unusedCloud = cloudName
    @Suppress("UNUSED_VARIABLE") val unusedPreset = uploadPreset

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedGoal by remember { mutableStateOf(StudioOutputGoal.MOCK_TEST) }
    var rawTextInput by remember { mutableStateOf("") }
    val courseTracks = remember(courseSubjects, categories) {
        (courseSubjects.keys + categories + listOf("CIA Part 1", "CIA Part 2", "Full Mock", "CMA", "CS", "Exam Tips"))
            .map { it.trim() }
            .filter { it.length >= 2 }
            .distinct()
    }
    var selectedCourseTrack by remember(courseTracks) {
        mutableStateOf(courseTracks.firstOrNull() ?: "CIA Part 1")
    }
    val nestedSubjects = remember(courseSubjects, selectedCourseTrack, subjects) {
        CatalogHierarchy.subjectsForCourse(courseSubjects, selectedCourseTrack, subjects)
    }
    var subject by remember(nestedSubjects) {
        mutableStateOf(nestedSubjects.firstOrNull() ?: selectedCourseTrack)
    }
    var customInstruction by remember { mutableStateOf("") }
    var mcqCountInput by remember { mutableStateOf("10") }
    val requestedCount = mcqCountInput.toIntOrNull()?.coerceIn(1, 50) ?: 10
    var noteCategory by remember { mutableStateOf("Chapter Notes") }
    var blogCategory by remember { mutableStateOf("CIA") }
    var bookCategory by remember(categories, selectedCourseTrack) {
        mutableStateOf(selectedCourseTrack.ifBlank { categories.firstOrNull() ?: "CIA Part 1" })
    }

    var isAnalyzing by remember { mutableStateOf(false) }
    var progressGenerated by remember { mutableIntStateOf(0) }
    var progressTarget by remember { mutableIntStateOf(0) }
    var aiStatusMessage by remember { mutableStateOf<String?>(null) }
    var studioError by remember { mutableStateOf<String?>(null) }
    val focusManager = LocalFocusManager.current

    // Generated Mock Test state
    var generatedQuestions by remember { mutableStateOf<List<QuestionItem>>(emptyList()) }
    var testTitle by remember { mutableStateOf("") }
    var testDuration by remember { mutableStateOf("30") }
    var testMode by remember { mutableStateOf("EXAM") }

    // Generated Study Note / Textbook / Blog / Custom output state
    var draftTitle by remember { mutableStateOf("") }
    var draftSubtitle by remember { mutableStateOf("") }
    var draftSummary by remember { mutableStateOf("") }
    var draftBody by remember { mutableStateOf("") }
    var draftReadMins by remember { mutableStateOf("5") }
    var pinToHome by remember { mutableStateOf(false) }
    var hasTextOutputReady by remember { mutableStateOf<StudioOutputGoal?>(null) }
    var lastPublishedBlogTitle by remember { mutableStateOf<String?>(null) }

    fun clearGeneratedPreview() {
        generatedQuestions = emptyList()
        hasTextOutputReady = null
        studioError = null
    }

    val wordCount = remember(rawTextInput) {
        rawTextInput.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, FinzoYellow)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Colorful Top Accent Header
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(FinzoYellow, AmberAccent, EmeraldSecondary)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = FinzoCharcoal)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Finzo AI Copy-Paste MCQ Studio",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Copy-paste any notes, chapter, or topic -> Enter how many MCQs you want (1–50) -> Generate & Publish live.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Step 1: Copy-Paste Content Section with 1-Tap Paste & Clear
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Step 1: Paste Your Content",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (wordCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = EmeraldSecondary.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "$wordCount words",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldSecondary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clipText = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                            if (clipText.isNotBlank()) {
                                rawTextInput = clipText
                                studioError = null
                                Toast.makeText(context, "Content pasted!", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Clipboard is empty.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("studio_paste_clipboard_button")
                    ) {
                        Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Paste", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                    if (rawTextInput.isNotBlank()) {
                        TextButton(onClick = { rawTextInput = "" }) {
                            Text("Clear", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = rawTextInput,
                onValueChange = { rawTextInput = it },
                label = { Text("Paste Study Notes, Chapter Text, or Questions *") },
                placeholder = { Text("Copy-paste paragraphs, syllabus topic, formulas, or raw notes here...") },
                minLines = 5,
                maxLines = 10,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("studio_raw_text_input")
            )

            // Step 2: What should AI create?
            Text("Step 2: What should AI create?", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StudioOutputGoal.entries) { goal ->
                    FilterChip(
                        selected = selectedGoal == goal,
                        onClick = {
                            selectedGoal = goal
                            clearGeneratedPreview()
                        },
                        label = { Text(goal.label, fontWeight = if (selectedGoal == goal) FontWeight.Bold else FontWeight.Medium) },
                        modifier = Modifier.testTag("studio_goal_${goal.name.lowercase()}")
                    )
                }
            }

            // Course -> Subject Track Hierarchy
            Text("Course / Program", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(courseTracks) { course ->
                    FilterChip(
                        selected = selectedCourseTrack == course,
                        onClick = {
                            selectedCourseTrack = course
                            bookCategory = course
                            val subs = CatalogHierarchy.subjectsForCourse(courseSubjects, course, subjects)
                            subject = subs.firstOrNull() ?: course
                        },
                        label = { Text(course, fontWeight = if (selectedCourseTrack == course) FontWeight.Bold else FontWeight.Medium) }
                    )
                }
            }
            Text(
                text = "Subject (under $selectedCourseTrack)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(nestedSubjects.distinct().take(20)) { tr ->
                    FilterChip(selected = subject == tr, onClick = { subject = tr }, label = { Text(tr) })
                }
            }

            // Goal-specific options (Custom MCQ Number Selector for MOCK_TEST)
            when (selectedGoal) {
                StudioOutputGoal.MOCK_TEST -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = FinzoYellow.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, FinzoYellow.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Number of MCQs to Generate",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Enter any count (1–50) or tap a preset below",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedTextField(
                                    value = mcqCountInput,
                                    onValueChange = { input ->
                                        val digits = input.filter { it.isDigit() }.take(2)
                                        mcqCountInput = digits
                                    },
                                    label = { Text("MCQs") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .width(96.dp)
                                        .testTag("studio_mcq_count_input")
                                )
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(listOf(5, 10, 15, 20, 25, 30)) { count ->
                                    FilterChip(
                                        selected = requestedCount == count && mcqCountInput == count.toString(),
                                        onClick = { mcqCountInput = count.toString() },
                                        label = { Text("$count MCQs", fontWeight = FontWeight.Bold) },
                                        modifier = Modifier.testTag("studio_mcq_preset_$count")
                                    )
                                }
                            }
                        }
                    }
                }
                StudioOutputGoal.STUDY_NOTES -> {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("Chapter Notes", "Formula Sheet", "Revision Notes", "Previous Year Papers")) { cat ->
                            FilterChip(selected = noteCategory == cat, onClick = { noteCategory = cat }, label = { Text(cat) })
                        }
                    }
                }
                StudioOutputGoal.BLOG -> {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("CIA", "CS", "CMA", "Exam Tips")) { cat ->
                            FilterChip(selected = blogCategory == cat, onClick = { blogCategory = cat }, label = { Text(cat) })
                        }
                    }
                }
                StudioOutputGoal.TEXTBOOK -> {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(categories) { cat ->
                            FilterChip(selected = bookCategory == cat, onClick = { bookCategory = cat }, label = { Text(cat) })
                        }
                    }
                }
                StudioOutputGoal.CUSTOM -> {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(
                            listOf(
                                "Make Hinglish revision notes & exam traps",
                                "Create 12-point exam checklist",
                                "Extract key definitions & Q&A flashcards",
                                "Draft important batch announcement"
                            )
                        ) { preset ->
                            FilterChip(
                                selected = customInstruction == preset,
                                onClick = { customInstruction = preset },
                                label = { Text(preset, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = customInstruction,
                onValueChange = { customInstruction = it },
                label = {
                    Text(
                        if (selectedGoal == StudioOutputGoal.CUSTOM) "Tell Gemini AI what you want to create *"
                        else "Special AI Instructions (Optional)"
                    )
                },
                placeholder = {
                    Text(
                        when (selectedGoal) {
                            StudioOutputGoal.MOCK_TEST -> "e.g. Include tricky logical reasoning & case study MCQs"
                            StudioOutputGoal.CUSTOM -> "e.g. Summarize into Hindi + English bullet points with 5 viva Q&As"
                            else -> "e.g. Keep it crisp for 5-minute revision"
                        }
                    )
                },
                minLines = if (selectedGoal == StudioOutputGoal.CUSTOM) 2 else 1,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("studio_custom_prompt_input")
            )

            val hasAnyInput = rawTextInput.trim().length >= 10 ||
                (selectedGoal != StudioOutputGoal.MOCK_TEST && customInstruction.trim().length >= 4)

            val runGeneration: (appendToExisting: Boolean) -> Unit = { appendToExisting ->
                focusManager.clearFocus()
                val finalCount = mcqCountInput.toIntOrNull()?.coerceIn(1, 50) ?: 10
                mcqCountInput = finalCount.toString()
                studioError = null
                lastPublishedBlogTitle = null
                val seedQuestions = if (appendToExisting && selectedGoal == StudioOutputGoal.MOCK_TEST) {
                    generatedQuestions
                } else {
                    emptyList()
                }
                progressGenerated = seedQuestions.size
                progressTarget = if (selectedGoal == StudioOutputGoal.MOCK_TEST) finalCount else 0
                aiStatusMessage = if (selectedGoal == StudioOutputGoal.MOCK_TEST) {
                    "Preparing $finalCount MCQs in smart batches..."
                } else {
                    "Connecting to Gemini AI..."
                }
                isAnalyzing = true
                scope.launch {
                    when (selectedGoal) {
                        StudioOutputGoal.MOCK_TEST -> {
                            val res = AdminAiContentService.generateOrExtractMcqs(
                                source = null,
                                fallbackRawText = rawTextInput,
                                defaultTopic = subject,
                                requestedCount = finalCount,
                                customInstructions = customInstruction,
                                existingQuestions = seedQuestions,
                                onProgress = { done, total ->
                                    progressGenerated = done
                                    progressTarget = total
                                },
                                onStatus = { msg ->
                                    aiStatusMessage = msg
                                }
                            )
                            isAnalyzing = false
                            aiStatusMessage = null
                            res.onSuccess { list ->
                                generatedQuestions = list
                                hasTextOutputReady = null
                                if (testTitle.isBlank()) {
                                    testTitle = "$subject Mock Test (${list.size} Qs)"
                                }
                                if (list.size < finalCount) {
                                    studioError = "Generated ${list.size}/$finalCount MCQs before the server got busy. You can tap 'Generate Remaining' below or publish these ${list.size} now."
                                }
                            }.onFailure { err ->
                                studioError = err.localizedMessage ?: "AI servers are busy right now. Please tap Retry."
                            }
                        }
                        StudioOutputGoal.STUDY_NOTES, StudioOutputGoal.TEXTBOOK -> {
                            val catLabel = if (selectedGoal == StudioOutputGoal.TEXTBOOK) "Textbook Chapter" else noteCategory
                            val res = AdminAiContentService.generateStudyNotesFromSource(
                                source = null,
                                fallbackRawText = rawTextInput.ifBlank { customInstruction },
                                subject = subject,
                                noteCategory = catLabel,
                                customInstructions = customInstruction
                            )
                            isAnalyzing = false
                            aiStatusMessage = null
                            res.onSuccess { note ->
                                generatedQuestions = emptyList()
                                draftTitle = note.title
                                draftSubtitle = note.chapterTitle
                                draftSummary = note.description
                                draftBody = note.contentBody
                                hasTextOutputReady = selectedGoal
                            }.onFailure { err ->
                                studioError = err.localizedMessage ?: "AI could not generate notes. Please tap Retry."
                            }
                        }
                        StudioOutputGoal.BLOG -> {
                            val res = AdminAiContentService.draftBlogFromSource(
                                source = null,
                                topicOrNotes = rawTextInput.ifBlank { customInstruction.ifBlank { subject } },
                                category = blogCategory,
                                customInstructions = customInstruction
                            )
                            isAnalyzing = false
                            aiStatusMessage = null
                            res.onSuccess { blog ->
                                generatedQuestions = emptyList()
                                draftTitle = blog.title
                                draftSummary = blog.summary
                                draftBody = blog.content
                                draftReadMins = blog.readMinutes.toString()
                                hasTextOutputReady = StudioOutputGoal.BLOG
                            }.onFailure { err ->
                                studioError = err.localizedMessage ?: "AI could not draft blog. Please tap Retry."
                            }
                        }
                        StudioOutputGoal.CUSTOM -> {
                            val res = AdminAiContentService.analyzeSourceWithCustomPrompt(
                                source = null,
                                fallbackRawText = rawTextInput,
                                subject = subject,
                                adminPrompt = customInstruction
                            )
                            isAnalyzing = false
                            aiStatusMessage = null
                            res.onSuccess { custom ->
                                generatedQuestions = emptyList()
                                draftTitle = custom.title
                                draftSubtitle = "AI Custom Creation"
                                draftSummary = custom.summary
                                draftBody = custom.content
                                hasTextOutputReady = StudioOutputGoal.CUSTOM
                            }.onFailure { err ->
                                studioError = err.localizedMessage ?: "AI custom generation failed. Please tap Retry."
                            }
                        }
                    }
                }
            }

            if (!studioError.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ErrorRed.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = studioError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = ErrorRed,
                            fontWeight = FontWeight.Medium
                        )
                        if (hasAnyInput && !isAnalyzing) {
                            OutlinedButton(
                                onClick = {
                                    val shouldAppend = selectedGoal == StudioOutputGoal.MOCK_TEST &&
                                        generatedQuestions.isNotEmpty() &&
                                        generatedQuestions.size < requestedCount
                                    runGeneration(shouldAppend)
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f)),
                                modifier = Modifier.testTag("studio_retry_button")
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (selectedGoal == StudioOutputGoal.MOCK_TEST &&
                                        generatedQuestions.isNotEmpty() &&
                                        generatedQuestions.size < requestedCount
                                    ) "Generate Remaining ${requestedCount - generatedQuestions.size}"
                                    else "Retry Now",
                                    color = ErrorRed,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { runGeneration(false) },
                enabled = !isAnalyzing && hasAnyInput,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = FinzoCharcoal, contentColor = FinzoYellow),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("studio_generate_ai_button")
            ) {
                if (isAnalyzing) {
                    CircularProgressIndicator(color = FinzoYellow, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    val loadingLabel = when {
                        selectedGoal == StudioOutputGoal.MOCK_TEST && progressTarget > 0 && progressGenerated > 0 ->
                            "Generating MCQs ($progressGenerated/$progressTarget)..."
                        selectedGoal == StudioOutputGoal.MOCK_TEST ->
                            "Generating $requestedCount MCQs with AI..."
                        else ->
                            "Gemini AI is generating content..."
                    }
                    Text(loadingLabel, fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (selectedGoal == StudioOutputGoal.MOCK_TEST) {
                            "Generate $requestedCount MCQs with AI"
                        } else {
                            "Create ${selectedGoal.label} with AI"
                        },
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            if (isAnalyzing) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (selectedGoal == StudioOutputGoal.MOCK_TEST && progressTarget > 0) {
                        LinearProgressIndicator(
                            progress = { (progressGenerated.toFloat() / progressTarget.toFloat()).coerceIn(0.06f, 1f) },
                            color = EmeraldSecondary,
                            trackColor = FinzoYellow.copy(alpha = 0.25f),
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(6.dp))
                        )
                    } else {
                        LinearProgressIndicator(
                            color = EmeraldSecondary,
                            trackColor = FinzoYellow.copy(alpha = 0.25f),
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(6.dp))
                        )
                    }
                    aiStatusMessage?.let { status ->
                        Text(
                            text = status,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // =========================================================================
            // STEP 3A: GENERATED MCQS PREVIEW & EDITABLE ANSWER KEY -> 1-TAP PUBLISH
            // =========================================================================
            if (generatedQuestions.isNotEmpty()) {
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "✓ ${generatedQuestions.size} Questions Ready to Publish",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = EmeraldSecondary
                    )
                    TextButton(onClick = { generatedQuestions = emptyList() }) { Text("Clear") }
                }

                if (selectedGoal == StudioOutputGoal.MOCK_TEST && generatedQuestions.size < requestedCount && !isAnalyzing) {
                    OutlinedButton(
                        onClick = { runGeneration(true) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("studio_top_up_mcqs_button")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Generate Remaining ${requestedCount - generatedQuestions.size} MCQs",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = testMode == "EXAM", onClick = { testMode = "EXAM" }, label = { Text("Timed Mock Exam") })
                    FilterChip(selected = testMode == "QUIZ", onClick = { testMode = "QUIZ" }, label = { Text("Daily Practice Quiz") })
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = testTitle,
                        onValueChange = { testTitle = it },
                        label = { Text("Test Title") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(2f)
                    )
                    OutlinedTextField(
                        value = testDuration,
                        onValueChange = { testDuration = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text("Mins") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                generatedQuestions.forEachIndexed { idx, q ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = SubjectComputerColor.copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        text = "Q${idx + 1} • ${q.type} • ${q.topic}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = SubjectComputerColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { generatedQuestions = generatedQuestions.filterIndexed { i, _ -> i != idx } }
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete question", tint = ErrorRed, modifier = Modifier.size(18.dp))
                                }
                            }
                            if (q.casePassage.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = FinzoYellow.copy(alpha = 0.14f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = q.casePassage,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                            }
                            Text(q.prompt, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            q.options.forEachIndexed { optIdx, opt ->
                                val isAns = optIdx == q.correctIndex.toInt()
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isAns) EmeraldSecondary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isAns) EmeraldSecondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            generatedQuestions = generatedQuestions.mapIndexed { qIdx, item ->
                                                if (qIdx == idx) item.copy(correctIndex = optIdx.toLong()) else item
                                            }
                                        }
                                ) {
                                    Text(
                                        text = "${('A' + optIdx)}) $opt" + if (isAns) "  ✓ Correct" else "",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isAns) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isAns) EmeraldSecondary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    )
                                }
                            }
                            if (q.explanation.isNotBlank()) {
                                Text(
                                    text = "Explanation: ${q.explanation}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        val finalTitle = testTitle.trim().ifBlank { "$subject Mock Test (${generatedQuestions.size} Qs)" }
                        val mins = testDuration.toIntOrNull()?.coerceIn(1, 180) ?: 30
                        onPublishFullAssessment(
                            finalTitle,
                            subject,
                            selectedCourseTrack.take(30).ifBlank { "Professional" },
                            testMode,
                            selectedCourseTrack.take(50).ifBlank { subject },
                            mins,
                            "AI-generated virtual mock exam from Gmsisuccess study material. Auto-submits on timer end with full Evaluation Report.",
                            generatedQuestions
                        ) {
                            generatedQuestions = emptyList()
                            rawTextInput = ""
                            testTitle = ""
                            customInstruction = ""
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = FinzoYellow, contentColor = FinzoCharcoal),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("studio_publish_mcq_button")
                ) {
                    Icon(Icons.Filled.Publish, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Publish ${generatedQuestions.size}-Question Test Live", fontWeight = FontWeight.ExtraBold)
                }
            }

            // =========================================================================
            // STEP 3B: GENERATED NOTES / BLOG / CHAPTER / CUSTOM -> EDIT & UPLOAD
            // =========================================================================
            val readyGoal = hasTextOutputReady
            if (readyGoal != null) {
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "✓ AI Output Ready — Review & Upload",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = EmeraldSecondary
                    )
                    Row {
                        IconButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Finzo AI Output", "$draftTitle\n\n$draftBody"))
                                Toast.makeText(context, "Copied to clipboard!", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy AI content")
                        }
                        TextButton(onClick = { hasTextOutputReady = null }) { Text("Clear") }
                    }
                }

                OutlinedTextField(
                    value = draftTitle,
                    onValueChange = { draftTitle = it },
                    label = { Text("Title") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (readyGoal == StudioOutputGoal.STUDY_NOTES || readyGoal == StudioOutputGoal.TEXTBOOK) {
                    OutlinedTextField(
                        value = draftSubtitle,
                        onValueChange = { draftSubtitle = it },
                        label = { Text("Chapter / Module Title") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (readyGoal == StudioOutputGoal.BLOG) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = draftSummary,
                            onValueChange = { draftSummary = it },
                            label = { Text("Short Summary") },
                            minLines = 2,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(2f)
                        )
                        OutlinedTextField(
                            value = draftReadMins,
                            onValueChange = { draftReadMins = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("Min") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                OutlinedTextField(
                    value = draftBody,
                    onValueChange = { draftBody = it },
                    label = { Text("Full Generated Content (Editable)") },
                    minLines = 7,
                    maxLines = 14,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("studio_generated_body_input")
                )

                if (readyGoal == StudioOutputGoal.STUDY_NOTES || readyGoal == StudioOutputGoal.CUSTOM) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Pin to Student Home Screen", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        Switch(checked = pinToHome, onCheckedChange = { pinToHome = it })
                    }
                }

                when (readyGoal) {
                    StudioOutputGoal.STUDY_NOTES -> {
                        Button(
                            onClick = {
                                onPublishStudyMaterial(
                                    draftTitle.trim().ifBlank { "$subject Notes" },
                                    noteCategory,
                                    subject,
                                    selectedCourseTrack.take(30).ifBlank { "Professional" },
                                    draftSubtitle.trim().ifBlank { "AI Summary" },
                                    draftSummary.trim().ifBlank { draftBody.take(180) },
                                    draftBody,
                                    "",
                                    0,
                                    false,
                                    true,
                                    "",
                                    pinToHome
                                ) {
                                    hasTextOutputReady = null
                                }
                            },
                            enabled = draftTitle.trim().length >= 2 && draftBody.trim().length >= 20,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FinzoYellow, contentColor = FinzoCharcoal),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("studio_publish_notes_button")
                        ) {
                            Icon(Icons.Filled.Publish, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Publish Study Notes Live", fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    StudioOutputGoal.BLOG -> {
                        Button(
                            onClick = {
                                val mins = draftReadMins.toIntOrNull()?.coerceIn(1, 30) ?: 5
                                val savedTitle = draftTitle.trim()
                                onPublishBlog(
                                    savedTitle,
                                    blogCategory,
                                    draftSummary.trim().ifBlank { draftBody.take(180) },
                                    draftBody,
                                    defaultAuthor.ifBlank { "Gmsisuccess Faculty" },
                                    mins
                                ) {
                                    lastPublishedBlogTitle = savedTitle
                                    hasTextOutputReady = null
                                }
                            },
                            enabled = draftTitle.trim().length >= 3 && draftBody.trim().length >= 20,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FinzoYellow, contentColor = FinzoCharcoal),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("studio_publish_blog_button")
                        ) {
                            Icon(Icons.Filled.Article, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Publish Blog Article Live", fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    StudioOutputGoal.TEXTBOOK -> {
                        Button(
                            onClick = {
                                onPublishTextbook(
                                    draftTitle.trim().ifBlank { "$subject Guide" },
                                    subject,
                                    selectedCourseTrack.take(30).ifBlank { "Professional" },
                                    bookCategory,
                                    "CBSE",
                                    "English",
                                    draftSummary.trim().ifBlank { draftBody.take(180) },
                                    false,
                                    draftSubtitle.trim().ifBlank { "Chapter 1" },
                                    draftBody,
                                    "",
                                    "",
                                    true
                                ) {
                                    hasTextOutputReady = null
                                }
                            },
                            enabled = draftTitle.trim().length >= 2 && draftBody.trim().length >= 20,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FinzoYellow, contentColor = FinzoCharcoal),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("studio_publish_book_button")
                        ) {
                            Icon(Icons.Filled.MenuBook, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Publish Textbook & Chapter Live", fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    StudioOutputGoal.CUSTOM -> {
                        Text(
                            text = "Where do you want to publish this AI creation?",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    onPublishStudyMaterial(
                                        draftTitle.trim().ifBlank { "$subject Notes" },
                                        "Revision Notes",
                                        subject,
                                        selectedCourseTrack.take(30).ifBlank { "Professional" },
                                        draftSubtitle.ifBlank { "AI Notes" },
                                        draftSummary.ifBlank { draftBody.take(180) },
                                        draftBody,
                                        "",
                                        0,
                                        false,
                                        true,
                                        "",
                                        pinToHome
                                    ) {
                                        hasTextOutputReady = null
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = FinzoYellow, contentColor = FinzoCharcoal),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Notes", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = {
                                    val savedTitle = draftTitle.trim().ifBlank { "$subject Article" }
                                    onPublishBlog(
                                        savedTitle,
                                        blogCategory,
                                        draftSummary.ifBlank { draftBody.take(180) },
                                        draftBody,
                                        defaultAuthor.ifBlank { "Gmsisuccess Faculty" },
                                        5
                                    ) {
                                        lastPublishedBlogTitle = savedTitle
                                        hasTextOutputReady = null
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Article, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Blog Post", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    onPublishAnnouncement(
                                        draftTitle.trim().ifBlank { "Important Update" },
                                        draftBody.take(1200),
                                        "GENERAL",
                                        "ALL"
                                    ) {
                                        hasTextOutputReady = null
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Student Alert", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    onPublishTextbook(
                                        draftTitle.trim().ifBlank { "$subject Chapter" },
                                        subject,
                                        selectedCourseTrack.take(30).ifBlank { "Professional" },
                                        bookCategory,
                                        "CBSE",
                                        "English",
                                        draftSummary.ifBlank { draftBody.take(180) },
                                        false,
                                        "Chapter 1",
                                        draftBody,
                                        "",
                                        "",
                                        true
                                    ) {
                                        hasTextOutputReady = null
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Textbook", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                isAnalyzing = true
                                studioError = null
                                progressGenerated = 0
                                progressTarget = requestedCount
                                scope.launch {
                                    val res = AdminAiContentService.generateOrExtractMcqs(
                                        source = null,
                                        fallbackRawText = "$draftTitle\n$draftBody",
                                        defaultTopic = subject,
                                        requestedCount = requestedCount,
                                        customInstructions = "Convert these study points into tricky exam MCQs",
                                        onProgress = { done, total ->
                                            progressGenerated = done
                                            progressTarget = total
                                        },
                                        onStatus = { msg -> aiStatusMessage = msg }
                                    )
                                    isAnalyzing = false
                                    aiStatusMessage = null
                                    res.onSuccess { list ->
                                        generatedQuestions = list
                                        testTitle = "$draftTitle Mock Test"
                                        hasTextOutputReady = null
                                        selectedGoal = StudioOutputGoal.MOCK_TEST
                                    }.onFailure { err ->
                                        studioError = err.localizedMessage ?: "Could not convert to MCQs."
                                    }
                                }
                            },
                            enabled = !isAnalyzing,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Convert This Output into $requestedCount MCQs", fontWeight = FontWeight.Bold)
                        }
                    }

                    StudioOutputGoal.MOCK_TEST -> Unit
                }
            }

            // Quick Facebook / WhatsApp share banner right after publishing an AI Blog
            lastPublishedBlogTitle?.let { publishedTitle ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = EmeraldSecondary.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, EmeraldSecondary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Blog Published Live!", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = EmeraldSecondary)
                            Text(publishedTitle, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = {
                                ContentShareHelper.shareBlogToFacebook(
                                    context = context,
                                    blogId = "",
                                    title = publishedTitle,
                                    category = blogCategory,
                                    summary = draftSummary,
                                    contentPreview = draftBody
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1877F2), contentColor = Color.White),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Facebook", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
