package dev.personal.glyphlab

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View
import kotlin.math.min

/** Displays a 13×13 matrix. In editable mode, draw/erase by touching or dragging. */
class GlyphGridView(context: Context) : View(context) {
    var pattern: PixelPattern = PixelPattern.blank()
        set(value) { field = value; invalidate() }

    var editable: Boolean = false
    var onChange: ((PixelPattern) -> Unit)? = null
    private val litPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val darkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(58, 61, 69) }
    private var penValue = true
    private var lastPixel = -1

    init {
        contentDescription = "13 by 13 Glyph Matrix preview"
        if (editable) isClickable = true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val side = min(width, height).toFloat()
        if (side <= 0f) return
        val pitch = side / PixelPattern.SIDE
        val left = (width - side) / 2f
        val top = (height - side) / 2f
        val radius = pitch * 0.34f
        for (y in 0 until PixelPattern.SIDE) {
            for (x in 0 until PixelPattern.SIDE) {
                canvas.drawCircle(left + (x + .5f) * pitch,
                    top + (y + .5f) * pitch, radius,
                    if (pattern[x, y]) litPaint else darkPaint)
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!editable || onChange == null) return super.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastPixel = -1
                val pixel = getPixel(event.x, event.y) ?: return false
                penValue = !pattern[pixel.first, pixel.second]
                paintAt(pixel)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                getPixel(event.x, event.y)?.let(::paintAt)
                return true
            }
            MotionEvent.ACTION_UP -> {
                getPixel(event.x, event.y)?.let(::paintAt)
                performClick()
                lastPixel = -1
                return true
            }
            MotionEvent.ACTION_CANCEL -> { lastPixel = -1; return true }
        }
        return super.onTouchEvent(event)
    }

    private fun getPixel(px: Float, py: Float): Pair<Int, Int>? {
        val side = min(width, height).toFloat()
        if (side <= 0f) return null
        val dx = px - (width - side) / 2f
        val dy = py - (height - side) / 2f
        if (dx < 0 || dy < 0 || dx >= side || dy >= side) return null
        return Pair((dx * PixelPattern.SIDE / side).toInt(), (dy * PixelPattern.SIDE / side).toInt())
    }

    private fun paintAt(pixel: Pair<Int, Int>) {
        val (x, y) = pixel
        val index = y * PixelPattern.SIDE + x
        if (index == lastPixel) return
        lastPixel = index
        pattern = pattern.change(x, y, penValue)
        onChange?.invoke(pattern)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}
