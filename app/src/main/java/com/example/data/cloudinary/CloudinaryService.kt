package com.example.data.cloudinary

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.firebase.CoAdminSecurity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import okio.source
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.math.ceil

enum class CloudinaryMediaType(
    val endpointResource: String,
    val folder: String,
    val maxBytes: Long,
    val label: String
) {
    VIDEO(
        endpointResource = "video",
        folder = "textbook/lectures",
        maxBytes = 100L * 1024L * 1024L, // 100 MB
        label = "Video"
    ),
    PDF(
        endpointResource = "auto",
        folder = "textbook/pdfs",
        maxBytes = 25L * 1024L * 1024L, // 25 MB
        label = "PDF"
    ),
    IMAGE(
        endpointResource = "image",
        folder = "textbook/images",
        maxBytes = 10L * 1024L * 1024L, // 10 MB
        label = "Image"
    )
}

data class CloudinaryUploadResult(
    val secureUrl: String,
    val publicId: String,
    val resourceType: String,
    val format: String,
    val bytes: Long,
    val durationMinutes: Int?,
    val originalFileName: String
)

object CloudinaryService {

    private val SAFE_CLOUD_NAME_REGEX = Regex("^[a-z0-9_-]{2,64}$")
    private val SAFE_PRESET_REGEX = Regex("^[a-zA-Z0-9_-]{2,64}$")

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(5, TimeUnit.MINUTES)
            .readTimeout(2, TimeUnit.MINUTES)
            .build()
    }

    fun isValidCloudName(cloudName: String): Boolean =
        SAFE_CLOUD_NAME_REGEX.matches(cloudName.trim().lowercase())

    fun isValidUploadPreset(preset: String): Boolean =
        SAFE_PRESET_REGEX.matches(preset.trim())

    /**
     * Derives a fast HD poster thumbnail JPG from any Cloudinary video delivery URL.
     */
    fun deriveVideoThumbnailUrl(videoUrl: String): String? {
        val trimmed = videoUrl.trim()
        if (!CoAdminSecurity.isCloudinaryUrl(trimmed)) return null
        if (!trimmed.contains("/video/upload/")) return null
        val transformed = trimmed.replaceFirst(
            "/video/upload/",
            "/video/upload/so_auto,w_720,c_fill,q_auto,f_jpg/"
        )
        val dotIdx = transformed.lastIndexOf('.')
        val slashIdx = transformed.lastIndexOf('/')
        return if (dotIdx > slashIdx) {
            transformed.substring(0, dotIdx) + ".jpg"
        } else {
            "$transformed.jpg"
        }
    }

    /**
     * Derives a universally Android-compatible H.264 + AAC MP4 streaming URL so hardware & ExoPlayer
     * decoders play Cloudinary uploads cleanly across all devices without HEVC/AV1 codec failures.
     */
    fun deriveOptimizedVideoUrl(videoUrl: String): String {
        val trimmed = videoUrl.trim()
        if (!CoAdminSecurity.isCloudinaryUrl(trimmed)) return trimmed
        if (!trimmed.contains("/video/upload/")) return trimmed
        val transformed = if (trimmed.contains("/video/upload/f_") || trimmed.contains("/video/upload/vc_")) {
            trimmed
        } else {
            trimmed.replaceFirst("/video/upload/", "/video/upload/f_mp4,vc_h264,ac_aac,q_auto/")
        }
        val qIdx = transformed.indexOf('?')
        val base = if (qIdx >= 0) transformed.substring(0, qIdx) else transformed
        val query = if (qIdx >= 0) transformed.substring(qIdx) else ""
        val dotIdx = base.lastIndexOf('.')
        val slashIdx = base.lastIndexOf('/')
        return if (dotIdx > slashIdx && !base.endsWith(".mp4", ignoreCase = true) && !base.endsWith(".m3u8", ignoreCase = true)) {
            base.substring(0, dotIdx) + ".mp4" + query
        } else {
            transformed
        }
    }

    /**
     * Returns true if the URL points to a PDF document (including Cloudinary raw or image PDF delivery).
     */
    fun isPdfUrl(url: String): Boolean {
        val lower = url.trim().lowercase()
        if (!CoAdminSecurity.isValidHttpsUrl(url)) return false
        return lower.endsWith(".pdf") ||
            lower.contains(".pdf?") ||
            lower.contains("/raw/upload/")
    }

    /**
     * Derives a Page-1 JPG preview thumbnail for image-delivered Cloudinary PDFs.
     */
    fun derivePdfPreviewThumbnail(pdfUrl: String): String? {
        val trimmed = pdfUrl.trim()
        if (!CoAdminSecurity.isCloudinaryUrl(trimmed)) return null
        if (!trimmed.contains("/image/upload/") || !trimmed.lowercase().contains(".pdf")) return null
        val transformed = trimmed.replaceFirst("/image/upload/", "/image/upload/pg_1,w_480,q_auto,f_jpg/")
        val dotIdx = transformed.lastIndexOf('.')
        return if (dotIdx > 0) transformed.substring(0, dotIdx) + ".jpg" else null
    }

    /**
     * Streams a selected local Android content Uri directly to Cloudinary using an unsigned upload preset.
     * No API secret is ever embedded or transmitted by the client.
     */
    suspend fun uploadFromUri(
        context: Context,
        uri: Uri,
        cloudName: String,
        uploadPreset: String,
        mediaType: CloudinaryMediaType,
        onProgress: (Float) -> Unit
    ): Result<CloudinaryUploadResult> = withContext(Dispatchers.IO) {
        try {
            val cleanCloud = cloudName.trim().lowercase()
            val cleanPreset = uploadPreset.trim()
            if (!isValidCloudName(cleanCloud)) {
                return@withContext Result.failure(
                    IllegalArgumentException("Invalid Cloudinary Cloud Name. Check Cloudinary Settings.")
                )
            }
            if (!isValidUploadPreset(cleanPreset)) {
                return@withContext Result.failure(
                    IllegalArgumentException("Invalid Upload Preset name. Check Cloudinary Settings.")
                )
            }

            val resolver = context.contentResolver
            val meta = queryFileMeta(context, uri, mediaType)
            if (meta.sizeBytes > mediaType.maxBytes) {
                val maxMb = mediaType.maxBytes / (1024L * 1024L)
                return@withContext Result.failure(
                    IllegalArgumentException("${mediaType.label} is too large (max ${maxMb}MB).")
                )
            }

            val detectedMime = resolver.getType(uri) ?: when (mediaType) {
                CloudinaryMediaType.VIDEO -> "video/mp4"
                CloudinaryMediaType.PDF -> "application/pdf"
                CloudinaryMediaType.IMAGE -> "image/jpeg"
            }

            if (mediaType == CloudinaryMediaType.PDF &&
                !detectedMime.contains("pdf", ignoreCase = true) &&
                !meta.displayName.endsWith(".pdf", ignoreCase = true)
            ) {
                return@withContext Result.failure(
                    IllegalArgumentException("Please select a valid PDF document (.pdf).")
                )
            }

            val streamingFileBody = UriProgressRequestBody(
                context = context,
                uri = uri,
                contentType = detectedMime.toMediaTypeOrNull(),
                totalBytes = meta.sizeBytes,
                onProgress = onProgress
            )

            val multipartBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("upload_preset", cleanPreset)
                .addFormDataPart("folder", mediaType.folder)
                .addFormDataPart("file", meta.displayName, streamingFileBody)
                .build()

            val uploadUrl = "https://api.cloudinary.com/v1_1/$cleanCloud/${mediaType.endpointResource}/upload"
            val request = Request.Builder()
                .url(uploadUrl)
                .post(multipartBody)
                .build()

            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val cloudErr = parseCloudinaryError(rawBody)
                    val friendly = when {
                        cloudErr.contains("cloud_name", ignoreCase = true) ||
                            cloudErr.contains("Unknown API key", ignoreCase = true) ->
                            "Cloudinary: \"$cloudErr\". Open Cloudinary Console -> Settings -> API Keys and copy your exact Cloud Name (note: \"ik32chia\" starts with 'i', not 'l')."
                        cloudErr.contains("preset", ignoreCase = true) ||
                            cloudErr.contains("unsigned", ignoreCase = true) ||
                            cloudErr.contains("api_key", ignoreCase = true) ->
                            "Cloudinary: \"$cloudErr\". Verify Upload Preset \"$cleanPreset\" is saved in Unsigned mode in Cloudinary Console -> Settings -> Upload."
                        cloudErr.isNotBlank() ->
                            "Cloudinary error (${response.code}): $cloudErr"
                        response.code == 401 ->
                            "Cloud Name \"$cleanCloud\" was rejected (HTTP 401). Check your exact Cloud Name in Cloudinary Console -> Settings -> API Keys."
                        else ->
                            "Upload failed (HTTP ${response.code}). Check internet & Cloudinary settings."
                    }
                    return@withContext Result.failure(IOException(friendly))
                }

                val json = JSONObject(rawBody)
                val secureUrl = json.optString("secure_url", "").trim()
                if (!CoAdminSecurity.isCloudinaryUrl(secureUrl)) {
                    return@withContext Result.failure(
                        IOException("Unexpected Cloudinary response URL.")
                    )
                }

                val publicId = json.optString("public_id", "")
                val resType = json.optString("resource_type", mediaType.endpointResource)
                val format = json.optString("format", "")
                val bytes = json.optLong("bytes", meta.sizeBytes.coerceAtLeast(0L))
                val durationSec = json.optDouble("duration", -1.0)
                val durationMinutes = if (durationSec > 0.0) {
                    ceil(durationSec / 60.0).toInt().coerceIn(1, 240)
                } else null

                onProgress(1f)
                Result.success(
                    CloudinaryUploadResult(
                        secureUrl = secureUrl,
                        publicId = publicId,
                        resourceType = resType,
                        format = format,
                        bytes = bytes,
                        durationMinutes = durationMinutes,
                        originalFileName = meta.displayName
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseCloudinaryError(rawBody: String): String {
        return try {
            val obj = JSONObject(rawBody)
            obj.optJSONObject("error")?.optString("message", "").orEmpty()
        } catch (_: Exception) {
            ""
        }
    }

    private data class FileMeta(val displayName: String, val sizeBytes: Long)

    private fun queryFileMeta(context: Context, uri: Uri, mediaType: CloudinaryMediaType): FileMeta {
        var name: String? = null
        var size = -1L
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) name = cursor.getString(nameIdx)
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
            }
        }
        val fallbackExt = when (mediaType) {
            CloudinaryMediaType.VIDEO -> "lecture_${System.currentTimeMillis()}.mp4"
            CloudinaryMediaType.PDF -> "notes_${System.currentTimeMillis()}.pdf"
            CloudinaryMediaType.IMAGE -> "cover_${System.currentTimeMillis()}.jpg"
        }
        val safeName = (name?.takeIf { it.isNotBlank() } ?: fallbackExt)
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .take(80)
        return FileMeta(displayName = safeName, sizeBytes = size)
    }

    private class UriProgressRequestBody(
        private val context: Context,
        private val uri: Uri,
        private val contentType: MediaType?,
        private val totalBytes: Long,
        private val onProgress: (Float) -> Unit
    ) : RequestBody() {

        override fun contentType(): MediaType? = contentType

        override fun contentLength(): Long = totalBytes

        override fun writeTo(sink: BufferedSink) {
            val stream = context.contentResolver.openInputStream(uri)
                ?: throw IOException("Unable to read selected file from device.")
            stream.use { input ->
                val source = input.source()
                val buffer = okio.Buffer()
                var uploaded = 0L
                var lastReported = -1f
                while (true) {
                    val read = source.read(buffer, 8192L)
                    if (read == -1L) break
                    sink.write(buffer, read)
                    uploaded += read
                    if (totalBytes > 0L) {
                        val fraction = (uploaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 0.96f)
                        if (fraction - lastReported >= 0.02f) {
                            lastReported = fraction
                            onProgress(fraction)
                        }
                    }
                }
                sink.flush()
            }
        }
    }
}
