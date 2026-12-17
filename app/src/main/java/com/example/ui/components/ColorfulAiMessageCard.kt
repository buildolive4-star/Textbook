package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldSecondary
import com.example.ui.theme.FinzoCharcoal
import com.example.ui.theme.FinzoYellow
import com.example.ui.theme.FinzoYellowDeep
import com.example.ui.theme.FinzoYellowSoft
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SubjectComputerColor
import com.example.ui.theme.SubjectScienceColor
import com.example.ui.theme.SunsetOrange

private val SectionAccentPalette = listOf(
    SubjectComputerColor,  // Cobalt Blue
    EmeraldSecondary,      // Emerald Green
    SunsetOrange,          // Sunset Orange
    NavyPrimary,           // Marigold Gold
    SubjectScienceColor    // Teal
)

private val NumberedLineRegex = Regex("^(\\d+)[.)]\\s+(.*)$")
private val HeadingLineRegex = Regex("^#{1,4}\\s+(.*)$")
private val BulletLineRegex = Regex("^[-*•]\\s+(.*)$")

private sealed interface FormattedLineBlock {
    data class Heading(val title: String, val accentIndex: Int) : FormattedLineBlock
    data class Callout(val label: String, val body: String, val color: Color) : FormattedLineBlock
    data class NumberedStep(val number: String, val body: String, val accentIndex: Int) : FormattedLineBlock
    data class BulletPoint(val body: String, val accentIndex: Int) : FormattedLineBlock
    data class Paragraph(val body: String) : FormattedLineBlock
}

@Composable
fun ColorfulUserBubble(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 300.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomStart = 20.dp,
                        bottomEnd = 4.dp
                    )
                )
                .background(
                    Brush.linearGradient(
                        listOf(NavyPrimary, FinzoYellowDeep, SunsetOrange)
                    )
                )
                .padding(horizontal = 15.dp, vertical = 11.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                fontWeight = FontWeight.Medium,
                lineHeight = 21.sp
            )
        }
    }
}

@Composable
fun ColorfulAiThinkingBanner(thinkingLabel: String) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.5.dp,
            Brush.horizontalGradient(listOf(FinzoYellow, EmeraldSecondary, SubjectComputerColor))
        ),
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(FinzoYellow, SunsetOrange))),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = FinzoCharcoal,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Finzo AI Teacher",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = EmeraldSecondary
                )
                Text(
                    text = thinkingLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun ColorfulAiAnswerBubble(
    text: String,
    language: String,
    isStreaming: Boolean = false
) {
    val context = LocalContext.current
    val blocks = remember(text) { parseColorfulAnswerBlocks(text) }
    val primaryHighlight = MaterialTheme.colorScheme.primary
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface

    Surface(
        shape = RoundedCornerShape(
            topStart = 6.dp,
            topEnd = 20.dp,
            bottomStart = 20.dp,
            bottomEnd = 20.dp
        ),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, FinzoYellow.copy(alpha = 0.55f)),
        tonalElevation = 2.dp,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Vibrant multi-color top accent bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                FinzoYellow,
                                SunsetOrange,
                                EmeraldSecondary,
                                SubjectComputerColor
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier.padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Branded Header Row with language pill & Copy action
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(FinzoYellow, EmeraldSecondary)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = FinzoCharcoal,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = "Finzo AI Teacher",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = onSurfaceColor
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SubjectComputerColor.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = if (isStreaming) "$language • Live" else language,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = SubjectComputerColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    if (!isStreaming && text.isNotBlank()) {
                        IconButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Finzo AI Answer", text))
                                Toast.makeText(context, "Answer copied!", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copy AI Teacher answer",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Rich colorful formatted blocks
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    blocks.forEach { block ->
                        when (block) {
                            is FormattedLineBlock.Heading -> {
                                val accent = SectionAccentPalette[block.accentIndex % SectionAccentPalette.size]
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = accent.copy(alpha = 0.11f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(4.dp)
                                                .height(18.dp)
                                                .clip(CircleShape)
                                                .background(accent)
                                        )
                                        Text(
                                            text = buildStyledInlineText(
                                                raw = block.title,
                                                boldColor = accent,
                                                normalColor = accent
                                            ),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = accent
                                        )
                                    }
                                }
                            }

                            is FormattedLineBlock.Callout -> {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = block.color.copy(alpha = 0.10f),
                                    border = BorderStroke(1.dp, block.color.copy(alpha = 0.38f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(4.dp)
                                                .height(22.dp)
                                                .clip(CircleShape)
                                                .background(block.color)
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = block.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = block.color
                                            )
                                            if (block.body.isNotBlank()) {
                                                Text(
                                                    text = buildStyledInlineText(
                                                        raw = block.body,
                                                        boldColor = block.color,
                                                        normalColor = onSurfaceColor
                                                    ),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    lineHeight = 21.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            is FormattedLineBlock.NumberedStep -> {
                                val accent = SectionAccentPalette[block.accentIndex % SectionAccentPalette.size]
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(accent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = block.number,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White
                                        )
                                    }
                                    Text(
                                        text = buildStyledInlineText(
                                            raw = block.body,
                                            boldColor = accent,
                                            normalColor = onSurfaceColor
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        lineHeight = 22.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            is FormattedLineBlock.BulletPoint -> {
                                val accent = SectionAccentPalette[block.accentIndex % SectionAccentPalette.size]
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 8.dp)
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(accent)
                                    )
                                    Text(
                                        text = buildStyledInlineText(
                                            raw = block.body,
                                            boldColor = EmeraldDark,
                                            normalColor = onSurfaceColor
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        lineHeight = 22.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            is FormattedLineBlock.Paragraph -> {
                                Text(
                                    text = buildStyledInlineText(
                                        raw = block.body,
                                        boldColor = primaryHighlight,
                                        normalColor = onSurfaceColor
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    lineHeight = 22.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun parseColorfulAnswerBlocks(rawText: String): List<FormattedLineBlock> {
    val lines = rawText.replace("\r\n", "\n").lines()
    val blocks = mutableListOf<FormattedLineBlock>()
    var headingIdx = 0
    var stepIdx = 0
    var bulletIdx = 0

    for (rawLine in lines) {
        val trimmed = rawLine.trim()
        if (trimmed.isEmpty() || trimmed == "---" || trimmed == "***") continue

        val headingMatch = HeadingLineRegex.find(trimmed)
        if (headingMatch != null) {
            val title = headingMatch.groupValues[1].replace("**", "").trim()
            if (title.isNotEmpty()) {
                blocks.add(FormattedLineBlock.Heading(title = title, accentIndex = headingIdx++))
            }
            continue
        }

        // Check special colorful callout lines (Formula:, Answer:, Exam Tip:, Example:, etc.)
        val cleanNoLeadingStars = trimmed.removePrefix("**").removePrefix("*").trim()
        val calloutMatch = detectCallout(cleanNoLeadingStars)
        if (calloutMatch != null) {
            blocks.add(calloutMatch)
            continue
        }

        // Standalone bold heading line like "**Key Concepts:**"
        if (trimmed.startsWith("**") && trimmed.endsWith("**") && trimmed.length in 6..90 && trimmed.count { it == '*' } == 4) {
            val inner = trimmed.removePrefix("**").removeSuffix("**").trim()
            blocks.add(FormattedLineBlock.Heading(title = inner, accentIndex = headingIdx++))
            continue
        }

        val numMatch = NumberedLineRegex.find(trimmed)
        if (numMatch != null) {
            blocks.add(
                FormattedLineBlock.NumberedStep(
                    number = numMatch.groupValues[1],
                    body = numMatch.groupValues[2].trim(),
                    accentIndex = stepIdx++
                )
            )
            continue
        }

        val bulletMatch = BulletLineRegex.find(trimmed)
        if (bulletMatch != null) {
            blocks.add(
                FormattedLineBlock.BulletPoint(
                    body = bulletMatch.groupValues[1].trim(),
                    accentIndex = bulletIdx++
                )
            )
            continue
        }

        blocks.add(FormattedLineBlock.Paragraph(body = trimmed))
    }

    if (blocks.isEmpty() && rawText.isNotBlank()) {
        blocks.add(FormattedLineBlock.Paragraph(body = rawText.trim()))
    }
    return blocks
}

private fun detectCallout(line: String): FormattedLineBlock.Callout? {
    val colonIdx = line.indexOf(':')
    if (colonIdx !in 3..26) return null
    val rawLabel = line.substring(0, colonIdx).replace("**", "").replace("*", "").trim()
    val body = line.substring(colonIdx + 1).removePrefix("**").trim()
    val lower = rawLabel.lowercase()

    val color = when {
        lower in setOf("answer", "final answer", "correct answer", "conclusion", "result", "उत्तर", "सही उत्तर") ->
            EmeraldSecondary
        lower in setOf("formula", "shortcut", "rule", "definition", "law", "सूत्र", "परिभाषा") ->
            AmberAccent
        lower in setOf("tip", "exam tip", "pro tip", "key takeaway", "note", "important", "remember", "ध्यान दें") ->
            SubjectComputerColor
        lower in setOf("example", "case study", "illustration", "उदाहरण") ->
            SunsetOrange
        else -> return null
    }
    return FormattedLineBlock.Callout(label = rawLabel, body = body, color = color)
}

private fun buildStyledInlineText(
    raw: String,
    boldColor: Color,
    normalColor: Color
): AnnotatedString = buildAnnotatedString {
    var i = 0
    val n = raw.length
    while (i < n) {
        // Bold span **text**
        if (i + 1 < n && raw[i] == '*' && raw[i + 1] == '*') {
            val end = raw.indexOf("**", startIndex = i + 2)
            if (end > i + 2) {
                withStyle(
                    SpanStyle(
                        fontWeight = FontWeight.Bold,
                        color = boldColor
                    )
                ) {
                    append(raw.substring(i + 2, end))
                }
                i = end + 2
                continue
            }
        }
        // Inline code/formula span `code`
        if (raw[i] == '`') {
            val end = raw.indexOf('`', startIndex = i + 1)
            if (end > i + 1) {
                withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                        color = FinzoCharcoal,
                        background = FinzoYellowSoft
                    )
                ) {
                    append(" ${raw.substring(i + 1, end)} ")
                }
                i = end + 1
                continue
            }
        }
        withStyle(SpanStyle(color = normalColor)) {
            append(raw[i])
        }
        i++
    }
}
