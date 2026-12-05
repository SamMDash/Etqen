package com.ethiopicos.etqen

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ethiopicos.etqen.data.backup.EtqenBackupManager
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EtqenBackupManagerTest {
    private fun backup(appointments: JSONArray = JSONArray(), version: Int = 1): String =
        JSONObject()
            .put("format", "etqen-backup")
            .put("version", version)
            .put("createdAtEpochMillis", 1_796_500_000_000L)
            .put("settings", JSONObject()
                .put("language", "EN")
                .put("dark", true)
                .put("widgetOpacity", 72)
                .put("calendarNotificationEnabled", true)
                .put("observanceRemindersEnabled", false))
            .put("appointments", appointments)
            .toString()

    private fun appointment(id: String = "clinic"): JSONObject =
        JSONObject()
            .put("id", id)
            .put("title", "Clinic review")
            .put("referenceMillis", 1_796_500_000_000L)
            .put("weeks", 2)
            .put("weekday", JSONObject.NULL)
            .put("targetMillis", 1_796_500_000_000L)
            .put("reminderMinutesBefore", 60)
            .put("recurrenceIntervalWeeks", 2)
            .put("completed", false)
            .put("timeMinutes", 540)
            .put("durationMinutes", 45)

    @Test
    fun parsesVersionedBackupAndPreservesAppointmentFields() {
        val parsed = EtqenBackupManager.parseBackup(backup(JSONArray().put(appointment())))
        assertEquals("EN", parsed.preferences.language)
        assertEquals(72, parsed.preferences.widgetOpacity)
        assertEquals(1, parsed.appointments.size)
        assertEquals("Clinic review", parsed.appointments.single().title)
        assertEquals(2, parsed.appointments.single().recurrenceIntervalWeeks)
        assertEquals(60, parsed.appointments.single().reminderMinutesBefore ?: -1)
        assertEquals(540, parsed.appointments.single().timeMinutes ?: -1)
        assertEquals(45, parsed.appointments.single().durationMinutes)
        assertNull(parsed.appointments.single().weekday)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnsupportedBackupVersion() {
        EtqenBackupManager.parseBackup(backup(version = 99))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsDuplicateAppointmentIds() {
        EtqenBackupManager.parseBackup(backup(JSONArray().put(appointment()).put(appointment())))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidReminderIntervals() {
        val invalid = appointment().put("reminderMinutesBefore", 30)
        EtqenBackupManager.parseBackup(backup(JSONArray().put(invalid)))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsFilesFromAnotherApplication() {
        EtqenBackupManager.parseBackup("""{"format":"other-app","version":1}""")
    }
}
