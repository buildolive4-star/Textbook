package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Assessment
import com.example.data.model.LeaderboardEntry
import com.example.data.model.QuizAttempt
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.EmeraldSecondary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FinzoCharcoal
import com.example.ui.theme.FinzoYellow
import com.example.ui.theme.NavyPrimary
import com.example.util.ContentShareHelper
import com.example.util.PdfReportGenerator
import com.example.util.TopicScoreSummary

@Composable
fun EvaluationReportView(
    studentName: String,
    assessment: Assessment,
    selectedIndices: Map<Int, Int>,
    fillAnswers: Map<Int, String>,
    timeSpentPerQuestion: Map<Int, Int>,
    totalDurationSeconds: Int,
    correctCount: Int,
    incorrectCount: Int,
    unattemptedCount: Int,
    obtainedMarks: Int,
    totalMarks: Int,
    scorePercent: Int,
    attempts: List<QuizAttempt>,
    leaderboardEntries: List<LeaderboardEntry>,
    currentUserId: String,
    leaderboardContent: @Composable () -> Unit,
    onBackToHub: () -> Unit
) {
    val context = LocalContext.current
    var answerFilter by remember { mutableStateOf("All") }

    val passed = scorePercent >= 60
    val myRankIndex = leaderboardEntries.indexOfFirst { it.userId == currentUserId }
    val rankLabel = if (myRankIndex >= 0) "#${myRankIndex + 1} / ${leaderboardEntries.size}" else "Top 15%"
    val topperScore = leaderboardEntries.firstOrNull()?.scorePercent?.toInt()?.coerceAtLeast(scorePercent) ?: 92
    val avgTimePerQ = if (assessment.questions.isEmpty()) 0 else totalDurationSeconds / assessment.questions.size

    val topicBreakdown = remember(assessment, selectedIndices, fillAnswers) {
        val grouped = linkedMapOf<String, Pair<Int, Int>>()
        assessment.questions.forEachIndexed { idx, q ->
            val key = q.topic.ifBlank { assessment.subject }
            val isRight = if (q.type == "FILL_BLANK") {
                fillAnswers[idx]?.trim().equals(q.correctText.trim(), ignoreCase = true)
            } else {
                selectedIndices[idx] == q.correctIndex.toInt()
            }
            val prev = grouped[key] ?: (0 to 0)
            grouped[key] = (prev.first + if (isRight) 1 else 0) to (prev.second + 1)
        }
        grouped.map { (topic, pair) -> TopicScoreSummary(topic, pair.first, pair.second) }
    }

    val filteredReviewQuestions = remember(assessment, selectedIndices, fillAnswers, answerFilter) {
        assessment.questions.mapIndexed { idx, q -> idx to q }.filter { (idx, q) ->
            val skipped = if (q.type == "FILL_BLANK") fillAnswers[idx].isNullOrBlank() else !selectedIndices.containsKey(idx)
            val isCorrect = if (q.type == "FILL_BLANK") {
                fillAnswers[idx]?.trim().equals(q.correctText.trim(), ignoreCase = true)
            } else {
                selectedIndices[idx] == q.correctIndex.toInt()
            }
            when (answerFilter) {
                "Correct" -> isCorrect
                "Wrong" -> !skipped && !isCorrect
                "Skipped" -> skipped
                else -> true
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("evaluation_report_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Hero Score, Pass/Fail & Rank Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = FinzoCharcoal),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "EVALUATION REPORT",
                            style = MaterialTheme.typography.labelMedium,
                            color = FinzoYellow,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Surface(
                            shape = CircleShape,
                            color = if (passed) EmeraldSecondary else ErrorRed
                        ) {
                            Text(
                                text = if (passed) "PASS" else "NEEDS PRACTICE",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = "$scorePercent%",
                        style = MaterialTheme.typography.displayLarge,
                        color = FinzoYellow,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "$obtainedMarks / $totalMarks Marks • ${assessment.title}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.09f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ReportStatCol("Correct", "$correctCount", EmeraldSecondary)
                            ReportStatCol("Wrong", "$incorrectCount", ErrorRed)
                            ReportStatCol("Skipped", "$unattemptedCount", FinzoYellow)
                            ReportStatCol("Rank", rankLabel, Color(0xFF38BDF8))
                        }
                    }
                    Text(
                        text = "Total Time: ${formatEvalTime(totalDurationSeconds)}  •  Avg/Question: ${avgTimePerQ}s",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }
            }
        }

        // 2. Download PDF Report, Certificate & Share Result Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        PdfReportGenerator.generateAndShareExamReportPdf(
                            context = context,
                            studentName = studentName,
                            assessment = assessment,
                            scorePercent = scorePercent,
                            correctCount = correctCount,
                            incorrectCount = incorrectCount,
                            skippedCount = unattemptedCount,
                            totalSeconds = totalDurationSeconds,
                            rankLabel = rankLabel,
                            topicBreakdown = topicBreakdown,
                            selectedAnswers = selectedIndices,
                            timeSpentPerQuestion = timeSpentPerQuestion
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = FinzoYellow, contentColor = FinzoCharcoal),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                    modifier = Modifier.weight(1f).testTag("download_pdf_report_button")
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("PDF Report", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        PdfReportGenerator.generateAndShareCertificatePdf(
                            context = context,
                            studentName = studentName,
                            assessmentTitle = assessment.title,
                            subject = assessment.subject,
                            scorePercent = scorePercent
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                    modifier = Modifier.weight(1f).testTag("download_certificate_button")
                ) {
                    Icon(Icons.Filled.Verified, contentDescription = null, tint = AmberAccent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Certificate", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        ContentShareHelper.shareExamResult(
                            context = context,
                            studentName = studentName,
                            examTitle = assessment.title,
                            scorePercent = scorePercent,
                            correctCount = correctCount,
                            totalQuestions = assessment.questions.size,
                            rankLabel = rankLabel
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                    modifier = Modifier.testTag("share_exam_result_button")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = "Share Result", modifier = Modifier.size(16.dp))
                }
            }
        }

        // 3. Topic-wise Analysis Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Insights, contentDescription = null, tint = AmberAccent)
                        Text("Topic-wise Analysis", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    topicBreakdown.forEach { item ->
                        val barColor = when {
                            item.percent >= 75 -> EmeraldSecondary
                            item.percent >= 50 -> AmberAccent
                            else -> ErrorRed
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${item.topic} (${item.correct}/${item.total})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${item.percent}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = barColor
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (item.percent / 100f).coerceIn(0.03f, 1f) },
                                color = barColor,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape)
                            )
                        }
                    }
                }
            }
        }

        // 4. Time Analysis Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Timer, contentDescription = null, tint = NavyPrimary)
                        Text("Time Analysis per Question", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    val maxQTime = (timeSpentPerQuestion.values.maxOrNull() ?: 1).coerceAtLeast(1)
                    assessment.questions.forEachIndexed { idx, q ->
                        val sec = timeSpentPerQuestion[idx] ?: 0
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Q${idx + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.width(30.dp)
                            )
                            LinearProgressIndicator(
                                progress = { (sec.toFloat() / maxQTime.toFloat()).coerceIn(0.05f, 1f) },
                                color = if (sec > avgTimePerQ * 1.5f) ErrorRed else FinzoYellow,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier.weight(1f).height(8.dp).clip(CircleShape)
                            )
                            Text(
                                text = "${sec}s",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(36.dp)
                            )
                        }
                    }
                }
            }
        }

        // 5. Topper Comparison & Progress Graph Card
        item {
            TopperAndProgressCard(
                userScore = scorePercent,
                topperScore = topperScore,
                attempts = attempts
            )
        }

        // 6. Live Group Exam Ranking Leaderboard
        item {
            leaderboardContent()
        }

        // 7. Filterable Correct / Wrong / Skipped Answer Key with Explanations
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Answer Key & Explanations", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("All", "Correct", "Wrong", "Skipped")) { tab ->
                        FilterChip(
                            selected = answerFilter == tab,
                            onClick = { answerFilter = tab },
                            label = { Text(tab) }
                        )
                    }
                }
            }
        }

        if (filteredReviewQuestions.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No questions in the \"$answerFilter\" category.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            itemsIndexed(filteredReviewQuestions) { _, (idx, q) ->
                val skipped = if (q.type == "FILL_BLANK") fillAnswers[idx].isNullOrBlank() else !selectedIndices.containsKey(idx)
                val isCorrect = if (q.type == "FILL_BLANK") {
                    fillAnswers[idx]?.trim().equals(q.correctText.trim(), ignoreCase = true)
                } else {
                    selectedIndices[idx] == q.correctIndex.toInt()
                }
                val yourAnswer = if (q.type == "FILL_BLANK") {
                    fillAnswers[idx]?.ifBlank { "Skipped" } ?: "Skipped"
                } else {
                    selectedIndices[idx]?.let { q.options.getOrNull(it) } ?: "Skipped"
                }
                val correctDisplay = if (q.type == "FILL_BLANK") q.correctText else q.options.getOrNull(q.correctIndex.toInt()).orEmpty()
                val qTime = timeSpentPerQuestion[idx] ?: 0
                val statusColor = when {
                    skipped -> AmberAccent
                    isCorrect -> EmeraldSecondary
                    else -> ErrorRed
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(shape = CircleShape, color = statusColor.copy(alpha = 0.14f)) {
                                Text(
                                    text = when {
                                        skipped -> "SKIPPED • ${q.topic}"
                                        isCorrect -> "CORRECT • ${q.topic}"
                                        else -> "WRONG • ${q.topic}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColor,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = "${qTime}s",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (q.casePassage.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = FinzoYellow.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Case Study: ${q.casePassage}",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Text(
                            text = "Q${idx + 1}. ${q.prompt}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (!isCorrect) {
                            Text(
                                text = "Your Answer: $yourAnswer",
                                style = MaterialTheme.typography.labelMedium,
                                color = statusColor
                            )
                        }
                        Text(
                            text = "Correct Answer: $correctDisplay",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldSecondary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Explanation: ${q.explanation}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Button(
                onClick = onBackToHub,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = FinzoCharcoal, contentColor = FinzoYellow)
            ) {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(0.dp))
                Text("Back to Mock Test Hub", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TopperAndProgressCard(
    userScore: Int,
    topperScore: Int,
    attempts: List<QuizAttempt>
) {
    val scoresSeries = remember(attempts, userScore) {
        val history = attempts.take(6).reversed().map { it.scorePercent.toInt().coerceIn(0, 100) }
        if (history.isEmpty()) listOf(userScore) else history
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = AmberAccent)
                Text("Topper Comparison & Progress", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            // Comparison bars
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Your Score", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text("$userScore%", style = MaterialTheme.typography.labelMedium, color = NavyPrimary, fontWeight = FontWeight.Bold)
                }
                LinearProgressIndicator(
                    progress = { (userScore / 100f).coerceIn(0.03f, 1f) },
                    color = FinzoYellow,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier.fillMaxWidth().height(9.dp).clip(CircleShape)
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Batch Topper", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text("$topperScore%", style = MaterialTheme.typography.labelMedium, color = EmeraldSecondary, fontWeight = FontWeight.Bold)
                }
                LinearProgressIndicator(
                    progress = { (topperScore / 100f).coerceIn(0.03f, 1f) },
                    color = EmeraldSecondary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier.fillMaxWidth().height(9.dp).clip(CircleShape)
                )
            }

            // Progress Trend Line Graph (Canvas)
            Text(
                text = "Recent Test Score Trend (${scoresSeries.size} attempts)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .padding(14.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxWidth().height(82.dp)) {
                    val w = size.width
                    val h = size.height
                    // Grid lines at 0%, 50%, 100%
                    listOf(0f, 0.5f, 1f).forEach { frac ->
                        drawLine(
                            color = Color.Gray.copy(alpha = 0.25f),
                            start = Offset(0f, h * frac),
                            end = Offset(w, h * frac),
                            strokeWidth = 1.5f
                        )
                    }
                    val stepX = if (scoresSeries.size <= 1) 0f else w / (scoresSeries.size - 1)
                    val points = scoresSeries.mapIndexed { idx, sc ->
                        val x = if (scoresSeries.size == 1) w / 2f else idx * stepX
                        val y = h - (sc / 100f) * h
                        Offset(x, y)
                    }
                    if (points.size >= 2) {
                        val path = Path().apply {
                            moveTo(points.first().x, points.first().y)
                            points.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        drawPath(
                            path = path,
                            color = Color(0xFFD97706),
                            style = Stroke(width = 6f, cap = StrokeCap.Round)
                        )
                    }
                    points.forEach { pt ->
                        drawCircle(color = FinzoCharcoal, radius = 9f, center = pt)
                        drawCircle(color = FinzoYellow, radius = 5f, center = pt)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportStatCol(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.ExtraBold)
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
    }
}

private fun formatEvalTime(totalSeconds: Int): String {
    val m = totalSeconds / 60
    val s = totalSeconds % 60
    return if (m > 0) "${m}m ${s}s" else "${s}s"
}
