package com.assignment.palmandfingerdetection.presentation.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.assignment.palmandfingerdetection.R

class PalmOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 5f
        color = ContextCompat.getColor(context, R.color.white)
        alpha = 220
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = ContextCompat.getColor(context, R.color.scan_overlay)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), fillPaint)

        val centerX = width / 2f
        val palmTop = height * 0.34f
        val palmBottom = height * 0.68f
        val palmHalfWidth = width * 0.18f
        val fingerWidth = width * 0.07f
        val fingerGap = width * 0.017f
        val fingerBottom = palmTop + height * 0.03f
        val fingerHeights = listOf(0.18f, 0.25f, 0.28f, 0.24f, 0.17f).map { height * it }
        val startX = centerX - (fingerWidth * 2.5f + fingerGap * 2f)

        for (index in 0 until 5) {
            val left = startX + index * (fingerWidth + fingerGap)
            val right = left + fingerWidth
            val top = fingerBottom - fingerHeights[index]
            canvas.drawRoundRect(left, top, right, fingerBottom + height * 0.08f, fingerWidth, fingerWidth, guidePaint)
        }

        val palmPath = Path().apply {
            moveTo(centerX - palmHalfWidth, palmTop)
            cubicTo(centerX - width * 0.28f, height * 0.45f, centerX - width * 0.24f, palmBottom, centerX, palmBottom)
            cubicTo(centerX + width * 0.24f, palmBottom, centerX + width * 0.28f, height * 0.45f, centerX + palmHalfWidth, palmTop)
        }
        canvas.drawPath(palmPath, guidePaint)
    }
}
