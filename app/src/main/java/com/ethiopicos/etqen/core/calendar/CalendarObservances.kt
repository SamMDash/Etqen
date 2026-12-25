package com.ethiopicos.etqen.core.calendar

import java.util.Calendar
import java.util.concurrent.ConcurrentHashMap

data class UpcomingObservance(
    val date: EtDate,
    val event: CalendarEvent,
    val daysUntil: Int
)

/**
 * Local observance catalogue. Movable dates retain the existing Bahire Hasab
 * calculation and remain estimates pending independent EOTC reference checks.
 */
object CalendarObservances {
    private val movableCache = ConcurrentHashMap<Int, Map<Pair<Int, Int>, CalendarEvent>>()

    private fun addEthiopianDays(start: EtDate, days: Int): EtDate = start.plusDays(days)

    private fun orthodoxMovableEvents(year: Int): Map<Pair<Int, Int>, CalendarEvent> =
        movableCache.getOrPut(year) {
            val ameteAlem = 5500 + year
            val medeb = Math.floorMod(ameteAlem, 19)
            val wember = Math.floorMod(medeb + 18, 19)
            val abekte = (wember * 11) % 30
            val metqi = 30 - abekte
            val metqiMonth = if (metqi > 14) 1 else 2
            val weekday = Calendar.getInstance(EtCalendar.addisZone()).run {
                time = EtCalendar.to(EtDate(year, metqiMonth, metqi))
                get(Calendar.DAY_OF_WEEK)
            }
            val tewsak = when (weekday) {
                Calendar.SUNDAY -> 7
                Calendar.MONDAY -> 6
                Calendar.TUESDAY -> 5
                Calendar.WEDNESDAY -> 4
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 2
                else -> 8
            }
            val mebaja = metqi + tewsak
            val nineveh = if (metqi > 14) {
                if (mebaja <= 30) EtDate(year, 5, mebaja) else EtDate(year, 6, mebaja - 30)
            } else EtDate(year, 6, mebaja)

            val definitions = listOf(
                Triple(0, "ጾመ ነነዌ", "Fast of Nineveh"),
                Triple(14, "ዐቢይ ጾም", "Great Lent begins"),
                Triple(41, "ደብረ ዘይት", "Debre Zeit"),
                Triple(62, "ሆሳዕና", "Hosanna (Palm Sunday)"),
                Triple(67, "ስቅለት", "Siklet (Good Friday)"),
                Triple(69, "ትንሳኤ", "Fasika (Easter)"),
                Triple(93, "ርክበ ካህናት", "Rikbe Kahinat"),
                Triple(108, "ዕርገት", "Ascension"),
                Triple(118, "ጰራቅሊጦስ", "Pentecost"),
                Triple(119, "ጾመ ሐዋርያት", "Apostles' Fast begins")
            )
            definitions.associate { (offset, am, en) ->
                val date = addEthiopianDays(nineveh, offset)
                (date.month to date.day) to CalendarEvent(
                    am, en,
                    "በባሕረ ሐሳብ ስሌት የሚወሰን ተንቀሳቃሽ የኦርቶዶክስ በዓል/ጾም።",
                    "Movable Orthodox observance calculated from the Fast of Nineveh using Bahire Hasab.",
                    "Orthodox • Movable"
                )
            }
        }

    /** Returns fixed observances (including Genna/Timket eve fasts) without requiring ICU. */
    fun fixedEvents(date: EtDate): List<CalendarEvent> = buildList {
        val gennaDay = if (EtDate.leap(date.year - 1)) 28 else 29
        val gennaEveDay = gennaDay - 1
        val fixed = when (date.month to date.day) {
            1 to 1 -> CalendarEvent("እንቁጣጣሽ","Ethiopian New Year","የአዲስ ዓመት መጀመሪያ።","Ethiopian New Year; start of the year.","Public / Cultural")
            1 to 17 -> CalendarEvent("መስቀል","Meskel","የመስቀል በዓል።","Finding of the True Cross.","Orthodox / Public")
            2 to 5 -> CalendarEvent("አቡነ ገብረ መንፈስ ቅዱስ","Abune Gebre Menfes Kidus","የቅዱሱ መታሰቢያ።","Commemoration of Abune Gebre Menfes Kidus.","Orthodox")
            2 to 14 -> CalendarEvent("አቡነ አረጋዊ","Abune Aregawi","የቅዱሱ መታሰቢያ።","Commemoration of Abune Aregawi.","Orthodox")
            3 to 21 -> CalendarEvent("ጽዮን ማርያም","Tsion Mariam","የጽዮን ማርያም በዓል።","Tsion Mariam feast.","Orthodox")
            5 to 12 -> CalendarEvent("ቃና ዘገሊላ","Kana Zegelila","የቃና ዘገሊላ በዓል።","Wedding at Cana.","Orthodox")
            6 to 16 -> CalendarEvent("ኪዳነ ምሕረት","Kidane Mihret","የኪዳነ ምሕረት በዓል።","Kidane Mihret feast.","Orthodox")
            7 to 29 -> CalendarEvent("ብሥራት","Bisrat (Annunciation)","የብሥራት በዓል።","Annunciation.","Orthodox")
            9 to 1 -> CalendarEvent("ልደታ ለማርያም","Lideta Mariam","የማርያም ልደት በዓል።","Nativity of the Virgin Mary.","Orthodox")
            4 to gennaDay -> CalendarEvent("ገና","Genna (Christmas)","የልደት በዓል።","Ethiopian Orthodox Christmas.","Orthodox / Public")
            5 to 11 -> CalendarEvent("ጥምቀት","Timket (Epiphany)","የጥምቀት በዓል።","Ethiopian Orthodox Epiphany.","Orthodox / Public")
            6 to 23 -> CalendarEvent("የዓድዋ ድል","Adwa Victory Day","የዓድዋ ድል መታሰቢያ።","Commemoration of the victory at Adwa.","Public")
            3 to 29 -> CalendarEvent("የብሔረሰቦች ቀን","Nations, Nationalities and Peoples' Day","የብሔረሰቦች ቀን መታሰቢያ።","Ethiopia's Nations, Nationalities and Peoples' Day.","Public")
            8 to 23 -> CalendarEvent("የሠራተኞች ቀን","International Workers' Day","የሠራተኞች ቀን።","International Workers' Day.","Public")
            8 to 27 -> CalendarEvent("የአርበኞች ድል ቀን","Patriots' Victory Day","የአርበኞች ድል መታሰቢያ።","Patriots' Victory Day.","Public")
            9 to 20 -> CalendarEvent("የግንቦት 20 ቀን","Derg Downfall Day","የግንቦት 20 መታሰቢያ።","Derg Downfall Day.","Public")
            12 to 16 -> CalendarEvent("ፍልሰታ","Filseta (Assumption)","የፍልሰታ በዓል።","Dormition / Assumption of the Virgin Mary.","Orthodox")
            else -> null
        }
        if (fixed != null) add(fixed)
        if (date.month == 4 && date.day == gennaEveDay) add(CalendarEvent("የገና ጾመ ገኃድ","Genna Eve Fast","የገና ዋዜማ ጾም።","Eve-of-Genna fast day.","Orthodox • Fast"))
        if (date.month == 5 && date.day == 10) add(CalendarEvent("የጥምቀት ጾመ ገኃድ","Timket Eve Fast","የጥምቀት ዋዜማ ጾም።","Eve-of-Timket fast day.","Orthodox • Fast"))
    }

    fun events(date: EtDate): List<CalendarEvent> = buildList {
        addAll(fixedEvents(date))
        orthodoxMovableEvents(date.year)[date.month to date.day]?.let { add(it) }
    }

    /** Finds the nearest observance on or after [from] within [maxDays]. */
    fun nextObservance(from: EtDate, maxDays: Int = 370): UpcomingObservance? {
        for (offset in 0..maxDays) {
            val candidate = from.plusDays(offset)
            val event = events(candidate).firstOrNull()
            if (event != null) return UpcomingObservance(candidate, event, offset)
        }
        return null
    }
}
