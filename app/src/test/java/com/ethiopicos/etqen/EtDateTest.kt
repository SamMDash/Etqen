package com.ethiopicos.etqen

import com.ethiopicos.etqen.core.calendar.EtDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EtDateTest {
    @Test
    fun regularMonthsHaveThirtyDaysAcrossLeapAndCommonYears() {
        for (year in 2010..2030) {
            for (month in 1..12) {
                assertEquals("Year $year, month $month", 30, EtDate.monthLength(year, month))
            }
        }
    }

    @Test
    fun pagumeHasFiveOrSixDays() {
        assertEquals(6, EtDate.monthLength(2015, 13))
        assertEquals(5, EtDate.monthLength(2016, 13))
        assertEquals(6, EtDate.monthLength(2019, 13))
        assertEquals(5, EtDate.monthLength(2020, 13))
    }

    @Test
    fun leapCycleMatchesFourYearRule() {
        for (year in 2010..2030) {
            assertEquals(
                "Leap-year rule for $year",
                Math.floorMod(year + 1, 4) == 0,
                EtDate.leap(year)
            )
        }
        assertTrue(EtDate.leap(2015))
        assertFalse(EtDate.leap(2016))
    }

    @Test
    fun validPagumeBoundariesAreAccepted() {
        assertEquals(EtDate(2015, 13, 6), EtDate(2015, 13, 6))
        assertEquals(EtDate(2016, 13, 5), EtDate(2016, 13, 5))
    }

    @Test(expected = IllegalArgumentException::class)
    fun invalidPagumeDayIsRejected() {
        EtDate(2016, 13, 6)
    }

    @Test(expected = IllegalArgumentException::class)
    fun monthZeroIsRejected() {
        EtDate(2016, 0, 1)
    }

    @Test(expected = IllegalArgumentException::class)
    fun monthFourteenIsRejected() {
        EtDate(2016, 14, 1)
    }

    @Test(expected = IllegalArgumentException::class)
    fun dayThirtyOneIsRejected() {
        EtDate(2016, 1, 31)
    }

    @Test(expected = IllegalArgumentException::class)
    fun nonPositiveYearIsRejected() {
        EtDate(0, 1, 1)
    }
}
