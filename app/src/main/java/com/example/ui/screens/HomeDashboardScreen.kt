package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.firebase.CoAdminSecurity
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.School
import com.example.data.model.Announcement
import com.example.data.model.BlogArticle
import com.example.data.model.CoachingCatalog
import com.example.data.model.LiveClass
import com.example.data.model.QuizAttempt
import com.example.data.model.ReadingProgress
import com.example.data.model.StudyMaterial
import com.example.data.model.Textbook
import com.example.data.model.UserProfile
import com.example.ui.components.AutoRotatingHeroBannerCarousel
import com.example.ui.components.HomeFeaturedLectureCarousel
import com.example.ui.components.HomeFeaturedLiveZoomCarousel
import com.example.ui.components.InAppFullscreenVideoDialog
import com.example.ui.components.InAppZoomMeetingDialog
import com.example.ui.components.MetricPillCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SponsoredAdBannerCard
import com.example.ui.components.TextbookCoverCard
import com.example.ui.components.WeeklyActivityChart
import com.example.ui.i18n.LanguagePillChip
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSecondary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FinzoAmberText
import com.example.ui.theme.FinzoCharcoal
import com.example.ui.theme.FinzoYellow
import com.example.ui.theme.FinzoYellowBright
import com.example.ui.theme.FinzoYellowDeep
import com.example.ui.theme.NavyDark
import com.example.ui.theme.NavyLight
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SubjectEnglishColor
import com.example.ui.theme.SubjectHindiColor
import com.example.ui.theme.SubjectScienceColor
import com.example.ui.theme.VividCoral

@Composable
fun HomeDashboardScreen(
    profile: UserProfile?,
    textbooks: List<Textbook>,
    liveClasses: List<LiveClass>,
    studyMaterials: List<StudyMaterial>,
    readingProgressList: List<ReadingProgress>,
    quizAttempts: List<QuizAttempt>,
    announcements: List<Announcement>,
    blogs: List<BlogArticle> = CoachingCatalog.starterBlogs,
    isDarkMode: Boolean,
    onOpenLanguagePicker: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onSecretAdminTrigger: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenBook: (String) -> Unit,
    onContinueReading: (bookId: String, chapterId: String) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenAiTeacher: () -> Unit,
    onOpenPractice: () -> Unit,
    onOpenNotesAndVideos: (initialTab: Int) -> Unit,
    onOpenPlannerAndProgress: () -> Unit,
    onOpenBlog: (blogId: String?) -> Unit = {},
    onOpenConnectHub: () -> Unit = {},
    onOpenSubscriptions: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val currentLanguage = LocalAppLanguage.current
    val context = LocalContext.current
    val isPaidUser = (profile?.planTier ?: "FREE") != "FREE"
    var adminTapCount by remember { mutableIntStateOf(0) }
    var lastTapTimeMs by remember { mutableLongStateOf(0L) }
    var activeZoomLiveClass by remember { mutableStateOf<LiveClass?>(null) }
    var activeFeaturedLecture by remember { mutableStateOf<StudyMaterial?>(null) }

    val progressByBook = readingProgressList.associateBy { it.bookId }
    val continueProgress = readingProgressList.firstOrNull()
    val fallbackBook = textbooks.firstOrNull()
    val featuredHomeLiveClasses = remember(liveClasses) {
        liveClasses.filter { it.showOnHome }
    }
    val featuredHomeLectures = remember(studyMaterials) {
        studyMaterials.filter { it.category == "Video Lecture" && it.showOnHome && CoAdminSecurity.isValidHttpsUrl(it.videoUrl) }
    }
    val featuredLiveClass = if (featuredHomeLiveClasses.isEmpty()) {
        liveClasses.firstOrNull { it.isLiveNow } ?: liveClasses.firstOrNull()
    } else null

    val studentName = profile?.displayName?.substringBefore(" ") ?: "Scholar"
    val completedChaptersTotal = readingProgressList.sumOf { it.completedChapters.size }
    val studyHours = ((profile?.studyMinutesTotal ?: 0L) / 60.0)
    val studyHoursLabel = if (studyHours < 1.0) "${profile?.studyMinutesTotal ?: 0}m" else String.format("%.1fh", studyHours)
    val avgQuizScore = if (quizAttempts.isEmpty()) 0 else quizAttempts.map { it.scorePercent }.average().toInt()

    val weakTopic = quizAttempts.firstOrNull { it.weakTopics.isNotEmpty() }?.weakTopics?.firstOrNull()
    val recommendedText = if (weakTopic != null) {
        "Revise \"$weakTopic\" with AI Teacher to boost your next exam score."
    } else if (continueProgress != null) {
        "Complete ${continueProgress.lastChapterTitle} in ${continueProgress.bookTitle} to keep your streak alive."
    } else {
        "Open your first textbook chapter and tap 'Explain This Paragraph' to try your AI Teacher."
    }

    val pulseTransition = rememberInfiniteTransition(label = "live_pulse")
    val livePulseAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "live_dot_alpha"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 1. Elevated Editorial Header + 5-Tap Secret Admin Brand Icon
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.2.dp, FinzoYellow.copy(alpha = 0.55f)),
                shadowElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    FinzoYellow.copy(alpha = 0.24f),
                                    FinzoYellowBright.copy(alpha = 0.08f),
                                    FinzoYellow.copy(alpha = 0.14f)
                                )
                            )
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Top Finzo Icon & "FINZO" Brand Wordmark — 5 taps opens Admin Login / Panel
                    val handleSecretAdminTap = {
                        val now = System.currentTimeMillis()
                        adminTapCount = if (now - lastTapTimeMs <= 2500L) adminTapCount + 1 else 1
                        lastTapTimeMs = now
                        if (adminTapCount >= 5) {
                            adminTapCount = 0
                            onSecretAdminTrigger()
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(11.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = handleSecretAdminTap
                            )
                            .testTag("home_textbook_icon_secret_trigger")
                    ) {
                        Surface(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(15.dp)),
                            shape = RoundedCornerShape(15.dp),
                            border = BorderStroke(1.5.dp, FinzoCharcoal.copy(alpha = 0.18f)),
                            shadowElevation = 4.dp,
                            color = FinzoYellow
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.app_icon_finzo),
                                contentDescription = "Finzo Logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.ExtraBold)) {
                                        append("FIN")
                                    }
                                    withStyle(SpanStyle(color = if (isDarkMode) FinzoYellow else FinzoAmberText, fontWeight = FontWeight.ExtraBold)) {
                                        append("ZO")
                                    }
                                },
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${strings.hiGreeting}, $studentName • ${profile?.classLevel ?: "Class 10"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Icon(
                                    imageVector = Icons.Filled.LocalFireDepartment,
                                    contentDescription = "Streak",
                                    tint = AmberAccent,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "${profile?.streakDays ?: 1}d",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AmberAccent,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        LanguagePillChip(
                            currentLanguage = currentLanguage,
                            onClick = onOpenLanguagePicker
                        )
                        IconButton(
                            onClick = onToggleDarkMode,
                            modifier = Modifier.size(40.dp).testTag("toggle_theme_button")
                        ) {
                            Icon(
                                imageVector = if (isDarkMode) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                contentDescription = "Toggle Light or Dark Mode",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier.size(40.dp).testTag("notifications_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (announcements.isNotEmpty()) {
                                        Badge(containerColor = VividCoral) {
                                            Text("${announcements.size}", color = Color.White)
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Notifications,
                                    contentDescription = "Announcements & Notifications",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 1A. Coaching Quick Access Pill Strip (Courses, Mock Tests, Videos, Blog, AI Tutor, Connect & Map)
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().testTag("home_quick_access_strip")
            ) {
                item {
                    HomeQuickChip("Courses", Icons.Filled.School, FinzoYellow, FinzoCharcoal, onOpenLibrary)
                }
                item {
                    HomeQuickChip("Mock Tests", Icons.Filled.Quiz, EmeraldSecondary, Color.White, onOpenPractice)
                }
                item {
                    HomeQuickChip("Videos", Icons.Filled.PlayCircle, Color(0xFFDC2626), Color.White) { onOpenNotesAndVideos(1) }
                }
                item {
                    HomeQuickChip("Blog", Icons.Filled.Article, NavyPrimary, Color.White) { onOpenBlog(null) }
                }
                item {
                    HomeQuickChip("AI Tutor", Icons.Filled.AutoAwesome, RoyalPurple, Color.White, onOpenAiTeacher)
                }
                item {
                    HomeQuickChip("Connect & Map", Icons.Filled.LocationOn, Color(0xFF0A66C2), Color.White, onOpenConnectHub)
                }
            }
        }

        // 1A-2. New Batch Spotlight Banner (CIA Part 1 & Part 2)
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = FinzoCharcoal),
                border = BorderStroke(1.2.dp, FinzoYellow),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenLibrary)
                    .testTag("home_new_batch_banner")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Surface(shape = CircleShape, color = FinzoYellow) {
                            Text(
                                text = "NEW BATCH 2026 LIVE",
                                style = MaterialTheme.typography.labelSmall,
                                color = FinzoCharcoal,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = "CIA Part 1 & Part 2 Fast-Track",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "YouTube HD Lectures • Virtual Mock Tests • PDF Reports",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFDE68A)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = FinzoYellow,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open Courses", tint = FinzoCharcoal)
                        }
                    }
                }
            }
        }

        // 1B. Upper 16:9 Slot: Admin-Pinned Zoom Live Classes Carousel (replaces default hero banner when active)
        if (featuredHomeLiveClasses.isNotEmpty()) {
            item {
                HomeFeaturedLiveZoomCarousel(
                    featuredLiveClasses = featuredHomeLiveClasses,
                    onJoinLiveClass = { live ->
                        if (CoAdminSecurity.isValidHttpsUrl(live.zoomLink)) {
                            activeZoomLiveClass = live
                        } else {
                            onOpenNotesAndVideos(0)
                        }
                    }
                )
            }
        } else {
            item {
                AutoRotatingHeroBannerCarousel(
                    isPaidUser = isPaidUser,
                    liveClassCount = liveClasses.count { it.isLiveNow },
                    onOpenLiveClasses = { onOpenNotesAndVideos(0) },
                    onOpenTestSeries = onOpenPractice,
                    onOpenAiTeacher = onOpenAiTeacher,
                    onOpenPdfNotes = { onOpenNotesAndVideos(2) },
                    onOpenProPlans = onOpenSubscriptions
                )
            }
        }

        // 2. Fallback Live Zoom Class Spotlight Banner (when none pinned to 16:9 Home carousel)
        if (featuredLiveClass != null) {
            item {
                val isLive = featuredLiveClass.isLiveNow
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        width = if (isLive) 1.5.dp else 1.dp,
                        color = if (isLive) ErrorRed.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_live_zoom_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    if (isLive) listOf(ErrorRed.copy(alpha = 0.12f), VividCoral.copy(alpha = 0.04f))
                                    else listOf(NavyPrimary.copy(alpha = 0.08f), Color.Transparent)
                                )
                            )
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val hasLiveThumb = CoAdminSecurity.isValidHttpsUrl(featuredLiveClass.thumbnailUrl)
                        Box(
                            modifier = Modifier
                                .size(if (hasLiveThumb) 56.dp else 48.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(
                                    Brush.linearGradient(
                                        if (isLive) listOf(ErrorRed, VividCoral)
                                        else listOf(NavyPrimary, NavyLight)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (hasLiveThumb) {
                                AsyncImage(
                                    model = featuredLiveClass.thumbnailUrl,
                                    contentDescription = featuredLiveClass.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(Icons.Filled.Videocam, contentDescription = "Live Zoom Class", tint = Color.White)
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isLive) ErrorRed else AmberAccent
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (isLive) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .alpha(livePulseAlpha)
                                                    .clip(CircleShape)
                                                    .background(Color.White)
                                            )
                                        }
                                        Text(
                                            text = if (isLive) strings.liveOnZoom else strings.upcomingZoom,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Text(
                                    text = featuredLiveClass.scheduleLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = featuredLiveClass.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${featuredLiveClass.subject} • ${featuredLiveClass.teacherName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = {
                                if (CoAdminSecurity.isValidHttpsUrl(featuredLiveClass.zoomLink)) {
                                    activeZoomLiveClass = featuredLiveClass
                                } else {
                                    onOpenNotesAndVideos(0)
                                }
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isLive) ErrorRed else NavyPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(strings.join, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 3. Lower 16:9 Slot: Admin-Pinned Video Lectures Carousel (replaces Continue Learning card when active)
        if (featuredHomeLectures.isNotEmpty()) {
            item {
                HomeFeaturedLectureCarousel(
                    featuredLectures = featuredHomeLectures,
                    onWatchLecture = { lecture ->
                        activeFeaturedLecture = lecture
                    }
                )
            }
        } else {
            // Flagship Cosmic "Continue Learning" Hero Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("continue_learning_card"),
                    shape = RoundedCornerShape(26.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    NavyDark,
                                    NavyPrimary,
                                    Color(0xFF4F46E5),
                                    Color(0xFF0E7490)
                                )
                            )
                        )
                ) {
                    // Decorative Ambient Glow Orbs & Subtle Grid Accent
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(ElectricCyan.copy(alpha = 0.32f), Color.Transparent),
                                center = Offset(size.width * 0.92f, size.height * 0.14f),
                                radius = size.width * 0.45f
                            ),
                            radius = size.width * 0.45f,
                            center = Offset(size.width * 0.92f, size.height * 0.14f)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(RoyalPurple.copy(alpha = 0.35f), Color.Transparent),
                                center = Offset(size.width * 0.1f, size.height * 0.95f),
                                radius = size.width * 0.4f
                            ),
                            radius = size.width * 0.4f,
                            center = Offset(size.width * 0.1f, size.height * 0.95f)
                        )
                        // Geometric ring
                        drawCircle(
                            color = Color.White.copy(alpha = 0.08f),
                            radius = 58.dp.toPx(),
                            center = Offset(size.width - 34.dp.toPx(), 34.dp.toPx()),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(EmeraldSecondary)
                                    )
                                    Text(
                                        text = strings.continueLearning,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = AmberAccent.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = "${continueProgress?.progressPercent ?: 0}% ${strings.completeSuffix}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFDE68A),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = continueProgress?.bookTitle ?: fallbackBook?.title ?: "Mathematics — Class 10",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (continueProgress != null) {
                                    "Ch. ${continueProgress.lastChapterNumber}: ${continueProgress.lastChapterTitle}"
                                } else {
                                    "Start Chapter 1 • Real Numbers & Prime Proofs"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.84f)
                            )
                        }

                        LinearProgressIndicator(
                            progress = { ((continueProgress?.progressPercent ?: 8L) / 100f).coerceIn(0.06f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape),
                            color = EmeraldSecondary,
                            trackColor = Color.White.copy(alpha = 0.22f),
                            strokeCap = StrokeCap.Round
                        )

                        Button(
                            onClick = {
                                if (continueProgress != null) {
                                    onContinueReading(continueProgress.bookId, continueProgress.lastChapterId)
                                } else if (fallbackBook != null) {
                                    onOpenBook(fallbackBook.id)
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = NavyDark
                            ),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                            modifier = Modifier.testTag("continue_reading_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (continueProgress != null) strings.continueReading else strings.startReading,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
            }
        }

        // 4. My Textbooks Hardcover Shelf
        item {
            SectionHeader(
                title = strings.myTextbooks,
                actionLabel = strings.allBooks,
                onActionClick = onOpenLibrary
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(textbooks.take(6), key = { it.id }) { book ->
                    val pct = (progressByBook[book.id]?.progressPercent ?: 0L).toInt()
                    TextbookCoverCard(
                        book = book,
                        progressPercent = pct,
                        onClick = { onOpenBook(book.id) },
                        modifier = Modifier.width(178.dp)
                    )
                }
            }
        }

        // 5. Vibrant Bento Learning Tools Grid
        item {
            SectionHeader(title = strings.learningTools)
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BentoLearningTile(
                        icon = Icons.Filled.AutoAwesome,
                        title = strings.aiTeacher,
                        subtitle = strings.aiTeacherSubtitle,
                        gradient = listOf(NavyPrimary, RoyalPurple),
                        onClick = onOpenAiTeacher,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tool_ai_teacher")
                    )
                    BentoLearningTile(
                        icon = Icons.Filled.Quiz,
                        title = strings.dailyQuiz,
                        subtitle = strings.dailyQuizSubtitle,
                        gradient = listOf(EmeraldSecondary, ElectricCyan),
                        onClick = onOpenPractice,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tool_daily_quiz")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BentoLearningTile(
                        icon = Icons.Filled.Videocam,
                        title = strings.liveClasses,
                        subtitle = if (liveClasses.isNotEmpty()) "${liveClasses.size} Zoom Live" else "Zoom Sessions",
                        gradient = listOf(ErrorRed, VividCoral),
                        onClick = { onOpenNotesAndVideos(0) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tool_live_classes")
                    )
                    BentoLearningTile(
                        icon = Icons.Filled.PlayCircle,
                        title = strings.videoLectures,
                        subtitle = "Cloudinary HD",
                        gradient = listOf(SubjectHindiColor, AmberAccent),
                        onClick = { onOpenNotesAndVideos(1) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tool_video_lectures")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BentoLearningTile(
                        icon = Icons.Filled.Description,
                        title = strings.notesAndPyqs,
                        subtitle = "PDFs & PYQs",
                        gradient = listOf(SubjectEnglishColor, NavyLight),
                        onClick = { onOpenNotesAndVideos(2) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tool_notes_pyq")
                    )
                    BentoLearningTile(
                        icon = Icons.Filled.CalendarMonth,
                        title = strings.studyPlanner,
                        subtitle = strings.studyPlannerSubtitle,
                        gradient = listOf(SubjectScienceColor, EmeraldSecondary),
                        onClick = onOpenPlannerAndProgress,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tool_study_planner")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BentoLearningTile(
                        icon = Icons.Filled.Article,
                        title = "Coaching Blog",
                        subtitle = "CIA, CS, CMA Tips",
                        gradient = listOf(FinzoCharcoal, Color(0xFF854D0E)),
                        onClick = { onOpenBlog(null) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tool_coaching_blog")
                    )
                    BentoLearningTile(
                        icon = Icons.Filled.LocationOn,
                        title = "Connect & Map",
                        subtitle = "Social • Call • Map",
                        gradient = listOf(Color(0xFF0A66C2), ElectricCyan),
                        onClick = onOpenConnectHub,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tool_connect_hub")
                    )
                }
            }
        }

        // 5B. Latest Coaching Blog Articles Preview
        if (blogs.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Latest Coaching Blog",
                    actionLabel = "All Articles",
                    onActionClick = { onOpenBlog(null) }
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(blogs.take(4), key = { it.id }) { article ->
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
                            modifier = Modifier
                                .width(248.dp)
                                .clickable { onOpenBlog(article.id) }
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(shape = CircleShape, color = FinzoYellow.copy(alpha = 0.24f)) {
                                    Text(
                                        text = "${article.category} • ${article.readMinutes} min",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FinzoCharcoal,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = article.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = article.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Performance Snapshot & Gradient Weekly Activity
        item {
            SectionHeader(
                title = strings.yourPerformance,
                actionLabel = strings.fullReport,
                onActionClick = onOpenPlannerAndProgress
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricPillCard(
                    icon = Icons.Filled.Schedule,
                    label = strings.studyTime,
                    value = studyHoursLabel,
                    accent = NavyPrimary,
                    modifier = Modifier.weight(1f)
                )
                MetricPillCard(
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    label = strings.avgQuiz,
                    value = if (quizAttempts.isEmpty()) "—" else "$avgQuizScore%",
                    accent = EmeraldSecondary,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = strings.weeklyActivity,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "$completedChaptersTotal chapters completed • ${quizAttempts.size} tests taken",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val baseToday = ((profile?.studyMinutesTotal ?: 20L).toInt().coerceAtLeast(15)).coerceAtMost(90)
                    WeeklyActivityChart(
                        dailyMinutes = listOf(20, 35, 25, 40, 30, 45, baseToday)
                    )

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = EmeraldSecondary.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, EmeraldSecondary.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenAiTeacher)
                    ) {
                        Row(
                            modifier = Modifier.padding(13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(EmeraldSecondary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = "Recommendation",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = recommendedText,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Filled.ChevronRight,
                                contentDescription = null,
                                tint = EmeraldSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Sponsored Ad Slot (shown ONLY to Free users; completely hidden for Paid users)
        if (!isPaidUser) {
            item {
                SponsoredAdBannerCard(
                    isPaidUser = false,
                    onUpgradeClick = onOpenSubscriptions
                )
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }

    // In-App Zoom Live Classroom triggered directly from Home Live Spotlight / 16:9 Carousel
    activeZoomLiveClass?.let { liveClass ->
        InAppZoomMeetingDialog(
            liveClass = liveClass,
            studentName = profile?.displayName ?: "Student",
            onDismiss = { activeZoomLiveClass = null }
        )
    }

    // In-App Media3 ExoPlayer triggered directly from Home 16:9 Featured Lecture Carousel
    activeFeaturedLecture?.let { lecture ->
        InAppFullscreenVideoDialog(
            title = lecture.title,
            subtitle = "${lecture.subject} • ${lecture.classLevel}",
            videoUrl = lecture.videoUrl,
            onDismiss = { activeFeaturedLecture = null }
        )
    }
}

@Composable
private fun BentoLearningTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    gradient: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val leadColor = gradient.first()
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, leadColor.copy(alpha = 0.22f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(leadColor.copy(alpha = 0.08f), Color.Transparent)
                    )
                )
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(gradient)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeQuickChip(
    label: String,
    icon: ImageVector,
    bgColor: Color,
    contentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = bgColor,
        shadowElevation = 2.dp,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

