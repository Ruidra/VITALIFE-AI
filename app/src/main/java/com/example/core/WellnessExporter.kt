package com.example.core

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.model.ActivityLog
import com.example.model.BmiLog
import com.example.model.HabitItem
import com.example.model.HydrationLog
import com.example.model.SleepLog
import com.example.model.UserProfile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object WellnessExporter {
    fun exportWeeklyPdfAndShare(
        context: Context,
        profile: UserProfile?,
        hydrationLogs: List<HydrationLog>,
        sleepLogs: List<SleepLog>,
        activityLogs: List<ActivityLog>,
        bmiLogs: List<BmiLog>,
        habits: List<HabitItem>,
        language: AppLanguage
    ): Result<Unit> = runCatching {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val pdfFile = File(exportDir, "VITALIFE_Weekly_Report.pdf")

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.rgb(10, 22, 51)
            textSize = 22f
            isFakeBoldText = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.rgb(0, 126, 167)
            textSize = 13f
            isFakeBoldText = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(40, 52, 80)
            textSize = 12f
        }
        val headerBarPaint = Paint().apply {
            color = Color.rgb(7, 13, 29)
        }
        canvas.drawRect(0f, 0f, 595f, 84f, headerBarPaint)

        val headerTitlePaint = Paint().apply {
            color = Color.rgb(0, 229, 255)
            textSize = 20f
            isFakeBoldText = true
        }
        val headerSubPaint = Paint().apply {
            color = Color.WHITE
            textSize = 11f
        }
        canvas.drawText("VITALIFE AI — WEEKLY WELLNESS REPORT", 36f, 40f, headerTitlePaint)
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        canvas.drawText("Generated: $dateStr | Bilingual Wellness Summary", 36f, 62f, headerSubPaint)

        var y = 122f
        val nameDisplay = profile?.displayName?.ifBlank { "Member" } ?: "Member"
        canvas.drawText(
            if (language == AppLanguage.BN) "Profile / প্রোফাইল: $nameDisplay (Age: ${profile?.age ?: "-"})"
            else "Member: $nameDisplay (Age: ${profile?.age ?: "-"})",
            36f, y, titlePaint
        )
        y += 28f

        val totalWater = hydrationLogs.sumOf { it.amountMl }
        val avgSleepHrs = if (sleepLogs.isNotEmpty()) {
            String.format(Locale.US, "%.1f", sleepLogs.map { it.durationMinutes }.average() / 60.0)
        } else "0.0"
        val totalActivityMins = activityLogs.sumOf { it.durationMinutes }
        val latestBmi = bmiLogs.firstOrNull()?.let { String.format(Locale.US, "%.1f", it.bmiValue) } ?: "N/A"

        canvas.drawText("HYDRATION SUMMARY", 36f, y, subtitlePaint); y += 18f
        canvas.drawText("Logged Entries: ${hydrationLogs.size} | Total Volume: ${totalWater} ml", 36f, y, bodyPaint); y += 26f

        canvas.drawText("SLEEP WELLNESS SUMMARY", 36f, y, subtitlePaint); y += 18f
        canvas.drawText("Sleep Logs: ${sleepLogs.size} | Average Duration: $avgSleepHrs hours", 36f, y, bodyPaint); y += 26f

        canvas.drawText("ACTIVITY & MOVEMENT", 36f, y, subtitlePaint); y += 18f
        canvas.drawText("Active Sessions: ${activityLogs.size} | Total Movement: $totalActivityMins mins", 36f, y, bodyPaint); y += 26f

        canvas.drawText("SMART BMI TRACKING", 36f, y, subtitlePaint); y += 18f
        canvas.drawText("Latest Recorded BMI: $latestBmi (${bmiLogs.firstOrNull()?.categoryLabel ?: "No entries"})", 36f, y, bodyPaint); y += 26f

        canvas.drawText("ACTIVE HABITS (${habits.size})", 36f, y, subtitlePaint); y += 18f
        habits.take(8).forEach { habit ->
            canvas.drawText("• ${habit.title} — ${habit.completedDates.size} days completed", 44f, y, bodyPaint)
            y += 18f
        }

        y += 20f
        canvas.drawText(
            "Educational Wellness Note: VITALIFE AI provides supportive wellness tracking, not medical diagnosis.",
            36f, y, bodyPaint
        )

        doc.finishPage(page)
        FileOutputStream(pdfFile).use { doc.writeTo(it) }
        doc.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "VITALIFE AI Weekly Wellness Report")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Weekly PDF Report"))
    }

    fun exportJsonAndShare(
        context: Context,
        profile: UserProfile?,
        hydrationLogs: List<HydrationLog>,
        sleepLogs: List<SleepLog>,
        activityLogs: List<ActivityLog>,
        bmiLogs: List<BmiLog>,
        habits: List<HabitItem>
    ): Result<Unit> = runCatching {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val jsonFile = File(exportDir, "vitalife_wellness_backup.json")

        val root = JSONObject().apply {
            put("exportedAt", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date()))
            put("profile", JSONObject().apply {
                put("displayName", profile?.displayName ?: "")
                put("age", profile?.age ?: 0)
                put("language", profile?.language ?: "en")
                put("dietType", profile?.dietType ?: "balanced")
                put("allergies", JSONArray(profile?.allergies ?: emptyList<String>()))
            })
            put("hydrationLogsCount", hydrationLogs.size)
            put("sleepLogsCount", sleepLogs.size)
            put("activityLogsCount", activityLogs.size)
            put("bmiLogsCount", bmiLogs.size)
            put("habitsCount", habits.size)
        }
        jsonFile.writeText(root.toString(2))

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", jsonFile)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "VITALIFE AI Data Export")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Export Wellness Data"))
    }
}
