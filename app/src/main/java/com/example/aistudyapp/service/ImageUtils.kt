package com.example.aistudyapp.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Shared image loading, EXIF orientation, cropping, and Base64 encoding utilities.
 */
object ImageUtils {

    data class PixelCropRect(
        val left: Int,
        val top: Int,
        val width: Int,
        val height: Int
    )

    /**
     * Converts normalized [0f..1f] crop coordinates into safe bitmap pixel bounds.
     */
    fun calculateCropRect(
        imageWidth: Int,
        imageHeight: Int,
        normLeft: Float,
        normTop: Float,
        normRight: Float,
        normBottom: Float
    ): PixelCropRect {
        require(imageWidth > 0 && imageHeight > 0) { "Image dimensions must be positive" }

        val clampedLeft = normLeft.coerceIn(0f, 1f)
        val clampedTop = normTop.coerceIn(0f, 1f)
        val clampedRight = normRight.coerceIn(clampedLeft, 1f)
        val clampedBottom = normBottom.coerceIn(clampedTop, 1f)

        val left = (clampedLeft * imageWidth).roundToInt().coerceIn(0, imageWidth - 1)
        val top = (clampedTop * imageHeight).roundToInt().coerceIn(0, imageHeight - 1)
        val right = (clampedRight * imageWidth).roundToInt().coerceIn(left + 1, imageWidth)
        val bottom = (clampedBottom * imageHeight).roundToInt().coerceIn(top + 1, imageHeight)

        return PixelCropRect(
            left = left,
            top = top,
            width = right - left,
            height = bottom - top
        )
    }

    /**
     * Creates a temporary file in app cache for full-resolution camera capture via FileProvider.
     */
    fun createTempCameraCaptureUri(context: Context): Pair<Uri, File> {
        val capturesDir = File(context.cacheDir, "captures").apply { mkdirs() }
        val file = File(capturesDir, "cam_${UUID.randomUUID().toString().substring(0, 8)}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return uri to file
    }

    /**
     * Copies a content:// or file:// URI into app cache so CropImageActivity can read it
     * reliably without cross-activity Photo Picker URI permission expiration.
     */
    fun copyUriToCacheFile(context: Context, uri: Uri): Uri? {
        try {
            if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                val existing = File(uri.path!!)
                if (existing.exists() && existing.length() > 0L) return uri
            }

            val capturesDir = File(context.cacheDir, "captures").apply { mkdirs() }
            val destFile = File(capturesDir, "src_${UUID.randomUUID().toString().substring(0, 8)}.jpg")

            val inputStream = openUriStream(context, uri) ?: return null
            inputStream.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }

            if (destFile.exists() && destFile.length() > 0L) {
                return Uri.fromFile(destFile)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    /**
     * Decodes a bitmap safely within [maxDimension], applying EXIF orientation upright.
     */
    fun loadOrientedBitmap(context: Context, uri: Uri, maxDimension: Int = 1600): Bitmap? {
        return try {
            val filePath = if (uri.scheme == "file" || uri.scheme.isNullOrEmpty()) uri.path else null
            val file = if (!filePath.isNullOrBlank()) File(filePath) else null

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            if (file != null && file.exists()) {
                BitmapFactory.decodeFile(file.absolutePath, bounds)
            } else {
                openUriStream(context, uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
            }

            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            while (bounds.outWidth / sampleSize > maxDimension * 2 ||
                bounds.outHeight / sampleSize > maxDimension * 2
            ) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = if (file != null && file.exists()) {
                BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
            } else {
                openUriStream(context, uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                }
            } ?: return null

            val orientation = readExifOrientation(context, uri)
            val oriented = applyExifTransform(decoded, orientation)
            if (oriented !== decoded) {
                decoded.recycle()
            }

            val longestEdge = max(oriented.width, oriented.height)
            if (longestEdge <= maxDimension) {
                return oriented
            }

            val scale = maxDimension.toFloat() / longestEdge.toFloat()
            val targetW = max(1, (oriented.width * scale).roundToInt())
            val targetH = max(1, (oriented.height * scale).roundToInt())
            val scaled = Bitmap.createScaledBitmap(oriented, targetW, targetH, true)
            if (scaled !== oriented) {
                oriented.recycle()
            }
            scaled
        } catch (e: Throwable) {
            e.printStackTrace()
            null
        }
    }

    fun rotateBitmap90(source: Bitmap): Bitmap {
        val matrix = Matrix().apply { postRotate(90f) }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    /**
     * Persists a cropped question bitmap inside app-private storage so Library & Gemini can always read it.
     */
    fun saveBitmapToQuestionImages(context: Context, bitmap: Bitmap, quality: Int = 92): Uri {
        val dir = File(context.filesDir, "question_images").apply { mkdirs() }
        val file = File(dir, "scan_${UUID.randomUUID().toString().substring(0, 8)}.jpg")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        }
        return Uri.fromFile(file)
    }

    fun encodeUriToBase64Jpeg(
        context: Context,
        uri: Uri,
        maxDimension: Int = 1280,
        quality: Int = 85
    ): String? {
        val bitmap = loadOrientedBitmap(context, uri, maxDimension) ?: return null
        return try {
            ByteArrayOutputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
                Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            }
        } finally {
            bitmap.recycle()
        }
    }

    private fun openUriStream(context: Context, uri: Uri): InputStream? {
        return try {
            val scheme = uri.scheme
            val path = uri.path
            when {
                scheme == "file" && !path.isNullOrBlank() -> FileInputStream(File(path))
                scheme.isNullOrEmpty() && !path.isNullOrBlank() -> FileInputStream(File(path))
                else -> {
                    context.contentResolver.openInputStream(uri)
                        ?: if (!path.isNullOrBlank()) {
                            val f = File(path)
                            if (f.exists()) FileInputStream(f) else null
                        } else null
                }
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun readExifOrientation(context: Context, uri: Uri): Int {
        return try {
            val filePath = if (uri.scheme == "file" || uri.scheme.isNullOrEmpty()) uri.path else null
            if (!filePath.isNullOrBlank()) {
                val file = File(filePath)
                if (file.exists()) {
                    val ex = ExifInterface(file.absolutePath)
                    return ex.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                }
            }
            openUriStream(context, uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (e: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
    }

    private fun applyExifTransform(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                matrix.setRotate(180f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.setRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.setRotate(-90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-90f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
