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
    private val handler = Handler(Looper.getMainLooper())
    private val settleWindow = Runnable { evaluate() }
    private var displayedApp: String? = null
    private var overlay: View? = null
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
            AccessibilityEvent.TYPE_WINDOWS_CHANGED or AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
        } else 0
        serviceInfo = info
        handler.removeCallbacks(settleWindow)
        if (!FocusState.work(this)) hide() else evaluate()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (!FocusState.work(this)) return
        evaluate()
        // Android can dispatch the window event before publishing its active root.
        handler.removeCallbacks(settleWindow)
        handler.postDelayed(settleWindow, 140)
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
        val app = foregroundRoot()?.packageName?.toString()
        if (app != null && FocusState.blocksPackage(app, FocusState.blocked(this)) &&
            app !in FocusState.protectedApps(this)
        ) {
            show(app)
        } else hide()
    }

    private fun show(app: String) {
        if (displayedApp == app) return
        hide()
        val manager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val themed = ContextThemeWrapper(this, Ui.themeRes(this))
        val view = blockPanel(themed, appLabel(app), FocusState.message(this), ::returnHome)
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
            displayedApp = app
            overlay = view
        } catch (_: WindowManager.BadTokenException) {
            // The OS disconnected the accessibility window while it was being added.
        } catch (_: SecurityException) {
            // Accessibility may have been revoked while the view was being created.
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
        displayedApp = null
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
        hide()
        FocusState.prefs(this).unregisterOnSharedPreferenceChangeListener(prefsListener)
        FocusState.refreshControls(this)
    }

    companion object {
        @Volatile var connected = false
            private set
    }
}
