package com.example.util

import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

private const val DIRECT_GEMINI_TAG = "DirectGeminiApi"
private const val GEMINI_API_BASE = "https://generativelanguage.googleapis.com/v1beta/models"
private const val DEFAULT_KEY_PLACEHOLDER = "GEMINI_API_KEY_DEFAULT_VALUE"

private data class GeminiModelSpec(
    val modelName: String,
    val thinkingLevel: String?
)

private val MODEL_FAILOVER_CHAIN = listOf(
    GeminiModelSpec(modelName = "gemini-4-hydrogen", thinkingLevel = "LOW"),
    GeminiModelSpec(modelName = "gemini-3.8-flash", thinkingLevel = "LOW"),
    GeminiModelSpec(modelName = "gemini-3.5-flash-lite", thinkingLevel = "MINIMAL"),
    GeminiModelSpec(modelName = "gemini-flash-latest", thinkingLevel = null)
)

/**
 * Direct Gemini Developer API client authenticated with `BuildConfig.GEMINI_API_KEY`
 * (via `x-goog-api-key` header, supporting both `AQ.` and `AIza` keys).
 *
 * Used automatically whenever a valid `GEMINI_API_KEY` is configured via GitHub Secrets
 * or AI Studio Secrets so sideloaded phone APKs work without Firebase App Check attestation.
 */
object DirectGeminiApiClient {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(45, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .callTimeout(90, TimeUnit.SECONDS)
            .build()
    }

    private fun resolvedApiKey(): String {
        val raw = runCatching { BuildConfig.GEMINI_API_KEY }.getOrNull().orEmpty().trim()
        val cleaned = raw.removePrefix("GEMINI_API_KEY=").trim()
        return if (cleaned.isNotBlank() &&
            cleaned != DEFAULT_KEY_PLACEHOLDER &&
            cleaned.length >= 15
        ) {
            cleaned
        } else {
            ""
        }
    }

    fun hasConfiguredApiKey(): Boolean = resolvedApiKey().isNotEmpty()

    /**
     * Streams a text reply using SSE (`:streamGenerateContent?alt=sse`) with automatic model failover.
     */
    fun streamText(
        systemInstruction: String,
        userPrompt: String
    ): Flow<String> = flow {
        val apiKey = resolvedApiKey()
        if (apiKey.isEmpty()) {
            throw IllegalStateException("GEMINI_API_KEY is not configured.")
        }

        var lastError: Exception? = null
        for ((index, spec) in MODEL_FAILOVER_CHAIN.withIndex()) {
            currentCoroutineContext().ensureActive()
            val accumulated = StringBuilder()
            var emittedAny = false

            try {
                val payload = buildRequestPayload(
                    systemInstruction = systemInstruction,
                    userText = userPrompt,
                    pdfBytes = null,
                    responseSchema = null,
                    maxOutputTokens = 4096,
                    thinkingLevel = spec.thinkingLevel
                )
                val url = "$GEMINI_API_BASE/${spec.modelName}:streamGenerateContent?alt=sse"
                val request = Request.Builder()
                    .url(url)
                    .header("x-goog-api-key", apiKey)
                    .header("Accept", "text/event-stream")
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        val errBody = response.body?.string().orEmpty()
                        val apiErr = parseApiError(response.code, errBody)
                        if (shouldFailover(response.code, errBody) && index < MODEL_FAILOVER_CHAIN.lastIndex) {
                            Log.w(DIRECT_GEMINI_TAG, "Model ${spec.modelName} returned HTTP ${response.code}; failing over")
                            lastError = apiErr
                            return@use
                        }
                        throw apiErr
                    }

                    val body = response.body
                        ?: throw IOException("Empty streaming body from Gemini API.")

                    body.charStream().buffered().use { reader ->
                        var line: String? = reader.readLine()
                        while (line != null) {
                            currentCoroutineContext().ensureActive()
                            val trimmed = line.trim()
                            if (trimmed.startsWith("data:")) {
                                val dataPayload = trimmed.removePrefix("data:").trim()
                                if (dataPayload.isNotEmpty() && dataPayload != "[DONE]") {
                                    val delta = extractNonThoughtText(dataPayload)
                                    if (delta.isNotEmpty()) {
                                        accumulated.append(delta)
                                        emittedAny = true
                                        emit(accumulated.toString())
                                    }
                                }
                            }
                            line = reader.readLine()
                        }
                    }
                }

                if (emittedAny && accumulated.isNotBlank()) {
                    return@flow
                }
                if (lastError == null) {
                    lastError = IllegalStateException("AI returned an empty response. Please try again.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (emittedAny) {
                    throw e
                }
                lastError = e
                val retryable = e is IOException || isRetryableException(e)
                if (!retryable || index == MODEL_FAILOVER_CHAIN.lastIndex) {
                    throw e
                }
                Log.w(DIRECT_GEMINI_TAG, "Model ${spec.modelName} failed; trying next fallback", e)
            }
        }

        throw lastError ?: IllegalStateException("AI request failed. Please try again.")
    }.flowOn(Dispatchers.IO)

    /**
     * Generates structured JSON (supporting optional inline PDF bytes up to 18 MB)
     * using `:generateContent` with automatic model failover.
     */
    suspend fun generateStructuredJson(
        instructionText: String,
        extraText: String = "",
        pdfBytes: ByteArray? = null,
        responseSchema: JSONObject,
        maxOutputTokens: Int = 8192
    ): String = withContext(Dispatchers.IO) {
        val apiKey = resolvedApiKey()
        if (apiKey.isEmpty()) {
            throw IllegalStateException("GEMINI_API_KEY is not configured.")
        }

        val combinedText = buildString {
            appendLine(instructionText.trim())
            if (extraText.isNotBlank()) {
                appendLine()
                appendLine("ADDITIONAL / SOURCE TEXT:")
                append(extraText.trim().take(20000))
            }
        }

        var lastError: Exception? = null
        for ((index, spec) in MODEL_FAILOVER_CHAIN.withIndex()) {
            currentCoroutineContext().ensureActive()
            try {
                val payload = buildRequestPayload(
                    systemInstruction = null,
                    userText = combinedText,
                    pdfBytes = pdfBytes,
                    responseSchema = responseSchema,
                    maxOutputTokens = maxOutputTokens,
                    thinkingLevel = spec.thinkingLevel
                )
                val url = "$GEMINI_API_BASE/${spec.modelName}:generateContent"
                val request = Request.Builder()
                    .url(url)
                    .header("x-goog-api-key", apiKey)
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()

                val responseText = httpClient.newCall(request).execute().use { response ->
                    val rawBody = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val apiErr = parseApiError(response.code, rawBody)
                        if (shouldFailover(response.code, rawBody) && index < MODEL_FAILOVER_CHAIN.lastIndex) {
                            Log.w(DIRECT_GEMINI_TAG, "Model ${spec.modelName} returned HTTP ${response.code}; failing over")
                            lastError = apiErr
                            return@use null
                        }
                        throw apiErr
                    }
                    extractNonThoughtText(rawBody)
                }

                if (!responseText.isNullOrBlank()) {
                    return@withContext cleanJsonPayload(responseText)
                }
                if (lastError == null) {
                    lastError = IllegalStateException("AI returned an empty JSON response. Please try again.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                val retryable = e is IOException || isRetryableException(e)
                if (!retryable || index == MODEL_FAILOVER_CHAIN.lastIndex) {
                    throw e
                }
                Log.w(DIRECT_GEMINI_TAG, "Structured call failed on ${spec.modelName}; failing over", e)
            }
        }

        throw lastError ?: IllegalStateException("AI generation failed. Please try again.")
    }

    private fun buildRequestPayload(
        systemInstruction: String?,
        userText: String,
        pdfBytes: ByteArray?,
        responseSchema: JSONObject?,
        maxOutputTokens: Int,
        thinkingLevel: String?
    ): JSONObject {
        val parts = JSONArray()
        if (pdfBytes != null && pdfBytes.isNotEmpty()) {
            val base64Pdf = Base64.encodeToString(pdfBytes, Base64.NO_WRAP)
            parts.put(
                JSONObject().put(
                    "inline_data",
                    JSONObject()
                        .put("mime_type", "application/pdf")
                        .put("data", base64Pdf)
                )
            )
        }
        parts.put(JSONObject().put("text", userText))

        val userContent = JSONObject()
            .put("role", "user")
            .put("parts", parts)

        val genConfig = JSONObject()
            .put("maxOutputTokens", maxOutputTokens)

        if (responseSchema != null) {
            genConfig.put("responseMimeType", "application/json")
            genConfig.put("responseSchema", responseSchema)
        }
        if (!thinkingLevel.isNullOrBlank()) {
            genConfig.put(
                "thinkingConfig",
                JSONObject().put("thinkingLevel", thinkingLevel)
            )
        }

        val root = JSONObject()
            .put("contents", JSONArray().put(userContent))
            .put("generationConfig", genConfig)

        if (!systemInstruction.isNullOrBlank()) {
            root.put(
                "system_instruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", systemInstruction))
                )
            )
        }
        return root
    }

    private fun extractNonThoughtText(rawJson: String): String {
        return try {
            val obj = JSONObject(rawJson)
            val candidates = obj.optJSONArray("candidates") ?: return ""
            val sb = StringBuilder()
            for (i in 0 until candidates.length()) {
                val candidate = candidates.optJSONObject(i) ?: continue
                val content = candidate.optJSONObject("content") ?: continue
                val parts = content.optJSONArray("parts") ?: continue
                for (j in 0 until parts.length()) {
                    val part = parts.optJSONObject(j) ?: continue
                    if (part.optBoolean("thought", false)) continue
                    val text = part.optString("text", "")
                    if (text.isNotEmpty()) {
                        sb.append(text)
                    }
                }
            }
            sb.toString()
        } catch (_: Exception) {
            ""
        }
    }

    private fun cleanJsonPayload(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.startsWith("```")) {
            val withoutStart = trimmed
                .removePrefix("```json")
                .removePrefix("```JSON")
                .removePrefix("```")
                .trim()
            return withoutStart.removeSuffix("```").trim()
        }
        return trimmed
    }

    private fun shouldFailover(code: Int, body: String): Boolean {
        if (code == 404 || code == 429 || code == 500 || code == 502 || code == 503 || code == 504) {
            return true
        }
        if (code == 400) {
            val lower = body.lowercase()
            if ("thinking" in lower || "model" in lower || "not found" in lower || "not supported" in lower) {
                return true
            }
        }
        return false
    }

    private fun isRetryableException(e: Exception): Boolean {
        val msg = e.message.orEmpty().lowercase()
        return "429" in msg || "503" in msg || "504" in msg || "404" in msg ||
            "overloaded" in msg || "unavailable" in msg || "timeout" in msg || "quota" in msg
    }

    private fun parseApiError(code: Int, body: String): Exception {
        val serverMsg = runCatching {
            JSONObject(body).optJSONObject("error")?.optString("message", "").orEmpty()
        }.getOrDefault("").ifBlank { body.take(220) }

        return when (code) {
            401, 403 -> IllegalStateException(
                "Gemini API Key rejected (HTTP $code): ${serverMsg.ifBlank { "Check GEMINI_API_KEY secret." }}"
            )
            429 -> IllegalStateException(
                "Gemini API rate limit / quota reached (HTTP 429). Please retry in a moment. $serverMsg".trim()
            )
            else -> IllegalStateException(
                "Gemini API error (HTTP $code): ${serverMsg.ifBlank { "Request failed." }}"
            )
        }
    }
}
