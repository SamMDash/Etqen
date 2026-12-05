package com.ethiopicos.etqen.widget

import com.ethiopicos.etqen.core.localization.Lang

import com.ethiopicos.etqen.core.calendar.EtDate

import com.ethiopicos.etqen.core.calendar.EtCalendar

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
        val today = EtCalendar.today()
        val prefs = context.getSharedPreferences("etqen", Context.MODE_PRIVATE)
        val dark = prefs.getBoolean("dark", false)
        val lang = if (prefs.getString("lang", "AM") == "EN") Lang.EN else Lang.AM
        val pending = PendingIntent.getActivity(
            context, 11, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        ids.forEach { id ->
            val options = manager.getAppWidgetOptions(id)
            val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
            val height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
            // A compact footprint becomes a date-first widget instead of crushing the month grid.
            val compact = width < 230 || height < 185
            val views = if (compact) {
                RemoteViews(context.packageName, R.layout.etqen_today_date_widget_compact).apply {
                    setTextViewText(R.id.today_widget_day, today.day.toString())
                    setTextViewText(R.id.today_widget_month, EtCalendar.month(today, lang))
                    setTextViewText(R.id.today_widget_year, today.year.toString() + " E.C.")
                    setInt(R.id.today_date_widget_root, "setBackgroundColor", WidgetAppearance.backgroundColor(context))
                    setTextColor(R.id.today_widget_day, WidgetAppearance.primaryTextColor(context))
                    setTextColor(R.id.today_widget_month, WidgetAppearance.secondaryTextColor(context))
                    setTextColor(R.id.today_widget_year, WidgetAppearance.accentTextColor(context))
                    val baseDaySize = (height * 0.95f).coerceIn(54f, 96f)
                    // Keep the date numeral proportionate in the smallest compact footprint.
                    val daySize = if (width <= 140 && height <= 85) baseDaySize * 0.55f else baseDaySize
                    setTextViewTextSize(R.id.today_widget_day, TypedValue.COMPLEX_UNIT_SP, daySize)
                    setTextViewTextSize(R.id.today_widget_month, TypedValue.COMPLEX_UNIT_SP, (width * 0.15f).coerceIn(15f, 24f))
                    setOnClickPendingIntent(R.id.today_date_widget_root, pending)
                }
            } else {
                RemoteViews(context.packageName, R.layout.etqen_month_widget).apply {
                    setTextViewText(R.id.month_widget_title, EtCalendar.month(today, lang) + " " + today.year)
                    setInt(R.id.month_widget_root, "setBackgroundColor", WidgetAppearance.backgroundColor(context))
                    setTextColor(R.id.month_widget_title, WidgetAppearance.primaryTextColor(context))
                    setTextViewTextSize(R.id.month_widget_title, TypedValue.COMPLEX_UNIT_SP, 22f)
                    val weekdayLabels = if (lang == Lang.AM)
                        listOf("እ", "ሰ", "ማ", "ረ", "ሐ", "ዓ", "ቅ")
                    else listOf("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa")
                    weekdayLabels.forEachIndexed { index, label ->
                        setTextViewText(dayViewId(index), label)
                        setTextColor(dayViewId(index), WidgetAppearance.accentTextColor(context))
                        setTextViewTextSize(dayViewId(index), TypedValue.COMPLEX_UNIT_SP, 13f)
                    }

                    val firstDay = EtCalendar.firstDay(today.year, today.month)
                    val monthLength = EtDate.monthLength(today.year, today.month)
                    val totalCells = 42
                    for (index in 0 until totalCells) {
                        val day = index - firstDay + 1
                        val viewId = dayViewId(index + 7)
                        val valid = day in 1..monthLength
                        setTextViewText(viewId, if (valid) day.toString() else "")
                        setTextColor(viewId, WidgetAppearance.primaryTextColor(context))
                        setTextViewTextSize(viewId, TypedValue.COMPLEX_UNIT_SP, 15f)
                        if (valid && day == today.day) {
                            setInt(
                                viewId,
                                "setBackgroundResource",
                                if (dark) R.drawable.etqen_widget_today_cell_dark else R.drawable.etqen_widget_today_cell
                            )
                            setTextColor(viewId, WidgetAppearance.primaryTextColor(context))
                        }
                    }
                    setOnClickPendingIntent(R.id.month_widget_root, pending)
                }
            }
            manager.updateAppWidget(id, views)
        }
    }

    private fun dayViewId(index: Int): Int = when (index) {
        0 -> R.id.widget_day_0
        1 -> R.id.widget_day_1
        2 -> R.id.widget_day_2
        3 -> R.id.widget_day_3
        4 -> R.id.widget_day_4
        5 -> R.id.widget_day_5
        6 -> R.id.widget_day_6
        7 -> R.id.widget_day_7
        8 -> R.id.widget_day_8
        9 -> R.id.widget_day_9
        10 -> R.id.widget_day_10
        11 -> R.id.widget_day_11
        12 -> R.id.widget_day_12
        13 -> R.id.widget_day_13
        14 -> R.id.widget_day_14
        15 -> R.id.widget_day_15
        16 -> R.id.widget_day_16
        17 -> R.id.widget_day_17
        18 -> R.id.widget_day_18
        19 -> R.id.widget_day_19
        20 -> R.id.widget_day_20
        21 -> R.id.widget_day_21
        22 -> R.id.widget_day_22
        23 -> R.id.widget_day_23
        24 -> R.id.widget_day_24
        25 -> R.id.widget_day_25
        26 -> R.id.widget_day_26
        27 -> R.id.widget_day_27
        28 -> R.id.widget_day_28
        29 -> R.id.widget_day_29
        30 -> R.id.widget_day_30
        31 -> R.id.widget_day_31
        32 -> R.id.widget_day_32
        33 -> R.id.widget_day_33
        34 -> R.id.widget_day_34
        35 -> R.id.widget_day_35
        36 -> R.id.widget_day_36
        37 -> R.id.widget_day_37
        38 -> R.id.widget_day_38
        39 -> R.id.widget_day_39
        40 -> R.id.widget_day_40
        41 -> R.id.widget_day_41
        42 -> R.id.widget_day_42
        43 -> R.id.widget_day_43
        44 -> R.id.widget_day_44
        45 -> R.id.widget_day_45
        46 -> R.id.widget_day_46
        47 -> R.id.widget_day_47
        48 -> R.id.widget_day_48
        else -> throw IndexOutOfBoundsException("Widget cell index: $index")
    }
}
