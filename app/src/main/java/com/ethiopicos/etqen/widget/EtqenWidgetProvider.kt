package com.ethiopicos.etqen.widget

import com.ethiopicos.etqen.core.localization.Lang

import com.ethiopicos.etqen.core.calendar.EtCalendar

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.graphics.Color
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.ethiopicos.etqen.MainActivity
import com.ethiopicos.etqen.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object WidgetAppearance {
    fun backgroundColor(context: Context): Int {
        val prefs = context.getSharedPreferences("etqen", Context.MODE_PRIVATE)
        val opacity = prefs.getInt("widget_background_opacity", 100).coerceIn(0, 100)
        val dark = prefs.getBoolean("dark", false)
        val base = if (dark) Color.rgb(31, 35, 44) else Color.rgb(239, 242, 247)
        return Color.argb(opacity * 255 / 100, Color.red(base), Color.green(base), Color.blue(base))
    }

    fun primaryTextColor(context: Context): Int =
        if (context.getSharedPreferences("etqen", Context.MODE_PRIVATE).getBoolean("dark", false))
            Color.rgb(244, 246, 251) else Color.rgb(39, 47, 61)

    fun secondaryTextColor(context: Context): Int =
        if (context.getSharedPreferences("etqen", Context.MODE_PRIVATE).getBoolean("dark", false))
            Color.rgb(190, 198, 213) else Color.rgb(91, 103, 122)

    fun accentTextColor(context: Context): Int =
        if (context.getSharedPreferences("etqen", Context.MODE_PRIVATE).getBoolean("dark", false))
            Color.rgb(190, 204, 239) else Color.rgb(91, 111, 151)

    fun refreshAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val providers = listOf(
            EtqenWidgetProvider::class.java,
            EtqenMinimalWidgetProvider::class.java,
            EtqenTodayDateWidgetProvider::class.java,
            EtqenMonthWidgetProvider::class.java,
            EtqenNextEventWidgetProvider::class.java
        )
        providers.forEach { provider ->
            val ids = manager.getAppWidgetIds(ComponentName(context, provider))
            if (ids.isNotEmpty()) {
                when (provider) {
                    EtqenWidgetProvider::class.java -> EtqenWidgetProvider().onUpdate(context, manager, ids)
                    EtqenMinimalWidgetProvider::class.java -> EtqenMinimalWidgetProvider().onUpdate(context, manager, ids)
                    EtqenTodayDateWidgetProvider::class.java -> EtqenTodayDateWidgetProvider().onUpdate(context, manager, ids)
                    EtqenMonthWidgetProvider::class.java -> EtqenMonthWidgetProvider().onUpdate(context, manager, ids)
                    EtqenNextEventWidgetProvider::class.java -> EtqenNextEventWidgetProvider().onUpdate(context, manager, ids)
                }
            }
        }
    }
}

open class EtqenWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val date = EtCalendar.today()
        val prefs = context.getSharedPreferences("etqen", Context.MODE_PRIVATE)
        val amharic = prefs.getString("lang", "AM") != "EN"
        val etText = EtCalendar.format(date, if (amharic) Lang.AM else Lang.EN)
        val gregorian = SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault()).format(Date())
        ids.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.etqen_widget)
            views.setInt(R.id.etqen_widget_root, "setBackgroundColor", WidgetAppearance.backgroundColor(context))
            views.setTextViewTextSize(R.id.widget_ethiopian_date, android.util.TypedValue.COMPLEX_UNIT_SP, 28f)
            views.setTextViewTextSize(R.id.widget_gregorian_date, android.util.TypedValue.COMPLEX_UNIT_SP, 15f)
            views.setTextColor(R.id.widget_ethiopian_date, WidgetAppearance.primaryTextColor(context))
            views.setTextColor(R.id.widget_gregorian_date, WidgetAppearance.secondaryTextColor(context))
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