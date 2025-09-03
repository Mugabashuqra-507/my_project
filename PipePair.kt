package com.example.buzzflight

import android.graphics.*

class PipePair(
    var x: Float,
    private val width: Int,
    private val gapY: Int,
    private val gapHeight: Int,
    private val pipeTop: Bitmap?,
    private val pipeBottom: Bitmap?,
    private val screenHeight: Int
) {
    var scored = false

    // rects used for collision detection
    private val topRect = RectF()
    private val bottomRect = RectF()

    // Fallback paint for when bitmaps are null
    private val pipePaint = Paint().apply {
        color = Color.GREEN
        isAntiAlias = true
    }

    fun update(speed: Float) {
        x -= speed
        updateRects()
    }

    private fun updateRects() {
        // Top pipe (drawn upside down)
        topRect.set(
            x,
            0f,
            x + width,
            gapY.toFloat()
        )

        // Bottom pipe (drawn normally)
        bottomRect.set(
            x,
            (gapY + gapHeight).toFloat(),
            x + width,
            screenHeight.toFloat()
        )
    }

    fun draw(canvas: Canvas) {
        // Draw top pipe
        if (pipeTop != null) {
            val srcTop = Rect(0, 0, pipeTop.width, pipeTop.height)
            val dstTop = Rect(
                x.toInt(),
                gapY - pipeTop.height,
                (x + width).toInt(),
                gapY
            )
            canvas.drawBitmap(pipeTop, srcTop, dstTop, null)
        } else {
            // Fallback: draw green rectangle for top pipe
            canvas.drawRect(topRect, pipePaint)
        }

        // Draw bottom pipe
        if (pipeBottom != null) {
            val srcBottom = Rect(0, 0, pipeBottom.width, pipeBottom.height)
            val dstBottom = Rect(
                x.toInt(),
                gapY + gapHeight,
                (x + width).toInt(),
                gapY + gapHeight + pipeBottom.height
            )
            canvas.drawBitmap(pipeBottom, srcBottom, dstBottom, null)
        } else {
            // Fallback: draw green rectangle for bottom pipe
            canvas.drawRect(bottomRect, pipePaint)
        }
    }

    fun collidesWith(bee: RectF): Boolean {
        return RectF.intersects(bee, topRect) || RectF.intersects(bee, bottomRect)
    }

    fun isOffScreen(): Boolean {
        return x + width < 0
    }
}