package com.example.aistudyapp

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.aistudyapp.service.ImageUtils
import com.example.aistudyapp.ui.crop.CropImageView

/**
 * Interactive crop-to-scan screen that lets the student isolate a single question
 * before running OCR and/or sending the image to Gemini Vision.
 */
class CropImageActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_SOURCE_URI = "extra_source_uri"
        const val EXTRA_FALLBACK_URI = "extra_fallback_uri"
        const val EXTRA_CROPPED_URI = "extra_cropped_uri"
    }

    private lateinit var cropImageView: CropImageView
    private var currentBitmap: Bitmap? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_crop_image)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        cropImageView = findViewById(R.id.crop_image_view)
        val btnCancel = findViewById<View>(R.id.btn_crop_cancel)
        val btnRotate = findViewById<View>(R.id.btn_crop_rotate)
        val btnFull = findViewById<View>(R.id.btn_crop_full)
        val btnConfirm = findViewById<View>(R.id.btn_crop_confirm)

        val sourceUriString = intent.getStringExtra(EXTRA_SOURCE_URI)
        val fallbackUriString = intent.getStringExtra(EXTRA_FALLBACK_URI)
        if (sourceUriString.isNullOrBlank()) {
            Toast.makeText(this, "Source image not found for cropping", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val loaded = ImageUtils.loadOrientedBitmap(this, Uri.parse(sourceUriString), maxDimension = 1800)
            ?: fallbackUriString?.takeIf { it.isNotBlank() }?.let {
                ImageUtils.loadOrientedBitmap(this, Uri.parse(it), maxDimension = 1800)
            }
        if (loaded == null) {
            Toast.makeText(this, "Unable to load image for cropping. Please try another photo.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        currentBitmap = loaded
        cropImageView.setBitmap(loaded, resetCropBox = true)

        btnCancel.setOnClickListener {
            setResult(Activity.RESULT_CANCELED)
            finish()
        }

        btnRotate.setOnClickListener {
            val prev = currentBitmap ?: return@setOnClickListener
            val rotated = ImageUtils.rotateBitmap90(prev)
            if (rotated !== prev) {
                prev.recycle()
            }
            currentBitmap = rotated
            cropImageView.setBitmap(rotated, resetCropBox = true)
        }

        btnFull.setOnClickListener {
            cropImageView.resetToFullImage()
        }

        btnConfirm.setOnClickListener {
            performCropAndReturn()
        }
    }

    private fun performCropAndReturn() {
        val source = currentBitmap ?: return
        val norm = cropImageView.getNormalizedCropRect()
        val rect = ImageUtils.calculateCropRect(
            imageWidth = source.width,
            imageHeight = source.height,
            normLeft = norm.left,
            normTop = norm.top,
            normRight = norm.right,
            normBottom = norm.bottom
        )

        val cropped = Bitmap.createBitmap(source, rect.left, rect.top, rect.width, rect.height)
        val savedUri = try {
            ImageUtils.saveBitmapToQuestionImages(this, cropped)
        } catch (e: Exception) {
            Toast.makeText(this, "Error saving cropped image: ${e.message}", Toast.LENGTH_SHORT).show()
            null
        } finally {
            if (cropped !== source) {
                cropped.recycle()
            }
        }

        if (savedUri != null) {
            val resultIntent = Intent().apply {
                putExtra(EXTRA_CROPPED_URI, savedUri.toString())
            }
            setResult(Activity.RESULT_OK, resultIntent)
            finish()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        currentBitmap?.recycle()
        currentBitmap = null
    }
}
