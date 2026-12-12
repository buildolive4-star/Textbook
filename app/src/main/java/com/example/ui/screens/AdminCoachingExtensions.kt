package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminStudentAlert
import com.example.data.model.BlogArticle
import com.example.data.model.CoachingCatalog
import com.example.data.model.QuestionItem
import com.example.data.model.UserProfile
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.EmeraldSecondary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FinzoCharcoal
import com.example.ui.theme.FinzoYellow
import com.example.ui.theme.NavyPrimary
import com.example.util.AdminAiContentService
import com.example.util.ContentShareHelper
import com.google.firebase.Timestamp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// =========================================================================================
// 1. ADMIN STUDENTS DIRECTORY & REAL-TIME INTIMATION ALERTS
// =========================================================================================

@Composable
fun AdminStudentsAndAlertsSection(
    students: List<UserProfile>,
    alerts: List<AdminStudentAlert>,
    onMarkAlertRead: (String) -> Unit,
    onMarkAllAlertsRead: () -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }

    val nowMs = remember(students, alerts) { System.currentTimeMillis() }
    val dayMs = 24L * 60L * 60L * 1000L
    val activeTodayCount = remember(students, nowMs) {
        students.count { s ->
            val ts = s.lastActiveAt ?: s.updatedAt ?: s.createdAt
            ts != null && (nowMs - ts.toDate().time) <= dayMs
        }
    }
    val proCount = remember(students) { students.count { it.planTier != "FREE" } }
    val unreadAlerts = remember(alerts) { alerts.count { !it.readByAdmin } }

    val filteredStudents = remember(students, searchQuery, selectedFilter, nowMs) {
        students.filter { s ->
            val matchesQuery = searchQuery.isBlank() ||
                s.displayName.contains(searchQuery, ignoreCase = true) ||
                s.email.orEmpty().contains(searchQuery, ignoreCase = true) ||
                s.classLevel.contains(searchQuery, ignoreCase = true) ||
                s.board.contains(searchQuery, ignoreCase = true)
            val ts = s.lastActiveAt ?: s.updatedAt ?: s.createdAt
            val isToday = ts != null && (nowMs - ts.toDate().time) <= dayMs
            val matchesFilter = when (selectedFilter) {
                "Active Today" -> isToday
                "Pro" -> s.planTier != "FREE"
                "New" -> s.createdAt != null && (nowMs - s.createdAt.toDate().time) <= (7L * dayMs)
                else -> true
            }
            matchesQuery && matchesFilter
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Executive Student Metrics Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StudentKpiBox("Total Students", "${students.size}", NavyPrimary, Modifier.weight(1f))
            StudentKpiBox("Active Today", "$activeTodayCount", EmeraldSecondary, Modifier.weight(1f))
            StudentKpiBox("New Alerts", "$unreadAlerts", AmberAccent, Modifier.weight(1f))
            StudentKpiBox("Pro Plans", "$proCount", Color(0xFF7C3AED), Modifier.weight(1f))
        }

        // Live Intimation / Activity Feed Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, if (unreadAlerts > 0) FinzoYellow else MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = AmberAccent)
                        Column {
                            Text("Live Student Intimation", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Instant log when any student signs up, logs in, submits a test or asks support",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (unreadAlerts > 0) {
                        TextButton(onClick = onMarkAllAlertsRead) {
                            Icon(Icons.Filled.MarkEmailRead, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Read All", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (alerts.isEmpty()) {
                    Text(
                        text = "No student activity alerts yet. As soon as any student installs and signs in, their real-time intimation will appear right here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    alerts.take(15).forEach { alert ->
                        val badgeColor = when (alert.eventType) {
                            "NEW_STUDENT" -> EmeraldSecondary
                            "EXAM_SUBMITTED" -> NavyPrimary
                            "SUPPORT_QUERY" -> ErrorRed
                            "PLAN_UPGRADE" -> Color(0xFF7C3AED)
                            else -> AmberAccent
                        }
                        val badgeLabel = when (alert.eventType) {
                            "NEW_STUDENT" -> "NEW JOIN"
                            "EXAM_SUBMITTED" -> "MOCK TEST"
                            "SUPPORT_QUERY" -> "SUPPORT"
                            "PLAN_UPGRADE" -> "PRO PLAN"
                            else -> "ACCESSED APP"
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (!alert.readByAdmin) FinzoYellow.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, if (!alert.readByAdmin) FinzoYellow else Color.Transparent),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Surface(shape = CircleShape, color = badgeColor) {
                                            Text(
                                                text = badgeLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = formatRelativeTime(alert.createdAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(alert.summary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    if (alert.studentEmail.isNotBlank()) {
                                        Text(
                                            text = "${alert.studentName} • ${alert.studentEmail}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (!alert.readByAdmin) {
                                    IconButton(onClick = { onMarkAlertRead(alert.id) }) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = "Mark read", tint = EmeraldSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Registered Students Directory Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.People, contentDescription = null, tint = NavyPrimary)
                    Column {
                        Text("Registered Students (${filteredStudents.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Full student records synced live from Firebase",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search student by name, email or course...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admin_student_search")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("All", "Active Today", "New", "Pro")) { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text(filter) }
                        )
                    }
                }

                if (filteredStudents.isEmpty()) {
                    Text(
                        text = "No matching students found.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    filteredStudents.forEach { student ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(FinzoYellow),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = student.displayName.take(1).uppercase().ifBlank { "S" },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = FinzoCharcoal
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = student.displayName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = student.email ?: "Google User",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = if (student.planTier != "FREE") EmeraldSecondary else FinzoCharcoal
                                    ) {
                                        Text(
                                            text = student.planTier,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (student.planTier != "FREE") Color.White else FinzoYellow,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = "${student.board} • ${student.classLevel} • ${student.medium}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Visits: ${student.loginCount.coerceAtLeast(1)} • Study: ${student.studyMinutesTotal}m • Streak: ${student.streakDays}d",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "Last Active: ${formatRelativeTime(student.lastActiveAt ?: student.updatedAt)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldSecondary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Joined: ${formatExactDate(student.createdAt)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (!student.email.isNullOrBlank()) {
                                        OutlinedButton(
                                            onClick = {
                                                try {
                                                    val emailIntent = Intent(
                                                        Intent.ACTION_SENDTO,
                                                        Uri.parse("mailto:${student.email}")
                                                    ).apply {
                                                        putExtra(Intent.EXTRA_SUBJECT, "Hello from Gmsisuccess / Finzo Coaching")
                                                    }
                                                    context.startActivity(emailIntent)
                                                } catch (_: Exception) {
                                                }
                                            },
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Email", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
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

@Composable
private fun StudentKpiBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.30f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

// =========================================================================================
// 2. ADMIN BLOG WRITER, AI DRAFTER & FACEBOOK/WHATSAPP PUBLISHER
// =========================================================================================

@Composable
fun AdminBlogsManagerSection(
    blogs: List<BlogArticle>,
    defaultAuthor: String,
    onPublishBlog: (title: String, category: String, summary: String, content: String, author: String, readMinutes: Int, onDone: () -> Unit) -> Unit,
    onUpdateBlog: (blogId: String, title: String, category: String, summary: String, content: String, author: String, readMinutes: Int, onDone: () -> Unit) -> Unit,
    onDeleteBlog: (blogId: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var editingBlogId by remember { mutableStateOf<String?>(null) }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("CIA") }
    var author by remember(defaultAuthor) { mutableStateOf(defaultAuthor.ifBlank { "Gmsisuccess Faculty" }) }
    var readMinutesText by remember { mutableStateOf("5") }
    var summary by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var aiTopic by remember { mutableStateOf("") }
    var isDraftingAi by remember { mutableStateOf(false) }
    var aiError by remember { mutableStateOf<String?>(null) }

    val starterIds = remember { CoachingCatalog.starterBlogs.map { it.id }.toSet() }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, FinzoYellow.copy(alpha = 0.65f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Article, contentDescription = null, tint = AmberAccent)
                        Text(
                            text = if (editingBlogId != null) "Edit Blog Article" else "Write & Publish New Blog",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (editingBlogId != null) {
                        TextButton(
                            onClick = {
                                editingBlogId = null
                                title = ""
                                summary = ""
                                content = ""
                            }
                        ) {
                            Text("Cancel Edit")
                        }
                    }
                }

                // AI Blog Auto-Draft Helper
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = FinzoYellow.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = AmberAccent, modifier = Modifier.size(18.dp))
                            Text("Auto-Write Blog with AI", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                        OutlinedTextField(
                            value = aiTopic,
                            onValueChange = { aiTopic = it },
                            label = { Text("Enter topic (e.g. CIA Part 1 30-Day Study Plan)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (!aiError.isNullOrBlank()) {
                            Text(aiError!!, style = MaterialTheme.typography.bodySmall, color = ErrorRed)
                        }
                        Button(
                            onClick = {
                                aiError = null
                                isDraftingAi = true
                                scope.launch {
                                    val res = AdminAiContentService.draftBlogArticleWithAi(aiTopic, category)
                                    isDraftingAi = false
                                    res.onSuccess { draft ->
                                        title = draft.title
                                        summary = draft.summary
                                        content = draft.content
                                        readMinutesText = draft.readMinutes.toString()
                                    }.onFailure { err ->
                                        aiError = err.localizedMessage ?: "AI could not draft blog right now."
                                    }
                                }
                            },
                            enabled = !isDraftingAi && aiTopic.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FinzoCharcoal, contentColor = FinzoYellow),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isDraftingAi) {
                                CircularProgressIndicator(color = FinzoYellow, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Writing Blog with Gemini AI...")
                            } else {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Generate Blog Draft with AI", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Category Chips
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("CIA", "CS", "CMA", "Exam Tips")) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Blog Title") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admin_blog_title_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = author,
                        onValueChange = { author = it },
                        label = { Text("Author Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(2f)
                    )
                    OutlinedTextField(
                        value = readMinutesText,
                        onValueChange = { readMinutesText = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text("Min") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it },
                    label = { Text("Short Summary (shown in list & Facebook preview)") },
                    minLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admin_blog_summary_input")
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Full Blog Article Content") },
                    minLines = 6,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admin_blog_content_input")
                )

                Button(
                    onClick = {
                        val mins = readMinutesText.toIntOrNull()?.coerceIn(1, 60) ?: 5
                        val editId = editingBlogId
                        val onSuccessReset = {
                            editingBlogId = null
                            title = ""
                            summary = ""
                            content = ""
                            aiTopic = ""
                        }
                        if (editId != null) {
                            onUpdateBlog(editId, title, category, summary, content, author, mins, onSuccessReset)
                        } else {
                            onPublishBlog(title, category, summary, content, author, mins, onSuccessReset)
                        }
                    },
                    enabled = title.trim().length >= 3 && summary.trim().length >= 5 && content.trim().length >= 20,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = FinzoYellow, contentColor = FinzoCharcoal),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_publish_blog_button")
                ) {
                    Icon(Icons.Filled.Publish, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (editingBlogId != null) "Save Blog Changes" else "Publish Blog to Finzo App",
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        // Published Blogs List with 1-Tap Facebook & WhatsApp Link Share
        Text(
            text = "Published Blogs (${blogs.size}) — Tap Facebook to Post Link",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        blogs.forEach { blog ->
            val isCloudBlog = blog.id !in starterIds
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(shape = CircleShape, color = FinzoYellow.copy(alpha = 0.25f)) {
                            Text(
                                text = "${blog.category} • ${blog.readMinutes} min",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = FinzoCharcoal,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (isCloudBlog) {
                            Row {
                                IconButton(
                                    onClick = {
                                        editingBlogId = blog.id
                                        title = blog.title
                                        category = blog.category
                                        author = blog.author
                                        readMinutesText = blog.readMinutes.toString()
                                        summary = blog.summary
                                        content = blog.content
                                    }
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit blog", tint = NavyPrimary)
                                }
                                IconButton(onClick = { onDeleteBlog(blog.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete blog", tint = ErrorRed)
                                }
                            }
                        }
                    }

                    Text(blog.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = blog.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                ContentShareHelper.shareBlogToFacebook(
                                    context = context,
                                    blogId = blog.id,
                                    title = blog.title,
                                    category = blog.category,
                                    summary = blog.summary,
                                    contentPreview = blog.content
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1877F2), contentColor = Color.White),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Post on Facebook", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                ContentShareHelper.shareBlogToWhatsApp(
                                    context = context,
                                    blogId = blog.id,
                                    title = blog.title,
                                    category = blog.category,
                                    summary = blog.summary,
                                    contentPreview = blog.content
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("WhatsApp", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================================
// 3. AI WORD (.docx) / TEXT BULK MCQ MOCK TEST IMPORTER
// =========================================================================================

@Composable
fun AdminWordMcqImporterCard(
    subjects: List<String>,
    onPublishFullAssessment: (
        title: String,
        subject: String,
        classLevel: String,
        mode: String,
        category: String,
        durationMinutes: Int,
        instructions: String,
        questions: List<QuestionItem>,
        onDone: () -> Unit
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var uploadedFileName by remember { mutableStateOf<String?>(null) }
    var rawMcqText by remember { mutableStateOf("") }
    var testTitle by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("CIA Part 1") }
    var category by remember { mutableStateOf("CIA Part 1") }
    var durationText by remember { mutableStateOf("30") }
    var isExtracting by remember { mutableStateOf(false) }
    var extractError by remember { mutableStateOf<String?>(null) }
    var extractedQuestions by remember { mutableStateOf<List<QuestionItem>>(emptyList()) }

    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            extractError = null
            scope.launch {
                val res = AdminAiContentService.extractTextFromDocumentUri(context, uri)
                res.onSuccess { doc ->
                    uploadedFileName = doc.displayName
                    rawMcqText = doc.extractedText
                    if (testTitle.isBlank()) {
                        testTitle = doc.displayName.substringBeforeLast(".").replace("_", " ").take(90)
                    }
                }.onFailure { err ->
                    extractError = err.localizedMessage ?: "Unable to read selected file."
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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(FinzoYellow),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = FinzoCharcoal)
                }
                Column {
                    Text(
                        text = "AI Word (.docx) → Mock Test Importer",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Upload Word file or paste MCQs — Gemini AI extracts all questions, options & answers automatically (no manual typing!)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Step 1: Upload .docx / .txt Button
            OutlinedButton(
                onClick = {
                    docPicker.launch(
                        arrayOf(
                            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                            "text/plain",
                            "application/msword",
                            "*/*"
                        )
                    )
                },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, NavyPrimary),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("upload_word_mcq_button")
            ) {
                Icon(Icons.Filled.UploadFile, contentDescription = null, tint = NavyPrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (uploadedFileName != null) "Uploaded: $uploadedFileName (Tap to change)"
                    else "Select Word (.docx) or Text (.txt) File",
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            OutlinedTextField(
                value = rawMcqText,
                onValueChange = { rawMcqText = it },
                label = { Text("Word File Text / Or Paste Your MCQs Here") },
                placeholder = { Text("Q1. To preserve independence, CAE reports functionally to...\nA) CFO\nB) The Board\nC) COO\nD) External Auditor\nAns: B") },
                minLines = 4,
                maxLines = 8,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("raw_mcq_paste_input")
            )

            // Track/Category selection
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val trackChoices = (listOf("CIA Part 1", "CIA Part 2", "Full Mock", "Chapter-wise", "CMA", "CS") + subjects).distinct().take(10)
                items(trackChoices) { choice ->
                    FilterChip(
                        selected = subject == choice,
                        onClick = {
                            subject = choice
                            category = choice
                        },
                        label = { Text(choice) }
                    )
                }
            }

            if (!extractError.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ErrorRed.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = extractError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = ErrorRed,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Button(
                onClick = {
                    extractError = null
                    isExtracting = true
                    scope.launch {
                        val res = AdminAiContentService.extractMcqsFromRawText(rawMcqText, subject)
                        isExtracting = false
                        res.onSuccess { list ->
                            extractedQuestions = list
                        }.onFailure { err ->
                            extractError = err.localizedMessage ?: "AI extraction failed. Please check the text and retry."
                        }
                    }
                },
                enabled = !isExtracting && rawMcqText.trim().length >= 15,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = FinzoCharcoal, contentColor = FinzoYellow),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("ai_extract_mcq_button")
            ) {
                if (isExtracting) {
                    CircularProgressIndicator(color = FinzoYellow, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Gemini AI is extracting MCQs...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Auto-Extract MCQs with AI", fontWeight = FontWeight.ExtraBold)
                }
            }

            // Step 2: Preview Extracted MCQs & Publish as Live Virtual Mock Exam
            if (extractedQuestions.isNotEmpty()) {
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "✓ ${extractedQuestions.size} MCQs Ready to Publish",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = EmeraldSecondary
                    )
                    TextButton(onClick = { extractedQuestions = emptyList() }) {
                        Text("Clear")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = testTitle,
                        onValueChange = { testTitle = it },
                        label = { Text("Mock Test Title") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(2f)
                    )
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text("Mins") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                extractedQuestions.forEachIndexed { idx, q ->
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
                                    text = "Q${idx + 1} • ${q.type} • ${q.topic}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AmberAccent
                                )
                                IconButton(
                                    onClick = {
                                        extractedQuestions = extractedQuestions.filterIndexed { i, _ -> i != idx }
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Remove question", tint = ErrorRed, modifier = Modifier.size(16.dp))
                                }
                            }
                            if (q.casePassage.isNotBlank()) {
                                Text(
                                    text = q.casePassage,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NavyPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(q.prompt, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            q.options.forEachIndexed { optIdx, opt ->
                                val isAns = optIdx == q.correctIndex.toInt()
                                Text(
                                    text = "${('A' + optIdx)}) $opt" + if (isAns) "  ✓" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isAns) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isAns) EmeraldSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        val finalTitle = testTitle.trim().ifBlank { "$subject Mock Test (${extractedQuestions.size} Qs)" }
                        val mins = durationText.toIntOrNull()?.coerceIn(1, 180) ?: 30
                        onPublishFullAssessment(
                            finalTitle,
                            subject,
                            "Professional",
                            "EXAM",
                            category,
                            mins,
                            "Timed Virtual Mock Exam imported from Gmsisuccess Word question bank. Auto-submits when timer ends with full Topic-wise & Time Evaluation Report.",
                            extractedQuestions
                        ) {
                            extractedQuestions = emptyList()
                            rawMcqText = ""
                            uploadedFileName = null
                            testTitle = ""
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = FinzoYellow, contentColor = FinzoCharcoal),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("publish_imported_mcq_test_button")
                ) {
                    Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Publish ${extractedQuestions.size}-Question Mock Test Live", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

private fun formatRelativeTime(ts: Timestamp?): String {
    if (ts == null) return "Recently"
    val diffSec = ((System.currentTimeMillis() - ts.toDate().time) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60 -> "Just now"
        diffSec < 3600 -> "${diffSec / 60}m ago"
        diffSec < 86400 -> "${diffSec / 3600}h ago"
        diffSec < 7 * 86400 -> "${diffSec / 86400}d ago"
        else -> formatExactDate(ts)
    }
}

private fun formatExactDate(ts: Timestamp?): String {
    if (ts == null) return "—"
    return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(ts.toDate().time))
}
