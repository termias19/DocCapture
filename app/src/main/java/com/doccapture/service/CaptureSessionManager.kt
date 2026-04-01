package com.doccapture.service

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Manages session directories where queued photos are stored.
 * 
 * Each capture session gets its own timestamped folder:
 *   /storage/emulated/0/DocCapture/sessions/Session_2026-03-31_14-30/
 *     ├── photo_001.jpg
 *     ├── photo_002.jpg
 *     └── photo_003.jpg
 */
object CaptureSessionManager {

    private const val ROOT_DIR = "DocCapture"
    private const val SESSIONS_DIR = "sessions"
    private const val OUTPUT_DIR = "documents"

    /**
     * Creates a new session directory with a timestamp.
     * Returns the File pointing to the session folder.
     */
    fun createSessionDir(context: Context): File {
        val timestamp = SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.US).format(Date())
        val sessionDir = File(
            context.getExternalFilesDir(null),
            "$ROOT_DIR/$SESSIONS_DIR/Session_$timestamp"
        )
        sessionDir.mkdirs()

        // Save current session path to prefs so WorkManager can find it later
        context.getSharedPreferences("doccapture", Context.MODE_PRIVATE)
            .edit()
            .putString("current_session_dir", sessionDir.absolutePath)
            .apply()

        return sessionDir
    }

    /**
     * Returns the current session directory, or null if none active.
     */
    fun getCurrentSessionDir(context: Context): File? {
        val path = context.getSharedPreferences("doccapture", Context.MODE_PRIVATE)
            .getString("current_session_dir", null)
        return path?.let { File(it) }?.takeIf { it.exists() }
    }

    /**
     * Returns the output directory where finished documents are saved.
     * This is where the user finds their PDFs/DOCX/PPTX files.
     */
    fun getOutputDir(context: Context): File {
        val outputDir = File(
            context.getExternalFilesDir(null),
            "$ROOT_DIR/$OUTPUT_DIR"
        )
        outputDir.mkdirs()
        return outputDir
    }

    /**
     * Returns all photos in a session directory, sorted by name (capture order).
     */
    fun getSessionPhotos(sessionDir: File): List<File> {
        return sessionDir.listFiles { file ->
            file.extension.lowercase() in listOf("jpg", "jpeg", "png")
        }?.sortedBy { it.name } ?: emptyList()
    }
}
