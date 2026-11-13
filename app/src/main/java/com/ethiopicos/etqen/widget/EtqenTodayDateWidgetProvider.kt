package com.ethiopicos.etqen.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.ethiopicos.etqen.EtCalendar
import com.ethiopicos.etqen.Lang
import com.ethiopicos.etqen.MainActivity
import com.ethiopicos.etqen.R

class EtqenTodayDateWidgetProvider : EtqenWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        updateWidgets(context, manager, ids)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle
    ) {
        updateWidgets(context, manager, intArrayOf(appWidgetId))
    }

    private fun updateWidgets(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val date = EtCalendar.today()
        val prefs = context.getSharedPreferences("etqen", Context.MODE_PRIVATE)
        val lang = if (prefs.getString("lang", "AM") == "EN") Lang.EN else Lang.AM
        val pending = PendingIntent.getActivity(context, 14, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        ids.forEach { id ->
            val options = manager.getAppWidgetOptions(id)
            val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
            val minHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
            val compact = minWidth <= 140 || minHeight <= 85
            val views = RemoteViews(context.packageName, R.layout.etqen_today_date_widget)
            views.setTextViewText(R.id.today_widget_day, date.day.toString())
            views.setTextViewText(R.id.today_widget_month, EtCalendar.month(date, lang))
            views.setTextViewText(R.id.today_widget_year, date.year.toString() + " E.C.")
            views.setTextViewTextSize(R.id.today_widget_day, android.util.TypedValue.COMPLEX_UNIT_SP, if (compact) 54f else 64f)
            views.setTextViewTextSize(R.id.today_widget_month, android.util.TypedValue.COMPLEX_UNIT_SP, if (compact) 14f else 17f)
            views.setTextViewTextSize(R.id.today_widget_year, android.util.TypedValue.COMPLEX_UNIT_SP, if (compact) 10f else 12f)
            views.setOnClickPendingIntent(R.id.today_date_widget_root, pending)
            manager.updateAppWidget(id, views)
        }
    }
}
