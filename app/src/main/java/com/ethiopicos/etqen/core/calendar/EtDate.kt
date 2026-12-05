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
    companion object {
        fun leap(year: Int): Boolean = Math.floorMod(year + 1, 4) == 0
        fun monthLength(year: Int, month: Int): Int = when (month) {
            in 1..12 -> 30
            13 -> if (leap(year)) 6 else 5
            else -> throw IllegalArgumentException("Month must be 1..13")
        }
    }
}

/** ICU conversion facade; all calendar calculations use Africa/Addis_Ababa. */
object EtCalendar {
    private val zone get() = TimeZone.getTimeZone("Africa/Addis_Ababa")
    private val locale = ULocale("en_US@calendar=ethiopic")
    val monthsAm = listOf("መስከረም","ጥቅምት","ሕዳር","ታኅሣሥ","ጥር","የካቲት","መጋቢት","ሚያዝያ","ግንቦት","ሰኔ","ሐምሌ","ነሐሴ","ጳጉሜ")
    val monthsEn = listOf("Meskerem","Tikimt","Hidar","Tahsas","Tir","Yekatit","Megabit","Miyazya","Ginbot","Sene","Hamle","Nehasse","Pagume")
    val daysAm = listOf("እሑድ","ሰኞ","ማክሰኞ","ረቡዕ","ሐሙስ","ዓርብ","ቅዳሜ")
    val daysEn = listOf("Sun","Mon","Tue","Wed","Thu","Fri","Sat")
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
    fun firstDay(year: Int, month: Int): Int {
        val c = Calendar.getInstance(java.util.TimeZone.getTimeZone("Africa/Addis_Ababa"))
        c.time = to(EtDate(year, month, 1))
        return c.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
    }
}
