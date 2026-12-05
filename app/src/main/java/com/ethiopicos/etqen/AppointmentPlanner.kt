package com.ethiopicos.etqen

import com.ethiopicos.etqen.core.localization.Lang

import com.ethiopicos.etqen.core.calendar.EtDate

import com.ethiopicos.etqen.core.calendar.EtCalendar

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class PlannedAppointment(
    val id: String,
    val title: String,
    val referenceMillis: Long,
    val weeks: Int,
    val weekday: Int?,
    val targetMillis: Long,
    val reminderMinutesBefore: Int? = null,
    val recurrenceIntervalWeeks: Int = 0,
    val completed: Boolean = false,
    val timeMinutes: Int? = null,
    val durationMinutes: Int = 30
) {
    val targetDate: EtDate get() = EtCalendar.from(Date(targetMillis))
}

object AppointmentCalculator {
    fun occursOnDate(appointment: PlannedAppointment, date: EtDate): Boolean {
        val baseMillis = EtCalendar.to(appointment.targetDate).time
        val dateMillis = EtCalendar.to(date).time
        val elapsedDays = (dateMillis - baseMillis) / (24L * 60L * 60L * 1000L)
        if (elapsedDays < 0) return false
        val intervalWeeks = appointment.recurrenceIntervalWeeks
        return if (intervalWeeks <= 0) elapsedDays == 0L
        else elapsedDays % (intervalWeeks.toLong() * 7L) == 0L
    }

    private fun nextOccurrenceDate(
        appointment: PlannedAppointment,
        thresholdMillis: Long,
        leadMinutes: Int,
        allowOneTime: Boolean
    ): Long? {
        if (appointment.completed) return null
        val intervalWeeks = appointment.recurrenceIntervalWeeks
        if (intervalWeeks <= 0 && !allowOneTime) return null
        val zone = TimeZone.getTimeZone("Africa/Addis_Ababa")
        val baseDate = Calendar.getInstance(zone).apply {
            time = EtCalendar.to(appointment.targetDate)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val eventStart = (baseDate.clone() as Calendar).apply {
            val minutes = appointment.timeMinutes
            set(Calendar.HOUR_OF_DAY, if (minutes == null) 8 else minutes / 60)
            set(Calendar.MINUTE, if (minutes == null) 0 else minutes % 60)
        }.timeInMillis
        val reminderTrigger = eventStart - leadMinutes.toLong() * 60_000L
        if (reminderTrigger > thresholdMillis || intervalWeeks <= 0) {
            return if (reminderTrigger > thresholdMillis) baseDate.timeInMillis else null
        }
        val intervalDays = intervalWeeks.toLong() * 7L
        val intervalMillis = intervalDays * 24L * 60L * 60L * 1000L
        val elapsed = thresholdMillis - reminderTrigger
        val occurrenceIndex = elapsed / intervalMillis + 1L
        val daysToAdvance = (occurrenceIndex * intervalDays).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        return (baseDate.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, daysToAdvance)
        }.timeInMillis
    }

    /** Returns the next recurring event date whose scheduled start is after [afterMillis]. */
    fun nextOccurrence(appointment: PlannedAppointment, afterMillis: Long): Long? =
        nextOccurrenceDate(appointment, afterMillis, leadMinutes = 0, allowOneTime = false)

    /** Returns the next event date whose reminder trigger has not yet passed. */
    fun nextReminderOccurrence(
        appointment: PlannedAppointment,
        nowMillis: Long,
        leadMinutes: Int
    ): Long? {
        require(leadMinutes >= 0) { "Reminder lead time cannot be negative" }
        return nextOccurrenceDate(appointment, nowMillis, leadMinutes, allowOneTime = true)
    }

    fun calculate(reference: EtDate, weeks: Int, weekday: Int?): Date {
        require(weeks in 0..104) { "Weeks must be between 0 and 104" }
        val zone = TimeZone.getTimeZone("Africa/Addis_Ababa")
        val calendar = Calendar.getInstance(zone).apply {
            time = EtCalendar.to(reference)
            add(Calendar.DAY_OF_YEAR, weeks * 7)
        }
        if (weekday != null) {
            require(weekday in Calendar.SUNDAY..Calendar.SATURDAY)
            val daysForward = (weekday - calendar.get(Calendar.DAY_OF_WEEK) + 7) % 7
            calendar.add(Calendar.DAY_OF_YEAR, daysForward)
        }
        return calendar.time
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppointmentPlannerDialog(
    lang: Lang,
    initialReferenceDate: EtDate,
    initialAppointment: PlannedAppointment? = null,
    onDismiss: () -> Unit,
    onTemporaryMark: (EtDate) -> Unit,
    onCardSaved: (Uri) -> Unit,
    onSaved: (PlannedAppointment) -> Unit
) {
    val context = LocalContext.current
    val am = lang == Lang.AM
    var title by remember { mutableStateOf(initialAppointment?.title.orEmpty()) }
    var weeksText by remember { mutableStateOf(initialAppointment?.weeks?.toString() ?: "2") }
    var weekday by remember { mutableStateOf(initialAppointment?.weekday) }
    var referenceDate by remember {
        mutableStateOf(initialAppointment?.let { EtCalendar.from(Date(it.referenceMillis)) } ?: initialReferenceDate)
    }
    var showReferencePicker by remember { mutableStateOf(false) }
    var weekdayMenuExpanded by remember { mutableStateOf(false) }
    var reminderMinutesBefore by remember { mutableStateOf(initialAppointment?.reminderMinutesBefore ?: if (initialAppointment == null) 60 else null) }
    var reminderMenuExpanded by remember { mutableStateOf(false) }
    var recurrenceIntervalWeeks by remember { mutableStateOf(initialAppointment?.recurrenceIntervalWeeks ?: 0) }
    var recurrenceMenuExpanded by remember { mutableStateOf(false) }
    var allDay by remember { mutableStateOf(initialAppointment?.timeMinutes == null) }
    var timeText by remember { mutableStateOf(initialAppointment?.timeMinutes?.let { "%02d:%02d".format(it / 60, it % 60) } ?: "09:00") }
    var durationText by remember { mutableStateOf(initialAppointment?.durationMinutes?.toString() ?: "30") }
    val parsedTime = Regex("^([01]\\d|2[0-3]):([0-5]\\d)$").matchEntire(timeText)
    val timeValid = allDay || parsedTime != null
    val parsedDuration = durationText.toIntOrNull()
    val durationValid = parsedDuration != null && parsedDuration in 5..720
    val reminderOptions = listOf(null, 0, 15, 60, 1440)
    val recurrenceOptions = listOf(0, 1, 2, 4, 13)
    fun recurrenceLabel(weeks: Int): String = when (weeks) {
        0 -> if (am) "አንድ ጊዜ" else "Does not repeat"
        1 -> if (am) "በየሳምንቱ" else "Every week"
        2 -> if (am) "በየ2 ሳምንቱ" else "Every 2 weeks"
        4 -> if (am) "በየ4 ሳምንቱ" else "Every 4 weeks"
        else -> if (am) "በየ13 ሳምንቱ" else "Every 13 weeks"
    }
    fun reminderLabel(minutes: Int?): String = when (minutes) {
        null -> if (am) "ማሳሰቢያ የለም" else "No reminder"
        0 -> if (allDay) { if (am) "በቀጠሮው ቀን 8:00 ጠዋት" else "At 8:00 AM on appointment day" } else { if (am) "በቀጠሮው ሰዓት" else "At appointment time" }
        15 -> if (am) "15 ደቂቃ በፊት" else "15 minutes before"
        60 -> if (am) "1 ሰዓት በፊት" else "1 hour before"
        1440 -> if (am) "1 ቀን በፊት" else "1 day before"
        else -> "${minutes} min"
    }
    val weekdays = listOf(
        Calendar.SUNDAY to if (am) "እሑድ" else "Sunday",
        Calendar.MONDAY to if (am) "ሰኞ" else "Monday",
        Calendar.TUESDAY to if (am) "ማክሰኞ" else "Tuesday",
        Calendar.WEDNESDAY to if (am) "ረቡዕ" else "Wednesday",
        Calendar.THURSDAY to if (am) "ሐሙስ" else "Thursday",
        Calendar.FRIDAY to if (am) "ዓርብ" else "Friday",
        Calendar.SATURDAY to if (am) "ቅዳሜ" else "Saturday"
    )
    val parsedWeeks = weeksText.toIntOrNull()
    val validWeeks = parsedWeeks != null && parsedWeeks in 0..104
    val target = if (validWeeks) {
        AppointmentCalculator.calculate(referenceDate, parsedWeeks!!, weekday)
    } else null
    val targetEt = target?.let { EtCalendar.from(it) }
    val gregorianFormat = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialAppointment != null) { if (am) "ቀጠሮን ያስተካክሉ" else "Edit appointment" } else { if (am) "ቀጠሮ ያቅዱ" else "Plan an appointment" }) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(120) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(if (am) "የቀጠሮ ስም" else "Appointment title") },
                    placeholder = { Text(if (am) "ለምሳሌ፦ የሐኪም ቀጠሮ" else "e.g. Clinic follow-up") },
                    singleLine = true
                )
                Text(if (am) "የመነሻ ቀን" else "Reference date")
                TextButton(onClick = { showReferencePicker = true }) {
                    Text(EtCalendar.format(referenceDate, lang))
                }
                OutlinedTextField(
                    value = weeksText,
                    onValueChange = { weeksText = it.filter(Char::isDigit).take(3) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(if (am) "ከስንት ሳምንት በኋላ?" else "How many weeks from this date?") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    isError = !validWeeks
                )
                Text(if (am) "የማሳሰቢያ ጊዜ" else "Reminder")
                androidx.compose.foundation.layout.Box {
                    TextButton(onClick = { reminderMenuExpanded = true }) {
                        Text(reminderLabel(reminderMinutesBefore))
                    }
                    DropdownMenu(expanded = reminderMenuExpanded, onDismissRequest = { reminderMenuExpanded = false }) {
                        reminderOptions.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(reminderLabel(option)) },
                                onClick = { reminderMinutesBefore = option; reminderMenuExpanded = false }
                            )
                        }
                    }
                }
                Text(if (am) "የቀጠሮ ሰዓት" else "Appointment time")
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    androidx.compose.material3.Checkbox(checked = allDay, onCheckedChange = { allDay = it })
                    Text(if (am) "ቀኑን ሙሉ" else "All day")
                }
                if (!allDay) {
                    OutlinedTextField(
                        value = timeText,
                        onValueChange = { timeText = it.take(5) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(if (am) "ሰዓት (HH:mm)" else "Time (24-hour HH:mm)") },
                        placeholder = { Text("09:00") },
                        singleLine = true,
                        isError = !timeValid
                    )
                }
                OutlinedTextField(
                    value = durationText,
                    onValueChange = { durationText = it.filter(Char::isDigit).take(3) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(if (am) "ቆይታ (ደቂቃ)" else "Duration (minutes)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    isError = !durationValid
                )
                Text(if (am) "ድግግሞሽ" else "Repeat")
                androidx.compose.foundation.layout.Box {
                    TextButton(onClick = { recurrenceMenuExpanded = true }) { Text(recurrenceLabel(recurrenceIntervalWeeks)) }
                    DropdownMenu(expanded = recurrenceMenuExpanded, onDismissRequest = { recurrenceMenuExpanded = false }) {
                        recurrenceOptions.forEach { interval ->
                            DropdownMenuItem(text = { Text(recurrenceLabel(interval)) }, onClick = {
                                recurrenceIntervalWeeks = interval
                                recurrenceMenuExpanded = false
                            })
                        }
                    }
                }
                Text(if (am) "የሳምንቱ ቀን (አማራጭ)" else "Weekday (optional)")
                androidx.compose.foundation.layout.Box {
                    TextButton(onClick = { weekdayMenuExpanded = true }) {
                        Text(weekdays.firstOrNull { it.first == weekday }?.second
                            ?: if (am) "ማንኛውም ቀን" else "Any day")
                    }
                    DropdownMenu(
                        expanded = weekdayMenuExpanded,
                        onDismissRequest = { weekdayMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (am) "ማንኛውም ቀን" else "Any day") },
                            onClick = { weekday = null; weekdayMenuExpanded = false }
                        )
                        weekdays.forEach { (day, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = { weekday = day; weekdayMenuExpanded = false }
                            )
                        }
                    }
                }
                if (!validWeeks) {
                    Text(if (am) "ከ0 እስከ 104 ሳምንት ያስገቡ።" else "Enter a value from 0 to 104 weeks.")
                } else if (target != null && targetEt != null) {
                    Text(if (am) "የሚጠበቀው ቀን" else "Calculated appointment date")
                    Text(EtCalendar.format(targetEt, lang))
                    Text(gregorianFormat.format(target), style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
                    Text(
                        if (weekday == null) {
                            if (am) "የመነሻ ቀን + $parsedWeeks ሳምንት" else "Reference date + $parsedWeeks weeks"
                        } else {
                            if (am) "$parsedWeeks ሳምንት ከጨመረ በኋላ የተመረጠው ቀን ይመጣል።"
                            else "After adding $parsedWeeks weeks, use the next selected weekday (same day if it already matches)."
                        },
                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                TextButton(
                    enabled = validWeeks && timeValid && durationValid,
                    onClick = {
                        targetEt?.let { onTemporaryMark(it); onDismiss() }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (am) "ለጊዜው ምልክት አድርግ" else "Mark date temporarily") }
                TextButton(
                    enabled = validWeeks,
                    onClick = {
                        if (target != null) {
                            val draft = PlannedAppointment(
                                id = java.util.UUID.randomUUID().toString(),
                                title = title.trim().ifBlank { if (am) "ቀጠሮ" else "Appointment" },
                                referenceMillis = EtCalendar.to(referenceDate).time,
                                weeks = parsedWeeks!!,
                                weekday = weekday,
                                targetMillis = target.time
                            )
                            try {
                                onCardSaved(AppointmentCardExporter.saveCard(context, listOf(draft), lang))
                            } catch (error: Exception) {
                                Toast.makeText(context, error.message ?: "Could not create image", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (am) "የቀጠሮ ካርድ ፍጠር" else "Create appointment card") }
                Button(
                    enabled = validWeeks && timeValid && durationValid,
                    onClick = {
                        val referenceMillis = EtCalendar.to(referenceDate).time
                        val targetDate = AppointmentCalculator.calculate(referenceDate, parsedWeeks!!, weekday)
                        val appointment = PlannedAppointment(
                            id = initialAppointment?.id ?: java.util.UUID.randomUUID().toString(),
                            title = title.trim().ifBlank { if (am) "ቀጠሮ" else "Appointment" },
                            referenceMillis = referenceMillis,
                            weeks = parsedWeeks,
                            weekday = weekday,
                            targetMillis = targetDate.time,
                            reminderMinutesBefore = reminderMinutesBefore,
                            recurrenceIntervalWeeks = recurrenceIntervalWeeks,
                            timeMinutes = if (allDay) null else parsedTime!!.groupValues[1].toInt() * 60 + parsedTime.groupValues[2].toInt(),
                            durationMinutes = parsedDuration!!
                        )
                        onSaved(appointment)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (initialAppointment != null) { if (am) "ለውጡን አስቀምጥ" else "Save changes" } else { if (am) "በቋሚነት አስቀምጥ" else "Save permanently" }) }
                TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text(if (am) "ሰርዝ" else "Cancel")
                }
            }
        },
        dismissButton = {}
    )

    if (showReferencePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = EtCalendar.to(referenceDate).time)
        DatePickerDialog(
            onDismissRequest = { showReferencePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { referenceDate = EtCalendar.from(Date(it)) }
                    showReferencePicker = false
                }) { Text(if (am) "ምረጥ" else "Select") }
            },
            dismissButton = {
                TextButton(onClick = { showReferencePicker = false }) { Text(if (am) "ሰርዝ" else "Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}
