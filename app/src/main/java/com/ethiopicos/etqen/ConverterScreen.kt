package com.ethiopicos.etqen

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ethiopicos.etqen.core.calendar.EtCalendar
import com.ethiopicos.etqen.core.calendar.EtDate
import com.ethiopicos.etqen.core.localization.Lang
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun Converter(
    lang: Lang,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(top = 104.dp, bottom = 112.dp)
) {
    val context = LocalContext.current
    val dark = LocalIsDarkTheme.current
    val today = remember { EtCalendar.today() }
    val initialGregorianDate = remember { EtCalendar.formatGregorianIso(Date()) }
    var year by rememberSaveable { mutableStateOf(today.year.toString()) }
    var month by rememberSaveable { mutableStateOf(today.month.toString()) }
    var day by rememberSaveable { mutableStateOf(today.day.toString()) }
    var gregorianInput by rememberSaveable { mutableStateOf(initialGregorianDate) }
    var gregorianResult by rememberSaveable { mutableStateOf("") }
    var gregorianDelta by rememberSaveable { mutableStateOf("") }
    var ethiopianResult by rememberSaveable { mutableStateOf("") }
    var ethiopianDelta by rememberSaveable { mutableStateOf("") }
    var ethiopianError by rememberSaveable { mutableStateOf("") }
    var gregorianError by rememberSaveable { mutableStateOf("") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
        focusedLabelColor = MaterialTheme.colorScheme.primary
    )

    fun formatDelta(target: EtDate): String {
        val diff = today.daysUntil(target)
        return when {
            diff == 0L -> lang.pick("ዛሬ", "Today")
            diff == 1L -> lang.pick("ነገ", "Tomorrow")
            diff == -1L -> lang.pick("ትናንት", "Yesterday")
            diff > 1L -> lang.pick("ከ$diff ቀን በኋላ", "In $diff days")
            else -> lang.pick("ከ${-diff} ቀን በፊት", "${-diff} days ago")
        }
    }

    fun applyPreset(target: EtDate) {
        year = target.year.toString()
        month = target.month.toString()
        day = target.day.toString()
        ethiopianError = ""
        gregorianResult = EtCalendar.formatGregorianLong(EtCalendar.to(target))
        gregorianDelta = formatDelta(target)
    }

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
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(lang.pick("የቀን መቀየሪያ", "Date converter"), fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Text(
                lang.pick(
                    "በሁለቱ የቀን አቆጣጠሮች መካከል ቀን ይቀይሩ",
                    "Convert dates between the Ethiopian and Gregorian calendars"
                ),
                color = Muted,
                fontSize = 13.sp
            )
        }

        // Quick preset chips
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                lang.pick("ዛሬ", "Today") to today,
                lang.pick("+1 ሳምንት", "+1 week") to today.plusDays(7),
                lang.pick("+1 ወር", "+1 month") to today.plusDays(30),
                lang.pick("እንቁጣጣሽ", "New Year") to EtDate(today.year + 1, 1, 1)
            ).forEach { (label, target) ->
                TextButton(
                    onClick = { applyPreset(target) },
                    modifier = Modifier.liquidGlassControl(dark, RoundedCornerShape(16.dp)),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        ContentSection(Modifier.fillMaxWidth(), RoundedCornerShape(26.dp), dark = dark) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        lang.pick("ኢትዮጵያዊ → ጎርጎርዮሳዊ", "ETHIOPIAN TO GREGORIAN"),
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        lang.pick("የኢትዮጵያን ቀን ያስገቡ", "Enter an Ethiopian date"),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField(
                        lang.pick("ዓመት", "Year"),
                        year,
                        { year = it; ethiopianError = ""; gregorianResult = ""; gregorianDelta = "" },
                        Modifier.weight(1.2f)
                    )
                    NumField(
                        lang.pick("ወር", "Month"),
                        month,
                        { month = it; ethiopianError = ""; gregorianResult = ""; gregorianDelta = "" },
                        Modifier.weight(1f)
                    )
                    NumField(
                        lang.pick("ቀን", "Day"),
                        day,
                        { day = it; ethiopianError = ""; gregorianResult = ""; gregorianDelta = "" },
                        Modifier.weight(0.8f)
                    )
                }
                Button(
                    onClick = {
                        try {
                            val date = EtDate(year.toInt(), month.toInt(), day.toInt())
                            gregorianResult = EtCalendar.formatGregorianLong(EtCalendar.to(date))
                            gregorianDelta = formatDelta(date)
                            ethiopianError = ""
                        } catch (_: Exception) {
                            gregorianResult = ""
                            gregorianDelta = ""
                            ethiopianError = lang.pick("ትክክለኛ የኢትዮጵያ ቀን ያስገቡ", "Enter a valid Ethiopian date")
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp).liquidGlassControl(dark, RoundedCornerShape(16.dp)),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Text(lang.pick("ወደ ጎርጎርዮሳዊ ቀይር", "Convert to Gregorian"), fontWeight = FontWeight.SemiBold)
                }
                if (ethiopianError.isNotEmpty()) {
                    Text(ethiopianError, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
                if (gregorianResult.isNotEmpty()) {
                    ResultBox(
                        label = lang.pick("የጎርጎርዮሳዊ ውጤት", "GREGORIAN DATE"),
                        value = gregorianResult,
                        subtitle = gregorianDelta,
                        lang = lang,
                        context = context
                    )
                }
            }
        }

        ContentSection(Modifier.fillMaxWidth(), RoundedCornerShape(26.dp), dark = dark) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        lang.pick("ጎርጎርዮሳዊ → ኢትዮጵያዊ", "GREGORIAN TO ETHIOPIAN"),
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        lang.pick("የጎርጎርዮሳዊን ቀን ያስገቡ", "Enter a Gregorian date"),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                OutlinedTextField(
                    value = gregorianInput,
                    onValueChange = { gregorianInput = it; gregorianError = ""; ethiopianResult = ""; ethiopianDelta = "" },
                    modifier = Modifier.fillMaxWidth().liquidGlassControl(dark, RoundedCornerShape(16.dp)),
                    label = { Text("YYYY-MM-DD") },
                    placeholder = { Text(initialGregorianDate) },
                    singleLine = true,
                    colors = fieldColors
                )
                Button(
                    onClick = {
                        try {
                            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                                isLenient = false
                                timeZone = EtCalendar.addisZone()
                            }
                            val position = ParsePosition(0)
                            val parsed = parser.parse(gregorianInput, position)
                            if (parsed == null || position.index != gregorianInput.length) {
                                throw IllegalArgumentException("Invalid date")
                            }
                            val converted = EtCalendar.from(parsed)
                            ethiopianResult = EtCalendar.format(converted, lang)
                            ethiopianDelta = formatDelta(converted)
                            gregorianError = ""
                        } catch (_: Exception) {
                            ethiopianResult = ""
                            ethiopianDelta = ""
                            gregorianError = lang.pick(
                                "ቀኑን በYYYY-MM-DD ቅርጽ ያስገቡ",
                                "Enter a valid date in YYYY-MM-DD format"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp).liquidGlassControl(dark, RoundedCornerShape(16.dp)),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.86f)
                    )
                ) {
                    Text(lang.pick("ወደ ኢትዮጵያ ቀይር", "Convert to Ethiopian"), fontWeight = FontWeight.SemiBold)
                }
                if (gregorianError.isNotEmpty()) {
                    Text(gregorianError, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
                if (ethiopianResult.isNotEmpty()) {
                    ResultBox(
                        label = lang.pick("የኢትዮጵያ ውጤት", "ETHIOPIAN DATE"),
                        value = ethiopianResult,
                        subtitle = ethiopianDelta,
                        lang = lang,
                        context = context
                    )
                }
            }
        }

        Text(
            lang.pick(
                "ሁሉም ስሌቶች በአፍሪካ/አዲስ_አበባ የሰዓት ክልል ይከናወናሉ።",
                "All calendar calculations use the Africa/Addis_Ababa time zone."
            ),
            color = Muted,
            fontSize = 11.sp
        )
    }
}

@Composable
internal fun NumField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier
) {
    val dark = LocalIsDarkTheme.current
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.filter(Char::isDigit).take(4)) },
        modifier = modifier.liquidGlassControl(dark, RoundedCornerShape(14.dp)),
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
    )
}

@Composable
internal fun ResultBox(
    label: String,
    value: String,
    subtitle: String = "",
    lang: Lang = Lang.EN,
    context: Context = LocalContext.current
) {
    val dark = LocalIsDarkTheme.current
    ContentSection(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        dark = dark
    ) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    label,
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp
                )
                Text(
                    value,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
                if (subtitle.isNotEmpty()) {
                    Text(
                        subtitle,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            IconButton(
                modifier = Modifier.size(38.dp).liquidGlassControl(dark, RoundedCornerShape(12.dp)),
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Etqen date", value))
                    Toast.makeText(
                        context,
                        lang.pick("ቀኑ ተቀድቷል", "Date copied"),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            ) {
                Icon(Icons.Default.ContentCopy, lang.pick("ቅዳ", "Copy"), modifier = Modifier.size(18.dp))
            }
            IconButton(
                modifier = Modifier.size(38.dp).liquidGlassControl(dark, RoundedCornerShape(12.dp)),
                onClick = {
                    val send = Intent(Intent.ACTION_SEND)
                        .setType("text/plain")
                        .putExtra(Intent.EXTRA_TEXT, "Etqen • $value")
                    context.startActivity(Intent.createChooser(send, lang.pick("ቀኑን አጋራ", "Share date")))
                }
            ) {
                Icon(Icons.Default.Share, lang.pick("አጋራ", "Share"), modifier = Modifier.size(18.dp))
            }
        }
    }
}
