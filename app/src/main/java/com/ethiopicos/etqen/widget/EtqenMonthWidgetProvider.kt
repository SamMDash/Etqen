package com.ethiopicos.etqen.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.util.TypedValue
import android.widget.RemoteViews
import com.ethiopicos.etqen.*

class EtqenMonthWidgetProvider : EtqenWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val today = EtCalendar.today()
        val prefs = context.getSharedPreferences("etqen", Context.MODE_PRIVATE)
        val lang = if (prefs.getString("lang", "AM") == "EN") Lang.EN else Lang.AM
        val views = RemoteViews(context.packageName, R.layout.etqen_month_widget)
        views.setTextViewText(R.id.month_widget_title, EtCalendar.month(today, lang) + " " + today.year)

        val weekdayLabels = if (lang == Lang.AM)
            listOf("እ", "ሰ", "ማ", "ረ", "ሐ", "ዓ", "ቅ")
        else listOf("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa")

        fun addRow(labels: List<String>, header: Boolean = false) {
            val row = RemoteViews(context.packageName, R.layout.etqen_widget_week_row)
            labels.forEach { label ->
                val cell = RemoteViews(context.packageName, R.layout.etqen_widget_day_cell)
                cell.setTextViewText(R.id.widget_day_cell, label)
                if (header) {
                    cell.setTextColor(R.id.widget_day_cell, Color.rgb(187, 216, 200))
                    cell.setTextViewTextSize(R.id.widget_day_cell, TypedValue.COMPLEX_UNIT_SP, 10f)
                } else {
                    cell.setTextColor(R.id.widget_day_cell, Color.rgb(245, 240, 223))
                    cell.setTextViewTextSize(R.id.widget_day_cell, TypedValue.COMPLEX_UNIT_SP, 12f)
                }
                row.addView(R.id.widget_week_row, cell)
            }
            views.addView(R.id.month_widget_grid, row)
        }

        addRow(weekdayLabels, true)
        val firstDay = EtCalendar.firstDay(today.year, today.month)
        val totalCells = ((firstDay + EtDate.monthLength(today.year, today.month) + 6) / 7) * 7
        val dayCells = (0 until totalCells).map { index ->
            val day = index - firstDay + 1
            if (day in 1..EtDate.monthLength(today.year, today.month)) day.toString() else ""
        }
        dayCells.chunked(7).forEach { week ->
            val row = RemoteViews(context.packageName, R.layout.etqen_widget_week_row)
            week.forEach { label ->
                val cell = RemoteViews(context.packageName, R.layout.etqen_widget_day_cell)
                cell.setTextViewText(R.id.widget_day_cell, label)
                cell.setTextColor(R.id.widget_day_cell, Color.rgb(245, 240, 223))
                cell.setTextViewTextSize(R.id.widget_day_cell, TypedValue.COMPLEX_UNIT_SP, 12f)
                if (label.isNotEmpty() && label.toInt() == today.day) {
                    cell.setInt(R.id.widget_day_cell, "setBackgroundResource", R.drawable.etqen_widget_today_cell)
                    cell.setTextColor(R.id.widget_day_cell, Color.rgb(23, 75, 61))
                }
                row.addView(R.id.widget_week_row, cell)
            }
            views.addView(R.id.month_widget_grid, row)
        }

        val pending = PendingIntent.getActivity(context, 11, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        views.setOnClickPendingIntent(R.id.month_widget_root, pending)
        ids.forEach { manager.updateAppWidget(it, views) }
    }
}
