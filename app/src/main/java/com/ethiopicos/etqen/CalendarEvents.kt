package com.ethiopicos.etqen

import com.ethiopicos.etqen.core.calendar.CalendarEvent
import com.ethiopicos.etqen.core.calendar.CalendarObservances
import com.ethiopicos.etqen.core.calendar.EtDate
import com.ethiopicos.etqen.core.calendar.UpcomingObservance

/** App-facing entry point retained for existing screens, widgets, and receivers. */
fun calendarEvents(date: EtDate): List<CalendarEvent> = CalendarObservances.events(date)

/** Finds the nearest upcoming observance on or after [from]. */
fun nextCalendarObservance(from: EtDate, maxDays: Int = 370): UpcomingObservance? =
    CalendarObservances.nextObservance(from, maxDays)

