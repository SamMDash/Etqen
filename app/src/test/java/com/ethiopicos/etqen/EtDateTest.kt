package com.ethiopicos.etqen

import com.ethiopicos.etqen.core.calendar.EtDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EtDateTest {
    @Test
    fun regularMonthsHaveThirtyDaysAcrossLeapAndCommonYears() {
        for (year in 1..400) {
            for (month in 1..12) {
                assertEquals("Year $year, month $month", 30, EtDate.monthLength(year, month))
            }
        }
    }

    @Test
    fun leapCycleMatchesFourYearRuleAcrossOneHundredCycles() {
        for (year in 1..400) {
            assertEquals("Leap-year rule for $year", year % 4 == 3, EtDate.leap(year))
            assertEquals(if (year % 4 == 3) 366 else 365, EtDate.daysInYear(year))
        }
        assertTrue(EtDate.leap(2015))
        assertFalse(EtDate.leap(2016))
        assertTrue(EtDate.leap(2019))
        assertFalse(EtDate.leap(2020))
    }

    @Test
    fun pagumeHasFiveOrSixDays() {
        assertEquals(6, EtDate.monthLength(2015, 13))
        assertEquals(5, EtDate.monthLength(2016, 13))
        assertEquals(6, EtDate.monthLength(2019, 13))
        assertEquals(5, EtDate.monthLength(2020, 13))
    }

    @Test
    fun addingDaysCrossesOrdinaryMonthBoundaries() {
        assertEquals(EtDate(2015, 2, 1), EtDate(2015, 1, 30).plusDays(1))
        assertEquals(EtDate(2015, 1, 30), EtDate(2015, 2, 1).plusDays(-1))
    }

    @Test
    fun addingDaysCrossesPagumeAndNewYearBoundaries() {
        assertEquals(EtDate(2015, 13, 1), EtDate(2015, 12, 30).plusDays(1))
        assertEquals(EtDate(2016, 1, 1), EtDate(2015, 13, 6).plusDays(1))
        assertEquals(EtDate(2015, 13, 6), EtDate(2016, 1, 1).plusDays(-1))
        assertEquals(EtDate(2017, 1, 1), EtDate(2016, 13, 5).plusDays(1))
    }

    @Test
    fun addingDaysIsReversibleAcrossLeapAndCommonYears() {
        val dates = listOf(
            EtDate(2015, 13, 6),
            EtDate(2016, 1, 1),
            EtDate(2019, 13, 6),
            EtDate(2020, 1, 1),
            EtDate(2024, 6, 15)
        )
        for (date in dates) {
            for (offset in -400..400) {
                assertEquals(date, date.plusDays(offset).plusDays(-offset))
            }
        }
    }

    @Test
    fun largeDayOffsetsRemainConsistent() {
        val date = EtDate(2015, 1, 1)
        assertEquals(date, date.plusDays(1461).plusDays(-1461))
        assertEquals(date, date.plusDays(-1461).plusDays(1461))
    }

    @Test
    fun validPagumeBoundariesAreAccepted() {
        assertEquals(EtDate(2015, 13, 6), EtDate(2015, 13, 6))
        assertEquals(EtDate(2016, 13, 5), EtDate(2016, 13, 5))
    }

    @Test(expected = IllegalArgumentException::class)
    fun invalidPagumeDayIsRejected() { EtDate(2016, 13, 6) }

    @Test(expected = IllegalArgumentException::class)
    fun monthZeroIsRejected() { EtDate(2016, 0, 1) }

    @Test(expected = IllegalArgumentException::class)
    fun monthFourteenIsRejected() { EtDate(2016, 14, 1) }

    @Test(expected = IllegalArgumentException::class)
    fun dayThirtyOneIsRejected() { EtDate(2016, 1, 31) }

    @Test(expected = IllegalArgumentException::class)
    fun nonPositiveYearIsRejected() { EtDate(0, 1, 1) }
}
