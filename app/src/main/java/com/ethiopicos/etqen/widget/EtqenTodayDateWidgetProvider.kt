package com.ethiopicos.etqen.widget

import com.ethiopicos.etqen.core.localization.Lang

import com.ethiopicos.etqen.core.calendar.EtCalendar

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.widget.RemoteViews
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
        val pending = PendingIntent.getActivity(
            context, 14, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        ids.forEach { id ->
            val options = manager.getAppWidgetOptions(id)
            val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
            val minHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
            val compact = minWidth <= 140 || minHeight <= 85
            val views = if (compact) {
                RemoteViews(context.packageName, R.layout.etqen_today_date_widget_compact).apply {
                    setTextViewText(R.id.today_widget_day, date.day.toString())
                    setTextViewText(R.id.today_widget_month, EtCalendar.month(date, lang))
                    setTextViewText(R.id.today_widget_year, date.year.toString() + " E.C.")
                    setInt(R.id.today_date_widget_root, "setBackgroundColor", WidgetAppearance.backgroundColor(context))
                    setTextColor(R.id.today_widget_day, WidgetAppearance.primaryTextColor(context))
                    setTextColor(R.id.today_widget_month, WidgetAppearance.secondaryTextColor(context))
                    setTextColor(R.id.today_widget_year, WidgetAppearance.accentTextColor(context))
                    // Scale the date to the actual compact widget height instead of leaving
                    // a small fixed numeral surrounded by unused space.
                    val baseDaySize = (minHeight * 0.95f).coerceIn(54f, 96f)
                    // Reduce only the smallest footprint's numeral by about 45%.
                    val daySize = if (minWidth <= 140 && minHeight <= 85) baseDaySize * 0.55f else baseDaySize
                    val monthSize = (minWidth * 0.15f).coerceIn(15f, 24f)
                    setTextViewTextSize(R.id.today_widget_day, TypedValue.COMPLEX_UNIT_SP, daySize)
                    setTextViewTextSize(R.id.today_widget_month, TypedValue.COMPLEX_UNIT_SP, monthSize)
                    setTextViewTextSize(R.id.today_widget_year, TypedValue.COMPLEX_UNIT_SP, 11f)
                }
            } else {
                RemoteViews(context.packageName, R.layout.etqen_today_date_widget).apply {
                    setTextViewText(R.id.today_widget_day, date.day.toString())
                    setTextViewText(R.id.today_widget_month, EtCalendar.month(date, lang))
                    setTextViewText(R.id.today_widget_year, date.year.toString() + " E.C.")
                    setInt(R.id.today_date_widget_root, "setBackgroundColor", WidgetAppearance.backgroundColor(context))
                    setTextColor(R.id.today_widget_day, WidgetAppearance.primaryTextColor(context))
                    setTextColor(R.id.today_widget_month, WidgetAppearance.secondaryTextColor(context))
                    setTextColor(R.id.today_widget_year, WidgetAppearance.accentTextColor(context))
                    setTextViewTextSize(R.id.today_widget_day, TypedValue.COMPLEX_UNIT_SP, 88f)
                    setTextViewTextSize(R.id.today_widget_month, TypedValue.COMPLEX_UNIT_SP, 26f)
                    setTextViewTextSize(R.id.today_widget_year, TypedValue.COMPLEX_UNIT_SP, 12f)
                }
            }
            views.setOnClickPendingIntent(R.id.today_date_widget_root, pending)
            manager.updateAppWidget(id, views)
        }
    }
}
