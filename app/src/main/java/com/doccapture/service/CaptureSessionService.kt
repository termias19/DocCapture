package com.doccapture.service

import android.app.Notification
import android.app.Service
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.preference.PreferenceManager
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.doccapture.DocCaptureApp
import com.doccapture.R
import com.doccapture.worker.OcrProcessingWorker

/**
 * Runs as a foreground service while capture mode is active.
 * 
 * - Shows persistent "Doc Capture is ON" notification
 * - Manages the PhotoContentObserver
 * - Auto-stops after 30 minutes of inactivity
 */
class CaptureSessionService : Service() {

    companion object {
        const val ACTION_START = "com.doccapture.START"
        const val ACTION_STOP = "com.doccapture.STOP"
        private const val AUTO_OFF_MILLIS = 30 * 60 * 1000L  // 30 minutes
        private const val NOTIFICATION_ID = 1001
    }

    private var observer: PhotoContentObserver? = null
    private val handler = Handler(Looper.getMainLooper())

    // Auto-off runnable — kills session after 30 min inactivity
    private val autoOffRunnable = Runnable {
        stopSession()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startSession()
            ACTION_STOP -> stopSession()
        }
        return START_NOT_STICKY
    }

    private fun startSession() {
        // Show persistent notification
        startForeground(NOTIFICATION_ID, buildNotification())

        // Create session folder for this batch
        val sessionDir = CaptureSessionManager.createSessionDir(this)

        // Start watching camera folder
        observer = PhotoContentObserver(this, handler, sessionDir) {
            // Each time a photo is captured, reset the auto-off timer
            resetAutoOffTimer()
        }
        observer?.register()

        // Start auto-off countdown
        resetAutoOffTimer()
    }

    private fun stopSession() {
        // Stop watching
        observer?.unregister()
        observer = null

        // Cancel auto-off timer
        handler.removeCallbacks(autoOffRunnable)

        // Mark session as inactive
        PreferenceManager.getDefaultSharedPreferences(this)
            .edit()
            .putBoolean("capture_active", false)
            .apply()

        // Queue background processing via WorkManager
        val workRequest = OneTimeWorkRequestBuilder<OcrProcessingWorker>().build()
        WorkManager.getInstance(this).enqueue(workRequest)

        // Stop foreground service
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun resetAutoOffTimer() {
        handler.removeCallbacks(autoOffRunnable)
        handler.postDelayed(autoOffRunnable, AUTO_OFF_MILLIS)
    }

    private fun buildNotification(): Notification {
        return NotificationCompat.Builder(this, DocCaptureApp.CHANNEL_CAPTURE)
            .setContentTitle("Doc Capture is ON")
            .setContentText("Photos you take will be converted to documents")
            .setSmallIcon(R.drawable.ic_doc_capture)
            .setOngoing(true)
            .build()
    }
}
