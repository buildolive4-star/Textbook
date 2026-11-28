package com.example.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import com.example.BuildConfig
import com.example.data.firebase.CoAdminSecurity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit

data class ImgBbUploadResult(
    val displayUrl: String,
    val thumbUrl: String,
    val sizeBytes: Long,
    val title: String
)

/**
 * Uploads thumbnail images to ImgBB (https://api.imgbb.com/1/upload) using the IMGBB_API_KEY
 * injected at build time via BuildConfig (from AI Studio Secrets / GitHub Secrets).
 */
object ImgBbService {

    private const val PLACEHOLDER_KEY = "IMGBB_API_KEY_DEFAULT_VALUE"
    private const val MAX_IMAGE_DIMENSION_PX = 1600
    private const val JPEG_QUALITY = 86

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    fun isConfigured(): Boolean {
        val key = BuildConfig.IMGBB_API_KEY.trim()
        return key.isNotEmpty() && key != PLACEHOLDER_KEY
    }

    suspend fun uploadImageUri(
        context: Context,
        uri: Uri,
        onProgress: (Float) -> Unit = {}
    ): Result<ImgBbUploadResult> = withContext(Dispatchers.IO) {
        try {
            val apiKey = BuildConfig.IMGBB_API_KEY.trim()
            if (apiKey.isEmpty() || apiKey == PLACEHOLDER_KEY) {
                return@withContext Result.failure(
                    IllegalStateException(
                        "ImgBB API Key is not configured yet. Add IMGBB_API_KEY in GitHub Secrets / AI Studio Secrets and rebuild, or paste an https:// image URL below."
                    )
                )
            }

            onProgress(0.15f)
            val fileName = queryFileName(context, uri)
            val compressedBytes = decodeAndCompressImage(context, uri)
                ?: return@withContext Result.failure(
                    IOException("Unable to read selected image from gallery.")
                )

            onProgress(0.45f)
            val base64Image = Base64.encodeToString(compressedBytes, Base64.NO_WRAP)

            val cleanName = fileName.substringBeforeLast('.').take(60).ifBlank { "thumb_${System.currentTimeMillis()}" }
            val formBody = FormBody.Builder()
                .add("key", apiKey)
                .add("image", base64Image)
                .add("name", cleanName)
                .build()

            val request = Request.Builder()
                .url("https://api.imgbb.com/1/upload")
                .post(formBody)
                .build()

            onProgress(0.72f)
            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val errMsg = parseImgBbError(rawBody)
                    val friendly = when {
                        errMsg.contains("key", ignoreCase = true) || response.code == 400 ->
                            "ImgBB rejected API key ($errMsg). Verify IMGBB_API_KEY in Secrets."
                        errMsg.isNotBlank() -> "ImgBB error: $errMsg"
                        else -> "ImgBB upload failed (HTTP ${response.code}). Check internet & IMGBB_API_KEY."
                    }
                    return@withContext Result.failure(IOException(friendly))
                }

                val root = JSONObject(rawBody)
                if (!root.optBoolean("success", false)) {
                    val errMsg = parseImgBbError(rawBody).ifBlank { "ImgBB upload unsuccessful." }
                    return@withContext Result.failure(IOException(errMsg))
                }

                val data = root.optJSONObject("data")
                    ?: return@withContext Result.failure(IOException("Missing data in ImgBB response."))

                val displayUrl = data.optString("display_url", "")
                    .ifBlank { data.optString("url", "") }
                    .trim()
                val thumbUrl = data.optJSONObject("thumb")?.optString("url", "")?.trim()
                    ?.takeIf { CoAdminSecurity.isValidHttpsUrl(it) }
                    ?: displayUrl

                if (!CoAdminSecurity.isValidHttpsUrl(displayUrl)) {
                    return@withContext Result.failure(IOException("ImgBB returned an invalid image URL."))
                }

                onProgress(1f)
                Result.success(
                    ImgBbUploadResult(
                        displayUrl = displayUrl,
                        thumbUrl = thumbUrl,
                        sizeBytes = data.optLong("size", compressedBytes.size.toLong()),
                        title = data.optString("title", fileName)
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseImgBbError(rawBody: String): String {
        return try {
            val obj = JSONObject(rawBody)
            obj.optJSONObject("error")?.optString("message", "").orEmpty()
        } catch (_: Exception) {
            ""
        }
    }

    private fun queryFileName(context: Context, uri: Uri): String {
        var name: String? = null
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) name = cursor.getString(idx)
            }
        }
        return (name?.takeIf { it.isNotBlank() } ?: "thumb_${System.currentTimeMillis()}.jpg")
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
    }

    private fun decodeAndCompressImage(context: Context, uri: Uri): ByteArray? {
        val resolver = context.contentResolver
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
            // Fallback: send raw bytes if BitmapFactory couldn't inspect bounds (e.g. WebP/PNG edge case)
            return resolver.openInputStream(uri)?.use { it.readBytes() }
        }

        var sampleSize = 1
        var halfW = boundsOpts.outWidth / 2
        var halfH = boundsOpts.outHeight / 2
        while ((halfW / sampleSize) >= MAX_IMAGE_DIMENSION_PX ||
            (halfH / sampleSize) >= MAX_IMAGE_DIMENSION_PX
        ) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val bitmap = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        return try {
            val output = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)
            output.toByteArray()
        } finally {
            bitmap.recycle()
        }
    }
}
