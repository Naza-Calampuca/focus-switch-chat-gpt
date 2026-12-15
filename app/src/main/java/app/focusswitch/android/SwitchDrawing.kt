package app.focusswitch.android

import android.animation.ArgbEvaluator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader

class SwitchDrawing {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val color = ArgbEvaluator()
    private val track = RectF()
    private val icon = Path()

    fun draw(canvas: Canvas, amount: Float, press: Float, ready: Boolean = true) {
        val progress = amount.coerceIn(0f, 1f)
        track.set(0f, 0f, WIDTH, HEIGHT)
        val light = mix(progress, 0xff5c6573.toInt(), 0xff16a575.toInt())
        val dark = mix(progress, 0xff384250.toInt(), 0xff007957.toInt())
        paint.shader = LinearGradient(4f, 0f, WIDTH, HEIGHT, light, dark, Shader.TileMode.CLAMP)
        canvas.drawRoundRect(track, 14f, 14f, paint)
        paint.shader = null

        drawSymbol(canvas, 47f, false, 1f - progress, ready)
        drawSymbol(canvas, 19f, true, progress, ready)

        val center = (14f + 38f * amount).coerceIn(12f, 54f)
        val radius = 10.6f - press * 0.7f
        paint.color = 0x33001611
        canvas.drawOval(center - radius, 6f, center + radius, 26f, paint)
        paint.color = Color.WHITE
        canvas.drawOval(center - radius, 14f - radius + press, center + radius, 14f + radius - press, paint)
    }

    private fun drawSymbol(canvas: Canvas, x: Float, work: Boolean, opacity: Float, ready: Boolean) {
        paint.color = if (ready) Color.WHITE else 0xffffda8e.toInt()
        paint.alpha = (opacity * 255).toInt()
        if (!ready) {
            canvas.drawRoundRect(x - 0.9f, 8.5f, x + 0.9f, 15.3f, 0.9f, 0.9f, paint)
            canvas.drawCircle(x, 18f, 1f, paint)
        } else if (work) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.5f
            canvas.drawArc(x - 2.6f, 8.1f, x + 2.6f, 13.7f, 180f, 180f, false, paint)
            paint.style = Paint.Style.FILL
            canvas.drawRoundRect(x - 4.2f, 11.2f, x + 4.2f, 18.7f, 1.8f, 1.8f, paint)
        } else {
            icon.rewind()
            icon.moveTo(x + 0.9f, 8.5f)
            icon.cubicTo(x - 7f, 7.2f, x - 6.6f, 21.4f, x + 1.7f, 19.2f)
            icon.cubicTo(x + 3f, 18.8f, x + 4.5f, 17.2f, x + 4.8f, 15.8f)
            icon.cubicTo(x + 0.7f, 17.2f, x - 2.3f, 12.4f, x + 0.9f, 8.5f)
            icon.close()
            canvas.drawPath(icon, paint)
        }
    }

    private fun mix(amount: Float, start: Int, end: Int) = color.evaluate(amount, start, end) as Int

    companion object {
        const val WIDTH = 66f
        const val HEIGHT = 28f

        fun widgetBitmap(context: Context, work: Boolean, ready: Boolean): Bitmap {
            val density = context.resources.displayMetrics.density
            val bitmap = Bitmap.createBitmap((72 * density).toInt(), (34 * density).toInt(), Bitmap.Config.ARGB_8888)
            bitmap.density = context.resources.displayMetrics.densityDpi
            val canvas = Canvas(bitmap)
            canvas.scale(density, density)
            canvas.translate(3f, 3f)
            SwitchDrawing().draw(canvas, if (work) 1f else 0f, 0f, ready)
            return bitmap
        }
    }
}
