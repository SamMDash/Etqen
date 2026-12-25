package com.ethiopicos.etqen

import com.ethiopicos.etqen.core.calendar.CalendarObservances
import com.ethiopicos.etqen.core.calendar.EtDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarObservancesTest {
    @Test
    fun gennaAndEveFastNeverCollideAcrossLeapAndCommonYears() {
        for (year in 2010..2025) {
            val expectedGennaDay = if (EtDate.leap(year - 1)) 28 else 29
            val expectedEveDay = expectedGennaDay - 1

            val gennaTitles = CalendarObservances.fixedEvents(EtDate(year, 4, expectedGennaDay)).map { it.titleEn }
            val eveTitles = CalendarObservances.fixedEvents(EtDate(year, 4, expectedEveDay)).map { it.titleEn }

            assertTrue("Expected Genna on Tahsas $expectedGennaDay in $year", gennaTitles.contains("Genna (Christmas)"))
            assertFalse("Genna Eve Fast collided with Genna in $year", gennaTitles.contains("Genna Eve Fast"))
            assertTrue("Expected Genna Eve Fast on Tahsas $expectedEveDay in $year", eveTitles.contains("Genna Eve Fast"))
        }
    }

    @Test
    fun fixedHolidaysResolveOnExpectedDates() {
        assertEquals(
            listOf("Ethiopian New Year"),
            CalendarObservances.fixedEvents(EtDate(2019, 1, 1)).map { it.titleEn }
        )
        assertEquals(
            listOf("Meskel"),
            CalendarObservances.fixedEvents(EtDate(2019, 1, 17)).map { it.titleEn }
        )
        assertEquals(
            listOf("Timket (Epiphany)"),
            CalendarObservances.fixedEvents(EtDate(2019, 5, 11)).map { it.titleEn }
        )
        assertEquals(
            listOf("Timket Eve Fast"),
            CalendarObservances.fixedEvents(EtDate(2019, 5, 10)).map { it.titleEn }
        )
        assertEquals(
            listOf("Adwa Victory Day"),
            CalendarObservances.fixedEvents(EtDate(2019, 6, 23)).map { it.titleEn }
        )
    }

    @Test
    fun dayOfYearAndDaysUntilRemainExactAcrossYearBoundaries() {
        assertEquals(1, EtDate(2019, 1, 1).dayOfYear())
        assertEquals(366, EtDate(2019, 13, 6).dayOfYear())
        assertEquals(365, EtDate(2018, 13, 5).dayOfYear())

        assertEquals(1L, EtDate(2019, 13, 6).daysUntil(EtDate(2020, 1, 1)))
        assertEquals(-1L, EtDate(2020, 1, 1).daysUntil(EtDate(2019, 13, 6)))
        assertEquals(366L, EtDate(2019, 1, 1).daysUntil(EtDate(2020, 1, 1)))
        assertEquals(365L, EtDate(2018, 1, 1).daysUntil(EtDate(2019, 1, 1)))
    }
}
