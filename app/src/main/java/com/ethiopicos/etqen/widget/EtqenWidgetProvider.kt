package com.ethiopicos.etqen.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.ethiopicos.etqen.MainActivity
import com.ethiopicos.etqen.R
import com.ethiopicos.etqen.EtCalendar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

open class EtqenWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val date = EtCalendar.today()
        val prefs = context.getSharedPreferences("etqen", Context.MODE_PRIVATE)
        val amharic = prefs.getString("lang", "AM") != "EN"
        val etText = EtCalendar.format(date, if (amharic) com.ethiopicos.etqen.Lang.AM else com.ethiopicos.etqen.Lang.EN)
        val gregorian = SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault()).format(Date())
        ids.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.etqen_widget)
            views.setTextViewText(R.id.widget_ethiopian_date, etText)
            views.setTextViewText(R.id.widget_gregorian_date, gregorian)
            val intent = Intent(context, MainActivity::class.java)
            val pending = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.widget_ethiopian_date, pending)
            manager.updateAppWidget(id, views)
        }
    }

    companion object {
        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, EtqenWidgetProvider::class.java))
            EtqenWidgetProvider().onUpdate(context, manager, ids)
        }
    }
}