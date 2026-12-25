package com.ethiopicos.etqen.core.localization

/** App-wide language selection shared by UI, calendar, notifications, and widgets. */
enum class Lang {
    AM,
    EN;

    fun pick(am: String, en: String): String = if (this == AM) am else en
}

