package com.ethiopicos.etqen

import com.ethiopicos.etqen.core.calendar.CalendarEvent
import com.ethiopicos.etqen.core.calendar.CalendarObservances
import com.ethiopicos.etqen.core.calendar.EtDate

/** App-facing entry point retained for existing screens, widgets, and receivers. */
fun calendarEvents(date: EtDate): List<CalendarEvent> = CalendarObservances.events(date)
