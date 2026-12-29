package com.example.ui.theme

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.themeDataStore by preferencesDataStore(name = "textbook_theme_prefs")

object ThemePreferences {
    private val DARK_MODE_KEY = booleanPreferencesKey("dark_mode_enabled")
    private val WELCOME_SEEN_KEY = booleanPreferencesKey("finzo_welcome_seen_v1")
    private val APP_LANGUAGE_KEY = stringPreferencesKey("app_language_code")
    private val NOTIFICATIONS_ENABLED_KEY = booleanPreferencesKey("notifications_enabled")
    private val CLOUDINARY_CLOUD_NAME_KEY = stringPreferencesKey("cloudinary_cloud_name")
    private val CLOUDINARY_UPLOAD_PRESET_KEY = stringPreferencesKey("cloudinary_upload_preset")

    const val DEFAULT_CLOUDINARY_CLOUD_NAME = "ik32chia"
    const val DEFAULT_CLOUDINARY_UPLOAD_PRESET = "ml_default"

    fun observeDarkMode(context: Context): Flow<Boolean?> =
        context.themeDataStore.data.map { prefs -> prefs[DARK_MODE_KEY] }

    suspend fun setDarkMode(context: Context, enabled: Boolean) {
        context.themeDataStore.edit { prefs ->
            prefs[DARK_MODE_KEY] = enabled
        }
    }

    fun observeNotificationsEnabled(context: Context): Flow<Boolean> =
        context.themeDataStore.data.map { prefs -> prefs[NOTIFICATIONS_ENABLED_KEY] ?: true }

    suspend fun setNotificationsEnabled(context: Context, enabled: Boolean) {
        context.themeDataStore.edit { prefs ->
            prefs[NOTIFICATIONS_ENABLED_KEY] = enabled
        }
    }

    fun observeWelcomeSeen(context: Context): Flow<Boolean> =
        context.themeDataStore.data.map { prefs -> prefs[WELCOME_SEEN_KEY] ?: false }

    suspend fun setWelcomeSeen(context: Context, seen: Boolean) {
        context.themeDataStore.edit { prefs ->
            prefs[WELCOME_SEEN_KEY] = seen
        }
    }

    fun observeLanguageCode(context: Context): Flow<String> =
        context.themeDataStore.data.map { prefs -> prefs[APP_LANGUAGE_KEY] ?: "en" }

    suspend fun setLanguageCode(context: Context, code: String) {
        context.themeDataStore.edit { prefs ->
            prefs[APP_LANGUAGE_KEY] = code
        }
    }

    fun observeCloudinaryCloudName(context: Context): Flow<String> =
        context.themeDataStore.data.map { prefs ->
            val saved = prefs[CLOUDINARY_CLOUD_NAME_KEY]?.trim()?.lowercase()
            when {
                saved.isNullOrBlank() || saved == "lk32chia" -> DEFAULT_CLOUDINARY_CLOUD_NAME
                else -> saved
            }
        }

    fun observeCloudinaryUploadPreset(context: Context): Flow<String> =
        context.themeDataStore.data.map { prefs ->
            prefs[CLOUDINARY_UPLOAD_PRESET_KEY]?.takeIf { it.isNotBlank() } ?: DEFAULT_CLOUDINARY_UPLOAD_PRESET
        }

    suspend fun saveCloudinaryConfig(context: Context, cloudName: String, uploadPreset: String) {
        val cleanCloud = cloudName.trim().lowercase().ifBlank { DEFAULT_CLOUDINARY_CLOUD_NAME }
        val cleanPreset = uploadPreset.trim().ifBlank { DEFAULT_CLOUDINARY_UPLOAD_PRESET }
        context.themeDataStore.edit { prefs ->
            prefs[CLOUDINARY_CLOUD_NAME_KEY] = cleanCloud
            prefs[CLOUDINARY_UPLOAD_PRESET_KEY] = cleanPreset
        }
    }
}

private val LightColorScheme = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = SurfaceWhite,
    primaryContainer = NavyContainer,
    onPrimaryContainer = OnNavyContainer,
    secondary = FinzoYellowDeep,
    onSecondary = FinzoCharcoal,
    secondaryContainer = FinzoYellowSoft,
    onSecondaryContainer = FinzoCharcoal,
    tertiary = FinzoYellow,
    onTertiary = FinzoCharcoal,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = OnAmberContainer,
    background = WarmWhiteBg,
    onBackground = DarkSlateText,
    surface = SurfaceWhite,
    onSurface = DarkSlateText,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = MutedSlateText,
    outline = OutlineLight,
    error = ErrorRed,
    errorContainer = ErrorContainerLight,
    onError = SurfaceWhite
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = Color(0xFF0C4A6E),
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = Color(0xFF0A3956),
    onSecondaryContainer = DarkTextPrimary,
    tertiary = DarkTertiary,
    onTertiary = OnAmberContainer,
    tertiaryContainer = Color(0xFF0C4A6E),
    onTertiaryContainer = Color(0xFFE0F2FE),
    background = DarkBg,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextMuted,
    outline = DarkOutline,
    error = ErrorRed,
    onError = SurfaceWhite
)

val TextbookShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TextbookTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = TextbookTypography,
        shapes = TextbookShapes,
        content = content
    )
}
