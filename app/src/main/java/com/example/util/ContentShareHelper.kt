package com.example.util

import android.content.Context
import android.content.Intent
import com.example.BuildConfig

/**
 * Shares Finzo courses, mock test results, blog articles, videos, and social posts
 * cleanly via Android Share Sheet / WhatsApp.
 */
object ContentShareHelper {

    private const val APP_SCHEME = "textbook"
    private const val APP_HOST = "open"
    private const val WEB_SHARE_BASE = "https://ais-pre-znordnfpzvsqpzgcmq3maa-839176231070.asia-southeast1.run.app/open"

    private fun playStoreInstallUrl(): String =
        "https://play.google.com/store/apps/details?id=${BuildConfig.APPLICATION_ID}"

    fun shareTextbook(context: Context, bookId: String, title: String, subject: String, classLevel: String) {
        val deepLink = "$APP_SCHEME://$APP_HOST/book/$bookId"
        val webLink = "$WEB_SHARE_BASE/book/$bookId"
        val shareText = buildString {
            appendLine("📚 Study \"$title\" ($subject • $classLevel) on Finzo App!")
            appendLine()
            appendLine("Open directly in Finzo:")
            appendLine(deepLink)
            appendLine()
            appendLine("Web preview / direct link: $webLink")
            appendLine()
            append("Install Finzo Coaching App:")
            appendLine()
            append(playStoreInstallUrl())
        }
        launchShareChooser(context, "Share Finzo Textbook", shareText)
    }

    fun shareMaterialOrPdf(
        context: Context,
        materialId: String,
        title: String,
        category: String,
        subject: String,
        isVideo: Boolean
    ) {
        val typeLabel = if (isVideo) "HD Video Lecture" else category
        val tabPath = if (isVideo) "video" else "pdf"
        val deepLink = "$APP_SCHEME://$APP_HOST/$tabPath/$materialId"
        val webLink = "$WEB_SHARE_BASE/$tabPath/$materialId"
        val shareText = buildString {
            appendLine("🎬 $typeLabel: \"$title\" ($subject)")
            appendLine("Watch & study inside the Finzo App:")
            appendLine(deepLink)
            appendLine()
            appendLine("Direct link: $webLink")
            appendLine()
            appendLine("Install Finzo App:")
            append(playStoreInstallUrl())
        }
        launchShareChooser(context, "Share $typeLabel", shareText)
    }

    fun shareLiveClass(context: Context, liveId: String, title: String, subject: String, scheduleLabel: String) {
        val deepLink = "$APP_SCHEME://$APP_HOST/live/$liveId"
        val shareText = buildString {
            appendLine("🔴 Live Class: \"$title\" ($subject)")
            appendLine("Timing: $scheduleLabel")
            appendLine()
            appendLine("Join via Finzo App:")
            appendLine(deepLink)
            appendLine()
            appendLine("Install Finzo App to attend live sessions:")
            append(playStoreInstallUrl())
        }
        launchShareChooser(context, "Share Live Class", shareText)
    }

    fun shareTestSeries(context: Context, assessmentId: String, title: String, subject: String, totalMarks: Long) {
        val deepLink = "$APP_SCHEME://$APP_HOST/test/$assessmentId"
        val shareText = buildString {
            appendLine("🏆 Mock Test Challenge: \"$title\" ($subject • $totalMarks Marks)")
            appendLine("Attempt this virtual exam & compare your Live Rank, Topic Accuracy & Speed!")
            appendLine()
            appendLine("Open Test in Finzo:")
            appendLine(deepLink)
            appendLine()
            appendLine("Download Finzo App:")
            append(playStoreInstallUrl())
        }
        launchShareChooser(context, "Share Mock Test", shareText)
    }

    fun shareExamResult(
        context: Context,
        studentName: String,
        examTitle: String,
        scorePercent: Int,
        correctCount: Int,
        totalQuestions: Int,
        rankLabel: String
    ) {
        val shareText = buildString {
            appendLine("🏅 Finzo Evaluation Report — $examTitle")
            appendLine("Candidate: $studentName")
            appendLine("Score: $scorePercent% ($correctCount/$totalQuestions Correct) • $rankLabel")
            appendLine()
            appendLine("Preparing for CIA, CS, CMA & Board Exams on Finzo App!")
            append(playStoreInstallUrl())
        }
        launchShareChooser(context, "Share Exam Result", shareText)
    }

    fun shareBlogArticle(
        context: Context,
        title: String,
        category: String,
        summary: String
    ) {
        val shareText = buildString {
            appendLine("📝 [$category] $title")
            appendLine()
            appendLine(summary)
            appendLine()
            appendLine("Read the full article & exam checklist on Finzo Coaching App:")
            append(playStoreInstallUrl())
        }
        launchShareChooser(context, "Share Finzo Article", shareText)
    }

    fun shareSocialPost(
        context: Context,
        platform: String,
        title: String,
        caption: String,
        url: String
    ) {
        val shareText = buildString {
            appendLine("✨ Finzo on $platform: $title")
            appendLine(caption)
            appendLine()
            appendLine(url)
        }
        launchShareChooser(context, "Share Post", shareText)
    }

    private fun launchShareChooser(context: Context, chooserTitle: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, chooserTitle)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }
}
