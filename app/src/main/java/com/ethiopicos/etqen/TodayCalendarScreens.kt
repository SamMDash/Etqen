package com.ethiopicos.etqen

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.CalendarContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ethiopicos.etqen.core.calendar.CalendarObservances
import com.ethiopicos.etqen.core.calendar.EtCalendar
import com.ethiopicos.etqen.core.calendar.EtDate
import com.ethiopicos.etqen.core.localization.Lang
import com.ethiopicos.etqen.data.appointment.AppointmentRepository
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Date

@Composable
internal fun Today(
    lang: Lang,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(top = 104.dp, bottom = 112.dp),
    refreshToken: Int = 0,
    onOpenCalendar: () -> Unit = {},
    onOpenConverter: () -> Unit = {}
) {
    val et = remember(refreshToken) { EtCalendar.today() }
    val greg = remember(refreshToken) { EtCalendar.formatGregorianLong(Date()) }
    val todayEvents = remember(et) { CalendarObservances.events(et) }
    val nextObservance = remember(et) { CalendarObservances.nextObservance(et) }
    val totalDaysInYear = remember(et.year) { EtDate.daysInYear(et.year) }
    val dayOfYear = remember(et) { et.dayOfYear() }
    val yearProgress = (dayOfYear.toFloat() / totalDaysInYear.toFloat()).coerceIn(0f, 1f)
    val dark = LocalIsDarkTheme.current
    val am = lang == Lang.AM
    val ctx = LocalContext.current

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(
                start = 18.dp,
                end = 18.dp,
                top = contentPadding.calculateTopPadding(),
                bottom = contentPadding.calculateBottomPadding()
            ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero dual-calendar card
        ContentSection(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(30.dp),
            dark = dark
        ) {
            Column(
                Modifier.fillMaxWidth().padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        lang.pick("ዛሬ በኢትዮጵያ ቀን አቆጣጠር", "TODAY IN THE ETHIOPIAN CALENDAR"),
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.15.sp
                    )
                    Text(
                        lang.pick("ከመስመር ውጭ", "OFFLINE"),
                        color = Muted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp
                    )
                }
                Text(
                    EtCalendar.format(et, lang),
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 31.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 38.sp
                )
                Text(greg, color = Muted, fontSize = 14.sp)
                if (todayEvents.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    todayEvents.forEach { event ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                Modifier
                                    .size(8.dp)
                                    .background(EtqenPalette.feastGold, CircleShape)
                            )
                            Text(
                                event.title(lang),
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(
                            lang.pick("ዓመተ ምሕረት", "ETHIOPIAN YEAR"),
                            color = MaterialTheme.colorScheme.secondary,
                            fontSize = 10.sp,
                            letterSpacing = 0.6.sp
                        )
                        Text(
                            et.year.toString(),
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 25.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            lang.pick("ወር", "MONTH"),
                            color = MaterialTheme.colorScheme.secondary,
                            fontSize = 10.sp,
                            letterSpacing = 0.6.sp
                        )
                        Text(
                            EtCalendar.month(et, lang),
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Quick glance + year progress
        Text(
            lang.pick("ፈጣን መረጃ", "QUICK GLANCE"),
            color = Muted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.7.sp
        )
        ContentSection(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            dark = dark
        ) {
            Column(
                Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            lang.pick("የወሩ ቀን", "DAY OF MONTH"),
                            color = Muted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.55.sp
                        )
                        Text(
                            et.day.toString(),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Box(
                        Modifier
                            .width(1.dp)
                            .height(36.dp)
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            lang.pick("ወር", "MONTH INDEX"),
                            color = Muted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.55.sp
                        )
                        Text(
                            "${et.month} / 13",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Box(
                        Modifier
                            .width(1.dp)
                            .height(36.dp)
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            lang.pick("የዓመቱ ቀን", "DAY OF YEAR"),
                            color = Muted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.55.sp
                        )
                        Text(
                            "$dayOfYear",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            lang.pick("የዓመቱ ሂደት", "Year progress"),
                            color = Muted,
                            fontSize = 11.sp
                        )
                        Text(
                            "${(yearProgress * 100).toInt()}% • ${totalDaysInYear - dayOfYear} " +
                                lang.pick("ቀናት ቀርተዋል", "days left"),
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { yearProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                    )
                }
            }
        }

        // Next observance countdown
        nextObservance?.let { upcoming ->
            Text(
                lang.pick("ቀጣይ በዓል / ጾም", "NEXT OBSERVANCE"),
                color = Muted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp
            )
            ContentSection(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onOpenCalendar),
                shape = RoundedCornerShape(24.dp),
                dark = dark
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(EtqenPalette.feastGold.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.EventAvailable,
                            contentDescription = null,
                            tint = EtqenPalette.feastGold
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            upcoming.event.title(lang),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            EtCalendar.format(upcoming.date, lang),
                            fontSize = 12.sp,
                            color = Muted
                        )
                    }
                    Text(
                        when (upcoming.daysUntil) {
                            0 -> lang.pick("ዛሬ", "Today")
                            1 -> lang.pick("ነገ", "Tomorrow")
                            else -> lang.pick("ከ${upcoming.daysUntil} ቀን", "${upcoming.daysUntil}d")
                        },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = EtqenPalette.feastGold
                    )
                }
            }
        }

        // Quick actions row
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TextButton(
                onClick = onOpenCalendar,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .liquidGlassControl(dark, RoundedCornerShape(18.dp))
            ) {
                Icon(Icons.Default.CalendarMonth, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(lang.pick("ቀን መቁጠሪያ", "Calendar"), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
            TextButton(
                onClick = onOpenConverter,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .liquidGlassControl(dark, RoundedCornerShape(18.dp))
            ) {
                Icon(Icons.Default.SwapHoriz, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(lang.pick("ቀን ቀይር", "Convert"), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
        }

        // Share today's date
        ContentSection(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            dark = dark
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        lang.pick("ቀኑን አጋራ", "Share today's date"),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    Text(
                        lang.pick("ሁለቱንም ቀኖች አጋራ", "Share both Ethiopian and Gregorian dates"),
                        color = Muted,
                        fontSize = 12.sp
                    )
                }
                IconButton(
                    modifier = Modifier
                        .size(44.dp)
                        .liquidGlassControl(dark, CircleShape),
                    onClick = {
                        val text = "Etqen • ${EtCalendar.format(et, lang)}\n$greg"
                        ctx.startActivity(
                            Intent.createChooser(
                                Intent(Intent.ACTION_SEND)
                                    .setType("text/plain")
                                    .putExtra(Intent.EXTRA_TEXT, text),
                                if (am) "ቀኑን አጋራ" else "Share date"
                            )
                        )
                    }
                ) {
                    Icon(Icons.Default.Share, lang.pick("ቀኑን አጋራ", "Share date"))
                }
            }
        }
    }
}

internal const val CALENDAR_INITIAL_PAGE = 1000

internal fun monthAtOffset(start: EtDate, offset: Int): EtDate {
    val absolute = start.year * 13 + start.month - 1 + offset
    return EtDate(Math.floorDiv(absolute, 13), Math.floorMod(absolute, 13) + 1, 1)
}

@Composable
internal fun CalendarPage(
    lang: Lang,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(top = 104.dp, bottom = 112.dp),
    refreshToken: Int = 0,
    temporaryMarks: Set<EtDate> = emptySet(),
    onTemporaryMarksChange: (Set<EtDate>) -> Unit = {}
) {
    val dark = LocalIsDarkTheme.current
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
    ) { /* Alarm is already scheduled; permission enables its notification when it fires. */ }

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
            Toast.makeText(
                context,
                lang.pick("ካርዱ በPictures/Etqen ተቀምጧል", "Card saved to Pictures/Etqen"),
                Toast.LENGTH_LONG
            ).show()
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
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding(),
                bottom = contentPadding.calculateBottomPadding()
            ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (upcomingAppointments.isNotEmpty()) {
            Text(
                lang.pick("ቀጣይ ቀጠሮዎች", "UPCOMING APPOINTMENTS"),
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = Muted,
                letterSpacing = 0.7.sp
            )
            ContentSection(Modifier.fillMaxWidth(), RoundedCornerShape(22.dp), dark = dark) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)) {
                    upcomingAppointments.forEachIndexed { index, pair ->
                        val (appointment, occurrenceMillis) = pair
                        val occurrenceDate = EtCalendar.from(Date(occurrenceMillis))
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(appointment.title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
                                val timeLabel = appointment.timeMinutes?.let { "%02d:%02d".format(it / 60, it % 60) }
                                    ?: lang.pick("ቀኑን ሙሉ", "All day")
                                Text(EtCalendar.format(occurrenceDate, lang) + " • " + timeLabel, fontSize = 11.sp, color = Muted)
                                val eventInstant = Calendar.getInstance(EtCalendar.addisZone()).apply {
                                    timeInMillis = occurrenceMillis
                                    val minutes = appointment.timeMinutes
                                    set(Calendar.HOUR_OF_DAY, if (minutes == null) 8 else minutes / 60)
                                    set(Calendar.MINUTE, if (minutes == null) 0 else minutes % 60)
                                    set(Calendar.SECOND, 0)
                                    set(Calendar.MILLISECOND, 0)
                                }.timeInMillis
                                if (eventInstant < System.currentTimeMillis()) {
                                    Text(
                                        lang.pick("ከጊዜው ያለፈ", "Overdue"),
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                if (appointment.recurrenceIntervalWeeks > 0) {
                                    Text(
                                        lang.pick(
                                            "በየ${appointment.recurrenceIntervalWeeks} ሳምንቱ",
                                            "Repeats every ${appointment.recurrenceIntervalWeeks} week(s)"
                                        ),
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            TextButton(
                                onClick = {
                                    appointmentScope.launch {
                                        appointmentRepository.setCompleted(appointment.id, true)
                                        AppointmentReminders.cancel(context, appointment.id)
                                    }
                                },
                                modifier = Modifier.liquidGlassControl(dark, RoundedCornerShape(12.dp))
                            ) { Text(lang.pick("ጨርሷል", "Done"), fontSize = 11.sp) }
                        }
                        if (index != upcomingAppointments.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                        }
                    }
                }
            }
        }

        // Month navigation header
        ContentSection(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(26.dp), dark = dark) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                IconButton(
                    onClick = { scope.launch { pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0)) } },
                    modifier = Modifier.size(44.dp).clip(CircleShape).liquidGlassControl(dark, CircleShape)
                ) {
                    Icon(Icons.Default.ChevronLeft, lang.pick("ያለፈው ወር", "Previous month"))
                }
                Column(
                    Modifier
                        .weight(1f)
                        .clickable(role = Role.Button) {
                            scope.launch { pagerState.animateScrollToPage(CALENDAR_INITIAL_PAGE) }
                        }
                        .padding(vertical = 3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(EtCalendar.month(visibleMonth, lang), fontSize = 21.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.35).sp)
                    Text(
                        visibleMonth.year.toString() + lang.pick(" ዓ.ም.", " E.C."),
                        color = Muted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                IconButton(
                    onClick = { scope.launch { pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(2000)) } },
                    modifier = Modifier.size(44.dp).clip(CircleShape).liquidGlassControl(dark, CircleShape)
                ) {
                    Icon(Icons.Default.ChevronRight, lang.pick("ቀጣይ ወር", "Next month"))
                }
            }
        }

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = {
                    scope.launch { pagerState.animateScrollToPage(CALENDAR_INITIAL_PAGE) }
                    selected = today
                },
                modifier = Modifier.weight(1f).liquidGlassControl(dark, RoundedCornerShape(18.dp))
            ) { Text(lang.pick("ዛሬ", "Today"), fontWeight = FontWeight.SemiBold) }
            FilledTonalButton(
                onClick = {
                    editingAppointment = null
                    plannerReference = selected ?: today
                    showAppointmentPlanner = true
                },
                modifier = Modifier.weight(1f).liquidGlassControl(dark, RoundedCornerShape(18.dp)),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(lang.pick("ቀጠሮ ያቅዱ", "Plan"), fontSize = 12.sp)
            }
            if (appointments.isNotEmpty()) {
                TextButton(
                    onClick = { createCard(appointments) },
                    modifier = Modifier.liquidGlassControl(dark, RoundedCornerShape(18.dp)),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Text(lang.pick("የቀጠሮ ካርድ", "Schedule"), fontSize = 11.sp)
                }
            }
        }

        // Glass month grid
        ContentSection(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(26.dp), dark = dark) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth().height(332.dp).padding(horizontal = 6.dp, vertical = 8.dp),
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
                val pageMotion = (1f - kotlin.math.abs(pageOffset) * 0.045f).coerceIn(0.94f, 1f)
                val pageFade = (1f - kotlin.math.abs(pageOffset) * 0.12f).coerceIn(0.82f, 1f)
                val shownYear = pageMonth.year
                val shownMonth = pageMonth.month
                val monthDays = EtDate.monthLength(shownYear, shownMonth)
                val firstWeekday = EtCalendar.firstDay(shownYear, shownMonth)
                val cellCount = ((firstWeekday + monthDays + 6) / 7) * 7
                val weekHeight = 46.dp

                Column(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { scaleX = pageMotion; scaleY = pageMotion; alpha = pageFade },
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        Modifier.fillMaxWidth().height(30.dp).padding(bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        (if (am) EtCalendar.daysAm else EtCalendar.daysEn).forEach { weekday ->
                            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                Text(
                                    weekday,
                                    textAlign = TextAlign.Center,
                                    fontSize = 10.sp,
                                    letterSpacing = 0.15.sp,
                                    color = Muted,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
                    (0 until cellCount step 7).forEach { rowStart ->
                        Row(Modifier.fillMaxWidth().height(weekHeight)) {
                            (rowStart until rowStart + 7).forEach { index ->
                                val day = index - firstWeekday + 1
                                Box(Modifier.weight(1f).fillMaxHeight().padding(2.dp), contentAlignment = Alignment.Center) {
                                    if (day in 1..monthDays) {
                                        val date = EtDate(shownYear, shownMonth, day)
                                        val isToday = date == today
                                        val isSelected = selected == date
                                        val isTemporary = date in temporaryMarks
                                        val events = calendarEvents(date)
                                        val hasAppointment = appointments.any { AppointmentCalculator.occursOnDate(it, date) }
                                        val dateAccessibilityLabel = buildString {
                                            append(EtCalendar.format(date, lang))
                                            if (isToday) append(lang.pick(", ዛሬ", ", Today"))
                                            if (isSelected) append(lang.pick(", ተመርጧል", ", selected"))
                                            if (events.isNotEmpty()) append(lang.pick(", በዓል አለ", ", observance"))
                                            if (hasAppointment) append(lang.pick(", ቀጠሮ አለ", ", appointment"))
                                        }
                                        val cellShape = CircleShape
                                        val cellFill by animateColorAsState(
                                            targetValue = when {
                                                isTemporary -> EtqenPalette.appointmentViolet.copy(alpha = 0.22f)
                                                isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                                isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.11f)
                                                else -> Color.Transparent
                                            },
                                            animationSpec = spring(dampingRatio = 0.78f, stiffness = 500f),
                                            label = "calendar-day-fill"
                                        )
                                        val cellEdge = when {
                                            isTemporary -> EtqenPalette.appointmentViolet.copy(alpha = 0.75f)
                                            isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
                                            isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                            else -> Color.Transparent
                                        }
                                        val dayTextColor = when {
                                            isTemporary || isToday || isSelected -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                        val cellInteraction = remember(date) { MutableInteractionSource() }
                                        val cellPressed by cellInteraction.collectIsPressedAsState()
                                        val cellScale by animateFloatAsState(
                                            targetValue = if (cellPressed) 0.92f else 1f,
                                            animationSpec = spring(dampingRatio = 0.55f, stiffness = 700f),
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
                                                Modifier.height(7.dp).padding(top = 2.dp),
                                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (events.isNotEmpty()) {
                                                    Box(Modifier.size(4.dp).background(EtqenPalette.feastGold, CircleShape))
                                                }
                                                if (hasAppointment) {
                                                    Box(Modifier.size(4.dp).background(EtqenPalette.appointmentViolet, CircleShape))
                                                }
                                                if (isTemporary && events.isEmpty() && !hasAppointment) {
                                                    Box(Modifier.size(4.dp).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f), CircleShape))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Legend
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LegendDot(MaterialTheme.colorScheme.primary, lang.pick("ዛሬ", "Today"))
            LegendDot(EtqenPalette.feastGold, lang.pick("በዓል", "Feast"))
            LegendDot(EtqenPalette.appointmentViolet, lang.pick("ቀጠሮ", "Appointment"))
            if (temporaryMarks.isNotEmpty()) {
                LegendDot(EtqenPalette.appointmentViolet.copy(alpha = 0.6f), lang.pick("ጊዜያዊ", "Temp"))
            }
        }

        val monthDays = EtDate.monthLength(visibleMonth.year, visibleMonth.month)
        val monthEvents = (1..monthDays).flatMap { day ->
            calendarEvents(EtDate(visibleMonth.year, visibleMonth.month, day)).map { day to it }
        }
        val monthAppointments = appointments.filter { appointment ->
            (1..monthDays).any { day ->
                AppointmentCalculator.occursOnDate(appointment, EtDate(visibleMonth.year, visibleMonth.month, day))
            }
        }

        if (monthEvents.isNotEmpty()) {
            Text(
                lang.pick("በዚህ ወር የሚከበሩ በዓላት", "FEASTS THIS MONTH"),
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = Muted,
                letterSpacing = 0.7.sp,
                modifier = Modifier.padding(top = 6.dp)
            )
            ContentSection(Modifier.fillMaxWidth(), RoundedCornerShape(22.dp), dark = dark) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 6.dp)) {
                    monthEvents.forEachIndexed { index, pair ->
                        val (day, event) = pair
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(13.dp))
                                .clickable { selected = EtDate(visibleMonth.year, visibleMonth.month, day) }
                                .padding(vertical = 9.dp, horizontal = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(EtqenPalette.feastGold.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(day.toString(), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = EtqenPalette.feastGold)
                            }
                            Text(
                                event.title(lang),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Default.ChevronRight, null, tint = Muted, modifier = Modifier.size(17.dp))
                        }
                        if (index != monthEvents.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                        }
                    }
                }
            }
        }

        if (monthAppointments.isNotEmpty()) {
            Text(
                lang.pick("በዚህ ወር ቀጠሮዎች", "APPOINTMENTS THIS MONTH"),
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = Muted,
                letterSpacing = 0.7.sp,
                modifier = Modifier.padding(top = 6.dp)
            )
            ContentSection(Modifier.fillMaxWidth(), RoundedCornerShape(22.dp), dark = dark) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 6.dp)) {
                    monthAppointments.sortedBy { it.targetMillis }.forEachIndexed { index, appointment ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(13.dp))
                                .clickable { selected = appointment.targetDate }
                                .padding(vertical = 9.dp, horizontal = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(EtqenPalette.appointmentViolet.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    appointment.targetDate.day.toString(),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = EtqenPalette.appointmentViolet
                                )
                            }
                            Text(
                                appointment.title,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Default.ChevronRight, null, tint = Muted, modifier = Modifier.size(17.dp))
                        }
                        if (index != monthAppointments.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                        }
                    }
                }
            }
        }
    }

    selected?.let { date ->
        val events = calendarEvents(date)
        val dayAppointments = appointments.filter { AppointmentCalculator.occursOnDate(it, date) }
        val isTemporarilyMarked = date in temporaryMarks
        val gregorian = EtCalendar.formatGregorianLong(EtCalendar.to(date))

        LiquidGlassDialog(onDismissRequest = { selected = null }) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(EtCalendar.format(date, lang), fontWeight = FontWeight.Bold, fontSize = 22.sp)
                    Text(
                        lang.pick("የተመረጠ ቀን", "SELECTED DATE"),
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Text(gregorian, color = Muted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }

                if (events.isEmpty() && dayAppointments.isEmpty() && !isTemporarilyMarked) {
                    Text(
                        lang.pick("በዚህ ቀን ቋሚ በዓል ወይም ቀጠሮ አልተመዘገበም።", "No holiday or appointment is saved for this date."),
                        fontSize = 13.sp
                    )
                }

                if (isTemporarilyMarked) {
                    Text(
                        lang.pick(
                            "ይህ ቀን ለጊዜው ምልክት ተደርጎበታል።",
                            "This date is temporarily marked. It will clear when the app restarts."
                        ),
                        fontSize = 12.sp,
                        color = EtqenPalette.appointmentViolet,
                        fontWeight = FontWeight.SemiBold
                    )
                    TextButton(onClick = { onTemporaryMarksChange(temporaryMarks - date) }) {
                        Text(lang.pick("ጊዜያዊ ምልክቱን አጥፋ", "Clear temporary mark"))
                    }
                } else {
                    TextButton(onClick = { onTemporaryMarksChange(temporaryMarks + date) }) {
                        Text(lang.pick("ይህን ቀን ለጊዜው ምልክት አድርግ", "Mark this date temporarily"))
                    }
                }

                events.forEach { event ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(EtqenPalette.feastGold.copy(alpha = 0.10f))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(event.title(lang), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                        Text(event.detail(lang), fontSize = 12.sp, lineHeight = 17.sp)
                        Text(event.category.uppercase(), fontSize = 9.sp, color = EtqenPalette.feastGold, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
                    }
                }

                dayAppointments.forEach { appointment ->
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    Text(appointment.title, fontWeight = FontWeight.Bold, color = EtqenPalette.appointmentViolet)
                    Text(
                        if (appointment.completed) lang.pick("ተጠናቋል", "Completed") else lang.pick("ንቁ", "Active"),
                        fontSize = 11.sp,
                        color = if (appointment.completed) Muted else MaterialTheme.colorScheme.primary
                    )
                    val appointmentTimeLabel = appointment.timeMinutes?.let { "%02d:%02d".format(it / 60, it % 60) }
                        ?: lang.pick("ቀኑን ሙሉ", "All day")
                    Text("$appointmentTimeLabel • ${appointment.durationMinutes} min", fontSize = 12.sp, color = Muted)
                    if (appointment.recurrenceIntervalWeeks > 0) {
                        Text(
                            lang.pick(
                                "በየ${appointment.recurrenceIntervalWeeks} ሳምንቱ ይደገማል",
                                "Repeats every ${appointment.recurrenceIntervalWeeks} week(s)"
                            ),
                            fontSize = 12.sp,
                            color = Muted
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = {
                            appointmentScope.launch {
                                appointmentRepository.setCompleted(appointment.id, !appointment.completed)
                                if (!appointment.completed) AppointmentReminders.cancel(context, appointment.id)
                                else AppointmentReminders.schedule(context, appointment.copy(completed = false))
                            }
                        }) {
                            Text(
                                if (appointment.completed) lang.pick("እንደገና ክፈት", "Reopen")
                                else lang.pick("ጨርሷል", "Complete")
                            )
                        }
                        TextButton(onClick = {
                            plannerReference = EtCalendar.from(Date(appointment.referenceMillis))
                            editingAppointment = appointment
                            showAppointmentPlanner = true
                            selected = null
                        }) { Text(lang.pick("አስተካክል", "Edit")) }
                        TextButton(onClick = {
                            appointmentScope.launch {
                                appointmentRepository.delete(appointment.id)
                                AppointmentReminders.cancel(context, appointment.id)
                            }
                        }) { Text(lang.pick("ሰርዝ", "Delete"), color = MaterialTheme.colorScheme.error) }
                    }
                }

                if (isTemporarilyMarked || dayAppointments.isNotEmpty()) {
                    TextButton(onClick = {
                        val cardItems = if (dayAppointments.isNotEmpty()) dayAppointments else listOf(
                            PlannedAppointment(
                                id = "temporary-${date.year}-${date.month}-${date.day}",
                                title = "",
                                referenceMillis = EtCalendar.to(date).time,
                                weeks = 0,
                                weekday = null,
                                targetMillis = EtCalendar.to(date).time
                            )
                        )
                        createCard(cardItems)
                    }) { Text(lang.pick("የቀን ካርድ ፍጠር", "Create date card")) }
                }

                TextButton(onClick = {
                    editingAppointment = null
                    plannerReference = date
                    showAppointmentPlanner = true
                    selected = null
                }) { Text(lang.pick("ከዚህ ቀን ቀጠሮ ያቅዱ", "Plan an appointment from this date")) }

                TextButton(onClick = {
                    val startCalendar = Calendar.getInstance(EtCalendar.addisZone()).apply {
                        time = EtCalendar.to(date)
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    val endCalendar = (startCalendar.clone() as Calendar).apply {
                        add(Calendar.DAY_OF_MONTH, 1)
                    }
                    val eventTitle = events.firstOrNull()?.title(lang) ?: "Etqen • ${EtCalendar.format(date, lang)}"
                    val description = buildString {
                        append("Ethiopian date: ${EtCalendar.format(date, lang)}")
                        events.forEach { event ->
                            append("\n\n")
                            append(event.detail(lang))
                        }
                    }
                    val insert = Intent(Intent.ACTION_INSERT).setData(CalendarContract.Events.CONTENT_URI)
                        .putExtra(CalendarContract.Events.TITLE, eventTitle)
                        .putExtra(CalendarContract.Events.DESCRIPTION, description)
                        .putExtra(CalendarContract.Events.DTSTART, startCalendar.timeInMillis)
                        .putExtra(CalendarContract.Events.DTEND, endCalendar.timeInMillis)
                        .putExtra(CalendarContract.Events.ALL_DAY, true)
                        .putExtra(CalendarContract.Events.EVENT_TIMEZONE, EtCalendar.ADDIS_TIME_ZONE_ID)
                    context.startActivity(insert)
                }) { Text(lang.pick("ወደ ስልኩ ቀን መቁጠሪያ ጨምር", "Add to device calendar")) }

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = {
                        val payload = "Etqen • ${EtCalendar.format(date, lang)}\n$gregorian"
                        val send = Intent(Intent.ACTION_SEND)
                            .setType("text/plain")
                            .putExtra(Intent.EXTRA_TEXT, payload)
                        context.startActivity(Intent.createChooser(send, lang.pick("ቀኑን አጋራ", "Share date")))
                    }) {
                        Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(lang.pick("አጋራ", "Share"))
                    }
                    TextButton(onClick = { selected = null }) {
                        Text(lang.pick("ዝጋ", "Close"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    cardToShare?.let { uri ->
        LiquidGlassDialog(onDismissRequest = { cardToShare = null }) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    lang.pick("ካርዱ ተቀምጧል", "Card saved to your phone"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                Text(
                    lang.pick(
                        "ምስሉን በGallery ውስጥ Pictures/Etqen ይመልከቱ። ከፈለጉ አሁን ማጋራት ይችላሉ።",
                        "The PNG is saved in Pictures/Etqen and is available in your gallery. You can share it now."
                    ),
                    fontSize = 13.sp,
                    color = Muted
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { cardToShare = null }) { Text(lang.pick("ጨርስ", "Done")) }
                    TextButton(onClick = {
                        try {
                            AppointmentCardExporter.shareCard(context, uri, lang)
                        } catch (error: Exception) {
                            Toast.makeText(context, error.message ?: "Could not share card", Toast.LENGTH_LONG).show()
                        }
                        cardToShare = null
                    }) { Text(lang.pick("አጋራ", "Share"), fontWeight = FontWeight.Bold) }
                }
            }
        }
    }

    if (showAppointmentPlanner) {
        AppointmentPlannerDialog(
            lang = lang,
            initialReferenceDate = plannerReference,
            initialAppointment = editingAppointment,
            onDismiss = { showAppointmentPlanner = false; editingAppointment = null },
            onTemporaryMark = { date ->
                onTemporaryMarksChange(temporaryMarks + date)
                showAppointmentPlanner = false
            },
            onCardSaved = { uri ->
                cardToShare = uri
                showAppointmentPlanner = false
            },
            onSaved = { appointment ->
                appointmentScope.launch {
                    appointmentRepository.save(appointment)
                    AppointmentReminders.schedule(context, appointment)
                    if (appointment.reminderMinutesBefore != null && Build.VERSION.SDK_INT >= 33 &&
                        context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
                        android.content.pm.PackageManager.PERMISSION_GRANTED
                    ) {
                        appointmentNotificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    }
                    showAppointmentPlanner = false
                    editingAppointment = null
                }
            }
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(Modifier.size(7.dp).background(color, CircleShape))
        Text(label, fontSize = 10.sp, color = Muted)
    }
}
