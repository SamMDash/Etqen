package com.ethiopicos.etqen.widget

import com.ethiopicos.etqen.core.localization.Lang

import com.ethiopicos.etqen.core.calendar.CalendarEvent

import com.ethiopicos.etqen.core.calendar.EtDate

import com.ethiopicos.etqen.core.calendar.EtCalendar

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.ethiopicos.etqen.*
import java.util.Calendar
import java.util.TimeZone

class EtqenNextEventWidgetProvider : EtqenWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val prefs=context.getSharedPreferences("etqen",Context.MODE_PRIVATE)
        val lang=if(prefs.getString("lang","AM")=="EN") Lang.EN else Lang.AM
        val cursor=Calendar.getInstance(TimeZone.getTimeZone("Africa/Addis_Ababa"))
        cursor.time=EtCalendar.to(EtCalendar.today())
        var found: Pair<EtDate,CalendarEvent>? = null
        var daysUntil=0
        for(offset in 0..370) {
            val candidate=EtCalendar.from(cursor.time)
            val event=calendarEvents(candidate).firstOrNull()
            if(event!=null) {
                found=candidate to event
                daysUntil=offset
                break
            }
            cursor.add(Calendar.DAY_OF_YEAR,1)
        }
        val views=RemoteViews(context.packageName,R.layout.etqen_next_event_widget)
        views.setInt(R.id.next_event_widget_root, "setBackgroundColor", WidgetAppearance.backgroundColor(context))
        views.setTextColor(R.id.next_event_title, WidgetAppearance.primaryTextColor(context))
        views.setTextColor(R.id.next_event_date, WidgetAppearance.secondaryTextColor(context))
        views.setTextColor(R.id.next_event_countdown, WidgetAppearance.accentTextColor(context))
        views.setTextViewTextSize(R.id.next_event_title, android.util.TypedValue.COMPLEX_UNIT_SP, 24f)
        views.setTextViewTextSize(R.id.next_event_date, android.util.TypedValue.COMPLEX_UNIT_SP, 16f)
        views.setTextViewTextSize(R.id.next_event_countdown, android.util.TypedValue.COMPLEX_UNIT_SP, 14f)
        val title=found?.second?.let{if(lang==Lang.AM)it.titleAm else it.titleEn}
            ?: if(lang==Lang.AM) "የሚቀጥለው በዓል አልተገኘም" else "No upcoming observance"
        val date=found?.first?.let{EtCalendar.format(it,lang)} ?: ""
        val countdown=if(daysUntil==0) {
            if(lang==Lang.AM) "ዛሬ" else "Today"
        } else if(lang==Lang.AM) "ከ $daysUntil ቀን በኋላ" else "In $daysUntil days"
        views.setTextViewText(R.id.next_event_title,title)
        views.setTextViewText(R.id.next_event_date,date)
        views.setTextViewText(R.id.next_event_countdown,countdown)
        val pending=PendingIntent.getActivity(context,13,Intent(context,MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        views.setOnClickPendingIntent(R.id.next_event_widget_root,pending)
        ids.forEach{manager.updateAppWidget(it,views)}
    }
}