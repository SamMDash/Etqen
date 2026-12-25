package com.ethiopicos.etqen.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.widget.RemoteViews
import com.ethiopicos.etqen.MainActivity
import com.ethiopicos.etqen.R
import com.ethiopicos.etqen.core.calendar.EtCalendar
import com.ethiopicos.etqen.core.localization.Lang
import com.ethiopicos.etqen.nextCalendarObservance

class EtqenNextEventWidgetProvider : EtqenWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val prefs = context.getSharedPreferences("etqen", Context.MODE_PRIVATE)
        val lang = if (prefs.getString("lang", "AM") == "EN") Lang.EN else Lang.AM
        val upcoming = nextCalendarObservance(EtCalendar.today())

        val views = RemoteViews(context.packageName, R.layout.etqen_next_event_widget)
        views.setInt(R.id.next_event_widget_root, "setBackgroundColor", WidgetAppearance.backgroundColor(context))
        views.setTextColor(R.id.next_event_title, WidgetAppearance.primaryTextColor(context))
        views.setTextColor(R.id.next_event_date, WidgetAppearance.secondaryTextColor(context))
        views.setTextColor(R.id.next_event_countdown, WidgetAppearance.accentTextColor(context))
        views.setTextViewTextSize(R.id.next_event_title, TypedValue.COMPLEX_UNIT_SP, 24f)
        views.setTextViewTextSize(R.id.next_event_date, TypedValue.COMPLEX_UNIT_SP, 16f)
        views.setTextViewTextSize(R.id.next_event_countdown, TypedValue.COMPLEX_UNIT_SP, 14f)

        val title = upcoming?.event?.title(lang)
            ?: lang.pick("የሚቀጥለው በዓል አልተገኘም", "No upcoming observance")
        val date = upcoming?.date?.let { EtCalendar.format(it, lang) }.orEmpty()
        val countdown = when (upcoming?.daysUntil) {
            null -> ""
            0 -> lang.pick("ዛሬ", "Today")
            1 -> lang.pick("ነገ", "Tomorrow")
            else -> lang.pick("ከ ${upcoming.daysUntil} ቀን በኋላ", "In ${upcoming.daysUntil} days")
        }

        views.setTextViewText(R.id.next_event_title, title)
        views.setTextViewText(R.id.next_event_date, date)
        views.setTextViewText(R.id.next_event_countdown, countdown)
        val pending = PendingIntent.getActivity(
            context, 13, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.next_event_widget_root, pending)
        ids.forEach { manager.updateAppWidget(it, views) }
    }
}