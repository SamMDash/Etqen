package com.ethiopicos.etqen.widget

import com.ethiopicos.etqen.core.localization.Lang

import com.ethiopicos.etqen.core.calendar.EtCalendar

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.ethiopicos.etqen.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EtqenMinimalWidgetProvider : EtqenWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val date=EtCalendar.today()
        val prefs=context.getSharedPreferences("etqen",Context.MODE_PRIVATE)
        val lang=if(prefs.getString("lang","AM")=="EN") Lang.EN else Lang.AM
        val views=RemoteViews(context.packageName,R.layout.etqen_minimal_widget)
        views.setInt(R.id.minimal_widget_root, "setBackgroundColor", WidgetAppearance.backgroundColor(context))
        views.setTextColor(R.id.minimal_ethiopian_date, WidgetAppearance.primaryTextColor(context))
        views.setTextColor(R.id.minimal_gregorian_date, WidgetAppearance.secondaryTextColor(context))
        views.setTextViewTextSize(R.id.minimal_ethiopian_date, android.util.TypedValue.COMPLEX_UNIT_SP, 26f)
        views.setTextViewTextSize(R.id.minimal_gregorian_date, android.util.TypedValue.COMPLEX_UNIT_SP, 13f)
        views.setTextViewText(R.id.minimal_ethiopian_date,EtCalendar.format(date,lang))
        views.setTextViewText(R.id.minimal_gregorian_date,SimpleDateFormat("EEE, d MMM",Locale.getDefault()).format(Date()))
        val intent=PendingIntent.getActivity(context,12,Intent(context,MainActivity::class.java),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        views.setOnClickPendingIntent(R.id.minimal_ethiopian_date,intent)
        ids.forEach{manager.updateAppWidget(it,views)}
    }
}