package app.focusswitch.android

import android.content.Context
import android.content.res.Configuration
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlin.math.roundToInt

internal class Ui(val context: Context) {
    private val dark = isDark(context)
    val background = if (dark) 0xff101613.toInt() else 0xfff3f7f4.toInt()
    val surface = if (dark) 0xff1b2520.toInt() else Color.WHITE
    val ink = if (dark) 0xffedf6f0.toInt() else 0xff16271f.toInt()
    val muted = if (dark) 0xffb1c1b7.toInt() else 0xff475b50.toInt()
    val green = if (dark) 0xff80e5b7.toInt() else 0xff006545.toInt()
    val warning = if (dark) 0xffffcb91.toInt() else 0xff804208.toInt()

    fun dp(value: Int) = (value * context.resources.displayMetrics.density).roundToInt()

    fun rounded(color: Int, radius: Int = 20) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    fun column() = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    fun row() = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }

    fun text(value: CharSequence, size: Float = 16f, color: Int = ink, bold: Boolean = false) =
        TextView(context).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setLineSpacing(dp(3).toFloat(), 1f)
        }

    fun button(label: String, primary: Boolean = false, action: () -> Unit) = Button(context).apply {
        text = label
        textSize = 15f
        isAllCaps = false
        gravity = Gravity.CENTER
        minHeight = dp(48)
        minimumHeight = minHeight
        setPadding(dp(14), dp(8), dp(14), dp(8))
        setTextColor(if (primary) Color.WHITE else green)
        val fill = if (primary) 0xff006b49.toInt() else surface
        background = RippleDrawable(
            ColorStateList.valueOf(if (primary) 0x33ffffff else 0x22008055),
            rounded(fill, 16), rounded(Color.WHITE, 16)
        )
        setOnClickListener { action() }
    }

    fun add(parent: LinearLayout, child: View, gap: Int = 12) {
        parent.addView(child, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(gap) })
    }

    fun scroll(content: View) = ScrollView(context).apply {
        isFillViewport = true
        clipToPadding = false
        addView(content)
    }

    companion object {
        fun isDark(context: Context) = when (FocusState.prefs(context).getString("theme", "system")) {
            "dark" -> true
            "light" -> false
            else -> (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
        }

        fun themeRes(context: Context) = if (isDark(context)) R.style.AppThemeDark else R.style.AppTheme
    }
}

internal fun blockPanel(
    context: Context, title: String, message: String, actionLabel: String?, action: (() -> Unit)?,
    returnToWork: () -> Unit
): View {
    val ui = Ui(context)
    return FrameLayout(context).apply {
        setBackgroundColor(ui.background)
        isClickable = true
        val card = ui.column().apply {
            setPadding(ui.dp(24), ui.dp(24), ui.dp(24), ui.dp(24))
            background = ui.rounded(ui.surface, 26)
            val icon = ui.text("◉", 29f, ui.green).apply { importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO }
            ui.add(this, icon, 0)
            ui.add(this, ui.text(title, 26f, bold = true), 8)
            ui.add(this, ui.text(message, 17f, ui.muted), 12)
            if (actionLabel != null && action != null) ui.add(this, ui.button(actionLabel, true, action), 22)
            ui.add(this, ui.button("Return to work", action == null, returnToWork), if (action == null) 22 else 8)
        }
        val center = FrameLayout(context)
        center.addView(card, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER).apply {
            val margin = ui.dp(18)
            setMargins(margin, margin, margin, margin)
        })
        addView(ui.scroll(center), FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT))
    }
}
