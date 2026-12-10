package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.CoachingCatalog
import com.example.data.model.SocialFeedHighlight
import com.example.ui.components.YouTubeEmbedPlayerDialog
import com.example.ui.components.YouTubeHelper
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.EmeraldSecondary
import com.example.ui.theme.FinzoCharcoal
import com.example.ui.theme.FinzoYellow
import com.example.ui.theme.NavyPrimary
import com.example.util.ContentShareHelper

private data class SocialLinkItem(
    val label: String,
    val badge: String,
    val color: Color,
    val url: String
)

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectHubScreen(
    studentName: String,
    onBack: () -> Unit,
    onSubmitSupport: (subject: String, message: String, onDone: (Boolean) -> Unit) -> Unit
) {
    val context = LocalContext.current
    var expandedFaqIndex by remember { mutableStateOf<Int?>(0) }
    var supportSubject by remember { mutableStateOf("") }
    var supportMessage by remember { mutableStateOf("") }
    var supportSentBanner by remember { mutableStateOf(false) }
    var activeYouTubePost by remember { mutableStateOf<SocialFeedHighlight?>(null) }

    val socialLinks = remember {
        listOf(
            SocialLinkItem("YouTube", "YT", Color(0xFFDC2626), CoachingCatalog.YOUTUBE_URL),
            SocialLinkItem("Instagram", "IG", Color(0xFFE1306C), CoachingCatalog.INSTAGRAM_URL),
            SocialLinkItem("Facebook", "FB", Color(0xFF1877F2), CoachingCatalog.FACEBOOK_URL),
            SocialLinkItem("LinkedIn", "IN", Color(0xFF0A66C2), CoachingCatalog.LINKEDIN_URL),
            SocialLinkItem("X (Twitter)", "X", Color(0xFF111827), CoachingCatalog.X_TWITTER_URL),
            SocialLinkItem("Pinterest", "PI", Color(0xFFE60023), CoachingCatalog.PINTEREST_URL)
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Column {
                        Text("Connect & Support", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            "Social Media • Find Us on Google Map • FAQ & Help",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .testTag("connect_hub_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Follow Us Social Grid
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Public, contentDescription = null, tint = AmberAccent)
                            Text("Follow Us on Social Media", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        socialLinks.chunked(3).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEach { item ->
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = item.color.copy(alpha = 0.10f),
                                        border = BorderStroke(1.dp, item.color.copy(alpha = 0.35f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { openExternalUrl(context, item.url) }
                                            .testTag("social_btn_${item.badge.lowercase()}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(item.color),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = item.badge,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                            Text(
                                                text = item.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Find Us — Google Map + Directions + Call + WhatsApp
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, FinzoYellow.copy(alpha = 0.5f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = Color(0xFFDC2626))
                            Column {
                                Text("Find Us — Coaching Center", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    CoachingCatalog.CENTER_NAME,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AmberAccent,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        // Embedded Google Map inside App
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = { ctx ->
                                    WebView(ctx).apply {
                                        settings.javaScriptEnabled = true
                                        settings.domStorageEnabled = true
                                        webViewClient = WebViewClient()
                                        val mapUrl = "https://maps.google.com/maps?q=${Uri.encode(CoachingCatalog.CENTER_MAP_QUERY)}&z=16&output=embed"
                                        loadUrl(mapUrl)
                                    }
                                }
                            )
                        }

                        Text(
                            text = CoachingCatalog.CENTER_ADDRESS,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = FinzoYellow.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Call, contentDescription = null, tint = AmberAccent, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Tel: ${CoachingCatalog.SUPPORT_PHONE_DISPLAY} / ${CoachingCatalog.SUPPORT_PHONE_ALT_DISPLAY}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        // Get Directions + Call (both numbers) + WhatsApp
                        Button(
                            onClick = {
                                val geoUri = Uri.parse(
                                    "geo:${CoachingCatalog.CENTER_LAT},${CoachingCatalog.CENTER_LNG}?q=${Uri.encode(CoachingCatalog.CENTER_MAP_QUERY)}"
                                )
                                val mapIntent = Intent(Intent.ACTION_VIEW, geoUri)
                                try {
                                    context.startActivity(mapIntent)
                                } catch (_: Exception) {
                                    openExternalUrl(
                                        context,
                                        "https://www.google.com/maps/search/?api=1&query=${Uri.encode(CoachingCatalog.CENTER_MAP_QUERY)}"
                                    )
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FinzoYellow, contentColor = FinzoCharcoal),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("get_directions_button")
                        ) {
                            Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Get Directions in Google Maps", fontWeight = FontWeight.Bold)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    // Zero-permission ACTION_DIAL (Google Play Policy compliant)
                                    val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${CoachingCatalog.SUPPORT_PHONE}"))
                                    try {
                                        context.startActivity(dialIntent)
                                    } catch (_: Exception) {
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("call_center_button")
                            ) {
                                Icon(Icons.Filled.Call, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(CoachingCatalog.SUPPORT_PHONE_DISPLAY, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${CoachingCatalog.SUPPORT_PHONE_ALT}"))
                                    try {
                                        context.startActivity(dialIntent)
                                    } catch (_: Exception) {
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("call_center_alt_button")
                            ) {
                                Icon(Icons.Filled.Call, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(CoachingCatalog.SUPPORT_PHONE_ALT_DISPLAY, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }

                        Button(
                            onClick = {
                                val waText = Uri.encode("Hi Gmsisuccess / Finzo Team, I have a query regarding CIA / Coaching batches.")
                                openExternalUrl(context, "https://wa.me/${CoachingCatalog.SUPPORT_WHATSAPP}?text=$waText")
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A), contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("whatsapp_center_button")
                        ) {
                            Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("WhatsApp Gmsisuccess (${CoachingCatalog.SUPPORT_PHONE_DISPLAY})", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 3. Latest Instagram, Facebook, LinkedIn & YouTube Feed Highlights
            item {
                Text("Latest Social Feed Highlights", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }

            CoachingCatalog.socialFeedHighlights.forEach { post ->
                item(key = post.id) {
                    val isYt = YouTubeHelper.isYouTubeUrl(post.url)
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(shape = CircleShape, color = FinzoYellow.copy(alpha = 0.22f)) {
                                    Text(
                                        text = "${post.platform} • ${post.timeAgo}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FinzoCharcoal,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        ContentShareHelper.shareSocialPost(
                                            context = context,
                                            platform = post.platform,
                                            title = post.title,
                                            caption = post.caption,
                                            url = post.url
                                        )
                                    }
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = "Share post", tint = NavyPrimary, modifier = Modifier.size(18.dp))
                                }
                            }
                            Text(post.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(post.caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            OutlinedButton(
                                onClick = {
                                    if (isYt) {
                                        activeYouTubePost = post
                                    } else {
                                        openExternalUrl(context, post.url)
                                    }
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (isYt) Icons.Filled.PlayCircle else Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isYt) "Watch Video In-App" else "View on ${post.platform}", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // 4. Help & FAQ Accordion
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.HelpOutline, contentDescription = null, tint = AmberAccent)
                    Text("Frequently Asked Questions", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
            }

            CoachingCatalog.faqItems.forEachIndexed { idx, faq ->
                item(key = "faq_$idx") {
                    val expanded = expandedFaqIndex == idx
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedFaqIndex = if (expanded) null else idx }
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = faq.question,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = if (expanded) "Collapse" else "Expand"
                                )
                            }
                            AnimatedVisibility(visible = expanded) {
                                Text(
                                    text = faq.answer,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 5. Contact Us / Support Ticket Form
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.SupportAgent, contentDescription = null, tint = EmeraldSecondary)
                            Text("Contact Support", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        if (supportSentBanner) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = EmeraldSecondary.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "✓ Your message has been received. Our academic counselor will reply shortly.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldSecondary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                        OutlinedTextField(
                            value = supportSubject,
                            onValueChange = { supportSubject = it },
                            label = { Text("Subject (e.g. CIA Batch Timings)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("support_subject_input")
                        )
                        OutlinedTextField(
                            value = supportMessage,
                            onValueChange = { supportMessage = it },
                            label = { Text("Describe your question or issue") },
                            minLines = 3,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("support_message_input")
                        )
                        Button(
                            onClick = {
                                if (supportMessage.isNotBlank()) {
                                    onSubmitSupport(
                                        supportSubject.ifBlank { "Student Support Request ($studentName)" },
                                        supportMessage
                                    ) { ok ->
                                        if (ok) {
                                            supportSubject = ""
                                            supportMessage = ""
                                            supportSentBanner = true
                                        }
                                    }
                                }
                            },
                            enabled = supportMessage.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FinzoCharcoal, contentColor = FinzoYellow),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("submit_support_button")
                        ) {
                            Text("Send Support Request", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    activeYouTubePost?.let { yt ->
        YouTubeEmbedPlayerDialog(
            title = yt.title,
            subtitle = yt.platform,
            youtubeUrl = yt.url,
            onShare = {
                ContentShareHelper.shareSocialPost(
                    context = context,
                    platform = yt.platform,
                    title = yt.title,
                    caption = yt.caption,
                    url = yt.url
                )
            },
            onDismiss = { activeYouTubePost = null }
        )
    }
}

private fun openExternalUrl(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: Exception) {
    }
}
