package com.doccapture

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager

class DocCaptureApp : Application() {

    companion object {
        const val CHANNEL_CAPTURE = "capture_session"
        const val CHANNEL_RESULT = "capture_result"
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        val manager = getSystemService(NotificationManager::class.java)

        // Persistent notification while capture mode is active
        val captureChannel = NotificationChannel(
            CHANNEL_CAPTURE,
            "Capture Session",
            NotificationManager.IMPORTANCE_LOW  // quiet, just shows icon
        ).apply {
            description = "Shows when Doc Capture mode is active"
        }

        // Notification when document is saved
        val resultChannel = NotificationChannel(
            CHANNEL_RESULT,
            "Document Ready",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Notifies when your document has been saved"
        }

        manager.createNotificationChannel(captureChannel)
        manager.createNotificationChannel(resultChannel)
    }
}
