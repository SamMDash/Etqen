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

private val Forest = EtqenPalette.primary
private val Mint = EtqenPalette.lightSurfaceVariant
private val Muted = EtqenPalette.muted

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
    val top = if (dark) EtqenPalette.glassDarkTop else EtqenPalette.glassLightTop
    val bottom = if (dark) EtqenPalette.glassDarkBottom else EtqenPalette.glassLightBottom
    val edge = if (dark) Color.White.copy(alpha = .25f) else Color.White.copy(alpha = .82f)
    val glassModifier = modifier
        .shadow(if (dark) 14.dp else 10.dp, shape, clip = false)
        .clip(shape)
        .then(
            if (hazeState != null && hazeStyle != null) {
                Modifier.hazeEffect(state = hazeState, style = hazeStyle)
            } else {
                Modifier
            }
        )
    Column(
        glassModifier
            .background(Brush.linearGradient(listOf(top, bottom)))
            .border(
                BorderStroke(1.dp, Brush.linearGradient(listOf(edge, edge.copy(alpha = if (dark) .12f else .36f)))),
                shape
            ),
        content = content
    )
}


private enum class Page { TODAY, CALENDAR, CONVERT, SETTINGS }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { EtqenApp() } }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalHazeMaterialsApi::class)
@Composable private fun EtqenApp() {
    val ctx= LocalContext.current
    val prefs= remember { ctx.getSharedPreferences("etqen",0) }
    val settings by AppPreferences.flow(ctx).collectAsState(initial = emptyPreferences())
    val settingsScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    var notificationPermissionGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < 33 ||
                ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED
        )
    }
    var calendarNotificationEnabled by rememberSaveable { mutableStateOf(prefs.getBoolean("calendar_notification_enabled",false)) }
    var observanceRemindersEnabled by rememberSaveable { mutableStateOf(ObservanceReminders.isEnabled(ctx)) }
    var widgetOpacity by rememberSaveable { mutableIntStateOf(prefs.getInt("widget_background_opacity", 100)) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationPermissionGranted = granted
        calendarNotificationEnabled = granted
        CalendarNotification.setEnabled(ctx, granted)
        settingsScope.launch { AppPreferences.setCalendarNotification(ctx, granted) }
    }
    val reminderPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationPermissionGranted = granted
        observanceRemindersEnabled = granted
        ObservanceReminders.setEnabled(ctx, granted)
        settingsScope.launch { AppPreferences.setObservanceReminders(ctx, granted) }
    }
    val onCalendarNotificationChange: (Boolean) -> Unit = { enabled ->
        if (!enabled) {
            calendarNotificationEnabled = false
            CalendarNotification.setEnabled(ctx, false)
            settingsScope.launch { AppPreferences.setCalendarNotification(ctx, false) }
        } else if (Build.VERSION.SDK_INT >= 33 &&
            ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        } else {
            calendarNotificationEnabled = true
            CalendarNotification.setEnabled(ctx, true)
            settingsScope.launch { AppPreferences.setCalendarNotification(ctx, true) }
        }
    }
    val onObservanceRemindersChange: (Boolean) -> Unit = { enabled ->
        if (!enabled) {
            observanceRemindersEnabled = false
            ObservanceReminders.setEnabled(ctx, false)
            settingsScope.launch { AppPreferences.setObservanceReminders(ctx, false) }
        } else if (Build.VERSION.SDK_INT >= 33 &&
            ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            reminderPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        } else {
            observanceRemindersEnabled = true
            ObservanceReminders.setEnabled(ctx, true)
            settingsScope.launch { AppPreferences.setObservanceReminders(ctx, true) }
        }
    }
    DisposableEffect(ctx, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val allowed = Build.VERSION.SDK_INT < 33 ||
                    ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED
                val permissionWasAllowed = notificationPermissionGranted
                notificationPermissionGranted = allowed
                calendarNotificationEnabled = allowed && prefs.getBoolean("calendar_notification_enabled", false)
                observanceRemindersEnabled = allowed && prefs.getBoolean("observance_reminders_enabled", false)
                if (allowed && !permissionWasAllowed) {
                    if (calendarNotificationEnabled) CalendarNotification.refresh(ctx)
                    if (observanceRemindersEnabled) ObservanceReminders.schedule(ctx)
                    settingsScope.launch { AppointmentReminders.scheduleAll(ctx) }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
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
    var pendingBackupExport by remember { mutableStateOf<String?>(null) }
    var pendingBackupImport by remember { mutableStateOf<ParsedEtqenBackup?>(null) }
    val exportBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val payload = pendingBackupExport
        pendingBackupExport = null
        if (uri != null && payload != null) {
            settingsScope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val output = ctx.contentResolver.openOutputStream(uri)
                            ?: error("Could not open the selected destination.")
                        output.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                    }
                    Toast.makeText(ctx, if (lang == Lang.AM) "ምትኬው ተቀምጧል" else "Backup saved successfully", Toast.LENGTH_LONG).show()
                } catch (error: Exception) {
                    Toast.makeText(ctx, error.message ?: "Could not save backup", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    val importBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            settingsScope.launch {
                try {
                    val raw = withContext(Dispatchers.IO) {
                        val input = ctx.contentResolver.openInputStream(uri)
                            ?: error("Could not open the selected backup.")
                        input.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    }
                    pendingBackupImport = EtqenBackupManager.parseBackup(raw)
                } catch (error: Exception) {
                    Toast.makeText(ctx, error.message ?: "Could not read backup", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    val exportBackup: () -> Unit = {
        settingsScope.launch {
            try {
                pendingBackupExport = EtqenBackupManager.createBackup(ctx)
                exportBackupLauncher.launch("Etqen-backup-${System.currentTimeMillis()}.json")
            } catch (error: Exception) {
                Toast.makeText(ctx, error.message ?: "Could not create backup", Toast.LENGTH_LONG).show()
            }
        }
    }
    val importBackup: () -> Unit = {
        importBackupLauncher.launch(arrayOf("application/json", "text/json", "application/octet-stream"))
    }
    val restoreBackup: (Boolean) -> Unit = { replaceExisting ->
        val backup = pendingBackupImport
        pendingBackupImport = null
        if (backup != null) {
            settingsScope.launch {
                try {
                    EtqenBackupManager.restoreBackup(ctx, backup, replaceExisting)
                    if (!backup.preferences.calendarNotificationEnabled) CalendarNotification.setEnabled(ctx, false)
                    else if (notificationPermissionGranted) CalendarNotification.setEnabled(ctx, true)
                    if (!backup.preferences.observanceRemindersEnabled) ObservanceReminders.setEnabled(ctx, false)
                    else if (notificationPermissionGranted) ObservanceReminders.setEnabled(ctx, true)
                    AppointmentReminders.scheduleAll(ctx)
                    WidgetAppearance.refreshAll(ctx)
                    Toast.makeText(ctx, if (lang == Lang.AM) "መረጃው ተመልሷል" else "Backup restored successfully", Toast.LENGTH_LONG).show()
                } catch (error: Exception) {
                    Toast.makeText(ctx, error.message ?: "Could not restore backup", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    LaunchedEffect(ctx) { AppPreferences.migrateLegacy(ctx) }
    LaunchedEffect(settings, notificationPermissionGranted) {
        settings[stringPreferencesKey("lang")]?.let { lang = if (it == "EN") Lang.EN else Lang.AM }
        settings[booleanPreferencesKey("dark")]?.let { dark = it }
        settings[intPreferencesKey("widget_background_opacity")]?.let { widgetOpacity = it }
        settings[booleanPreferencesKey("calendar_notification_enabled")]?.let { calendarNotificationEnabled = it && notificationPermissionGranted }
        settings[booleanPreferencesKey("observance_reminders_enabled")]?.let { observanceRemindersEnabled = it && notificationPermissionGranted }
    }
    val scheme=if(dark) darkColorScheme(
        primary=Color(0xFFC6D2F2), secondary=Color(0xFFAAB7D7), tertiary=Color(0xFFB9A9D9),
        background=EtqenPalette.darkCanvas, surface=EtqenPalette.darkSurface,
        surfaceVariant=EtqenPalette.darkSurfaceVariant, onSurface=EtqenPalette.darkText,
        onBackground=EtqenPalette.darkText, outline=EtqenPalette.darkOutline
    ) else lightColorScheme(
        primary=EtqenPalette.primary, secondary=EtqenPalette.secondary, tertiary=EtqenPalette.tertiary,
        background=EtqenPalette.lightCanvas, surface=EtqenPalette.lightSurface,
        surfaceVariant=EtqenPalette.lightSurfaceVariant, onSurface=EtqenPalette.lightText,
        onBackground=EtqenPalette.lightText, outline=EtqenPalette.lightOutline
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
            // Compat controller keeps system-bar icon contrast correct on Android 15 edge-to-edge windows.
            WindowInsetsControllerCompat(window, window.decorView).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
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
                actions={ IconButton(onClick={lang=if(lang==Lang.AM)Lang.EN else Lang.AM;settingsScope.launch { AppPreferences.setLanguage(ctx,lang.name); WidgetAppearance.refreshAll(ctx); CalendarNotification.refresh(ctx) }}){Icon(Icons.Default.Language, if (lang == Lang.AM) "ቋንቋ ወደ እንግሊዝኛ ቀይር" else "Switch language to Amharic")} }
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
                        Page.SETTINGS -> SettingsPage(lang,dark,{dark=it;settingsScope.launch { AppPreferences.setDark(ctx,it); WidgetAppearance.refreshAll(ctx) }},calendarNotificationEnabled,onCalendarNotificationChange,observanceRemindersEnabled,onObservanceRemindersChange,widgetOpacity,{ value -> widgetOpacity=value; settingsScope.launch { AppPreferences.setWidgetOpacity(ctx,value); WidgetAppearance.refreshAll(ctx) } },exportBackup,importBackup,pendingBackupImport,restoreBackup,{ pendingBackupImport=null },pageModifier)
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
    val shape = RoundedCornerShape(EtqenRadii.dock)
    val dockTop = if (dark) Color(0xFF343B4A).copy(alpha = .30f) else Color.White.copy(alpha = .34f)
    val dockBottom = if (dark) Color(0xFF171A22).copy(alpha = .38f) else Color(0xFFE8ECF2).copy(alpha = .28f)
    val edge = if (dark) Color.White.copy(alpha = .28f) else Color.White.copy(alpha = .96f)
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
            .padding(horizontal = 18.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .height(76.dp)
                .shadow(24.dp, shape, clip = false)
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
                        if (dark) Color(0xFFB9C8EF).copy(alpha = .30f) else Color.White.copy(alpha = .72f)
                    } else Color.Transparent,
                    animationSpec = spring(dampingRatio = .76f, stiffness = 420f),
                    label = "dock-selection"
                )
                val iconSize by animateDpAsState(
                    targetValue = if (selected) 26.dp else 22.dp,
                    animationSpec = spring(dampingRatio = .62f, stiffness = 520f),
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
                        .graphicsLayer {
                            scaleX = dockPressScale
                            scaleY = dockPressScale
                            translationY = if (selected) (-1.5f) else 0f
                        }
                        .clip(RoundedCornerShape(24.dp))
                        .background(selectedColor)
                        .selectable(
                            selected = selected,
                            interactionSource = dockInteraction,
                            indication = null,
                            role = Role.Tab,
                            onClick = { onPageSelected(destination) }
                        )
                        .padding(horizontal = 3.dp, vertical = 5.dp),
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
            .padding(start=16.dp,end=16.dp,top=88.dp,bottom=108.dp)
    ) {
        if (upcomingAppointments.isNotEmpty()) {
            Text(if (am) "ቀጣይ ቀጠሮዎች" else "UPCOMING APPOINTMENTS", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Muted, letterSpacing = .7.sp, modifier = Modifier.padding(bottom = 7.dp))
            GlassPanel(Modifier.fillMaxWidth(), RoundedCornerShape(20.dp), dark = MaterialTheme.colorScheme.background.red < .1f) {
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
        GlassPanel(modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(26.dp),dark=MaterialTheme.colorScheme.background.red < .1f) {
            Row(
                verticalAlignment=Alignment.CenterVertically,
                modifier=Modifier.padding(horizontal=10.dp,vertical=7.dp)
            ) {
                IconButton(
                    onClick={ scope.launch { pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0)) } },
                    modifier=Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha=.72f))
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
                    modifier=Modifier.size(42.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha=.72f))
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
                modifier=Modifier.weight(1f)
            ) { Text(if(am)"ዛሬ" else "Today",fontWeight=FontWeight.SemiBold) }
            FilledTonalButton(
                onClick={ plannerReference=selected ?: today; showAppointmentPlanner=true },
                contentPadding=PaddingValues(horizontal=12.dp,vertical=8.dp)
            ) {
                Text(if(am)"ቀጠሮ ያቅዱ" else "Plan",fontSize=12.sp)
            }
            if (appointments.isNotEmpty()) {
                TextButton(onClick={ createCard(appointments) },contentPadding=PaddingValues(horizontal=7.dp)) {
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
                                    val cellShape = RoundedCornerShape(15.dp)
                                    val cellFill by animateColorAsState(
                                        targetValue = when {
                                            isTemporary -> Color(0xFF8A55B5)
                                            isToday -> Forest
                                            isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = if (MaterialTheme.colorScheme.background.red < .1f) .22f else .10f)
                                            else -> Color.Transparent
                                        },
                                        animationSpec = spring(dampingRatio = .78f, stiffness = 500f),
                                        label = "calendar-day-fill"
                                    )
                                    val cellEdge = when {
                                        isTemporary -> Color(0xFFB78AD5)
                                        isToday -> Color.White.copy(alpha=.78f)
                                        isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = .52f)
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
            GlassPanel(Modifier.fillMaxWidth(),RoundedCornerShape(20.dp),dark=MaterialTheme.colorScheme.background.red < .1f) {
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
            GlassPanel(Modifier.fillMaxWidth(),RoundedCornerShape(20.dp),dark=MaterialTheme.colorScheme.background.red < .1f) {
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
                    GlassPanel(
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
    onExportBackup:()->Unit,
    onImportBackup:()->Unit,
    pendingBackup:ParsedEtqenBackup?,
    onRestoreBackup:(Boolean)->Unit,
    onDismissBackup:()->Unit,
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
        Text(if(am)"ዳታ እና ምትኬ" else "DATA & BACKUP",color=Muted,fontSize=11.sp,fontWeight=FontWeight.Bold)
        GlassPanel(modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(22.dp),dark=MaterialTheme.colorScheme.background.red < .1f) {
            Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Text(if(am)"ቀጠሮዎችንና ቅንብሮችን ወደ ፋይል ያስቀምጡ ወይም ከምትኬ ይመልሱ።" else "Export your appointments and app preferences to a file, or restore them from a backup.",fontSize=12.sp,color=Muted)
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick=onExportBackup,modifier=Modifier.weight(1f)) {
                        Text(if(am)"ምትኬ አውጣ" else "Export backup")
                    }
                    Button(onClick=onImportBackup,modifier=Modifier.weight(1f)) {
                        Text(if(am)"ምትኬ መልስ" else "Import backup")
                    }
                }
                Text(if(am)"የምትኬ ፋይሉ በስልክዎ ላይ ይቀመጣል፤ ወደ ደመና በራስ-ሰር አይላክም።" else "Backups stay wherever you save the file. Etqen does not upload them automatically.",fontSize=11.sp,color=Muted)
            }
        }
        pendingBackup?.let { backup ->
            AlertDialog(
                onDismissRequest=onDismissBackup,
                title={ Text(if(am)"ምትኬን መመለስ" else "Restore backup") },
                text={
                    Text(
                        if(am) "በምትኬው ውስጥ ${backup.appointments.size} ቀጠሮዎች አሉ። በመተካት መመለስ ያሉትን ቀጠሮዎች ይተካል፤ ማዋሃድ ግን ተመሳሳይ ID ያላቸውን ያሉትን ይጠብቃል።"
                        else "This backup contains ${backup.appointments.size} appointments. Replace will overwrite the current appointment list. Merge will add backup appointments while keeping existing records with matching IDs."
                    )
                },
                confirmButton={
                    TextButton(onClick={onRestoreBackup(true)}) { Text(if(am)"ተተክቶ መልስ" else "Replace") }
                },
                dismissButton={
                    Row {
                        TextButton(onClick={onRestoreBackup(false)}) { Text(if(am)"አዋህድ" else "Merge") }
                        TextButton(onClick=onDismissBackup) { Text(if(am)"ሰርዝ" else "Cancel") }
                    }
                }
            )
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