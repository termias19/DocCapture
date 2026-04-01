package com.doccapture.service

import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.preference.PreferenceManager

/**
 * The "Doc Capture" tile in your Quick Settings panel.
 * 
 * Swipe down → tap tile → capture mode ON.
 * Tap again → capture mode OFF → processing begins.
 */
class DocCaptureTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        updateTileState()
    }

    override fun onClick() {
        super.onClick()

        val prefs = PreferenceManager.getDefaultSharedPreferences(this)
        val isActive = prefs.getBoolean("capture_active", false)

        if (isActive) {
            // Turn OFF — stop watching, start processing
            stopCaptureSession()
        } else {
            // Turn ON — start watching camera folder
            startCaptureSession()
        }

        updateTileState()
    }

    private fun startCaptureSession() {
        val prefs = PreferenceManager.getDefaultSharedPreferences(this)
        prefs.edit()
            .putBoolean("capture_active", true)
            .putLong("session_start", System.currentTimeMillis())
            .apply()

        // Start foreground service (handles ContentObserver + auto-off timer)
        val intent = Intent(this, CaptureSessionService::class.java).apply {
            action = CaptureSessionService.ACTION_START
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }

    private fun stopCaptureSession() {
        val prefs = PreferenceManager.getDefaultSharedPreferences(this)
        prefs.edit()
            .putBoolean("capture_active", false)
            .apply()

        // Stop foreground service and trigger processing
        val intent = Intent(this, CaptureSessionService::class.java).apply {
            action = CaptureSessionService.ACTION_STOP
        }
        startService(intent)
    }

    private fun updateTileState() {
        val prefs = PreferenceManager.getDefaultSharedPreferences(this)
        val isActive = prefs.getBoolean("capture_active", false)

        qsTile?.let { tile ->
            tile.state = if (isActive) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            tile.subtitle = if (isActive) "Capturing..." else "Off"
            tile.updateTile()
        }
    }
}
