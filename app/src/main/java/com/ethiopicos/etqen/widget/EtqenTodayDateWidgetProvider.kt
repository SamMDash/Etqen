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
        val date = EtCalendar.today()
        val prefs = context.getSharedPreferences("etqen", Context.MODE_PRIVATE)
        val lang = if (prefs.getString("lang", "AM") == "EN") Lang.EN else Lang.AM
        val views = RemoteViews(context.packageName, R.layout.etqen_today_date_widget)
        views.setTextViewText(R.id.today_widget_day, date.day.toString())
        views.setTextViewText(R.id.today_widget_month, EtCalendar.month(date, lang))
        views.setTextViewText(R.id.today_widget_year, date.year.toString() + " E.C.")
        val pending = PendingIntent.getActivity(context, 14, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        views.setOnClickPendingIntent(R.id.today_date_widget_root, pending)
        ids.forEach { manager.updateAppWidget(it, views) }
    }
}
