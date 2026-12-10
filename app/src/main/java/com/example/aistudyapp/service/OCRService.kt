package com.example.aistudyapp.service

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine
import kotlin.math.max
import kotlin.math.roundToInt

class OCRService(private val context: Context) {

    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    suspend fun extractTextFromBitmap(bitmap: Bitmap): String = suspendCoroutine { continuation ->
        try {
            val prepared = upscaleIfTooSmall(bitmap)
            val image = InputImage.fromBitmap(prepared, 0)
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    if (prepared !== bitmap) prepared.recycle()
                    continuation.resume(visionText.text.trim())
                }
                .addOnFailureListener { e ->
                    if (prepared !== bitmap) prepared.recycle()
                    continuation.resumeWithException(e)
                }
        } catch (e: Exception) {
            continuation.resumeWithException(e)
        }
    }

    suspend fun extractTextFromUri(uri: Uri): String {
        val orientedBitmap = ImageUtils.loadOrientedBitmap(context, uri, maxDimension = 1600)
        if (orientedBitmap != null) {
            return try {
                extractTextFromBitmap(orientedBitmap)
            } finally {
                orientedBitmap.recycle()
            }
        }

        return suspendCoroutine { continuation ->
            try {
                val image = InputImage.fromFilePath(context, uri)
                recognizer.process(image)
                    .addOnSuccessListener { visionText ->
                        continuation.resume(visionText.text.trim())
                    }
                    .addOnFailureListener { e ->
                        continuation.resumeWithException(e)
                    }
            } catch (e: Exception) {
                continuation.resumeWithException(e)
            }
        }
    }

    /**
     * Tightly cropped single-line equations can be below ML Kit's ideal glyph height;
     * scaling small crops up to ~800px on the longest side improves recognition accuracy.
     */
    private fun upscaleIfTooSmall(bitmap: Bitmap): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest >= 600 || longest <= 0) return bitmap
        val scale = 800f / longest.toFloat()
        val targetW = max(1, (bitmap.width * scale).roundToInt())
        val targetH = max(1, (bitmap.height * scale).roundToInt())
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }
}
