package com.ethiopicos.etqen

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Creates PNG reminder cards in Pictures/Etqen using Android scoped storage. */
object AppointmentCardExporter {
    fun saveAndShare(context: Context, appointments: List<PlannedAppointment>, lang: Lang): Uri {
        require(appointments.isNotEmpty()) { "No appointments to export" }
        check(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) { "Image export requires Android 10 or later." }
        val bitmap = render(appointments, lang)
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val name = if (appointments.size == 1) "Etqen_Appointment_$stamp.png" else "Etqen_Schedule_$stamp.png"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Etqen")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("Could not create image in Pictures/Etqen")
        try {
            resolver.openOutputStream(uri)?.use { output ->
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) { "Could not encode appointment card" }
            } ?: error("Could not open image output stream")
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } catch (error: Exception) {
            resolver.delete(uri, null, null)
            throw error
        } finally {
            bitmap.recycle()
        }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = android.content.ClipData.newUri(resolver, "Etqen appointment card", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, if (lang == Lang.AM) "የቀጠሮ ካርዱን አጋራ" else "Share appointment card"))
        return uri
    }

    private fun render(items: List<PlannedAppointment>, lang: Lang): Bitmap {
        val width = 1080
        val height = if (items.size == 1) 1350 else (520 + items.size.coerceAtMost(8) * 190).coerceAtMost(2040)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        canvas.drawColor(android.graphics.Color.rgb(246, 248, 244))
        paint.color = android.graphics.Color.rgb(23, 75, 61)
        canvas.drawRoundRect(RectF(42f, 42f, 1038f, height - 42f), 42f, 42f, paint)
        paint.color = android.graphics.Color.rgb(221, 237, 229)
        canvas.drawRoundRect(RectF(62f, 62f, 1018f, height - 62f), 30f, 30f, paint)
        paint.color = android.graphics.Color.rgb(23, 75, 61)
        paint.textSize = 42f
        paint.typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD)
        canvas.drawText("ETQEN", 112f, 150f, paint)
        paint.textSize = 24f
        paint.typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL)
        canvas.drawText(if (lang == Lang.AM) "የቀጠሮ ማስታወሻ" else if (items.size == 1) "APPOINTMENT REMINDER" else "APPOINTMENT SCHEDULE", 112f, 194f, paint)

        if (items.size == 1) {
            val item = items.first()
            paint.color = android.graphics.Color.rgb(104, 118, 111)
            paint.textSize = 28f
            canvas.drawText(if (lang == Lang.AM) "የቀጠሮ ስም" else "APPOINTMENT", 112f, 300f, paint)
            paint.color = android.graphics.Color.rgb(23, 75, 61)
            paint.textSize = 54f
            paint.typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
            canvas.drawText(item.title.ifBlank { if (lang == Lang.AM) "ቀጠሮ" else "Appointment" }.take(28), 112f, 378f, paint)
            paint.color = android.graphics.Color.rgb(104, 118, 111)
            paint.textSize = 28f
            canvas.drawText(if (lang == Lang.AM) "የኢትዮጵያ ቀን" else "ETHIOPIAN DATE", 112f, 490f, paint)
            paint.color = android.graphics.Color.rgb(23, 75, 61)
            paint.textSize = 66f
            canvas.drawText(EtCalendar.format(item.targetDate, lang), 112f, 580f, paint)
            paint.color = android.graphics.Color.rgb(104, 118, 111)
            paint.textSize = 28f
            canvas.drawText(if (lang == Lang.AM) "የጎርጎርዮሳዊ ቀን" else "GREGORIAN DATE", 112f, 690f, paint)
            paint.color = android.graphics.Color.rgb(44, 67, 57)
            paint.textSize = 38f
            val greg = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date(item.targetMillis))
            canvas.drawText(greg.take(42), 112f, 755f, paint)
            paint.color = android.graphics.Color.rgb(104, 118, 111)
            paint.textSize = 27f
            val weekday = item.weekday?.let { if (lang == Lang.AM) EtCalendar.daysAm[it - 1] else EtCalendar.daysEn[it - 1] }
            val calculation = if (lang == Lang.AM) "ከ" + item.weeks + " ሳምንት በኋላ" else item.weeks.toString() + " week(s) after reference date"
            canvas.drawText(listOfNotNull(calculation, weekday).joinToString(" • ").take(48), 112f, 850f, paint)
            paint.color = android.graphics.Color.rgb(23, 75, 61)
            canvas.drawRoundRect(RectF(112f, 930f, 968f, 934f), 2f, 2f, paint)
            paint.textSize = 24f
            paint.color = android.graphics.Color.rgb(104, 118, 111)
            canvas.drawText("Etqen • Ethiopian & Gregorian calendar", 112f, 1000f, paint)
        } else {
            val visible = items.sortedBy { it.targetMillis }.take(8)
            var y = 290f
            visible.forEachIndexed { index, item ->
                paint.color = android.graphics.Color.rgb(23, 75, 61)
                paint.textSize = 38f
                paint.typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD)
                canvas.drawText((index + 1).toString() + ". " + item.title.ifBlank { if (lang == Lang.AM) "ቀጠሮ" else "Appointment" }.take(24), 112f, y, paint)
                paint.textSize = 32f
                paint.typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL)
                canvas.drawText(EtCalendar.format(item.targetDate, lang), 145f, y + 58f, paint)
                paint.color = android.graphics.Color.rgb(104, 118, 111)
                paint.textSize = 23f
                canvas.drawText(SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault()).format(Date(item.targetMillis)), 145f, y + 103f, paint)
                y += 190f
            }
            paint.color = android.graphics.Color.rgb(104, 118, 111)
            paint.textSize = 22f
            canvas.drawText("Etqen • " + visible.size + " appointment(s)", 112f, (height - 105).toFloat(), paint)
        }
        return bitmap
    }
}
