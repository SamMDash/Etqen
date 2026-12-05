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
import org.json.JSONArray
import org.json.JSONObject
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
    val targetMillis: Long
) {
    val targetDate: EtDate get() = EtCalendar.from(Date(targetMillis))
}

object AppointmentStore {
    private const val PREF_KEY = "planned_appointments"

    fun load(context: Context): List<PlannedAppointment> {
        val raw = context.getSharedPreferences("etqen", Context.MODE_PRIVATE)
            .getString(PREF_KEY, "[]") ?: "[]"
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                PlannedAppointment(
                    id = item.getString("id"),
                    title = item.getString("title"),
                    referenceMillis = item.getLong("referenceMillis"),
                    weeks = item.getInt("weeks"),
                    weekday = if (item.isNull("weekday")) null else item.getInt("weekday"),
                    targetMillis = item.getLong("targetMillis")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun save(context: Context, appointments: List<PlannedAppointment>) {
        val array = JSONArray()
        appointments.forEach { appointment ->
            array.put(JSONObject().apply {
                put("id", appointment.id)
                put("title", appointment.title)
                put("referenceMillis", appointment.referenceMillis)
                put("weeks", appointment.weeks)
                put("weekday", appointment.weekday ?: JSONObject.NULL)
                put("targetMillis", appointment.targetMillis)
            })
        }
        context.getSharedPreferences("etqen", Context.MODE_PRIVATE)
            .edit().putString(PREF_KEY, array.toString()).apply()
    }
}

object AppointmentCalculator {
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
    onDismiss: () -> Unit,
    onTemporaryMark: (EtDate) -> Unit,
    onCardSaved: (Uri) -> Unit,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val am = lang == Lang.AM
    var title by remember { mutableStateOf("") }
    var weeksText by remember { mutableStateOf("2") }
    var weekday by remember { mutableStateOf<Int?>(null) }
    var referenceDate by remember { mutableStateOf(initialReferenceDate) }
    var showReferencePicker by remember { mutableStateOf(false) }
    var weekdayMenuExpanded by remember { mutableStateOf(false) }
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
        title = { Text(if (am) "ቀጠሮ ያቅዱ" else "Plan an appointment") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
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
                    enabled = validWeeks,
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
                    enabled = validWeeks,
                    onClick = {
                        val referenceMillis = EtCalendar.to(referenceDate).time
                        val targetDate = AppointmentCalculator.calculate(referenceDate, parsedWeeks!!, weekday)
                        val appointment = PlannedAppointment(
                            id = java.util.UUID.randomUUID().toString(),
                            title = title.trim().ifBlank { if (am) "ቀጠሮ" else "Appointment" },
                            referenceMillis = referenceMillis,
                            weeks = parsedWeeks,
                            weekday = weekday,
                            targetMillis = targetDate.time
                        )
                        AppointmentStore.save(context, AppointmentStore.load(context) + appointment)
                        onSaved()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (am) "በቋሚነት አስቀምጥ" else "Save permanently") }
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
