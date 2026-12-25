package com.ethiopicos.etqen

import android.animation.ValueAnimator
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.datastore.preferences.core.emptyPreferences
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ethiopicos.etqen.core.calendar.EtDate
import com.ethiopicos.etqen.core.localization.Lang
import com.ethiopicos.etqen.core.preferences.AppPreferences
import com.ethiopicos.etqen.data.backup.EtqenBackupManager
import com.ethiopicos.etqen.data.backup.ParsedEtqenBackup
import com.ethiopicos.etqen.widget.WidgetAppearance
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal val Forest = EtqenPalette.primary
internal val Mint = EtqenPalette.lightSurfaceVariant
internal val Muted = EtqenPalette.muted

/**
 * Glass content container using the exact same Liquid Glass material as chrome
 * and interactive controls.
 */
@Composable
internal fun ContentSection(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(EtqenRadii.card),
    dark: Boolean = LocalIsDarkTheme.current,
    content: @Composable ColumnScope.() -> Unit
) {
    LiquidGlassCard(
        modifier = modifier,
        shape = shape,
        dark = dark,
        tintAlpha = LiquidGlassTokens.CARD_TINT_ALPHA,
        content = content
    )
}

private enum class Page { TODAY, CALENDAR, CONVERT, SETTINGS }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContent { EtqenApp() }
    }
}

@Composable
private fun EtqenApp() {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("etqen", Context.MODE_PRIVATE) }
    val settings by AppPreferences.flow(ctx).collectAsState(initial = emptyPreferences())
    val settingsScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var animationsEnabled by remember { mutableStateOf(ValueAnimator.areAnimatorsEnabled()) }
    var notificationPermissionGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < 33 ||
                ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
        )
    }
    var calendarNotificationEnabled by rememberSaveable {
        mutableStateOf(prefs.getBoolean("calendar_notification_enabled", false))
    }
    var observanceRemindersEnabled by rememberSaveable {
        mutableStateOf(ObservanceReminders.isEnabled(ctx))
    }
    var widgetOpacity by rememberSaveable {
        mutableIntStateOf(prefs.getInt("widget_background_opacity", 100))
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationPermissionGranted = granted
        calendarNotificationEnabled = granted
        CalendarNotification.setEnabled(ctx, granted)
        settingsScope.launch { AppPreferences.setCalendarNotification(ctx, granted) }
    }
    val reminderPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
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
            ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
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
            ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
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
                animationsEnabled = ValueAnimator.areAnimatorsEnabled()
                val allowed = Build.VERSION.SDK_INT < 33 ||
                    ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
                    android.content.pm.PackageManager.PERMISSION_GRANTED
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
            override fun onReceive(context: Context?, intent: Intent?) {
                dateRefreshToken++
            }
        }
        if (Build.VERSION.SDK_INT >= 33) {
            ctx.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            ctx.registerReceiver(receiver, filter)
        }
        onDispose { ctx.unregisterReceiver(receiver) }
    }

    var lang by rememberSaveable {
        mutableStateOf(if (prefs.getString("lang", "AM") == "EN") Lang.EN else Lang.AM)
    }
    var page by rememberSaveable { mutableStateOf(Page.TODAY) }
    var temporaryDateMarks by remember { mutableStateOf<Set<EtDate>>(emptySet()) }
    var dark by rememberSaveable { mutableStateOf(prefs.getBoolean("dark", false)) }
    var pendingBackupExport by remember { mutableStateOf<String?>(null) }
    var pendingBackupImport by remember { mutableStateOf<ParsedEtqenBackup?>(null) }

    val toggleLanguage: () -> Unit = {
        val next = if (lang == Lang.AM) Lang.EN else Lang.AM
        lang = next
        settingsScope.launch {
            AppPreferences.setLanguage(ctx, next.name)
            WidgetAppearance.refreshAll(ctx)
            CalendarNotification.refresh(ctx)
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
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
                    Toast.makeText(
                        ctx,
                        lang.pick("ምትኬው ተቀምጧል", "Backup saved successfully"),
                        Toast.LENGTH_LONG
                    ).show()
                } catch (error: Exception) {
                    Toast.makeText(ctx, error.message ?: "Could not save backup", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    val importBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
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
                    if (!backup.preferences.calendarNotificationEnabled) {
                        CalendarNotification.setEnabled(ctx, false)
                    } else if (notificationPermissionGranted) {
                        CalendarNotification.setEnabled(ctx, true)
                    }
                    if (!backup.preferences.observanceRemindersEnabled) {
                        ObservanceReminders.setEnabled(ctx, false)
                    } else if (notificationPermissionGranted) {
                        ObservanceReminders.setEnabled(ctx, true)
                    }
                    AppointmentReminders.scheduleAll(ctx)
                    WidgetAppearance.refreshAll(ctx)
                    Toast.makeText(
                        ctx,
                        lang.pick("መረጃው ተመልሷል", "Backup restored successfully"),
                        Toast.LENGTH_LONG
                    ).show()
                } catch (error: Exception) {
                    Toast.makeText(ctx, error.message ?: "Could not restore backup", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    LaunchedEffect(ctx) { AppPreferences.migrateLegacy(ctx) }
    LaunchedEffect(settings, notificationPermissionGranted) {
        settings[AppPreferences.Keys.LANGUAGE]?.let { lang = if (it == "EN") Lang.EN else Lang.AM }
        settings[AppPreferences.Keys.DARK]?.let { dark = it }
        settings[AppPreferences.Keys.WIDGET_OPACITY]?.let { widgetOpacity = it }
        settings[AppPreferences.Keys.CALENDAR_NOTIFICATION]?.let {
            calendarNotificationEnabled = it && notificationPermissionGranted
        }
        settings[AppPreferences.Keys.OBSERVANCE_REMINDERS]?.let {
            observanceRemindersEnabled = it && notificationPermissionGranted
        }
    }

    val scheme = if (dark) {
        darkColorScheme(
            primary = EtqenPalette.darkPrimary,
            secondary = EtqenPalette.darkSecondary,
            tertiary = EtqenPalette.darkTertiary,
            background = EtqenPalette.darkCanvas,
            surface = EtqenPalette.darkSurface,
            surfaceVariant = EtqenPalette.darkSurfaceVariant,
            onSurface = EtqenPalette.darkText,
            onBackground = EtqenPalette.darkText,
            outline = EtqenPalette.darkOutline
        )
    } else {
        lightColorScheme(
            primary = EtqenPalette.primary,
            secondary = EtqenPalette.secondary,
            tertiary = EtqenPalette.tertiary,
            background = EtqenPalette.lightCanvas,
            surface = EtqenPalette.lightSurface,
            surfaceVariant = EtqenPalette.lightSurfaceVariant,
            onSurface = EtqenPalette.lightText,
            onBackground = EtqenPalette.lightText,
            outline = EtqenPalette.lightOutline
        )
    }

    val backgroundBackdrop = rememberLayerBackdrop()
    val chromeBackdrop = rememberLayerBackdrop()
    val glassMotion = remember { LiquidGlassMotion() }

    MaterialTheme(colorScheme = scheme) {
        SideEffect {
            (ctx as? Activity)?.window?.let { window ->
                window.statusBarColor = Color.Transparent.toArgb()
                window.navigationBarColor = Color.Transparent.toArgb()
                WindowInsetsControllerCompat(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
        }

        CompositionLocalProvider(
            LocalTextStyle provides LocalTextStyle.current.copy(
                fontFamily = if (lang == Lang.AM) FontFamily.Serif else FontFamily.SansSerif
            ),
            LocalIsDarkTheme provides dark,
            LocalLiquidGlassMotion provides glassMotion,
            LocalGlassBackdrop provides backgroundBackdrop,
            LocalChromeGlassBackdrop provides chromeBackdrop,
            LocalGlassAnimationsEnabled provides animationsEnabled
        ) {
            val contentPadding = PaddingValues(top = 104.dp, bottom = 112.dp)

            Box(Modifier.fillMaxSize().background(scheme.background)) {
                // Capture layer 1: atmospheric background canvas sampled by in-page cards & controls.
                Box(
                    Modifier
                        .fillMaxSize()
                        .layerBackdrop(backgroundBackdrop)
                ) {
                    Box(Modifier.fillMaxSize().background(scheme.background))
                    Box(
                        Modifier
                            .offset(x = (-140).dp, y = 70.dp)
                            .size(380.dp)
                            .background(
                                Brush.radialGradient(
                                    listOf(
                                        if (dark) EtqenPalette.darkGlowPrimary else EtqenPalette.lightGlowPrimary,
                                        Color.Transparent
                                    )
                                ),
                                CircleShape
                            )
                    )
                    Box(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 130.dp, y = (-100).dp)
                            .size(420.dp)
                            .background(
                                Brush.radialGradient(
                                    listOf(
                                        if (dark) EtqenPalette.darkGlowSecondary else EtqenPalette.lightGlowSecondary,
                                        Color.Transparent
                                    )
                                ),
                                CircleShape
                            )
                    )
                    Box(
                        Modifier
                            .align(Alignment.CenterStart)
                            .offset(x = (-90).dp, y = 80.dp)
                            .size(300.dp)
                            .background(
                                Brush.radialGradient(
                                    listOf(
                                        if (dark) EtqenPalette.darkGlowTertiary else EtqenPalette.lightGlowTertiary,
                                        Color.Transparent
                                    )
                                ),
                                CircleShape
                            )
                    )
                }

                // Capture layer 2: background + live scrolling page content sampled by top bar, dock, and dialogs.
                Box(
                    Modifier
                        .fillMaxSize()
                        .layerBackdrop(chromeBackdrop)
                ) {
                    val pageModifier = Modifier
                        .fillMaxSize()
                        .liquidGlassScrollTracking(glassMotion)
                    when (page) {
                        Page.TODAY -> Today(
                            lang = lang,
                            modifier = pageModifier,
                            contentPadding = contentPadding,
                            refreshToken = dateRefreshToken,
                            onOpenCalendar = { page = Page.CALENDAR },
                            onOpenConverter = { page = Page.CONVERT }
                        )
                        Page.CALENDAR -> CalendarPage(
                            lang = lang,
                            modifier = pageModifier,
                            contentPadding = contentPadding,
                            refreshToken = dateRefreshToken,
                            temporaryMarks = temporaryDateMarks,
                            onTemporaryMarksChange = { temporaryDateMarks = it }
                        )
                        Page.CONVERT -> Converter(
                            lang = lang,
                            modifier = pageModifier,
                            contentPadding = contentPadding
                        )
                        Page.SETTINGS -> SettingsPage(
                            lang = lang,
                            dark = dark,
                            onDark = {
                                dark = it
                                settingsScope.launch {
                                    AppPreferences.setDark(ctx, it)
                                    WidgetAppearance.refreshAll(ctx)
                                }
                            },
                            onToggleLanguage = toggleLanguage,
                            calendarNotificationEnabled = calendarNotificationEnabled,
                            onCalendarNotificationChange = onCalendarNotificationChange,
                            observanceRemindersEnabled = observanceRemindersEnabled,
                            onObservanceRemindersChange = onObservanceRemindersChange,
                            widgetOpacity = widgetOpacity,
                            onWidgetOpacityChange = { value ->
                                widgetOpacity = value
                                settingsScope.launch {
                                    AppPreferences.setWidgetOpacity(ctx, value)
                                    WidgetAppearance.refreshAll(ctx)
                                }
                            },
                            onExportBackup = exportBackup,
                            onImportBackup = importBackup,
                            pendingBackup = pendingBackupImport,
                            onRestoreBackup = restoreBackup,
                            onDismissBackup = { pendingBackupImport = null },
                            modifier = pageModifier,
                            contentPadding = contentPadding
                        )
                    }
                }

                // Floating glass header sampling live scrolling content underneath it.
                LiquidGlassTopBar(
                    lang = lang,
                    dark = dark,
                    backdrop = chromeBackdrop,
                    onToggleLanguage = toggleLanguage,
                    modifier = Modifier.align(Alignment.TopCenter)
                )

                // Floating glass navigation dock sampling live scrolling content underneath it.
                LiquidGlassDock(
                    page = page,
                    onPageSelected = { page = it },
                    lang = lang,
                    dark = dark,
                    backdrop = chromeBackdrop,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}

@Composable
private fun LiquidGlassTopBar(
    lang: Lang,
    dark: Boolean,
    backdrop: Backdrop,
    onToggleLanguage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(EtqenRadii.dock)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .shadow(14.dp, shape, clip = false)
                .clip(shape)
                .liquidGlassChrome(
                    backdrop = backdrop,
                    dark = dark,
                    shape = shape,
                    tintAlpha = LiquidGlassTokens.CHROME_TINT_ALPHA,
                    interactiveShift = false
                )
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Etqen",
                    fontWeight = FontWeight.Bold,
                    fontSize = 21.sp,
                    letterSpacing = (-0.4).sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = lang.pick("የኢትዮጵያ ቀን መቁጠሪያ", "ETHIOPIAN CALENDAR"),
                    fontSize = 10.sp,
                    color = Muted,
                    letterSpacing = 1.1.sp
                )
            }
            IconButton(
                modifier = Modifier
                    .size(42.dp)
                    .liquidGlassChrome(
                        backdrop = backdrop,
                        dark = dark,
                        shape = CircleShape,
                        tintAlpha = LiquidGlassTokens.CONTROL_TINT_ALPHA,
                        interactiveShift = false
                    ),
                onClick = onToggleLanguage
            ) {
                Icon(
                    imageVector = Icons.Default.Language,
                    contentDescription = lang.pick("ቋንቋ ወደ እንግሊዝኛ ቀይር", "Switch language to Amharic"),
                    tint = MaterialTheme.colorScheme.onBackground
                )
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
    backdrop: Backdrop,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(EtqenRadii.dock)
    val lensShape = RoundedCornerShape(22.dp)
    val inactive = if (dark) Color(0xFFADB4C3) else Color(0xFF687386)
    val active = if (dark) Color(0xFFE6ECFF) else Forest
    val animationsEnabled = LocalGlassAnimationsEnabled.current
    val items = listOf(
        Triple(Page.TODAY, Icons.Default.Home, lang.pick("ዛሬ", "Today")),
        Triple(Page.CALENDAR, Icons.Default.CalendarMonth, lang.pick("ቀን መቁጠሪያ", "Calendar")),
        Triple(Page.CONVERT, Icons.Default.SwapHoriz, lang.pick("ቀይር", "Convert")),
        Triple(Page.SETTINGS, Icons.Default.Settings, lang.pick("ቅንብሮች", "Settings"))
    )
    val selectedIndex = items.indexOfFirst { it.first == page }.coerceAtLeast(0)
    val lensPosition by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = if (animationsEnabled) spring(dampingRatio = 0.72f, stiffness = 360f) else spring(stiffness = 10_000f),
        label = "dock-lens-position"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .height(74.dp)
                .shadow(22.dp, shape, clip = false)
                .clip(shape)
                .liquidGlassChrome(
                    backdrop = backdrop,
                    dark = dark,
                    shape = shape,
                    tintAlpha = LiquidGlassTokens.CHROME_TINT_ALPHA
                )
        ) {
            val itemWidth = maxWidth / items.size
            // One independent refractive lens travels between tabs using the exact same glass stack.
            Box(
                modifier = Modifier
                    .offset(x = itemWidth * lensPosition)
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .width(itemWidth - 8.dp)
                    .fillMaxHeight()
                    .liquidGlassChrome(
                        backdrop = backdrop,
                        dark = dark,
                        shape = lensShape,
                        tintAlpha = 0.06f,
                        interactiveShift = false
                    )
                    .border(
                        width = 0.8.dp,
                        brush = Brush.verticalGradient(
                            if (dark) listOf(EtqenPalette.glassDarkBorderTop, EtqenPalette.glassDarkBorderBottom)
                            else listOf(EtqenPalette.glassLightBorderTop, EtqenPalette.glassLightBorderBottom)
                        ),
                        shape = lensShape
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 7.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { (destination, icon, label) ->
                    val selected = page == destination
                    val iconSize by animateDpAsState(
                        targetValue = if (selected) 26.dp else 22.dp,
                        animationSpec = spring(dampingRatio = 0.62f, stiffness = 520f),
                        label = "dock-icon-size"
                    )
                    val tint by animateColorAsState(
                        targetValue = if (selected) active else inactive,
                        animationSpec = spring(stiffness = 500f),
                        label = "dock-icon-tint"
                    )
                    val interaction = remember(destination) { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    val pressScale by animateFloatAsState(
                        targetValue = if (pressed && animationsEnabled) 0.90f else 1f,
                        animationSpec = spring(dampingRatio = 0.54f, stiffness = 700f),
                        label = "dock-tab-press"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .graphicsLayer {
                                scaleX = pressScale
                                scaleY = pressScale
                                translationY = if (selected) -1.5f else 0f
                            }
                            .clip(RoundedCornerShape(22.dp))
                            .selectable(
                                selected = selected,
                                interactionSource = interaction,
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
}
