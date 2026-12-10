package com.example.aistudyapp.ui.crop

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.hypot
import kotlin.math.min

/**
 * Displays the source image fitted cleanly and renders an interactive, draggable
 * crop rectangle with corner & edge handles plus rule-of-thirds grid lines.
 */
class CropImageView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private enum class DragMode {
        NONE,
        TOP_LEFT,
        TOP_RIGHT,
        BOTTOM_LEFT,
        BOTTOM_RIGHT,
        LEFT,
        TOP,
        RIGHT,
        BOTTOM,
        MOVE
    }

    private val density = resources.displayMetrics.density
    private val viewPadding = 18f * density
    private val touchRadius = 30f * density
    private val minCropSize = 48f * density
    private val cornerArmLength = 22f * density

    private var bitmap: Bitmap? = null
    private val imageBounds = RectF()
    private val cropRect = RectF()
    private var pendingNormalizedRestore: RectF? = null

    private var dragMode = DragMode.NONE
    private var lastTouchX = 0f
    private var lastTouchY = 0f

    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val scrimPaint = Paint().apply {
        color = Color.argb(165, 15, 23, 42)
        style = Paint.Style.FILL
    }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 2f * density
    }
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(110, 255, 255, 255)
        style = Paint.Style.STROKE
        strokeWidth = 1f * density
    }
    private val handlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#818CF8")
        style = Paint.Style.STROKE
        strokeWidth = 4f * density
        strokeCap = Paint.Cap.ROUND
    }

    fun setBitmap(newBitmap: Bitmap, resetCropBox: Boolean = true) {
        bitmap = newBitmap
        if (resetCropBox) {
            pendingNormalizedRestore = RectF(0.06f, 0.12f, 0.94f, 0.88f)
        }
        recomputeBounds()
        invalidate()
    }

    fun resetToFullImage() {
        if (imageBounds.isEmpty) return
        cropRect.set(imageBounds)
        invalidate()
    }

    /**
     * Returns normalized [0f..1f] crop coordinates relative to the underlying bitmap.
     */
    fun getNormalizedCropRect(): RectF {
        if (imageBounds.width() <= 0f || imageBounds.height() <= 0f) {
            return RectF(0f, 0f, 1f, 1f)
        }
        return RectF(
            ((cropRect.left - imageBounds.left) / imageBounds.width()).coerceIn(0f, 1f),
            ((cropRect.top - imageBounds.top) / imageBounds.height()).coerceIn(0f, 1f),
            ((cropRect.right - imageBounds.left) / imageBounds.width()).coerceIn(0f, 1f),
            ((cropRect.bottom - imageBounds.top) / imageBounds.height()).coerceIn(0f, 1f)
        )
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (oldw > 0 && oldh > 0 && !imageBounds.isEmpty) {
            pendingNormalizedRestore = getNormalizedCropRect()
        }
        recomputeBounds()
    }

    private fun recomputeBounds() {
        val bmp = bitmap ?: return
        val availW = (width - viewPadding * 2f).coerceAtLeast(1f)
        val availH = (height - viewPadding * 2f).coerceAtLeast(1f)
        if (width <= 0 || height <= 0) return

        val scale = min(availW / bmp.width.toFloat(), availH / bmp.height.toFloat())
        val drawW = bmp.width * scale
        val drawH = bmp.height * scale
        val left = (width - drawW) / 2f
        val top = (height - drawH) / 2f
        imageBounds.set(left, top, left + drawW, top + drawH)

        val norm = pendingNormalizedRestore ?: RectF(0.06f, 0.12f, 0.94f, 0.88f)
        cropRect.set(
            imageBounds.left + norm.left * imageBounds.width(),
            imageBounds.top + norm.top * imageBounds.height(),
            imageBounds.left + norm.right * imageBounds.width(),
            imageBounds.top + norm.bottom * imageBounds.height()
        )
        enforceMinimumBounds()
        pendingNormalizedRestore = null
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val bmp = bitmap ?: return
        if (imageBounds.isEmpty) return

        canvas.drawBitmap(bmp, null, imageBounds, bitmapPaint)

        // Draw dimmed scrim around the selected crop area
        canvas.drawRect(imageBounds.left, imageBounds.top, imageBounds.right, cropRect.top, scrimPaint)
        canvas.drawRect(imageBounds.left, cropRect.bottom, imageBounds.right, imageBounds.bottom, scrimPaint)
        canvas.drawRect(imageBounds.left, cropRect.top, cropRect.left, cropRect.bottom, scrimPaint)
        canvas.drawRect(cropRect.right, cropRect.top, imageBounds.right, cropRect.bottom, scrimPaint)

        // Rule-of-thirds grid inside crop box
        val thirdW = cropRect.width() / 3f
        val thirdH = cropRect.height() / 3f
        for (i in 1..2) {
            val x = cropRect.left + thirdW * i
            val y = cropRect.top + thirdH * i
            canvas.drawLine(x, cropRect.top, x, cropRect.bottom, gridPaint)
            canvas.drawLine(cropRect.left, y, cropRect.right, y, gridPaint)
        }

        // Crisp white border
        canvas.drawRect(cropRect, borderPaint)

        // Corner L-handles
        val arm = min(cornerArmLength, min(cropRect.width(), cropRect.height()) * 0.4f)
        // Top-left
        canvas.drawLine(cropRect.left, cropRect.top, cropRect.left + arm, cropRect.top, handlePaint)
        canvas.drawLine(cropRect.left, cropRect.top, cropRect.left, cropRect.top + arm, handlePaint)
        // Top-right
        canvas.drawLine(cropRect.right - arm, cropRect.top, cropRect.right, cropRect.top, handlePaint)
        canvas.drawLine(cropRect.right, cropRect.top, cropRect.right, cropRect.top + arm, handlePaint)
        // Bottom-left
        canvas.drawLine(cropRect.left, cropRect.bottom, cropRect.left + arm, cropRect.bottom, handlePaint)
        canvas.drawLine(cropRect.left, cropRect.bottom - arm, cropRect.left, cropRect.bottom, handlePaint)
        // Bottom-right
        canvas.drawLine(cropRect.right - arm, cropRect.bottom, cropRect.right, cropRect.bottom, handlePaint)
        canvas.drawLine(cropRect.right, cropRect.bottom - arm, cropRect.right, cropRect.bottom, handlePaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (imageBounds.isEmpty) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                dragMode = hitTest(event.x, event.y)
                lastTouchX = event.x
                lastTouchY = event.y
                return dragMode != DragMode.NONE
            }
            MotionEvent.ACTION_MOVE -> {
                if (dragMode == DragMode.NONE) return false
                val dx = event.x - lastTouchX
                val dy = event.y - lastTouchY
                applyDrag(dx, dy)
                lastTouchX = event.x
                lastTouchY = event.y
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                dragMode = DragMode.NONE
                parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun hitTest(x: Float, y: Float): DragMode {
        val nearLeft = hypot(x - cropRect.left, y - cropRect.top) <= touchRadius
        if (nearLeft) return DragMode.TOP_LEFT
        if (hypot(x - cropRect.right, y - cropRect.top) <= touchRadius) return DragMode.TOP_RIGHT
        if (hypot(x - cropRect.left, y - cropRect.bottom) <= touchRadius) return DragMode.BOTTOM_LEFT
        if (hypot(x - cropRect.right, y - cropRect.bottom) <= touchRadius) return DragMode.BOTTOM_RIGHT

        if (y in (cropRect.top - touchRadius)..(cropRect.bottom + touchRadius)) {
            if (kotlin.math.abs(x - cropRect.left) <= touchRadius) return DragMode.LEFT
            if (kotlin.math.abs(x - cropRect.right) <= touchRadius) return DragMode.RIGHT
        }
        if (x in (cropRect.left - touchRadius)..(cropRect.right + touchRadius)) {
            if (kotlin.math.abs(y - cropRect.top) <= touchRadius) return DragMode.TOP
            if (kotlin.math.abs(y - cropRect.bottom) <= touchRadius) return DragMode.BOTTOM
        }
        if (cropRect.contains(x, y)) return DragMode.MOVE
        return DragMode.NONE
    }

    private fun applyDrag(dx: Float, dy: Float) {
        val minW = min(minCropSize, imageBounds.width())
        val minH = min(minCropSize, imageBounds.height())

        when (dragMode) {
            DragMode.TOP_LEFT -> {
                cropRect.left = (cropRect.left + dx).coerceIn(imageBounds.left, cropRect.right - minW)
                cropRect.top = (cropRect.top + dy).coerceIn(imageBounds.top, cropRect.bottom - minH)
            }
            DragMode.TOP_RIGHT -> {
                cropRect.right = (cropRect.right + dx).coerceIn(cropRect.left + minW, imageBounds.right)
                cropRect.top = (cropRect.top + dy).coerceIn(imageBounds.top, cropRect.bottom - minH)
            }
            DragMode.BOTTOM_LEFT -> {
                cropRect.left = (cropRect.left + dx).coerceIn(imageBounds.left, cropRect.right - minW)
                cropRect.bottom = (cropRect.bottom + dy).coerceIn(cropRect.top + minH, imageBounds.bottom)
            }
            DragMode.BOTTOM_RIGHT -> {
                cropRect.right = (cropRect.right + dx).coerceIn(cropRect.left + minW, imageBounds.right)
                cropRect.bottom = (cropRect.bottom + dy).coerceIn(cropRect.top + minH, imageBounds.bottom)
            }
            DragMode.LEFT -> {
                cropRect.left = (cropRect.left + dx).coerceIn(imageBounds.left, cropRect.right - minW)
            }
            DragMode.RIGHT -> {
                cropRect.right = (cropRect.right + dx).coerceIn(cropRect.left + minW, imageBounds.right)
            }
            DragMode.TOP -> {
                cropRect.top = (cropRect.top + dy).coerceIn(imageBounds.top, cropRect.bottom - minH)
            }
            DragMode.BOTTOM -> {
                cropRect.bottom = (cropRect.bottom + dy).coerceIn(cropRect.top + minH, imageBounds.bottom)
            }
            DragMode.MOVE -> {
                val clampedDx = dx.coerceIn(imageBounds.left - cropRect.left, imageBounds.right - cropRect.right)
                val clampedDy = dy.coerceIn(imageBounds.top - cropRect.top, imageBounds.bottom - cropRect.bottom)
                cropRect.offset(clampedDx, clampedDy)
            }
            DragMode.NONE -> Unit
        }
    }

    private fun enforceMinimumBounds() {
        val minW = min(minCropSize, imageBounds.width())
        val minH = min(minCropSize, imageBounds.height())
        if (cropRect.width() < minW) {
            cropRect.right = (cropRect.left + minW).coerceAtMost(imageBounds.right)
            cropRect.left = (cropRect.right - minW).coerceAtLeast(imageBounds.left)
        }
        if (cropRect.height() < minH) {
            cropRect.bottom = (cropRect.top + minH).coerceAtMost(imageBounds.bottom)
            cropRect.top = (cropRect.bottom - minH).coerceAtLeast(imageBounds.top)
        }
    }
}
