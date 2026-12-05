package com.ethiopicos.etqen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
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
            ethiopiaTime(2026, 12, 8, 0),
            AppointmentCalculator.nextOccurrence(appointment, ethiopiaTime(2026, 12, 1, 8))
        )
        assertEquals(
            ethiopiaTime(2026, 12, 15, 0),
            AppointmentCalculator.nextOccurrence(appointment, ethiopiaTime(2026, 12, 1, 10))
        )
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
