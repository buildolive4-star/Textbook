package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.data.model.CoachingCatalog
import com.example.data.model.OrderReceipt
import com.example.data.model.QuizAttempt
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.EmeraldSecondary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FinzoCharcoal
import com.example.ui.theme.FinzoYellow
import com.example.ui.theme.NavyPrimary
import com.example.util.PdfReportGenerator
import java.text.SimpleDateFormat
import java.util.Locale

enum class ProfileInfoDialogType {
    PRIVACY_POLICY,
    TERMS,
    ABOUT_US,
    UPDATE_CHECK
}

@Composable
fun MyTestsAndProgressSummaryCard(
    attempts: List<QuizAttempt>,
    onOpenMockTests: () -> Unit,
    onOpenProgressReport: () -> Unit
) {
    val totalTests = attempts.size
    val avgScore = if (attempts.isEmpty()) 0 else attempts.map { it.scorePercent }.average().toInt()
    val bestScore = attempts.maxOfOrNull { it.scorePercent.toInt() } ?: 0

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, FinzoYellow.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("My Tests, Reports & Progress", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                TextButton(onClick = onOpenProgressReport) {
                    Text("Analytics", fontWeight = FontWeight.Bold)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MiniProgressStat("Tests Taken", "$totalTests", NavyPrimary, Modifier.weight(1f))
                MiniProgressStat("Avg Score", if (totalTests == 0) "—" else "$avgScore%", AmberAccent, Modifier.weight(1f))
                MiniProgressStat("Best Score", if (totalTests == 0) "—" else "$bestScore%", EmeraldSecondary, Modifier.weight(1f))
            }
            if (attempts.isNotEmpty()) {
                val latest = attempts.first()
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Latest: ${latest.quizTitle}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text(
                                "${latest.subject} • ${latest.correctCount}/${latest.totalQuestions} Correct",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(shape = CircleShape, color = if (latest.scorePercent >= 60) EmeraldSecondary else ErrorRed) {
                            Text(
                                "${latest.scorePercent}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
            Button(
                onClick = onOpenMockTests,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = FinzoYellow, contentColor = FinzoCharcoal),
                modifier = Modifier.fillMaxWidth().height(46.dp)
            ) {
                Text("Attempt Mock Test & Get Report", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun MiniProgressStat(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.10f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun OrdersAndInvoicesView(
    studentName: String,
    studentEmail: String,
    orders: List<OrderReceipt>,
    onBack: () -> Unit,
    onOpenPlans: () -> Unit
) {
    val context = LocalContext.current
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("orders_invoices_screen")
    ) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("Orders & Invoices", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Subscription Receipts & Tax Invoices", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (orders.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.ReceiptLong, contentDescription = null, tint = AmberAccent, modifier = Modifier.size(40.dp))
                            Text("No Orders Yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Upgrade to a Finzo Coaching or Ad-Free Plan to view order history and download PDF invoices here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onOpenPlans,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = FinzoYellow, contentColor = FinzoCharcoal)
                            ) {
                                Text("Explore Plans", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                items(orders, key = { it.id }) { order ->
                    val dateLabel = order.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "Recent"
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(order.planName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Surface(shape = CircleShape, color = EmeraldSecondary.copy(alpha = 0.16f)) {
                                    Text(
                                        text = order.status,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldSecondary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Order #${order.orderNumber} • ₹${order.amountInr} • ${order.paymentMethod}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = dateLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = {
                                    PdfReportGenerator.generateAndShareInvoicePdf(
                                        context = context,
                                        studentName = studentName,
                                        studentEmail = studentEmail,
                                        order = order
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = AmberAccent, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Download Invoice PDF", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EditProfileDialog(
    initialName: String,
    initialPhotoUrl: String?,
    onDismiss: () -> Unit,
    onSave: (displayName: String, photoUrl: String?) -> Unit
) {
    var nameInput by remember(initialName) { mutableStateOf(initialName) }
    var photoUri by remember(initialPhotoUrl) { mutableStateOf(initialPhotoUrl) }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            photoUri = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Profile", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(78.dp)
                        .clip(CircleShape)
                        .background(FinzoYellow)
                        .clickable {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (!photoUri.isNullOrBlank()) {
                        AsyncImage(
                            model = photoUri,
                            contentDescription = "Profile photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = nameInput.take(1).uppercase().ifBlank { "S" },
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = FinzoCharcoal
                        )
                    }
                }
                TextButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Change Profile Photo")
                }
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("edit_profile_name_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (nameInput.isNotBlank()) {
                        onSave(nameInput.trim(), photoUri)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = FinzoYellow, contentColor = FinzoCharcoal)
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun RateAndFeedbackDialog(
    onDismiss: () -> Unit,
    onSubmitFeedback: (rating: Int, comment: String) -> Unit
) {
    val context = LocalContext.current
    var selectedRating by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rate Finzo & Send Feedback", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("How is your learning experience with Finzo Coaching App?", style = MaterialTheme.typography.bodySmall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    (1..5).forEach { star ->
                        IconButton(onClick = { selectedRating = star }) {
                            Icon(
                                imageVector = if (star <= selectedRating) Icons.Filled.Star else Icons.Filled.StarBorder,
                                contentDescription = "$star stars",
                                tint = AmberAccent,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("Tell us what you love or want improved") },
                    minLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(
                    onClick = {
                        try {
                            val uri = Uri.parse("https://play.google.com/store/apps/details?id=${BuildConfig.APPLICATION_ID}")
                            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                        } catch (_: Exception) {
                        }
                    }
                ) {
                    Text("Rate directly on Google Play Store →", fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmitFeedback(selectedRating, comment.ifBlank { "Rated $selectedRating stars on Finzo App!" })
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = FinzoYellow, contentColor = FinzoCharcoal)
            ) {
                Text("Submit", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun LegalAndInfoDialog(
    type: ProfileInfoDialogType,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val versionLabel = "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})"
    val (title, body, primaryLink) = when (type) {
        ProfileInfoDialogType.PRIVACY_POLICY -> Triple(
            "Privacy Policy",
            """
            Finzo App (com.aistudio.textbook.kxvqrz) respects your privacy and protects your academic data.
            
            1. Data We Store: Your Google display name, email, student registration details (name, mobile number, address, city, course preferences), mock test scores, notes, and bookmarks are securely stored in Firebase Cloud Firestore with per-user access control.
            2. Minimal Permissions: Photo selection uses the zero-permission Android Photo Picker. Camera & Microphone are optional and used only if you join a live class.
            3. Account & Data Deletion: You can permanently delete your Finzo profile and sign out at any time from Profile > Delete Account or via our online deletion page.
            """.trimIndent(),
            "Open Online Privacy Policy" to CoachingCatalog.PRIVACY_POLICY_URL
        )
        ProfileInfoDialogType.TERMS -> Triple(
            "Terms & Conditions",
            """
            Welcome to Finzo Coaching Academy (Gmsisuccess).
            
            1. Educational Use: Mock tests, CIA Part 1 & 2 materials, video lectures, and blog guides are provided strictly for personal exam preparation.
            2. Account Accuracy: Students are responsible for providing accurate registration details and keeping their Google account secure.
            3. Institute Access: Coaching batch access and study tracks are managed by authorized Gmsisuccess faculty and administrators.
            """.trimIndent(),
            "Open Online Terms & Conditions" to CoachingCatalog.TERMS_URL
        )
        ProfileInfoDialogType.ABOUT_US -> Triple(
            "About Finzo — Gmsisuccess",
            """
            Finzo — Smart Coaching & Exam Preparation Platform
            Version: $versionLabel
            
            Gmsisuccess Center:
            2nd Floor, New Vohra House, Above Kajal Jewellers, Opposite Goregaon Rly Station, Grampanchayat Road, Goregaon West, Mumbai 400104, Maharashtra, India
            Tel: 9773464206 / 9321840722
            Email: ${CoachingCatalog.SUPPORT_EMAIL}
            
            Built for CIA Part 1, CIA Part 2, CMA, CS & Board Exam aspirants with Timed Virtual Exams, Topic-Wise Evaluation Reports, PDF Certificates, Video Lectures, Coaching Blog & AI Tutor.
            """.trimIndent(),
            "Visit Official Legal & Support Page" to CoachingCatalog.APP_WEBSITE_URL
        )
        ProfileInfoDialogType.UPDATE_CHECK -> Triple(
            "App Version ($versionLabel)",
            """
            Finzo $versionLabel is installed on your device.
            
            Highlights:
            • Mandatory Student Registration & Live Admin Directory
            • CIA Part 1 & Part 2 Virtual Exams with Case Study MCQs
            • Topic-Wise Evaluation Reports, PDF Certificates & Notes
            • In-App Video Lectures, Live Classes & Coaching Blog
            • AI Tutor across 15+ Indian Languages
            """.trimIndent(),
            "Check Google Play Store" to "https://play.google.com/store/apps/details?id=${BuildConfig.APPLICATION_ID}"
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(body, style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(
                    onClick = {
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(primaryLink.second)))
                        } catch (_: Exception) {
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(primaryLink.first, fontWeight = FontWeight.Bold)
                }
                if (type == ProfileInfoDialogType.PRIVACY_POLICY) {
                    TextButton(
                        onClick = {
                            try {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(CoachingCatalog.ACCOUNT_DELETION_URL))
                                )
                            } catch (_: Exception) {
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open Account Deletion Guide →", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = FinzoYellow, contentColor = FinzoCharcoal)
            ) {
                Text("Got It", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun DeleteAccountConfirmDialog(
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete Finzo Account?", fontWeight = FontWeight.Bold, color = ErrorRed) },
        text = {
            Text(
                "This will permanently delete your Finzo profile data from cloud storage and sign you out of this device. This action cannot be undone.",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = Color.White)
            ) {
                Text("Delete Permanently", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
