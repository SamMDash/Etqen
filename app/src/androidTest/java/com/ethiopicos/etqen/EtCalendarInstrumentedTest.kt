package com.ethiopicos.etqen

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ethiopicos.etqen.core.calendar.EtCalendar
import com.ethiopicos.etqen.core.calendar.EtDate
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date

@RunWith(AndroidJUnit4::class)
class EtCalendarInstrumentedTest {
    private val addis = ZoneId.of("Africa/Addis_Ababa")

    private fun gregorian(date: EtDate): LocalDate =
        Instant.ofEpochMilli(EtCalendar.to(date).time).atZone(addis).toLocalDate()

    @Test
    fun knownEthiopianDatesMatchIndependentlyPublishedGregorianDates() {
        val fixtures = listOf(
            EtDate(2015, 1, 1) to LocalDate.of(2022, 9, 11),
            EtDate(2015, 4, 29) to LocalDate.of(2023, 1, 7),
            EtDate(2015, 13, 6) to LocalDate.of(2023, 9, 11),
            EtDate(2016, 1, 1) to LocalDate.of(2023, 9, 12),
            EtDate(2016, 13, 5) to LocalDate.of(2024, 9, 10),
            EtDate(2019, 1, 1) to LocalDate.of(2026, 9, 11),
            EtDate(2019, 13, 6) to LocalDate.of(2027, 9, 11),
            EtDate(2020, 1, 1) to LocalDate.of(2027, 9, 12)
        )

        fixtures.forEach { (ethiopian, expectedGregorian) ->
            assertEquals("$ethiopian", expectedGregorian, gregorian(ethiopian))
        }
    }

    @Test
    fun icuRoundTripsEveryDateAcrossSixConsecutiveEthiopianYears() {
        for (year in 2015..2020) {
            for (month in 1..13) {
                for (day in 1..EtDate.monthLength(year, month)) {
                    val original = EtDate(year, month, day)
                    assertEquals("Round-trip failed for $original", original, EtCalendar.from(EtCalendar.to(original)))
                }
            }
        }
    }

    @Test
    fun gregorianNewYearBoundaryUsesAddisAbabaCivilDate() {
        val beforeLocalMidnight = Date.from(Instant.parse("2023-09-10T20:59:59Z"))
        val atLocalMidnight = Date.from(Instant.parse("2023-09-10T21:00:00Z"))
        val nextLocalMidnight = Date.from(Instant.parse("2023-09-11T21:00:00Z"))

        assertEquals(EtDate(2015, 13, 5), EtCalendar.from(beforeLocalMidnight))
        assertEquals(EtDate(2015, 13, 6), EtCalendar.from(atLocalMidnight))
        assertEquals(EtDate(2016, 1, 1), EtCalendar.from(nextLocalMidnight))
    }

    @Test
    fun firstDayOfMonthMatchesKnownWeekdays() {
        assertEquals(0, EtCalendar.firstDay(2015, 1)) // Sunday
        assertEquals(2, EtCalendar.firstDay(2016, 1)) // Tuesday
        assertEquals(5, EtCalendar.firstDay(2019, 1)) // Friday
    }
}
