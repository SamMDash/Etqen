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
        val offset=EtCalendar.firstDay(date.year,date.month)
        val cells=List(offset){"  "}+(1..EtDate.monthLength(date.year,date.month)).map{it.toString().padStart(2, ' ')}
        val heading=if(lang==Lang.AM) "እ  ሰ  ማ  ረ  ሐ  ዓ  ቅ" else "Su Mo Tu We Th Fr Sa"
        val rows=cells.chunked(7).joinToString("\n"){row->row.joinToString(" ")}
        views.setTextViewText(R.id.month_widget_grid,heading+"\n"+rows)
        val intent=PendingIntent.getActivity(context,11,Intent(context,MainActivity::class.java),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        views.setOnClickPendingIntent(R.id.month_widget_title,intent)
        ids.forEach{manager.updateAppWidget(it,views)}
    }
}