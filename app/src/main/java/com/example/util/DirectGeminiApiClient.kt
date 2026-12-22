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
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

private const val DIRECT_GEMINI_TAG = "DirectGeminiApi"
private const val GEMINI_API_BASE = "https://generativelanguage.googleapis.com/v1beta/models"
private const val DEFAULT_KEY_PLACEHOLDER = "GEMINI_API_KEY_DEFAULT_VALUE"
private const val DISCOVERY_CACHE_MS = 15 * 60 * 1000L
private const val COOLDOWN_NOT_FOUND_MS = 30 * 60 * 1000L
private const val COOLDOWN_TRANSIENT_MS = 90 * 1000L
private const val COOLDOWN_QUOTA_MS = 60 * 1000L

private data class GeminiModelSpec(
    val modelName: String,
    val thinkingLevel: String?,
    val useStreamingSse: Boolean,
    val useResponseSchema: Boolean = true
)

/**
 * Interactive chat chain across distinct Gemini serving pools:
 * fast high-capacity flash-lite & flash models first, with unary fallbacks
 * so both mobile carrier SSE proxies and temporary HTTP 503 spikes fail over seamlessly.
 */
private val CHAT_MODEL_CHAIN = listOf(
    GeminiModelSpec(modelName = "gemini-2.5-flash-lite", thinkingLevel = null, useStreamingSse = true),
    GeminiModelSpec(modelName = "gemini-2.5-flash", thinkingLevel = null, useStreamingSse = false),
    GeminiModelSpec(modelName = "gemini-2.0-flash-lite", thinkingLevel = null, useStreamingSse = false),
    GeminiModelSpec(modelName = "gemini-2.0-flash", thinkingLevel = null, useStreamingSse = false),
    GeminiModelSpec(modelName = "gemini-3.5-flash-lite", thinkingLevel = "MINIMAL", useStreamingSse = false),
    GeminiModelSpec(modelName = "gemini-3.8-flash", thinkingLevel = "LOW", useStreamingSse = false),
    GeminiModelSpec(modelName = "gemini-2.5-pro", thinkingLevel = null, useStreamingSse = false),
    GeminiModelSpec(modelName = "gemini-flash-lite-latest", thinkingLevel = null, useStreamingSse = false),
    GeminiModelSpec(modelName = "gemini-flash-latest", thinkingLevel = null, useStreamingSse = false)
)

/**
 * Structured JSON chain across distinct, independent Gemini serving pools.
 * Uses ultra-fast flash-lite & flash models first (no heavy thinking overhead),
 * then pro/newer pools discovered dynamically via GET /v1beta/models.
 */
private val BASE_STRUCTURED_MODELS = listOf(
    GeminiModelSpec(modelName = "gemini-2.5-flash-lite", thinkingLevel = null, useStreamingSse = false, useResponseSchema = true),
    GeminiModelSpec(modelName = "gemini-2.5-flash", thinkingLevel = null, useStreamingSse = false, useResponseSchema = true),
    GeminiModelSpec(modelName = "gemini-2.0-flash", thinkingLevel = null, useStreamingSse = false, useResponseSchema = true),
    GeminiModelSpec(modelName = "gemini-2.0-flash-lite", thinkingLevel = null, useStreamingSse = false, useResponseSchema = false),
    GeminiModelSpec(modelName = "gemini-3.5-flash-lite", thinkingLevel = "MINIMAL", useStreamingSse = false, useResponseSchema = true),
    GeminiModelSpec(modelName = "gemini-3.8-flash", thinkingLevel = "LOW", useStreamingSse = false, useResponseSchema = true),
    GeminiModelSpec(modelName = "gemini-4-hydrogen", thinkingLevel = "LOW", useStreamingSse = false, useResponseSchema = true),
    GeminiModelSpec(modelName = "gemini-2.5-pro", thinkingLevel = null, useStreamingSse = false, useResponseSchema = false),
    GeminiModelSpec(modelName = "gemini-flash-lite-latest", thinkingLevel = null, useStreamingSse = false, useResponseSchema = false),
    GeminiModelSpec(modelName = "gemini-flash-latest", thinkingLevel = null, useStreamingSse = false, useResponseSchema = false)
)

private val EXCLUDED_MODEL_MARKERS = listOf(
    "embedding", "imagen", "veo", "tts", "audio", "live", "aqa", "bison", "gecko",
    "robotics", "computer-use", "deep-research", "learnlm", "nano"
)

/**
 * Direct Gemini Developer API client authenticated with `BuildConfig.GEMINI_API_KEY`
 * (via `x-goog-api-key` header, supporting both `AQ.` and `AIza` keys).
 *
 * Includes:
 * - Dynamic live model discovery (`GET /v1beta/models`) cached for 15 minutes
 * - Per-model cooldown cache so 503/404 models are skipped automatically
 * - Independent pool failover (strict schema -> plain JSON mode -> without thinkingConfig)
 * - Exponential backoff recovery passes during transient high-demand spikes
 */
object DirectGeminiApiClient {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val modelCooldownUntilMs = ConcurrentHashMap<String, Long>()

    @Volatile
    private var cachedDiscoveredModels: List<String> = emptyList()

    @Volatile
    private var lastDiscoveryTimeMs: Long = 0L

    private val chatHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .callTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    private val structuredHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(45, TimeUnit.SECONDS)
            .readTimeout(50, TimeUnit.SECONDS)
            .callTimeout(65, TimeUnit.SECONDS)
            .build()
    }

    private val discoveryHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .callTimeout(12, TimeUnit.SECONDS)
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

    private fun isCoolingDown(modelName: String): Boolean {
        val until = modelCooldownUntilMs[modelName] ?: return false
        return System.currentTimeMillis() < until
    }

    private fun markCooldown(modelName: String, code: Int) {
        val duration = when (code) {
            404 -> COOLDOWN_NOT_FOUND_MS
            429 -> COOLDOWN_QUOTA_MS
            500, 502, 503, 504 -> COOLDOWN_TRANSIENT_MS
            else -> return
        }
        modelCooldownUntilMs[modelName] = System.currentTimeMillis() + duration
    }

    private fun clearCooldown(modelName: String) {
        modelCooldownUntilMs.remove(modelName)
    }

    /**
     * Discovers live `generateContent`-capable Gemini models available for this API key.
     * Results are cached for 15 minutes and sorted so fast, high-capacity models come first.
     */
    private fun discoverAvailableModels(apiKey: String): List<String> {
        val now = System.currentTimeMillis()
        if (cachedDiscoveredModels.isNotEmpty() && (now - lastDiscoveryTimeMs) < DISCOVERY_CACHE_MS) {
            return cachedDiscoveredModels
        }
        return try {
            val request = Request.Builder()
                .url("$GEMINI_API_BASE?pageSize=100")
                .header("x-goog-api-key", apiKey)
                .header("Accept-Encoding", "identity")
                .get()
                .build()

            discoveryHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.w(DIRECT_GEMINI_TAG, "Model discovery HTTP ${response.code}")
                    return cachedDiscoveredModels
                }
                val body = response.body?.string().orEmpty()
                val root = JSONObject(body)
                val modelsArr = root.optJSONArray("models") ?: return cachedDiscoveredModels
                val usable = mutableListOf<String>()
                for (i in 0 until modelsArr.length()) {
                    val obj = modelsArr.optJSONObject(i) ?: continue
                    val rawName = obj.optString("name", "").removePrefix("models/").trim()
                    if (rawName.isBlank()) continue
                    val lower = rawName.lowercase()
                    if (!lower.startsWith("gemini-")) continue
                    if (EXCLUDED_MODEL_MARKERS.any { it in lower }) continue
                    val methods = obj.optJSONArray("supportedGenerationMethods") ?: continue
                    var supportsGenerate = false
                    for (j in 0 until methods.length()) {
                        if (methods.optString(j) == "generateContent") {
                            supportsGenerate = true
                            break
                        }
                    }
                    if (supportsGenerate) {
                        usable.add(rawName)
                    }
                }
                val sorted = usable.distinct().sortedBy { modelPriority(it) }
                if (sorted.isNotEmpty()) {
                    cachedDiscoveredModels = sorted
                    lastDiscoveryTimeMs = now
                    Log.d(DIRECT_GEMINI_TAG, "Discovered ${sorted.size} live Gemini models: ${sorted.take(8)}")
                }
                sorted
            }
        } catch (e: Exception) {
            Log.w(DIRECT_GEMINI_TAG, "Model discovery failed; using built-in chain", e)
            cachedDiscoveredModels
        }
    }

    private fun modelPriority(name: String): Int {
        val l = name.lowercase()
        return when {
            "flash-lite" in l && "preview" !in l && "exp" !in l -> 10
            "2.5-flash" == l -> 20
            "2.0-flash" == l -> 25
            "flash" in l && "preview" !in l && "exp" !in l && "latest" !in l -> 30
            "flash-lite" in l && "latest" !in l -> 35
            "flash" in l && "latest" !in l -> 40
            "pro" in l && "preview" !in l && "exp" !in l -> 50
            "flash-lite-latest" == l -> 60
            "flash-latest" == l -> 65
            else -> 80
        }
    }

    private fun buildEffectiveStructuredPlan(apiKey: String, forceDiscover: Boolean): List<GeminiModelSpec> {
        val discovered = if (forceDiscover || cachedDiscoveredModels.isNotEmpty()) {
            discoverAvailableModels(apiKey)
        } else {
            emptyList()
        }

        val combined = mutableListOf<GeminiModelSpec>()
        val seenNames = HashSet<String>()

        fun addSpec(spec: GeminiModelSpec) {
            if (seenNames.add(spec.modelName)) {
                combined.add(spec)
            }
        }

        // First put healthy built-in specs
        BASE_STRUCTURED_MODELS.forEach { addSpec(it) }

        // Add any extra discovered models (using safe null thinkingLevel and plain JSON mode)
        discovered.forEach { modelName ->
            val thinking = when {
                "gemini-4" in modelName -> "LOW"
                "3.8" in modelName -> "LOW"
                "3.5-flash-lite" in modelName -> "MINIMAL"
                else -> null
            }
            addSpec(
                GeminiModelSpec(
                    modelName = modelName,
                    thinkingLevel = thinking,
                    useStreamingSse = false,
                    useResponseSchema = false
                )
            )
        }

        // Always prioritize models NOT currently in cooldown; keep cooling ones as a last resort
        val healthy = combined.filterNot { isCoolingDown(it.modelName) }
        val cooling = combined.filter { isCoolingDown(it.modelName) }
        return if (healthy.isNotEmpty()) healthy + cooling.take(2) else combined
    }

    private fun buildEffectiveChatPlan(apiKey: String): List<GeminiModelSpec> {
        val discovered = if (cachedDiscoveredModels.isNotEmpty()) {
            cachedDiscoveredModels
        } else {
            emptyList()
        }
        val combined = mutableListOf<GeminiModelSpec>()
        val seen = HashSet<String>()
        CHAT_MODEL_CHAIN.forEach { if (seen.add(it.modelName)) combined.add(it) }
        discovered.forEach { name ->
            if (seen.add(name)) {
                combined.add(GeminiModelSpec(modelName = name, thinkingLevel = null, useStreamingSse = false))
            }
        }
        val healthy = combined.filterNot { isCoolingDown(it.modelName) }
        return if (healthy.isNotEmpty()) healthy else combined
    }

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

        var plan = buildEffectiveChatPlan(apiKey)
        var lastError: Exception? = null
        var didDiscover = cachedDiscoveredModels.isNotEmpty()
        var index = 0

        while (index < plan.size) {
            currentCoroutineContext().ensureActive()
            val spec = plan[index]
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
                        markCooldown(spec.modelName, response.code)
                        if (shouldFailover(response.code, errBody)) {
                            Log.w(DIRECT_GEMINI_TAG, "Chat model ${spec.modelName} HTTP ${response.code}; failing over")
                            lastError = apiErr
                            if (!didDiscover && (response.code == 404 || response.code == 503)) {
                                didDiscover = true
                                val fresh = discoverAvailableModels(apiKey)
                                if (fresh.isNotEmpty()) {
                                    val existingNames = plan.map { it.modelName }.toSet()
                                    val extras = fresh.filterNot { it in existingNames }.map {
                                        GeminiModelSpec(it, null, false)
                                    }
                                    plan = plan + extras
                                }
                            }
                            if (response.code == 429 || response.code == 503) {
                                retryDelayMs = 600L
                            }
                            return@use
                        }
                        throw apiErr
                    }

                    clearCooldown(spec.modelName)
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
                if (retryDelayMs > 0L && index < plan.lastIndex) {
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
                if (!retryable || index >= plan.lastIndex) {
                    throw e
                }
                Log.w(DIRECT_GEMINI_TAG, "Chat model ${spec.modelName} failed; trying next fallback", e)
            } finally {
                cancelHandle.dispose()
            }
            index++
        }

        throw lastError ?: IllegalStateException("AI request failed. Please try again.")
    }.flowOn(Dispatchers.IO)

    /**
     * Generates structured JSON (supporting optional inline PDF bytes up to 18 MB)
     * using `:generateContent` with live model discovery, cooldown caching,
     * multi-pool failover, and exponential backoff recovery passes.
     */
    suspend fun generateStructuredJson(
        instructionText: String,
        extraText: String = "",
        pdfBytes: ByteArray? = null,
        responseSchema: JSONObject,
        maxOutputTokens: Int = 8192,
        onStatus: ((String) -> Unit)? = null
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

        var plan = buildEffectiveStructuredPlan(apiKey, forceDiscover = false)
        var didDiscover = cachedDiscoveredModels.isNotEmpty()
        var lastError: Exception? = null
        var sawHighDemandSpike = false
        var sawAuthError = false

        // Up to 2 full passes: Pass 0 scans all healthy pools (plus dynamically discovered ones);
        // Pass 1 waits briefly with backoff and retries the fastest discovered models in plain JSON mode.
        for (pass in 0..1) {
            if (pass == 1) {
                if (!sawHighDemandSpike || sawAuthError) break
                val backoffMs = 2_500L
                Log.w(DIRECT_GEMINI_TAG, "Pass 0 hit high-demand spikes; retrying healthy pools after ${backoffMs}ms")
                onStatus?.invoke("AI server is busy — switching to backup server...")
                delay(backoffMs)
                currentCoroutineContext().ensureActive()

                val recoveryModels = (cachedDiscoveredModels + listOf("gemini-2.5-flash-lite", "gemini-2.5-flash", "gemini-2.0-flash"))
                    .distinct()
                    .take(4)
                plan = recoveryModels.map { name ->
                    GeminiModelSpec(
                        modelName = name,
                        thinkingLevel = null,
                        useStreamingSse = false,
                        useResponseSchema = false
                    )
                }
            }

            var index = 0
            while (index < plan.size) {
                currentCoroutineContext().ensureActive()
                val spec = plan[index]
                var activeCall: Call? = null
                val cancelHandle = currentCoroutineContext().job.invokeOnCompletion {
                    activeCall?.cancel()
                }
                var retryDelayMs = 0L

                try {
                    if (pass == 0 && index >= 1) {
                        onStatus?.invoke("Trying backup AI model (${index + 1}/${plan.size.coerceAtMost(8)})...")
                    }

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
                            if (response.code == 401 || response.code == 403) {
                                sawAuthError = true
                                throw apiErr
                            }
                            markCooldown(spec.modelName, response.code)
                            if (response.code == 429 || response.code == 503 || response.code == 504) {
                                sawHighDemandSpike = true
                                retryDelayMs = if (response.code == 429) 1_100L else 600L
                            }
                            if (shouldFailover(response.code, rawBody)) {
                                Log.w(DIRECT_GEMINI_TAG, "Structured model ${spec.modelName} HTTP ${response.code}; failing over")
                                if (response.code != 404 || lastError == null) {
                                    lastError = apiErr
                                }
                                // On the first 404 or 503, dynamically discover all live models on this key!
                                if (!didDiscover && (response.code == 404 || response.code == 503 || response.code == 429)) {
                                    didDiscover = true
                                    val fresh = discoverAvailableModels(apiKey)
                                    if (fresh.isNotEmpty()) {
                                        val alreadyPlanned = plan.map { it.modelName }.toSet()
                                        val extras = fresh.filterNot { it in alreadyPlanned }.map { name ->
                                            GeminiModelSpec(
                                                modelName = name,
                                                thinkingLevel = null,
                                                useStreamingSse = false,
                                                useResponseSchema = false
                                            )
                                        }
                                        if (extras.isNotEmpty()) {
                                            plan = plan + extras
                                        }
                                    }
                                }
                                return@use null
                            }
                            throw apiErr
                        }
                        clearCooldown(spec.modelName)
                        extractNonThoughtText(rawBody)
                    }

                    if (!responseText.isNullOrBlank()) {
                        return@withContext cleanJsonPayload(responseText)
                    }
                    if (retryDelayMs > 0L && index < plan.lastIndex) {
                        delay(retryDelayMs)
                    }
                    if (lastError == null) {
                        lastError = IllegalStateException("AI returned an empty JSON response. Please try again.")
                    }
                } catch (e: CancellationException) {
                    activeCall?.cancel()
                    throw e
                } catch (e: Exception) {
                    if (sawAuthError) throw e
                    if (lastError == null || "404" !in e.message.orEmpty()) {
                        lastError = e
                    }
                    val retryable = e is IOException || isRetryableException(e)
                    if (!retryable) {
                        throw e
                    }
                    Log.w(DIRECT_GEMINI_TAG, "Structured call failed on ${spec.modelName}; failing over", e)
                } finally {
                    cancelHandle.dispose()
                }
                index++
            }
        }

        if (sawHighDemandSpike) {
            throw IllegalStateException(
                "Gemini servers are temporarily busy right now (high traffic). Please wait 15–30 seconds and tap Retry."
            )
        }
        throw lastError ?: IllegalStateException("AI generation failed. Please try again.")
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
            if ("thinking" in lower || "model" in lower || "not found" in lower || "not supported" in lower || "schema" in lower) {
                return true
            }
        }
        return false
    }

    private fun isRetryableException(e: Exception): Boolean {
        val msg = e.message.orEmpty().lowercase()
        return "429" in msg || "503" in msg || "504" in msg || "404" in msg ||
            "overloaded" in msg || "unavailable" in msg || "timeout" in msg ||
            "quota" in msg || "high demand" in msg || "busy" in msg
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
                "Gemini API rate limit reached right now. Please wait 30 seconds and tap Retry."
            )
            503, 504 -> IllegalStateException(
                "Gemini servers are temporarily busy right now (high traffic). Please wait a few seconds and tap Retry."
            )
            else -> IllegalStateException(
                "Gemini API error (HTTP $code): ${serverMsg.ifBlank { "Request failed." }}"
            )
        }
    }
}
