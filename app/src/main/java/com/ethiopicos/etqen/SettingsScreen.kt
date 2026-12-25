package com.ethiopicos.etqen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ethiopicos.etqen.core.calendar.EtCalendar
import com.ethiopicos.etqen.core.localization.Lang
import com.ethiopicos.etqen.data.backup.ParsedEtqenBackup

@Composable
internal fun SettingsPage(
    lang: Lang,
    dark: Boolean,
    onDark: (Boolean) -> Unit,
    onToggleLanguage: () -> Unit,
    calendarNotificationEnabled: Boolean,
    onCalendarNotificationChange: (Boolean) -> Unit,
    observanceRemindersEnabled: Boolean,
    onObservanceRemindersChange: (Boolean) -> Unit,
    widgetOpacity: Int,
    onWidgetOpacityChange: (Int) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    pendingBackup: ParsedEtqenBackup?,
    onRestoreBackup: (Boolean) -> Unit,
    onDismissBackup: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(top = 104.dp, bottom = 112.dp)
) {
    val widgetBaseColor = if (dark) Color(31, 35, 44) else Color(239, 242, 247)
    val widgetTextColor = if (dark) Color(244, 246, 251) else Color(39, 47, 61)
    val widgetSecondaryText = if (dark) Color(190, 198, 213) else Color(91, 103, 122)

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(
                start = 20.dp,
                end = 20.dp,
                top = contentPadding.calculateTopPadding(),
                bottom = contentPadding.calculateBottomPadding()
            ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(lang.pick("ቅንብሮች", "Settings"), fontSize = 27.sp, fontWeight = FontWeight.Bold)

        Text(lang.pick("ገጽታ እና ቋንቋ", "APPEARANCE & LANGUAGE"), color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
        ContentSection(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), dark = dark) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(lang.pick("ጨለማ ገጽታ", "Dark appearance"), fontWeight = FontWeight.SemiBold)
                        Text(
                            lang.pick("የመተግበሪያውን ገጽታ ቀይር", "Use a darker color scheme"),
                            fontSize = 12.sp,
                            color = Muted
                        )
                    }
                    Switch(
                        checked = dark,
                        onCheckedChange = onDark,
                        modifier = Modifier.liquidGlassControl(dark, CircleShape)
                    )
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(lang.pick("ቋንቋ", "Language"), fontWeight = FontWeight.SemiBold)
                        Text(
                            lang.pick("አማርኛ / English", "English / አማርኛ"),
                            fontSize = 12.sp,
                            color = Muted
                        )
                    }
                    TextButton(
                        onClick = onToggleLanguage,
                        modifier = Modifier.liquidGlassControl(dark, RoundedCornerShape(14.dp))
                    ) {
                        Text(lang.pick("English", "አማርኛ"), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        Text(lang.pick("የዊጀት ገጽታ", "WIDGET APPEARANCE"), color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
        ContentSection(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), dark = dark) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        lang.pick("የጀርባ ግልጽነት", "Background opacity"),
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Text("$widgetOpacity%", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = widgetOpacity.toFloat(),
                    onValueChange = { onWidgetOpacityChange(it.toInt()) },
                    valueRange = 0f..100f,
                    steps = 19
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(lang.pick("ግልጽ", "Transparent"), fontSize = 11.sp, color = Muted)
                    Text(lang.pick("ጠንካራ", "Solid"), fontSize = 11.sp, color = Muted)
                }
                // Live mini preview of the home-screen widget background opacity.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(widgetBaseColor.copy(alpha = (widgetOpacity / 100f).coerceIn(0f, 1f)))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            EtCalendar.format(EtCalendar.today(), lang),
                            color = widgetTextColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            EtCalendar.formatGregorianShort(),
                            color = widgetSecondaryText,
                            fontSize = 11.sp
                        )
                    }
                }
                Text(
                    lang.pick("ለሁሉም የEtqen ዊጀቶች ይተገበራል።", "Applies to all Etqen home-screen widgets immediately."),
                    fontSize = 11.sp,
                    color = Muted
                )
            }
        }

        Text(lang.pick("የቀን ማሳያ", "DATE AT A GLANCE"), color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
        ContentSection(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), dark = dark) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            lang.pick("በሁኔታ አሞሌና በመቆለፊያ ስክሪን ቀኑን አሳይ", "Persistent calendar date"),
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            lang.pick(
                                "የኢትዮጵያና የጎርጎርዮሳዊ ቀንን በማሳወቂያ ያሳያል",
                                "Keep both Ethiopian and Gregorian dates visible in a quiet notification"
                            ),
                            fontSize = 12.sp,
                            color = Muted
                        )
                    }
                    Switch(
                        checked = calendarNotificationEnabled,
                        onCheckedChange = onCalendarNotificationChange,
                        modifier = Modifier.liquidGlassControl(dark, CircleShape)
                    )
                }
                Text(
                    lang.pick(
                        "ትንሽ አዶ በሁኔታ አሞሌ ይታያል፤ ሙሉ ቀኑ በማሳወቂያ እና በመቆለፊያ ስክሪን ላይ ይታያል። የመቆለፊያ ስክሪን ማሳያ በAndroid ቅንብሮች ሊገደብ ይችላል።",
                        "A small icon appears in the status bar; the full date appears in the notification and can appear on the lock screen."
                    ),
                    fontSize = 11.sp,
                    color = Muted
                )
            }
        }

        Text(lang.pick("የበዓላት ማሳሰቢያ", "OBSERVANCE REMINDERS"), color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
        ContentSection(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), dark = dark) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            lang.pick("የበዓላት ማሳሰቢያዎች", "Remind me about observances"),
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            lang.pick(
                                "በበዓሉ ቀን ጠዋት 8:00 ማሳወቂያ ይላካል",
                                "Get a notification at 8:00 AM on the observance day"
                            ),
                            fontSize = 12.sp,
                            color = Muted
                        )
                    }
                    Switch(
                        checked = observanceRemindersEnabled,
                        onCheckedChange = onObservanceRemindersChange,
                        modifier = Modifier.liquidGlassControl(dark, CircleShape)
                    )
                }
                Text(
                    lang.pick(
                        "የኦርቶዶክስ በዓላት፣ ጾሞች እና የሕዝብ በዓላት። ማሳሰቢያዎች በስልኩ ላይ ይታቀዳሉ፤ ኢንተርኔት አያስፈልግም።",
                        "Includes Orthodox feasts, fasts, and public holidays. Scheduled on-device and works offline."
                    ),
                    fontSize = 11.sp,
                    color = Muted
                )
            }
        }

        Text(lang.pick("ዳታ እና ምትኬ", "DATA & BACKUP"), color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
        ContentSection(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), dark = dark) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    lang.pick(
                        "ቀጠሮዎችንና ቅንብሮችን ወደ ፋይል ያስቀምጡ ወይም ከምትኬ ይመልሱ።",
                        "Export your appointments and app preferences to a file, or restore them from a backup."
                    ),
                    fontSize = 12.sp,
                    color = Muted
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onExportBackup,
                        modifier = Modifier.weight(1f).liquidGlassControl(dark, RoundedCornerShape(16.dp))
                    ) {
                        Text(lang.pick("ምትኬ አውጣ", "Export backup"))
                    }
                    Button(
                        onClick = onImportBackup,
                        modifier = Modifier.weight(1f).liquidGlassControl(dark, RoundedCornerShape(16.dp)),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Text(lang.pick("ምትኬ መልስ", "Import backup"))
                    }
                }
                Text(
                    lang.pick(
                        "የምትኬ ፋይሉ በስልክዎ ላይ ይቀመጣል፤ ወደ ደመና በራስ-ሰር አይላክም።",
                        "Backups stay wherever you save the file. Etqen does not upload them automatically."
                    ),
                    fontSize = 11.sp,
                    color = Muted
                )
            }
        }

        pendingBackup?.let { backup ->
            LiquidGlassDialog(onDismissRequest = onDismissBackup) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(lang.pick("ምትኬን መመለስ", "Restore backup"), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text(
                        lang.pick(
                            "በምትኬው ውስጥ ${backup.appointments.size} ቀጠሮዎች አሉ። በመተካት መመለስ ያሉትን ቀጠሮዎች ይተካል፤ ማዋሃድ ግን ተመሳሳይ ID ያላቸውን ያሉትን ይጠብቃል።",
                            "This backup contains ${backup.appointments.size} appointments. Replace overwrites the current list; Merge keeps existing records with matching IDs."
                        ),
                        fontSize = 13.sp,
                        color = Muted
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = onDismissBackup) { Text(lang.pick("ሰርዝ", "Cancel")) }
                        TextButton(onClick = { onRestoreBackup(false) }) { Text(lang.pick("አዋህድ", "Merge")) }
                        TextButton(onClick = { onRestoreBackup(true) }) {
                            Text(lang.pick("ተተክቶ መልስ", "Replace"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Text(lang.pick("ስለ Etqen", "ABOUT ETQEN"), color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
        ContentSection(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), dark = dark) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Etqen", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("Version ${BuildConfig.VERSION_NAME}", color = Muted, fontSize = 12.sp)
                Text(
                    lang.pick(
                        "የኢትዮጵያ እና የጎርጎርዮሳዊ ቀን አቆጣጠር።",
                        "Two calendars, one clear view. Built to work offline."
                    ),
                    fontSize = 13.sp
                )
                Text(
                    lang.pick(
                        "የሃይማኖታዊ በዓላት ቀናት በተለያዩ ዓመታት ሊለያዩ ይችላሉ።",
                        "Selected movable observances are estimates; confirm liturgical dates with an EOTC calendar."
                    ),
                    fontSize = 11.sp,
                    color = Muted
                )
            }
        }
    }
}
