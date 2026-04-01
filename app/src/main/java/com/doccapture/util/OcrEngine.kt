package com.doccapture.util

import android.graphics.BitmapFactory
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

/**
 * Wraps Google ML Kit Text Recognition.
 * 
 * Runs entirely on-device — no internet needed, no API key, no cost.
 * Works well on Pixel 4a hardware.
 */
object OcrEngine {

    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    /**
     * Extract text from a photo file.
     * Returns the recognized text as a string, preserving line breaks.
     */
    suspend fun extractText(photoFile: File): String = suspendCoroutine { cont ->
        try {
            val bitmap = BitmapFactory.decodeFile(photoFile.absolutePath)
            if (bitmap == null) {
                cont.resume("")
                return@suspendCoroutine
            }

            val inputImage = InputImage.fromBitmap(bitmap, 0)

            recognizer.process(inputImage)
                .addOnSuccessListener { result ->
                    // Preserve block structure with double newlines between blocks
                    val text = result.textBlocks.joinToString("\n\n") { block ->
                        block.lines.joinToString("\n") { line ->
                            line.text
                        }
                    }
                    cont.resume(text)
                }
                .addOnFailureListener { e ->
                    // Don't crash — just return empty string for this photo
                    cont.resume("")
                }
        } catch (e: Exception) {
            cont.resume("")
        }
    }

    /**
     * Data class holding OCR results for one photo.
     */
    data class OcrResult(
        val photoFile: File,
        val extractedText: String,
        val pageNumber: Int
    )
}
