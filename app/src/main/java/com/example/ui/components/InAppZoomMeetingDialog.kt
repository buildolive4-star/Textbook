package com.example.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.data.firebase.CoAdminSecurity
import com.example.data.model.LiveClass
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSecondary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.NavyDark
import java.net.URLEncoder

/**
 * Full-screen In-App Zoom Live Classroom powered by WebRTC-enabled WebView.
 * Automatically converts standard Zoom invite links (/j/ID?pwd=...) into Zoom's
 * interactive Web Client URL so students join and attend live classes directly
 * inside the Textbook app without being redirected out.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InAppZoomMeetingDialog(
    liveClass: LiveClass,
    studentName: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val inAppUrl = remember(liveClass.zoomLink, liveClass.meetingId, liveClass.passcode, studentName) {
        buildInAppZoomWebClientUrl(
            rawLink = liveClass.zoomLink,
            meetingId = liveClass.meetingId,
            passcode = liveClass.passcode,
            studentName = studentName
        )
    }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var loadProgress by remember { mutableIntStateOf(15) }
    var isLoading by remember { mutableStateOf(true) }
    var copiedBanner by remember { mutableStateOf(false) }

    val hasCameraMic = remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val mediaPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val cam = results[Manifest.permission.CAMERA] == true
        val mic = results[Manifest.permission.RECORD_AUDIO] == true
        hasCameraMic.value = cam && mic
    }

    LaunchedEffect(Unit) {
        if (!hasCameraMic.value) {
            mediaPermissionLauncher.launch(
                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
            )
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                loadUrl("about:blank")
                clearHistory()
                removeAllViews()
                destroy()
            }
            webViewRef = null
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "zoom_live_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "zoom_live_dot"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
        BackHandler {
            val wv = webViewRef
            if (wv != null && wv.canGoBack()) {
                wv.goBack()
            } else {
                onDismiss()
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0B1120))
                .testTag("in_app_zoom_classroom")
        ) {
            // Sleek Dark Live Classroom Header Bar
            Surface(
                color = NavyDark,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (liveClass.isLiveNow) ErrorRed else ElectricCyan
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .alpha(pulseAlpha)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                                Text(
                                    text = if (liveClass.isLiveNow) "LIVE" else "ZOOM",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = liveClass.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${liveClass.subject} • ${liveClass.teacherName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(
                            onClick = {
                                isLoading = true
                                webViewRef?.reload()
                            },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Reload Live Classroom",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        if (CoAdminSecurity.isValidHttpsUrl(liveClass.zoomLink)) {
                            IconButton(
                                onClick = {
                                    runCatching {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(liveClass.zoomLink))
                                        context.startActivity(intent)
                                    }
                                },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = "Open in External Zoom App",
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                            shape = CircleShape,
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.height(34.dp).testTag("leave_zoom_classroom_button")
                        ) {
                            Icon(Icons.Filled.CallEnd, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Leave", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Compact Credentials + Camera/Mic Status Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0F172A))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (hasCameraMic.value) Icons.Filled.Videocam else Icons.Filled.Mic,
                                contentDescription = null,
                                tint = if (hasCameraMic.value) EmeraldSecondary else ElectricCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = when {
                                    copiedBanner -> "Meeting ID & Passcode copied!"
                                    liveClass.meetingId.isNotBlank() ->
                                        "ID: ${liveClass.meetingId}" + if (liveClass.passcode.isNotBlank()) " • Pass: ${liveClass.passcode}" else ""
                                    else -> "In-App Zoom Classroom • Tap Join Audio inside room"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (copiedBanner) EmeraldSecondary else Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (liveClass.meetingId.isNotBlank() || liveClass.passcode.isNotBlank()) {
                            Surface(
                                onClick = {
                                    clipboard.setText(
                                        AnnotatedString(
                                            "Meeting ID: ${liveClass.meetingId} | Passcode: ${liveClass.passcode}"
                                        )
                                    )
                                    copiedBanner = true
                                },
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy", tint = Color.White, modifier = Modifier.size(12.dp))
                                    Text("Copy", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    if (isLoading) {
                        LinearProgressIndicator(
                            progress = { (loadProgress / 100f).coerceIn(0.08f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(3.dp),
                            color = ElectricCyan,
                            trackColor = Color.White.copy(alpha = 0.15f)
                        )
                    }
                }
            }

            // Embedded Interactive Zoom Web Client Room
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            webViewRef = this
                            setBackgroundColor(android.graphics.Color.parseColor("#0B1120"))
                            CookieManager.getInstance().setAcceptCookie(true)
                            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                databaseEnabled = true
                                mediaPlaybackRequiresUserGesture = false
                                allowContentAccess = true
                                loadWithOverviewMode = true
                                useWideViewPort = true
                                builtInZoomControls = true
                                displayZoomControls = false
                                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                // Desktop Chrome UA ensures Zoom serves its live Web Client directly inside our app
                                // instead of forcing a Play Store / external Zoom app redirect.
                                userAgentString =
                                    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
                            }

                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    loadProgress = newProgress
                                    isLoading = newProgress < 95
                                }

                                override fun onPermissionRequest(request: PermissionRequest?) {
                                    request?.grant(request.resources)
                                }
                            }

                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val uri = request?.url ?: return false
                                    val scheme = uri.scheme?.lowercase().orEmpty()
                                    val host = uri.host?.lowercase().orEmpty()
                                    // Keep the student inside our app — block automatic redirects to external Zoom/Play Store schemes
                                    if (scheme == "zoomus" || scheme == "zoommtg" || scheme == "intent" || scheme == "market") {
                                        return true
                                    }
                                    if (host.contains("play.google.com")) {
                                        return true
                                    }
                                    // If Zoom tries to bounce back to /j/{id}, keep it in /wc/{id}/join
                                    if (host.contains("zoom.us") && uri.path?.startsWith("/j/") == true) {
                                        val converted = buildInAppZoomWebClientUrl(
                                            rawLink = uri.toString(),
                                            meetingId = liveClass.meetingId,
                                            passcode = liveClass.passcode,
                                            studentName = studentName
                                        )
                                        if (converted != uri.toString()) {
                                            view?.loadUrl(converted)
                                            return true
                                        }
                                    }
                                    return false
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    isLoading = false
                                }
                            }

                            loadUrl(inAppUrl)
                        }
                    }
                )

                if (isLoading && loadProgress < 40) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = NavyDark.copy(alpha = 0.92f),
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(color = ElectricCyan, strokeWidth = 3.dp)
                            Text(
                                text = "Connecting to Live Zoom Classroom...",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Running directly inside Textbook App",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Converts a standard Zoom invite URL (e.g. https://us05web.zoom.us/j/84512345678?pwd=abc)
 * into Zoom's direct Web Client URL (https://app.zoom.us/wc/84512345678/join?pwd=abc&uname=Student)
 * so it runs inside our Android WebView without launching an external app.
 */
fun buildInAppZoomWebClientUrl(
    rawLink: String,
    meetingId: String = "",
    passcode: String = "",
    studentName: String = "Student"
): String {
    val trimmed = rawLink.trim()
    val parsed = runCatching { Uri.parse(trimmed) }.getOrNull()
    val host = parsed?.host?.lowercase().orEmpty()
    val isZoomHost = host == "zoom.us" || host.endsWith(".zoom.us")

    if (!isZoomHost && trimmed.startsWith("https://")) {
        return trimmed
    }

    // Already a Zoom web client join URL
    if (isZoomHost && trimmed.contains("/wc/", ignoreCase = true)) {
        return trimmed
    }

    // Extract numeric meeting ID from URL path (/j/123456789, /s/123456789, /w/123456789) or fallback field
    val pathMatch = Regex("""/(?:j|s|w|wc/join)/(\d{9,13})""").find(trimmed)
    val digits = pathMatch?.groupValues?.getOrNull(1)
        ?: meetingId.filter { it.isDigit() }.takeIf { it.length in 9..13 }

    if (digits.isNullOrBlank()) {
        return trimmed
    }

    val pwdFromUrl = parsed?.getQueryParameter("pwd").orEmpty().trim()
    val effectivePwd = pwdFromUrl.ifBlank { passcode.trim() }
    val encodedName = runCatching {
        URLEncoder.encode(studentName.trim().ifBlank { "Student" }.take(40), "UTF-8")
    }.getOrDefault("Student")

    return buildString {
        append("https://app.zoom.us/wc/")
        append(digits)
        append("/join?uname=")
        append(encodedName)
        if (effectivePwd.isNotBlank()) {
            val encodedPwd = runCatching { URLEncoder.encode(effectivePwd, "UTF-8") }.getOrDefault(effectivePwd)
            append("&pwd=")
            append(encodedPwd)
        }
    }
}
