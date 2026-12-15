package com.example.data.firebase

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.example.R
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import kotlinx.coroutines.tasks.await

private const val TAG = "AppCheckInit"
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val LAST_INTENT_TOKEN_KEY = "com.example.LAST_INTENT_DEBUG_TOKEN"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"
private const val DUMMY_TOKEN_PREFIX = "eyJlcnJvciI"

@Volatile
private var installedProviderMode: String? = null

@Volatile
private var installedDebugToken: String? = null

@Volatile
var installedAppCheckLabel: String = "Uninitialized"
    private set

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        val appContext = context.applicationContext ?: context
        // 1. Ensure FirebaseApp is initialized
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            FirebaseApp.initializeApp(appContext)
        }

        if (BuildConfig.DEBUG) {
            val persistenceKey = FirebaseApp.getInstance().persistenceKey
            val prefs = appContext.getSharedPreferences(
                "$DEBUG_STORE_PREFIX$persistenceKey",
                Context.MODE_PRIVATE
            )
            // 2. Debug: Read debug token from Intent extra (provided by AI Studio streaming emulator / CI)
            val intentToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)

            if (!intentToken.isNullOrEmpty()) {
                // CRITICAL: MUST use commit() instead of apply() so the secret is written
                // synchronously before DebugAppCheckProviderFactory reads it.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, intentToken)
                    .putString(LAST_INTENT_TOKEN_KEY, intentToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully.")
                installDebugProvider(
                    mode = "DEBUG_INTENT",
                    label = "Debug Token (Intent)",
                    token = intentToken
                )
            } else {
                val trustedToken = prefs.getString(LAST_INTENT_TOKEN_KEY, null)
                val savedSecret = prefs.getString(DEBUG_SECRET_KEY, null)
                if (!trustedToken.isNullOrEmpty() && trustedToken == savedSecret) {
                    installDebugProvider(
                        mode = "DEBUG_SAVED",
                        label = "Debug Token (Saved)",
                        token = trustedToken
                    )
                } else {
                    // Physical Android phones running exported app-debug.apk have no emulator debug token.
                    // Clear any stale auto-generated debug UUID and attest via reCAPTCHA Enterprise.
                    if (!savedSecret.isNullOrEmpty()) {
                        prefs.edit().remove(DEBUG_SECRET_KEY).commit()
                    }
                    Log.i(TAG, "No emulator debug token; installing reCAPTCHA App Check provider.")
                    if (!installRecaptchaProvider(appContext)) {
                        installDebugProvider(
                            mode = "DEBUG_FALLBACK",
                            label = "Debug Fallback",
                            token = null
                        )
                        Log.w(TAG, "reCAPTCHA key missing; fell back to DebugAppCheckProviderFactory.")
                    }
                }
            }
        } else {
            // 3. Release: Look up recaptcha_site_key safely without throwing Resources.NotFoundException
            installRecaptchaProvider(appContext)
        }
    } catch (e: Exception) {
        // Log explicitly to keep App Check attestation failures visible
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

private fun installDebugProvider(mode: String, label: String, token: String?) {
    if (installedProviderMode == mode && installedDebugToken == token) return
    val appCheck = FirebaseAppCheck.getInstance()
    appCheck.setTokenAutoRefreshEnabled(true)
    appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
    installedProviderMode = mode
    installedDebugToken = token
    installedAppCheckLabel = label
    lastAppCheckError = null
    Log.d(TAG, "DebugAppCheckProviderFactory installed ($label).")
}

private fun installRecaptchaProvider(context: Context): Boolean {
    if (installedProviderMode == "RECAPTCHA") return true
    val resId = context.resources.getIdentifier(
        RECAPTCHA_SITE_KEY_RES,
        "string",
        context.packageName
    ).let { id -> if (id != 0) id else R.string.recaptcha_site_key }
    val siteKey = runCatching { context.getString(resId) }.getOrNull().orEmpty()
    if (siteKey.isBlank()) {
        Log.e(TAG, "recaptcha_site_key resource string is blank or missing.")
        return false
    }
    val appCheck = FirebaseAppCheck.getInstance()
    appCheck.setTokenAutoRefreshEnabled(true)
    appCheck.installAppCheckProviderFactory(
        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
    )
    installedProviderMode = "RECAPTCHA"
    installedDebugToken = null
    installedAppCheckLabel = "reCAPTCHA Enterprise"
    lastAppCheckError = null
    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
    return true
}

@Volatile
private var lastAppCheckError: String? = null

private fun formatAppCheckError(prefix: String, reason: String): String {
    val lower = reason.lowercase()
    return if ("403" in lower || "attestation" in lower) {
        "$prefix ($installedAppCheckLabel): $reason\n\nHint: Sideloaded debug APKs on phones are blocked by Google App Check attestation. Test in AI Studio Emulator or install a Play-distributed Release build."
    } else {
        "$prefix ($installedAppCheckLabel): $reason"
    }
}

/**
 * Ensures an App Check token is obtainable before invoking Firebase AI Logic.
 * Preserves the exact underlying provider/HTTP error instead of triggering
 * RetryManager's "Too many attempts." backoff via an immediate second call.
 */
suspend fun verifyOrRefreshAppCheck(): Result<String> {
    return try {
        val appCheck = FirebaseAppCheck.getInstance()
        val result = appCheck.getToken(false).await()
        val err = result.error
        if (err == null && result.token.isNotBlank() && !result.token.startsWith(DUMMY_TOKEN_PREFIX)) {
            lastAppCheckError = null
            return Result.success(result.token)
        }
        val rawReason = err?.localizedMessage ?: err?.message ?: err?.javaClass?.simpleName ?: "Unknown App Check error"
        if ("too many attempts" !in rawReason.lowercase()) {
            lastAppCheckError = rawReason
        }
        val effectiveReason = lastAppCheckError ?: rawReason
        Log.e(TAG, "App Check token failed ($installedAppCheckLabel): $effectiveReason", err)
        Result.failure(
            IllegalStateException(formatAppCheckError("App Check failed", effectiveReason), err)
        )
    } catch (e: Exception) {
        val rawReason = e.localizedMessage ?: e.javaClass.simpleName
        if ("too many attempts" !in rawReason.lowercase()) {
            lastAppCheckError = rawReason
        }
        val effectiveReason = lastAppCheckError ?: rawReason
        Log.e(TAG, "verifyOrRefreshAppCheck failed ($installedAppCheckLabel): $effectiveReason", e)
        Result.failure(
            IllegalStateException(formatAppCheckError("App Check failed", effectiveReason), e)
        )
    }
}

suspend fun forceRefreshAppCheckToken(): Result<String> {
    return try {
        val result = FirebaseAppCheck.getInstance().getToken(true).await()
        val err = result.error
        if (err == null && result.token.isNotBlank() && !result.token.startsWith(DUMMY_TOKEN_PREFIX)) {
            lastAppCheckError = null
            Result.success(result.token)
        } else {
            val rawReason = err?.localizedMessage ?: err?.message ?: "Token refresh returned invalid token"
            if ("too many attempts" !in rawReason.lowercase()) {
                lastAppCheckError = rawReason
            }
            val effectiveReason = lastAppCheckError ?: rawReason
            Result.failure(
                IllegalStateException(formatAppCheckError("App Check refresh failed", effectiveReason), err)
            )
        }
    } catch (e: Exception) {
        val rawReason = e.localizedMessage ?: e.javaClass.simpleName
        Result.failure(
            IllegalStateException(
                formatAppCheckError("App Check refresh failed", lastAppCheckError ?: rawReason),
                e
            )
        )
    }
}
