package com.ethiopicos.etqen.core.calendar

import com.ethiopicos.etqen.core.localization.Lang

data class CalendarEvent(
    val titleAm: String,
    val titleEn: String,
    val detailAm: String,
    val detailEn: String,
    val category: String
) {
    fun title(lang: Lang): String = lang.pick(titleAm, titleEn)
    fun detail(lang: Lang): String = lang.pick(detailAm, detailEn)
}

