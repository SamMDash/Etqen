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
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

internal val Forest = EtqenPalette.primary
internal val Mint = EtqenPalette.lightSurfaceVariant
internal val Muted = EtqenPalette.muted

@Composable
internal fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(24.dp),
    dark: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    // Content groups are intentionally unboxed: the screen itself is the continuous
    // canvas. Reserve refractive glass for floating navigation and tactile controls.
    Column(modifier = modifier, content = content)
}


private enum class Page { TODAY, CALENDAR, CONVERT, SETTINGS }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { EtqenApp() } }
}

@OptIn(ExperimentalMaterial3Api::class)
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
    val chromeBackdrop = rememberLayerBackdrop()
    val panelBackdrop = rememberLayerBackdrop()
    val glassMotion = remember { LiquidGlassMotion() }
    MaterialTheme(colorScheme=scheme) {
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
      CompositionLocalProvider(
        LocalTextStyle provides LocalTextStyle.current.copy(fontFamily=if(lang==Lang.AM) FontFamily.Serif else FontFamily.SansSerif),
        LocalLiquidGlassMotion provides glassMotion
      ) {
        Scaffold(
            containerColor = scheme.background,
            topBar={ TopAppBar(
                modifier = Modifier.background(scheme.background),
                // The Backdrop renderer supplies the live glass; Material3 must stay transparent
                // so it cannot paint an opaque surface over the sampled page content.
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = scheme.background,
                    scrolledContainerColor = scheme.background,
                    navigationIconContentColor = scheme.onBackground,
                    titleContentColor = scheme.onBackground,
                    actionIconContentColor = scheme.onBackground
                ),
                title={ Column { Text("Etqen",fontWeight=FontWeight.Bold,fontSize=22.sp,letterSpacing=(-.4).sp); Text(if(lang==Lang.AM)"የኢትዮጵያ ቀን መቁጠሪያ" else "ETHIOPIAN CALENDAR",fontSize=10.sp,color=Muted,letterSpacing=1.1.sp) } },
                actions={ IconButton(onClick={lang=if(lang==Lang.AM)Lang.EN else Lang.AM;settingsScope.launch { AppPreferences.setLanguage(ctx,lang.name); WidgetAppearance.refreshAll(ctx); CalendarNotification.refresh(ctx) }}){Icon(Icons.Default.Language, if (lang == Lang.AM) "ቋንቋ ወደ እንግሊዝኛ ቀይር" else "Switch language to Amharic")} }
            ) },
            bottomBar={ LiquidGlassDock(page=page, onPageSelected={ page=it }, lang=lang, dark=dark, backdrop=chromeBackdrop) }
        ) { _ ->
            val glowA = if (dark) Color(0xFF626D85).copy(alpha = .20f) else Color(0xFFC9D2E0).copy(alpha = .76f)
            val glowB = if (dark) Color(0xFF555D70).copy(alpha = .16f) else Color(0xFFE2E6ED).copy(alpha = .90f)
            // The chrome recorder encloses both the live page and its background so
            // the top bar and dock sample the exact pixels moving beneath them.
            Box(Modifier.fillMaxSize().layerBackdrop(chromeBackdrop)) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .layerBackdrop(panelBackdrop)
                ) {
                    Box(Modifier.fillMaxSize().background(scheme.background))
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
                CompositionLocalProvider(LocalGlassBackdrop provides panelBackdrop) {
                    val pageModifier = Modifier.fillMaxSize().liquidGlassScrollTracking(glassMotion)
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
    backdrop: Backdrop
) {
    val shape = RoundedCornerShape(EtqenRadii.dock)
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
                .liquidGlassChrome(backdrop = backdrop, dark = dark, shape = shape, tintAlpha = 0.12f)
                .padding(horizontal = 7.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { (destination, icon, label) ->
                val selected = page == destination
                val selectedProgress by animateFloatAsState(
                    targetValue = if (selected) 1f else 0f,
                    animationSpec = spring(dampingRatio = .78f, stiffness = 420f),
                    label = "dock-selection-progress"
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
                        // The selected item is a material accent INSIDE the dock,
                        // not a second backdrop surface. This avoids glass-on-glass
                        // double sampling and lets the outer dock remain one lens.
                        .then(
                            if (selectedProgress > 0.001f) {
                                Modifier
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.White.copy(alpha = 0.30f * selectedProgress),
                                                Color.White.copy(alpha = 0.09f * selectedProgress),
                                                Color.Transparent
                                            )
                                        ),
                                        RoundedCornerShape(24.dp)
                                    )
                                    .border(
                                        BorderStroke(
                                            0.8.dp,
                                            Brush.verticalGradient(
                                                listOf(
                                                    Color.White.copy(alpha = 0.48f * selectedProgress),
                                                    Color.White.copy(alpha = 0.04f * selectedProgress)
                                                )
                                            )
                                        ),
                                        RoundedCornerShape(24.dp)
                                    )
                            } else Modifier
                        )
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

