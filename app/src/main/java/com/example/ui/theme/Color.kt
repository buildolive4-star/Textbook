package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Signature Sky Blue Brand Palette (Vibrant Sky Blue, Crisp Cerulean, Deep Ocean Navy & Airy Ice-Sky)
val FinzoYellow = Color(0xFF38BDF8)
val FinzoYellowBright = Color(0xFF7DD3FC)
val FinzoYellowDeep = Color(0xFF0EA5E9)
val FinzoAmberText = Color(0xFF0369A1)
val FinzoCharcoal = Color(0xFF082F49)
val FinzoEspresso = Color(0xFF0C4A6E)
val FinzoCreamBg = Color(0xFFF0F9FF)
val FinzoYellowSoft = Color(0xFFBAE6FD)
val FinzoYellowCard = Color(0xFFE0F2FE)
val FinzoYellowOutline = Color(0xFF7DD3FC)

// Core Semantic Brand Tokens (mapped to Sky Blue & Deep Ocean Navy across all screens)
val NavyPrimary = Color(0xFF0369A1)
val NavyDark = Color(0xFF082F49)
val NavyLight = Color(0xFF38BDF8)
val NavyContainer = Color(0xFFBAE6FD)
val OnNavyContainer = Color(0xFF082F49)

val EmeraldSecondary = Color(0xFF0E9F6E)
val EmeraldDark = Color(0xFF067A53)
val EmeraldContainer = Color(0xFFD1FAE5)
val OnEmeraldContainer = Color(0xFF064E3B)

val AmberAccent = Color(0xFF0284C7)
val AmberContainer = Color(0xFFE0F2FE)
val OnAmberContainer = Color(0xFF082F49)

// Extra Harmonious Accents (Sky Blue Friendly)
val ElectricCyan = Color(0xFF0284C7)
val VividCoral = Color(0xFFEF4444)
val RoyalPurple = Color(0xFF2563EB)
val SunsetOrange = Color(0xFFEA580C)
val GoldMedal = Color(0xFFF59E0B)
val SilverMedal = Color(0xFF94A3B8)
val BronzeMedal = Color(0xFFCD7F32)

// Welcome / Sky Blue + Deep Navy + Crisp White Palette (aliases preserved for clean compatibility)
val KewalBlack = Color(0xFF061E30)
val KewalObsidian = Color(0xFF0A2C47)
val KewalGlassSurface = Color(0xEB0B3556)
val KewalGold = Color(0xFF38BDF8)
val KewalGoldBright = Color(0xFF7DD3FC)
val KewalGoldDeep = Color(0xFF0284C7)
val KewalWhite = Color(0xFFFFFFFF)
val KewalMutedText = Color(0xFFBAE6FD)

val WarmWhiteBg = Color(0xFFF0F9FF)
val SurfaceWhite = Color(0xFFFFFFFF)
val SurfaceVariantLight = Color(0xFFE0F2FE)
val OutlineLight = Color(0xFF93C5FD)
val DarkSlateText = Color(0xFF0C2438)
val MutedSlateText = Color(0xFF47637A)

// Dark Mode Palette (Deep Night Sky + Luminous Sky Blue)
val DarkBg = Color(0xFF061523)
val DarkSurface = Color(0xFF0B2236)
val DarkSurfaceVariant = Color(0xFF12324D)
val DarkPrimary = Color(0xFF38BDF8)
val DarkOnPrimary = Color(0xFF041D2E)
val DarkSecondary = Color(0xFF7DD3FC)
val DarkOnSecondary = Color(0xFF082F49)
val DarkTertiary = Color(0xFF0EA5E9)
val DarkTextPrimary = Color(0xFFF0F9FF)
val DarkTextMuted = Color(0xFF94B8D4)
val DarkOutline = Color(0xFF1E496E)

// Reader Sepia Palette
val SepiaBg = Color(0xFFF7F0E2)
val SepiaSurface = Color(0xFFEDE2CC)
val SepiaText = Color(0xFF3B2F21)

// Subject-wise Vibrant Color Coding (harmonized with Sky Blue theme)
val SubjectMathColor = Color(0xFF0284C7)       // Maths (Vibrant Sky Cerulean)
val SubjectScienceColor = Color(0xFF0D9488)    // Science (Vibrant Teal)
val SubjectEnglishColor = Color(0xFF0369A1)    // English (Deep Ocean Sky)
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
        "quant" in s || "math" in s -> listOf(Color(0xFF0369A1), Color(0xFF38BDF8))
        "reason" in s || "logic" in s || "computer" in s -> listOf(Color(0xFF1D4ED8), Color(0xFF3B82F6))
        "science" in s || "physic" in s || "chem" in s || "bio" in s -> listOf(Color(0xFF047857), Color(0xFF10B981))
        "english" in s || "verbal" in s -> listOf(Color(0xFF0284C7), Color(0xFF38BDF8))
        "current" in s || "hindi" in s || "economy" in s -> listOf(Color(0xFFC2410C), Color(0xFFFB923C))
        "general studies" in s || "gk" in s || "polity" in s || "history" in s || "geography" in s || "social" in s -> listOf(Color(0xFFB91C1C), Color(0xFFEF4444))
        else -> listOf(Color(0xFF0369A1), Color(0xFF38BDF8))
    }
}

fun examBadgeColor(exam: String): Color {
    val e = exam.lowercase()
    return when {
        "ssc" in e -> Color(0xFF0284C7)
        "upsc" in e -> Color(0xFFB91C1C)
        "bank" in e || "ibps" in e || "sbi" in e -> Color(0xFF047857)
        "rail" in e || "rrb" in e -> Color(0xFFEA580C)
        "neet" in e -> Color(0xFF0D9488)
        "jee" in e -> Color(0xFF0369A1)
        "defence" in e || "nda" in e || "cds" in e -> Color(0xFF1D4ED8)
        else -> FinzoYellowDeep
    }
}
