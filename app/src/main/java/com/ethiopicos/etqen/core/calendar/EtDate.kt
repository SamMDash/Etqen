package com.ethiopicos.etqen.core.calendar

import android.icu.util.EthiopicCalendar
import android.icu.util.TimeZone
import android.icu.util.ULocale
import com.ethiopicos.etqen.core.localization.Lang
import java.util.Calendar
import java.util.Date

/** A validated, one-based Ethiopian calendar date. */
data class EtDate(val year: Int, val month: Int, val day: Int) {
    init {
        require(year > 0) { "Ethiopian year must be positive" }
        require(month in 1..13) { "Ethiopian month must be between 1 and 13" }
        require(day in 1..monthLength(year, month)) { "Invalid day for Ethiopian month" }
    }

    /** Adds or subtracts civil days without relying on device time-zone state. */
    fun plusDays(days: Int): EtDate {
        if (days == 0) return this
        var y = year
        var m = month
        var d = day
        var remaining = kotlin.math.abs(days.toLong())

        if (days > 0) {
            while (remaining > 0) {
                val available = (monthLength(y, m) - d).toLong()
                if (remaining <= available) return EtDate(y, m, d + remaining.toInt())
                remaining -= available + 1
                if (m == 13) {
                    check(y < Int.MAX_VALUE) { "Ethiopian year overflow" }
                    y++
                    m = 1
                } else {
                    m++
                }
                d = 1
            }
        } else {
            while (remaining > 0) {
                val available = (d - 1).toLong()
                if (remaining <= available) return EtDate(y, m, d - remaining.toInt())
                remaining -= available + 1
                if (m == 1) {
                    check(y > 1) { "Ethiopian year must remain positive" }
                    y--
                    m = 13
                } else {
                    m--
                }
                d = monthLength(y, m)
            }
        }
        return EtDate(y, m, d)
    }

    /** One-based day of the Ethiopian year (1..365, or 1..366 in a leap year). */
    fun dayOfYear(): Int = (month - 1) * 30 + day

    /** Exact signed civil-day difference from this date to [other]. */
    fun daysUntil(other: EtDate): Long = other.toEpochDayOrdinal() - this.toEpochDayOrdinal()

    private fun toEpochDayOrdinal(): Long {
        val y = (year - 1).toLong()
        val leapYearsBefore = Math.floorDiv(y + 1L, 4L)
        return y * 365L + leapYearsBefore + dayOfYear().toLong()
    }

    companion object {
        /** Ethiopian leap years are years congruent to 3 modulo 4. */
        fun leap(year: Int): Boolean = Math.floorMod(year, 4) == 3

        fun daysInYear(year: Int): Int {
            require(year > 0) { "Ethiopian year must be positive" }
            return if (leap(year)) 366 else 365
        }

        fun monthLength(year: Int, month: Int): Int {
            require(year > 0) { "Ethiopian year must be positive" }
            return when (month) {
                in 1..12 -> 30
                13 -> if (leap(year)) 6 else 5
                else -> throw IllegalArgumentException("Month must be 1..13")
            }
        }
    }
}

/** ICU conversion facade; all calendar calculations use Africa/Addis_Ababa. */
object EtCalendar {
    const val ADDIS_TIME_ZONE_ID = "Africa/Addis_Ababa"
    private val zone get() = TimeZone.getTimeZone(ADDIS_TIME_ZONE_ID)
    private val locale = ULocale("en_US@calendar=ethiopic")
    val monthsAm = listOf("መስከረም","ጥቅምት","ሕዳር","ታኅሣሥ","ጥር","የካቲት","መጋቢት","ሚያዝያ","ግንቦት","ሰኔ","ሐምሌ","ነሐሴ","ጳጉሜ")
    val monthsEn = listOf("Meskerem","Tikimt","Hidar","Tahsas","Tir","Yekatit","Megabit","Miyazya","Ginbot","Sene","Hamle","Nehasse","Pagume")
    val daysAm = listOf("እሑድ","ሰኞ","ማክሰኞ","ረቡዕ","ሐሙስ","ዓርብ","ቅዳሜ")
    val daysEn = listOf("Sun","Mon","Tue","Wed","Thu","Fri","Sat")

    fun addisZone(): java.util.TimeZone = java.util.TimeZone.getTimeZone(ADDIS_TIME_ZONE_ID)

    fun from(date: Date): EtDate {
        val c = EthiopicCalendar(zone, locale)
        c.timeInMillis = date.time
        return EtDate(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
    }

    fun to(date: EtDate): Date {
        val c = EthiopicCalendar(zone, locale)
        c.isLenient = false
        c.clear()
        c.set(Calendar.YEAR, date.year)
        c.set(Calendar.MONTH, date.month - 1)
        c.set(Calendar.DAY_OF_MONTH, date.day)
        c.set(Calendar.HOUR_OF_DAY, 12)
        return Date(c.timeInMillis)
    }

    fun today(): EtDate = from(Date())
    fun month(date: EtDate, lang: Lang): String = (if (lang == Lang.AM) monthsAm else monthsEn)[date.month - 1]
    fun format(date: EtDate, lang: Lang): String = "${date.day} ${month(date, lang)} ${date.year}"

    fun formatGregorian(date: Date, pattern: String, displayLocale: java.util.Locale = java.util.Locale.getDefault()): String =
        java.text.SimpleDateFormat(pattern, displayLocale).apply {
            timeZone = addisZone()
        }.format(date)

    fun formatGregorianLong(date: Date = Date(), displayLocale: java.util.Locale = java.util.Locale.getDefault()): String =
        formatGregorian(date, "EEEE, d MMMM yyyy", displayLocale)

    fun formatGregorianShort(date: Date = Date(), displayLocale: java.util.Locale = java.util.Locale.getDefault()): String =
        formatGregorian(date, "EEE, d MMM yyyy", displayLocale)

    fun formatGregorianCompact(date: Date = Date(), displayLocale: java.util.Locale = java.util.Locale.getDefault()): String =
        formatGregorian(date, "EEE, d MMM", displayLocale)

    fun formatGregorianIso(date: Date = Date()): String =
        formatGregorian(date, "yyyy-MM-dd", java.util.Locale.US)

    fun firstDay(year: Int, month: Int): Int {
        val c = Calendar.getInstance(addisZone())
        c.time = to(EtDate(year, month, 1))
        return c.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
    }
}
