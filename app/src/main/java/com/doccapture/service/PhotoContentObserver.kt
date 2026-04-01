package com.doccapture.service

import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.provider.MediaStore
import java.io.File

class PhotoContentObserver(
    private val context: Context,
    handler: Handler,
    private val sessionDir: File,
    private val onPhotoCaptured: () -> Unit
) : ContentObserver(handler) {

    private var photoCount = 0
    private var lastProcessedPath: String? = null

    fun register() {
        context.contentResolver.registerContentObserver(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            true,
            this
        )
    }

    fun unregister() {
        context.contentResolver.unregisterContentObserver(this)
    }

    override fun onChange(selfChange: Boolean, uri: Uri?) {
        super.onChange(selfChange, uri)
        uri ?: return

        val path = getFilePath(uri) ?: return

        // Avoid processing the same photo twice
        if (path == lastProcessedPath) return
        lastProcessedPath = path

        if (isCameraPhoto(path)) {
            // Run copy on a background thread so the sleep doesn't block UI
            Thread {
                copyToSession(path)
                onPhotoCaptured()
            }.start()
        }
    }

    private fun getFilePath(uri: Uri): String? {
        try {
            val cursor = context.contentResolver.query(
                uri,
                arrayOf(MediaStore.Images.Media.DATA),
                null, null, null
            )
            cursor?.use {
                if (it.moveToFirst()) {
                    return it.getString(0)
                }
            }
        } catch (e: Exception) {
            // Ignore — file might not be queryable yet
        }
        return null
    }

    private fun isCameraPhoto(path: String): Boolean {
        val lowerPath = path.lowercase()
        return lowerPath.contains("/dcim/") || lowerPath.contains("/camera/")
    }

    private fun copyToSession(originalPath: String) {
        try {
            val sourceFile = File(originalPath)

            // Wait until the camera finishes writing the file
            var attempts = 0
            while ((!sourceFile.exists() || sourceFile.length() == 0L) && attempts < 20) {
                Thread.sleep(500)
                attempts++
            }

            // Final check
            if (!sourceFile.exists() || sourceFile.length() == 0L) return

            // Extra pause to make sure file is fully flushed
            Thread.sleep(1000)

            photoCount++
            val extension = sourceFile.extension.ifEmpty { "jpg" }
            val destFile = File(sessionDir, "photo_${String.format("%03d", photoCount)}.$extension")

            sourceFile.copyTo(destFile, overwrite = true)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}