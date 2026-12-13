package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.cloudinary.CloudinaryMediaType
import com.example.data.cloudinary.CloudinaryService
import com.example.data.model.QuestionItem
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.EmeraldSecondary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FinzoCharcoal
import com.example.ui.theme.FinzoYellow
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.VividCoral
import com.example.util.AdminAiContentService
import com.example.util.ContentShareHelper
import com.example.util.LoadedAdminSource
import kotlinx.coroutines.launch

private enum class StudioOutputGoal(val label: String) {
    MOCK_TEST("Mock Test (MCQs)"),
    STUDY_NOTES("Study Notes / PDF"),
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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedGoal by remember { mutableStateOf(StudioOutputGoal.MOCK_TEST) }
    var loadedSource by remember { mutableStateOf<LoadedAdminSource?>(null) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var rawTextInput by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("CIA Part 1") }
    var customInstruction by remember { mutableStateOf("") }
    var requestedCount by remember { mutableIntStateOf(10) }
    var noteCategory by remember { mutableStateOf("Chapter Notes") }
    var blogCategory by remember { mutableStateOf("CIA") }
    var bookCategory by remember(categories) { mutableStateOf(categories.firstOrNull() ?: "CIA Part 1") }

    // Optional Cloudinary host for the original PDF so students can download/read it too
    var hostedPdfUrl by remember { mutableStateOf("") }
    var isUploadingPdfToCloud by remember { mutableStateOf(false) }
    var cloudUploadProgress by remember { mutableFloatStateOf(0f) }

    var isAnalyzing by remember { mutableStateOf(false) }
    var studioError by remember { mutableStateOf<String?>(null) }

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
    var allowPdfDownload by remember { mutableStateOf(true) }
    var pinToHome by remember { mutableStateOf(false) }
    var hasTextOutputReady by remember { mutableStateOf<StudioOutputGoal?>(null) }
    var lastPublishedBlogTitle by remember { mutableStateOf<String?>(null) }

    fun clearGeneratedPreview() {
        generatedQuestions = emptyList()
        hasTextOutputReady = null
        studioError = null
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            studioError = null
            selectedUri = uri
            hostedPdfUrl = ""
            scope.launch {
                val res = AdminAiContentService.loadSourceDocumentFromUri(context, uri)
                res.onSuccess { src ->
                    loadedSource = src
                    if (!src.isPdf && src.extractedText.isNotBlank()) {
                        rawTextInput = src.extractedText
                    }
                    val baseName = src.displayName.substringBeforeLast(".").replace("_", " ").take(90)
                    if (testTitle.isBlank()) testTitle = baseName
                    if (draftTitle.isBlank()) draftTitle = baseName
                }.onFailure { err ->
                    studioError = err.localizedMessage ?: "Unable to read selected file."
                }
            }
        }
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, FinzoYellow)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Header
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(FinzoYellow),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = FinzoCharcoal)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Finzo AI PDF & Document Studio",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Upload any PDF / Word file -> Gemini AI analyzes it to create MCQs, Notes, Blogs, Chapters or anything you ask & publishes live.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Step 1: Select PDF / Word / Text File
            Button(
                onClick = {
                    filePicker.launch(
                        arrayOf(
                            "application/pdf",
                            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                            "text/plain",
                            "*/*"
                        )
                    )
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("studio_pick_pdf_button")
            ) {
                Icon(Icons.Filled.UploadFile, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (loadedSource != null) "Change File (${loadedSource!!.displayName})" else "Upload PDF (.pdf), Word (.docx) or Text",
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            loadedSource?.let { src ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (src.isPdf) VividCoral.copy(alpha = 0.10f) else EmeraldSecondary.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, if (src.isPdf) VividCoral.copy(alpha = 0.45f) else EmeraldSecondary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (src.isPdf) Icons.Filled.PictureAsPdf else Icons.Filled.Description,
                                    contentDescription = null,
                                    tint = if (src.isPdf) VividCoral else EmeraldSecondary
                                )
                                Column {
                                    Text(src.displayName, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = if (src.isPdf) "${src.sizeLabel} • Direct Gemini PDF AI Ready" else "${src.sizeLabel} • Text Extracted",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    loadedSource = null
                                    selectedUri = null
                                    hostedPdfUrl = ""
                                }
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Remove file")
                            }
                        }

                        // Optional: Also attach original PDF file URL via Cloudinary
                        if (src.isPdf && selectedUri != null) {
                            if (hostedPdfUrl.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldSecondary, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "Original PDF hosted on Cloud (auto-attaches to Notes/Books)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldSecondary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        val uri = selectedUri ?: return@OutlinedButton
                                        isUploadingPdfToCloud = true
                                        cloudUploadProgress = 0.05f
                                        scope.launch {
                                            val uploadRes = CloudinaryService.uploadFromUri(
                                                context = context,
                                                uri = uri,
                                                cloudName = cloudName,
                                                uploadPreset = uploadPreset,
                                                mediaType = CloudinaryMediaType.PDF,
                                                onProgress = { p -> cloudUploadProgress = p }
                                            )
                                            isUploadingPdfToCloud = false
                                            uploadRes.onSuccess { uploaded ->
                                                hostedPdfUrl = uploaded.secureUrl
                                            }.onFailure { err ->
                                                studioError = err.localizedMessage ?: "Cloud PDF upload failed."
                                            }
                                        }
                                    },
                                    enabled = !isUploadingPdfToCloud,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isUploadingPdfToCloud) "Uploading PDF ${(cloudUploadProgress * 100).toInt()}%..."
                                        else "Also Host Original PDF on Cloud (Optional)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (isUploadingPdfToCloud) {
                                    LinearProgressIndicator(
                                        progress = { cloudUploadProgress },
                                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                                        strokeCap = StrokeCap.Round
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = rawTextInput,
                onValueChange = { rawTextInput = it },
                label = { Text(if (loadedSource?.isPdf == true) "Extra Notes / Context (Optional)" else "Or Paste Questions / Study Content Here") },
                placeholder = { Text("Paste MCQs, syllabus topic, or paragraph text if not uploading a PDF...") },
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("studio_raw_text_input")
            )

            // Step 2: What should AI create?
            Text("What should AI create from this?", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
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

            // Subject / Course Track
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val tracks = (listOf("CIA Part 1", "CIA Part 2", "Full Mock", "CMA", "CS", "Exam Tips") + subjects).distinct().take(12)
                items(tracks) { tr ->
                    FilterChip(selected = subject == tr, onClick = { subject = tr }, label = { Text(tr) })
                }
            }

            // Goal-specific quick options
            when (selectedGoal) {
                StudioOutputGoal.MOCK_TEST -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Questions:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        listOf(5, 10, 15, 20).forEach { count ->
                            FilterChip(
                                selected = requestedCount == count,
                                onClick = { requestedCount = count },
                                label = { Text("$count") }
                            )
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
                            StudioOutputGoal.MOCK_TEST -> "e.g. Include tricky Case Study MCQs & IIA standards explanation"
                            StudioOutputGoal.CUSTOM -> "e.g. Summarize Chapter 2 into Hindi + English bullet points with 5 viva Q&As"
                            else -> "e.g. Keep it crisp for revision in 5 minutes"
                        }
                    )
                },
                minLines = if (selectedGoal == StudioOutputGoal.CUSTOM) 2 else 1,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("studio_custom_prompt_input")
            )

            if (!studioError.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ErrorRed.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(studioError!!, style = MaterialTheme.typography.bodySmall, color = ErrorRed, modifier = Modifier.padding(10.dp))
                }
            }

            val hasAnyInput = (loadedSource != null) || rawTextInput.trim().length >= 5 ||
                (selectedGoal != StudioOutputGoal.MOCK_TEST && customInstruction.trim().length >= 4)

            Button(
                onClick = {
                    studioError = null
                    lastPublishedBlogTitle = null
                    isAnalyzing = true
                    scope.launch {
                        when (selectedGoal) {
                            StudioOutputGoal.MOCK_TEST -> {
                                val res = AdminAiContentService.generateOrExtractMcqs(
                                    source = loadedSource,
                                    fallbackRawText = rawTextInput,
                                    defaultTopic = subject,
                                    requestedCount = requestedCount,
                                    customInstructions = customInstruction
                                )
                                isAnalyzing = false
                                res.onSuccess { list ->
                                    generatedQuestions = list
                                    hasTextOutputReady = null
                                    if (testTitle.isBlank()) {
                                        testTitle = loadedSource?.displayName?.substringBeforeLast(".") ?: "$subject Mock Test"
                                    }
                                }.onFailure { err ->
                                    studioError = err.localizedMessage ?: "AI could not generate MCQs."
                                }
                            }
                            StudioOutputGoal.STUDY_NOTES, StudioOutputGoal.TEXTBOOK -> {
                                val catLabel = if (selectedGoal == StudioOutputGoal.TEXTBOOK) "Textbook Chapter" else noteCategory
                                val res = AdminAiContentService.generateStudyNotesFromSource(
                                    source = loadedSource,
                                    fallbackRawText = rawTextInput.ifBlank { customInstruction },
                                    subject = subject,
                                    noteCategory = catLabel,
                                    customInstructions = customInstruction
                                )
                                isAnalyzing = false
                                res.onSuccess { note ->
                                    generatedQuestions = emptyList()
                                    draftTitle = note.title
                                    draftSubtitle = note.chapterTitle
                                    draftSummary = note.description
                                    draftBody = note.contentBody
                                    hasTextOutputReady = selectedGoal
                                }.onFailure { err ->
                                    studioError = err.localizedMessage ?: "AI could not generate notes."
                                }
                            }
                            StudioOutputGoal.BLOG -> {
                                val res = AdminAiContentService.draftBlogFromSource(
                                    source = loadedSource,
                                    topicOrNotes = rawTextInput.ifBlank { customInstruction.ifBlank { subject } },
                                    category = blogCategory,
                                    customInstructions = customInstruction
                                )
                                isAnalyzing = false
                                res.onSuccess { blog ->
                                    generatedQuestions = emptyList()
                                    draftTitle = blog.title
                                    draftSummary = blog.summary
                                    draftBody = blog.content
                                    draftReadMins = blog.readMinutes.toString()
                                    hasTextOutputReady = StudioOutputGoal.BLOG
                                }.onFailure { err ->
                                    studioError = err.localizedMessage ?: "AI could not draft blog."
                                }
                            }
                            StudioOutputGoal.CUSTOM -> {
                                val res = AdminAiContentService.analyzeSourceWithCustomPrompt(
                                    source = loadedSource,
                                    fallbackRawText = rawTextInput,
                                    subject = subject,
                                    adminPrompt = customInstruction
                                )
                                isAnalyzing = false
                                res.onSuccess { custom ->
                                    generatedQuestions = emptyList()
                                    draftTitle = custom.title
                                    draftSubtitle = "AI Custom Creation"
                                    draftSummary = custom.summary
                                    draftBody = custom.content
                                    hasTextOutputReady = StudioOutputGoal.CUSTOM
                                }.onFailure { err ->
                                    studioError = err.localizedMessage ?: "AI custom generation failed."
                                }
                            }
                        }
                    }
                },
                enabled = !isAnalyzing && hasAnyInput,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = FinzoCharcoal, contentColor = FinzoYellow),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("studio_generate_ai_button")
            ) {
                if (isAnalyzing) {
                    CircularProgressIndicator(color = FinzoYellow, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Gemini AI is analyzing your document...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Analyze & Create with Gemini AI", fontWeight = FontWeight.ExtraBold)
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
                        text = "✓ ${generatedQuestions.size} Questions Ready",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = EmeraldSecondary
                    )
                    TextButton(onClick = { generatedQuestions = emptyList() }) { Text("Clear") }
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
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                generatedQuestions.forEachIndexed { idx, q ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Q${idx + 1} • ${q.type} • ${q.topic} (Tap option to set key)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AmberAccent
                                )
                                IconButton(
                                    onClick = { generatedQuestions = generatedQuestions.filterIndexed { i, _ -> i != idx } },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete question", tint = ErrorRed, modifier = Modifier.size(16.dp))
                                }
                            }
                            if (q.casePassage.isNotBlank()) {
                                Text(q.casePassage, style = MaterialTheme.typography.labelSmall, color = NavyPrimary, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            }
                            Text(q.prompt, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            q.options.forEachIndexed { optIdx, opt ->
                                val isAns = optIdx == q.correctIndex.toInt()
                                Text(
                                    text = "${('A' + optIdx)}) $opt" + if (isAns) "  ✓ Correct" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isAns) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isAns) EmeraldSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            generatedQuestions = generatedQuestions.mapIndexed { qIdx, item ->
                                                if (qIdx == idx) item.copy(correctIndex = optIdx.toLong()) else item
                                            }
                                        }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                )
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
                            "Professional",
                            testMode,
                            subject,
                            mins,
                            "AI-generated virtual mock exam from ${loadedSource?.displayName ?: "Gmsisuccess study material"}. Auto-submits on timer end with full Evaluation Report.",
                            generatedQuestions
                        ) {
                            generatedQuestions = emptyList()
                            loadedSource = null
                            selectedUri = null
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

                if (readyGoal == StudioOutputGoal.STUDY_NOTES || readyGoal == StudioOutputGoal.TEXTBOOK || readyGoal == StudioOutputGoal.CUSTOM) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (allowPdfDownload) "PDF Download: ON" else "PDF View-Only",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Switch(checked = allowPdfDownload, onCheckedChange = { allowPdfDownload = it })
                    }
                }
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
                                    "Professional",
                                    draftSubtitle.trim().ifBlank { "AI Summary" },
                                    draftSummary.trim().ifBlank { draftBody.take(180) },
                                    draftBody,
                                    hostedPdfUrl.trim(),
                                    0,
                                    false,
                                    allowPdfDownload,
                                    "",
                                    pinToHome
                                ) {
                                    hasTextOutputReady = null
                                    loadedSource = null
                                    selectedUri = null
                                    hostedPdfUrl = ""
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
                                    loadedSource = null
                                    selectedUri = null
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
                                    "Professional",
                                    bookCategory,
                                    "CBSE",
                                    "English",
                                    draftSummary.trim().ifBlank { draftBody.take(180) },
                                    false,
                                    draftSubtitle.trim().ifBlank { "Chapter 1" },
                                    draftBody,
                                    "",
                                    hostedPdfUrl.trim(),
                                    allowPdfDownload
                                ) {
                                    hasTextOutputReady = null
                                    loadedSource = null
                                    selectedUri = null
                                    hostedPdfUrl = ""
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
                                        "Professional",
                                        draftSubtitle.ifBlank { "AI Notes" },
                                        draftSummary.ifBlank { draftBody.take(180) },
                                        draftBody,
                                        hostedPdfUrl.trim(),
                                        0,
                                        false,
                                        allowPdfDownload,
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
                                Text("Notes / PDF", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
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
                                        "Professional",
                                        bookCategory,
                                        "CBSE",
                                        "English",
                                        draftSummary.ifBlank { draftBody.take(180) },
                                        false,
                                        "Chapter 1",
                                        draftBody,
                                        "",
                                        hostedPdfUrl.trim(),
                                        allowPdfDownload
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
                                // 1-tap Convert Custom AI output into Mock Test MCQs
                                isAnalyzing = true
                                studioError = null
                                scope.launch {
                                    val res = AdminAiContentService.generateOrExtractMcqs(
                                        source = null,
                                        fallbackRawText = "$draftTitle\n$draftBody",
                                        defaultTopic = subject,
                                        requestedCount = 10,
                                        customInstructions = "Convert these study points into tricky exam MCQs"
                                    )
                                    isAnalyzing = false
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
                            Text("Convert This Output into Mock Test MCQs", fontWeight = FontWeight.Bold)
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
