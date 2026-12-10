package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.model.Assessment
import com.example.data.model.OrderReceipt
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class TopicScoreSummary(
    val topic: String,
    val correct: Int,
    val total: Int
) {
    val percent: Int get() = if (total == 0) 0 else ((correct * 100f) / total).toInt()
}

object PdfReportGenerator {

    private fun dateStamp(): String =
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())

    private fun shortDateStamp(): String =
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())

    fun generateAndShareExamReportPdf(
        context: Context,
        studentName: String,
        assessment: Assessment,
        scorePercent: Int,
        correctCount: Int,
        incorrectCount: Int,
        skippedCount: Int,
        totalSeconds: Int,
        rankLabel: String,
        topicBreakdown: List<TopicScoreSummary>,
        selectedAnswers: Map<Int, Int>,
        timeSpentPerQuestion: Map<Int, Int>
    ) {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842

        val pageInfo1 = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page1 = doc.startPage(pageInfo1)
        val canvas = page1.canvas

        val headerBg = Paint().apply { color = Color.parseColor("#171306") }
        val goldPaint = Paint().apply { color = Color.parseColor("#FABD02") }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#FDE68A")
            textSize = 11f
            isAntiAlias = true
        }
        val headingPaint = Paint().apply {
            color = Color.parseColor("#171306")
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#332D1B")
            textSize = 11f
            isAntiAlias = true
        }
        val mutedPaint = Paint().apply {
            color = Color.parseColor("#6B5F3E")
            textSize = 10f
            isAntiAlias = true
        }
        val passPaint = Paint().apply {
            color = if (scorePercent >= 60) Color.parseColor("#15803D") else Color.parseColor("#B91C1C")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        // Top Finzo header bar
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 96f, headerBg)
        canvas.drawRect(0f, 92f, pageWidth.toFloat(), 96f, goldPaint)
        canvas.drawText("FINZO COACHING — EVALUATION REPORT", 32f, 42f, titlePaint)
        canvas.drawText("${assessment.title}  •  ${assessment.subject}", 32f, 66f, subtitlePaint)
        canvas.drawText("Candidate: $studentName   |   Date: ${dateStamp()}", 32f, 82f, subtitlePaint)

        // Score Summary Box
        val cardPaint = Paint().apply { color = Color.parseColor("#FFFBEB") }
        val cardBorder = Paint().apply {
            color = Color.parseColor("#F59E0B")
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        val boxRect = RectF(32f, 114f, pageWidth - 32f, 206f)
        canvas.drawRoundRect(boxRect, 12f, 12f, cardPaint)
        canvas.drawRoundRect(boxRect, 12f, 12f, cardBorder)

        val statusLabel = if (scorePercent >= 60) "STATUS: PASS" else "STATUS: NEEDS PRACTICE"
        canvas.drawText("Score: $scorePercent%   ($correctCount / ${assessment.questions.size} Correct)", 48f, 142f, headingPaint)
        canvas.drawText(statusLabel, 380f, 142f, passPaint)
        val avgSec = if (assessment.questions.isEmpty()) 0 else totalSeconds / assessment.questions.size
        canvas.drawText("Correct: $correctCount   •   Wrong: $incorrectCount   •   Skipped: $skippedCount", 48f, 168f, bodyPaint)
        canvas.drawText("Rank: $rankLabel   •   Total Time: ${formatDuration(totalSeconds)}   •   Avg/Question: ${avgSec}s", 48f, 188f, bodyPaint)

        // Topic-wise Analysis
        var y = 236f
        canvas.drawText("Topic-Wise Performance Analysis", 32f, y, headingPaint)
        y += 16f
        val trackPaint = Paint().apply { color = Color.parseColor("#EFE8D5") }
        topicBreakdown.take(8).forEach { topic ->
            y += 18f
            canvas.drawText("${topic.topic} (${topic.correct}/${topic.total})", 36f, y, bodyPaint)
            canvas.drawText("${topic.percent}%", pageWidth - 72f, y, bodyPaint)
            val barRect = RectF(220f, y - 9f, pageWidth - 86f, y + 1f)
            canvas.drawRoundRect(barRect, 4f, 4f, trackPaint)
            val fillPaint = Paint().apply {
                color = when {
                    topic.percent >= 75 -> Color.parseColor("#16A34A")
                    topic.percent >= 50 -> Color.parseColor("#D97706")
                    else -> Color.parseColor("#DC2626")
                }
            }
            val fillWidth = (barRect.width() * (topic.percent / 100f)).coerceAtLeast(4f)
            canvas.drawRoundRect(RectF(barRect.left, barRect.top, barRect.left + fillWidth, barRect.bottom), 4f, 4f, fillPaint)
            y += 10f
        }

        // Question-by-Question Review
        y += 22f
        canvas.drawText("Question-by-Question Review & Time Analysis", 32f, y, headingPaint)
        y += 18f
        assessment.questions.forEachIndexed { idx, q ->
            if (y > pageHeight - 75f) return@forEachIndexed
            val picked = selectedAnswers[idx]
            val qTime = timeSpentPerQuestion[idx] ?: 0
            val verdict = when {
                picked == null -> "SKIPPED"
                picked == q.correctIndex.toInt() -> "CORRECT"
                else -> "WRONG"
            }
            val promptShort = if (q.prompt.length > 76) q.prompt.take(76) + "..." else q.prompt
            canvas.drawText("Q${idx + 1} [$verdict • ${qTime}s] $promptShort", 36f, y, bodyPaint)
            y += 14f
            val correctText = q.options.getOrNull(q.correctIndex.toInt()) ?: ""
            canvas.drawText("   Correct: $correctText  •  Topic: ${q.topic}", 36f, y, mutedPaint)
            y += 18f
        }

        canvas.drawText("Generated by Finzo Coaching App • Verified Performance Analytics", 32f, pageHeight - 28f, mutedPaint)
        doc.finishPage(page1)

        saveAndSharePdf(
            context = context,
            document = doc,
            fileName = "Finzo_Evaluation_Report_${System.currentTimeMillis().toString().takeLast(5)}.pdf",
            shareTitle = "Share Finzo Evaluation Report PDF"
        )
    }

    fun generateAndShareCertificatePdf(
        context: Context,
        studentName: String,
        assessmentTitle: String,
        subject: String,
        scorePercent: Int
    ) {
        val doc = PdfDocument()
        val pageWidth = 842 // Landscape A4 certificate
        val pageHeight = 595
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        // Cream background
        canvas.drawColor(Color.parseColor("#FFFDF5"))

        // Double Gold & Charcoal decorative border
        val outerBorder = Paint().apply {
            color = Color.parseColor("#171306")
            style = Paint.Style.STROKE
            strokeWidth = 10f
        }
        val innerBorder = Paint().apply {
            color = Color.parseColor("#FABD02")
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawRect(24f, 24f, pageWidth - 24f, pageHeight - 24f, outerBorder)
        canvas.drawRect(38f, 38f, pageWidth - 38f, pageHeight - 38f, innerBorder)

        val centerX = pageWidth / 2f
        val brandPaint = Paint().apply {
            color = Color.parseColor("#B37400")
            textSize = 18f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val headingPaint = Paint().apply {
            color = Color.parseColor("#171306")
            textSize = 34f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#5C5035")
            textSize = 15f
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        val namePaint = Paint().apply {
            color = Color.parseColor("#171306")
            textSize = 36f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
            isAntiAlias = true
        }
        val badgeBg = Paint().apply { color = Color.parseColor("#FABD02") }
        val badgeText = Paint().apply {
            color = Color.parseColor("#171306")
            textSize = 18f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        canvas.drawText("FINZO COACHING ACADEMY", centerX, 96f, brandPaint)
        canvas.drawText("CERTIFICATE OF ACHIEVEMENT", centerX, 152f, headingPaint)
        canvas.drawText("This certificate is proudly presented to", centerX, 206f, subtitlePaint)
        canvas.drawText(studentName.ifBlank { "Finzo Scholar" }, centerX, 268f, namePaint)

        // Underline below name
        canvas.drawLine(centerX - 210f, 282f, centerX + 210f, 282f, innerBorder)

        canvas.drawText("for successfully completing the Online Evaluation Assessment", centerX, 326f, subtitlePaint)
        val examPaint = Paint().apply {
            color = Color.parseColor("#171306")
            textSize = 20f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.drawText("\"$assessmentTitle\" ($subject)", centerX, 362f, examPaint)

        // Score Pill
        val pill = RectF(centerX - 145f, 390f, centerX + 145f, 434f)
        canvas.drawRoundRect(pill, 22f, 22f, badgeBg)
        val grade = when {
            scorePercent >= 85 -> "DISTINCTION"
            scorePercent >= 70 -> "MERIT"
            scorePercent >= 60 -> "PASS"
            else -> "PARTICIPATION"
        }
        canvas.drawText("SCORE: $scorePercent%  •  $grade", centerX, 419f, badgeText)

        val footerPaint = Paint().apply {
            color = Color.parseColor("#4B422C")
            textSize = 13f
            textAlign = Paint.Align.LEFT
            isAntiAlias = true
        }
        canvas.drawText("Issued On: ${shortDateStamp()}", 84f, 514f, footerPaint)
        val rightFooter = Paint(footerPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("Authorized by Finzo Academic Board", pageWidth - 84f, 514f, rightFooter)

        doc.finishPage(page)

        saveAndSharePdf(
            context = context,
            document = doc,
            fileName = "Finzo_Certificate_${System.currentTimeMillis().toString().takeLast(5)}.pdf",
            shareTitle = "Share Finzo Certificate PDF"
        )
    }

    fun generateAndShareInvoicePdf(
        context: Context,
        studentName: String,
        studentEmail: String,
        order: OrderReceipt
    ) {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val headerBg = Paint().apply { color = Color.parseColor("#171306") }
        val goldPaint = Paint().apply { color = Color.parseColor("#FABD02") }
        val whiteBold = Paint().apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val labelPaint = Paint().apply {
            color = Color.parseColor("#6B5F3E")
            textSize = 11f
            isAntiAlias = true
        }
        val valuePaint = Paint().apply {
            color = Color.parseColor("#171306")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 92f, headerBg)
        canvas.drawRect(0f, 88f, pageWidth.toFloat(), 92f, goldPaint)
        canvas.drawText("FINZO COACHING — PAYMENT INVOICE", 32f, 44f, whiteBold)
        canvas.drawText("Order #${order.orderNumber}   •   Status: ${order.status}", 32f, 68f, Paint(whiteBold).apply {
            textSize = 12f
            color = Color.parseColor("#FDE68A")
        })

        var y = 136f
        canvas.drawText("Billed To:", 32f, y, labelPaint)
        y += 18f
        canvas.drawText(studentName.ifBlank { "Finzo Student" }, 32f, y, valuePaint)
        if (studentEmail.isNotBlank()) {
            y += 16f
            canvas.drawText(studentEmail, 32f, y, labelPaint)
        }

        y += 38f
        val box = RectF(32f, y, pageWidth - 32f, y + 148f)
        canvas.drawRoundRect(box, 12f, 12f, Paint().apply { color = Color.parseColor("#FFFBEB") })
        canvas.drawRoundRect(box, 12f, 12f, Paint().apply {
            color = Color.parseColor("#F59E0B")
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        })

        canvas.drawText("Plan Name", 50f, y + 32f, labelPaint)
        canvas.drawText(order.planName, 240f, y + 32f, valuePaint)

        canvas.drawText("Payment Method", 50f, y + 64f, labelPaint)
        canvas.drawText(order.paymentMethod, 240f, y + 64f, valuePaint)

        canvas.drawText("Date", 50f, y + 96f, labelPaint)
        val orderDate = order.createdAt?.toDate()?.let {
            SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(it)
        } ?: dateStamp()
        canvas.drawText(orderDate, 240f, y + 96f, valuePaint)

        canvas.drawText("Total Amount Paid", 50f, y + 128f, labelPaint)
        canvas.drawText("₹${order.amountInr}", 240f, y + 128f, Paint(valuePaint).apply {
            textSize = 16f
            color = Color.parseColor("#15803D")
        })

        canvas.drawText("Gmsisuccess • 2nd Floor, New Vohra House, Above Kajal Jewellers, Opp. Goregaon Rly Stn,", 32f, pageHeight - 72f, labelPaint)
        canvas.drawText("Grampanchayat Road, Goregaon West, Mumbai 400104 • Tel: 9773464206 / 9321840722", 32f, pageHeight - 56f, labelPaint)
        canvas.drawText("Thank you for learning with Finzo! This is a computer-generated receipt.", 32f, pageHeight - 34f, labelPaint)

        doc.finishPage(page)

        saveAndSharePdf(
            context = context,
            document = doc,
            fileName = "Finzo_Invoice_${order.orderNumber}.pdf",
            shareTitle = "Share Finzo Payment Receipt"
        )
    }

    private fun saveAndSharePdf(
        context: Context,
        document: PdfDocument,
        fileName: String,
        shareTitle: String
    ) {
        try {
            // 1. Save to Downloads via MediaStore on API 29+ (zero storage permissions!)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Finzo")
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        document.writeTo(out)
                    }
                }
            }

            // 2. Write a shareable copy to app cache for FileProvider
            val pdfDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
            val cacheFile = File(pdfDir, fileName)
            FileOutputStream(cacheFile).use { fos ->
                document.writeTo(fos)
            }
            document.close()

            Toast.makeText(context, "Saved $fileName to Downloads/Finzo", Toast.LENGTH_SHORT).show()

            val shareUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                cacheFile
            )
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, shareUri)
                putExtra(Intent.EXTRA_SUBJECT, shareTitle)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(sendIntent, shareTitle))
        } catch (e: Exception) {
            try {
                document.close()
            } catch (_: Exception) {
            }
            Toast.makeText(context, "Could not export PDF: ${e.localizedMessage ?: "Error"}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun formatDuration(totalSeconds: Int): String {
        val m = totalSeconds / 60
        val s = totalSeconds % 60
        return if (m > 0) "${m}m ${s}s" else "${s}s"
    }
}
