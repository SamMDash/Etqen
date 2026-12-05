package com.ethiopicos.etqen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import com.ethiopicos.etqen.core.calendar.EtCalendar
import com.ethiopicos.etqen.core.calendar.EtDate
import java.util.Date
import java.util.Calendar
import java.util.TimeZone

class AppointmentCalculatorTest {
    private fun ethiopiaTime(year: Int, month: Int, day: Int, hour: Int, minute: Int = 0): Long =
        Calendar.getInstance(TimeZone.getTimeZone("Africa/Addis_Ababa")).apply {
            set(year, month - 1, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    @Test
    fun weeklyAppointmentAdvancesFromItsScheduledTime() {
        val appointment = PlannedAppointment(
            id = "weekly",
            title = "Clinic",
            referenceMillis = ethiopiaTime(2026, 12, 1, 0),
            weeks = 0,
            weekday = null,
            targetMillis = ethiopiaTime(2026, 12, 1, 0),
            recurrenceIntervalWeeks = 1,
            timeMinutes = 9 * 60
        )
        assertEquals(
            ethiopiaTime(2026, 12, 1, 0),
            AppointmentCalculator.nextOccurrence(appointment, ethiopiaTime(2026, 12, 1, 8))
        )
        assertEquals(
            ethiopiaTime(2026, 12, 8, 0),
            AppointmentCalculator.nextOccurrence(appointment, ethiopiaTime(2026, 12, 1, 10))
        )
    }

    private fun occurrenceDate(millis: Long): EtDate = EtCalendar.from(Date(millis))

    @Test
    fun reminderWindowUsesActualAppointmentTimeInsteadOfSkippingCurrentOccurrence() {
        val appointment = PlannedAppointment(
            id = "timed",
            title = "Clinic",
            referenceMillis = ethiopiaTime(2026, 12, 1, 0),
            weeks = 0,
            weekday = null,
            targetMillis = ethiopiaTime(2026, 12, 1, 0),
            reminderMinutesBefore = 60,
            recurrenceIntervalWeeks = 1,
            timeMinutes = 9 * 60
        )
        val beforeReminder = AppointmentCalculator.nextReminderOccurrence(
            appointment, ethiopiaTime(2026, 12, 1, 7, 59), 60
        )!!
        val afterReminderWindow = AppointmentCalculator.nextReminderOccurrence(
            appointment, ethiopiaTime(2026, 12, 1, 8, 1), 60
        )!!
        assertEquals(EtDate(2026, 12, 1), occurrenceDate(beforeReminder))
        assertEquals(EtDate(2026, 12, 8), occurrenceDate(afterReminderWindow))
    }

    @Test
    fun shortReminderWindowKeepsTheUpcomingOccurrence() {
        val appointment = PlannedAppointment(
            id = "short",
            title = "Review",
            referenceMillis = ethiopiaTime(2026, 12, 1, 0),
            weeks = 0,
            weekday = null,
            targetMillis = ethiopiaTime(2026, 12, 1, 0),
            recurrenceIntervalWeeks = 1,
            timeMinutes = 9 * 60
        )
        assertEquals(
            EtDate(2026, 12, 1),
            occurrenceDate(AppointmentCalculator.nextReminderOccurrence(appointment, ethiopiaTime(2026, 12, 1, 8, 30), 15)!!)
        )
        assertEquals(
            EtDate(2026, 12, 8),
            occurrenceDate(AppointmentCalculator.nextReminderOccurrence(appointment, ethiopiaTime(2026, 12, 1, 8, 50), 15)!!)
        )
    }

    @Test
    fun oneTimeAppointmentReminderIsAvailableOnlyBeforeItsReminderTrigger() {
        val appointment = PlannedAppointment(
            id = "once",
            title = "One-time",
            referenceMillis = ethiopiaTime(2026, 12, 1, 0),
            weeks = 0,
            weekday = null,
            targetMillis = ethiopiaTime(2026, 12, 1, 0),
            timeMinutes = 9 * 60
        )
        assertEquals(
            EtDate(2026, 12, 1),
            occurrenceDate(AppointmentCalculator.nextReminderOccurrence(appointment, ethiopiaTime(2026, 12, 1, 7, 59), 60)!!)
        )
        assertNull(AppointmentCalculator.nextReminderOccurrence(appointment, ethiopiaTime(2026, 12, 1, 8, 1), 60))
    }

    @Test
    fun allDayReminderUsesEightAmAsItsTriggerAnchor() {
        val appointment = PlannedAppointment(
            id = "all-day",
            title = "All day",
            referenceMillis = ethiopiaTime(2026, 12, 1, 0),
            weeks = 0,
            weekday = null,
            targetMillis = ethiopiaTime(2026, 12, 1, 0)
        )
        assertEquals(
            EtDate(2026, 12, 1),
            occurrenceDate(AppointmentCalculator.nextReminderOccurrence(appointment, ethiopiaTime(2026, 12, 1, 6, 59), 60)!!)
        )
        assertNull(AppointmentCalculator.nextReminderOccurrence(appointment, ethiopiaTime(2026, 12, 1, 7, 1), 60))
    }

    @Test
    fun completedOrNonRecurringAppointmentHasNoNextOccurrence() {
        val base = ethiopiaTime(2026, 12, 1, 0)
        val completed = PlannedAppointment("done", "Done", base, 0, null, base, recurrenceIntervalWeeks = 1, completed = true)
        val oneOff = PlannedAppointment("once", "Once", base, 0, null, base)
        assertNull(AppointmentCalculator.nextOccurrence(completed, base))
        assertNull(AppointmentCalculator.nextOccurrence(oneOff, base))
    }
}
