package app.focusswitch.android

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.service.quicksettings.TileService

object FocusState {
    const val YOUTUBE = "com.google.android.youtube"
    const val DEFAULT_MESSAGE = "Don't waste your precious time. You can check this later."
    const val WORK = "work"
    const val BLOCKED = "blocked"
    const val MESSAGE = "message"
    const val HOME = "youtube_home"
    const val SHORTS = "youtube_shorts"
    const val EXPLORE = "youtube_explore"
    internal val uiListeners = mutableSetOf<() -> Unit>()

    private val defaults = setOf(
        "com.twitter.android", "com.instagram.android", "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill", "com.facebook.katana", "com.facebook.lite",
        "com.reddit.frontpage"
    )
    private val protectedPackages = setOf(
        "android", "com.android.settings", "com.android.systemui",
        "com.android.dialer", "com.google.android.dialer", "com.samsung.android.dialer",
        "com.android.phone", "com.android.server.telecom", "com.samsung.android.app.telephonyui",
        "com.samsung.android.incallui", "com.samsung.android.emergency", "com.sec.android.emergencylauncher",
        "com.android.emergency", "com.android.cellbroadcastreceiver",
        "com.google.android.cellbroadcastreceiver", "com.android.contacts",
        "com.google.android.contacts", "com.samsung.android.app.contacts",
        "com.android.permissioncontroller", "com.google.android.permissioncontroller",
        "com.android.packageinstaller", "com.google.android.packageinstaller",
        "com.samsung.android.packageinstaller", "com.sec.android.app.launcher"
    )

    fun prefs(context: Context) = context.getSharedPreferences("focus", Context.MODE_PRIVATE)

    fun work(context: Context) = prefs(context).getBoolean(WORK, false)
    fun label(work: Boolean) = if (work) "Work Mode" else "Free Time"

    fun setWork(context: Context, work: Boolean) {
        prefs(context).edit().putBoolean(WORK, work).apply()
        refreshControls(context)
    }

    fun toggle(context: Context) = setWork(context, !work(context))
    fun message(context: Context) = prefs(context).getString(MESSAGE, DEFAULT_MESSAGE) ?: DEFAULT_MESSAGE
    fun blocked(context: Context) = prefs(context).getStringSet(BLOCKED, defaults).orEmpty().toSet()
    fun restriction(context: Context, key: String) = prefs(context).getBoolean(key, key != EXPLORE)

    fun isConnected(context: Context) = FocusService.connected && isEnabled(context)

    fun isEnabled(context: Context): Boolean {
        val service = ComponentName(context, FocusService::class.java)
        return Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            .orEmpty().split(':').any { ComponentName.unflattenFromString(it) == service }
    }

    fun refreshControls(context: Context) {
        FocusWidget.refresh(context)
        TileService.requestListeningState(context, ComponentName(context, FocusTile::class.java))
        uiListeners.toList().forEach { it() }
    }

    @Suppress("DEPRECATION")
    fun protectedApps(context: Context): Set<String> {
        val pm = context.packageManager
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val call = Intent(Intent.ACTION_DIAL, Uri.parse("tel:"))
        val dialers = pm.queryIntentActivities(call, PackageManager.MATCH_ALL)
            .map { it.activityInfo.packageName }
        return protectedPackages + pm.queryIntentActivities(home, PackageManager.MATCH_ALL)
            .map { it.activityInfo.packageName } + dialers + setOf(context.packageName, YOUTUBE)
    }
}
