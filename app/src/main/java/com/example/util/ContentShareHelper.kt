package com.example.util

import android.content.Context
import android.content.Intent
import com.example.BuildConfig

/**
 * Shares content exclusively as an interactive App Deep Link + Play Store / Install link
 * rather than copying raw study notes or PDF text, driving recipients to install and read inside Textbook.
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
            appendLine("📚 Study \"$title\" ($subject • $classLevel) on Textbook App!")
            appendLine()
            appendLine("Open directly in Textbook App:")
            appendLine(deepLink)
            appendLine()
            appendLine("Web preview / direct link:")
            appendLine(webLink)
            appendLine()
            append("New user? Install Textbook App to read chapters, PDFs & practice tests:")
            appendLine()
            append(playStoreInstallUrl())
        }
        launchShareChooser(context, "Share Textbook Link", shareText)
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
            appendLine("📖 $typeLabel: \"$title\" ($subject)")
            appendLine("Open this $typeLabel exclusively inside the Textbook App:")
            appendLine(deepLink)
            appendLine()
            appendLine("Direct link: $webLink")
            appendLine()
            appendLine("Don't have the app? Install Textbook App to read & watch:")
            append(playStoreInstallUrl())
        }
        launchShareChooser(context, "Share $typeLabel Link", shareText)
    }

    fun shareLiveClass(context: Context, liveId: String, title: String, subject: String, scheduleLabel: String) {
        val deepLink = "$APP_SCHEME://$APP_HOST/live/$liveId"
        val shareText = buildString {
            appendLine("🔴 Live Class: \"$title\" ($subject)")
            appendLine("Timing: $scheduleLabel")
            appendLine()
            appendLine("Join via Textbook App:")
            appendLine(deepLink)
            appendLine()
            appendLine("Install Textbook App to attend live classes & access recordings:")
            append(playStoreInstallUrl())
        }
        launchShareChooser(context, "Share Live Class Link", shareText)
    }

    fun shareTestSeries(context: Context, assessmentId: String, title: String, subject: String, totalMarks: Long) {
        val deepLink = "$APP_SCHEME://$APP_HOST/test/$assessmentId"
        val shareText = buildString {
            appendLine("🏆 Group Exam Challenge: \"$title\" ($subject • $totalMarks Marks)")
            appendLine("Attempt this test & compare your Live Rank, Accuracy & Speed!")
            appendLine()
            appendLine("Open Test in Textbook App:")
            appendLine(deepLink)
            appendLine()
            appendLine("Install Textbook App to compete on the Leaderboard:")
            append(playStoreInstallUrl())
        }
        launchShareChooser(context, "Share Test Series Link", shareText)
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
