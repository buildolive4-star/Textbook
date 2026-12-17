package com.example.util

import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.job
import kotlinx.coroutines.withContext
import okhttp3.Call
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
    val thinkingLevel: String?,
    val useStreamingSse: Boolean,
    val useResponseSchema: Boolean = true
)

/**
 * Interactive chat chain across active Gemini serving pools:
 * fast high-capacity flash-lite models first, with unary fallbacks
 * so both mobile carrier SSE proxies and temporary HTTP 503 spikes fail over seamlessly.
 */
private val CHAT_MODEL_CHAIN = listOf(
    GeminiModelSpec(modelName = "gemini-2.5-flash-lite", thinkingLevel = null, useStreamingSse = true),
    GeminiModelSpec(modelName = "gemini-3.5-flash-lite", thinkingLevel = "MINIMAL", useStreamingSse = true),
    GeminiModelSpec(modelName = "gemini-3.8-flash", thinkingLevel = "LOW", useStreamingSse = false),
    GeminiModelSpec(modelName = "gemini-2.5-flash", thinkingLevel = null, useStreamingSse = false),
    GeminiModelSpec(modelName = "gemini-flash-lite-latest", thinkingLevel = null, useStreamingSse = false),
    GeminiModelSpec(modelName = "gemini-flash-latest", thinkingLevel = null, useStreamingSse = false)
)

/**
 * Structured JSON chain across active, independent Gemini serving pools.
 * Starts with ultra-fast high-capacity flash-lite models (no thinking overhead),
 * then GA flash pools, and includes plain JSON-mode fallbacks (without strict constrained schema)
 * to stay immune to HTTP 503 spikes during peak hours.
 */
private val STRUCTURED_MODEL_CHAIN = listOf(
    GeminiModelSpec(modelName = "gemini-2.5-flash-lite", thinkingLevel = null, useStreamingSse = false, useResponseSchema = true),
    GeminiModelSpec(modelName = "gemini-3.5-flash-lite", thinkingLevel = "MINIMAL", useStreamingSse = false, useResponseSchema = true),
    GeminiModelSpec(modelName = "gemini-2.5-flash", thinkingLevel = null, useStreamingSse = false, useResponseSchema = true),
    GeminiModelSpec(modelName = "gemini-3.8-flash", thinkingLevel = "LOW", useStreamingSse = false, useResponseSchema = true),
    GeminiModelSpec(modelName = "gemini-4-hydrogen", thinkingLevel = "LOW", useStreamingSse = false, useResponseSchema = true),
    GeminiModelSpec(modelName = "gemini-flash-lite-latest", thinkingLevel = null, useStreamingSse = false, useResponseSchema = false),
    GeminiModelSpec(modelName = "gemini-flash-latest", thinkingLevel = null, useStreamingSse = false, useResponseSchema = false)
)

private val STRUCTURED_RECOVERY_CHAIN = listOf(
    GeminiModelSpec(modelName = "gemini-2.5-flash-lite", thinkingLevel = null, useStreamingSse = false, useResponseSchema = false),
    GeminiModelSpec(modelName = "gemini-3.5-flash-lite", thinkingLevel = "MINIMAL", useStreamingSse = false, useResponseSchema = false),
    GeminiModelSpec(modelName = "gemini-3.8-flash", thinkingLevel = "LOW", useStreamingSse = false, useResponseSchema = false)
)

/**
 * Direct Gemini Developer API client authenticated with `BuildConfig.GEMINI_API_KEY`
 * (via `x-goog-api-key` header, supporting both `AQ.` and `AIza` keys).
 *
 * Uses `Accept-Encoding: identity` + Okio `BufferedSource` for unbuffered real-time SSE,
 * tight per-attempt socket timeouts with cooperative `Call.cancel()`, and automatic multi-pool
 * failover with backoff so slow/roaming networks and HTTP 503 spikes succeed reliably.
 */
object DirectGeminiApiClient {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val chatHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .callTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private val structuredHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .readTimeout(55, TimeUnit.SECONDS)
            .callTimeout(75, TimeUnit.SECONDS)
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
     * Streams a text reply using unbuffered SSE (`Accept-Encoding: identity` + Okio `BufferedSource`)
     * with automatic failover to fast unary `:generateContent` if streaming stalls or fails.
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
        for ((index, spec) in CHAT_MODEL_CHAIN.withIndex()) {
            currentCoroutineContext().ensureActive()
            val accumulated = StringBuilder()
            var emittedAny = false
            var activeCall: Call? = null
            val cancelHandle = currentCoroutineContext().job.invokeOnCompletion {
                activeCall?.cancel()
            }

            try {
                val payload = buildRequestPayload(
                    systemInstruction = systemInstruction,
                    userText = userPrompt,
                    base64Pdf = null,
                    responseSchema = null,
                    forceJsonMimeType = false,
                    maxOutputTokens = 4096,
                    thinkingLevel = spec.thinkingLevel
                )
                val endpoint = if (spec.useStreamingSse) {
                    "$GEMINI_API_BASE/${spec.modelName}:streamGenerateContent?alt=sse"
                } else {
                    "$GEMINI_API_BASE/${spec.modelName}:generateContent"
                }
                val requestBuilder = Request.Builder()
                    .url(endpoint)
                    .header("x-goog-api-key", apiKey)
                    .header("Accept-Encoding", "identity")
                    .post(payload.toString().toRequestBody(jsonMediaType))

                if (spec.useStreamingSse) {
                    requestBuilder.header("Accept", "text/event-stream")
                }

                val call = chatHttpClient.newCall(requestBuilder.build())
                activeCall = call

                var retryDelayMs = 0L
                call.execute().use { response ->
                    if (!response.isSuccessful) {
                        val errBody = response.body?.string().orEmpty()
                        val apiErr = parseApiError(response.code, errBody)
                        if (shouldFailover(response.code, errBody) && index < CHAT_MODEL_CHAIN.lastIndex) {
                            Log.w(DIRECT_GEMINI_TAG, "Chat model ${spec.modelName} HTTP ${response.code}; failing over")
                            lastError = apiErr
                            if (response.code == 429 || response.code == 503) {
                                retryDelayMs = 500L
                            }
                            return@use
                        }
                        throw apiErr
                    }

                    val body = response.body
                        ?: throw IOException("Empty response body from Gemini API.")

                    if (spec.useStreamingSse) {
                        val source = body.source()
                        while (!source.exhausted()) {
                            currentCoroutineContext().ensureActive()
                            val line = source.readUtf8Line() ?: break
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
                        }
                    } else {
                        val rawJson = body.string()
                        val fullText = extractNonThoughtText(rawJson)
                        if (fullText.isNotBlank()) {
                            accumulated.append(fullText)
                            emittedAny = true
                            emit(fullText)
                        }
                    }
                }

                if (emittedAny && accumulated.isNotBlank()) {
                    return@flow
                }
                if (retryDelayMs > 0L) {
                    delay(retryDelayMs)
                }
                if (lastError == null) {
                    lastError = IllegalStateException("AI returned an empty response. Please try again.")
                }
            } catch (e: CancellationException) {
                activeCall?.cancel()
                throw e
            } catch (e: Exception) {
                if (emittedAny) {
                    throw e
                }
                lastError = e
                val retryable = e is IOException || isRetryableException(e)
                if (!retryable || index == CHAT_MODEL_CHAIN.lastIndex) {
                    throw e
                }
                Log.w(DIRECT_GEMINI_TAG, "Chat model ${spec.modelName} failed; trying next fallback", e)
            } finally {
                cancelHandle.dispose()
            }
        }

        throw lastError ?: IllegalStateException("AI request failed. Please try again.")
    }.flowOn(Dispatchers.IO)

    /**
     * Generates structured JSON (supporting optional inline PDF bytes up to 18 MB)
     * using `:generateContent` with automatic model failover and cooperative cancellation.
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

        // Encode inline PDF once so multi-model failover does not re-allocate Base64 memory
        val encodedPdf = if (pdfBytes != null && pdfBytes.isNotEmpty()) {
            Base64.encodeToString(pdfBytes, Base64.NO_WRAP)
        } else {
            null
        }

        val combinedText = buildString {
            appendLine(instructionText.trim())
            if (extraText.isNotBlank()) {
                appendLine()
                appendLine("ADDITIONAL / SOURCE TEXT:")
                append(extraText.trim().take(20000))
            }
        }

        val attemptPlan = STRUCTURED_MODEL_CHAIN + STRUCTURED_RECOVERY_CHAIN
        var lastError: Exception? = null
        var primaryHighDemandError: Exception? = null
        var sawHighDemandSpike = false

        for ((index, spec) in attemptPlan.withIndex()) {
            currentCoroutineContext().ensureActive()
            if (index == STRUCTURED_MODEL_CHAIN.size) {
                if (!sawHighDemandSpike) break
                Log.w(DIRECT_GEMINI_TAG, "All pools hit transient spike; waiting 3s for recovery pass")
                delay(3_000L)
                currentCoroutineContext().ensureActive()
            }

            var activeCall: Call? = null
            val cancelHandle = currentCoroutineContext().job.invokeOnCompletion {
                activeCall?.cancel()
            }
            var retryDelayMs = 0L
            try {
                val payload = buildRequestPayload(
                    systemInstruction = null,
                    userText = combinedText,
                    base64Pdf = encodedPdf,
                    responseSchema = if (spec.useResponseSchema) responseSchema else null,
                    forceJsonMimeType = true,
                    maxOutputTokens = maxOutputTokens,
                    thinkingLevel = spec.thinkingLevel
                )
                val url = "$GEMINI_API_BASE/${spec.modelName}:generateContent"
                val request = Request.Builder()
                    .url(url)
                    .header("x-goog-api-key", apiKey)
                    .header("Accept-Encoding", "identity")
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()

                val call = structuredHttpClient.newCall(request)
                activeCall = call

                val responseText = call.execute().use { response ->
                    val rawBody = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val apiErr = parseApiError(response.code, rawBody)
                        if (response.code == 429 || response.code == 503) {
                            sawHighDemandSpike = true
                            if (primaryHighDemandError == null) {
                                primaryHighDemandError = apiErr
                            }
                            retryDelayMs = 800L
                        }
                        if (shouldFailover(response.code, rawBody) && index < attemptPlan.lastIndex) {
                            Log.w(DIRECT_GEMINI_TAG, "Structured model ${spec.modelName} HTTP ${response.code}; failing over")
                            if (response.code != 404 || lastError == null) {
                                lastError = apiErr
                            }
                            return@use null
                        }
                        throw apiErr
                    }
                    extractNonThoughtText(rawBody)
                }

                if (!responseText.isNullOrBlank()) {
                    return@withContext cleanJsonPayload(responseText)
                }
                if (retryDelayMs > 0L && index < attemptPlan.lastIndex) {
                    delay(retryDelayMs)
                }
                if (lastError == null) {
                    lastError = IllegalStateException("AI returned an empty JSON response. Please try again.")
                }
            } catch (e: CancellationException) {
                activeCall?.cancel()
                throw e
            } catch (e: Exception) {
                if (lastError == null || "404" !in e.message.orEmpty()) {
                    lastError = e
                }
                val retryable = e is IOException || isRetryableException(e)
                if (!retryable || index == attemptPlan.lastIndex) {
                    throw primaryHighDemandError ?: lastError ?: e
                }
                Log.w(DIRECT_GEMINI_TAG, "Structured call failed on ${spec.modelName}; failing over", e)
            } finally {
                cancelHandle.dispose()
            }
        }

        throw primaryHighDemandError ?: lastError ?: IllegalStateException("AI generation failed. Please try again.")
    }

    private fun buildRequestPayload(
        systemInstruction: String?,
        userText: String,
        base64Pdf: String?,
        responseSchema: JSONObject?,
        forceJsonMimeType: Boolean,
        maxOutputTokens: Int,
        thinkingLevel: String?
    ): JSONObject {
        val parts = JSONArray()
        if (!base64Pdf.isNullOrEmpty()) {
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

        if (responseSchema != null || forceJsonMimeType) {
            genConfig.put("responseMimeType", "application/json")
        }
        if (responseSchema != null) {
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
        var cleaned = raw.trim()
        if (cleaned.startsWith("```")) {
            cleaned = cleaned
                .removePrefix("```json")
                .removePrefix("```JSON")
                .removePrefix("```")
                .trim()
                .removeSuffix("```")
                .trim()
        }
        val firstBrace = cleaned.indexOf('{')
        val lastBrace = cleaned.lastIndexOf('}')
        if (firstBrace >= 0 && lastBrace > firstBrace) {
            return cleaned.substring(firstBrace, lastBrace + 1).trim()
        }
        return cleaned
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
