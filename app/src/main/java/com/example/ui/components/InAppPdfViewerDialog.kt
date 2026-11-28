package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.firebase.CoAdminSecurity
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.EmeraldSecondary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.NavyDark
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.VividCoral
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

private val pdfHttpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
}

private fun extractGoogleDriveId(url: String): String? {
    val fileMatch = Regex("""drive\.google\.com/file/d/([a-zA-Z0-9_-]+)""").find(url)
    if (fileMatch != null) return fileMatch.groupValues[1]
    val openMatch = Regex("""drive\.google\.com/open\?id=([a-zA-Z0-9_-]+)""").find(url)
    if (openMatch != null) return openMatch.groupValues[1]
    val ucMatch = Regex("""drive\.google\.com/uc\?[^#]*id=([a-zA-Z0-9_-]+)""").find(url)
    return ucMatch?.groupValues?.get(1)
}

private fun resolveDirectPdfDownloadUrl(rawUrl: String): String {
    val driveId = extractGoogleDriveId(rawUrl)
    return if (driveId != null) "https://drive.google.com/uc?export=download&id=$driveId" else rawUrl
}

private fun resolveInAppWebViewUrl(rawUrl: String): String {
    val driveId = extractGoogleDriveId(rawUrl)
    return if (driveId != null) "https://drive.google.com/file/d/$driveId/preview" else rawUrl
}

private fun fileStartsWithPdfSignature(file: File): Boolean {
    return try {
        if (!file.exists() || file.length() < 5) return false
        val header = ByteArray(5)
        file.inputStream().use { input ->
            if (input.read(header) < 5) return false
        }
        String(header, Charsets.US_ASCII) == "%PDF-"
    } catch (_: Exception) {
        false
    }
}

/**
 * Full-screen in-app PDF & External Book Link Reader.
 * - Direct PDF URLs (Cloudinary, NCERT PDFs, small Google Drive PDFs) render natively via PdfRenderer
 *   from private app cache (deleted on close) so View-Only mode works without downloading.
 * - Webpage / HTML book links or large Drive preview links seamlessly open in an in-app WebView.
 */
@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InAppPdfViewerDialog(
    title: String,
    pdfUrl: String,
    allowDownload: Boolean,
    onShareLink: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var isLoading by remember { mutableStateOf(true) }
    var useWebViewFallback by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var pageCount by remember { mutableIntStateOf(0) }
    var currentPage by remember { mutableIntStateOf(0) }
    var renderedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var cachedFile by remember { mutableStateOf<File?>(null) }
    var rendererHolder by remember { mutableStateOf<Pair<ParcelFileDescriptor, PdfRenderer>?>(null) }

    LaunchedEffect(pdfUrl) {
        isLoading = true
        useWebViewFallback = false
        errorMsg = null
        try {
            if (!CoAdminSecurity.isValidHttpsUrl(pdfUrl)) {
                throw IllegalArgumentException("Invalid HTTPS book/PDF link.")
            }
            val resolvedUrl = resolveDirectPdfDownloadUrl(pdfUrl)
            val downloadOutcome = withContext(Dispatchers.IO) {
                val request = Request.Builder().url(resolvedUrl).build()
                val file = File(context.cacheDir, "viewer_${resolvedUrl.hashCode()}.pdf")
                pdfHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Pair<File?, Boolean>(null, true)
                    }
                    val contentType = response.header("Content-Type").orEmpty().lowercase()
                    if ("text/html" in contentType) {
                        return@withContext Pair<File?, Boolean>(null, true)
                    }
                    val body = response.body ?: return@withContext Pair<File?, Boolean>(null, true)
                    file.outputStream().use { out ->
                        body.byteStream().copyTo(out)
                    }
                    if (!fileStartsWithPdfSignature(file)) {
                        file.delete()
                        return@withContext Pair<File?, Boolean>(null, true)
                    }
                    Pair(file, false)
                }
            }
            if (downloadOutcome.second || downloadOutcome.first == null) {
                useWebViewFallback = true
                isLoading = false
                return@LaunchedEffect
            }
            val tempFile = downloadOutcome.first!!
            cachedFile = tempFile
            val pair = withContext(Dispatchers.IO) {
                val pfd = ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY)
                val renderer = PdfRenderer(pfd)
                pfd to renderer
            }
            rendererHolder = pair
            pageCount = pair.second.pageCount
            currentPage = 0
            isLoading = false
        } catch (e: Exception) {
            if (CoAdminSecurity.isValidHttpsUrl(pdfUrl)) {
                useWebViewFallback = true
                isLoading = false
            } else {
                isLoading = false
                errorMsg = e.localizedMessage ?: "Unable to load book link right now."
            }
        }
    }

    LaunchedEffect(rendererHolder, currentPage) {
        val renderer = rendererHolder?.second ?: return@LaunchedEffect
        if (currentPage !in 0 until renderer.pageCount) return@LaunchedEffect
        zoomScale = 1f
        val bmp = withContext(Dispatchers.IO) {
            renderer.openPage(currentPage).use { page ->
                val targetWidth = (page.width * 2).coerceIn(720, 1600)
                val targetHeight = ((page.height.toFloat() / page.width.coerceAtLeast(1)) * targetWidth).toInt().coerceAtLeast(400)
                val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(AndroidColor.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bitmap
            }
        }
        renderedBitmap = bmp
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                rendererHolder?.second?.close()
                rendererHolder?.first?.close()
            } catch (_: Exception) {}
            try {
                cachedFile?.delete()
            } catch (_: Exception) {}
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize().testTag("in_app_pdf_viewer"),
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = NavyDark,
                        titleContentColor = Color.White,
                        navigationIconContentColor = Color.White,
                        actionIconContentColor = Color.White
                    ),
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Filled.Close, contentDescription = "Close Reader")
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when {
                                    useWebViewFallback && allowDownload -> "In-App Book Reader • Link Mode"
                                    useWebViewFallback -> "In-App Book Reader • View-Only"
                                    allowDownload -> "PDF Reader • Download Enabled"
                                    else -> "Protected View-Only • Download Disabled"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (allowDownload) EmeraldSecondary else AmberAccent
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = onShareLink) {
                            Icon(Icons.Filled.Share, contentDescription = "Share App Link")
                        }
                        if (allowDownload) {
                            IconButton(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(pdfUrl))
                                    context.startActivity(intent)
                                }
                            ) {
                                Icon(
                                    imageVector = if (useWebViewFallback) Icons.Filled.OpenInBrowser else Icons.Filled.Download,
                                    contentDescription = "Open / Download"
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (!allowDownload || pageCount > 0) {
                    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 4.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!allowDownload) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = AmberAccent.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Filled.Lock, contentDescription = null, tint = AmberAccent, modifier = Modifier.size(14.dp))
                                        Text(
                                            text = "View-Only Mode: Admin has turned PDF download OFF for this document.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                            if (pageCount > 0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = { if (currentPage > 0) currentPage-- },
                                        enabled = currentPage > 0,
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous page", modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Prev")
                                    }
                                    Surface(shape = CircleShape, color = NavyPrimary.copy(alpha = 0.12f)) {
                                        Text(
                                            text = "Page ${currentPage + 1} / $pageCount",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = NavyPrimary,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                        )
                                    }
                                    Button(
                                        onClick = { if (currentPage < pageCount - 1) currentPage++ },
                                        enabled = currentPage < pageCount - 1,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
                                    ) {
                                        Text("Next")
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next page", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(Color(0xFF1E2430)),
                contentAlignment = Alignment.Center
            ) {
                when {
                    isLoading -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = Color.White)
                            Text("Loading Book inside Reader...", color = Color.White, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    useWebViewFallback -> {
                        val webUrl = remember(pdfUrl) { resolveInAppWebViewUrl(pdfUrl) }
                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.builtInZoomControls = true
                                    settings.displayZoomControls = false
                                    settings.loadWithOverviewMode = true
                                    settings.useWideViewPort = true
                                    webViewClient = object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(
                                            view: WebView?,
                                            request: WebResourceRequest?
                                        ): Boolean {
                                            val target = request?.url?.toString().orEmpty()
                                            return !target.startsWith("https://")
                                        }
                                    }
                                    loadUrl(webUrl)
                                }
                            },
                            update = { webView ->
                                if (webView.url != webUrl) {
                                    webView.loadUrl(webUrl)
                                }
                            },
                            modifier = Modifier.fillMaxSize().testTag("in_app_book_webview")
                        )
                    }
                    errorMsg != null -> {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.padding(24.dp).fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(40.dp))
                                Text("Could not render PDF in-app", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (allowDownload) {
                                    Button(
                                        onClick = {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(pdfUrl))
                                            context.startActivity(intent)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = VividCoral),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("Open / Download PDF Externally")
                                    }
                                }
                            }
                        }
                    }
                    renderedBitmap != null -> {
                        Image(
                            bitmap = renderedBitmap!!.asImageBitmap(),
                            contentDescription = "PDF Page ${currentPage + 1}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp)
                                .pointerInput(Unit) {
                                    detectTransformGestures { _, _, zoom, _ ->
                                        zoomScale = (zoomScale * zoom).coerceIn(1f, 3f)
                                    }
                                }
                                .graphicsLayer(scaleX = zoomScale, scaleY = zoomScale)
                        )
                    }
                }
            }
        }
    }
}
