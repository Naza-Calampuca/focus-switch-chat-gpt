package app.focusswitch.android

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private enum class Screen { MAIN, APPS, YOUTUBE, SETTINGS, PREVIEW }
    private lateinit var ui: Ui
    private var screen = Screen.MAIN
    private var modeLabel: TextView? = null
    private var protectionLabel: TextView? = null
    private var setupButton: View? = null
    private var animatedSwitch: AnimatedSwitch? = null
    private data class AppEntry(val id: String, val label: String, val activity: android.content.pm.ResolveInfo)
    private val stateChanged = { refreshStatus() }
    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == FocusState.WORK) refreshStatus()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(Ui.themeRes(this))
        super.onCreate(savedInstanceState)
        ui = Ui(this)
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        show(savedInstanceState?.getString("screen")?.let { Screen.valueOf(it) } ?: Screen.MAIN)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("screen", screen.name)
        super.onSaveInstanceState(outState)
    }

    override fun onStart() {
        super.onStart()
        FocusState.uiListeners.add(stateChanged)
        FocusState.prefs(this).registerOnSharedPreferenceChangeListener(prefsListener)
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    override fun onStop() {
        FocusState.uiListeners.remove(stateChanged)
        FocusState.prefs(this).unregisterOnSharedPreferenceChangeListener(prefsListener)
        super.onStop()
    }

    @Deprecated("Used for navigation on platform Activity across the supported API range.")
    override fun onBackPressed() {
        when (screen) {
            Screen.MAIN -> super.onBackPressed()
            Screen.PREVIEW -> show(Screen.SETTINGS)
            else -> show(Screen.MAIN)
        }
    }

    private fun show(next: Screen) {
        screen = next
        modeLabel = null
        protectionLabel = null
        setupButton = null
        animatedSwitch = null
        if (next == Screen.PREVIEW) {
            install(blockPanel(this, "Blocked app", FocusState.message(this), null, null) { show(Screen.SETTINGS) })
            return
        }
        val body = ui.column().apply { setPadding(ui.dp(22), ui.dp(16), ui.dp(22), ui.dp(24)) }
        if (next != Screen.MAIN) ui.add(body, ui.button("Back") { show(Screen.MAIN) }, 0)
        when (next) {
            Screen.MAIN -> main(body)
            Screen.APPS -> apps(body)
            Screen.YOUTUBE -> youtube(body)
            Screen.SETTINGS -> settings(body)
            Screen.PREVIEW -> Unit
        }
        install(ui.scroll(body))
        refreshStatus()
    }

    private fun install(content: View) {
        val root = android.widget.FrameLayout(this).apply {
            setBackgroundColor(ui.background)
            addView(content, android.widget.FrameLayout.LayoutParams(-1, -1))
        }
        root.setOnApplyWindowInsetsListener { view, insets ->
            if (Build.VERSION.SDK_INT >= 30) {
                val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                val keyboard = insets.getInsets(WindowInsets.Type.ime())
                view.setPadding(bars.left, bars.top, bars.right, maxOf(bars.bottom, keyboard.bottom))
                WindowInsets.CONSUMED
            } else insets
        }
        if (Build.VERSION.SDK_INT >= 30) window.setDecorFitsSystemWindows(false)
        setContentView(root)
        if (Build.VERSION.SDK_INT >= 30) {
            window.insetsController?.setSystemBarsAppearance(
                if (Ui.isDark(this)) 0 else android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                    android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
                android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                    android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
            )
        }
    }

    private fun main(body: LinearLayout) {
        ui.add(body, ui.text("Focus Switch", 34f, bold = true), 18)

        val card = ui.column().apply {
            background = ui.rounded(ui.surface, 26)
            setPadding(ui.dp(20), ui.dp(16), ui.dp(20), ui.dp(20))
        }
        animatedSwitch = AnimatedSwitch(this, FocusState.work(this)) { FocusState.setWork(this, it) }
        card.addView(animatedSwitch, LinearLayout.LayoutParams(-1, ui.dp(86)))
        modeLabel = ui.text("", 24f, bold = true).apply { gravity = android.view.Gravity.CENTER }
        protectionLabel = statusText().apply { gravity = android.view.Gravity.CENTER }
        ui.add(card, modeLabel!!, 4)
        ui.add(card, protectionLabel!!, 4)
        val setup = ui.button("Accessibility setup") { permissionHelp() }
        setupButton = setup
        ui.add(card, setup)
        ui.add(body, card, 20)

        val installed = installedApps().count { it.id in FocusState.blocked(this) }
        val appCount = if (installed == 1) "1 selected app" else "$installed selected apps"
        ui.add(body, ui.button("Blocked apps · $appCount") { show(Screen.APPS) }, 20)
        ui.add(body, ui.button("YouTube Focus Mode") { show(Screen.YOUTUBE) }, 8)
        ui.add(body, ui.button("Settings and message") { show(Screen.SETTINGS) }, 8)
    }

    private fun statusText() = ui.text("", 15f, ui.muted)

    private fun refreshStatus() {
        val work = FocusState.work(this)
        val connected = FocusState.isConnected(this)
        modeLabel?.text = FocusState.label(work)
        animatedSwitch?.render(work)
        setupButton?.visibility = if (connected) View.GONE else View.VISIBLE
        protectionLabel?.apply {
            setTextColor(if (connected) ui.muted else ui.warning)
            text = when {
                !FocusState.isEnabled(this@MainActivity) -> "Accessibility permission needed"
                !connected -> "Accessibility service disconnected"
                work -> "Protection active"
                else -> "Protection paused"
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun installedApps(): List<AppEntry> {
        val launch = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val protected = FocusState.protectedApps(this)
        return packageManager.queryIntentActivities(launch, 0)
            .filterNot { it.activityInfo.packageName in protected }
            .map { AppEntry(it.activityInfo.packageName, it.loadLabel(packageManager).toString(), it) }
            .distinctBy { it.id }
            .sortedBy { it.label.lowercase() }
    }

    @Suppress("UseSwitchCompatOrMaterialXml")
    private fun apps(body: LinearLayout) {
        ui.add(body, ui.text("Blocked apps", 29f, bold = true))
        val entries = installedApps()
        val query = EditText(this).apply {
            hint = "Search installed apps"
            isSingleLine = true
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        }
        val list = ui.column()
        body.isFocusableInTouchMode = true
        ui.add(body, query)
        var selectedOnly = false
        fun drawApps() {
            val selected = FocusState.blocked(this)
            val filter = query.text.toString().trim()
            val visible = entries.filter { (!selectedOnly || it.id in selected) &&
                (it.label.contains(filter, true) || it.id.contains(filter, true))
            }
            list.removeAllViews()
            if (visible.isEmpty()) ui.add(list, ui.text("No matching apps.", color = ui.muted))
            visible.forEach { entry ->
                val row = ui.row().apply {
                    setPadding(ui.dp(12), ui.dp(4), ui.dp(12), ui.dp(4))
                    background = ui.rounded(ui.surface, 14)
                }
                val icon = ImageView(this).apply {
                    setImageDrawable(entry.activity.loadIcon(packageManager))
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                }
                row.addView(icon, LinearLayout.LayoutParams(ui.dp(28), ui.dp(28)).apply {
                    marginEnd = ui.dp(12)
                })
                val toggle = Switch(this).apply {
                    text = entry.label
                    textSize = 16f
                    minHeight = ui.dp(48)
                    isChecked = entry.id in selected
                    setOnCheckedChangeListener { _, checked ->
                        val current = FocusState.blocked(this@MainActivity)
                        val updated = if (checked) current + entry.id else current - entry.id
                        FocusState.prefs(this@MainActivity).edit().putStringSet(FocusState.BLOCKED, updated).apply()
                        if (selectedOnly) list.post { drawApps() }
                    }
                }
                row.addView(toggle, LinearLayout.LayoutParams(0, -2, 1f))
                ui.add(list, row, 6)
            }
        }
        ui.add(body, Switch(this).apply {
            text = "Show selected apps only"
            minHeight = ui.dp(48)
            setOnCheckedChangeListener { _, value -> selectedOnly = value; drawApps() }
        }, 6)
        ui.add(body, list, 4)
        query.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = drawApps()
            override fun afterTextChanged(s: Editable?) = Unit
        })
        drawApps()
        body.requestFocus()
    }

    @Suppress("UseSwitchCompatOrMaterialXml")
    private fun youtube(body: LinearLayout) {
        ui.add(body, ui.text("YouTube Focus Mode", 29f, bold = true))
        ui.add(body, ui.text("Experimental. Restrictions depend on the controls exposed by your version of YouTube. Recognized search and normal playback screens stay available.", 15f, ui.muted))
        ui.add(body, option("Block Home feed", FocusState.HOME, true))
        ui.add(body, option("Block Shorts", FocusState.SHORTS, true), 4)
        ui.add(body, option("Block Explore and Trending", FocusState.EXPLORE, false), 4)
        ui.add(body, ui.text("Video recommendations", 18f, bold = true), 20)
        ui.add(body, ui.text("Unavailable in v0.1.0. This includes Shorts shelves and end screens.", 15f, ui.muted), 4)
    }

    private fun option(label: String, key: String, default: Boolean) = Switch(this).apply {
        text = label
        textSize = 16f
        minHeight = ui.dp(48)
        isChecked = FocusState.prefs(this@MainActivity).getBoolean(key, default)
        setOnCheckedChangeListener { _, value ->
            FocusState.prefs(this@MainActivity).edit().putBoolean(key, value).apply()
        }
    }

    private fun settings(body: LinearLayout) {
        ui.add(body, ui.text("Settings", 29f, bold = true))
        ui.add(body, ui.text("Motivational message", 18f, bold = true), 20)
        val editor = EditText(this).apply {
            setText(FocusState.message(this@MainActivity))
            hint = FocusState.DEFAULT_MESSAGE
            gravity = android.view.Gravity.TOP
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            minLines = 3
            maxLines = 7
            filters = arrayOf(android.text.InputFilter.LengthFilter(2000))
        }
        ui.add(body, editor, 6)
        fun save() {
            val message = editor.text.toString().ifBlank { FocusState.DEFAULT_MESSAGE }
            FocusState.prefs(this).edit().putString(FocusState.MESSAGE, message).apply()
            getSystemService(InputMethodManager::class.java)?.hideSoftInputFromWindow(editor.windowToken, 0)
            editor.clearFocus()
        }
        ui.add(body, ui.button("Save message", true) {
            save()
            Toast.makeText(this, "Message saved", Toast.LENGTH_SHORT).show()
        })
        ui.add(body, ui.button("Preview blocking screen") { save(); show(Screen.PREVIEW) }, 6)
        protectionLabel = statusText()
        ui.add(body, protectionLabel!!, 24)
        ui.add(body, ui.button("Accessibility setup") { permissionHelp() }, 4)
        ui.add(body, option("Haptic feedback in the app", "haptic", true))
        ui.add(body, ui.button("Appearance") {
            val values = arrayOf("system", "light", "dark")
            val selected = values.indexOf(FocusState.prefs(this).getString("theme", "system"))
            AlertDialog.Builder(this).setTitle("Appearance")
                .setSingleChoiceItems(arrayOf("Match system", "Light", "Dark"), selected) { dialog, index ->
                    save()
                    FocusState.prefs(this).edit().putString("theme", values[index]).apply()
                    dialog.dismiss()
                    recreate()
                }.setNegativeButton("Cancel", null).show()
        }, 8)
        ui.add(body, ui.text("Home screen widget", 18f, bold = true), 22)
        ui.add(body, ui.text("Touch and hold a blank spot on the home screen. Open Widgets, find Focus Switch, then tap Add. A lock marks Work Mode, a moon marks Free Time, and an exclamation mark means Accessibility is unavailable.", 15f, ui.muted), 4)
        ui.add(body, ui.text("Quick Settings tile", 18f, bold = true), 20)
        ui.add(body, ui.text("Swipe down twice, tap Edit, and add Focus Switch from the available buttons.", 15f, ui.muted), 4)
        ui.add(body, ui.text("Focus Switch 0.1.1", 14f, ui.muted), 24)
        body.isFocusableInTouchMode = true
        body.requestFocus()
    }

    private fun permissionHelp() {
        AlertDialog.Builder(this)
            .setTitle("Enable Accessibility")
            .setMessage("Focus Switch uses Accessibility to identify the foreground app and recognize YouTube screens. It uses that information locally to show your blocking screen. Open Accessibility, choose Installed apps, then turn on Focus Switch.")
            .setPositiveButton("Open Accessibility") { _, _ -> startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
