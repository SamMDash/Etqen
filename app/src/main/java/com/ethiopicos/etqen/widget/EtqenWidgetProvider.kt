package com.ethiopicos.etqen.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.util.TypedValue
import android.widget.RemoteViews
import com.ethiopicos.etqen.MainActivity
import com.ethiopicos.etqen.R
import com.ethiopicos.etqen.core.calendar.EtCalendar
import com.ethiopicos.etqen.core.calendar.EtDate
import com.ethiopicos.etqen.core.localization.Lang
import java.util.Date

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

    /** Shared compact today-date widget builder reused by Month and TodayDate providers. */
    fun renderCompactTodayWidget(
        context: Context,
        date: EtDate,
        lang: Lang,
        minWidth: Int,
        minHeight: Int,
        pending: PendingIntent
    ): RemoteViews = RemoteViews(context.packageName, R.layout.etqen_today_date_widget_compact).apply {
        setTextViewText(R.id.today_widget_day, date.day.toString())
        setTextViewText(R.id.today_widget_month, EtCalendar.month(date, lang))
        setTextViewText(R.id.today_widget_year, "${date.year} E.C.")
        setInt(R.id.today_date_widget_root, "setBackgroundColor", backgroundColor(context))
        setTextColor(R.id.today_widget_day, primaryTextColor(context))
        setTextColor(R.id.today_widget_month, secondaryTextColor(context))
        setTextColor(R.id.today_widget_year, accentTextColor(context))
        val baseDaySize = (minHeight * 0.95f).coerceIn(54f, 96f)
        val daySize = if (minWidth <= 140 && minHeight <= 85) baseDaySize * 0.55f else baseDaySize
        val monthSize = (minWidth * 0.15f).coerceIn(15f, 24f)
        setTextViewTextSize(R.id.today_widget_day, TypedValue.COMPLEX_UNIT_SP, daySize)
        setTextViewTextSize(R.id.today_widget_month, TypedValue.COMPLEX_UNIT_SP, monthSize)
        setTextViewTextSize(R.id.today_widget_year, TypedValue.COMPLEX_UNIT_SP, 11f)
        setOnClickPendingIntent(R.id.today_date_widget_root, pending)
    }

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
        val lang = if (prefs.getString("lang", "AM") == "EN") Lang.EN else Lang.AM
        val etText = EtCalendar.format(date, lang)
        val gregorian = EtCalendar.formatGregorianShort(Date())
        ids.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.etqen_widget)
            views.setInt(R.id.etqen_widget_root, "setBackgroundColor", WidgetAppearance.backgroundColor(context))
            views.setTextViewTextSize(R.id.widget_ethiopian_date, TypedValue.COMPLEX_UNIT_SP, 28f)
            views.setTextViewTextSize(R.id.widget_gregorian_date, TypedValue.COMPLEX_UNIT_SP, 15f)
            views.setTextColor(R.id.widget_ethiopian_date, WidgetAppearance.primaryTextColor(context))
            views.setTextColor(R.id.widget_gregorian_date, WidgetAppearance.secondaryTextColor(context))
            views.setTextViewText(R.id.widget_ethiopian_date, etText)
            views.setTextViewText(R.id.widget_gregorian_date, gregorian)
            val intent = Intent(context, MainActivity::class.java)
            val pending = PendingIntent.getActivity(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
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