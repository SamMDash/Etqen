package com.ethiopicos.etqen

import org.junit.Assert.*
import org.junit.Test

class EtDateTest {
    @Test fun regularMonthsHaveThirtyDays() {
        for (month in 1..12) assertEquals(30, EtDate.monthLength(2019, month))
    }

    @Test fun pagumeHasFiveOrSixDays() {
        assertEquals(6, EtDate.monthLength(2019, 13))
        assertEquals(6, EtDate.monthLength(2015, 13))
        assertEquals(5, EtDate.monthLength(2016, 13))
    }

    @Test fun leapCycleIsCorrect() {
        assertTrue(EtDate.leap(2015))
        assertFalse(EtDate.leap(2016))
        assertTrue(EtDate.leap(2019))
    }

    @Test(expected = IllegalArgumentException::class)
    fun invalidPagumeDayIsRejected() {
        EtDate(2016, 13, 6)
    }
}
