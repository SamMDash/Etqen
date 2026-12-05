package com.ethiopicos.etqen

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.ethiopicos.etqen.data.appointment.AppointmentRepository
import com.ethiopicos.etqen.core.calendar.EtCalendar
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.TimeZone

/**
 * Appointment alarms are local, inexact and independent of the observance reminder setting.
 * All reminder times use the Ethiopia timezone and an 08:00 local appointment-day anchor.
 */
object AppointmentReminders {
    private const val CHANNEL_ID = "etqen_appointments"
    private const val ACTION_REMIND = "com.ethiopicos.etqen.ACTION_APPOINTMENT_REMINDER"
    private const val ACTION_SNOOZE = "com.ethiopicos.etqen.ACTION_APPOINTMENT_SNOOZE"
    private const val ACTION_COMPLETE = "com.ethiopicos.etqen.ACTION_APPOINTMENT_COMPLETE"

    suspend fun scheduleAll(context: Context) {
        val repository = AppointmentRepository(context)
        repository.importLegacyIfNeeded()
        repository.observeAll().first().forEach { schedule(context, it) }
    }

    fun schedule(context: Context, appointment: PlannedAppointment) {
        cancelAlarm(context, appointment.id)
        if (appointment.completed) return
        val leadMinutes = appointment.reminderMinutesBefore ?: return
        if (leadMinutes !in setOf(0, 15, 60, 1440)) return

        val zone = TimeZone.getTimeZone("Africa/Addis_Ababa")
        val occurrenceMillis = AppointmentCalculator.nextReminderOccurrence(
            appointment,
            System.currentTimeMillis(),
            leadMinutes
        ) ?: return
        val triggerAt = Calendar.getInstance(zone).apply {
            timeInMillis = occurrenceMillis
            val minutes = appointment.timeMinutes
            set(Calendar.HOUR_OF_DAY, if (minutes == null) 8 else minutes / 60)
            set(Calendar.MINUTE, if (minutes == null) 0 else minutes % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MINUTE, -leadMinutes)
        }.timeInMillis
        if (triggerAt <= System.currentTimeMillis()) return

        val intent = reminderIntent(context, appointment.id).apply {
            putExtra("appointment_id", appointment.id)
            putExtra("appointment_title", appointment.title)
            putExtra("appointment_target", occurrenceMillis)
            putExtra("appointment_time", appointment.timeMinutes ?: -1)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            appointment.id.hashCode() and 0x7fffffff,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarms = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
    }

    private fun cancelAlarm(context: Context, appointmentId: String) {
        val pending = PendingIntent.getBroadcast(
            context,
            appointmentId.hashCode() and 0x7fffffff,
            reminderIntent(context, appointmentId),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) {
            (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
            pending.cancel()
        }
    }

    fun cancel(context: Context, appointmentId: String) {
        val alarms = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        cancelAlarm(context, appointmentId)
        val snoozeIntent = Intent(context, AppointmentReminderReceiver::class.java)
            .setAction(ACTION_REMIND)
            .setData(Uri.parse("etqen://appointment/$appointmentId/snooze"))
        val snoozePending = PendingIntent.getBroadcast(
            context, (appointmentId.hashCode() xor 0x51A0).and(0x7fffffff), snoozeIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (snoozePending != null) {
            alarms.cancel(snoozePending)
            snoozePending.cancel()
        }
        (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
            .cancel(appointmentId.hashCode() and 0x7fffffff)
    }

    private fun reminderIntent(context: Context, appointmentId: String) =
        Intent(context, AppointmentReminderReceiver::class.java)
            .setAction(ACTION_REMIND)
            .setData(Uri.parse("etqen://appointment/$appointmentId"))

    private fun actionPendingIntent(context: Context, id: String, action: String, source: Intent): PendingIntent {
        val intent = reminderIntent(context, id).setAction(action).apply {
            putExtras(source)
        }
        return PendingIntent.getBroadcast(
            context, (id.hashCode() xor action.hashCode()) and 0x7fffffff, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    internal fun show(context: Context, intent: Intent) {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val id = intent.getStringExtra("appointment_id") ?: return
        val title = intent.getStringExtra("appointment_title") ?: "Appointment"
        val target = intent.getLongExtra("appointment_target", 0L)
        val date = Calendar.getInstance(TimeZone.getTimeZone("Africa/Addis_Ababa")).apply {
            timeInMillis = target
        }
        val lang = if (context.getSharedPreferences("etqen", Context.MODE_PRIVATE).getString("lang", "AM") == "EN") {
            com.ethiopicos.etqen.core.localization.Lang.EN
        } else {
            com.ethiopicos.etqen.core.localization.Lang.AM
        }
        val dayText = EtCalendar.format(EtCalendar.from(java.util.Date(target)), lang)
        val gregorian = "%04d-%02d-%02d".format(
            java.util.Locale.ROOT,
            date.get(Calendar.YEAR), date.get(Calendar.MONTH) + 1, date.get(Calendar.DAY_OF_MONTH)
        )
        val timeText = intent.getIntExtra("appointment_time", -1).takeIf { it >= 0 }
            ?.let { "%02d:%02d".format(it / 60, it % 60) }
        val contentText = if (lang == com.ethiopicos.etqen.core.localization.Lang.EN) {
            "Upcoming appointment • $dayText ($gregorian)" + (timeText?.let { " • $it" } ?: "")
        } else {
            "ቀጠሮ • $dayText ($gregorian)" + (timeText?.let { " • $it" } ?: "")
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Appointment reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Reminders for appointments saved in Etqen"
                }
            )
        }
        val openApp = PendingIntent.getActivity(
            context, 7107, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_etqen)
            .setContentTitle(title)
            .setContentText(contentText)
            .setStyle(Notification.BigTextStyle().bigText("$title\n$contentText"))
            .setContentIntent(openApp)
            .addAction(Notification.Action.Builder(0, if (lang == com.ethiopicos.etqen.core.localization.Lang.EN) "Snooze 10 min" else "10 ደቂቃ አሳርፍ", actionPendingIntent(context, id, ACTION_SNOOZE, intent)).build())
            .addAction(Notification.Action.Builder(0, if (lang == com.ethiopicos.etqen.core.localization.Lang.EN) "Mark done" else "ተጠናቋል", actionPendingIntent(context, id, ACTION_COMPLETE, intent)).build())
            .setAutoCancel(true)
            .build()
        manager.notify(id.hashCode() and 0x7fffffff, notification)
    }
}

class AppointmentReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        intent ?: return
        val id = intent.getStringExtra("appointment_id") ?: return
        when (intent.action) {
            "com.ethiopicos.etqen.ACTION_APPOINTMENT_COMPLETE" -> {
                val pending = goAsync()
                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                    try {
                        AppointmentRepository(context).setCompleted(id, true)
                        AppointmentReminders.cancel(context, id)
                    } finally {
                        pending.finish()
                    }
                }
            }
            "com.ethiopicos.etqen.ACTION_APPOINTMENT_SNOOZE" -> {
                val snoozed = Intent(context, AppointmentReminderReceiver::class.java).apply {
                    action = "com.ethiopicos.etqen.ACTION_APPOINTMENT_REMINDER"
                    data = Uri.parse("etqen://appointment/$id/snooze")
                    putExtras(intent)
                }
                val pendingIntent = PendingIntent.getBroadcast(
                    context, (id.hashCode() xor 0x51A0).and(0x7fffffff), snoozed,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val alarms = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + 10 * 60 * 1000L, pendingIntent)
                (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(id.hashCode() and 0x7fffffff)
            }
            else -> {
                AppointmentReminders.show(context, intent)
                val pending = goAsync()
                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                    try { AppointmentReminders.scheduleAll(context) } finally { pending.finish() }
                }
            }
        }
    }
}
