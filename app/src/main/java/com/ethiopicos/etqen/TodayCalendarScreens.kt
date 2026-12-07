package com.ethiopicos.etqen

import com.ethiopicos.etqen.core.calendar.EtCalendar
import com.ethiopicos.etqen.core.calendar.EtDate
import com.ethiopicos.etqen.core.localization.Lang
import com.ethiopicos.etqen.core.preferences.AppPreferences
import com.ethiopicos.etqen.data.appointment.AppointmentRepository
import com.ethiopicos.etqen.data.backup.EtqenBackupManager
import com.ethiopicos.etqen.data.backup.ParsedEtqenBackup
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.os.Bundle
import android.provider.CalendarContract
import androidx.core.view.WindowInsetsControllerCompat
import android.widget.Toast
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.ethiopicos.etqen.widget.WidgetAppearance
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable internal fun Today(lang:Lang, modifier:Modifier=Modifier, refreshToken:Int=0) {
    val et=remember(refreshToken) { EtCalendar.today() }
    val greg=remember(refreshToken) { SimpleDateFormat("EEEE, d MMMM yyyy",Locale.getDefault()).format(Date()) }
    val am=lang==Lang.AM; val ctx=LocalContext.current
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start=18.dp, end=18.dp, top=20.dp, bottom=108.dp),verticalArrangement=Arrangement.spacedBy(18.dp)) {
        ContentSection(modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(30.dp),dark=true) {
            Column(Modifier.fillMaxWidth().padding(vertical=10.dp),verticalArrangement=Arrangement.spacedBy(13.dp)) {
                Text(if(am)"ዛሬ በኢትዮጵያ ቀን አቆጣጠር" else "TODAY IN THE ETHIOPIAN CALENDAR",color=MaterialTheme.colorScheme.primary,fontSize=10.sp,fontWeight=FontWeight.Bold,letterSpacing=1.25.sp)
                Text(EtCalendar.format(et,lang),color=MaterialTheme.colorScheme.onBackground,fontSize=29.sp,fontWeight=FontWeight.Bold,lineHeight=36.sp)
                Text(greg,color=Muted,fontSize=14.sp)
                HorizontalDivider(color=MaterialTheme.colorScheme.outline.copy(alpha=.22f))
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                    Column { Text(if(am)"ዓመተ ምሕረት" else "ETHIOPIAN YEAR",color=MaterialTheme.colorScheme.secondary,fontSize=10.sp);Text(et.year.toString(),color=MaterialTheme.colorScheme.onBackground,fontSize=25.sp,fontWeight=FontWeight.Bold) }
                    Column(horizontalAlignment=Alignment.End) { Text(if(am)"ወር" else "MONTH",color=MaterialTheme.colorScheme.secondary,fontSize=10.sp);Text(EtCalendar.month(et,lang),color=MaterialTheme.colorScheme.onBackground,fontSize=19.sp,fontWeight=FontWeight.SemiBold) }
                }
            }
        }
        Text(if(am)"ፈጣን መረጃ" else "QUICK GLANCE",color=Muted,fontSize=11.sp,fontWeight=FontWeight.Bold)
        Row(
            Modifier.fillMaxWidth().padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(if(am)"የወሩ ቀን" else "DAY OF MONTH",color=Muted,fontSize=10.sp,fontWeight=FontWeight.Medium,letterSpacing=.55.sp)
                Text(et.day.toString(),fontSize=24.sp,fontWeight=FontWeight.SemiBold,color=MaterialTheme.colorScheme.onBackground)
            }
            Box(Modifier.width(1.dp).height(38.dp).background(MaterialTheme.colorScheme.outline.copy(alpha=.28f)))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(if(am)"ወር" else "MONTH INDEX",color=Muted,fontSize=10.sp,fontWeight=FontWeight.Medium,letterSpacing=.55.sp)
                Text("${et.month} / 13",fontSize=24.sp,fontWeight=FontWeight.SemiBold,color=MaterialTheme.colorScheme.onBackground)
            }
        }
        ContentSection(modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(22.dp),dark=MaterialTheme.colorScheme.background.red < .1f) {
            Row(Modifier.fillMaxWidth().padding(17.dp),verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text(if(am)"ቀኑን አጋራ" else "Share today's date",fontWeight=FontWeight.SemiBold);Text(if(am)"ሁለቱንም ቀኖች አጋራ" else "Share both calendar dates",color=Muted,fontSize=12.sp) }
                IconButton(onClick={val text="Etqen • ${EtCalendar.format(et,lang)}\n$greg";ctx.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT,text),"Share date"))}) { Icon(Icons.Default.ContentCopy,"Share date") }
            }
        }
        Text(if(am)"ከመስመር ውጭ ይሰራል" else "Works offline",color=Muted,fontSize=12.sp)
    }
}


internal const val CALENDAR_INITIAL_PAGE = 1000

internal fun monthAtOffset(start: EtDate, offset: Int): EtDate {
    val absolute = start.year * 13 + start.month - 1 + offset
    return EtDate(Math.floorDiv(absolute, 13), Math.floorMod(absolute, 13) + 1, 1)
}

@Composable internal fun CalendarPage(lang:Lang,modifier:Modifier=Modifier,refreshToken:Int=0,temporaryMarks:Set<EtDate> = emptySet(),onTemporaryMarksChange:(Set<EtDate>)->Unit = {}) {
    val today = remember(refreshToken) { EtCalendar.today() }
    val am = lang == Lang.AM
    val pagerState = rememberPagerState(initialPage = CALENDAR_INITIAL_PAGE, pageCount = { 2001 })
    val scope = rememberCoroutineScope()
    val monthOffset by remember { derivedStateOf { pagerState.currentPage - CALENDAR_INITIAL_PAGE } }
    val visibleMonth = remember(monthOffset, today) { monthAtOffset(today, monthOffset) }
    var selected by remember { mutableStateOf<EtDate?>(null) }
    val context = LocalContext.current
    val appointmentRepository = remember(context) { AppointmentRepository(context) }
    val appointments by appointmentRepository.observeAll().collectAsState(initial = emptyList())
    val appointmentScope = rememberCoroutineScope()
    val appointmentNotificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* The alarm is already scheduled; permission enables its notification when it fires. */ }
    LaunchedEffect(appointmentRepository) {
        appointmentRepository.importLegacyIfNeeded()
        AppointmentReminders.scheduleAll(context)
    }
    var showAppointmentPlanner by remember { mutableStateOf(false) }
    var editingAppointment by remember { mutableStateOf<PlannedAppointment?>(null) }
    var plannerReference by remember { mutableStateOf(today) }
    var cardToShare by remember { mutableStateOf<Uri?>(null) }
    val createCard: (List<PlannedAppointment>) -> Unit = { items ->
        try {
            cardToShare = AppointmentCardExporter.saveCard(context, items, lang)
            selected = null
            Toast.makeText(context, if (am) "ካርዱ በPictures/Etqen ተቀምጧል" else "Card saved to Pictures/Etqen", Toast.LENGTH_LONG).show()
        } catch (error: Exception) {
            Toast.makeText(context, error.message ?: "Could not save card", Toast.LENGTH_LONG).show()
        }
    }

    val upcomingAppointments = appointments
        .filter { !it.completed }
        .map { appointment ->
            appointment to (AppointmentCalculator.nextOccurrence(appointment, System.currentTimeMillis()) ?: appointment.targetMillis)
        }
        .sortedBy { it.second }
        .take(3)

    Column(
        modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start=16.dp,end=16.dp,top=20.dp,bottom=108.dp)
    ) {
        if (upcomingAppointments.isNotEmpty()) {
            Text(if (am) "ቀጣይ ቀጠሮዎች" else "UPCOMING APPOINTMENTS", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Muted, letterSpacing = .7.sp, modifier = Modifier.padding(bottom = 7.dp))
            ContentSection(Modifier.fillMaxWidth(), RoundedCornerShape(20.dp), dark = MaterialTheme.colorScheme.background.red < .1f) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 5.dp)) {
                    upcomingAppointments.forEachIndexed { index, pair ->
                        val (appointment, occurrenceMillis) = pair
                        val occurrenceDate = EtCalendar.from(Date(occurrenceMillis))
                        Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(appointment.title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
                                val timeLabel = appointment.timeMinutes?.let { "%02d:%02d".format(it / 60, it % 60) } ?: if (am) "ቀኑን ሙሉ" else "All day"
                                Text(EtCalendar.format(occurrenceDate, lang) + " • " + timeLabel, fontSize = 11.sp, color = Muted)
                                val eventInstant = Calendar.getInstance(java.util.TimeZone.getTimeZone("Africa/Addis_Ababa")).apply {
                                    timeInMillis = occurrenceMillis
                                    val minutes = appointment.timeMinutes
                                    set(Calendar.HOUR_OF_DAY, if (minutes == null) 8 else minutes / 60)
                                    set(Calendar.MINUTE, if (minutes == null) 0 else minutes % 60)
                                    set(Calendar.SECOND, 0)
                                    set(Calendar.MILLISECOND, 0)
                                }.timeInMillis
                                if (eventInstant < System.currentTimeMillis()) Text(if (am) "ከጊዜው ያለፈ" else "Overdue", fontSize = 10.sp, color = MaterialTheme.colorScheme.error)
                                if (appointment.recurrenceIntervalWeeks > 0) Text(if (am) "ተደጋጋሚ" else "Repeats every ${appointment.recurrenceIntervalWeeks} week(s)", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                            }
                            TextButton(onClick = {
                                appointmentScope.launch {
                                    appointmentRepository.setCompleted(appointment.id, true)
                                    AppointmentReminders.cancel(context, appointment.id)
                                }
                            }) { Text(if (am) "ጨርሷል" else "Done", fontSize = 11.sp) }
                        }
                        if (index != upcomingAppointments.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = .14f))
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        ContentSection(modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(26.dp),dark=MaterialTheme.colorScheme.background.red < .1f) {
            Row(
                verticalAlignment=Alignment.CenterVertically,
                modifier=Modifier.padding(horizontal=10.dp,vertical=7.dp)
            ) {
                IconButton(
                    onClick={ scope.launch { pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0)) } },
                    modifier=Modifier.size(48.dp).clip(CircleShape).liquidGlassControl(MaterialTheme.colorScheme.background.red < .1f, CircleShape, 0.075f)
                ) {
                    Icon(Icons.Default.ChevronLeft,if(am)"ያለፈው ወር" else "Previous month")
                }
                Column(
                    Modifier.weight(1f).clickable(role = Role.Button) {
                        scope.launch { pagerState.animateScrollToPage(CALENDAR_INITIAL_PAGE) }
                    }.padding(vertical=3.dp),
                    horizontalAlignment=Alignment.CenterHorizontally
                ) {
                    Text(EtCalendar.month(visibleMonth,lang),fontSize=21.sp,fontWeight=FontWeight.Bold,letterSpacing=(-.35).sp)
                    Text(visibleMonth.year.toString() + (if(am) " ዓ.ም." else " E.C."),color=Muted,fontSize=11.sp,fontWeight=FontWeight.Medium)
                }
                IconButton(
                    onClick={ scope.launch { pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(2000)) } },
                    modifier=Modifier.size(42.dp).clip(CircleShape).liquidGlassControl(MaterialTheme.colorScheme.background.red < .1f, CircleShape, 0.075f)
                ) {
                    Icon(Icons.Default.ChevronRight,if(am)"ቀጣይ ወር" else "Next month")
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(top=5.dp,bottom=4.dp),
            horizontalArrangement=Arrangement.spacedBy(7.dp),
            verticalAlignment=Alignment.CenterVertically
        ) {
            TextButton(
                onClick={ scope.launch { pagerState.animateScrollToPage(CALENDAR_INITIAL_PAGE) }; selected=today },
                modifier=Modifier.weight(1f).liquidGlassControl(MaterialTheme.colorScheme.background.red < .1f, RoundedCornerShape(18.dp), 0.06f)
            ) { Text(if(am)"ዛሬ" else "Today",fontWeight=FontWeight.SemiBold) }
            FilledTonalButton(
                onClick={ plannerReference=selected ?: today; showAppointmentPlanner=true },
                modifier=Modifier.weight(1f).liquidGlassControl(MaterialTheme.colorScheme.background.red < .1f, RoundedCornerShape(18.dp), 0.09f),
                contentPadding=PaddingValues(horizontal=12.dp,vertical=8.dp)
            ) {
                Text(if(am)"ቀጠሮ ያቅዱ" else "Plan",fontSize=12.sp)
            }
            if (appointments.isNotEmpty()) {
                TextButton(onClick={ createCard(appointments) },modifier=Modifier.liquidGlassControl(MaterialTheme.colorScheme.background.red < .1f, RoundedCornerShape(16.dp), 0.06f),contentPadding=PaddingValues(horizontal=7.dp)) {
                    Text(if(am)"የቀጠሮ ካርድ" else "Schedule",fontSize=11.sp)
                }
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth().height(326.dp),
            beyondViewportPageCount = 1,
            userScrollEnabled = true,
            pageSpacing = 0.dp,
            flingBehavior = PagerDefaults.flingBehavior(
                state = pagerState,
                snapPositionalThreshold = 0.20f
            ),
            key = { page -> page }
        ) { page ->
            val pageMonth = remember(page, today) { monthAtOffset(today, page - CALENDAR_INITIAL_PAGE) }
            val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
            val pageMotion = (1f - kotlin.math.abs(pageOffset) * .045f).coerceIn(.94f, 1f)
            val pageFade = (1f - kotlin.math.abs(pageOffset) * .12f).coerceIn(.82f, 1f)
            val shownYear = pageMonth.year
            val shownMonth = pageMonth.month
            val monthDays = EtDate.monthLength(shownYear,shownMonth)
            val firstWeekday = EtCalendar.firstDay(shownYear,shownMonth)
            val cellCount = ((firstWeekday + monthDays + 6) / 7) * 7
            val weekHeight = 48.dp

            Column(
                Modifier.fillMaxSize().graphicsLayer { scaleX = pageMotion; scaleY = pageMotion; alpha = pageFade },
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    Modifier.fillMaxWidth().height(32.dp).padding(bottom=5.dp),
                    verticalAlignment=Alignment.CenterVertically
                ) {
                    (if(am)EtCalendar.daysAm else EtCalendar.daysEn).forEach { weekday ->
                        Box(Modifier.weight(1f),contentAlignment=Alignment.Center) {
                            Text(
                                weekday,
                                textAlign=TextAlign.Center,
                                fontSize=10.sp,
                                letterSpacing=.15.sp,
                                color=Muted,
                                fontWeight=FontWeight.SemiBold,
                                maxLines=1
                            )
                        }
                    }
                }
                HorizontalDivider(color=MaterialTheme.colorScheme.outline.copy(alpha=.18f))
                (0 until cellCount step 7).forEach { rowStart ->
                    Row(Modifier.fillMaxWidth().height(weekHeight)) {
                        (rowStart until rowStart + 7).forEach { index ->
                            val day = index - firstWeekday + 1
                            Box(Modifier.weight(1f).fillMaxHeight().padding(2.dp),contentAlignment=Alignment.Center) {
                                if(day in 1..monthDays) {
                                    val date = EtDate(shownYear,shownMonth,day)
                                    val isToday = date == today
                                    val isSelected = selected == date
                                    val isTemporary = date in temporaryMarks
                                    val events = calendarEvents(date)
                                    val hasAppointment = appointments.any { AppointmentCalculator.occursOnDate(it, date) }
                                    val dateAccessibilityLabel = buildString {
                                        append(EtCalendar.format(date, lang))
                                        if (isToday) append(if (am) ", ዛሬ" else ", Today")
                                        if (isSelected) append(if (am) ", ተመርጧል" else ", selected")
                                        if (events.isNotEmpty()) append(if (am) ", በዓል አለ" else ", observance")
                                        if (hasAppointment) append(if (am) ", ቀጠሮ አለ" else ", appointment")
                                    }
                                    val cellShape = CircleShape
                                    val cellFill by animateColorAsState(
                                        targetValue = when {
                                            isTemporary -> Color(0xFF8A55B5).copy(alpha = .20f)
                                            isToday -> MaterialTheme.colorScheme.primary.copy(alpha = .16f)
                                            isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = .10f)
                                            else -> Color.Transparent
                                        },
                                        animationSpec = spring(dampingRatio = .78f, stiffness = 500f),
                                        label = "calendar-day-fill"
                                    )
                                    val cellEdge = when {
                                        isTemporary -> Color(0xFF8A55B5).copy(alpha = .75f)
                                        isToday -> MaterialTheme.colorScheme.primary.copy(alpha = .72f)
                                        isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = .45f)
                                        else -> Color.Transparent
                                    }
                                    val dayTextColor = when {
                                        isTemporary || isToday || isSelected -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                    val cellInteraction = remember(date) { MutableInteractionSource() }
                                    val cellPressed by cellInteraction.collectIsPressedAsState()
                                    val cellScale by animateFloatAsState(
                                        targetValue = if (cellPressed) .94f else 1f,
                                        animationSpec = spring(dampingRatio = .55f, stiffness = 700f),
                                        label = "calendar-cell-press"
                                    )
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer { scaleX = cellScale; scaleY = cellScale }
                                            .clip(cellShape)
                                            .background(cellFill)
                                            .border(1.dp, cellEdge, cellShape)
                                            .semantics(mergeDescendants = true) {
                                                contentDescription = dateAccessibilityLabel
                                                this.selected = isSelected
                                            }
                                            .clickable(
                                                interactionSource = cellInteraction,
                                                indication = null,
                                                onClickLabel = dateAccessibilityLabel,
                                                role = Role.Button
                                            ) { selected = date }
                                            .padding(vertical = 3.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            day.toString(),
                                            fontSize = 15.sp,
                                            lineHeight = 17.sp,
                                            fontWeight = if (isToday || isSelected || isTemporary) FontWeight.Bold else FontWeight.Medium,
                                            color = dayTextColor
                                        )
                                        Row(
                                            Modifier.height(7.dp).padding(top=2.dp),
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (events.isNotEmpty()) Box(Modifier.size(4.dp).background(if (isToday || isTemporary) Color.White else Color(0xFFB88732), CircleShape))
                                            if (hasAppointment) Box(Modifier.size(4.dp).background(if (isToday || isTemporary) Color(0xFFE8D5FF) else Color(0xFF8A55B5), CircleShape))
                                            if (isTemporary && events.isEmpty() && appointments.none { it.targetDate == date }) Box(Modifier.size(4.dp).background(Color.White.copy(alpha=.9f),CircleShape))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            verticalAlignment=Alignment.CenterVertically,
            modifier=Modifier.fillMaxWidth().padding(top=9.dp,bottom=2.dp),
            horizontalArrangement=Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                Box(Modifier.size(7.dp).background(Forest,CircleShape))
                Text(if(am)"ዛሬ" else "Today",fontSize=10.sp,color=Muted)
            }
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                Box(Modifier.size(7.dp).background(Color(0xFFB88732),CircleShape))
                Text(if(am)"በዓል" else "Feast",fontSize=10.sp,color=Muted)
            }
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                Box(Modifier.size(7.dp).background(Color(0xFF8A55B5),CircleShape))
                Text(if(am)"ቀጠሮ" else "Appointment",fontSize=10.sp,color=Muted)
            }
        }
        if (temporaryMarks.isNotEmpty()) {
            Row(verticalAlignment=Alignment.CenterVertically,modifier=Modifier.fillMaxWidth()) {
                Box(Modifier.size(9.dp).background(Color(0xFF8A55B5),RoundedCornerShape(3.dp)))
                Text(if(am) " ጊዜያዊ ምልክት" else " Temporary mark",fontSize=10.sp,color=Muted,fontWeight=FontWeight.SemiBold)
            }
        }
        val monthEvents = (1..EtDate.monthLength(visibleMonth.year,visibleMonth.month)).flatMap { day ->
            calendarEvents(EtDate(visibleMonth.year,visibleMonth.month,day)).map { day to it }
        }
        val monthAppointments = appointments.filter { appointment -> (1..EtDate.monthLength(visibleMonth.year, visibleMonth.month)).any { day -> AppointmentCalculator.occursOnDate(appointment, EtDate(visibleMonth.year, visibleMonth.month, day)) } }
        if(monthEvents.isNotEmpty()) {
            Text(
                if(am)"በዚህ ወር የሚከበሩ በዓላት" else "FEASTS THIS MONTH",
                fontWeight=FontWeight.Bold,fontSize=11.sp,color=Muted,
                letterSpacing=.7.sp,modifier=Modifier.padding(top=12.dp,bottom=6.dp)
            )
            ContentSection(Modifier.fillMaxWidth(),RoundedCornerShape(20.dp),dark=MaterialTheme.colorScheme.background.red < .1f) {
                Column(Modifier.fillMaxWidth().padding(horizontal=13.dp,vertical=5.dp)) {
                    monthEvents.forEachIndexed { index, pair ->
                        val (day,event)=pair
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp))
                                .clickable { selected=EtDate(visibleMonth.year,visibleMonth.month,day) }
                                .padding(vertical=9.dp,horizontal=3.dp),
                            verticalAlignment=Alignment.CenterVertically,
                            horizontalArrangement=Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                Modifier.size(34.dp).clip(RoundedCornerShape(11.dp))
                                    .background(Color(0xFFB88732).copy(alpha=.13f)),
                                contentAlignment=Alignment.Center
                            ) {
                                Text(day.toString(),fontSize=13.sp,fontWeight=FontWeight.Bold,color=Color(0xFFB88732))
                            }
                            Text(if(am)event.titleAm else event.titleEn,fontSize=13.sp,fontWeight=FontWeight.Medium,color=MaterialTheme.colorScheme.onSurface,modifier=Modifier.weight(1f))
                            Icon(Icons.Default.ChevronRight,null,tint=Muted,modifier=Modifier.size(17.dp))
                        }
                        if(index != monthEvents.lastIndex) HorizontalDivider(color=MaterialTheme.colorScheme.outline.copy(alpha=.14f))
                    }
                }
            }
        }
        if(monthAppointments.isNotEmpty()) {
            Text(
                if(am)"በዚህ ወር ቀጠሮዎች" else "APPOINTMENTS THIS MONTH",
                fontWeight=FontWeight.Bold,fontSize=11.sp,color=Muted,
                letterSpacing=.7.sp,modifier=Modifier.padding(top=12.dp,bottom=6.dp)
            )
            ContentSection(Modifier.fillMaxWidth(),RoundedCornerShape(20.dp),dark=MaterialTheme.colorScheme.background.red < .1f) {
                Column(Modifier.fillMaxWidth().padding(horizontal=13.dp,vertical=5.dp)) {
                    monthAppointments.sortedBy { it.targetMillis }.forEachIndexed { index, appointment ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp))
                                .clickable { selected=appointment.targetDate }
                                .padding(vertical=9.dp,horizontal=3.dp),
                            verticalAlignment=Alignment.CenterVertically,
                            horizontalArrangement=Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                Modifier.size(34.dp).clip(RoundedCornerShape(11.dp))
                                    .background(Color(0xFF8A55B5).copy(alpha=.13f)),
                                contentAlignment=Alignment.Center
                            ) {
                                Text(appointment.targetDate.day.toString(),fontSize=13.sp,fontWeight=FontWeight.Bold,color=Color(0xFF8A55B5))
                            }
                            Text(appointment.title,fontSize=13.sp,fontWeight=FontWeight.Medium,color=MaterialTheme.colorScheme.onSurface,modifier=Modifier.weight(1f))
                            Icon(Icons.Default.ChevronRight,null,tint=Muted,modifier=Modifier.size(17.dp))
                        }
                        if(index != monthAppointments.lastIndex) HorizontalDivider(color=MaterialTheme.colorScheme.outline.copy(alpha=.14f))
                    }
                }
            }
        }
    }

    selected?.let { date ->
        val events = calendarEvents(date)
        val dayAppointments = appointments.filter { AppointmentCalculator.occursOnDate(it, date) }
        val isTemporarilyMarked = date in temporaryMarks
        AlertDialog(
            onDismissRequest = { selected = null },
            containerColor = if (MaterialTheme.colorScheme.background.red < .1f) Color(0xFF20232C).copy(alpha = .98f) else Color(0xFFF5FBF7).copy(alpha = .98f),
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            title={
                Column(verticalArrangement=Arrangement.spacedBy(3.dp)) {
                    Text(EtCalendar.format(date,lang),fontWeight=FontWeight.Bold,fontSize=21.sp)
                    Text(if(am) "የተመረጠ ቀን" else "SELECTED DATE",fontSize=10.sp,color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.Bold,letterSpacing=.8.sp)
                }
            },
            text={Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Text(
                    SimpleDateFormat("EEEE, d MMMM yyyy",Locale.getDefault()).format(EtCalendar.to(date)),
                    color=Muted,fontSize=13.sp,fontWeight=FontWeight.Medium
                )
                if(events.isEmpty() && dayAppointments.isEmpty() && !isTemporarilyMarked) Text(if(am)"በዚህ ቀን ቋሚ በዓል ወይም ቀጠሮ አልተመዘገበም።" else "No holiday or appointment is saved for this date.",fontSize=13.sp)
                if (isTemporarilyMarked) {
                    Text(if(am) "ይህ ቀን ለጊዜው ምልክት ተደርጎበታል።" else "This date is temporarily marked. It will clear when the app restarts.",fontSize=13.sp,color=Color(0xFF8A55B5),fontWeight=FontWeight.SemiBold)
                    TextButton(onClick={onTemporaryMarksChange(temporaryMarks - date)}) {
                        Text(if(am) "ጊዜያዊ ምልክቱን አጥፋ" else "Clear temporary mark")
                    }
                } else {
                    TextButton(onClick={onTemporaryMarksChange(temporaryMarks + date)}) {
                        Text(if(am) "ይህን ቀን ለጊዜው ምልክት አድርግ" else "Mark this date temporarily")
                    }
                }
                events.forEach { event ->
                    ContentSection(
                        modifier=Modifier.fillMaxWidth(),
                        shape=RoundedCornerShape(16.dp),
                        dark=MaterialTheme.colorScheme.background.red < .1f
                    ) {
                        Column(Modifier.fillMaxWidth().padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                            Text(if(am)event.titleAm else event.titleEn,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.onSurface,fontSize=14.sp)
                            Text(if(am)event.detailAm else event.detailEn,fontSize=12.sp,lineHeight=17.sp)
                            Text(event.category.uppercase(),fontSize=9.sp,color=MaterialTheme.colorScheme.secondary,fontWeight=FontWeight.Bold,letterSpacing=.7.sp)
                        }
                    }
                }
                dayAppointments.forEach { appointment ->
                    HorizontalDivider()
                    Text(appointment.title,fontWeight=FontWeight.Bold,color=Color(0xFF8A55B5))
                    Text(if (appointment.completed) { if (am) "ተጠናቋል" else "Completed" } else { if (am) "ንቁ" else "Active" }, fontSize = 11.sp, color = if (appointment.completed) Muted else MaterialTheme.colorScheme.primary)
                    val appointmentTimeLabel = appointment.timeMinutes?.let { "%02d:%02d".format(it / 60, it % 60) } ?: if (am) "ቀኑን ሙሉ" else "All day"
                    Text("${appointmentTimeLabel} • ${appointment.durationMinutes} min", fontSize = 12.sp, color = Muted)
                    if (appointment.recurrenceIntervalWeeks > 0) Text(if (am) "በየ${appointment.recurrenceIntervalWeeks} ሳምንቱ ይደገማል" else "Repeats every ${appointment.recurrenceIntervalWeeks} week(s)", fontSize = 12.sp, color = Muted)
                    Text(if(am) "ከ${appointment.weeks} ሳምንት በኋላ" else "After ${appointment.weeks} week(s)",fontSize=12.sp,color=Muted)
                    appointment.weekday?.let { weekday ->
                        Text(if(am) "የሳምንቱ ቀን: ${EtCalendar.daysAm[weekday-1]}" else "Weekday: ${EtCalendar.daysEn[weekday-1]}",fontSize=12.sp,color=Muted)
                    }
                    TextButton(onClick = {
                        val zone = java.util.TimeZone.getTimeZone("Africa/Addis_Ababa")
                        val start = Calendar.getInstance(zone).apply {
                            time = EtCalendar.to(appointment.targetDate)
                            val minutes = appointment.timeMinutes
                            set(Calendar.HOUR_OF_DAY, if (minutes == null) 0 else minutes / 60)
                            set(Calendar.MINUTE, if (minutes == null) 0 else minutes % 60)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        val end = (start.clone() as Calendar).apply {
                            if (appointment.timeMinutes == null) add(Calendar.DAY_OF_MONTH, 1)
                            else add(Calendar.MINUTE, appointment.durationMinutes)
                        }
                        val insert = Intent(Intent.ACTION_INSERT).setData(CalendarContract.Events.CONTENT_URI)
                            .putExtra(CalendarContract.Events.TITLE, appointment.title)
                            .putExtra(CalendarContract.Events.DTSTART, start.timeInMillis)
                            .putExtra(CalendarContract.Events.DTEND, end.timeInMillis)
                            .putExtra(CalendarContract.Events.ALL_DAY, appointment.timeMinutes == null)
                            .putExtra(CalendarContract.Events.EVENT_TIMEZONE, "Africa/Addis_Ababa")
                        if (appointment.recurrenceIntervalWeeks > 0) {
                            insert.putExtra(CalendarContract.Events.RRULE, "FREQ=WEEKLY;INTERVAL=${appointment.recurrenceIntervalWeeks}")
                        }
                        context.startActivity(insert)
                    }) { Text(if (am) "ወደ ስልኩ ቀን መቁጠሪያ ጨምር" else "Add to device calendar") }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            appointmentScope.launch {
                                appointmentRepository.setCompleted(appointment.id, !appointment.completed)
                                if (!appointment.completed) AppointmentReminders.cancel(context, appointment.id)
                                else AppointmentReminders.schedule(context, appointment.copy(completed = false))
                            }
                        }) { Text(if (appointment.completed) { if (am) "እንደገና ክፈት" else "Reopen" } else { if (am) "ጨርሷል" else "Complete" }) }
                        TextButton(onClick = {
                            plannerReference = EtCalendar.from(Date(appointment.referenceMillis))
                            editingAppointment = appointment
                            showAppointmentPlanner = true
                            selected = null
                        }) { Text(if (am) "አስተካክል" else "Edit") }
                        TextButton(onClick={
                            appointmentScope.launch {
                                appointmentRepository.delete(appointment.id)
                                AppointmentReminders.cancel(context, appointment.id)
                            }
                        }) { Text(if(am)"ቀጠሮውን ሰርዝ" else "Delete",color=MaterialTheme.colorScheme.error) }
                    }
                }
                if (isTemporarilyMarked || dayAppointments.isNotEmpty()) {
                    TextButton(onClick = {
                        val cardItems = if (dayAppointments.isNotEmpty()) dayAppointments else listOf(
                            PlannedAppointment(
                                id = "temporary-" + date.year + "-" + date.month + "-" + date.day,
                                title = "",
                                referenceMillis = EtCalendar.to(date).time,
                                weeks = 0,
                                weekday = null,
                                targetMillis = EtCalendar.to(date).time
                            )
                        )
                        createCard(cardItems)
                    }) { Text(if(am) "የቀን ካርድ ፍጠር" else "Create date card") }
                }
                TextButton(onClick={plannerReference=date;showAppointmentPlanner=true;selected=null}) {
                    Text(if(am)"ከዚህ ቀን ቀጠሮ ያቅዱ" else "Plan an appointment from this date")
                }
                TextButton(onClick = {
                    val zone = java.util.TimeZone.getTimeZone("Africa/Addis_Ababa")
                    val startCalendar = Calendar.getInstance(zone).apply {
                        time = EtCalendar.to(date)
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    val endCalendar = (startCalendar.clone() as Calendar).apply {
                        add(Calendar.DAY_OF_MONTH, 1)
                    }
                    val eventTitle = events.firstOrNull()?.let { if(am) it.titleAm else it.titleEn }
                        ?: "Etqen • ${EtCalendar.format(date,lang)}"
                    val description = buildString {
                        append("Ethiopian date: ${EtCalendar.format(date,lang)}")
                        events.forEach { event ->
                            append("\n\n")
                            append(if(am) event.detailAm else event.detailEn)
                        }
                    }
                    val insert = Intent(Intent.ACTION_INSERT).setData(CalendarContract.Events.CONTENT_URI)
                        .putExtra(CalendarContract.Events.TITLE, eventTitle)
                        .putExtra(CalendarContract.Events.DESCRIPTION, description)
                        .putExtra(CalendarContract.Events.DTSTART, startCalendar.timeInMillis)
                        .putExtra(CalendarContract.Events.DTEND, endCalendar.timeInMillis)
                        .putExtra(CalendarContract.Events.ALL_DAY, true)
                        .putExtra(CalendarContract.Events.EVENT_TIMEZONE, "Africa/Addis_Ababa")
                    context.startActivity(insert)
                }) {
                    Text(if(am) "ወደ ስልኩ ቀን መቁጠሪያ ጨምር" else "Add to device calendar")
                }
            }},
            confirmButton={TextButton(onClick={selected=null}){Text(if(am)"ዝጋ" else "Close")}},
            dismissButton={TextButton(onClick={
                val gregorian=SimpleDateFormat("EEEE, d MMMM yyyy",Locale.getDefault()).format(EtCalendar.to(date))
                val payload="Etqen • " + EtCalendar.format(date,lang) + "\n" + gregorian
                val send=android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT,payload)
                context.startActivity(android.content.Intent.createChooser(send,if(am)"ቀኑን አጋራ" else "Share date"))
            }){Text(if(am)"አጋራ" else "Share")}}
        )
    }
    cardToShare?.let { uri ->
        AlertDialog(
            onDismissRequest = { cardToShare = null },
            title = { Text(if (am) "ካርዱ ተቀምጧል" else "Card saved to your phone") },
            text = { Text(if (am) "ምስሉን በGallery ውስጥ Pictures/Etqen ይመልከቱ። ከፈለጉ አሁን ማጋራት ይችላሉ።" else "The PNG is saved in Pictures/Etqen and is available in your phone gallery. You can share it now if you wish.") },
            confirmButton = {
                TextButton(onClick = {
                    try { AppointmentCardExporter.shareCard(context, uri, lang) }
                    catch (error: Exception) { Toast.makeText(context, error.message ?: "Could not share card", Toast.LENGTH_LONG).show() }
                    cardToShare = null
                }) { Text(if (am) "አጋራ" else "Share") }
            },
            dismissButton = {
                TextButton(onClick = { cardToShare = null }) { Text(if (am) "ጨርስ" else "Done") }
            }
        )
    }
    if(showAppointmentPlanner) {
        AppointmentPlannerDialog(
            lang=lang,
            initialReferenceDate=plannerReference,
            initialAppointment=editingAppointment,
            onDismiss={showAppointmentPlanner=false; editingAppointment=null},
            onTemporaryMark={date ->
                onTemporaryMarksChange(temporaryMarks + date)
                showAppointmentPlanner=false
            },
            onCardSaved={uri ->
                cardToShare=uri
                showAppointmentPlanner=false
            },
            onSaved={ appointment ->
                appointmentScope.launch {
                    appointmentRepository.save(appointment)
                    AppointmentReminders.schedule(context, appointment)
                    if (appointment.reminderMinutesBefore != null && Build.VERSION.SDK_INT >= 33 &&
                        context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
                    ) {
                        appointmentNotificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    }
                    showAppointmentPlanner=false
                    editingAppointment=null
                }
            }
        )
    }
}

