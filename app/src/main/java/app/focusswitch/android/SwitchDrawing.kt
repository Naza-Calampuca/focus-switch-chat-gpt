package app.focusswitch.android

import android.animation.ArgbEvaluator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface

class SwitchDrawing {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val color = ArgbEvaluator()
    private val font = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    private val track = RectF()

    fun draw(canvas: Canvas, amount: Float, press: Float) {
        val progress = amount.coerceIn(0f, 1f)
        track.set(0f, 0f, WIDTH, HEIGHT)
        val light = mix(progress, 0xff737b85.toInt(), 0xff1a9368.toInt())
        val dark = mix(progress, 0xff454b57.toInt(), 0xff006347.toInt())
        paint.shader = LinearGradient(4f, 0f, WIDTH, HEIGHT, light, dark, Shader.TileMode.CLAMP)
        canvas.drawRoundRect(track, 14f, 14f, paint)
        paint.shader = null

        paint.typeface = font
        paint.textSize = 9.2f
        paint.textAlign = Paint.Align.CENTER
        paint.color = Color.WHITE
        paint.alpha = (255 * (1f - progress)).toInt()
        canvas.drawText("OFF", 47f, 17.2f, paint)
        paint.alpha = (255 * progress).toInt()
        canvas.drawText("ON", 19f, 17.2f, paint)

        val center = (14f + 38f * amount).coerceIn(12f, 54f)
        val radius = 10.6f - press * 0.7f
        paint.color = 0x33001611
        canvas.drawOval(center - radius, 6f, center + radius, 26f, paint)
        paint.color = Color.WHITE
        canvas.drawOval(center - radius, 14f - radius + press, center + radius, 14f + radius - press, paint)
    }

    private fun mix(amount: Float, start: Int, end: Int) = color.evaluate(amount, start, end) as Int

    companion object {
        const val WIDTH = 66f
        const val HEIGHT = 28f

        fun widgetBitmap(context: Context, work: Boolean, ready: Boolean): Bitmap {
            val density = context.resources.displayMetrics.density
            val bitmap = Bitmap.createBitmap((72 * density).toInt(), (48 * density).toInt(), Bitmap.Config.ARGB_8888)
            bitmap.density = context.resources.displayMetrics.densityDpi
            val canvas = Canvas(bitmap)
            canvas.scale(density, density)
            canvas.save()
            canvas.translate(3f, 2f)
            SwitchDrawing().draw(canvas, if (work) 1f else 0f, 0f)
            canvas.restore()
            val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                textAlign = Paint.Align.CENTER
                textSize = 10.5f
                color = Color.WHITE
                setShadowLayer(2f, 0f, 1f, Color.BLACK)
            }
            val label = FocusState.label(work) + if (ready) "" else " !"
            text.style = Paint.Style.STROKE
            text.strokeWidth = 1.8f
            text.color = 0xcc1c231f.toInt()
            canvas.drawText(label, 36f, 43f, text)
            text.style = Paint.Style.FILL
            text.color = Color.WHITE
            canvas.drawText(label, 36f, 43f, text)
            return bitmap
        }
    }
}
