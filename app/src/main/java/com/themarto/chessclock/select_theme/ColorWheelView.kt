package com.themarto.chessclock.select_theme

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.SweepGradient
import android.util.AttributeSet
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import androidx.core.view.ViewCompat
import com.themarto.chessclock.R
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/** Hue increases clockwise from red. Saturation increases from white to the rim. */
class ColorWheelView(context: Context, attrs: AttributeSet?) : View(context, attrs) {
    private val density = resources.displayMetrics.density
    private val spectrum = Paint(Paint.ANTI_ALIAS_FLAG)
    private val white = Paint(Paint.ANTI_ALIAS_FLAG)
    private val marker = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private var radius = 0f
    private var hue = 0f
    private var saturation = 0f
    var onChange: ((Float, Float) -> Unit)? = null

    init {
        isFocusable = true
        contentDescription = context.getString(R.string.theme_wheel)
        ViewCompat.addAccessibilityAction(this, context.getString(R.string.theme_next_hue)) { _, _ ->
            select(hue + 15f, saturation)
            true
        }
        ViewCompat.addAccessibilityAction(this, context.getString(R.string.theme_more_saturation)) { _, _ ->
            select(hue, saturation + 0.1f)
            true
        }
        ViewCompat.addAccessibilityAction(this, context.getString(R.string.theme_less_saturation)) { _, _ ->
            select(hue, saturation - 0.1f)
            true
        }
    }

    fun setSelection(degrees: Float, amount: Float) {
        hue = degrees
        saturation = amount
        ViewCompat.setStateDescription(this, context.getString(
            R.string.theme_wheel_state, hue.roundToInt() % 360, (saturation * 100).roundToInt()
        ))
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        radius = (minOf(w, h) / 2f - 12 * density).coerceAtLeast(1f)
        val x = w / 2f
        val y = h / 2f
        spectrum.shader = SweepGradient(x, y, intArrayOf(
            Color.RED, Color.YELLOW, Color.GREEN, Color.CYAN, Color.BLUE, Color.MAGENTA, Color.RED
        ), null)
        white.shader = RadialGradient(x, y, radius, Color.WHITE, 0x00FFFFFF, Shader.TileMode.CLAMP)
    }

    override fun onDraw(canvas: Canvas) {
        val x = width / 2f
        val y = height / 2f
        canvas.drawCircle(x, y, radius, spectrum)
        canvas.drawCircle(x, y, radius, white)
        val angle = Math.toRadians(hue.toDouble())
        val px = x + radius * saturation * cos(angle).toFloat()
        val py = y + radius * saturation * sin(angle).toFloat()
        marker.strokeWidth = 4 * density
        marker.color = Color.BLACK
        canvas.drawCircle(px, py, 9 * density, marker)
        marker.strokeWidth = 2 * density
        marker.color = Color.WHITE
        canvas.drawCircle(px, py, 9 * density, marker)
    }

    private fun select(degrees: Float, amount: Float) {
        setSelection((degrees + 360f) % 360f, amount.coerceIn(0f, 1f))
        onChange?.invoke(hue, saturation)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val dx = event.x - width / 2f
        val dy = event.y - height / 2f
        val distance = hypot(dx, dy)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (distance > radius + 12 * density) return false
                parent?.requestDisallowInterceptTouchEvent(true)
                isPressed = true
            }
            MotionEvent.ACTION_MOVE -> Unit
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                isPressed = false
                if (event.actionMasked == MotionEvent.ACTION_CANCEL) return true
            }
            else -> return true
        }
        val degrees = if (distance == 0f) hue else Math.toDegrees(atan2(dy, dx).toDouble()).toFloat()
        select(degrees, distance / radius)
        if (event.actionMasked == MotionEvent.ACTION_UP) performClick()
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> select(hue - 5f, saturation)
            KeyEvent.KEYCODE_DPAD_RIGHT -> select(hue + 5f, saturation)
            KeyEvent.KEYCODE_DPAD_UP -> select(hue, saturation + 0.05f)
            KeyEvent.KEYCODE_DPAD_DOWN -> select(hue, saturation - 0.05f)
            else -> return super.onKeyDown(keyCode, event)
        }
        return true
    }
}
