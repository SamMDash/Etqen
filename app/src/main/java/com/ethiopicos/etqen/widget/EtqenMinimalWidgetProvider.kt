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
import java.util.Date

class EtqenMinimalWidgetProvider : EtqenWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val date = EtCalendar.today()
        val prefs = context.getSharedPreferences("etqen", Context.MODE_PRIVATE)
        val lang = if (prefs.getString("lang", "AM") == "EN") Lang.EN else Lang.AM
        val views = RemoteViews(context.packageName, R.layout.etqen_minimal_widget)
        views.setInt(R.id.minimal_widget_root, "setBackgroundColor", WidgetAppearance.backgroundColor(context))
        views.setTextColor(R.id.minimal_ethiopian_date, WidgetAppearance.primaryTextColor(context))
        views.setTextColor(R.id.minimal_gregorian_date, WidgetAppearance.secondaryTextColor(context))
        views.setTextViewTextSize(R.id.minimal_ethiopian_date, TypedValue.COMPLEX_UNIT_SP, 26f)
        views.setTextViewTextSize(R.id.minimal_gregorian_date, TypedValue.COMPLEX_UNIT_SP, 13f)
        views.setTextViewText(R.id.minimal_ethiopian_date, EtCalendar.format(date, lang))
        views.setTextViewText(R.id.minimal_gregorian_date, EtCalendar.formatGregorianCompact(Date()))
        val intent = PendingIntent.getActivity(
            context, 12, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.minimal_ethiopian_date, intent)
        ids.forEach { manager.updateAppWidget(it, views) }
    }
}