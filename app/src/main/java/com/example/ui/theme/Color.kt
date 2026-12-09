package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Finzo Signature Yellow-Based Brand Palette (Vibrant Finzo Yellow, Rich Marigold Gold, Warm Charcoal & Sunlit Cream)
val FinzoYellow = Color(0xFFFABD02)
val FinzoYellowBright = Color(0xFFFFE047)
val FinzoYellowDeep = Color(0xFFD49200)
val FinzoAmberText = Color(0xFFA66B00)
val FinzoCharcoal = Color(0xFF171306)
val FinzoEspresso = Color(0xFF241D09)
val FinzoCreamBg = Color(0xFFFFFDF0)
val FinzoYellowSoft = Color(0xFFFFF2B2)
val FinzoYellowCard = Color(0xFFFFF7D6)
val FinzoYellowOutline = Color(0xFFE5CC6E)

// Core Semantic Brand Tokens (mapped to Finzo Yellow & Warm Charcoal across all screens)
val NavyPrimary = Color(0xFFB37400)
val NavyDark = Color(0xFF1C1606)
val NavyLight = Color(0xFFFABD02)
val NavyContainer = Color(0xFFFFEC99)
val OnNavyContainer = Color(0xFF2B1C00)

val EmeraldSecondary = Color(0xFF0E9F6E)
val EmeraldDark = Color(0xFF067A53)
val EmeraldContainer = Color(0xFFD1FAE5)
val OnEmeraldContainer = Color(0xFF064E3B)

val AmberAccent = Color(0xFFF59E0B)
val AmberContainer = Color(0xFFFEF3C7)
val OnAmberContainer = Color(0xFF452300)

// Extra Harmonious Accents (Warm Golden-Yellow Friendly)
val ElectricCyan = Color(0xFFE5A100)
val VividCoral = Color(0xFFEF4444)
val RoyalPurple = Color(0xFFD98B00)
val SunsetOrange = Color(0xFFEA580C)
val GoldMedal = Color(0xFFFABD02)
val SilverMedal = Color(0xFF94A3B8)
val BronzeMedal = Color(0xFFCD7F32)

// Finzo Welcome / Luxury Yellow + Charcoal + White Palette (aliases preserved for clean compatibility)
val KewalBlack = Color(0xFF141106)
val KewalObsidian = Color(0xFF1E190A)
val KewalGlassSurface = Color(0xEB231D0B)
val KewalGold = Color(0xFFFABD02)
val KewalGoldBright = Color(0xFFFFE152)
val KewalGoldDeep = Color(0xFFD49200)
val KewalWhite = Color(0xFFFFFFFF)
val KewalMutedText = Color(0xFFD4C99E)

val WarmWhiteBg = Color(0xFFFFFDF0)
val SurfaceWhite = Color(0xFFFFFFFF)
val SurfaceVariantLight = Color(0xFFFFF4C7)
val OutlineLight = Color(0xFFE5CC6E)
val DarkSlateText = Color(0xFF1A1508)
val MutedSlateText = Color(0xFF6B5D36)

// Dark Mode Palette (Warm Obsidian Charcoal + Luminous Finzo Yellow)
val DarkBg = Color(0xFF121007)
val DarkSurface = Color(0xFF1C180C)
val DarkSurfaceVariant = Color(0xFF2A2413)
val DarkPrimary = Color(0xFFFABD02)
val DarkOnPrimary = Color(0xFF1A1404)
val DarkSecondary = Color(0xFFFFDF5D)
val DarkOnSecondary = Color(0xFF261C00)
val DarkTertiary = Color(0xFFF59E0B)
val DarkTextPrimary = Color(0xFFFFFBEB)
val DarkTextMuted = Color(0xFFCBBF94)
val DarkOutline = Color(0xFF544720)

// Reader Sepia Palette
val SepiaBg = Color(0xFFF7F0E2)
val SepiaSurface = Color(0xFFEDE2CC)
val SepiaText = Color(0xFF3B2F21)

// Subject-wise Vibrant Color Coding (harmonized with Finzo Yellow theme)
val SubjectMathColor = Color(0xFFB37400)       // Maths (Rich Marigold Gold)
val SubjectScienceColor = Color(0xFF0D9488)    // Science (Vibrant Teal)
val SubjectEnglishColor = Color(0xFFD97706)    // English (Warm Ochre Amber)
val SubjectHindiColor = Color(0xFFEA580C)      // Hindi / Current Affairs (Sunset Orange)
val SubjectSocialColor = Color(0xFFDC2626)     // General Studies / Social (Crimson)
val SubjectComputerColor = Color(0xFF2563EB)   // Computer / Logic (Cobalt Blue)

val ErrorRed = Color(0xFFE11D48)
val ErrorContainerLight = Color(0xFFFFE4E6)
val SuccessGreen = Color(0xFF10B981)

fun subjectColor(subject: String): Color {
    val s = subject.lowercase()
    return when {
        "quant" in s || "math" in s -> SubjectMathColor
        "reason" in s || "logic" in s || "computer" in s -> SubjectComputerColor
        "science" in s || "physic" in s || "chem" in s || "bio" in s -> SubjectScienceColor
        "english" in s || "verbal" in s -> SubjectEnglishColor
        "current" in s || "hindi" in s || "economy" in s -> SubjectHindiColor
        "general studies" in s || "gk" in s || "polity" in s || "history" in s || "geography" in s || "social" in s -> SubjectSocialColor
        else -> FinzoYellowDeep
    }
}

fun subjectGradient(subject: String): List<Color> {
    val s = subject.lowercase()
    return when {
        "quant" in s || "math" in s -> listOf(Color(0xFFB37400), Color(0xFFFABD02))
        "reason" in s || "logic" in s || "computer" in s -> listOf(Color(0xFF1D4ED8), Color(0xFF3B82F6))
        "science" in s || "physic" in s || "chem" in s || "bio" in s -> listOf(Color(0xFF047857), Color(0xFF10B981))
        "english" in s || "verbal" in s -> listOf(Color(0xFFB45309), Color(0xFFF59E0B))
        "current" in s || "hindi" in s || "economy" in s -> listOf(Color(0xFFC2410C), Color(0xFFFB923C))
        "general studies" in s || "gk" in s || "polity" in s || "history" in s || "geography" in s || "social" in s -> listOf(Color(0xFFB91C1C), Color(0xFFEF4444))
        else -> listOf(Color(0xFF9A6500), Color(0xFFFABD02))
    }
}

fun examBadgeColor(exam: String): Color {
    val e = exam.lowercase()
    return when {
        "ssc" in e -> Color(0xFFB37400)
        "upsc" in e -> Color(0xFFB91C1C)
        "bank" in e || "ibps" in e || "sbi" in e -> Color(0xFF047857)
        "rail" in e || "rrb" in e -> Color(0xFFEA580C)
        "neet" in e -> Color(0xFF0D9488)
        "jee" in e -> Color(0xFFD97706)
        "defence" in e || "nda" in e || "cds" in e -> Color(0xFF1D4ED8)
        else -> FinzoYellowDeep
    }
}
