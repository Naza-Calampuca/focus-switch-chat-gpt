package app.focusswitch.android

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.ContextThemeWrapper
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo

class FocusService : AccessibilityService() {
    private data class Gate(val app: String, val screen: YouTubeScreen? = null, val canSearch: Boolean = false)
    private val handler = Handler(Looper.getMainLooper())
    private val refresh = Runnable { evaluate() }
    private val settleWindow = Runnable { evaluate() }
    private val inspector = YouTubeInspector()
    private var displayedGate: Gate? = null
    private var overlay: View? = null
    private var searchOpening = false
    private var started = false
    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == FocusState.MESSAGE || key == "theme") hide()
        if (key == FocusState.WORK || key == null) syncEvents() else evaluate()
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        if (!started) FocusState.prefs(this).registerOnSharedPreferenceChangeListener(prefsListener)
        started = true
        connected = true
        syncEvents()
        FocusState.refreshControls(this)
    }

    private fun syncEvents() {
        val info = serviceInfo ?: return
        info.eventTypes = if (FocusState.work(this)) {
            AccessibilityEvent.TYPE_WINDOWS_CHANGED or AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or
                AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED or AccessibilityEvent.TYPE_VIEW_SELECTED
        } else 0
        serviceInfo = info
        handler.removeCallbacks(refresh)
        handler.removeCallbacks(settleWindow)
        searchOpening = false
        if (!FocusState.work(this)) hide() else evaluate()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (!FocusState.work(this)) return
        val origin = event.packageName?.toString()
        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOWS_CHANGED,
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                if (origin != packageName && !searchOpening) {
                    handler.removeCallbacks(refresh)
                    evaluate()
                    // Android can dispatch the window event before publishing its active root.
                    handler.removeCallbacks(settleWindow)
                    handler.postDelayed(settleWindow, 140)
                }
            }
            else -> if (origin == FocusState.YOUTUBE && !searchOpening && !handler.hasCallbacksCompat(refresh)) {
                handler.postDelayed(refresh, 85)
            }
        }
    }

    private fun Handler.hasCallbacksCompat(callback: Runnable): Boolean {
        if (Build.VERSION.SDK_INT >= 29) return hasCallbacks(callback)
        removeCallbacks(callback)
        return false
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        hide()
        evaluate()
    }

    private fun foregroundRoot(): AccessibilityNodeInfo? {
        val active = rootInActiveWindow
        if (active != null && active.packageName?.toString() != packageName) return active
        // The active root may be unavailable during transitions or belong to our overlay.
        val top = windows.filter {
            it.type != AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY && (it.isActive || it.isFocused)
        }.maxByOrNull { it.layer }
        return top?.root
    }

    private fun evaluate() {
        if (!started || !FocusState.work(this) || !FocusState.isEnabled(this) ||
            getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true
        ) {
            hide()
            return
        }
        val root = foregroundRoot()
        val app = root?.packageName?.toString()
        if (root == null || app == null) {
            hide()
            return
        }
        if (app == FocusState.YOUTUBE) {
            val result = inspector.inspect(root)
            val restriction = YouTubeRules.restrictionKey(result.screen)
            if (restriction != null && FocusState.restriction(this, restriction)) {
                show(Gate(app, result.screen, result.search != null))
            } else hide()
            return
        }
        if (app in FocusState.blocked(this) && app !in FocusState.protectedApps(this)) {
            show(Gate(app))
        } else hide()
    }

    private fun show(gate: Gate) {
        if (displayedGate == gate) return
        hide()
        val manager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val themed = ContextThemeWrapper(this, Ui.themeRes(this))
        val screen = gate.screen
        val (title, message) = if (screen == null) {
            appLabel(gate.app) to FocusState.message(this)
        } else {
            val section = when (screen) {
                YouTubeScreen.SHORTS -> "Shorts"
                YouTubeScreen.EXPLORE -> "Explore"
                else -> "Home"
            }
            "YouTube $section" to if (gate.canSearch) {
                "Search for a tutorial in YouTube."
            } else {
                "Search isn’t available from this screen. You can open a normal YouTube video from a direct link."
            }
        }
        val view = blockPanel(
            themed, title, message,
            if (gate.canSearch) "Search YouTube" else null,
            if (gate.canSearch) ::openSearch else null,
            ::returnHome
        )
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )
        params.setTitle("Focus Switch blocker")
        if (Build.VERSION.SDK_INT >= 30) {
            params.setFitInsetsTypes(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
        }
        try {
            manager.addView(view, params)
            displayedGate = gate
            overlay = view
        } catch (_: WindowManager.BadTokenException) {
            // The OS disconnected the accessibility window while it was being added.
        } catch (_: SecurityException) {
            // Accessibility may have been revoked while the view was being created.
        }
    }

    private fun openSearch() {
        val root = foregroundRoot() ?: return
        if (root.packageName?.toString() != FocusState.YOUTUBE) {
            hide()
            return
        }
        val search = inspector.inspect(root).search ?: return
        if (search.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
            searchOpening = true
            handler.removeCallbacks(refresh)
            handler.postDelayed({
                searchOpening = false
                evaluate()
            }, 350)
        }
    }

    private fun returnHome() {
        if (performGlobalAction(GLOBAL_ACTION_HOME)) return
        try {
            startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: android.content.ActivityNotFoundException) {
            hide()
        }
    }

    @Suppress("DEPRECATION")
    private fun appLabel(pkg: String): String = try {
        packageManager.getApplicationInfo(pkg, 0).loadLabel(packageManager).toString()
    } catch (_: android.content.pm.PackageManager.NameNotFoundException) {
        pkg
    }

    private fun hide() {
        overlay?.let { view ->
            val manager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
            try {
                manager.removeViewImmediate(view)
            } catch (_: IllegalArgumentException) {
                // The OS may already have detached the window.
            }
        }
        overlay = null
        displayedGate = null
    }

    override fun onInterrupt() {
        hide()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        stopProtection()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        stopProtection()
        super.onDestroy()
    }

    private fun stopProtection() {
        if (!started) return
        started = false
        connected = false
        handler.removeCallbacksAndMessages(null)
        searchOpening = false
        hide()
        FocusState.prefs(this).unregisterOnSharedPreferenceChangeListener(prefsListener)
        FocusState.refreshControls(this)
    }

    companion object {
        @Volatile var connected = false
            private set
    }
}
