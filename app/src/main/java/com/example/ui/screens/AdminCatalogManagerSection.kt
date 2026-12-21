package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.firebase.CoAdminSecurity
import com.example.data.model.Assessment
import com.example.data.model.CurriculumCatalog
import com.example.data.model.LiveClass
import com.example.data.model.StudyMaterial
import com.example.data.model.Textbook
import com.example.data.cloudinary.CloudinaryMediaType
import com.example.data.cloudinary.CloudinaryService
import com.example.data.remote.ImgBbService
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSecondary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.VividCoral
import kotlinx.coroutines.launch

/**
 * Reusable ImgBB Thumbnail Image Uploader used across all Admin forms and Edit dialogs.
 * Reads IMGBB_API_KEY securely from BuildConfig (configured via AI Studio Secrets / GitHub Secrets).
 */
@Composable
fun ImgBbThumbnailPickerCard(
    label: String,
    thumbnailUrl: String,
    onThumbnailUrlChange: (String) -> Unit,
    testTagPrefix: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val imgBbReady = remember { ImgBbService.isConfigured() }
    var isUploading by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isUploading = true
                progress = 0.1f
                errorText = null
                statusText = "Uploading thumbnail to ImgBB..."
                val result = ImgBbService.uploadImageUri(
                    context = context,
                    uri = uri,
                    onProgress = { p -> progress = p }
                )
                isUploading = false
                result.onSuccess { uploaded ->
                    onThumbnailUrlChange(uploaded.displayUrl)
                    val kb = (uploaded.sizeBytes / 1024L).coerceAtLeast(1L)
                    statusText = "ImgBB thumbnail uploaded (${kb} KB)!"
                }.onFailure { err ->
                    statusText = null
                    errorText = err.localizedMessage ?: "ImgBB upload failed. Check IMGBB_API_KEY secret."
                }
            }
        }
    }

    val hasValidPreview = CoAdminSecurity.isValidHttpsUrl(thumbnailUrl)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = RoyalPurple.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, RoyalPurple.copy(alpha = 0.30f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddPhotoAlternate,
                        contentDescription = null,
                        tint = RoyalPurple,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = if (imgBbReady) EmeraldSecondary.copy(alpha = 0.16f) else AmberAccent.copy(alpha = 0.18f)
                ) {
                    Text(
                        text = if (imgBbReady) "ImgBB Ready" else "ImgBB Secret",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (imgBbReady) EmeraldSecondary else AmberAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            if (hasValidPreview) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(14.dp))
                ) {
                    AsyncImage(
                        model = thumbnailUrl.trim(),
                        contentDescription = "$label preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        shape = CircleShape,
                        color = EmeraldSecondary,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "16:9 Cover Ready",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                    ) {
                        IconButton(
                            onClick = {
                                onThumbnailUrlChange("")
                                statusText = null
                                errorText = null
                            },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Remove thumbnail",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    imagePickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                enabled = !isUploading,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 46.dp)
                    .testTag("${testTagPrefix}_pick_thumbnail_button")
            ) {
                if (isUploading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Uploading ${(progress * 100).toInt()}%...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (hasValidPreview) "Change Thumbnail (ImgBB)" else "Upload Thumbnail (ImgBB)",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isUploading) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = RoyalPurple,
                    strokeCap = StrokeCap.Round
                )
            }

            if (statusText != null) {
                Text(statusText!!, style = MaterialTheme.typography.labelSmall, color = EmeraldSecondary, fontWeight = FontWeight.SemiBold)
            }
            if (errorText != null) {
                Text(errorText!!, style = MaterialTheme.typography.labelSmall, color = ErrorRed)
            }

            OutlinedTextField(
                value = thumbnailUrl,
                onValueChange = {
                    onThumbnailUrlChange(it)
                    errorText = null
                },
                label = { Text("Or paste Image URL (https://i.ibb.co/...)") },
                leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null, tint = RoyalPurple) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_thumbnail_url_input")
            )
        }
    }
}

/**
 * Confirmation prompt asked right when Admin clicks Publish for a Zoom Live Class or Video Lecture:
 * "Show on Home Page?" -> pins to the 16:9 auto-rotating 3-second Home Page carousel.
 */
@Composable
fun ShowOnHomeConfirmDialog(
    contentTypeLabel: String,
    itemTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (showOnHome: Boolean) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.Home,
                contentDescription = null,
                tint = NavyPrimary,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = "Show on Home Page?",
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Text(
                text = "Kya aap \"$itemTitle\" ($contentTypeLabel) ko Home Page ke 16:9 Featured Section me show karna chahte hain?\n\nAgar aap 1 se zyada items Home par show karenge, toh wo har 3 second me automatically rotate honge. Aap baad me Admin Panel se edit karke hata bhi sakte hain.",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(true) },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSecondary),
                modifier = Modifier.testTag("confirm_show_on_home_yes")
            ) {
                Text("Yes, Show on Home", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = { onConfirm(false) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("confirm_show_on_home_no")
            ) {
                Text("No, Only in App", fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

/**
 * Parses single or multi-line / comma-separated subjects pasted by Admin.
 */
private fun parseBulkSubjectsInput(raw: String): List<String> {
    return raw.split('\n', ',', ';')
        .map { line ->
            line.trim()
                .removePrefix("•")
                .removePrefix("-")
                .removePrefix("*")
                .replace(Regex("^\\d+[.)]\\s*"), "")
                .trim()
                .trimEnd('\'')
                .trim()
                .take(60)
        }
        .filter { it.length >= 2 }
        .distinct()
}

/**
 * Full Catalog & Prototype Manager Section inside Admin Panel:
 * Allows Admin to Edit, Delete, Replace, and Add New:
 *  - Courses and Subjects nested directly under each Course (Course -> Subjects hierarchy)
 *  - Textbooks (both prototype & cloud)
 *  - Notes / PDFs (both prototype & cloud)
 *  - Quizzes / Test Series (both prototype & cloud)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminCatalogManagerSection(
    activeSubjects: List<String>,
    activeCategories: List<String>,
    courseSubjects: Map<String, List<String>> = emptyMap(),
    unassignedSubjects: List<String> = emptyList(),
    textbooks: List<Textbook>,
    studyMaterials: List<StudyMaterial>,
    assessments: List<Assessment>,
    onSaveCourseCatalog: (courseSubjects: Map<String, List<String>>, extraSubjects: List<String>) -> Unit = { _, _ -> },
    onSaveSubjects: (List<String>) -> Unit,
    onSaveCategories: (List<String>) -> Unit,
    onEditTextbook: (Textbook) -> Unit,
    onDeleteTextbook: (String) -> Unit,
    onEditStudyMaterial: (StudyMaterial) -> Unit,
    onDeleteStudyMaterial: (String) -> Unit,
    onEditAssessment: (Assessment) -> Unit,
    onDeleteAssessment: (String) -> Unit
) {
    // Normalize map with all activeCategories so every Course is always visible
    val effectiveCourseMap = remember(courseSubjects, activeCategories) {
        val map = linkedMapOf<String, List<String>>()
        (activeCategories + courseSubjects.keys).map { it.trim() }.filter { it.length >= 2 }.distinct().forEach { c ->
            val existing = courseSubjects.entries.firstOrNull { it.key.equals(c, ignoreCase = true) }?.value.orEmpty()
            map[c] = existing
        }
        map
    }

    var newCourseInput by remember { mutableStateOf("") }
    var expandedCourse by remember(effectiveCourseMap.keys.toList()) {
        mutableStateOf(effectiveCourseMap.keys.firstOrNull().orEmpty())
    }
    var subjectDraftByCourse by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var targetCourseForMove by remember(effectiveCourseMap.keys.toList()) {
        mutableStateOf(effectiveCourseMap.keys.firstOrNull().orEmpty())
    }

    var editingCourseOldName by remember { mutableStateOf<String?>(null) }
    var editingCourseDraft by remember { mutableStateOf("") }

    var editingSubjectTarget by remember { mutableStateOf<Pair<String, Int>?>(null) } // course -> index
    var editingSubjectDraft by remember { mutableStateOf("") }

    fun saveUpdatedMap(updatedMap: Map<String, List<String>>, extra: List<String> = unassignedSubjects) {
        if (courseSubjects.isNotEmpty() || effectiveCourseMap.isNotEmpty()) {
            onSaveCourseCatalog(updatedMap, extra)
        } else {
            onSaveCategories(updatedMap.keys.toList())
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // 1. Unified Course -> Subjects Hierarchy Manager
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.2.dp, NavyPrimary.copy(alpha = 0.28f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.School, contentDescription = null, tint = NavyPrimary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Manage Courses & Subjects Under Course",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Create a Course (e.g. US CMA part 1), then add or paste Subjects directly under that Course.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Add New Course Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newCourseInput,
                        onValueChange = { newCourseInput = it },
                        label = { Text("New Course Name (e.g. US CMA part 1)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("admin_add_course_input")
                    )
                    Button(
                        onClick = {
                            val cleanCourse = newCourseInput.trim().take(50)
                            if (cleanCourse.length >= 2) {
                                val nextMap = linkedMapOf<String, List<String>>()
                                // Put newly created course at top or keep order if exists
                                if (effectiveCourseMap.keys.none { it.equals(cleanCourse, ignoreCase = true) }) {
                                    nextMap[cleanCourse] = emptyList()
                                }
                                effectiveCourseMap.forEach { (k, v) -> nextMap[k] = v }
                                saveUpdatedMap(nextMap)
                                expandedCourse = cleanCourse
                                targetCourseForMove = cleanCourse
                                newCourseInput = ""
                            }
                        },
                        enabled = newCourseInput.trim().length >= 2,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                        modifier = Modifier.heightIn(min = 52.dp).testTag("admin_add_course_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Add Course")
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Course", fontWeight = FontWeight.Bold)
                    }
                }

                // Render each Course with its Subjects directly underneath
                effectiveCourseMap.entries.forEach { (courseName, courseSubs) ->
                    val isExpanded = expandedCourse.equals(courseName, ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isExpanded) NavyPrimary.copy(alpha = 0.05f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.40f),
                        border = BorderStroke(
                            width = if (isExpanded) 1.3.dp else 1.dp,
                            color = if (isExpanded) NavyPrimary.copy(alpha = 0.40f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.20f)
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("admin_course_card_$courseName")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Course Header
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        expandedCourse = if (isExpanded) "" else courseName
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = EmeraldSecondary.copy(alpha = 0.14f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Category,
                                        contentDescription = null,
                                        tint = EmeraldSecondary,
                                        modifier = Modifier.padding(7.dp).size(18.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = courseName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${courseSubs.size} Subject${if (courseSubs.size == 1) "" else "s"} under this course",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (courseSubs.isEmpty()) AmberAccent else EmeraldSecondary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        editingCourseOldName = courseName
                                        editingCourseDraft = courseName
                                    }
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Rename $courseName", tint = NavyPrimary, modifier = Modifier.size(18.dp))
                                }
                                if (effectiveCourseMap.size > 1) {
                                    IconButton(
                                        onClick = {
                                            val updatedMap = effectiveCourseMap.filterKeys { !it.equals(courseName, ignoreCase = true) }
                                            saveUpdatedMap(updatedMap)
                                            if (expandedCourse.equals(courseName, ignoreCase = true)) {
                                                expandedCourse = updatedMap.keys.firstOrNull().orEmpty()
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete $courseName", tint = ErrorRed, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Icon(
                                    imageVector = if (isExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                                    contentDescription = if (isExpanded) "Collapse $courseName" else "Expand $courseName",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // Subjects nested directly underneath this Course
                            if (isExpanded) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.dp)
                                            .heightIn(min = 48.dp)
                                            .background(EmeraldSecondary.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (courseSubs.isEmpty()) {
                                            Text(
                                                text = "No subjects added under \"$courseName\" yet. Add one or paste multiple subjects below.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        } else {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                courseSubs.forEachIndexed { idx, subj ->
                                                    Surface(
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = MaterialTheme.colorScheme.surface,
                                                        border = BorderStroke(1.dp, EmeraldSecondary.copy(alpha = 0.35f))
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            modifier = Modifier.padding(start = 10.dp, end = 2.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Filled.MenuBook,
                                                                contentDescription = null,
                                                                tint = EmeraldSecondary,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text(
                                                                text = subj,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontWeight = FontWeight.SemiBold,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.widthIn(max = 180.dp)
                                                            )
                                                            IconButton(
                                                                onClick = {
                                                                    editingSubjectTarget = courseName to idx
                                                                    editingSubjectDraft = subj
                                                                }
                                                            ) {
                                                                Icon(
                                                                    Icons.Filled.Edit,
                                                                    contentDescription = "Edit $subj",
                                                                    tint = NavyPrimary,
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                            }
                                                            IconButton(
                                                                onClick = {
                                                                    val updatedSubs = courseSubs.filterIndexed { i, _ -> i != idx }
                                                                    val nextMap = effectiveCourseMap.toMutableMap()
                                                                    nextMap[courseName] = updatedSubs
                                                                    saveUpdatedMap(nextMap)
                                                                }
                                                            ) {
                                                                Icon(
                                                                    Icons.Filled.Delete,
                                                                    contentDescription = "Remove $subj from $courseName",
                                                                    tint = ErrorRed,
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        // Add or bulk-paste subjects under THIS course
                                        val draftText = subjectDraftByCourse[courseName].orEmpty()
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            OutlinedTextField(
                                                value = draftText,
                                                onValueChange = { updated ->
                                                    subjectDraftByCourse = subjectDraftByCourse + (courseName to updated)
                                                },
                                                label = { Text("Add / Paste Subject(s) under $courseName") },
                                                placeholder = { Text("Type one or paste list (Financial Reporting, Cost accounting...)") },
                                                minLines = 1,
                                                maxLines = 4,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("admin_add_subject_under_$courseName")
                                            )
                                            val parsedCount = remember(draftText) { parseBulkSubjectsInput(draftText).size }
                                            Button(
                                                onClick = {
                                                    val newItems = parseBulkSubjectsInput(draftText)
                                                    if (newItems.isNotEmpty()) {
                                                        val mergedSubs = (courseSubs + newItems).distinct()
                                                        val nextMap = effectiveCourseMap.toMutableMap()
                                                        nextMap[courseName] = mergedSubs
                                                        val remainingUnassigned = unassignedSubjects.filterNot { u ->
                                                            newItems.any { it.equals(u, ignoreCase = true) }
                                                        }
                                                        saveUpdatedMap(nextMap, remainingUnassigned)
                                                        subjectDraftByCourse = subjectDraftByCourse - courseName
                                                    }
                                                },
                                                enabled = parsedCount > 0,
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSecondary),
                                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = if (parsedCount > 1) "Add $parsedCount Subjects under $courseName"
                                                    else "Add Subject under $courseName",
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            } else if (courseSubs.isNotEmpty()) {
                                // Compact preview of subjects right under the collapsed course title
                                Text(
                                    text = courseSubs.joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(start = 42.dp)
                                )
                            }
                        }
                    }
                }

                // Unassigned / Previously Created Flat Subjects Helper
                if (unassignedSubjects.isNotEmpty() && effectiveCourseMap.isNotEmpty()) {
                    val moveTarget = targetCourseForMove.takeIf { it in effectiveCourseMap.keys }
                        ?: effectiveCourseMap.keys.first()
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = AmberAccent.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Existing / Unlinked Subjects (${unassignedSubjects.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Select a Course, then tap any subject chip below (or tap Move All) to place them directly under that Course:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(effectiveCourseMap.keys.toList()) { c ->
                                    FilterChip(
                                        selected = moveTarget == c,
                                        onClick = { targetCourseForMove = c },
                                        label = { Text(c) }
                                    )
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                unassignedSubjects.forEach { subj ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, NavyPrimary.copy(alpha = 0.30f))
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clickable {
                                                        val nextMap = effectiveCourseMap.toMutableMap()
                                                        nextMap[moveTarget] = (nextMap[moveTarget].orEmpty() + subj).distinct()
                                                        val remaining = unassignedSubjects.filterNot { it.equals(subj, ignoreCase = true) }
                                                        saveUpdatedMap(nextMap, remaining)
                                                        expandedCourse = moveTarget
                                                    }
                                                    .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
                                            ) {
                                                Icon(Icons.Filled.Add, contentDescription = null, tint = EmeraldSecondary, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(subj, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                            }
                                            IconButton(
                                                onClick = {
                                                    val remaining = unassignedSubjects.filterNot { it.equals(subj, ignoreCase = true) }
                                                    if (courseSubjects.isNotEmpty()) {
                                                        saveUpdatedMap(effectiveCourseMap, remaining)
                                                    } else {
                                                        onSaveSubjects(remaining.ifEmpty { activeSubjects.filterNot { it == subj } })
                                                    }
                                                }
                                            ) {
                                                Icon(Icons.Filled.Close, contentDescription = "Remove $subj", tint = ErrorRed, modifier = Modifier.size(14.dp))
                                            }
                                        }
                                    }
                                }
                            }
                            Button(
                                onClick = {
                                    val nextMap = effectiveCourseMap.toMutableMap()
                                    nextMap[moveTarget] = (nextMap[moveTarget].orEmpty() + unassignedSubjects).distinct()
                                    saveUpdatedMap(nextMap, emptyList())
                                    expandedCourse = moveTarget
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Text("Move All ${unassignedSubjects.size} Subjects under $moveTarget", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // 2. Edit / Delete All Books (Prototype + Cloud)
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.LibraryBooks, contentDescription = null, tint = RoyalPurple)
                    Text("All Textbooks (${textbooks.size}) — Edit / Delete", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                textbooks.forEach { book ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 52.dp, height = 42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(NavyPrimary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (CoAdminSecurity.isValidHttpsUrl(book.coverImageUrl)) {
                                    AsyncImage(
                                        model = book.coverImageUrl,
                                        contentDescription = book.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(Icons.Filled.MenuBook, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(20.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(book.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${book.category} • ${book.subject} • ${book.classLevel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onEditTextbook(book) }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit book", tint = NavyPrimary, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteTextbook(book.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete book", tint = ErrorRed, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // 3. Edit / Delete All Notes & PDFs (Prototype + Cloud)
        val notesAndPdfs = studyMaterials.filter { it.category != "Video Lecture" }
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = VividCoral)
                    Text("All Notes & PDFs (${notesAndPdfs.size}) — Edit / Delete", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                notesAndPdfs.forEach { mat ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mat.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${mat.category} • ${mat.subject} • ${mat.classLevel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onEditStudyMaterial(mat) }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit note", tint = NavyPrimary, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteStudyMaterial(mat.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete note", tint = ErrorRed, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // 4. Edit / Delete All Quizzes & Test Series (Prototype + Cloud)
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Quiz, contentDescription = null, tint = AmberAccent)
                    Text("All Quizzes & Tests (${assessments.size}) — Edit / Delete", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                assessments.forEach { quiz ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(quiz.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${quiz.mode} • ${quiz.category} • ${quiz.subject} • ${quiz.durationMinutes}m",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onEditAssessment(quiz) }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit quiz", tint = NavyPrimary, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteAssessment(quiz.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete quiz", tint = ErrorRed, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    // Rename Subject Dialog
    editingSubjectTarget?.let { (courseName, idx) ->
        AlertDialog(
            onDismissRequest = { editingSubjectTarget = null },
            title = { Text("Edit Subject under $courseName", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = editingSubjectDraft,
                    onValueChange = { editingSubjectDraft = it },
                    label = { Text("Subject Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = editingSubjectDraft.trim().take(60)
                        if (clean.length >= 2) {
                            val currentSubs = effectiveCourseMap[courseName].orEmpty()
                            val updatedSubs = currentSubs.mapIndexed { i, old -> if (i == idx) clean else old }.distinct()
                            val nextMap = effectiveCourseMap.toMutableMap()
                            nextMap[courseName] = updatedSubs
                            saveUpdatedMap(nextMap)
                            editingSubjectTarget = null
                        }
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingSubjectTarget = null }) { Text("Cancel") }
            }
        )
    }

    // Rename Course Dialog
    editingCourseOldName?.let { oldCourse ->
        AlertDialog(
            onDismissRequest = { editingCourseOldName = null },
            title = { Text("Rename Course", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = editingCourseDraft,
                    onValueChange = { editingCourseDraft = it },
                    label = { Text("Course Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = editingCourseDraft.trim().take(50)
                        if (clean.length >= 2) {
                            val nextMap = linkedMapOf<String, List<String>>()
                            effectiveCourseMap.forEach { (k, v) ->
                                if (k.equals(oldCourse, ignoreCase = true)) {
                                    nextMap[clean] = (nextMap[clean].orEmpty() + v).distinct()
                                } else {
                                    nextMap[k] = v
                                }
                            }
                            saveUpdatedMap(nextMap)
                            if (expandedCourse.equals(oldCourse, ignoreCase = true)) expandedCourse = clean
                            if (targetCourseForMove.equals(oldCourse, ignoreCase = true)) targetCourseForMove = clean
                            editingCourseOldName = null
                        }
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingCourseOldName = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun EditLiveClassDialog(
    live: LiveClass,
    subjects: List<String>,
    onDismiss: () -> Unit,
    onSave: (
        title: String, subject: String, classLevel: String, teacherName: String,
        scheduleLabel: String, zoomLink: String, meetingId: String, passcode: String,
        isLiveNow: Boolean, thumbnailUrl: String, showOnHome: Boolean
    ) -> Unit
) {
    var title by remember(live.id) { mutableStateOf(live.title) }
    var subject by remember(live.id) { mutableStateOf(live.subject) }
    var classLevel by remember(live.id) { mutableStateOf(live.classLevel) }
    var teacherName by remember(live.id) { mutableStateOf(live.teacherName) }
    var scheduleLabel by remember(live.id) { mutableStateOf(live.scheduleLabel) }
    var zoomLink by remember(live.id) { mutableStateOf(live.zoomLink) }
    var meetingId by remember(live.id) { mutableStateOf(live.meetingId) }
    var passcode by remember(live.id) { mutableStateOf(live.passcode) }
    var isLiveNow by remember(live.id) { mutableStateOf(live.isLiveNow) }
    var thumbnailUrl by remember(live.id) { mutableStateOf(live.thumbnailUrl) }
    var showOnHome by remember(live.id) { mutableStateOf(live.showOnHome) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Zoom Live Class", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(subjects) { s -> FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(s) }) }
                }
                OutlinedTextField(value = classLevel, onValueChange = { classLevel = it }, label = { Text("Class / Batch") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = teacherName, onValueChange = { teacherName = it }, label = { Text("Teacher") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = scheduleLabel, onValueChange = { scheduleLabel = it }, label = { Text("Schedule") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = zoomLink, onValueChange = { zoomLink = it }, label = { Text("Zoom Link (https://...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = meetingId, onValueChange = { meetingId = it }, label = { Text("Meeting ID") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = passcode, onValueChange = { passcode = it }, label = { Text("Passcode") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                ImgBbThumbnailPickerCard(
                    label = "Live Thumbnail (ImgBB)",
                    thumbnailUrl = thumbnailUrl,
                    onThumbnailUrlChange = { thumbnailUrl = it },
                    testTagPrefix = "edit_live"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Show on Home 16:9 Carousel", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Switch(checked = showOnHome, onCheckedChange = { showOnHome = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Mark LIVE NOW", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Switch(checked = isLiveNow, onCheckedChange = { isLiveNow = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(title, subject, classLevel, teacherName, scheduleLabel, zoomLink, meetingId, passcode, isLiveNow, thumbnailUrl, showOnHome)
                },
                enabled = title.trim().length >= 2 && CoAdminSecurity.isValidHttpsUrl(zoomLink)
            ) { Text("Save Changes") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun EditStudyMaterialDialog(
    material: StudyMaterial,
    subjects: List<String>,
    onDismiss: () -> Unit,
    onSave: (
        title: String, category: String, subject: String, classLevel: String,
        chapterTitle: String, description: String, contentBody: String, videoUrl: String,
        durationMinutes: Int, allowDownload: Boolean, thumbnailUrl: String, showOnHome: Boolean
    ) -> Unit
) {
    var title by remember(material.id) { mutableStateOf(material.title) }
    var subject by remember(material.id) { mutableStateOf(material.subject) }
    var classLevel by remember(material.id) { mutableStateOf(material.classLevel) }
    var chapterTitle by remember(material.id) { mutableStateOf(material.chapterTitle) }
    var description by remember(material.id) { mutableStateOf(material.description) }
    var contentBody by remember(material.id) { mutableStateOf(material.contentBody) }
    var videoUrl by remember(material.id) { mutableStateOf(material.videoUrl) }
    var duration by remember(material.id) { mutableStateOf(material.videoDurationMinutes.toString()) }
    var allowDownload by remember(material.id) { mutableStateOf(material.allowDownload) }
    var thumbnailUrl by remember(material.id) { mutableStateOf(material.thumbnailUrl) }
    var showOnHome by remember(material.id) { mutableStateOf(material.showOnHome) }

    val isVideo = material.category == "Video Lecture"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isVideo) "Edit Video Lecture" else "Edit Note / PDF", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(subjects) { s -> FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(s) }) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = classLevel, onValueChange = { classLevel = it }, label = { Text("Class") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = chapterTitle, onValueChange = { chapterTitle = it }, label = { Text("Chapter") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = videoUrl, onValueChange = { videoUrl = it }, label = { Text(if (isVideo) "Video URL (https://...)" else "PDF URL (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (isVideo) {
                    OutlinedTextField(value = duration, onValueChange = { duration = it.filter(Char::isDigit) }, label = { Text("Duration (mins)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Summary") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = contentBody, onValueChange = { contentBody = it }, label = { Text("Content Body") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                ImgBbThumbnailPickerCard(
                    label = "Thumbnail (ImgBB)",
                    thumbnailUrl = thumbnailUrl,
                    onThumbnailUrlChange = { thumbnailUrl = it },
                    testTagPrefix = "edit_mat"
                )
                if (isVideo) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Show on Home 16:9 Carousel", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Switch(checked = showOnHome, onCheckedChange = { showOnHome = it })
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Allow PDF Download", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Switch(checked = allowDownload, onCheckedChange = { allowDownload = it })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        title, material.category, subject, classLevel, chapterTitle,
                        description, contentBody, videoUrl, duration.toIntOrNull() ?: 0,
                        allowDownload, thumbnailUrl, showOnHome
                    )
                },
                enabled = title.trim().length >= 2
            ) { Text("Save Changes") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun EditTextbookDialog(
    book: Textbook,
    cloudName: String,
    uploadPreset: String,
    subjects: List<String>,
    categories: List<String>,
    courseSubjects: Map<String, List<String>> = emptyMap(),
    onDismiss: () -> Unit,
    onSave: (
        title: String, subject: String, classLevel: String, category: String,
        board: String, medium: String, description: String, premiumOnly: Boolean,
        coverImageUrl: String, bookPdfUrl: String, allowDownload: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember(book.id) { mutableStateOf(book.title) }
    var subject by remember(book.id) { mutableStateOf(book.subject) }
    var classLevel by remember(book.id) { mutableStateOf(book.classLevel) }
    var category by remember(book.id) { mutableStateOf(book.category) }
    var board by remember(book.id) { mutableStateOf(book.board) }
    var medium by remember(book.id) { mutableStateOf(book.medium) }
    var description by remember(book.id) { mutableStateOf(book.description) }
    var premiumOnly by remember(book.id) { mutableStateOf(book.premiumOnly) }
    var coverImageUrl by remember(book.id) { mutableStateOf(book.coverImageUrl) }
    var bookPdfUrl by remember(book.id) { mutableStateOf(book.bookPdfUrl) }
    var allowDownload by remember(book.id) { mutableStateOf(book.allowDownload) }

    val availableSubjects = remember(courseSubjects, category, subjects) {
        val mapped = courseSubjects.entries
            .firstOrNull { it.key.trim().equals(category.trim(), ignoreCase = true) }
            ?.value
            .orEmpty()
        if (mapped.isNotEmpty()) mapped else subjects
    }

    var isUploadingPdf by remember { mutableStateOf(false) }
    var pdfProgress by remember { mutableFloatStateOf(0f) }
    var pdfStatus by remember { mutableStateOf<String?>(null) }
    var pdfError by remember { mutableStateOf<String?>(null) }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isUploadingPdf = true
                pdfProgress = 0.05f
                pdfError = null
                pdfStatus = "Uploading PDF to Cloudinary..."
                val result = CloudinaryService.uploadFromUri(
                    context = context,
                    uri = uri,
                    cloudName = cloudName,
                    uploadPreset = uploadPreset,
                    mediaType = CloudinaryMediaType.PDF,
                    onProgress = { p -> pdfProgress = p }
                )
                isUploadingPdf = false
                result.onSuccess { uploaded ->
                    bookPdfUrl = uploaded.secureUrl
                    val sizeKb = (uploaded.bytes / 1024L).coerceAtLeast(1L)
                    pdfStatus = "PDF uploaded (${sizeKb} KB)"
                }.onFailure { err ->
                    pdfStatus = null
                    pdfError = err.localizedMessage ?: "PDF upload failed."
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Textbook", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Book Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Course / Category", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories) { c ->
                        FilterChip(
                            selected = category == c,
                            onClick = {
                                category = c
                                val mapped = courseSubjects.entries
                                    .firstOrNull { it.key.trim().equals(c.trim(), ignoreCase = true) }
                                    ?.value
                                    .orEmpty()
                                if (mapped.isNotEmpty() && mapped.none { it.equals(subject, ignoreCase = true) }) {
                                    subject = mapped.first()
                                }
                            },
                            label = { Text(c) }
                        )
                    }
                }
                Text("Subject (under $category)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(availableSubjects) { s -> FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(s) }) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = classLevel, onValueChange = { classLevel = it }, label = { Text("Class") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = board, onValueChange = { board = it }, label = { Text("Board / Exam") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                ImgBbThumbnailPickerCard(
                    label = "Book Cover Thumbnail (ImgBB)",
                    thumbnailUrl = coverImageUrl,
                    onThumbnailUrlChange = { coverImageUrl = it },
                    testTagPrefix = "edit_book"
                )
                OutlinedButton(
                    onClick = { pdfLauncher.launch(arrayOf("application/pdf")) },
                    enabled = !isUploadingPdf,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isUploadingPdf) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Uploading ${(pdfProgress * 100).toInt()}%...")
                    } else {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = VividCoral, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Upload Full Book PDF (Cloudinary)")
                    }
                }
                if (pdfStatus != null) {
                    Text(pdfStatus!!, style = MaterialTheme.typography.labelSmall, color = EmeraldSecondary)
                }
                if (pdfError != null) {
                    Text(pdfError!!, style = MaterialTheme.typography.labelSmall, color = ErrorRed)
                }
                OutlinedTextField(
                    value = bookPdfUrl,
                    onValueChange = { bookPdfUrl = it },
                    label = { Text("Full Book PDF / External Link (https://...)") },
                    leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Allow Book PDF Download", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Switch(checked = allowDownload, onCheckedChange = { allowDownload = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Premium Book Only", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Switch(checked = premiumOnly, onCheckedChange = { premiumOnly = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        title, subject, classLevel, category, board, medium, description,
                        premiumOnly, coverImageUrl.trim(), bookPdfUrl.trim(), allowDownload
                    )
                },
                enabled = !isUploadingPdf && title.trim().length >= 2 && subject.trim().length >= 2 && category.trim().length >= 2
            ) { Text("Save Book") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun EditAssessmentDialog(
    assessment: Assessment,
    subjects: List<String>,
    onDismiss: () -> Unit,
    onSave: (title: String, subject: String, classLevel: String, durationMinutes: Int, instructions: String) -> Unit
) {
    var title by remember(assessment.id) { mutableStateOf(assessment.title) }
    var subject by remember(assessment.id) { mutableStateOf(assessment.subject) }
    var classLevel by remember(assessment.id) { mutableStateOf(assessment.classLevel) }
    var duration by remember(assessment.id) { mutableStateOf(assessment.durationMinutes.toString()) }
    var instructions by remember(assessment.id) { mutableStateOf(assessment.instructions) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Quiz / Test Series", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Quiz Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(subjects) { s -> FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(s) }) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = classLevel, onValueChange = { classLevel = it }, label = { Text("Class") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = duration, onValueChange = { duration = it.filter(Char::isDigit) }, label = { Text("Minutes") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text("Instructions") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(title, subject, classLevel, duration.toIntOrNull()?.coerceIn(1, 180) ?: 15, instructions)
                },
                enabled = title.trim().length >= 2
            ) { Text("Save Quiz") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
