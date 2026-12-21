package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.data.cloudinary.CloudinaryService
import com.example.data.firebase.CoAdminSecurity
import com.example.data.model.CatalogHierarchy
import com.example.data.model.LiveClass
import com.example.data.model.SavedMaterial
import com.example.data.model.StudyMaterial
import com.example.ui.components.InAppExoVideoPlayer
import com.example.ui.components.InAppFullscreenVideoDialog
import com.example.ui.components.InAppPdfViewerDialog
import com.example.ui.components.InAppZoomMeetingDialog
import com.example.ui.components.SponsoredAdBannerCard
import com.example.ui.components.YouTubeEmbedPlayerDialog
import com.example.ui.components.YouTubeHelper
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSecondary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.NavyDark
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.VividCoral
import com.example.ui.theme.subjectColor
import com.example.ui.theme.subjectGradient
import com.example.util.ContentShareHelper
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyMaterialAndVideosScreen(
    liveClasses: List<LiveClass>,
    materials: List<StudyMaterial>,
    savedMaterials: List<SavedMaterial>,
    courseSubjects: Map<String, List<String>> = emptyMap(),
    activeCategories: List<String> = emptyList(),
    isPaidUser: Boolean = false,
    studentName: String = "Student",
    initialTab: Int = 0, // 0 = Live (Zoom), 1 = Video Lectures (Cloudinary), 2 = Notes & PDFs
    onBack: () -> Unit,
    onToggleSave: (material: StudyMaterial) -> Unit,
    onOpenPractice: () -> Unit,
    onOpenSubscriptions: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedCourse by remember { mutableStateOf("All") }
    var selectedSubject by remember { mutableStateOf("All") }
    var openedMaterial by remember { mutableStateOf<StudyMaterial?>(null) }
    var activePdfViewerMaterial by remember { mutableStateOf<StudyMaterial?>(null) }
    var activeZoomLiveClass by remember { mutableStateOf<LiveClass?>(null) }
    var fullscreenVideoMaterial by remember { mutableStateOf<StudyMaterial?>(null) }
    var activeYouTubeMaterial by remember { mutableStateOf<StudyMaterial?>(null) }

    val savedIds = remember(savedMaterials) { savedMaterials.map { it.materialId }.toSet() }
    val noteCategories = listOf(
        "All", "Formula Sheet", "Revision Notes", "Important Questions", "Previous Year Papers", "Chapter Notes"
    )

    val courseOptions = remember(courseSubjects, activeCategories) {
        listOf("All") + (courseSubjects.keys + activeCategories).map { it.trim() }.filter { it.length >= 2 }.distinct()
    }
    val nestedCourseSubjects = remember(courseSubjects, selectedCourse) {
        if (selectedCourse == "All") emptyList()
        else CatalogHierarchy.subjectsForCourse(courseSubjects, selectedCourse, emptyList())
    }

    fun matchesCourseAndSubject(itemClass: String, itemSubject: String, itemTitle: String): Boolean {
        val courseMatches = if (selectedCourse == "All") {
            true
        } else {
            itemClass.equals(selectedCourse, ignoreCase = true) ||
                itemTitle.contains(selectedCourse, ignoreCase = true) ||
                nestedCourseSubjects.any { it.equals(itemSubject, ignoreCase = true) }
        }
        val subjectMatches = selectedSubject == "All" || itemSubject.equals(selectedSubject, ignoreCase = true)
        return courseMatches && subjectMatches
    }

    val filteredLiveClasses = remember(liveClasses, selectedCourse, selectedSubject, nestedCourseSubjects) {
        liveClasses.filter { matchesCourseAndSubject(it.classLevel, it.subject, it.title) }
    }
    val videosList = remember(materials, selectedCourse, selectedSubject, nestedCourseSubjects) {
        materials.filter { it.category == "Video Lecture" }
            .filter { matchesCourseAndSubject(it.classLevel, it.subject, it.title) }
    }
    val notesList = remember(materials, selectedCategory, selectedCourse, selectedSubject, nestedCourseSubjects) {
        materials.filter { it.category != "Video Lecture" }
            .filter { selectedCategory == "All" || it.category == selectedCategory }
            .filter { matchesCourseAndSubject(it.classLevel, it.subject, it.title) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                title = {
                    Column {
                        Text(
                            text = strings.liveLecturesNotes,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Zoom Live • YouTube & Cloudinary HD Lectures • PDFs",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            TabRow(
                selectedTabIndex = activeTab,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text(strings.liveZoomTab, fontWeight = if (activeTab == 0) FontWeight.Bold else FontWeight.Medium) },
                    modifier = Modifier.testTag("tab_live_zoom")
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text(strings.lecturesTab, fontWeight = if (activeTab == 1) FontWeight.Bold else FontWeight.Medium) },
                    modifier = Modifier.testTag("tab_video_lectures")
                )
                Tab(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    text = { Text(strings.notesAndPyqs, fontWeight = if (activeTab == 2) FontWeight.Bold else FontWeight.Medium) },
                    modifier = Modifier.testTag("tab_notes_pyq")
                )
            }

            if (courseOptions.size > 1) {
                LazyRow(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(courseOptions) { course ->
                        FilterChip(
                            selected = selectedCourse == course,
                            onClick = {
                                selectedCourse = course
                                selectedSubject = "All"
                            },
                            label = { Text(course) }
                        )
                    }
                }
                if (nestedCourseSubjects.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(start = 24.dp, end = 16.dp, top = 2.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(listOf("All") + nestedCourseSubjects) { subj ->
                            FilterChip(
                                selected = selectedSubject == subj,
                                onClick = { selectedSubject = subj },
                                label = { Text(if (subj == "All") "All ($selectedCourse)" else subj) }
                            )
                        }
                    }
                }
            }

            if (activeTab == 2) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(noteCategories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }

            if (activeTab == 0) {
                // Live Classes (Zoom)
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (filteredLiveClasses.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(58.dp)
                                            .clip(CircleShape)
                                            .background(NavyPrimary.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.Videocam, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(30.dp))
                                    }
                                    Text("No Live Zoom Classes Yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "When your teachers or admin schedule a live Zoom class, it will appear here with a one-tap Join button.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(filteredLiveClasses, key = { it.id }) { live ->
                            val accent = subjectColor(live.subject)
                            val hasLiveThumb = CoAdminSecurity.isValidHttpsUrl(live.thumbnailUrl)
                            Card(
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(
                                    width = if (live.isLiveNow) 1.5.dp else 1.dp,
                                    color = if (live.isLiveNow) ErrorRed.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    if (hasLiveThumb) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(164.dp)
                                        ) {
                                            AsyncImage(
                                                model = live.thumbnailUrl,
                                                contentDescription = live.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        Brush.verticalGradient(
                                                            listOf(
                                                                Color.Black.copy(alpha = 0.30f),
                                                                Color.Transparent,
                                                                Color.Black.copy(alpha = 0.60f)
                                                            )
                                                        )
                                                    )
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(12.dp),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (live.isLiveNow) ErrorRed else AmberAccent
                                                ) {
                                                    Text(
                                                        text = if (live.isLiveNow) "● LIVE NOW" else "UPCOMING",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White,
                                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                                    )
                                                }
                                                Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.55f)) {
                                                    Text(
                                                        text = live.subject,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = Color.White,
                                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                            Surface(
                                                shape = CircleShape,
                                                color = Color.Black.copy(alpha = 0.65f),
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .padding(12.dp)
                                            ) {
                                                Text(
                                                    text = live.scheduleLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }

                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (!hasLiveThumb) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = if (live.isLiveNow) ErrorRed else AmberAccent.copy(alpha = 0.2f)
                                                    ) {
                                                        Text(
                                                            text = if (live.isLiveNow) "● LIVE NOW" else "UPCOMING",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (live.isLiveNow) Color.White else AmberAccent,
                                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                    Surface(shape = CircleShape, color = accent.copy(alpha = 0.14f)) {
                                                        Text(
                                                            text = live.subject,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = accent,
                                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = live.scheduleLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        Text(live.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "${live.classLevel} • Teacher: ${live.teacherName} • Runs In-App",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )

                                        if (live.meetingId.isNotBlank() || live.passcode.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column {
                                                        if (live.meetingId.isNotBlank()) {
                                                            Text("Meeting ID: ${live.meetingId}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                                        }
                                                        if (live.passcode.isNotBlank()) {
                                                            Text("Passcode: ${live.passcode}", style = MaterialTheme.typography.labelSmall)
                                                        }
                                                    }
                                                    IconButton(onClick = {
                                                        clipboard.setText(AnnotatedString("ID: ${live.meetingId} Passcode: ${live.passcode}"))
                                                    }) {
                                                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy Zoom credentials", modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Button(
                                                onClick = {
                                                    if (CoAdminSecurity.isValidHttpsUrl(live.zoomLink)) {
                                                        activeZoomLiveClass = live
                                                    }
                                                },
                                                shape = RoundedCornerShape(14.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (live.isLiveNow) ErrorRed else NavyPrimary
                                                ),
                                                modifier = Modifier.weight(1f).height(48.dp).testTag("join_in_app_zoom_${live.id}")
                                            ) {
                                                Icon(Icons.Filled.Videocam, contentDescription = null)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(if (live.isLiveNow) "Join Live In-App" else "Open Classroom In-App", fontWeight = FontWeight.Bold)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    ContentShareHelper.shareLiveClass(
                                                        context = context,
                                                        liveId = live.id,
                                                        title = live.title,
                                                        subject = live.subject,
                                                        scheduleLabel = live.scheduleLabel
                                                    )
                                                },
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.height(48.dp)
                                            ) {
                                                Icon(Icons.Filled.Share, contentDescription = "Share Live Class Link", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (activeTab == 1) {
                // Cinema-Grade Cloudinary Video Lectures Feed
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(videosList, key = { it.id }) { item ->
                        val isSaved = item.id in savedIds
                        val accent = subjectColor(item.subject)
                        val gradient = subjectGradient(item.subject)
                        val isYouTube = YouTubeHelper.isYouTubeUrl(item.videoUrl)
                        val hasCloudVideo = CoAdminSecurity.isValidHttpsUrl(item.videoUrl) && !isYouTube
                        val thumbUrl = remember(item.thumbnailUrl, item.videoUrl) {
                            item.thumbnailUrl.takeIf { CoAdminSecurity.isValidHttpsUrl(it) }
                                ?: YouTubeHelper.thumbnailUrl(item.videoUrl)
                                ?: CloudinaryService.deriveVideoThumbnailUrl(item.videoUrl)
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (isYouTube) {
                                        activeYouTubeMaterial = item
                                    } else {
                                        openedMaterial = item
                                    }
                                },
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                // 16:9 Cinema Poster Thumbnail Header
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(170.dp)
                                        .background(Brush.linearGradient(gradient)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (thumbUrl != null) {
                                        AsyncImage(
                                            model = thumbUrl,
                                            contentDescription = item.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(Color.Black.copy(alpha = 0.20f), Color.Black.copy(alpha = 0.55f))
                                                    )
                                                )
                                        )
                                    }

                                    // Center Frosted Glass Play Button
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.25f),
                                        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.8f)),
                                        modifier = Modifier.size(58.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.PlayArrow,
                                                contentDescription = "Play Lecture",
                                                tint = Color.White,
                                                modifier = Modifier.size(34.dp)
                                            )
                                        }
                                    }

                                    // Top-left Badge
                                    Surface(
                                        shape = CircleShape,
                                        color = when {
                                            isYouTube -> Color(0xFFDC2626)
                                            hasCloudVideo -> ElectricCyan
                                            else -> Color.Black.copy(alpha = 0.45f)
                                        },
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (hasCloudVideo) Icons.Filled.CloudDone else Icons.Filled.PlayCircle,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = when {
                                                    isYouTube -> "YouTube HD"
                                                    hasCloudVideo -> "Cloudinary HD"
                                                    else -> "Concept Lesson"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }
                                    }

                                    // Bottom-right Duration Pill
                                    if (item.videoDurationMinutes > 0) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color.Black.copy(alpha = 0.72f),
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(12.dp)
                                        ) {
                                            Text(
                                                text = "${item.videoDurationMinutes} min",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(shape = CircleShape, color = accent.copy(alpha = 0.14f)) {
                                                Text(
                                                    text = item.subject,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = accent,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                            Text(
                                                text = "${item.classLevel} • ${item.chapterTitle}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onToggleSave(item) }) {
                                        Icon(
                                            imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                            contentDescription = "Bookmark",
                                            tint = if (isSaved) AmberAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Study Notes, Formula Sheets & Cloudinary PDFs
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(notesList, key = { it.id }) { item ->
                        val isSaved = item.id in savedIds
                        val accent = subjectColor(item.subject)
                        val isPdf = CloudinaryService.isPdfUrl(item.videoUrl)
                        val noteThumb = remember(item.thumbnailUrl, item.videoUrl) {
                            item.thumbnailUrl.takeIf { CoAdminSecurity.isValidHttpsUrl(it) }
                                ?: CloudinaryService.derivePdfPreviewThumbnail(item.videoUrl)
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { openedMaterial = item },
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(
                                1.dp,
                                if (isPdf) VividCoral.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                if (noteThumb != null) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(142.dp)
                                    ) {
                                        AsyncImage(
                                            model = noteThumb,
                                            contentDescription = item.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(Color.Black.copy(alpha = 0.18f), Color.Black.copy(alpha = 0.55f))
                                                    )
                                                )
                                        )
                                        Row(
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = if (isPdf) VividCoral else accent
                                            ) {
                                                Text(
                                                    text = if (isPdf) "PDF • Cloudinary" else item.category,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                            if (isPdf) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (item.allowDownload) EmeraldSecondary else AmberAccent
                                                ) {
                                                    Text(
                                                        text = if (item.allowDownload) "Download ON" else "View Only",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color.White,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    if (noteThumb == null) {
                                        Box(
                                            modifier = Modifier
                                                .size(54.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(
                                                    Brush.linearGradient(
                                                        if (isPdf) listOf(VividCoral, ErrorRed)
                                                        else listOf(accent, accent.copy(alpha = 0.72f))
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (isPdf) Icons.Filled.PictureAsPdf else Icons.Filled.Description,
                                                contentDescription = item.category,
                                                tint = Color.White,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (noteThumb == null) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (isPdf) VividCoral.copy(alpha = 0.14f) else accent.copy(alpha = 0.14f)
                                                ) {
                                                    Text(
                                                        text = if (isPdf) "PDF • Cloudinary" else item.category,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isPdf) VividCoral else accent,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                                if (isPdf) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = if (item.allowDownload) EmeraldSecondary.copy(alpha = 0.14f) else AmberAccent.copy(alpha = 0.16f)
                                                    ) {
                                                        Text(
                                                            text = if (item.allowDownload) "Download ON" else "View Only",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (item.allowDownload) EmeraldSecondary else AmberAccent,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${item.subject} • ${item.classLevel} • ${item.chapterTitle}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        IconButton(onClick = { onToggleSave(item) }) {
                                            Icon(
                                                imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                                contentDescription = "Bookmark",
                                                tint = if (isSaved) AmberAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                ContentShareHelper.shareMaterialOrPdf(
                                                    context = context,
                                                    materialId = item.id,
                                                    title = item.title,
                                                    category = item.category,
                                                    subject = item.subject,
                                                    isVideo = false
                                                )
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Share,
                                                contentDescription = "Share App Link",
                                                tint = NavyPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (!isPaidUser) {
                        item {
                            SponsoredAdBannerCard(
                                isPaidUser = false,
                                onUpgradeClick = onOpenSubscriptions
                            )
                        }
                    }
                }
            }
        }
    }

    // Study Material / Cloudinary Video Player / Cloudinary PDF Sheet
    openedMaterial?.let { item ->
        ModalBottomSheet(onDismissRequest = { openedMaterial = null }) {
            val isVideo = item.category == "Video Lecture"
            val hasCloudVideo = isVideo && CoAdminSecurity.isValidHttpsUrl(item.videoUrl)
            val hasCloudPdf = !isVideo && CloudinaryService.isPdfUrl(item.videoUrl)
            val pdfPreviewThumb = remember(item.thumbnailUrl, item.videoUrl) {
                item.thumbnailUrl.takeIf { CoAdminSecurity.isValidHttpsUrl(it) }
                    ?: CloudinaryService.derivePdfPreviewThumbnail(item.videoUrl)
            }

            var isPlaying by remember(item.id) { mutableStateOf(false) }
            var playbackSpeed by remember(item.id) { mutableFloatStateOf(1.0f) }
            var playbackProgress by remember(item.id) { mutableFloatStateOf(0.12f) }

            LaunchedEffect(isPlaying, playbackSpeed, hasCloudVideo) {
                while (!hasCloudVideo && isPlaying && playbackProgress < 1f) {
                    delay((1000L / playbackSpeed).toLong())
                    playbackProgress = (playbackProgress + 0.02f).coerceAtMost(1f)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(item.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = "${item.subject} • ${item.classLevel} • ${item.chapterTitle}",
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldSecondary,
                    fontWeight = FontWeight.SemiBold
                )

                if (hasCloudVideo) {
                    // Jetpack Media3 ExoPlayer with H.264/AAC transcoding + auto raw fallback + speed controls
                    InAppExoVideoPlayer(
                        title = item.title,
                        videoUrl = item.videoUrl,
                        showFullscreenButton = true,
                        onOpenFullscreen = {
                            fullscreenVideoMaterial = item
                        }
                    )

                    Button(
                        onClick = { fullscreenVideoMaterial = item },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("open_inapp_fullscreen_video_btn")
                    ) {
                        Icon(Icons.Filled.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Watch Fullscreen In-App (HD)", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                } else if (hasCloudPdf) {
                    // Cloudinary PDF Document Delivery Card
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.2.dp, VividCoral.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(listOf(VividCoral.copy(alpha = 0.10f), RoyalPurple.copy(alpha = 0.06f)))
                                )
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Brush.linearGradient(listOf(VividCoral, ErrorRed))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.PictureAsPdf, contentDescription = "PDF", tint = Color.White, modifier = Modifier.size(26.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Course PDF Document",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (item.allowDownload) {
                                            "Hosted on Cloudinary CDN • In-app reading & Download enabled"
                                        } else {
                                            "Protected View-Only PDF • Download turned OFF by Admin"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (pdfPreviewThumb != null) {
                                AsyncImage(
                                    model = pdfPreviewThumb,
                                    contentDescription = "PDF Page 1 Preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(160.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                            }

                            if (!item.allowDownload) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = AmberAccent.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Filled.Lock, contentDescription = null, tint = AmberAccent, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = "Download Disabled — Read securely inside Textbook PDF Reader.",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        activePdfViewerMaterial = item
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("read_pdf_in_app_button")
                                ) {
                                    Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Read In-App", fontWeight = FontWeight.Bold)
                                }
                                if (item.allowDownload) {
                                    Button(
                                        onClick = {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(item.videoUrl))
                                            context.startActivity(intent)
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = VividCoral),
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("download_pdf_button")
                                    ) {
                                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Download", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                } else if (isVideo) {
                    // Fallback Concept Walkthrough Player for Starter Lessons without Cloudinary URL
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(175.dp)
                                .background(Brush.linearGradient(listOf(NavyDark, NavyPrimary, RoyalPurple))),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = EmeraldSecondary,
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clickable { isPlaying = !isPlaying }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                            contentDescription = if (isPlaying) "Pause" else "Play",
                                            tint = Color.White,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = if (isPlaying) "Playing Concept Walkthrough (${playbackSpeed}x)" else "Tap to Start Lesson (${item.videoDurationMinutes} min)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    LinearProgressIndicator(
                        progress = { playbackProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
                            listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                                FilterChip(
                                    selected = playbackSpeed == spd,
                                    onClick = { playbackSpeed = spd },
                                    label = { Text("${spd}x") }
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = item.contentBody,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onToggleSave(item) },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (item.id in savedIds) "Saved" else "Save",
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            ContentShareHelper.shareMaterialOrPdf(
                                context = context,
                                materialId = item.id,
                                title = item.title,
                                category = item.category,
                                subject = item.subject,
                                isVideo = isVideo
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).testTag("share_material_link_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Share",
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = {
                            openedMaterial = null
                            onOpenPractice()
                        },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Quiz, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Quiz",
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    // Fullscreen In-App Media3 ExoPlayer Dialog
    fullscreenVideoMaterial?.let { vid ->
        InAppFullscreenVideoDialog(
            title = vid.title,
            subtitle = "${vid.subject} • ${vid.classLevel}",
            videoUrl = vid.videoUrl,
            onDismiss = { fullscreenVideoMaterial = null }
        )
    }

    // Native In-App Protected PDF Viewer Dialog
    activePdfViewerMaterial?.let { pdfItem ->
        InAppPdfViewerDialog(
            title = pdfItem.title,
            pdfUrl = pdfItem.videoUrl,
            allowDownload = pdfItem.allowDownload,
            onShareLink = {
                ContentShareHelper.shareMaterialOrPdf(
                    context = context,
                    materialId = pdfItem.id,
                    title = pdfItem.title,
                    category = pdfItem.category,
                    subject = pdfItem.subject,
                    isVideo = false
                )
            },
            onDismiss = { activePdfViewerMaterial = null }
        )
    }

    // Full-Screen In-App Zoom Live Classroom Dialog (runs right inside the app)
    activeZoomLiveClass?.let { liveClass ->
        InAppZoomMeetingDialog(
            liveClass = liveClass,
            studentName = studentName,
            onDismiss = { activeZoomLiveClass = null }
        )
    }

    // In-App YouTube Embedded Lecture Player
    activeYouTubeMaterial?.let { yt ->
        YouTubeEmbedPlayerDialog(
            title = yt.title,
            subtitle = "${yt.subject} • ${yt.classLevel}",
            youtubeUrl = yt.videoUrl,
            onShare = {
                ContentShareHelper.shareMaterialOrPdf(
                    context = context,
                    materialId = yt.id,
                    title = yt.title,
                    category = yt.category,
                    subject = yt.subject,
                    isVideo = true
                )
            },
            onDismiss = { activeYouTubeMaterial = null }
        )
    }
}
