package com.ethiopicos.etqen.data.backup

import android.content.Context
import androidx.room.withTransaction
import com.ethiopicos.etqen.core.preferences.AppPreferences
import com.ethiopicos.etqen.core.preferences.BackupPreferences
import com.ethiopicos.etqen.data.appointment.AppointmentEntity
import com.ethiopicos.etqen.data.appointment.AppointmentRepository
import com.ethiopicos.etqen.data.appointment.EtqenDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

data class ParsedEtqenBackup(
    val createdAtMillis: Long,
    val preferences: BackupPreferences,
    val appointments: List<AppointmentEntity>
)

object EtqenBackupManager {
    private const val FORMAT = "etqen-backup"
    private const val VERSION = 1
    private const val MAX_BACKUP_CHARS = 5 * 1024 * 1024
    private const val MAX_APPOINTMENTS = 5_000

    suspend fun createBackup(context: Context): String = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        AppointmentRepository(app).importLegacyIfNeeded()
        val appointments = EtqenDatabase.get(app).appointmentDao().getAllForBackup()
        val preferences = AppPreferences.backupSnapshot(app)
        val settingsJson = JSONObject()
            .put("language", preferences.language)
            .put("dark", preferences.dark)
            .put("widgetOpacity", preferences.widgetOpacity)
            .put("calendarNotificationEnabled", preferences.calendarNotificationEnabled)
            .put("observanceRemindersEnabled", preferences.observanceRemindersEnabled)
        val rows = JSONArray()
        appointments.forEach { item ->
            rows.put(JSONObject()
                .put("id", item.id)
                .put("title", item.title)
                .put("referenceMillis", item.referenceMillis)
                .put("weeks", item.weeks)
                .put("weekday", item.weekday ?: JSONObject.NULL)
                .put("targetMillis", item.targetMillis)
                .put("reminderMinutesBefore", item.reminderMinutesBefore ?: JSONObject.NULL)
                .put("recurrenceIntervalWeeks", item.recurrenceIntervalWeeks)
                .put("completed", item.completed)
                .put("timeMinutes", item.timeMinutes ?: JSONObject.NULL)
                .put("durationMinutes", item.durationMinutes)
            )
        }
        JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("createdAtEpochMillis", System.currentTimeMillis())
            .put("settings", settingsJson)
            .put("appointments", rows)
            .toString(2)
    }

    fun parseBackup(raw: String): ParsedEtqenBackup {
        require(raw.isNotBlank()) { "The selected backup file is empty." }
        require(raw.length <= MAX_BACKUP_CHARS) { "The backup file is too large to import safely." }
        try {
            val root = JSONObject(raw)
            require(root.optString("format") == FORMAT) { "This is not an Etqen backup file." }
            require(root.optInt("version", -1) == VERSION) { "This backup version is not supported by this app." }
            val createdAt = root.requiredLong("createdAtEpochMillis")
            require(createdAt > 0L) { "The backup creation date is invalid." }

            val settings = root.getJSONObject("settings")
            val language = settings.optString("language", "")
            require(language == "AM" || language == "EN") { "The backup language setting is invalid." }
            val dark = settings.requiredBoolean("dark")
            val opacity = settings.requiredInt("widgetOpacity")
            require(opacity in 0..100) { "The widget opacity setting is outside its valid range." }
            val calendarNotifications = settings.requiredBoolean("calendarNotificationEnabled")
            val observanceReminders = settings.requiredBoolean("observanceRemindersEnabled")

            val array = root.getJSONArray("appointments")
            require(array.length() <= MAX_APPOINTMENTS) { "The backup contains too many appointments." }
            val ids = HashSet<String>(array.length())
            val appointments = (0 until array.length()).map { index ->
                val item = array.optJSONObject(index)
                    ?: throw IllegalArgumentException("Appointment record $index is invalid.")
                val id = item.optString("id", "")
                val title = item.optString("title", "")
                require(id.isNotBlank() && id.length <= 128) { "Appointment record $index has an invalid ID." }
                require(ids.add(id)) { "The backup contains duplicate appointment IDs." }
                require(title.isNotBlank() && title.length <= 120) { "Appointment $id has an invalid title." }

                val referenceMillis = item.requiredLong("referenceMillis")
                val weeks = item.requiredInt("weeks")
                val targetMillis = item.requiredLong("targetMillis")
                val weekday = item.optionalInt("weekday")
                val reminder = item.optionalInt("reminderMinutesBefore")
                val recurrence = item.requiredInt("recurrenceIntervalWeeks")
                val completed = item.requiredBoolean("completed")
                val time = item.optionalInt("timeMinutes")
                val duration = item.requiredInt("durationMinutes")
                require(weeks in 0..104) { "Appointment $id has an invalid week offset." }
                require(weekday == null || weekday in 1..7) { "Appointment $id has an invalid weekday." }
                require(reminder == null || reminder in setOf(0, 15, 60, 1440)) { "Appointment $id has an invalid reminder interval." }
                require(recurrence in 0..52) { "Appointment $id has an invalid recurrence interval." }
                require(time == null || time in 0..1439) { "Appointment $id has an invalid time." }
                require(duration in 5..720) { "Appointment $id has an invalid duration." }
                require(referenceMillis > 0L && targetMillis > 0L) { "Appointment $id has an invalid date." }

                AppointmentEntity(
                    id = id,
                    title = title,
                    referenceMillis = referenceMillis,
                    weeks = weeks,
                    weekday = weekday,
                    targetMillis = targetMillis,
                    reminderMinutesBefore = reminder,
                    recurrenceIntervalWeeks = recurrence,
                    completed = completed,
                    timeMinutes = time,
                    durationMinutes = duration
                )
            }
            return ParsedEtqenBackup(
                createdAtMillis = createdAt,
                preferences = BackupPreferences(language, dark, opacity, calendarNotifications, observanceReminders),
                appointments = appointments
            )
        } catch (error: JSONException) {
            throw IllegalArgumentException("The backup file is malformed or incomplete.", error)
        }
    }

    suspend fun restoreBackup(
        context: Context,
        backup: ParsedEtqenBackup,
        replaceExisting: Boolean
    ) = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        val repository = AppointmentRepository(app)
        repository.importLegacyIfNeeded()
        val database = EtqenDatabase.get(app)
        database.withTransaction {
            if (replaceExisting) database.appointmentDao().deleteAll()
            database.appointmentDao().insertAll(backup.appointments)
        }
        AppPreferences.restoreBackup(app, backup.preferences)
    }

    private fun JSONObject.requiredLong(key: String): Long {
        val value = opt(key)
        require(value is Number) { "Backup field '$key' must be a number." }
        return value.toLong().also { require(value.toDouble() == it.toDouble()) { "Backup field '$key' must be an integer." } }
    }

    private fun JSONObject.requiredInt(key: String): Int {
        val value = requiredLong(key)
        require(value in Int.MIN_VALUE..Int.MAX_VALUE) { "Backup field '$key' is outside its valid range." }
        return value.toInt()
    }

    private fun JSONObject.requiredBoolean(key: String): Boolean {
        val value = opt(key)
        require(value is Boolean) { "Backup field '$key' must be true or false." }
        return value
    }

    private fun JSONObject.optionalInt(key: String): Int? {
        if (!has(key) || isNull(key)) return null
        return requiredInt(key)
    }
}
