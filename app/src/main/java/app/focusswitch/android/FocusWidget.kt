package app.focusswitch.android

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.RemoteViews

class FocusWidget : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            TOGGLE -> FocusState.toggle(context)
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> refresh(context)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        render(context, manager, ids)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, manager: AppWidgetManager, id: Int, options: Bundle
    ) {
        render(context, manager, intArrayOf(id))
    }

    companion object {
        private const val TOGGLE = "app.focusswitch.android.TOGGLE_WIDGET"

        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            render(context, manager, manager.getAppWidgetIds(ComponentName(context, FocusWidget::class.java)))
        }

        private fun render(context: Context, manager: AppWidgetManager, ids: IntArray) {
            if (ids.isEmpty()) return
            val work = FocusState.work(context)
            val ready = FocusState.isConnected(context)
            val views = RemoteViews(context.packageName, R.layout.focus_widget)
            views.setImageViewBitmap(R.id.widget_switch, SwitchDrawing.widgetBitmap(context, work, ready))
            val status = if (ready) "" else ". Accessibility unavailable"
            views.setContentDescription(R.id.widget_root, FocusState.label(work) + status + ". Toggle focus mode.")
            val intent = Intent(context, FocusWidget::class.java).setAction(TOGGLE)
            val pending = PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            manager.updateAppWidget(ids, views)
        }
    }
}
