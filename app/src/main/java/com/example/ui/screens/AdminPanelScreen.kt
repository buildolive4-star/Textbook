package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.cloudinary.CloudinaryMediaType
import com.example.data.cloudinary.CloudinaryService
import com.example.data.firebase.CoAdminSecurity
import com.example.data.model.AdminStudentAlert
import com.example.data.model.Assessment
import com.example.data.model.BlogArticle
import com.example.data.model.CatalogHierarchy
import com.example.data.model.CoAdminAccount
import com.example.data.model.CoAdminSession
import com.example.data.model.CurriculumCatalog
import com.example.data.model.LiveClass
import com.example.data.model.QuestionItem
import com.example.data.model.StudyMaterial
import com.example.data.model.Textbook
import com.example.data.model.UserProfile
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSecondary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FinzoCharcoal
import com.example.ui.theme.FinzoEspresso
import com.example.ui.theme.FinzoYellow
import com.example.ui.theme.FinzoYellowBright
import com.example.ui.theme.NavyDark
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.ThemePreferences
import com.example.ui.theme.VividCoral
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    isMainAdmin: Boolean,
    mainAdminEmail: String = "buildolive4@gmail.com",
    isAccessBlocked: Boolean,
    coAdminSession: CoAdminSession?,
    coAdmins: List<CoAdminAccount>,
    liveClasses: List<LiveClass>,
    videoLectures: List<StudyMaterial>,
    allStudyMaterials: List<StudyMaterial>,
    textbooks: List<Textbook>,
    assessments: List<Assessment>,
    students: List<UserProfile> = emptyList(),
    adminAlerts: List<AdminStudentAlert> = emptyList(),
    blogs: List<BlogArticle> = emptyList(),
    activeSubjects: List<String>,
    activeCategories: List<String>,
    courseSubjects: Map<String, List<String>> = emptyMap(),
    unassignedSubjects: List<String> = emptyList(),
    onBackToUserPanel: () -> Unit,
    onLockCoAdminSession: () -> Unit,
    onCreateCoAdmin: (name: String, password: String, onDone: () -> Unit) -> Unit,
    onDeleteCoAdmin: (coAdminId: String) -> Unit,
    onPublishLiveClass: (
        title: String, subject: String, classLevel: String, teacherName: String,
        scheduleLabel: String, zoomLink: String, meetingId: String, passcode: String,
        isLiveNow: Boolean, thumbnailUrl: String, showOnHome: Boolean, onDone: () -> Unit
    ) -> Unit,
    onUpdateLiveClass: (
        liveId: String, title: String, subject: String, classLevel: String, teacherName: String,
        scheduleLabel: String, zoomLink: String, meetingId: String, passcode: String,
        isLiveNow: Boolean, thumbnailUrl: String, showOnHome: Boolean, onDone: () -> Unit
    ) -> Unit,
    onToggleLiveClassStatus: (liveId: String, isLiveNow: Boolean) -> Unit,
    onToggleLiveClassShowOnHome: (liveId: String, showOnHome: Boolean) -> Unit,
    onDeleteLiveClass: (liveId: String) -> Unit,
    onPublishStudyMaterial: (
        title: String, category: String, subject: String, classLevel: String,
        chapterTitle: String, description: String, contentBody: String,
        videoUrl: String, videoDurationMinutes: Int, premiumOnly: Boolean,
        allowDownload: Boolean, thumbnailUrl: String, showOnHome: Boolean, onDone: () -> Unit
    ) -> Unit,
    onUpdateStudyMaterial: (
        existing: StudyMaterial, title: String, category: String, subject: String, classLevel: String,
        chapterTitle: String, description: String, contentBody: String, videoUrl: String,
        videoDurationMinutes: Int, allowDownload: Boolean, thumbnailUrl: String, showOnHome: Boolean, onDone: () -> Unit
    ) -> Unit,
    onToggleStudyMaterialShowOnHome: (item: StudyMaterial, showOnHome: Boolean) -> Unit,
    onDeleteStudyMaterial: (materialId: String) -> Unit,
    onPublishTextbook: (
        title: String, subject: String, classLevel: String, category: String,
        board: String, medium: String, description: String, premiumOnly: Boolean,
        chapterTitle: String, chapterBody: String, coverImageUrl: String,
        bookPdfUrl: String, allowDownload: Boolean, onDone: () -> Unit
    ) -> Unit,
    onUpdateTextbook: (
        existing: Textbook, title: String, subject: String, classLevel: String, category: String,
        board: String, medium: String, description: String, premiumOnly: Boolean,
        coverImageUrl: String, bookPdfUrl: String, allowDownload: Boolean, onDone: () -> Unit
    ) -> Unit,
    onDeleteTextbook: (bookId: String) -> Unit,
    onPublishAssessment: (
        title: String, subject: String, classLevel: String, mode: String,
        durationMinutes: Int, prompt: String, options: List<String>,
        correctIndex: Int, explanation: String, onDone: () -> Unit
    ) -> Unit,
    onUpdateAssessment: (
        existing: Assessment, title: String, subject: String, classLevel: String,
        durationMinutes: Int, instructions: String, onDone: () -> Unit
    ) -> Unit,
    onDeleteAssessment: (assessmentId: String) -> Unit,
    onPublishAnnouncement: (
        title: String, body: String, category: String, audience: String, onDone: () -> Unit
    ) -> Unit,
    onPublishFullAssessment: (
        title: String, subject: String, classLevel: String, mode: String, category: String,
        durationMinutes: Int, instructions: String, questions: List<QuestionItem>, onDone: () -> Unit
    ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onPublishBlog: (
        title: String, category: String, summary: String, content: String,
        author: String, readMinutes: Int, onDone: () -> Unit
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onUpdateBlog: (
        blogId: String, title: String, category: String, summary: String, content: String,
        author: String, readMinutes: Int, onDone: () -> Unit
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onDeleteBlog: (blogId: String) -> Unit = {},
    onMarkAlertRead: (alertId: String) -> Unit = {},
    onMarkAllAlertsRead: () -> Unit = {},
    onSaveCourseCatalog: (courseSubjects: Map<String, List<String>>, extraSubjects: List<String>) -> Unit = { _, _ -> },
    onSaveSubjects: (List<String>) -> Unit,
    onSaveCategories: (List<String>) -> Unit,
    onSyncCatalogToCloud: () -> Unit
) {
    // Immediate live block screen if Main Admin deleted this account while they are inside Admin Panel
    if (!isMainAdmin && (isAccessBlocked || coAdminSession == null)) {
        BackHandler { onBackToUserPanel() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(listOf(NavyDark, Color(0xFF2B0A1A), NavyDark))
                )
                .padding(24.dp)
                .testTag("admin_access_blocked_screen"),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, ErrorRed.copy(alpha = 0.55f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(ErrorRed.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Block,
                            contentDescription = "Blocked",
                            tint = ErrorRed,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                    Text(
                        text = "Admin Access Blocked",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = ErrorRed
                    )
                    Text(
                        text = "Your admin account has been removed or blocked. You no longer have permission to use the Admin Panel.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onBackToUserPanel,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("blocked_return_home_button")
                    ) {
                        Text("Return to User Panel", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        return
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val savedCloudName by ThemePreferences.observeCloudinaryCloudName(context)
        .collectAsStateWithLifecycle(initialValue = ThemePreferences.DEFAULT_CLOUDINARY_CLOUD_NAME)
    val savedUploadPreset by ThemePreferences.observeCloudinaryUploadPreset(context)
        .collectAsStateWithLifecycle(initialValue = ThemePreferences.DEFAULT_CLOUDINARY_UPLOAD_PRESET)

    val unreadAlertsCount = remember(adminAlerts) { adminAlerts.count { !it.readByAdmin } }

    val tabs = remember(isMainAdmin, unreadAlertsCount) {
        buildList {
            if (isMainAdmin) {
                add(if (unreadAlertsCount > 0) "Students ($unreadAlertsCount new)" else "Students & Alerts")
            }
            add("AI MCQ Studio")
            add("Blogs & Facebook")
            add("Cloudinary Media")
            add("Live (Zoom)")
            add("Textbooks")
            add("Courses & Subjects")
            if (isMainAdmin) add("Co-Admins")
        }
    }
    var selectedTab by remember { mutableIntStateOf(0) }
    val safeTab = selectedTab.coerceIn(0, tabs.lastIndex)
    val selectedTabName = tabs[safeTab]

    var editingLive by remember { mutableStateOf<LiveClass?>(null) }
    var editingMaterial by remember { mutableStateOf<StudyMaterial?>(null) }
    var editingBook by remember { mutableStateOf<Textbook?>(null) }
    var editingAssessment by remember { mutableStateOf<Assessment?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = NavyDark,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                title = {
                    Column {
                        Text(
                            text = "Finzo Admin Panel",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isMainAdmin) "Main Admin • $mainAdminEmail"
                            else "Admin • ${coAdminSession?.coAdminName ?: "Active"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = FinzoYellow
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackToUserPanel,
                        modifier = Modifier.testTag("admin_back_user_panel")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to User Panel")
                    }
                },
                actions = {
                    if (!isMainAdmin && coAdminSession != null) {
                        IconButton(
                            onClick = onLockCoAdminSession,
                            modifier = Modifier.testTag("lock_coadmin_button")
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = "Lock Admin Panel")
                        }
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
            // Executive Admin Overview Strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(FinzoCharcoal, FinzoEspresso, FinzoCharcoal)))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isMainAdmin) {
                        AdminStatChip("Students", "${students.size}", FinzoYellow, Modifier.weight(1f))
                        AdminStatChip("New Alerts", "$unreadAlertsCount", Color(0xFFFF7A7A), Modifier.weight(1f))
                    } else {
                        AdminStatChip("Lectures", "${videoLectures.size}", FinzoYellow, Modifier.weight(1f))
                        AdminStatChip("Live", "${liveClasses.size}", Color(0xFFFF7A7A), Modifier.weight(1f))
                    }
                    AdminStatChip("Blogs", "${blogs.size}", Color(0xFF4ADE80), Modifier.weight(1f))
                    AdminStatChip("Tests", "${assessments.size}", FinzoYellowBright, Modifier.weight(1f))
                }
            }

            ScrollableTabRow(
                selectedTabIndex = safeTab,
                edgePadding = 12.dp,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = safeTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label, fontWeight = if (safeTab == idx) FontWeight.Bold else FontWeight.Medium) },
                        modifier = Modifier.testTag("admin_tab_$idx")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when {
                    selectedTabName.startsWith("Students") -> {
                        item {
                            AdminStudentsAndAlertsSection(
                                students = students,
                                alerts = adminAlerts,
                                onMarkAlertRead = onMarkAlertRead,
                                onMarkAllAlertsRead = onMarkAllAlertsRead
                            )
                        }
                    }

                    selectedTabName == "AI MCQ Studio" -> {
                        item {
                            AdminAiPdfStudioCard(
                                cloudName = savedCloudName,
                                uploadPreset = savedUploadPreset,
                                subjects = activeSubjects,
                                categories = activeCategories,
                                courseSubjects = courseSubjects,
                                defaultAuthor = if (isMainAdmin) "Gmsisuccess Faculty" else coAdminSession?.coAdminName ?: "Faculty",
                                onPublishFullAssessment = onPublishFullAssessment,
                                onPublishStudyMaterial = onPublishStudyMaterial,
                                onPublishBlog = onPublishBlog,
                                onPublishTextbook = onPublishTextbook,
                                onPublishAnnouncement = onPublishAnnouncement
                            )
                        }
                        item {
                            AdminNotesQuizAlertSection(
                                cloudName = savedCloudName,
                                uploadPreset = savedUploadPreset,
                                subjects = activeSubjects,
                                categories = activeCategories,
                                courseSubjects = courseSubjects,
                                onPublishMaterial = onPublishStudyMaterial,
                                onPublishAssessment = onPublishAssessment,
                                onPublishAnnouncement = onPublishAnnouncement
                            )
                        }
                    }

                    selectedTabName == "Blogs & Facebook" -> {
                        item {
                            AdminBlogsManagerSection(
                                blogs = blogs,
                                defaultAuthor = if (isMainAdmin) "Gmsisuccess Faculty" else coAdminSession?.coAdminName ?: "Faculty",
                                onPublishBlog = onPublishBlog,
                                onUpdateBlog = onUpdateBlog,
                                onDeleteBlog = onDeleteBlog
                            )
                        }
                    }

                    selectedTabName == "Cloudinary Media" -> {
                        item {
                            CloudinaryConfigCard(
                                currentCloudName = savedCloudName,
                                currentPreset = savedUploadPreset,
                                onSaveConfig = { cloud, preset ->
                                    scope.launch {
                                        ThemePreferences.saveCloudinaryConfig(context, cloud, preset)
                                    }
                                }
                            )
                        }
                        item {
                            CloudinaryLectureForm(
                                cloudName = savedCloudName,
                                uploadPreset = savedUploadPreset,
                                subjects = activeSubjects,
                                categories = activeCategories,
                                courseSubjects = courseSubjects,
                                onPublish = onPublishStudyMaterial
                            )
                        }
                        val cloudVideos = videoLectures.filter { it.videoUrl.isNotBlank() }
                        if (cloudVideos.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Published Video Lectures (${cloudVideos.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            items(cloudVideos, key = { it.id }) { video ->
                                val thumb = remember(video.thumbnailUrl, video.videoUrl) {
                                    if (CoAdminSecurity.isValidHttpsUrl(video.thumbnailUrl)) video.thumbnailUrl
                                    else CloudinaryService.deriveVideoThumbnailUrl(video.videoUrl)
                                }
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(
                                        1.dp,
                                        if (video.showOnHome) EmeraldSecondary.copy(alpha = 0.55f)
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(width = 76.dp, height = 52.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(EmeraldSecondary.copy(alpha = 0.14f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (thumb != null) {
                                                    AsyncImage(
                                                        model = thumb,
                                                        contentDescription = video.title,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                } else {
                                                    Icon(Icons.Filled.PlayCircle, contentDescription = null, tint = EmeraldSecondary)
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = video.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    if (video.showOnHome) {
                                                        Surface(shape = CircleShape, color = EmeraldSecondary.copy(alpha = 0.16f)) {
                                                            Text(
                                                                text = "HOME",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.ExtraBold,
                                                                color = EmeraldSecondary,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Text(
                                                    text = "${video.subject} • ${video.classLevel} • ${video.videoDurationMinutes}m",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OutlinedButton(
                                                onClick = { onToggleStudyMaterialShowOnHome(video, !video.showOnHome) },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Home,
                                                    contentDescription = null,
                                                    tint = if (video.showOnHome) EmeraldSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = if (video.showOnHome) "Remove Home" else "Show on Home",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            IconButton(onClick = { editingMaterial = video }) {
                                                Icon(Icons.Filled.Edit, contentDescription = "Edit lecture", tint = NavyPrimary)
                                            }
                                            IconButton(onClick = { onDeleteStudyMaterial(video.id) }) {
                                                Icon(Icons.Filled.Delete, contentDescription = "Delete lecture", tint = ErrorRed)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    selectedTabName == "Live (Zoom)" -> {
                        item {
                            ZoomLiveClassForm(
                                subjects = activeSubjects,
                                categories = activeCategories,
                                courseSubjects = courseSubjects,
                                defaultTeacher = if (isMainAdmin) "Gmsisuccess Admin" else coAdminSession?.coAdminName ?: "Faculty",
                                onPublish = onPublishLiveClass
                            )
                        }
                        if (liveClasses.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Published Zoom Live Classes (${liveClasses.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            items(liveClasses, key = { it.id }) { live ->
                                AdminLiveClassRow(
                                    live = live,
                                    onToggleLive = { onToggleLiveClassStatus(live.id, !live.isLiveNow) },
                                    onToggleShowOnHome = { onToggleLiveClassShowOnHome(live.id, !live.showOnHome) },
                                    onEdit = { editingLive = live },
                                    onDelete = { onDeleteLiveClass(live.id) }
                                )
                            }
                        }
                    }

                    selectedTabName == "Textbooks" -> {
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Sync Starter Books", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("Push built-in textbooks & chapters to Firestore", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Button(
                                        onClick = onSyncCatalogToCloud,
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSecondary),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Sync")
                                    }
                                }
                            }
                        }
                        item {
                            AdminPublishBookForm(
                                cloudName = savedCloudName,
                                uploadPreset = savedUploadPreset,
                                subjects = activeSubjects,
                                categories = activeCategories,
                                courseSubjects = courseSubjects,
                                onPublish = onPublishTextbook
                            )
                        }
                    }

                    selectedTabName == "Courses & Subjects" -> {
                        item {
                            AdminCatalogManagerSection(
                                activeSubjects = activeSubjects,
                                activeCategories = activeCategories,
                                courseSubjects = courseSubjects,
                                unassignedSubjects = unassignedSubjects,
                                textbooks = textbooks,
                                studyMaterials = allStudyMaterials,
                                assessments = assessments,
                                onSaveCourseCatalog = onSaveCourseCatalog,
                                onSaveSubjects = onSaveSubjects,
                                onSaveCategories = onSaveCategories,
                                onEditTextbook = { editingBook = it },
                                onDeleteTextbook = onDeleteTextbook,
                                onEditStudyMaterial = { editingMaterial = it },
                                onDeleteStudyMaterial = onDeleteStudyMaterial,
                                onEditAssessment = { editingAssessment = it },
                                onDeleteAssessment = onDeleteAssessment
                            )
                        }
                    }

                    selectedTabName == "Co-Admins" -> {
                        if (isMainAdmin) {
                            item {
                                CreateCoAdminCard(onCreateCoAdmin = onCreateCoAdmin)
                            }
                            item {
                                Text(
                                    text = "Active Co-Admins (${coAdmins.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (coAdmins.isEmpty()) {
                                item {
                                    Card(
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                    ) {
                                        Text(
                                            text = "No Co-Admins added yet. Enter a Co-Admin Name and Password above to create one. They can tap the Home Textbook icon 5 times and log in with their Name & Password.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(16.dp)
                                        )
                                    }
                                }
                            } else {
                                items(coAdmins, key = { it.id }) { coAdmin ->
                                    Card(
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(CircleShape)
                                                    .background(NavyPrimary.copy(alpha = 0.14f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Filled.SupervisorAccount, contentDescription = null, tint = NavyPrimary)
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(coAdmin.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                Text(
                                                    text = "Active Co-Admin • Password salted & hashed",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = EmeraldSecondary
                                                )
                                            }
                                            IconButton(
                                                onClick = { onDeleteCoAdmin(coAdmin.id) },
                                                modifier = Modifier.testTag("delete_coadmin_${coAdmin.id}")
                                            ) {
                                                Icon(Icons.Filled.Delete, contentDescription = "Revoke Co-Admin", tint = ErrorRed)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Edit Dialogs for Live Classes, Video Lectures / Notes, Textbooks, and Quizzes
    editingLive?.let { live ->
        EditLiveClassDialog(
            live = live,
            subjects = activeSubjects,
            onDismiss = { editingLive = null },
            onSave = { title, subj, cls, teacher, sch, zoom, mid, pc, liveNow, thumb, showHome ->
                onUpdateLiveClass(live.id, title, subj, cls, teacher, sch, zoom, mid, pc, liveNow, thumb, showHome) {
                    editingLive = null
                }
            }
        )
    }

    editingMaterial?.let { mat ->
        EditStudyMaterialDialog(
            material = mat,
            subjects = activeSubjects,
            onDismiss = { editingMaterial = null },
            onSave = { title, cat, subj, cls, ch, desc, body, url, mins, allowDl, thumb, showHome ->
                onUpdateStudyMaterial(mat, title, cat, subj, cls, ch, desc, body, url, mins, allowDl, thumb, showHome) {
                    editingMaterial = null
                }
            }
        )
    }

    editingBook?.let { book ->
        EditTextbookDialog(
            book = book,
            cloudName = savedCloudName,
            uploadPreset = savedUploadPreset,
            subjects = activeSubjects,
            categories = activeCategories,
            courseSubjects = courseSubjects,
            onDismiss = { editingBook = null },
            onSave = { title, subj, cls, cat, brd, med, desc, prem, cover, pdfUrl, allowDl ->
                onUpdateTextbook(book, title, subj, cls, cat, brd, med, desc, prem, cover, pdfUrl, allowDl) {
                    editingBook = null
                }
            }
        )
    }

    editingAssessment?.let { quiz ->
        EditAssessmentDialog(
            assessment = quiz,
            subjects = activeSubjects,
            onDismiss = { editingAssessment = null },
            onSave = { title, subj, cls, dur, instr ->
                onUpdateAssessment(quiz, title, subj, cls, dur, instr) {
                    editingAssessment = null
                }
            }
        )
    }
}

@Composable
private fun CloudinaryConfigCard(
    currentCloudName: String,
    currentPreset: String,
    onSaveConfig: (cloudName: String, preset: String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var cloudInput by remember { mutableStateOf(currentCloudName) }
    var presetInput by remember { mutableStateOf(currentPreset) }
    var savedMessage by remember { mutableStateOf(false) }

    LaunchedEffect(currentCloudName, currentPreset) {
        cloudInput = currentCloudName
        presetInput = currentPreset
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, ElectricCyan.copy(alpha = 0.40f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(ElectricCyan.copy(alpha = 0.08f), NavyPrimary.copy(alpha = 0.04f))
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(listOf(NavyPrimary, ElectricCyan))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.CloudDone, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Cloudinary Studio", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Surface(shape = CircleShape, color = EmeraldSecondary.copy(alpha = 0.16f)) {
                                Text(
                                    text = "Unsigned Ready",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldSecondary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Cloud: $currentCloudName • Preset: $currentPreset • PDF & Video",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = { expanded = !expanded; savedMessage = false }) {
                    Icon(Icons.Filled.Settings, contentDescription = "Configure Cloudinary", tint = NavyPrimary)
                }
            }

            if (expanded) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cloudInput,
                        onValueChange = { cloudInput = it; savedMessage = false },
                        label = { Text("Cloud Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = presetInput,
                        onValueChange = { presetInput = it; savedMessage = false },
                        label = { Text("Upload Preset") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (savedMessage) "Cloudinary config saved!" else "Copy Cloud Name from Cloudinary Console → API Keys.",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (savedMessage) EmeraldSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Button(
                        onClick = {
                            onSaveConfig(cloudInput, presetInput)
                            savedMessage = true
                        },
                        enabled = CloudinaryService.isValidCloudName(cloudInput) && CloudinaryService.isValidUploadPreset(presetInput),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminStatChip(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = FinzoEspresso,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.48f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = accent)
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ZoomLiveClassForm(
    subjects: List<String>,
    categories: List<String> = emptyList(),
    courseSubjects: Map<String, List<String>> = emptyMap(),
    defaultTeacher: String,
    onPublish: (String, String, String, String, String, String, String, String, Boolean, String, Boolean, () -> Unit) -> Unit
) {
    val allCourses = remember(courseSubjects, categories) {
        listOf("All") + (courseSubjects.keys + categories).map { it.trim() }.filter { it.length >= 2 }.distinct()
    }
    var selectedCourse by remember(allCourses) { mutableStateOf("All") }
    val filteredSubjects = remember(courseSubjects, selectedCourse, subjects) {
        if (selectedCourse == "All") subjects
        else CatalogHierarchy.subjectsForCourse(courseSubjects, selectedCourse, subjects)
    }

    var title by remember { mutableStateOf("") }
    var subject by remember(filteredSubjects) { mutableStateOf(filteredSubjects.firstOrNull() ?: "Mathematics") }
    var classLevel by remember { mutableStateOf("Class 10") }
    var teacherName by remember { mutableStateOf(defaultTeacher) }
    var scheduleLabel by remember { mutableStateOf("Today • 6:00 PM IST") }
    var zoomLink by remember { mutableStateOf("") }
    var meetingId by remember { mutableStateOf("") }
    var passcode by remember { mutableStateOf("") }
    var thumbnailUrl by remember { mutableStateOf("") }
    var isLiveNow by remember { mutableStateOf(true) }
    var askShowOnHome by remember { mutableStateOf(false) }

    val linkValid = CoAdminSecurity.isValidHttpsUrl(zoomLink)
    val isZoomDomain = CoAdminSecurity.isZoomUrl(zoomLink)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Videocam, contentDescription = null, tint = ErrorRed)
                Text("Add Zoom Live Class", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Live Class Topic / Title") },
                placeholder = { Text("e.g. Quadratic Equations Doubt Class") },
                modifier = Modifier.fillMaxWidth().testTag("zoom_title_input")
            )
            if (allCourses.size > 1) {
                Text("Course", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(allCourses) { c ->
                        FilterChip(
                            selected = selectedCourse == c,
                            onClick = {
                                selectedCourse = c
                                if (c != "All") {
                                    classLevel = c.take(30)
                                    val subs = CatalogHierarchy.subjectsForCourse(courseSubjects, c, subjects)
                                    if (subs.isNotEmpty() && subs.none { it.equals(subject, ignoreCase = true) }) {
                                        subject = subs.first()
                                    }
                                }
                            },
                            label = { Text(c) }
                        )
                    }
                }
            }
            Text(
                text = if (selectedCourse == "All") "Subject" else "Subject (under $selectedCourse)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(filteredSubjects) { s ->
                    FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(s) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = classLevel,
                    onValueChange = { classLevel = it },
                    label = { Text("Class") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = teacherName,
                    onValueChange = { teacherName = it },
                    label = { Text("Teacher Name") },
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = scheduleLabel,
                onValueChange = { scheduleLabel = it },
                label = { Text("Schedule / Timing") },
                placeholder = { Text("Today • 6:00 PM IST") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = zoomLink,
                onValueChange = { zoomLink = it },
                label = { Text("Zoom Meeting Link (https://...)") },
                placeholder = { Text("https://us05web.zoom.us/j/84512345678") },
                leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
                isError = zoomLink.isNotBlank() && !linkValid,
                supportingText = {
                    when {
                        zoomLink.isBlank() -> Text("Paste Zoom invite link for students to join directly")
                        isZoomDomain -> Text("Verified Zoom HTTPS link", color = EmeraldSecondary)
                        linkValid -> Text("Valid HTTPS meeting link", color = EmeraldSecondary)
                        else -> Text("Link must start with https://", color = ErrorRed)
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("zoom_link_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = meetingId,
                    onValueChange = { meetingId = it },
                    label = { Text("Meeting ID (Optional)") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = passcode,
                    onValueChange = { passcode = it },
                    label = { Text("Passcode (Optional)") },
                    modifier = Modifier.weight(1f)
                )
            }
            ImgBbThumbnailPickerCard(
                label = "Live Class 16:9 Thumbnail (ImgBB)",
                thumbnailUrl = thumbnailUrl,
                onThumbnailUrlChange = { thumbnailUrl = it },
                testTagPrefix = "live"
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Mark as LIVE NOW", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("Shows a red LIVE banner & joins inside the app", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = isLiveNow, onCheckedChange = { isLiveNow = it })
            }
            Button(
                onClick = { askShowOnHome = true },
                enabled = title.trim().length >= 2 && linkValid,
                colors = ButtonDefaults.buttonColors(containerColor = if (isLiveNow) ErrorRed else NavyPrimary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("publish_zoom_button")
            ) {
                Icon(Icons.Filled.Videocam, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isLiveNow) "Publish & Go LIVE In-App" else "Schedule Zoom Live Class", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (askShowOnHome) {
        ShowOnHomeConfirmDialog(
            contentTypeLabel = "Zoom Live Class",
            itemTitle = title.trim(),
            onDismiss = { askShowOnHome = false },
            onConfirm = { showOnHome ->
                askShowOnHome = false
                onPublish(
                    title, subject, classLevel, teacherName, scheduleLabel,
                    zoomLink, meetingId, passcode, isLiveNow, thumbnailUrl.trim(), showOnHome
                ) {
                    title = ""; zoomLink = ""; meetingId = ""; passcode = ""; thumbnailUrl = ""
                }
            }
        )
    }
}

@Composable
private fun AdminLiveClassRow(
    live: LiveClass,
    onToggleLive: () -> Unit,
    onToggleShowOnHome: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (live.showOnHome) EmeraldSecondary.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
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
                    if (live.showOnHome) {
                        Surface(
                            shape = CircleShape,
                            color = EmeraldSecondary.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "ON HOME",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = EmeraldSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit live class", tint = NavyPrimary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete live class", tint = ErrorRed, modifier = Modifier.size(18.dp))
                    }
                }
            }
            if (CoAdminSecurity.isValidHttpsUrl(live.thumbnailUrl)) {
                AsyncImage(
                    model = live.thumbnailUrl,
                    contentDescription = live.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }
            Text(live.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
                text = "${live.subject} • ${live.classLevel} • ${live.teacherName} • ${live.scheduleLabel}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(live.zoomLink, style = MaterialTheme.typography.labelSmall, color = NavyPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onToggleLive,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (live.isLiveNow) "End Live" else "Go Live",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = onToggleShowOnHome,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Home,
                        contentDescription = null,
                        tint = if (live.showOnHome) EmeraldSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (live.showOnHome) "Remove Home" else "Show on Home",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun CloudinaryLectureForm(
    cloudName: String,
    uploadPreset: String,
    subjects: List<String>,
    categories: List<String> = emptyList(),
    courseSubjects: Map<String, List<String>> = emptyMap(),
    onPublish: (String, String, String, String, String, String, String, String, Int, Boolean, Boolean, String, Boolean, () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val allCourses = remember(courseSubjects, categories) {
        listOf("All") + (courseSubjects.keys + categories).map { it.trim() }.filter { it.length >= 2 }.distinct()
    }
    var selectedCourse by remember(allCourses) { mutableStateOf("All") }
    val filteredSubjects = remember(courseSubjects, selectedCourse, subjects) {
        if (selectedCourse == "All") subjects
        else CatalogHierarchy.subjectsForCourse(courseSubjects, selectedCourse, subjects)
    }

    var title by remember { mutableStateOf("") }
    var subject by remember(filteredSubjects) { mutableStateOf(filteredSubjects.firstOrNull() ?: "Mathematics") }
    var classLevel by remember { mutableStateOf("Class 10") }
    var chapterTitle by remember { mutableStateOf("Chapter 1") }
    var durationStr by remember { mutableStateOf("20") }
    var cloudinaryUrl by remember { mutableStateOf("") }
    var customThumbnailUrl by remember { mutableStateOf("") }
    var notesBody by remember { mutableStateOf("") }
    var askShowOnHome by remember { mutableStateOf(false) }

    var isUploading by remember { mutableStateOf(false) }
    var uploadProgress by remember { mutableFloatStateOf(0f) }
    var uploadStatusText by remember { mutableStateOf<String?>(null) }
    var uploadError by remember { mutableStateOf<String?>(null) }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isUploading = true
                uploadProgress = 0.04f
                uploadError = null
                uploadStatusText = "Uploading video directly to Cloudinary ($cloudName)..."
                val result = CloudinaryService.uploadFromUri(
                    context = context,
                    uri = uri,
                    cloudName = cloudName,
                    uploadPreset = uploadPreset,
                    mediaType = CloudinaryMediaType.VIDEO,
                    onProgress = { progress -> uploadProgress = progress }
                )
                isUploading = false
                result.onSuccess { uploaded ->
                    cloudinaryUrl = uploaded.secureUrl
                    if (uploaded.durationMinutes != null) {
                        durationStr = uploaded.durationMinutes.toString()
                    }
                    if (title.isBlank()) {
                        title = uploaded.originalFileName.substringBeforeLast('.').replace('_', ' ').take(80)
                    }
                    val sizeMb = String.format("%.1f MB", uploaded.bytes / (1024.0 * 1024.0))
                    uploadStatusText = "Uploaded to Cloudinary HD ($sizeMb) — ready to publish!"
                }.onFailure { err ->
                    uploadStatusText = null
                    uploadError = err.localizedMessage ?: "Upload failed. Verify internet & Cloudinary settings."
                }
            }
        }
    }

    val urlValid = CoAdminSecurity.isValidHttpsUrl(cloudinaryUrl)
    val isCloudinary = CoAdminSecurity.isCloudinaryUrl(cloudinaryUrl)
    val previewThumb = remember(cloudinaryUrl) {
        CloudinaryService.deriveVideoThumbnailUrl(cloudinaryUrl)
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.PlayCircle, contentDescription = null, tint = EmeraldSecondary)
                Column {
                    Text("Upload & Publish Video Lecture", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Pick a video from your phone for direct Cloudinary upload or paste a URL",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Direct Phone-to-Cloudinary Video Upload Dropzone
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = NavyPrimary.copy(alpha = 0.06f),
                border = BorderStroke(1.2.dp, ElectricCyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            videoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        enabled = !isUploading,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("pick_cloudinary_video_button")
                    ) {
                        if (isUploading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Uploading ${(uploadProgress * 100).toInt()}%...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Filled.VideoFile, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Pick & Upload Video",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (isUploading) {
                        LinearProgressIndicator(
                            progress = { uploadProgress },
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                            color = ElectricCyan,
                            strokeCap = StrokeCap.Round
                        )
                    }

                    if (uploadStatusText != null) {
                        Text(uploadStatusText!!, style = MaterialTheme.typography.labelSmall, color = EmeraldSecondary, fontWeight = FontWeight.SemiBold)
                    }
                    if (uploadError != null) {
                        Text(uploadError!!, style = MaterialTheme.typography.labelSmall, color = ErrorRed)
                    }

                    if (previewThumb != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                                .clip(RoundedCornerShape(12.dp))
                        ) {
                            AsyncImage(
                                model = previewThumb,
                                contentDescription = "Cloudinary video preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                shape = CircleShape,
                                color = EmeraldSecondary,
                                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                            ) {
                                Text(
                                    text = "HD Ready",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Lecture Title") },
                placeholder = { Text("e.g. Real Numbers One-Shot Lecture") },
                modifier = Modifier.fillMaxWidth().testTag("cloudinary_title_input")
            )
            if (allCourses.size > 1) {
                Text("Course", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(allCourses) { c ->
                        FilterChip(
                            selected = selectedCourse == c,
                            onClick = {
                                selectedCourse = c
                                if (c != "All") {
                                    classLevel = c.take(30)
                                    val subs = CatalogHierarchy.subjectsForCourse(courseSubjects, c, subjects)
                                    if (subs.isNotEmpty() && subs.none { it.equals(subject, ignoreCase = true) }) {
                                        subject = subs.first()
                                    }
                                }
                            },
                            label = { Text(c) }
                        )
                    }
                }
            }
            Text(
                text = if (selectedCourse == "All") "Subject" else "Subject (under $selectedCourse)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(filteredSubjects) { s ->
                    FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(s) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = classLevel,
                    onValueChange = { classLevel = it },
                    label = { Text("Class") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = durationStr,
                    onValueChange = { durationStr = it.filter { ch -> ch.isDigit() }.take(3) },
                    label = { Text("Mins") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.width(96.dp)
                )
            }
            OutlinedTextField(
                value = chapterTitle,
                onValueChange = { chapterTitle = it },
                label = { Text("Chapter Name") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = cloudinaryUrl,
                onValueChange = { cloudinaryUrl = it },
                label = { Text("Cloudinary Video Link (Auto-filled on upload)") },
                placeholder = { Text("https://res.cloudinary.com/$cloudName/video/upload/...") },
                leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
                isError = cloudinaryUrl.isNotBlank() && !urlValid,
                supportingText = {
                    when {
                        cloudinaryUrl.isBlank() -> Text("Upload a video above or paste any Cloudinary HTTPS link")
                        isCloudinary -> Text("Verified Cloudinary CDN video URL", color = EmeraldSecondary)
                        urlValid -> Text("Valid HTTPS video link", color = EmeraldSecondary)
                        else -> Text("Enter a valid https:// video link", color = ErrorRed)
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("cloudinary_url_input")
            )
            ImgBbThumbnailPickerCard(
                label = "Video 16:9 Thumbnail (ImgBB)",
                thumbnailUrl = customThumbnailUrl,
                onThumbnailUrlChange = { customThumbnailUrl = it },
                testTagPrefix = "video"
            )
            OutlinedTextField(
                value = notesBody,
                onValueChange = { notesBody = it },
                label = { Text("Lecture Summary / Key Notes") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { askShowOnHome = true },
                enabled = !isUploading && title.trim().length >= 2 && urlValid,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSecondary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("publish_cloudinary_button")
            ) {
                Icon(Icons.Filled.CloudUpload, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Publish Lecture to All Students", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (askShowOnHome) {
        ShowOnHomeConfirmDialog(
            contentTypeLabel = "Video Lecture",
            itemTitle = title.trim(),
            onDismiss = { askShowOnHome = false },
            onConfirm = { showOnHome ->
                askShowOnHome = false
                val mins = durationStr.toIntOrNull()?.coerceIn(1, 240) ?: 15
                onPublish(
                    title,
                    "Video Lecture",
                    subject,
                    classLevel,
                    chapterTitle,
                    "Cloudinary Video Lecture • $chapterTitle",
                    notesBody.ifBlank { "Watch the full HD video lecture for $title." },
                    cloudinaryUrl.trim(),
                    mins,
                    false,
                    true,
                    customThumbnailUrl.trim(),
                    showOnHome
                ) {
                    title = ""; cloudinaryUrl = ""; customThumbnailUrl = ""; notesBody = ""; uploadStatusText = null
                }
            }
        )
    }
}

@Composable
private fun CreateCoAdminCard(
    onCreateCoAdmin: (name: String, password: String, onDone: () -> Unit) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.PersonAdd, contentDescription = null, tint = NavyPrimary)
                Column {
                    Text("Create Co-Admin", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Only Main Admins (buildolive4@gmail.com & gmsisuccess1@gmail.com) can add or remove Co-Admins",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Co-Admin Name or Email") },
                placeholder = { Text("e.g. teacher@gmail.com or Rahul Sir") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("coadmin_name_input")
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Co-Admin Password") },
                placeholder = { Text("Minimum 4 characters") },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = "Toggle password visibility"
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("coadmin_password_input")
            )
            Button(
                onClick = {
                    onCreateCoAdmin(name, password) {
                        name = ""
                        password = ""
                    }
                },
                enabled = name.trim().length >= 2 && password.length >= 4,
                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("create_coadmin_button")
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Create Co-Admin", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AdminPublishBookForm(
    cloudName: String,
    uploadPreset: String,
    subjects: List<String>,
    categories: List<String>,
    courseSubjects: Map<String, List<String>> = emptyMap(),
    onPublish: (String, String, String, String, String, String, String, Boolean, String, String, String, String, Boolean, () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val courseOptions = remember(courseSubjects, categories) {
        (courseSubjects.keys + categories).map { it.trim() }.filter { it.length >= 2 }.distinct()
            .ifEmpty { listOf("Class 9-10") }
    }
    var title by remember { mutableStateOf("") }
    var category by remember(courseOptions) { mutableStateOf(courseOptions.first()) }
    val filteredSubjects = remember(courseSubjects, category, subjects) {
        CatalogHierarchy.subjectsForCourse(courseSubjects, category, subjects)
    }
    var subject by remember(filteredSubjects) { mutableStateOf(filteredSubjects.firstOrNull() ?: "Mathematics") }
    var classLevel by remember(category) { mutableStateOf(category.take(30)) }
    var board by remember { mutableStateOf("CBSE") }
    var desc by remember { mutableStateOf("") }
    var chTitle by remember { mutableStateOf("") }
    var chBody by remember { mutableStateOf("") }
    var coverImageUrl by remember { mutableStateOf("") }
    var bookPdfUrl by remember { mutableStateOf("") }
    var allowDownload by remember { mutableStateOf(true) }

    var isUploadingBookPdf by remember { mutableStateOf(false) }
    var bookPdfProgress by remember { mutableFloatStateOf(0f) }
    var bookPdfStatus by remember { mutableStateOf<String?>(null) }
    var bookPdfError by remember { mutableStateOf<String?>(null) }

    val bookPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isUploadingBookPdf = true
                bookPdfProgress = 0.05f
                bookPdfError = null
                bookPdfStatus = "Uploading Full Book PDF to Cloudinary ($cloudName)..."
                val result = CloudinaryService.uploadFromUri(
                    context = context,
                    uri = uri,
                    cloudName = cloudName,
                    uploadPreset = uploadPreset,
                    mediaType = CloudinaryMediaType.PDF,
                    onProgress = { p -> bookPdfProgress = p }
                )
                isUploadingBookPdf = false
                result.onSuccess { uploaded ->
                    bookPdfUrl = uploaded.secureUrl
                    if (title.isBlank()) {
                        title = uploaded.originalFileName.substringBeforeLast('.').replace('_', ' ').take(80)
                    }
                    val sizeKb = (uploaded.bytes / 1024L).coerceAtLeast(1L)
                    bookPdfStatus = "Book PDF uploaded to Cloudinary (${sizeKb} KB)!"
                }.onFailure { err ->
                    bookPdfStatus = null
                    bookPdfError = err.localizedMessage ?: "Book PDF upload failed."
                }
            }
        }
    }

    val hasValidBookLink = CoAdminSecurity.isValidHttpsUrl(bookPdfUrl.trim())
    val canPublish = !isUploadingBookPdf && title.trim().length >= 2 &&
        (hasValidBookLink || (chTitle.trim().length >= 2 && chBody.isNotBlank()))

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Publish New Digital Textbook", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            ImgBbThumbnailPickerCard(
                label = "Textbook Cover Thumbnail (ImgBB)",
                thumbnailUrl = coverImageUrl,
                onThumbnailUrlChange = { coverImageUrl = it },
                testTagPrefix = "book"
            )

            // Full Book PDF Upload OR External Book Link (NCERT / Google Drive / Web)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = NavyPrimary.copy(alpha = 0.06f),
                border = BorderStroke(1.2.dp, NavyPrimary.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Full Book PDF or External Book Link",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = NavyPrimary
                    )
                    Text(
                        text = "Upload complete textbook PDF via Cloudinary OR paste any NCERT / Google Drive / web PDF link below (no need to type chapters manually).",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { bookPdfLauncher.launch(arrayOf("application/pdf")) },
                        enabled = !isUploadingBookPdf,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VividCoral),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("pick_book_pdf_button")
                    ) {
                        if (isUploadingBookPdf) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Uploading PDF ${(bookPdfProgress * 100).toInt()}%...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Upload Full Book PDF (Cloudinary)", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (isUploadingBookPdf) {
                        LinearProgressIndicator(
                            progress = { bookPdfProgress },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                            color = VividCoral,
                            strokeCap = StrokeCap.Round
                        )
                    }
                    if (bookPdfStatus != null) {
                        Text(bookPdfStatus!!, style = MaterialTheme.typography.labelSmall, color = EmeraldSecondary, fontWeight = FontWeight.SemiBold)
                    }
                    if (bookPdfError != null) {
                        Text(bookPdfError!!, style = MaterialTheme.typography.labelSmall, color = ErrorRed)
                    }
                    OutlinedTextField(
                        value = bookPdfUrl,
                        onValueChange = { bookPdfUrl = it },
                        label = { Text("Full Book PDF / External Link (https://...)") },
                        placeholder = { Text("https://ncert.nic.in/... or Google Drive / Cloudinary link") },
                        leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
                        isError = bookPdfUrl.isNotBlank() && !hasValidBookLink,
                        supportingText = {
                            when {
                                bookPdfUrl.isBlank() -> Text("Optional if writing Chapter 1 text below")
                                hasValidBookLink -> Text("Valid HTTPS book link — opens directly inside app!", color = EmeraldSecondary)
                                else -> Text("Enter a valid https:// link", color = ErrorRed)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("book_pdf_url_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (allowDownload) "Book PDF Download: ON" else "Book PDF Download: OFF (View-Only)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (allowDownload) EmeraldSecondary else AmberAccent
                            )
                            Text(
                                text = if (allowDownload) "Students can read in-app or download" else "Students can read inside app only",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = allowDownload,
                            onCheckedChange = { allowDownload = it },
                            modifier = Modifier.testTag("book_allow_download_switch")
                        )
                    }
                }
            }

            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Textbook Title") }, modifier = Modifier.fillMaxWidth())
            Text("Course / Category", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(courseOptions) { c ->
                    FilterChip(
                        selected = category == c,
                        onClick = {
                            category = c
                            classLevel = c.take(30)
                            val subs = CatalogHierarchy.subjectsForCourse(courseSubjects, c, subjects)
                            if (subs.isNotEmpty() && subs.none { it.equals(subject, ignoreCase = true) }) {
                                subject = subs.first()
                            }
                        },
                        label = { Text(c) }
                    )
                }
            }
            Text("Subject (under $category)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(filteredSubjects) { s ->
                    FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(s) })
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(CurriculumCatalog.boards) { b ->
                    FilterChip(selected = board == b, onClick = { board = b }, label = { Text(b) })
                }
            }
            OutlinedTextField(value = classLevel, onValueChange = { classLevel = it }, label = { Text("Class (e.g. Class 10)") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Book Description") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                value = chTitle,
                onValueChange = { chTitle = it },
                label = {
                    Text(if (hasValidBookLink) "Chapter 1 Title (Optional)" else "Chapter 1 Title")
                },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = chBody,
                onValueChange = { chBody = it },
                label = {
                    Text(if (hasValidBookLink) "Chapter 1 Content Paragraphs (Optional)" else "Chapter 1 Content Paragraphs")
                },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    onPublish(
                        title, subject, classLevel, category, board, "English", desc, false,
                        chTitle, chBody, coverImageUrl.trim(), bookPdfUrl.trim(), allowDownload
                    ) {
                        title = ""; desc = ""; chTitle = ""; chBody = ""
                        coverImageUrl = ""; bookPdfUrl = ""; allowDownload = true; bookPdfStatus = null
                    }
                },
                enabled = canPublish,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("publish_textbook_button"),
                shape = RoundedCornerShape(14.dp)
            ) { Text("Publish Textbook to Cloud", fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun AdminNotesQuizAlertSection(
    cloudName: String,
    uploadPreset: String,
    subjects: List<String>,
    categories: List<String> = emptyList(),
    courseSubjects: Map<String, List<String>> = emptyMap(),
    onPublishMaterial: (String, String, String, String, String, String, String, String, Int, Boolean, Boolean, String, Boolean, () -> Unit) -> Unit,
    onPublishAssessment: (String, String, String, String, Int, String, List<String>, Int, String, () -> Unit) -> Unit,
    onPublishAnnouncement: (String, String, String, String, () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var mode by remember { mutableIntStateOf(0) } // 0 = PDFs & Notes, 1 = Quiz/Exam, 2 = Alert
    val allCourses = remember(courseSubjects, categories) {
        listOf("All") + (courseSubjects.keys + categories).map { it.trim() }.filter { it.length >= 2 }.distinct()
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item { FilterChip(selected = mode == 0, onClick = { mode = 0 }, label = { Text("PDFs & Notes", maxLines = 1) }) }
            item { FilterChip(selected = mode == 1, onClick = { mode = 1 }, label = { Text("Quiz / Exam", maxLines = 1) }) }
            item { FilterChip(selected = mode == 2, onClick = { mode = 2 }, label = { Text("Send Alert", maxLines = 1) }) }
        }

        when (mode) {
            0 -> {
                var selectedCourse by remember(allCourses) { mutableStateOf("All") }
                val filteredSubjects = remember(courseSubjects, selectedCourse, subjects) {
                    if (selectedCourse == "All") subjects
                    else CatalogHierarchy.subjectsForCourse(courseSubjects, selectedCourse, subjects)
                }
                var title by remember { mutableStateOf("") }
                var category by remember { mutableStateOf("Chapter Notes") }
                var subject by remember(filteredSubjects) { mutableStateOf(filteredSubjects.firstOrNull() ?: "Science") }
                var classLevel by remember { mutableStateOf("Class 10") }
                var pdfUrl by remember { mutableStateOf("") }
                var thumbnailUrl by remember { mutableStateOf("") }
                var body by remember { mutableStateOf("") }
                var allowDownload by remember { mutableStateOf(true) }

                var isUploadingPdf by remember { mutableStateOf(false) }
                var pdfProgress by remember { mutableFloatStateOf(0f) }
                var pdfStatus by remember { mutableStateOf<String?>(null) }
                var pdfError by remember { mutableStateOf<String?>(null) }

                val pdfPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) {
                        scope.launch {
                            isUploadingPdf = true
                            pdfProgress = 0.05f
                            pdfError = null
                            pdfStatus = "Uploading PDF to Cloudinary ($cloudName)..."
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
                                pdfUrl = uploaded.secureUrl
                                if (title.isBlank()) {
                                    title = uploaded.originalFileName.substringBeforeLast('.').replace('_', ' ').take(80)
                                }
                                if (body.isBlank()) {
                                    body = "Official PDF Study Material: ${uploaded.originalFileName}. Tap 'Open / Download PDF' above to read."
                                }
                                val sizeKb = (uploaded.bytes / 1024L).coerceAtLeast(1L)
                                pdfStatus = "PDF uploaded to Cloudinary (${sizeKb} KB)!"
                            }.onFailure { err ->
                                pdfStatus = null
                                pdfError = err.localizedMessage ?: "PDF upload failed."
                            }
                        }
                    }
                }

                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Publish Course PDF & Notes",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = CircleShape,
                                color = EmeraldSecondary.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Verified,
                                        contentDescription = null,
                                        tint = EmeraldSecondary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Unlimited Docs",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldSecondary
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Upload unlimited course PDFs, formula sheets & PYQs with zero storage or count limits.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Direct Phone-to-Cloudinary PDF Uploader
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = VividCoral.copy(alpha = 0.08f),
                            border = BorderStroke(1.2.dp, VividCoral.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
                                    enabled = !isUploadingPdf,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = VividCoral),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("pick_cloudinary_pdf_button")
                                ) {
                                    if (isUploadingPdf) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Uploading PDF ${(pdfProgress * 100).toInt()}%...", fontWeight = FontWeight.Bold)
                                    } else {
                                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Upload PDF (Cloudinary)", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                if (isUploadingPdf) {
                                    LinearProgressIndicator(
                                        progress = { pdfProgress },
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                                        color = VividCoral,
                                        strokeCap = StrokeCap.Round
                                    )
                                }
                                if (pdfStatus != null) {
                                    Text(pdfStatus!!, style = MaterialTheme.typography.labelSmall, color = EmeraldSecondary, fontWeight = FontWeight.SemiBold)
                                }
                                if (pdfError != null) {
                                    Text(pdfError!!, style = MaterialTheme.typography.labelSmall, color = ErrorRed)
                                }
                            }
                        }

                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("Chapter Notes", "Formula Sheet", "Revision Notes", "Previous Year Papers")) { c ->
                                FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                            }
                        }
                        if (allCourses.size > 1) {
                            Text("Course", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(allCourses) { c ->
                                    FilterChip(
                                        selected = selectedCourse == c,
                                        onClick = {
                                            selectedCourse = c
                                            if (c != "All") {
                                                classLevel = c.take(30)
                                                val subs = CatalogHierarchy.subjectsForCourse(courseSubjects, c, subjects)
                                                if (subs.isNotEmpty() && subs.none { it.equals(subject, ignoreCase = true) }) {
                                                    subject = subs.first()
                                                }
                                            }
                                        },
                                        label = { Text(c) }
                                    )
                                }
                            }
                        }
                        Text(
                            text = if (selectedCourse == "All") "Subject" else "Subject (under $selectedCourse)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(filteredSubjects) { s ->
                                FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(s) })
                            }
                        }
                        OutlinedTextField(value = classLevel, onValueChange = { classLevel = it }, label = { Text("Class") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(
                            value = pdfUrl,
                            onValueChange = { pdfUrl = it },
                            label = { Text("Cloudinary PDF Link (Optional / Auto-filled)") },
                            leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth()
                        )

                        ImgBbThumbnailPickerCard(
                            label = "PDF / Notes Cover Thumbnail (ImgBB)",
                            thumbnailUrl = thumbnailUrl,
                            onThumbnailUrlChange = { thumbnailUrl = it },
                            testTagPrefix = "pdf"
                        )

                        OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Notes Summary / Content") }, minLines = 3, modifier = Modifier.fillMaxWidth())

                        // Admin PDF Download ON / OFF Security Toggle
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (allowDownload) EmeraldSecondary.copy(alpha = 0.08f) else AmberAccent.copy(alpha = 0.10f),
                            border = BorderStroke(
                                1.dp,
                                if (allowDownload) EmeraldSecondary.copy(alpha = 0.35f) else AmberAccent.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (allowDownload) "PDF Download: ON (Allowed)" else "PDF Download: OFF (View-Only)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (allowDownload) EmeraldSecondary else AmberAccent
                                    )
                                    Text(
                                        text = if (allowDownload)
                                            "Students can read in-app AND download this PDF."
                                        else
                                            "Protected View-Only Mode — students can only read inside the app.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Switch(
                                    checked = allowDownload,
                                    onCheckedChange = { allowDownload = it },
                                    modifier = Modifier.testTag("pdf_allow_download_switch")
                                )
                            }
                        }

                        // Live Student Preview Card showing how this PDF looks in the Student App
                        if (title.isNotBlank() || pdfUrl.isNotBlank() || thumbnailUrl.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "STUDENT VIEW PREVIEW",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = NavyPrimary
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = if (allowDownload) EmeraldSecondary.copy(alpha = 0.16f) else AmberAccent.copy(alpha = 0.18f)
                                        ) {
                                            Text(
                                                text = if (allowDownload) "Download ON" else "View Only",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (allowDownload) EmeraldSecondary else AmberAccent,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (CoAdminSecurity.isValidHttpsUrl(thumbnailUrl)) {
                                        AsyncImage(
                                            model = thumbnailUrl,
                                            contentDescription = "PDF Cover Preview",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(110.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(VividCoral.copy(alpha = 0.15f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = VividCoral)
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = title.ifBlank { "Untitled Course PDF" },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "$category • $subject • $classLevel",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Icon(Icons.Filled.Share, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(18.dp))
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = NavyPrimary,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = "Read PDF In-App",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                        if (allowDownload) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = EmeraldSecondary.copy(alpha = 0.16f)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(Icons.Filled.Download, contentDescription = null, tint = EmeraldSecondary, modifier = Modifier.size(14.dp))
                                                    Text("Download", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = EmeraldSecondary)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                onPublishMaterial(
                                    title, category, subject, classLevel, "Chapter 1",
                                    title, body.ifBlank { "PDF Document: $title" }, pdfUrl.trim(), 0, false, allowDownload, thumbnailUrl.trim(), false
                                ) {
                                    title = ""; body = ""; pdfUrl = ""; thumbnailUrl = ""; pdfStatus = null; allowDownload = true
                                }
                            },
                            enabled = !isUploadingPdf && title.length >= 2 && (body.isNotBlank() || CoAdminSecurity.isValidHttpsUrl(pdfUrl)),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("publish_pdf_material_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) { Text("Publish PDF / Study Notes", fontWeight = FontWeight.Bold) }
                    }
                }
            }

            1 -> {
                var selectedQuizCourse by remember(allCourses) { mutableStateOf("All") }
                val quizFilteredSubjects = remember(courseSubjects, selectedQuizCourse, subjects) {
                    if (selectedQuizCourse == "All") subjects
                    else CatalogHierarchy.subjectsForCourse(courseSubjects, selectedQuizCourse, subjects)
                }
                var title by remember { mutableStateOf("") }
                var quizSubject by remember(quizFilteredSubjects) { mutableStateOf(quizFilteredSubjects.firstOrNull() ?: "Mathematics") }
                var quizMode by remember { mutableStateOf("QUIZ") }
                var prompt by remember { mutableStateOf("") }
                var optA by remember { mutableStateOf("") }
                var optB by remember { mutableStateOf("") }
                var optC by remember { mutableStateOf("") }
                var optD by remember { mutableStateOf("") }
                var explanation by remember { mutableStateOf("") }
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Publish MCQ Quiz or Exam", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = quizMode == "QUIZ", onClick = { quizMode = "QUIZ" }, label = { Text("Daily Quiz") })
                            FilterChip(selected = quizMode == "EXAM", onClick = { quizMode = "EXAM" }, label = { Text("Online Exam") })
                        }
                        if (allCourses.size > 1) {
                            Text("Course", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(allCourses) { c ->
                                    FilterChip(
                                        selected = selectedQuizCourse == c,
                                        onClick = {
                                            selectedQuizCourse = c
                                            if (c != "All") {
                                                val subs = CatalogHierarchy.subjectsForCourse(courseSubjects, c, subjects)
                                                if (subs.isNotEmpty() && subs.none { it.equals(quizSubject, ignoreCase = true) }) {
                                                    quizSubject = subs.first()
                                                }
                                            }
                                        },
                                        label = { Text(c) }
                                    )
                                }
                            }
                        }
                        Text(
                            text = if (selectedQuizCourse == "All") "Subject" else "Subject (under $selectedQuizCourse)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(quizFilteredSubjects) { s ->
                                FilterChip(selected = quizSubject == s, onClick = { quizSubject = s }, label = { Text(s) })
                            }
                        }
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = prompt, onValueChange = { prompt = it }, label = { Text("Question") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("Option A (Correct)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("Option B") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("Option C") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = optD, onValueChange = { optD = it }, label = { Text("Option D") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = explanation, onValueChange = { explanation = it }, label = { Text("Explanation") }, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                val targetCourse = if (selectedQuizCourse == "All") "Class 10" else selectedQuizCourse.take(30)
                                onPublishAssessment(title, quizSubject, targetCourse, quizMode, 15, prompt, listOf(optA, optB, optC, optD), 0, explanation) {
                                    title = ""; prompt = ""; optA = ""; optB = ""; optC = ""; optD = ""; explanation = ""
                                }
                            },
                            enabled = title.length >= 2 && prompt.isNotBlank() && optA.isNotBlank() && optB.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) { Text("Publish ${if (quizMode == "EXAM") "Exam" else "Quiz"}", fontWeight = FontWeight.Bold) }
                    }
                }
            }

            else -> {
                var title by remember { mutableStateOf("") }
                var body by remember { mutableStateOf("") }
                var audience by remember { mutableStateOf("ALL") }
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Send Student Announcement", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Message") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("ALL", "CLASS_10", "CBSE", "PREMIUM")) { aud ->
                                FilterChip(selected = audience == aud, onClick = { audience = aud }, label = { Text(aud) })
                            }
                        }
                        Button(
                            onClick = {
                                onPublishAnnouncement(title, body, "GENERAL", audience) {
                                    title = ""; body = ""
                                }
                            },
                            enabled = title.length >= 2 && body.length >= 2,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) { Text("Send Announcement", fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}

@Composable
fun CoAdminLoginDialog(
    onDismiss: () -> Unit,
    onSubmit: (name: String, password: String, onError: (String) -> Unit) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var isVerifying by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isVerifying) onDismiss() },
        icon = {
            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(32.dp))
        },
        title = {
            Text("Admin Panel Login", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enter your Admin Email/Name and Password to open the Finzo Admin Panel.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMessage = null },
                    label = { Text("Admin Email or Name") },
                    placeholder = { Text("e.g. Istiyakahmadsir@gmail.com") },
                    singleLine = true,
                    enabled = !isVerifying,
                    modifier = Modifier.fillMaxWidth().testTag("coadmin_login_name")
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; errorMessage = null },
                    label = { Text("Password") },
                    singleLine = true,
                    enabled = !isVerifying,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = "Toggle password"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("coadmin_login_password")
                )
                if (errorMessage != null) {
                    Text(errorMessage!!, style = MaterialTheme.typography.bodySmall, color = ErrorRed)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    isVerifying = true
                    errorMessage = null
                    onSubmit(name, password) { err ->
                        isVerifying = false
                        errorMessage = err
                    }
                },
                enabled = !isVerifying && name.trim().length >= 2 && password.isNotBlank(),
                modifier = Modifier.testTag("coadmin_login_submit")
            ) {
                if (isVerifying) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                } else {
                    Text("Login to Admin Panel")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isVerifying) {
                Text("Cancel")
            }
        }
    )
}
