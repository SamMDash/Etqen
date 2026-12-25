package com.ethiopicos.etqen

import com.ethiopicos.etqen.core.localization.Lang

import com.ethiopicos.etqen.core.calendar.EtCalendar

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Creates high-resolution Etqen cards in Pictures/Etqen. Sharing is separate. */
object AppointmentCardExporter {
    fun saveCard(context: Context, appointments: List<PlannedAppointment>, lang: Lang): Uri {
        require(appointments.isNotEmpty()) { "No dates were supplied for the card." }
        check(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            lang.pick(
                "ካርድ ማስቀመጥ Android 10 ወይም አዲስ ያስፈልገዋል።",
                "Saving appointment cards requires Android 10 or later."
            )
        }
        val bitmap = render(appointments.sortedBy { it.targetMillis }, lang)
        val stamp = EtCalendar.formatGregorian(Date(), "yyyyMMdd_HHmmss", Locale.US)
        val filename = if (appointments.size == 1) "Etqen_Card_$stamp.png" else "Etqen_Schedule_$stamp.png"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, filename)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Etqen")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("Could not save the card to Pictures/Etqen.")
        try {
            resolver.openOutputStream(uri)?.use { stream ->
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) { "Could not encode the card." }
            } ?: error("Could not open the image destination.")
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } catch (failure: Exception) {
            resolver.delete(uri, null, null)
            throw failure
        } finally {
            bitmap.recycle()
        }
        return uri
    }

    fun shareCard(context: Context, uri: Uri, lang: Lang) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = android.content.ClipData.newUri(context.contentResolver, "Etqen card", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, if (lang == Lang.AM) "ካርዱን አጋራ" else "Share card"))
    }

    private fun render(items: List<PlannedAppointment>, lang: Lang): Bitmap {
        val multiple = items.size > 1
        val width = 1200
        val height = if (!multiple) 1500 else (470 + items.size.coerceAtMost(8) * 205).coerceAtMost(2100)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val ink = android.graphics.Color.rgb(21, 43, 39)
        val deep = android.graphics.Color.rgb(13, 39, 36)
        val gold = android.graphics.Color.rgb(190, 151, 82)
        val paper = android.graphics.Color.rgb(247, 244, 235)
        val muted = android.graphics.Color.rgb(104, 113, 104)
        val serif = android.graphics.Typeface.create("serif", android.graphics.Typeface.NORMAL)
        val serifBold = android.graphics.Typeface.create("serif", android.graphics.Typeface.BOLD)
        val sans = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL)
        val sansMedium = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)

        canvas.drawColor(paper)
        p.shader = LinearGradient(0f, 0f, width.toFloat(), 600f, intArrayOf(deep, ink, android.graphics.Color.rgb(35, 73, 61)), null, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, width.toFloat(), if (multiple) 390f else 570f, p)
        p.shader = null
        p.color = gold
        p.style = Paint.Style.STROKE
        p.strokeWidth = 3f
        canvas.drawRect(42f, 42f, 1158f, height - 42f, p)
        p.strokeWidth = 1.5f
        canvas.drawRect(57f, 57f, 1143f, height - 57f, p)
        p.style = Paint.Style.FILL
        for (x in 90..1110 step 42) {
            val path = Path().apply {
                moveTo(x.toFloat(), 74f); lineTo(x + 9f, 83f); lineTo(x.toFloat(), 92f); lineTo(x - 9f, 83f); close()
            }
            p.color = if (x % 3 == 0) gold else android.graphics.Color.rgb(92, 123, 102)
            p.alpha = 155
            canvas.drawPath(path, p)
        }
        p.alpha = 255

        p.color = android.graphics.Color.rgb(226, 211, 174)
        p.textSize = 27f
        p.typeface = sansMedium
        canvas.drawText("E T H I O P I A N   /   G R E G O R I A N", 102f, 151f, p)
        p.color = android.graphics.Color.WHITE
        p.textSize = 66f
        p.typeface = serifBold
        canvas.drawText("ETQEN", 96f, 238f, p)
        p.color = android.graphics.Color.rgb(226, 211, 174)
        p.textSize = 23f
        p.typeface = sansMedium
        canvas.drawText(if (lang == Lang.AM) "የቀን ማስታወሻ" else if (multiple) "YOUR DATES, BEAUTIFULLY KEPT" else "A DATE TO REMEMBER", 100f, 286f, p)

        if (!multiple) {
            val item = items.first()
            val et = item.targetDate
            p.color = android.graphics.Color.rgb(255, 253, 247)
            canvas.drawRoundRect(RectF(82f, 365f, 1118f, 1170f), 26f, 26f, p)
            p.color = gold
            canvas.drawRoundRect(RectF(82f, 365f, 94f, 1170f), 6f, 6f, p)
            p.color = muted
            p.textSize = 24f
            p.typeface = sansMedium
            canvas.drawText(if (lang == Lang.AM) "የቀጠሮ ስም" else "A P P O I N T M E N T", 142f, 452f, p)
            p.color = ink
            p.textSize = 51f
            p.typeface = serifBold
            canvas.drawText(item.title.ifBlank { if (lang == Lang.AM) "ቀጠሮ" else "Appointment" }.take(32), 140f, 520f, p)

            p.color = muted
            p.textSize = 23f
            p.typeface = sansMedium
            canvas.drawText(if (lang == Lang.AM) "የኢትዮጵያ ቀን" else "E T H I O P I A N   D A T E", 142f, 625f, p)
            p.color = deep
            p.textSize = 76f
            p.typeface = serifBold
            canvas.drawText(et.day.toString() + " " + EtCalendar.month(et, lang), 138f, 724f, p)
            p.color = gold
            canvas.drawRect(142f, 758f, 1058f, 762f, p)
            p.color = muted
            p.textSize = 23f
            p.typeface = sansMedium
            canvas.drawText(if (lang == Lang.AM) "ዓመት" else "E T H I O P I A N   Y E A R", 142f, 824f, p)
            p.color = ink
            p.textSize = 40f
            p.typeface = serif
            canvas.drawText(et.year.toString(), 142f, 881f, p)

            p.color = muted
            p.textSize = 23f
            p.typeface = sansMedium
            canvas.drawText(if (lang == Lang.AM) "የጎርጎርዮሳዊ ቀን" else "G R E G O R I A N   D A T E", 142f, 965f, p)
            p.color = ink
            p.textSize = 37f
            p.typeface = serif
            val greg = EtCalendar.formatGregorianLong(Date(item.targetMillis))
            canvas.drawText(greg.take(39), 142f, 1025f, p)
            p.color = muted
            p.textSize = 23f
            p.typeface = sans
            val weekday = item.weekday?.let { if (lang == Lang.AM) EtCalendar.daysAm[it - 1] else EtCalendar.daysEn[it - 1] }
            val detail = listOfNotNull(if (item.weeks > 0) (if (lang == Lang.AM) "ከ" + item.weeks + " ሳምንት በኋላ" else item.weeks.toString() + " weeks after reference date") else null, weekday).joinToString("  •  ")
            if (detail.isNotBlank()) canvas.drawText(detail.take(60), 142f, 1100f, p)
            p.color = gold
            canvas.drawCircle(1050f, 1080f, 34f, p)
            p.color = deep
            canvas.drawCircle(1050f, 1080f, 23f, p)
            p.color = gold
            canvas.drawCircle(1050f, 1080f, 8f, p)
        } else {
            val visible = items.take(8)
            p.color = android.graphics.Color.rgb(255, 253, 247)
            canvas.drawRoundRect(RectF(82f, 320f, 1118f, height - 110f), 26f, 26f, p)
            var y = 430f
            visible.forEachIndexed { index, item ->
                if (index > 0) {
                    p.color = android.graphics.Color.rgb(224, 218, 202)
                    p.strokeWidth = 2f
                    canvas.drawLine(135f, y - 70f, 1065f, y - 70f, p)
                }
                p.color = gold
                canvas.drawCircle(158f, y - 18f, 26f, p)
                p.color = deep
                p.textSize = 25f
                p.typeface = sansMedium
                val number = (index + 1).toString()
                canvas.drawText(number, 158f - p.measureText(number) / 2f, y - 9f, p)
                p.color = ink
                p.textSize = 39f
                p.typeface = serifBold
                canvas.drawText(item.title.ifBlank { if (lang == Lang.AM) "ቀጠሮ" else "Appointment" }.take(28), 215f, y - 5f, p)
                p.color = muted
                p.textSize = 27f
                p.typeface = sans
                canvas.drawText(EtCalendar.format(item.targetDate, lang), 215f, y + 48f, p)
                p.color = ink
                p.textSize = 24f
                p.typeface = serif
                canvas.drawText(EtCalendar.formatGregorianLong(Date(item.targetMillis)).take(40), 215f, y + 91f, p)
                y += 205f
            }
        }
        p.color = muted
        p.textSize = 21f
        p.typeface = sansMedium
        canvas.drawText("E T Q E N   /   T W O   C A L E N D A R S ,   O N E   C L E A R   V I E W", 100f, (height - 105).toFloat(), p)
        p.color = gold
        canvas.drawRect(100f, (height - 82).toFloat(), 330f, (height - 77).toFloat(), p)
        return bitmap
    }
}