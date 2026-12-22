package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Shop
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import android.content.Intent
import android.net.Uri
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import com.example.data.model.CurriculumCatalog
import com.example.data.model.OrderReceipt
import com.example.data.model.PersonalNote
import com.example.data.model.QuizAttempt
import com.example.data.model.SavedMaterial
import com.example.data.model.UserProfile
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.EmeraldSecondary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FinzoCharcoal
import com.example.ui.theme.FinzoYellow
import com.example.ui.theme.NavyDark
import com.example.ui.theme.NavyPrimary

private enum class ProfileSubPage { MAIN, SUBSCRIPTIONS, SAVED_AND_NOTES, ORDERS }

@Composable
fun ProfileAndManagementScreen(
    profile: UserProfile?,
    personalNotes: List<PersonalNote>,
    savedMaterials: List<SavedMaterial>,
    quizAttempts: List<QuizAttempt> = emptyList(),
    orders: List<OrderReceipt> = emptyList(),
    isDarkMode: Boolean,
    notificationsEnabled: Boolean = true,
    hasAdminAccess: Boolean,
    isMainAdmin: Boolean,
    onOpenLanguagePicker: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onToggleNotifications: (Boolean) -> Unit = {},
    onEditPreferences: () -> Unit,
    onOpenPlannerAndProgress: () -> Unit,
    onOpenMockTests: () -> Unit = {},
    onOpenConnectHub: () -> Unit = {},
    onOpenNotifications: () -> Unit,
    onSelectPlan: (tierId: String) -> Unit,
    onUpdateProfileDetails: (displayName: String, photoUrl: String?) -> Unit = { _, _ -> },
    onSubmitFeedback: (rating: Int, comment: String) -> Unit = { _, _ -> },
    onDeleteAccount: () -> Unit = {},
    onDeleteNote: (noteId: String) -> Unit,
    onSignOut: () -> Unit,
    openSubscriptionsSignal: Int = 0
) {
    val strings = LocalAppStrings.current
    val currentLanguage = LocalAppLanguage.current
    val context = LocalContext.current
    var subPage by remember { mutableStateOf(ProfileSubPage.MAIN) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showRateDialog by remember { mutableStateOf(false) }
    var infoDialogType by remember { mutableStateOf<ProfileInfoDialogType?>(null) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }

    LaunchedEffect(openSubscriptionsSignal) {
        if (openSubscriptionsSignal > 0) {
            subPage = ProfileSubPage.SUBSCRIPTIONS
        }
    }

    BackHandler(enabled = subPage != ProfileSubPage.MAIN) {
        subPage = ProfileSubPage.MAIN
    }

    when (subPage) {
        ProfileSubPage.MAIN -> {
            val name = profile?.displayName ?: "Student"
            val email = profile?.email ?: ""
            val currentTier = profile?.planTier ?: "FREE"

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Profile Identity Header
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.linearGradient(listOf(NavyDark, NavyPrimary)))
                                .padding(20.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(62.dp)
                                        .clip(CircleShape)
                                        .background(FinzoYellow)
                                        .clickable { showEditProfileDialog = true },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!profile?.photoUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = profile?.photoUrl,
                                            contentDescription = "Profile photo",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Text(
                                            text = name.take(1).uppercase(),
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = FinzoCharcoal,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (email.isNotBlank()) {
                                        Text(
                                            text = email,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.78f)
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Surface(shape = RoundedCornerShape(8.dp), color = Color.White.copy(alpha = 0.16f)) {
                                            Text(
                                                text = "${profile?.classLevel ?: "Class 10"} • ${profile?.board ?: "CBSE"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (currentTier == "FREE") EmeraldSecondary else AmberAccent
                                        ) {
                                            Text(
                                                text = if (currentTier == "FREE") "FREE" else "${currentTier.replace("_", " ")} • PRO",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = { showEditProfileDialog = true },
                                    modifier = Modifier.testTag("edit_profile_button")
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit Profile", tint = FinzoYellow)
                                }
                            }
                        }
                    }
                }

                // My Tests, My Reports & My Progress Summary
                item {
                    MyTestsAndProgressSummaryCard(
                        attempts = quizAttempts,
                        onOpenMockTests = onOpenMockTests,
                        onOpenProgressReport = onOpenPlannerAndProgress
                    )
                }

                // Menu Cards
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            ProfileRowItem(
                                icon = Icons.Filled.Translate,
                                title = strings.appLanguageLabel,
                                subtitle = "${currentLanguage.nativeName} • ${currentLanguage.englishName}",
                                accent = EmeraldSecondary,
                                onClick = onOpenLanguagePicker
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            ProfileRowItem(
                                icon = Icons.Filled.School,
                                title = "My Details & Course",
                                subtitle = buildString {
                                    if (!profile?.phoneNumber.isNullOrBlank()) {
                                        append(profile?.phoneNumber)
                                        append(" • ")
                                    }
                                    if (!profile?.city.isNullOrBlank()) {
                                        append(profile?.city)
                                        append(" • ")
                                    }
                                    append("${profile?.classLevel ?: "Class 10"} • ${profile?.board ?: "CBSE"}")
                                },
                                accent = NavyPrimary,
                                onClick = onEditPreferences
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            ProfileRowItem(
                                icon = Icons.Filled.CalendarMonth,
                                title = "${strings.studyPlanner} & ${strings.progressReport}",
                                subtitle = strings.studyPlannerSubtitle,
                                accent = EmeraldSecondary,
                                onClick = onOpenPlannerAndProgress
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            ProfileRowItem(
                                icon = Icons.Filled.Bookmark,
                                title = strings.savedAndNotes,
                                subtitle = "${savedMaterials.size} saved • ${personalNotes.size} notes",
                                accent = AmberAccent,
                                onClick = { subPage = ProfileSubPage.SAVED_AND_NOTES }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            ProfileRowItem(
                                icon = Icons.Filled.WorkspacePremium,
                                title = strings.subscriptionPlans,
                                subtitle = "Monthly ₹99 • Quarterly ₹249 • Yearly ₹799",
                                accent = Color(0xFFD97706),
                                onClick = { subPage = ProfileSubPage.SUBSCRIPTIONS }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            ProfileRowItem(
                                icon = Icons.Filled.ReceiptLong,
                                title = "Orders & Invoices",
                                subtitle = "${orders.size} receipts • Download PDF invoices",
                                accent = EmeraldSecondary,
                                onClick = { subPage = ProfileSubPage.ORDERS }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            ProfileRowItem(
                                icon = Icons.Filled.Public,
                                title = "Connect, Map & Support",
                                subtitle = "Social Media • Goregaon West Map • FAQ & Help",
                                accent = Color(0xFF0A66C2),
                                onClick = onOpenConnectHub
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            ProfileRowItem(
                                icon = Icons.Filled.Notifications,
                                title = strings.announcements,
                                subtitle = strings.notificationsTitle,
                                accent = Color(0xFF4F46E5),
                                onClick = onOpenNotifications
                            )
                        }
                    }
                }

                // Admin Panel Quick Access (shown only for verified Main Admin or unlocked Co-Admin; hidden from regular students)
                if (hasAdminAccess) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            ProfileRowItem(
                                icon = Icons.Filled.AdminPanelSettings,
                                title = "Admin Panel",
                                subtitle = if (isMainAdmin) "Manage Live Classes, Cloudinary Media, Books & Admins"
                                else "Manage Zoom Live Classes, Cloudinary Lectures, Books & PDFs",
                                accent = Color(0xFFBE123C),
                                onClick = onOpenAdminPanel
                            )
                        }
                    }
                }

                // Settings: Appearance & Notification Alerts
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Icon(Icons.Filled.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column {
                                        Text(strings.darkTheme, style = MaterialTheme.typography.titleSmall)
                                        Text(strings.darkThemeSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Switch(checked = isDarkMode, onCheckedChange = { onToggleDarkMode() })
                            }
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Icon(Icons.Filled.Notifications, contentDescription = null, tint = AmberAccent)
                                    Column {
                                        Text("Exam & Batch Alerts", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            if (notificationsEnabled) "In-app exam & announcement alerts ON" else "Alerts muted",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = notificationsEnabled,
                                    onCheckedChange = onToggleNotifications,
                                    modifier = Modifier.testTag("notifications_toggle_switch")
                                )
                            }
                        }
                    }
                }

                // Trust, Legal, Security, Updates & Feedback Card
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            ProfileRowItem(
                                icon = Icons.Filled.Security,
                                title = "Account Security & Password",
                                subtitle = "Manage Google Sign-In & password settings",
                                accent = NavyPrimary,
                                onClick = {
                                    try {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://myaccount.google.com/security")))
                                    } catch (_: Exception) {
                                    }
                                }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            ProfileRowItem(
                                icon = Icons.Filled.Star,
                                title = "Rate Us & Feedback",
                                subtitle = "Share a rating or suggest a new mock test",
                                accent = AmberAccent,
                                onClick = { showRateDialog = true }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            ProfileRowItem(
                                icon = Icons.Filled.PrivacyTip,
                                title = "Privacy Policy",
                                subtitle = "How Finzo protects your learning data",
                                accent = EmeraldSecondary,
                                onClick = { infoDialogType = ProfileInfoDialogType.PRIVACY_POLICY }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            ProfileRowItem(
                                icon = Icons.Filled.Gavel,
                                title = "Terms & Conditions",
                                subtitle = "Usage policy & exam guidelines",
                                accent = Color(0xFF475569),
                                onClick = { infoDialogType = ProfileInfoDialogType.TERMS }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            ProfileRowItem(
                                icon = Icons.Filled.SystemUpdate,
                                title = "Check for Updates",
                                subtitle = "Finzo v2.0.0 • What's New",
                                accent = Color(0xFF0284C7),
                                onClick = { infoDialogType = ProfileInfoDialogType.UPDATE_CHECK }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            ProfileRowItem(
                                icon = Icons.Filled.Info,
                                title = "About Finzo",
                                subtitle = "Version 2.0.0 • Coaching & Exam Platform",
                                accent = FinzoCharcoal,
                                onClick = { infoDialogType = ProfileInfoDialogType.ABOUT_US }
                            )
                        }
                    }
                }

                // Sign Out & Delete Account Buttons
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.signOut, style = MaterialTheme.typography.labelLarge)
                        }
                        TextButton(
                            onClick = { showDeleteAccountDialog = true },
                            colors = ButtonDefaults.textButtonColors(contentColor = ErrorRed),
                            modifier = Modifier.fillMaxWidth().testTag("delete_account_button")
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Delete Account", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        ProfileSubPage.SUBSCRIPTIONS -> {
            SubscriptionPlansView(
                currentTier = profile?.planTier ?: "FREE",
                onBack = { subPage = ProfileSubPage.MAIN },
                onSelectPlan = onSelectPlan
            )
        }

        ProfileSubPage.SAVED_AND_NOTES -> {
            SavedAndNotesView(
                personalNotes = personalNotes,
                savedMaterials = savedMaterials,
                onBack = { subPage = ProfileSubPage.MAIN },
                onDeleteNote = onDeleteNote
            )
        }

        ProfileSubPage.ORDERS -> {
            OrdersAndInvoicesView(
                studentName = profile?.displayName ?: "Student",
                studentEmail = profile?.email ?: "",
                orders = orders,
                onBack = { subPage = ProfileSubPage.MAIN },
                onOpenPlans = { subPage = ProfileSubPage.SUBSCRIPTIONS }
            )
        }
    }

    if (showEditProfileDialog) {
        EditProfileDialog(
            initialName = profile?.displayName ?: "Student",
            initialPhotoUrl = profile?.photoUrl,
            onDismiss = { showEditProfileDialog = false },
            onSave = { updatedName, updatedPhoto ->
                onUpdateProfileDetails(updatedName, updatedPhoto)
                showEditProfileDialog = false
            }
        )
    }

    if (showRateDialog) {
        RateAndFeedbackDialog(
            onDismiss = { showRateDialog = false },
            onSubmitFeedback = onSubmitFeedback
        )
    }

    infoDialogType?.let { type ->
        LegalAndInfoDialog(
            type = type,
            onDismiss = { infoDialogType = null }
        )
    }

    if (showDeleteAccountDialog) {
        DeleteAccountConfirmDialog(
            onDismiss = { showDeleteAccountDialog = false },
            onConfirmDelete = {
                showDeleteAccountDialog = false
                onDeleteAccount()
            }
        )
    }
}

@Composable
private fun ProfileRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SubscriptionPlansView(
    currentTier: String,
    onBack: () -> Unit,
    onSelectPlan: (String) -> Unit
) {
    val isPaid = currentTier != "FREE"
    var checkoutPlan by remember { mutableStateOf<com.example.data.model.SubscriptionPlan?>(null) }
    var selectedGateway by remember { mutableStateOf("UPI (GPay / PhonePe / Paytm)") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("Go Ad-Free & Pro Plans", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (isPaid) "AD-FREE PRO ACTIVE • Zero ads across the app" else "Free Plan (Ad-Supported) • Upgrade to remove all ads",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isPaid) EmeraldSecondary else AmberAccent,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isPaid) EmeraldSecondary.copy(alpha = 0.12f) else NavyPrimary.copy(alpha = 0.08f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (isPaid) Icons.Filled.CheckCircle else Icons.Filled.Payments,
                        contentDescription = null,
                        tint = if (isPaid) EmeraldSecondary else NavyPrimary
                    )
                    Text(
                        text = if (isPaid)
                            "You are on an Ad-Free Pro plan! All sponsored banners are hidden automatically."
                        else
                            "Paid members get a 100% Ad-Free experience, unlimited AI Tutor, Test Series rankings & Pro courses. Free users see lightweight study ads.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        items(CurriculumCatalog.subscriptionPlans, key = { it.tierId }) { plan ->
            val isCurrent = currentTier == plan.tierId
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isCurrent) Modifier.border(2.dp, EmeraldSecondary, RoundedCornerShape(18.dp))
                        else Modifier
                    )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(plan.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(plan.durationLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (plan.priceInr == 0) "Free" else "₹${plan.priceInr}",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = NavyPrimary
                            )
                            if (plan.badge != null) {
                                Surface(shape = RoundedCornerShape(8.dp), color = AmberAccent) {
                                    Text(
                                        text = plan.badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    plan.features.forEach { feat ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldSecondary, modifier = Modifier.size(16.dp))
                            Text(feat, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    Button(
                        onClick = {
                            if (plan.priceInr == 0) {
                                onSelectPlan(plan.tierId)
                            } else {
                                checkoutPlan = plan
                            }
                        },
                        enabled = !isCurrent,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isCurrent) EmeraldSecondary else NavyPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("select_plan_${plan.tierId}")
                    ) {
                        Text(
                            text = when {
                                isCurrent -> "Active Plan"
                                plan.priceInr == 0 -> "Switch to Free (Ad-Supported)"
                                else -> "Pay ₹${plan.priceInr} • Go Ad-Free"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    // Payment Gateway Checkout Dialog (UPI / Cards / NetBanking / Google Play Billing)
    checkoutPlan?.let { plan ->
        val gateways = listOf(
            Triple("UPI (GPay / PhonePe / Paytm)", "Instant UPI Checkout (Razorpay)", Icons.Filled.Payments),
            Triple("Google Play Billing", "Recommended for Play Store App", Icons.Filled.Shop),
            Triple("Debit / Credit Card", "Visa, MasterCard, RuPay", Icons.Filled.CreditCard),
            Triple("NetBanking", "All Major Indian Banks", Icons.Filled.AccountBalance)
        )
        AlertDialog(
            onDismissRequest = { checkoutPlan = null },
            icon = {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = EmeraldSecondary)
            },
            title = {
                Text("Payment Gateway • ₹${plan.priceInr}", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${plan.name} (${plan.durationLabel}) — Unlocks 100% Ad-Free app experience immediately.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    gateways.forEach { (label, desc, icon) ->
                        val isSelected = selectedGateway == label
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) NavyPrimary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedGateway = label }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RadioButton(selected = isSelected, onClick = { selectedGateway = label })
                                Icon(icon, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(20.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                    Text(desc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    Text(
                        text = "Test Mode active: Connect live Razorpay / Google Play Billing merchant keys before Play Store launch to collect real payments.",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberAccent
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSelectPlan(plan.tierId)
                        checkoutPlan = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSecondary),
                    modifier = Modifier.testTag("confirm_payment_button")
                ) {
                    Text("Pay ₹${plan.priceInr} & Remove Ads", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { checkoutPlan = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SavedAndNotesView(
    personalNotes: List<PersonalNote>,
    savedMaterials: List<SavedMaterial>,
    onBack: () -> Unit,
    onDeleteNote: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text("My Notes & Saved Library", style = MaterialTheme.typography.headlineSmall)
            }
        }

        item {
            Text("Personal Textbook Notes (${personalNotes.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        if (personalNotes.isEmpty()) {
            item {
                Text(
                    "No personal notes saved yet. Open any chapter in the Textbook Reader and tap the Note icon.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(personalNotes, key = { it.id }) { note ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Filled.EditNote, contentDescription = null, tint = NavyPrimary, modifier = Modifier.padding(top = 2.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${note.bookTitle} • ${note.chapterTitle}", style = MaterialTheme.typography.labelMedium, color = EmeraldSecondary)
                            Text(note.content, style = MaterialTheme.typography.bodyMedium)
                        }
                        IconButton(onClick = { onDeleteNote(note.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete note")
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text("Saved Books, Notes & Videos (${savedMaterials.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        if (savedMaterials.isEmpty()) {
            item {
                Text(
                    "Bookmark any textbook, formula sheet, or video lecture to pin it here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(savedMaterials, key = { it.id }) { saved ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.Bookmark, contentDescription = null, tint = AmberAccent)
                        Column {
                            Text(saved.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${saved.itemType} • ${saved.subject}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
