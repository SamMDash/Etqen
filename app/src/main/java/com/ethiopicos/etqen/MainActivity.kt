package com.ethiopicos.etqen

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.icu.util.EthiopicCalendar
import android.icu.util.TimeZone
import android.icu.util.ULocale
import android.os.Bundle
import android.provider.CalendarContract
import android.view.View
import android.widget.Toast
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.ethiopicos.etqen.widget.WidgetAppearance
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val Forest = Color(0xFF43546F)
private val Mint = Color(0xFFE1E7F0)
private val Muted = Color(0xFF737B85)

private val LocalGlassHazeState = staticCompositionLocalOf<HazeState?> { null }
private val LocalGlassHazeStyle = staticCompositionLocalOf<HazeStyle?> { null }

@Composable
private fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(24.dp),
    dark: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val hazeState = LocalGlassHazeState.current
    val hazeStyle = LocalGlassHazeStyle.current
    val top = if (dark) Color(0xFF303642).copy(alpha = .48f) else Color.White.copy(alpha = .42f)
    val bottom = if (dark) Color(0xFF171B23).copy(alpha = .42f) else Color(0xFFE9EDF3).copy(alpha = .30f)
    val edge = if (dark) Color.White.copy(alpha = .24f) else Color.White.copy(alpha = .72f)
    val glassModifier = if (hazeState != null && hazeStyle != null) {
        modifier.clip(shape).hazeEffect(state = hazeState, style = hazeStyle)
    } else {
        modifier.clip(shape)
    }
    Column(
        glassModifier
            .background(Brush.linearGradient(listOf(top, bottom)))
            .border(BorderStroke(1.dp, Brush.linearGradient(listOf(edge, edge.copy(alpha = .28f)))), shape)
            .padding(1.dp),
        content = content
    )
}

data class EtDate(val year: Int, val month: Int, val day: Int) {
    init {
        require(year > 0 && month in 1..13 && day in 1..monthLength(year, month)) { "Invalid Ethiopian date" }
    }
    companion object {
        fun leap(year: Int) = Math.floorMod(year + 1, 4) == 0
        fun monthLength(year: Int, month: Int) = when (month) {
            in 1..12 -> 30
            13 -> if (leap(year)) 6 else 5
            else -> throw IllegalArgumentException("Month must be 1..13")
        }
    }
}

enum class Lang { AM, EN }
private enum class Page { TODAY, CALENDAR, CONVERT, SETTINGS }

object EtCalendar {
    private val zone get() = TimeZone.getTimeZone("Africa/Addis_Ababa")
    private val locale = ULocale("en_US@calendar=ethiopic")
    val monthsAm = listOf("መስከረም","ጥቅምት","ሕዳር","ታኅሣሥ","ጥር","የካቲት","መጋቢት","ሚያዝያ","ግንቦት","ሰኔ","ሐምሌ","ነሐሴ","ጳጉሜ")
    val monthsEn = listOf("Meskerem","Tikimt","Hidar","Tahsas","Tir","Yekatit","Megabit","Miyazya","Ginbot","Sene","Hamle","Nehasse","Pagume")
    val daysAm = listOf("እሑድ","ሰኞ","ማክሰኞ","ረቡዕ","ሐሙስ","ዓርብ","ቅዳሜ")
    val daysEn = listOf("Sun","Mon","Tue","Wed","Thu","Fri","Sat")
    fun from(date: Date): EtDate {
        val c = EthiopicCalendar(zone, locale); c.timeInMillis = date.time
        return EtDate(c.get(Calendar.YEAR), c.get(Calendar.MONTH)+1, c.get(Calendar.DAY_OF_MONTH))
    }
    fun to(date: EtDate): Date {
        val c = EthiopicCalendar(zone, locale); c.isLenient = false; c.clear()
        c.set(Calendar.YEAR,date.year); c.set(Calendar.MONTH,date.month-1); c.set(Calendar.DAY_OF_MONTH,date.day)
        c.set(Calendar.HOUR_OF_DAY,12); return Date(c.timeInMillis)
    }
    fun today() = from(Date())
    fun month(date: EtDate, lang: Lang) = (if (lang==Lang.AM) monthsAm else monthsEn)[date.month-1]
    fun format(date: EtDate, lang: Lang) = "${date.day} ${month(date,lang)} ${date.year}"
    fun firstDay(year:Int,month:Int):Int {
        val c=Calendar.getInstance(java.util.TimeZone.getTimeZone("Africa/Addis_Ababa"))
        c.time=to(EtDate(year,month,1)); return c.get(Calendar.DAY_OF_WEEK)-Calendar.SUNDAY
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { EtqenApp() } }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalHazeMaterialsApi::class)
@Composable private fun EtqenApp() {
    val ctx= LocalContext.current
    val prefs= remember { ctx.getSharedPreferences("etqen",0) }
    var calendarNotificationEnabled by rememberSaveable { mutableStateOf(prefs.getBoolean("calendar_notification_enabled",false)) }
    var observanceRemindersEnabled by rememberSaveable { mutableStateOf(ObservanceReminders.isEnabled(ctx)) }
    var widgetOpacity by rememberSaveable { mutableIntStateOf(prefs.getInt("widget_background_opacity", 100)) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        calendarNotificationEnabled = granted
        CalendarNotification.setEnabled(ctx, granted)
    }
    val reminderPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        observanceRemindersEnabled = granted
        ObservanceReminders.setEnabled(ctx, granted)
    }
    val onCalendarNotificationChange: (Boolean) -> Unit = { enabled ->
        if (!enabled) {
            calendarNotificationEnabled = false
            CalendarNotification.setEnabled(ctx, false)
        } else if (Build.VERSION.SDK_INT >= 33 &&
            ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        } else {
            calendarNotificationEnabled = true
            CalendarNotification.setEnabled(ctx, true)
        }
    }
    val onObservanceRemindersChange: (Boolean) -> Unit = { enabled ->
        if (!enabled) {
            observanceRemindersEnabled = false
            ObservanceReminders.setEnabled(ctx, false)
        } else if (Build.VERSION.SDK_INT >= 33 &&
            ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            reminderPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        } else {
            observanceRemindersEnabled = true
            ObservanceReminders.setEnabled(ctx, true)
        }
    }
    var dateRefreshToken by remember { mutableIntStateOf(0) }
    DisposableEffect(ctx) {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) { dateRefreshToken++ }
        }
        if (Build.VERSION.SDK_INT >= 33) ctx.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        else { ctx.registerReceiver(receiver, filter) }
        onDispose { ctx.unregisterReceiver(receiver) }
    }
    var lang by rememberSaveable { mutableStateOf(if(prefs.getString("lang","AM")=="EN") Lang.EN else Lang.AM) }
    var page by rememberSaveable { mutableStateOf(Page.TODAY) }
    var temporaryDateMarks by remember { mutableStateOf<Set<EtDate>>(emptySet()) }
    var dark by rememberSaveable { mutableStateOf(prefs.getBoolean("dark",false)) }
    val scheme=if(dark) darkColorScheme(
        primary=Color(0xFFC6D2F2), secondary=Color(0xFFAAB7D7), tertiary=Color(0xFFB9A9D9),
        background=Color(0xFF101116), surface=Color(0xFF191B22),
        surfaceVariant=Color(0xFF252832), onSurface=Color(0xFFE8EAF0),
        onBackground=Color(0xFFE8EAF0), outline=Color(0xFF626978)
    ) else lightColorScheme(
        primary=Forest, secondary=Color(0xFF687A94), tertiary=Color(0xFF8A789F),
        background=Color(0xFFF3F4F6), surface=Color(0xFFFCFCFD),
        surfaceVariant=Color(0xFFE9ECF1), onSurface=Color(0xFF202633),
        onBackground=Color(0xFF202633), outline=Color(0xFFB8C0CC)
    )
    val hazeState = remember { HazeState() }
    val glassHazeState = remember { HazeState() }
    MaterialTheme(colorScheme=scheme) {
      val hazeStyle = HazeMaterials.ultraThin(containerColor = scheme.surface)
      val glassHazeStyle = HazeMaterials.ultraThin(containerColor = scheme.surface)
      SideEffect {
        (ctx as? Activity)?.window?.let { window ->
            window.statusBarColor = scheme.background.toArgb()
            window.navigationBarColor = scheme.background.toArgb()
            window.decorView.systemUiVisibility = if (dark) {
                0
            } else {
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
                    (if (Build.VERSION.SDK_INT >= 26) View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR else 0)
            }
        }
      }
      CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.copy(fontFamily=if(lang==Lang.AM) FontFamily.Serif else FontFamily.SansSerif)) {
        Scaffold(
            containerColor = scheme.background,
            topBar={ TopAppBar(
                modifier = Modifier.hazeEffect(state = hazeState, style = hazeStyle),
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent),
                title={ Column { Text("Etqen",fontWeight=FontWeight.Bold,fontSize=22.sp,letterSpacing=(-.4).sp); Text(if(lang==Lang.AM)"የኢትዮጵያ ቀን መቁጠሪያ" else "ETHIOPIAN CALENDAR",fontSize=10.sp,color=Muted,letterSpacing=1.1.sp) } },
                actions={ IconButton(onClick={lang=if(lang==Lang.AM)Lang.EN else Lang.AM;prefs.edit().putString("lang",lang.name).apply();CalendarNotification.refresh(ctx)}){Icon(Icons.Default.Language,"Language")} }
            ) },
            bottomBar={ LiquidGlassDock(page=page, onPageSelected={ page=it }, lang=lang, dark=dark, hazeState=hazeState, hazeStyle=hazeStyle) }
        ) { _ ->
            val glowA = if (dark) Color(0xFF626D85).copy(alpha = .20f) else Color(0xFFC9D2E0).copy(alpha = .76f)
            val glowB = if (dark) Color(0xFF555D70).copy(alpha = .16f) else Color(0xFFE2E6ED).copy(alpha = .90f)
            Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(scheme.background)
                        .hazeSource(state = glassHazeState)
                ) {
                    Box(
                        Modifier
                            .offset(x = (-150).dp, y = 110.dp)
                            .size(360.dp)
                            .background(Brush.radialGradient(listOf(glowA, Color.Transparent)), CircleShape)
                    )
                    Box(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 150.dp, y = (-120).dp)
                            .size(420.dp)
                            .background(Brush.radialGradient(listOf(glowB, Color.Transparent)), CircleShape)
                    )
                }
                CompositionLocalProvider(
                    LocalGlassHazeState provides glassHazeState,
                    LocalGlassHazeStyle provides glassHazeStyle
                ) {
                    val pageModifier = Modifier.fillMaxSize().hazeSource(state = hazeState)
                    when(page) {
                        Page.TODAY -> Today(lang,pageModifier,dateRefreshToken)
                        Page.CALENDAR -> CalendarPage(lang,pageModifier,dateRefreshToken,temporaryDateMarks,{temporaryDateMarks=it})
                        Page.CONVERT -> Converter(lang,pageModifier)
                        Page.SETTINGS -> SettingsPage(lang,dark,{dark=it;prefs.edit().putBoolean("dark",it).apply()},calendarNotificationEnabled,onCalendarNotificationChange,observanceRemindersEnabled,onObservanceRemindersChange,widgetOpacity,{ value -> widgetOpacity=value; prefs.edit().putInt("widget_background_opacity",value).apply(); WidgetAppearance.refreshAll(ctx) },pageModifier)
                    }
                }
            }
        }
      }
    }
}

@Composable
private fun LiquidGlassDock(
    page: Page,
    onPageSelected: (Page) -> Unit,
    lang: Lang,
    dark: Boolean,
    hazeState: HazeState,
    hazeStyle: HazeStyle
) {
    val shape = RoundedCornerShape(28.dp)
    val dockTop = if (dark) Color(0xFF343B4A).copy(alpha = .22f) else Color.White.copy(alpha = .18f)
    val dockBottom = if (dark) Color(0xFF171A22).copy(alpha = .30f) else Color(0xFFE8ECF2).copy(alpha = .18f)
    val edge = if (dark) Color.White.copy(alpha = .22f) else Color.White.copy(alpha = .96f)
    val inactive = if (dark) Color(0xFFADB4C3) else Color(0xFF687386)
    val active = if (dark) Color(0xFFE6ECFF) else Forest
    val items = listOf(
        Triple(Page.TODAY, Icons.Default.Home, if (lang == Lang.AM) "ዛሬ" else "Today"),
        Triple(Page.CALENDAR, Icons.Default.CalendarMonth, if (lang == Lang.AM) "ቀን መቁጠሪያ" else "Calendar"),
        Triple(Page.CONVERT, Icons.Default.SwapHoriz, if (lang == Lang.AM) "ቀይር" else "Convert"),
        Triple(Page.SETTINGS, Icons.Default.Settings, if (lang == Lang.AM) "ቅንብሮች" else "Settings")
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .shadow(20.dp, shape, clip = false)
                .clip(shape)
                .hazeEffect(state = hazeState, style = hazeStyle)
                .background(Brush.verticalGradient(listOf(dockTop, dockBottom)))
                .border(
                    BorderStroke(1.dp, Brush.verticalGradient(listOf(edge, edge.copy(alpha = if (dark) .10f else .48f)))),
                    shape
                )
                .padding(horizontal = 7.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { (destination, icon, label) ->
                val selected = page == destination
                val selectedColor by animateColorAsState(
                    targetValue = if (selected) {
                        if (dark) Color(0xFFB9C8EF).copy(alpha = .25f) else Color(0xFFD4DCE8).copy(alpha = .58f)
                    } else Color.Transparent,
                    animationSpec = spring(dampingRatio = .78f, stiffness = 480f),
                    label = "dock-selection"
                )
                val iconSize by animateDpAsState(
                    targetValue = if (selected) 25.dp else 23.dp,
                    animationSpec = spring(dampingRatio = .72f, stiffness = 500f),
                    label = "dock-icon-size"
                )
                val tint by animateColorAsState(
                    targetValue = if (selected) active else inactive,
                    animationSpec = spring(stiffness = 500f),
                    label = "dock-icon-tint"
                )
                val dockInteraction = remember(destination) { MutableInteractionSource() }
                val dockPressed by dockInteraction.collectIsPressedAsState()
                val dockPressScale by animateFloatAsState(
                    targetValue = if (dockPressed) .91f else 1f,
                    animationSpec = spring(dampingRatio = .56f, stiffness = 700f),
                    label = "dock-press-scale"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .graphicsLayer { scaleX = dockPressScale; scaleY = dockPressScale }
                        .clip(RoundedCornerShape(22.dp))
                        .background(selectedColor)
                        .clickable(interactionSource = dockInteraction, indication = null) { onPageSelected(destination) }
                        .padding(horizontal = 2.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = tint,
                        modifier = Modifier.size(iconSize)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = label,
                        color = tint,
                        fontSize = 9.sp,
                        lineHeight = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable private fun Today(lang:Lang, modifier:Modifier=Modifier, refreshToken:Int=0) {
    val et=remember(refreshToken) { EtCalendar.today() }
    val greg=remember(refreshToken) { SimpleDateFormat("EEEE, d MMMM yyyy",Locale.getDefault()).format(Date()) }
    val am=lang==Lang.AM; val ctx=LocalContext.current
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start=18.dp, end=18.dp, top=88.dp, bottom=108.dp),verticalArrangement=Arrangement.spacedBy(18.dp)) {
        GlassPanel(modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(30.dp),dark=true) {
            Column(Modifier.background(Brush.linearGradient(listOf(if (MaterialTheme.colorScheme.background.red < .1f) Color(0xFF66718B).copy(alpha=.20f) else Color(0xFF586B87).copy(alpha=.24f), Color.Transparent))).padding(24.dp),verticalArrangement=Arrangement.spacedBy(13.dp)) {
                Text(if(am)"ዛሬ በኢትዮጵያ ቀን አቆጣጠር" else "TODAY IN THE ETHIOPIAN CALENDAR",color=if (MaterialTheme.colorScheme.background.red < .1f) Color(0xFFC8D2EC) else Color(0xFFD7DFEA),fontSize=10.sp,fontWeight=FontWeight.Bold,letterSpacing=1.25.sp)
                Text(EtCalendar.format(et,lang),color=Color.White,fontSize=29.sp,fontWeight=FontWeight.Bold,lineHeight=36.sp)
                Text(greg,color=if (MaterialTheme.colorScheme.background.red < .1f) Color(0xFFCBD1DF) else Color(0xFFE0E5ED),fontSize=14.sp)
                HorizontalDivider(color=Color.White.copy(alpha=.2f))
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                    Column { Text(if(am)"ዓመተ ምሕረት" else "ETHIOPIAN YEAR",color=Mint,fontSize=10.sp);Text(et.year.toString(),color=Color.White,fontSize=25.sp,fontWeight=FontWeight.Bold) }
                    Column(horizontalAlignment=Alignment.End) { Text(if(am)"ወር" else "MONTH",color=Mint,fontSize=10.sp);Text(EtCalendar.month(et,lang),color=Color.White,fontSize=19.sp,fontWeight=FontWeight.SemiBold) }
                }
            }
        }
        Text(if(am)"ፈጣን መረጃ" else "QUICK GLANCE",color=Muted,fontSize=11.sp,fontWeight=FontWeight.Bold)
        Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            StatCard(if(am)"የወሩ ቀን" else "Day of month",et.day.toString(),Modifier.weight(1f))
            StatCard(if(am)"ወር" else "Month", "${et.month} / 13",Modifier.weight(1f))
        }
        GlassPanel(modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(22.dp),dark=MaterialTheme.colorScheme.background.red < .1f) {
            Row(Modifier.fillMaxWidth().padding(17.dp),verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text(if(am)"ቀኑን አጋራ" else "Share today's date",fontWeight=FontWeight.SemiBold);Text(if(am)"ሁለቱንም ቀኖች አጋራ" else "Share both calendar dates",color=Muted,fontSize=12.sp) }
                IconButton(onClick={val text="Etqen • ${EtCalendar.format(et,lang)}\n$greg";ctx.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT,text),"Share date"))}) { Icon(Icons.Default.ContentCopy,"Share date") }
            }
        }
        Text(if(am)"ከመስመር ውጭ ይሰራል" else "Works offline",color=Muted,fontSize=12.sp)
    }
}

@Composable private fun StatCard(label:String,value:String,modifier:Modifier=Modifier) {
    GlassPanel(modifier=modifier,shape=RoundedCornerShape(22.dp),dark=MaterialTheme.colorScheme.background.red < .1f) {
        Column(Modifier.padding(18.dp)) {
            Text(label,color=Muted,fontSize=12.sp)
            Spacer(Modifier.height(9.dp))
            Text(value,fontSize=25.sp,fontWeight=FontWeight.Bold,letterSpacing=(-.5).sp)
        }
    }
}

data class CalendarEvent(val titleAm:String,val titleEn:String,val detailAm:String,val detailEn:String,val category:String)
private fun addEthiopianDays(start:EtDate,days:Int):EtDate {
    val calendar=Calendar.getInstance(java.util.TimeZone.getTimeZone("Africa/Addis_Ababa"))
    calendar.time=EtCalendar.to(start)
    calendar.add(Calendar.DAY_OF_YEAR,days)
    return EtCalendar.from(calendar.time)
}
private fun orthodoxMovableEvents(year:Int):Map<Pair<Int,Int>,CalendarEvent> {
    val ameteAlem=5500+year
    val medeb=Math.floorMod(ameteAlem,19)
    val wember=Math.floorMod(medeb+18,19)
    val abekte=(wember*11)%30
    val metqi=30-abekte
    val metqiMonth=if(metqi>14) 1 else 2
    val weekday=Calendar.getInstance(java.util.TimeZone.getTimeZone("Africa/Addis_Ababa")).run {
        time=EtCalendar.to(EtDate(year,metqiMonth,metqi)); get(Calendar.DAY_OF_WEEK)
    }
    val tewsak=when(weekday){Calendar.SUNDAY->7;Calendar.MONDAY->6;Calendar.TUESDAY->5;Calendar.WEDNESDAY->4;Calendar.THURSDAY->3;Calendar.FRIDAY->2;else->8}
    val mebaja=metqi+tewsak
    val nineveh=if(metqi>14) { if(mebaja<=30) EtDate(year,5,mebaja) else EtDate(year,6,mebaja-30) } else EtDate(year,6,mebaja)
    val definitions=listOf(
        Triple(0,"ጾመ ነነዌ","Fast of Nineveh"),
        Triple(14,"ዐቢይ ጾም","Great Lent begins"),
        Triple(41,"ደብረ ዘይት","Debre Zeit"),
        Triple(62,"ሆሳዕና","Hosanna (Palm Sunday)"),
        Triple(67,"ስቅለት","Siklet (Good Friday)"),
        Triple(69,"ትንሳኤ","Fasika (Easter)"),
        Triple(93,"ርክበ ካህናት","Rikbe Kahinat"),
        Triple(108,"ዕርገት","Ascension"),
        Triple(118,"ጰራቅሊጦስ","Pentecost"),
        Triple(119,"ጾመ ሐዋርያት","Apostles' Fast begins")
    )
    return definitions.associate { (offset,am,en) ->
        val date=addEthiopianDays(nineveh,offset)
        (date.month to date.day) to CalendarEvent(am,en,"በባሕረ ሐሳብ ስሌት የሚወሰን ተንቀሳቃሽ የኦርቶዶክስ በዓል/ጾም።","Movable Orthodox observance calculated from the Fast of Nineveh using Bahire Hasab.","Orthodox • Movable")
    }
}
fun calendarEvents(date:EtDate):List<CalendarEvent> = buildList {
    val gennaDay=if(EtDate.leap(date.year-1)) 28 else 29
    val fixed = when(date.month to date.day) {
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
    if(fixed!=null) add(fixed)
    orthodoxMovableEvents(date.year)[date.month to date.day]?.let{add(it)}
    if(date.month==4 && date.day==28) add(CalendarEvent("የገና ጾመ ገኃድ","Genna Eve Fast","የገና ዋዜማ ጾም።","Eve-of-Genna fast day.","Orthodox • Fast"))
    if(date.month==5 && date.day==10) add(CalendarEvent("የጥምቀት ጾመ ገኃድ","Timket Eve Fast","የጥምቀት ዋዜማ ጾም።","Eve-of-Timket fast day.","Orthodox • Fast"))
}
private const val CALENDAR_INITIAL_PAGE = 1000

private fun monthAtOffset(start: EtDate, offset: Int): EtDate {
    val absolute = start.year * 13 + start.month - 1 + offset
    return EtDate(Math.floorDiv(absolute, 13), Math.floorMod(absolute, 13) + 1, 1)
}

@Composable private fun CalendarPage(lang:Lang,modifier:Modifier=Modifier,refreshToken:Int=0,temporaryMarks:Set<EtDate> = emptySet(),onTemporaryMarksChange:(Set<EtDate>)->Unit = {}) {
    val today = remember(refreshToken) { EtCalendar.today() }
    val am = lang == Lang.AM
    val pagerState = rememberPagerState(initialPage = CALENDAR_INITIAL_PAGE, pageCount = { 2001 })
    val scope = rememberCoroutineScope()
    val monthOffset by remember { derivedStateOf { pagerState.currentPage - CALENDAR_INITIAL_PAGE } }
    val visibleMonth = remember(monthOffset, today) { monthAtOffset(today, monthOffset) }
    var selected by remember { mutableStateOf<EtDate?>(null) }
    val context = LocalContext.current
    var appointments by remember { mutableStateOf(AppointmentStore.load(context)) }
    var showAppointmentPlanner by remember { mutableStateOf(false) }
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

    Column(modifier.fillMaxSize().padding(start=16.dp,end=16.dp,top=88.dp,bottom=108.dp)) {
        GlassPanel(modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(22.dp),dark=MaterialTheme.colorScheme.background.red < .1f) {
            Row(verticalAlignment=Alignment.CenterVertically,modifier=Modifier.padding(horizontal=8.dp,vertical=4.dp)) {
                IconButton(onClick={ scope.launch { pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0)) } }) {
                    Icon(Icons.Default.ChevronLeft,if(am)"ያለፈው ወር" else "Previous month")
                }
                Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally) {
                    Text(EtCalendar.month(visibleMonth,lang),fontSize=22.sp,fontWeight=FontWeight.Bold)
                    Text(visibleMonth.year.toString() + " E.C.",color=Muted,fontSize=12.sp)
                }
                IconButton(onClick={ scope.launch { pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(2000)) } }) {
                    Icon(Icons.Default.ChevronRight,if(am)"ቀጣይ ወር" else "Next month")
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical=5.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
            Text(if(am)"ዛሬ" else "Today",color=MaterialTheme.colorScheme.primary,fontSize=12.sp,fontWeight=FontWeight.SemiBold,
                modifier=Modifier.clickable { scope.launch { pagerState.animateScrollToPage(CALENDAR_INITIAL_PAGE) }; selected=today }.padding(8.dp))
            TextButton(onClick={ plannerReference=selected ?: today; showAppointmentPlanner=true }) {
                Text(if(am)"ቀጠሮ ያቅዱ" else "Plan appointment")
            }
            if (appointments.isNotEmpty()) {
                TextButton(onClick = {
                    createCard(appointments)
                }) { Text(if(am) "የቀጠሮ ዝርዝር ካርድ" else "Schedule card") }
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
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

            Column(Modifier.fillMaxSize().graphicsLayer { scaleX = pageMotion; scaleY = pageMotion; alpha = pageFade }) {
                Row(Modifier.fillMaxWidth().padding(vertical=7.dp)) {
                    (if(am)EtCalendar.daysAm else EtCalendar.daysEn).forEach {
                        Text(it,Modifier.weight(1f),textAlign=TextAlign.Center,fontSize=11.sp,color=Muted,fontWeight=FontWeight.Medium)
                    }
                }
                (0 until cellCount step 7).forEach { rowStart ->
                    Row(Modifier.fillMaxWidth().height(46.dp)) {
                        (rowStart until rowStart + 7).forEach { index ->
                            val day = index - firstWeekday + 1
                            Box(Modifier.weight(1f).fillMaxHeight().padding(2.dp),contentAlignment=Alignment.Center) {
                                if(day in 1..monthDays) {
                                    val date = EtDate(shownYear,shownMonth,day)
                                    val isToday = date == today
                                    val isSelected = selected == date
                                    val isTemporary = date in temporaryMarks
                                    val events = calendarEvents(date)
                                    val cellShape = RoundedCornerShape(13.dp)
                                    val cellFill by animateColorAsState(
                                        targetValue = when {
                                            isTemporary -> Color(0xFF8A55B5)
                                            isToday -> Forest
                                            isSelected -> if (MaterialTheme.colorScheme.background.red < .1f) Color(0xFF343B50) else Color(0xFFE4E9F0)
                                            else -> Color.Transparent
                                        },
                                        animationSpec = androidx.compose.animation.core.spring(dampingRatio = .78f, stiffness = 500f),
                                        label = "calendar-day-fill"
                                    )
                                    val cellEdge = when {
                                        isTemporary -> Color(0xFFB78AD5)
                                        isToday -> Color(0xFF9AC9AE)
                                        isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = .42f)
                                        else -> Color.Transparent
                                    }
                                    val dayTextColor = when {
                                        isToday || isTemporary -> Color.White
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                    val cellInteraction = remember(date) { MutableInteractionSource() }
                                    val cellPressed by cellInteraction.collectIsPressedAsState()
                                    val cellScale by animateFloatAsState(
                                        targetValue = if (cellPressed) .90f else 1f,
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
                                            .clickable(interactionSource = cellInteraction, indication = null) { selected = date }
                                            .padding(vertical = 3.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            day.toString(),
                                            fontSize = 16.sp,
                                            fontWeight = if (isToday || isSelected || isTemporary) FontWeight.Bold else FontWeight.Medium,
                                            color = dayTextColor
                                        )
                                        Row(
                                            Modifier.padding(top = 3.dp),
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (events.isNotEmpty()) Box(Modifier.size(5.dp).background(if (isToday || isTemporary) Color.White else Color(0xFFB88732), CircleShape))
                                            if (appointments.any { it.targetDate == date }) Box(Modifier.size(5.dp).background(if (isToday || isTemporary) Color(0xFFE8D5FF) else Color(0xFF8A55B5), CircleShape))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(verticalAlignment=Alignment.CenterVertically,modifier=Modifier.fillMaxWidth().padding(top=8.dp)) {
            Box(Modifier.size(7.dp).background(MaterialTheme.colorScheme.primary,CircleShape));Text(if(am)" ዛሬ" else " Today",fontSize=10.sp,color=Muted)
            Spacer(Modifier.width(12.dp));Box(Modifier.size(7.dp).background(Color(0xFFB88732),CircleShape));Text(if(am)" በዓል" else " Feast",fontSize=10.sp,color=Muted)
            Spacer(Modifier.width(12.dp));Box(Modifier.size(7.dp).background(Color(0xFF8A55B5),CircleShape));Text(if(am)" ቀጠሮ" else " Appointment",fontSize=10.sp,color=Muted)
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
        val monthAppointments = appointments.filter { it.targetDate.year==visibleMonth.year && it.targetDate.month==visibleMonth.month }
        if(monthEvents.isNotEmpty()) {
            Text(if(am)"በዚህ ወር የሚከበሩ በዓላት" else "THIS MONTH",fontWeight=FontWeight.SemiBold,fontSize=13.sp,modifier=Modifier.padding(top=10.dp,bottom=4.dp))
            monthEvents.forEach { (day,event) ->
                Text(day.toString() + " • " + (if(am)event.titleAm else event.titleEn),fontSize=12.sp,color=MaterialTheme.colorScheme.onSurface,
                    modifier=Modifier.fillMaxWidth().clickable { selected=EtDate(visibleMonth.year,visibleMonth.month,day) }.padding(vertical=3.dp))
            }
        }
        if(monthAppointments.isNotEmpty()) {
            Text(if(am)"በዚህ ወር ቀጠሮዎች" else "APPOINTMENTS THIS MONTH",fontWeight=FontWeight.SemiBold,fontSize=13.sp,modifier=Modifier.padding(top=10.dp,bottom=4.dp))
            monthAppointments.sortedBy { it.targetMillis }.forEach { appointment ->
                Text("${appointment.targetDate.day} • ${appointment.title}",fontSize=12.sp,color=Color(0xFF8A55B5),
                    modifier=Modifier.fillMaxWidth().clickable { selected=appointment.targetDate }.padding(vertical=3.dp))
            }
        }
    }

    selected?.let { date ->
        val events = calendarEvents(date)
        val dayAppointments = appointments.filter { it.targetDate == date }
        val isTemporarilyMarked = date in temporaryMarks
        AlertDialog(
            onDismissRequest = { selected = null },
            containerColor = if (MaterialTheme.colorScheme.background.red < .1f) Color(0xFF20232C).copy(alpha = .98f) else Color(0xFFF5FBF7).copy(alpha = .98f),
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            title={Text(EtCalendar.format(date,lang),fontWeight=FontWeight.Bold)},
            text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text(SimpleDateFormat("EEEE, d MMMM yyyy",Locale.getDefault()).format(EtCalendar.to(date)),color=Muted,fontSize=13.sp)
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
                    Text(if(am)event.titleAm else event.titleEn,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.onSurface)
                    Text(if(am)event.detailAm else event.detailEn,fontSize=13.sp)
                    Text(event.category.uppercase(),fontSize=10.sp,color=Muted)
                }
                dayAppointments.forEach { appointment ->
                    HorizontalDivider()
                    Text(appointment.title,fontWeight=FontWeight.Bold,color=Color(0xFF8A55B5))
                    Text(if(am) "ከ${appointment.weeks} ሳምንት በኋላ" else "After ${appointment.weeks} week(s)" ,fontSize=12.sp,color=Muted)
                    appointment.weekday?.let { weekday ->
                        Text(if(am) "የሳምንቱ ቀን: ${EtCalendar.daysAm[weekday-1]}" else "Weekday: ${EtCalendar.daysEn[weekday-1]}",fontSize=12.sp,color=Muted)
                    }
                    TextButton(onClick={
                        appointments=appointments.filterNot { it.id==appointment.id }
                        AppointmentStore.save(context,appointments)
                    }) { Text(if(am)"ቀጠሮውን ሰርዝ" else "Delete appointment",color=MaterialTheme.colorScheme.error) }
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
            onDismiss={showAppointmentPlanner=false},
            onTemporaryMark={date ->
                onTemporaryMarksChange(temporaryMarks + date)
                showAppointmentPlanner=false
            },
            onCardSaved={uri ->
                cardToShare=uri
                showAppointmentPlanner=false
            },
            onSaved={
                appointments=AppointmentStore.load(context)
                showAppointmentPlanner=false
            }
        )
    }
}

@Composable private fun Converter(lang:Lang,modifier:Modifier=Modifier) {
    val am = lang == Lang.AM
    val initialEthiopianDate = remember { EtCalendar.today() }
    val initialGregorianDate = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var year by rememberSaveable { mutableStateOf(initialEthiopianDate.year.toString()) }
    var month by rememberSaveable { mutableStateOf(initialEthiopianDate.month.toString()) }
    var day by rememberSaveable { mutableStateOf(initialEthiopianDate.day.toString()) }
    var gregorianInput by rememberSaveable { mutableStateOf(initialGregorianDate) }
    var gregorianResult by rememberSaveable { mutableStateOf("") }
    var ethiopianResult by rememberSaveable { mutableStateOf("") }
    var ethiopianError by rememberSaveable { mutableStateOf("") }
    var gregorianError by rememberSaveable { mutableStateOf("") }
    val isDark = MaterialTheme.colorScheme.background.red < .1f
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = .55f),
        focusedLabelColor = MaterialTheme.colorScheme.primary
    )
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 18.dp, end = 18.dp, top = 88.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(if (am) "የቀን መቀየሪያ" else "Date converter", fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Text(
                if (am) "በሁለቱ የቀን አቆጣጠሮች መካከል ቀን ይቀይሩ" else "Convert dates between the Ethiopian and Gregorian calendars",
                color = Muted,
                fontSize = 13.sp
            )
        }

        GlassPanel(Modifier.fillMaxWidth(), RoundedCornerShape(26.dp), dark = isDark) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(if (am) "ኢትዮጵያዊ → ጎርጎርዮሳዊ" else "ETHIOPIAN TO GREGORIAN", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = .8.sp)
                    Text(if (am) "የኢትዮጵያን ቀን ያስገቡ" else "Enter an Ethiopian date", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField(if (am) "ዓመት" else "Year", year, { year = it; ethiopianError = ""; gregorianResult = "" }, Modifier.weight(1.2f))
                    NumField(if (am) "ወር" else "Month", month, { month = it; ethiopianError = ""; gregorianResult = "" }, Modifier.weight(1f))
                    NumField(if (am) "ቀን" else "Day", day, { day = it; ethiopianError = ""; gregorianResult = "" }, Modifier.weight(.8f))
                }
                Button(
                    onClick = {
                        try {
                            val date = EtDate(year.toInt(), month.toInt(), day.toInt())
                            gregorianResult = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(EtCalendar.to(date))
                            ethiopianError = ""
                        } catch (_: Exception) {
                            gregorianResult = ""
                            ethiopianError = if (am) "ትክክለኛ የኢትዮጵያ ቀን ያስገቡ" else "Enter a valid Ethiopian date"
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(if (am) "ወደ ጎርጎርዮሳዊ ቀይር" else "Convert to Gregorian", fontWeight = FontWeight.SemiBold)
                }
                if (ethiopianError.isNotEmpty()) Text(ethiopianError, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                if (gregorianResult.isNotEmpty()) {
                    ResultBox(if (am) "የጎርጎርዮሳዊ ውጤት" else "GREGORIAN DATE", gregorianResult)
                }
            }
        }

        GlassPanel(Modifier.fillMaxWidth(), RoundedCornerShape(26.dp), dark = isDark) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(if (am) "ጎርጎርዮሳዊ → ኢትዮጵያዊ" else "GREGORIAN TO ETHIOPIAN", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = .8.sp)
                    Text(if (am) "የጎርጎርዮሳዊን ቀን ያስገቡ" else "Enter a Gregorian date", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                }
                OutlinedTextField(
                    value = gregorianInput,
                    onValueChange = { gregorianInput = it; gregorianError = ""; ethiopianResult = "" },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("YYYY-MM-DD") },
                    placeholder = { Text(initialGregorianDate) },
                    singleLine = true,
                    colors = fieldColors
                )
                Button(
                    onClick = {
                        try {
                            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
                            val position = java.text.ParsePosition(0)
                            val parsed = parser.parse(gregorianInput, position)
                            if (parsed == null || position.index != gregorianInput.length) throw IllegalArgumentException("Invalid date")
                            ethiopianResult = EtCalendar.format(EtCalendar.from(parsed), lang)
                            gregorianError = ""
                        } catch (_: Exception) {
                            ethiopianResult = ""
                            gregorianError = if (am) "ቀኑን በYYYY-MM-DD ቅርጽ ያስገቡ" else "Enter a valid date in YYYY-MM-DD format"
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(if (am) "ወደ ኢትዮጵያ ቀይር" else "Convert to Ethiopian", fontWeight = FontWeight.SemiBold)
                }
                if (gregorianError.isNotEmpty()) Text(gregorianError, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                if (ethiopianResult.isNotEmpty()) {
                    ResultBox(if (am) "የኢትዮጵያ ውጤት" else "ETHIOPIAN DATE", ethiopianResult)
                }
            }
        }
        Text(if (am) "ሁሉም ስሌቶች በአፍሪካ/አዲስ_አበባ የሰዓት ክልል ይከናወናሉ።" else "Calendar calculations use the Africa/Addis_Ababa time zone.", color = Muted, fontSize = 11.sp)
    }
}
@Composable private fun NumField(label:String,value:String,onChange:(String)->Unit,modifier:Modifier){OutlinedTextField(value,{onChange(it.filter(Char::isDigit).take(4))},modifier,label={Text(label)},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))}
@Composable private fun ResultBox(label:String,value:String){GlassPanel(modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(20.dp),dark=MaterialTheme.colorScheme.background.red < .1f){Column(Modifier.padding(18.dp)){Text(label,color=MaterialTheme.colorScheme.secondary,fontSize=12.sp);Text(value,color=MaterialTheme.colorScheme.onSurface,fontWeight=FontWeight.Bold,fontSize=20.sp)}}}
@Composable private fun SettingsPage(
    lang:Lang,
    dark:Boolean,
    onDark:(Boolean)->Unit,
    calendarNotificationEnabled:Boolean,
    onCalendarNotificationChange:(Boolean)->Unit,
    observanceRemindersEnabled:Boolean,
    onObservanceRemindersChange:(Boolean)->Unit,
    widgetOpacity:Int,
    onWidgetOpacityChange:(Int)->Unit,
    modifier:Modifier=Modifier
) {
    val am=lang==Lang.AM
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start=20.dp,end=20.dp,top=88.dp,bottom=108.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
        Text(if(am)"ቅንብሮች" else "Settings",fontSize=26.sp,fontWeight=FontWeight.Bold)
        Text(if(am)"ገጽታ" else "APPEARANCE",color=Muted,fontSize=11.sp,fontWeight=FontWeight.Bold)
        GlassPanel(modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(22.dp),dark=MaterialTheme.colorScheme.background.red < .1f) {
            Row(Modifier.fillMaxWidth().padding(16.dp),verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if(am)"ጨለማ ገጽታ" else "Dark appearance",fontWeight=FontWeight.SemiBold)
                    Text(if(am)"የመተግበሪያውን ገጽታ ቀይር" else "Use a darker color scheme",fontSize=12.sp,color=Muted)
                }
                Switch(checked=dark,onCheckedChange=onDark)
            }
        }
        Text(if(am)"የዊጀት ገጽታ" else "WIDGET APPEARANCE",color=Muted,fontSize=11.sp,fontWeight=FontWeight.Bold)
        GlassPanel(modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(22.dp),dark=MaterialTheme.colorScheme.background.red < .1f) {
            Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text(if(am)"የጀርባ ግልጽነት" else "Background opacity",fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f))
                    Text("$widgetOpacity%",fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
                }
                Slider(value=widgetOpacity.toFloat(),onValueChange={onWidgetOpacityChange(it.toInt())},valueRange=0f..100f,steps=19)
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                    Text(if(am)"ግልጽ" else "Transparent",fontSize=11.sp,color=Muted)
                    Text(if(am)"ጠንካራ" else "Solid",fontSize=11.sp,color=Muted)
                }
                Text(if(am)"ለሁሉም የEtqen ዊጀቶች ይተገበራል።" else "Applies to all Etqen home-screen widgets immediately.",fontSize=11.sp,color=Muted)
            }
        }
        Text(if(am)"የቀን ማሳያ" else "DATE AT A GLANCE",color=Muted,fontSize=11.sp,fontWeight=FontWeight.Bold)
        GlassPanel(modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(22.dp),dark=MaterialTheme.colorScheme.background.red < .1f) {
            Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if(am)"በሁኔታ አሞሌና በመቆለፊያ ስክሪን ቀኑን አሳይ" else "Persistent calendar date",fontWeight=FontWeight.SemiBold)
                        Text(if(am)"የኢትዮጵያና የጎርጎርዮሳዊ ቀንን በማሳወቂያ ያሳያል" else "Keep both Ethiopian and Gregorian dates visible in a quiet notification",fontSize=12.sp,color=Muted)
                    }
                    Switch(checked=calendarNotificationEnabled,onCheckedChange=onCalendarNotificationChange)
                }
                Text(
                    if(am)"ትንሽ አዶ በሁኔታ አሞሌ ይታያል፤ ሙሉ ቀኑ በማሳወቂያ እና በመቆለፊያ ስክሪን ላይ ይታያል። የመቆለፊያ ስክሪን ማሳያ በAndroid ቅንብሮች ሊገደብ ይችላል።"
                    else "A small icon appears in the status bar; the full date appears in the notification and can appear on the lock screen. Android lock-screen notification settings may control what is visible.",
                    fontSize=11.sp,color=Muted
                )
            }
        }
        Text(if(am)"የበዓላት ማሳሰቢያ" else "OBSERVANCE REMINDERS",color=Muted,fontSize=11.sp,fontWeight=FontWeight.Bold)
        GlassPanel(modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(22.dp),dark=MaterialTheme.colorScheme.background.red < .1f) {
            Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if(am)"የበዓላት ማሳሰቢያዎች" else "Remind me about observances",fontWeight=FontWeight.SemiBold)
                        Text(if(am)"በበዓሉ ቀን ጠዋት 8:00 ማሳወቂያ ይላካል" else "Get a notification at 8:00 AM on the observance day",fontSize=12.sp,color=Muted)
                    }
                    Switch(checked=observanceRemindersEnabled,onCheckedChange=onObservanceRemindersChange)
                }
                Text(
                    if(am)"የኦርቶዶክስ በዓላት፣ ጾሞች እና የሕዝብ በዓላት። ማሳሰቢያዎች በስልኩ ላይ ይታቀዳሉ፤ ኢንተርኔት አያስፈልግም።"
                    else "Includes Orthodox feasts, fasts and public holidays. Reminders are scheduled on-device and work offline.",
                    fontSize=11.sp,color=Muted
                )
            }
        }
        Text(if(am)"ስለ Etqen" else "ABOUT ETQEN",color=Muted,fontSize=11.sp,fontWeight=FontWeight.Bold)
        GlassPanel(modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(22.dp),dark=MaterialTheme.colorScheme.background.red < .1f) {
            Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                Text("Etqen",fontWeight=FontWeight.Bold,fontSize=18.sp)
                Text("Version " + BuildConfig.VERSION_NAME,color=Muted,fontSize=12.sp)
                Text(if(am)"የኢትዮጵያ እና የጎርጎርዮሳዊ ቀን አቆጣጠር።" else "Two calendars, one clear view. Built to work offline.",fontSize=13.sp)
                Text(if(am)"የሃይማኖታዊ በዓላት ቀናት በተለያዩ ዓመታት ሊለያዩ ይችላሉ።" else "Selected movable observances are estimates; confirm liturgical dates with an EOTC calendar.",fontSize=11.sp,color=Muted)
            }
        }
    }
}