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
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable internal fun Converter(lang:Lang,modifier:Modifier=Modifier) {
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
                    modifier = Modifier.fillMaxWidth().height(52.dp).liquidGlassControl(isDark, RoundedCornerShape(16.dp)),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f), contentColor = MaterialTheme.colorScheme.onSurface)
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
                    modifier = Modifier.fillMaxWidth().liquidGlassControl(isDark, RoundedCornerShape(16.dp), 0.06f),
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
@Composable internal fun NumField(label:String,value:String,onChange:(String)->Unit,modifier:Modifier){OutlinedTextField(value,{onChange(it.filter(Char::isDigit).take(4))},modifier.liquidGlassControl(MaterialTheme.colorScheme.background.red < .1f, RoundedCornerShape(14.dp), 0.055f),label={Text(label)},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))}
@Composable internal fun ResultBox(label:String,value:String){GlassPanel(modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(20.dp),dark=MaterialTheme.colorScheme.background.red < .1f){Column(Modifier.padding(18.dp)){Text(label,color=MaterialTheme.colorScheme.secondary,fontSize=12.sp);Text(value,color=MaterialTheme.colorScheme.onSurface,fontWeight=FontWeight.Bold,fontSize=20.sp)}}}
