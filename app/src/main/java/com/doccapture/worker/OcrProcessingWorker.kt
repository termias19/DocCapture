package com.doccapture.worker

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import androidx.preference.PreferenceManager
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.doccapture.DocCaptureApp
import com.doccapture.R
import com.doccapture.service.CaptureSessionManager
import com.doccapture.util.DocumentBuilder
import com.doccapture.util.OcrEngine
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Background worker that processes a capture session.
 * 
 * Triggered when capture mode is toggled OFF.
 * Runs via WorkManager — survives screen off, battery-friendly,
 * will retry if interrupted.
 * 
 * Flow:
 *   1. Find all photos in the session folder
 *   2. Run OCR on each photo (on-device via ML Kit)
 *   3. Build document (PDF/DOCX/PPTX based on user preference)
 *   4. Save to output folder
 *   5. Notify user
 */
class OcrProcessingWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val sessionDir = CaptureSessionManager.getCurrentSessionDir(applicationContext)
            ?: return Result.failure()

        val photos = CaptureSessionManager.getSessionPhotos(sessionDir)
        if (photos.isEmpty()) return Result.success()  // Nothing to process

        // ── Step 1: OCR each photo ──────────────────────────────────────
        val ocrResults = mutableListOf<OcrEngine.OcrResult>()

        for ((index, photo) in photos.withIndex()) {
            val text = OcrEngine.extractText(photo)
            ocrResults.add(
                OcrEngine.OcrResult(
                    photoFile = photo,
                    extractedText = text,
                    pageNumber = index + 1
                )
            )
        }

        // ── Step 2: Build document ──────────────────────────────────────
        val prefs = PreferenceManager.getDefaultSharedPreferences(applicationContext)
        val formatStr = prefs.getString("output_format", "PDF") ?: "PDF"
        val format = when (formatStr.uppercase()) {
            "DOCX" -> DocumentBuilder.OutputFormat.DOCX

            else -> DocumentBuilder.OutputFormat.PDF
        }

        val outputDir = CaptureSessionManager.getOutputDir(applicationContext)
        val timestamp = SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.US).format(Date())
        val fileName = "DocCapture_$timestamp"

        val outputFile = DocumentBuilder.build(
            results = ocrResults,
            outputDir = outputDir,
            fileName = fileName,
            format = format
        )

        // ── Step 3: Notify user (tap to open document) ──────────────────
        val uri = FileProvider.getUriForFile(
            applicationContext,
            "${applicationContext.packageName}.fileprovider",
            outputFile
        )

        val mimeType = when (outputFile.extension.lowercase()) {
            "pdf" -> "application/pdf"
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"

            else -> "*/*"
        }

        val openIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificationManager =
            applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val notification = NotificationCompat.Builder(applicationContext, DocCaptureApp.CHANNEL_RESULT)
            .setContentTitle("Document saved")
            .setContentText("${photos.size} pages → ${outputFile.name}")
            .setSmallIcon(R.drawable.ic_doc_capture)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(2001, notification)

        return Result.success()
    }
}
