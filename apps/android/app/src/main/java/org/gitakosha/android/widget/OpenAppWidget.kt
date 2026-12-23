package org.gitakosha.android.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import org.gitakosha.android.MainActivity
import org.gitakosha.android.R

class OpenAppWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, widgetIds: IntArray) {
        manager.updateAppWidget(widgetIds, views(context))
    }

    internal fun views(context: Context): RemoteViews {
        val launch = Intent.makeMainActivity(ComponentName(context, MainActivity::class.java)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
        val openApp = PendingIntent.getActivity(context, 0, launch, PendingIntent.FLAG_IMMUTABLE)
        return RemoteViews(context.packageName, R.layout.open_app_widget).apply {
            setOnClickPendingIntent(R.id.open_app_widget, openApp)
        }
    }
}
