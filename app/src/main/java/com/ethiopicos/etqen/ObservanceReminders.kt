package com.ethiopicos.etqen

import com.ethiopicos.etqen.core.localization.Lang

import com.ethiopicos.etqen.core.calendar.EtCalendar

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import java.util.Calendar
import java.util.Date
import java.util.TimeZone

/**
 * Schedules one local notification per listed observance. Alarms are inexact
 * (no SCHEDULE_EXACT_ALARM special access) and are rebuilt after boot/time changes.
 */
object ObservanceReminders {
    private const val PREF_ENABLED = "observance_reminders_enabled"
    private const val CHANNEL_ID = "etqen_observances"
    private const val ACTION_REMIND = "com.ethiopicos.etqen.ACTION_OBSERVANCE_REMINDER"
    private const val DAYS_TO_SCHEDULE = 370
    private const val HOUR = 8

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences("etqen", Context.MODE_PRIVATE)
            .edit().putBoolean(PREF_ENABLED, enabled).apply()
        if (enabled) {
            createChannel(context)
            schedule(context)
        } else {
            cancelAll(context)
        }
    }

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences("etqen", Context.MODE_PRIVATE)
            .getBoolean(PREF_ENABLED, false)

    fun schedule(context: Context) {
        if (!isEnabled(context)) return
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        createChannel(context)
        val prefs = context.getSharedPreferences("etqen", Context.MODE_PRIVATE)
        val lang = if (prefs.getString("lang", "AM") == "EN") Lang.EN else Lang.AM
        val zone = TimeZone.getTimeZone("Africa/Addis_Ababa")
        val now = Calendar.getInstance(zone)
        val day = Calendar.getInstance(zone).apply {
            timeInMillis = now.timeInMillis
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        repeat(DAYS_TO_SCHEDULE) {
            val date = EtCalendar.from(day.time)
            calendarEvents(date).forEach { event ->
                val trigger = (day.clone() as Calendar).apply {
                    set(Calendar.HOUR_OF_DAY, HOUR)
                    set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                }
                if (trigger.timeInMillis > now.timeInMillis) {
                    val key = "${date.year}-${date.month}-${date.day}-${event.titleEn}"
                    val requestCode = key.hashCode() and 0x7fffffff
                    val intent = Intent(context, ObservanceReminderReceiver::class.java)
                        .setAction(ACTION_REMIND)
                        .putExtra("request_code", requestCode)
                        .putExtra("title_en", event.titleEn)
                        .putExtra("title_am", event.titleAm)
                        .putExtra("detail_en", event.detailEn)
                        .putExtra("detail_am", event.detailAm)
                        .putExtra("date_en", EtCalendar.format(date, Lang.EN))
                        .putExtra("date_am", EtCalendar.format(date, Lang.AM))
                    val pending = PendingIntent.getBroadcast(
                        context, requestCode, intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger.timeInMillis, pending)
                }
            }
            day.add(Calendar.DAY_OF_YEAR, 1)
        }
    }

    private fun cancelAll(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val notifications = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val zone = TimeZone.getTimeZone("Africa/Addis_Ababa")
        val day = Calendar.getInstance(zone).apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        repeat(DAYS_TO_SCHEDULE) {
            val date = EtCalendar.from(day.time)
            calendarEvents(date).forEach { event ->
                val key = "${date.year}-${date.month}-${date.day}-${event.titleEn}"
                val requestCode = key.hashCode() and 0x7fffffff
                val intent = Intent(context, ObservanceReminderReceiver::class.java).setAction(ACTION_REMIND)
                PendingIntent.getBroadcast(
                    context, requestCode, intent,
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                )?.let { alarmManager.cancel(it); it.cancel() }
                // Cancel only this observance's notification; keep the persistent date notification.
                notifications.cancel(requestCode)
            }
            day.add(Calendar.DAY_OF_YEAR, 1)
        }
    }

    private fun createChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Ethiopian observance reminders", NotificationManager.IMPORTANCE_DEFAULT)
                    .apply { description = "Reminders for Ethiopian Orthodox observances and holidays" }
            )
        }
    }

    internal fun show(context: Context, intent: Intent) {
        if (!isEnabled(context)) return
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        createChannel(context)
        val prefs = context.getSharedPreferences("etqen", Context.MODE_PRIVATE)
        val english = prefs.getString("lang", "AM") == "EN"
        val title = intent.getStringExtra(if (english) "title_en" else "title_am") ?: "Etqen"
        val detail = intent.getStringExtra(if (english) "detail_en" else "detail_am") ?: ""
        val date = intent.getStringExtra(if (english) "date_en" else "date_am") ?: ""
        val open = PendingIntent.getActivity(
            context, 7105, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val id = intent.getIntExtra("request_code", 7106)
        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_my_calendar)
            .setContentTitle(title)
            .setContentText(if (english) "$date • $detail" else "$date • $detail")
            .setStyle(Notification.BigTextStyle().bigText("$date\n$detail"))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(id, notification)
    }
}

class ObservanceReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent != null) ObservanceReminders.show(context, intent)
    }
}
