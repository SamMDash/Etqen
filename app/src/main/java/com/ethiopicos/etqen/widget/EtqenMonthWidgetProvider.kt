package com.ethiopicos.etqen.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.ethiopicos.etqen.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EtqenMonthWidgetProvider : EtqenWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val date=EtCalendar.today()
        val prefs=context.getSharedPreferences("etqen",Context.MODE_PRIVATE)
        val lang=if(prefs.getString("lang","AM")=="EN") Lang.EN else Lang.AM
        val views=RemoteViews(context.packageName,R.layout.etqen_month_widget)
        views.setTextViewText(R.id.month_widget_title,"${EtCalendar.month(date,lang)} ${date.year}")
        val rows=(1..EtDate.monthLength(date.year,date.month)).chunked(7).joinToString("\n"){row->row.joinToString("   "){it.toString()}}
        views.setTextViewText(R.id.month_widget_grid,rows)
        val intent=PendingIntent.getActivity(context,11,Intent(context,MainActivity::class.java),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        views.setOnClickPendingIntent(R.id.month_widget_title,intent)
        ids.forEach{manager.updateAppWidget(it,views)}
    }
}