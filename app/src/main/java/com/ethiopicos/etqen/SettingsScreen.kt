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

@Composable internal fun SettingsPage(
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
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start=20.dp,end=20.dp,top=20.dp,bottom=108.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
        Text(if(am)"ቅንብሮች" else "Settings",fontSize=26.sp,fontWeight=FontWeight.Bold)
        Text(if(am)"ገጽታ" else "APPEARANCE",color=Muted,fontSize=11.sp,fontWeight=FontWeight.Bold)
        ContentSection(modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(22.dp),dark=MaterialTheme.colorScheme.background.red < .1f) {
            Row(Modifier.fillMaxWidth().padding(16.dp),verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if(am)"ጨለማ ገጽታ" else "Dark appearance",fontWeight=FontWeight.SemiBold)
                    Text(if(am)"የመተግበሪያውን ገጽታ ቀይር" else "Use a darker color scheme",fontSize=12.sp,color=Muted)
                }
                Switch(checked=dark,onCheckedChange=onDark,modifier=Modifier.liquidGlassControl(dark,CircleShape,0.045f))
            }
        }
        Text(if(am)"የዊጀት ገጽታ" else "WIDGET APPEARANCE",color=Muted,fontSize=11.sp,fontWeight=FontWeight.Bold)
        ContentSection(modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(22.dp),dark=MaterialTheme.colorScheme.background.red < .1f) {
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
        ContentSection(modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(22.dp),dark=MaterialTheme.colorScheme.background.red < .1f) {
            Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if(am)"በሁኔታ አሞሌና በመቆለፊያ ስክሪን ቀኑን አሳይ" else "Persistent calendar date",fontWeight=FontWeight.SemiBold)
                        Text(if(am)"የኢትዮጵያና የጎርጎርዮሳዊ ቀንን በማሳወቂያ ያሳያል" else "Keep both Ethiopian and Gregorian dates visible in a quiet notification",fontSize=12.sp,color=Muted)
                    }
                    Switch(checked=calendarNotificationEnabled,onCheckedChange=onCalendarNotificationChange,modifier=Modifier.liquidGlassControl(dark,CircleShape,0.045f))
                }
                Text(
                    if(am)"ትንሽ አዶ በሁኔታ አሞሌ ይታያል፤ ሙሉ ቀኑ በማሳወቂያ እና በመቆለፊያ ስክሪን ላይ ይታያል። የመቆለፊያ ስክሪን ማሳያ በAndroid ቅንብሮች ሊገደብ ይችላል።"
                    else "A small icon appears in the status bar; the full date appears in the notification and can appear on the lock screen. Android lock-screen notification settings may control what is visible.",
                    fontSize=11.sp,color=Muted
                )
            }
        }
        Text(if(am)"የበዓላት ማሳሰቢያ" else "OBSERVANCE REMINDERS",color=Muted,fontSize=11.sp,fontWeight=FontWeight.Bold)
        ContentSection(modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(22.dp),dark=MaterialTheme.colorScheme.background.red < .1f) {
            Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if(am)"የበዓላት ማሳሰቢያዎች" else "Remind me about observances",fontWeight=FontWeight.SemiBold)
                        Text(if(am)"በበዓሉ ቀን ጠዋት 8:00 ማሳወቂያ ይላካል" else "Get a notification at 8:00 AM on the observance day",fontSize=12.sp,color=Muted)
                    }
                    Switch(checked=observanceRemindersEnabled,onCheckedChange=onObservanceRemindersChange,modifier=Modifier.liquidGlassControl(dark,CircleShape,0.045f))
                }
                Text(
                    if(am)"የኦርቶዶክስ በዓላት፣ ጾሞች እና የሕዝብ በዓላት። ማሳሰቢያዎች በስልኩ ላይ ይታቀዳሉ፤ ኢንተርኔት አያስፈልግም።"
                    else "Includes Orthodox feasts, fasts and public holidays. Reminders are scheduled on-device and work offline.",
                    fontSize=11.sp,color=Muted
                )
            }
        }
        Text(if(am)"ዳታ እና ምትኬ" else "DATA & BACKUP",color=Muted,fontSize=11.sp,fontWeight=FontWeight.Bold)
        ContentSection(modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(22.dp),dark=MaterialTheme.colorScheme.background.red < .1f) {
            Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Text(if(am)"ቀጠሮዎችንና ቅንብሮችን ወደ ፋይል ያስቀምጡ ወይም ከምትኬ ይመልሱ።" else "Export your appointments and app preferences to a file, or restore them from a backup.",fontSize=12.sp,color=Muted)
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick=onExportBackup,modifier=Modifier.weight(1f).liquidGlassControl(MaterialTheme.colorScheme.background.red < .1f, RoundedCornerShape(16.dp), 0.07f)) {
                        Text(if(am)"ምትኬ አውጣ" else "Export backup")
                    }
                    Button(onClick=onImportBackup,modifier=Modifier.weight(1f).liquidGlassControl(MaterialTheme.colorScheme.background.red < .1f, RoundedCornerShape(16.dp), 0.07f),colors=ButtonDefaults.buttonColors(containerColor=MaterialTheme.colorScheme.primary.copy(alpha=0.16f),contentColor=MaterialTheme.colorScheme.onSurface)) {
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
        ContentSection(modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(22.dp),dark=MaterialTheme.colorScheme.background.red < .1f) {
            Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                Text("Etqen",fontWeight=FontWeight.Bold,fontSize=18.sp)
                Text("Version " + BuildConfig.VERSION_NAME,color=Muted,fontSize=12.sp)
                Text(if(am)"የኢትዮጵያ እና የጎርጎርዮሳዊ ቀን አቆጣጠር።" else "Two calendars, one clear view. Built to work offline.",fontSize=13.sp)
                Text(if(am)"የሃይማኖታዊ በዓላት ቀናት በተለያዩ ዓመታት ሊለያዩ ይችላሉ።" else "Selected movable observances are estimates; confirm liturgical dates with an EOTC calendar.",fontSize=11.sp,color=Muted)
            }
        }
    }
}
