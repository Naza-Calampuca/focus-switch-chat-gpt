package app.focusswitch.android

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.accessibility.AccessibilityNodeInfo
import android.view.animation.OvershootInterpolator
import kotlin.math.abs
import kotlin.math.min

internal class AnimatedSwitch(context: Context, initial: Boolean, private val changed: (Boolean) -> Unit) :
    View(context) {
    private val drawing = SwitchDrawing()
    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private var checked = initial
    private var fraction = if (initial) 1f else 0f
    private var compression = 0f
    private var downX = 0f
    private var downY = 0f
    private var dragging = false
    private var animation: ValueAnimator? = null
    private var pressAnimation: ValueAnimator? = null

    init {
        isClickable = true
        isFocusable = true
        contentDescription = "Work Mode"
    }

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.className = "android.widget.Switch"
        info.isCheckable = true
        info.isChecked = checked
    }

    private fun trackWidth() = min(width * 0.84f, height * SwitchDrawing.WIDTH / SwitchDrawing.HEIGHT * 0.82f)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val scale = trackWidth() / SwitchDrawing.WIDTH
        canvas.save()
        canvas.translate((width - SwitchDrawing.WIDTH * scale) / 2, (height - SwitchDrawing.HEIGHT * scale) / 2)
        canvas.scale(scale, scale)
        drawing.draw(canvas, fraction, compression)
        canvas.restore()
    }

    fun render(value: Boolean) {
        if (checked == value) return
        checked = value
        settle()
    }

    override fun performClick(): Boolean {
        super.performClick()
        choose(!checked)
        return true
    }

    private fun choose(value: Boolean) {
        if (value != checked) {
            checked = value
            if (FocusState.prefs(context).getBoolean("haptic", true)) {
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
            changed(value)
        }
        settle()
    }

    private fun press(value: Float) {
        pressAnimation?.cancel()
        pressAnimation = ValueAnimator.ofFloat(compression, value).apply {
            duration = 75
            addUpdateListener { compression = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    private fun settle() {
        press(0f)
        animation?.cancel()
        animation = ValueAnimator.ofFloat(fraction, if (checked) 1f else 0f).apply {
            duration = 270
            interpolator = OvershootInterpolator(0.85f)
            addUpdateListener { fraction = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                animation?.cancel()
                downX = event.x
                downY = event.y
                dragging = false
                isPressed = true
                press(1f)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.x - downX
                if (!dragging && abs(dx) > slop && abs(dx) > abs(event.y - downY)) {
                    dragging = true
                    parent?.requestDisallowInterceptTouchEvent(true)
                }
                if (dragging) {
                    val travel = trackWidth() * 38f / SwitchDrawing.WIDTH
                    if (travel > 0) fraction = ((if (checked) 1f else 0f) + dx / travel).coerceIn(0f, 1f)
                    invalidate()
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                isPressed = false
                if (dragging) choose(fraction >= 0.5f) else if (
                    event.x in 0f..width.toFloat() && event.y in 0f..height.toFloat()
                ) performClick() else settle()
                dragging = false
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                isPressed = false
                dragging = false
                settle()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun onDetachedFromWindow() {
        animation?.cancel()
        pressAnimation?.cancel()
        super.onDetachedFromWindow()
    }
}
