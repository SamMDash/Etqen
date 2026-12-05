package com.ethiopicos.etqen

import com.ethiopicos.etqen.core.localization.Lang

import com.ethiopicos.etqen.core.calendar.EtCalendar

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import com.ethiopicos.etqen.widget.EtqenMonthWidgetProvider
import com.ethiopicos.etqen.widget.EtqenNextEventWidgetProvider
import com.ethiopicos.etqen.widget.EtqenTodayDateWidgetProvider
import com.ethiopicos.etqen.widget.EtqenWidgetProvider
import android.appwidget.AppWidgetManager
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object CalendarNotification {
    private const val CHANNEL_ID = "etqen_daily_calendar"
    private const val NOTIFICATION_ID = 7101
    private const val ALARM_REQUEST = 7102
    const val ACTION_DAILY_REFRESH = "com.ethiopicos.etqen.ACTION_DAILY_REFRESH"
    private const val PREF_ENABLED = "calendar_notification_enabled"

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences("etqen", Context.MODE_PRIVATE)
            .edit().putBoolean(PREF_ENABLED, enabled).apply()
        if (enabled) {
            createChannel(context)
            refresh(context)
        } else {
            (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .cancel(NOTIFICATION_ID)
            alarmIntent(context)?.let {
                (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(it)
            }
        }
    }

    fun refresh(context: Context) {
        val prefs = context.getSharedPreferences("etqen", Context.MODE_PRIVATE)
        if (!prefs.getBoolean(PREF_ENABLED, false)) return
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) return

        createChannel(context)
        val lang = if (prefs.getString("lang", "AM") == "EN") Lang.EN else Lang.AM
        val etDate = EtCalendar.today()
        val gregorian = SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault()).format(Date())
        val etText = EtCalendar.format(etDate, lang)
        val title = if (lang == Lang.AM) "ዛሬ • $etText" else "Today • $etText"
        val content = if (lang == Lang.AM) "$gregorian • የኢትዮጵያ ዓ.ም." else "$gregorian • Ethiopian calendar"

        val openApp = PendingIntent.getActivity(
            context, 7103, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_etqen)
            .setContentTitle(title)
            .setContentText(content)
            .setSubText("Etqen")
            .setContentIntent(openApp)
            .setCategory(Notification.CATEGORY_STATUS)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .build()

        (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
            .notify(NOTIFICATION_ID, notification)
        scheduleNextRefresh(context)
    }

    private fun createChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID, "Daily Ethiopian date", NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "A quiet, persistent Ethiopian and Gregorian date display"
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun alarmIntent(context: Context): PendingIntent? =
        PendingIntent.getBroadcast(
            context, ALARM_REQUEST,
            Intent(context, CalendarRefreshReceiver::class.java).setAction(ACTION_DAILY_REFRESH),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun scheduleNextRefresh(context: Context) {
        val next = Calendar.getInstance(TimeZone.getTimeZone("Africa/Addis_Ababa")).apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 2)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmIntent(context)?.let {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.timeInMillis, it)
        }
    }
}

class CalendarRefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        CalendarNotification.refresh(context)
        // Rebuild upcoming observance alarms after reboot, date/time, or timezone changes.
        ObservanceReminders.schedule(context)
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                AppointmentReminders.scheduleAll(context)
            } finally {
                pendingResult.finish()
            }
        }
        val manager = AppWidgetManager.getInstance(context)
        refresh(context, manager, EtqenWidgetProvider::class.java)
        refresh(context, manager, com.ethiopicos.etqen.widget.EtqenMinimalWidgetProvider::class.java)
        refresh(context, manager, EtqenMonthWidgetProvider::class.java)
        refresh(context, manager, EtqenTodayDateWidgetProvider::class.java)
        refresh(context, manager, EtqenNextEventWidgetProvider::class.java)
    }

    private fun refresh(context: Context, manager: AppWidgetManager, provider: Class<*>) {
        val ids = manager.getAppWidgetIds(ComponentName(context, provider))
        if (ids.isEmpty()) return
        when (provider) {
            EtqenWidgetProvider::class.java -> EtqenWidgetProvider().onUpdate(context, manager, ids)
            com.ethiopicos.etqen.widget.EtqenMinimalWidgetProvider::class.java -> com.ethiopicos.etqen.widget.EtqenMinimalWidgetProvider().onUpdate(context, manager, ids)
            EtqenMonthWidgetProvider::class.java -> EtqenMonthWidgetProvider().onUpdate(context, manager, ids)
            EtqenTodayDateWidgetProvider::class.java -> EtqenTodayDateWidgetProvider().onUpdate(context, manager, ids)
            EtqenNextEventWidgetProvider::class.java -> EtqenNextEventWidgetProvider().onUpdate(context, manager, ids)
        }
    }
}
