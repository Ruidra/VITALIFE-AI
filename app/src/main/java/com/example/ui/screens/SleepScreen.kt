package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLanguage
import com.example.core.WellnessNotifications
import com.example.i18n.AppStrings
import com.example.model.NotificationSettings
import com.example.model.SleepLog
import com.example.model.UserProfile
import com.example.ui.theme.BarChartCard
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GradientButton
import com.example.ui.theme.LocalVitalifeColors
import java.util.Locale

private fun computeSleepHoursOrNull(bedtime: String, wakeTime: String): Float? {
    val regex = Regex("^(\\d{1,2}):(\\d{2})$")
    val b = regex.matchEntire(bedtime.trim()) ?: return null
    val w = regex.matchEntire(wakeTime.trim()) ?: return null
    val bh = b.groupValues[1].toIntOrNull()?.takeIf { it in 0..23 } ?: return null
    val bm = b.groupValues[2].toIntOrNull()?.takeIf { it in 0..59 } ?: return null
    val wh = w.groupValues[1].toIntOrNull()?.takeIf { it in 0..23 } ?: return null
    val wm = w.groupValues[2].toIntOrNull()?.takeIf { it in 0..59 } ?: return null
    var diffMins = (wh * 60 + wm) - (bh * 60 + bm)
    if (diffMins <= 0) diffMins += 24 * 60
    return (diffMins / 60f).coerceIn(3f, 12f)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SleepScreen(
    profile: UserProfile?,
    strings: AppStrings,
    language: AppLanguage,
    last7Days: List<Pair<String, String>>,
    sleepLogs: List<SleepLog>,
    notificationSettings: NotificationSettings,
    onLogSleep: (bedtime: String, wakeTime: String, durationMinutes: Int, quality: Int, notes: String) -> Unit,
    onDeleteSleepLog: (String) -> Unit,
    onToggleBedtimeReminder: (Boolean) -> Unit
) {
    val ext = LocalVitalifeColors.current
    val isTeen = (profile?.age ?: 24) in 13..18

    var bedtime by remember(profile) { mutableStateOf(profile?.bedtimeTarget ?: "22:30") }
    var wakeTime by remember(profile) { mutableStateOf(profile?.wakeTarget ?: "06:30") }
    var durationHours by remember {
        mutableFloatStateOf(
            computeSleepHoursOrNull(bedtime, wakeTime) ?: if (isTeen) 8.5f else 7.5f
        )
    }
    var quality by remember { mutableIntStateOf(4) }
    var notes by remember { mutableStateOf("") }

    fun syncDurationFromTimes(bed: String, wake: String) {
        computeSleepHoursOrNull(bed, wake)?.let { durationHours = it }
    }

    val sleepBars = last7Days.map { (dateKey, label) ->
        val hrs = (sleepLogs.firstOrNull { it.dateKey == dateKey }?.durationMinutes ?: 0) / 60f
        label to hrs
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                contentPadding = PaddingValues(14.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_sleep_sanctuary),
                    contentDescription = "Sleep sanctuary",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Bedtime, null, tint = ext.violetAccent)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.sleepPlannerTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (isTeen) strings.sleepTeenGuidance else strings.sleepAdultGuidance,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.cyanAccent
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings.sleepDisclaimer,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            val context = LocalContext.current
            val sleepNotifLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { /* state already saved; system permission updated */ }
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.NotificationsActive, null, tint = ext.cyanAccent)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.bedtimeReminder, style = MaterialTheme.typography.titleMedium)
                    }
                    Switch(
                        checked = notificationSettings.bedtimeReminderEnabled,
                        onCheckedChange = { enabled ->
                            onToggleBedtimeReminder(enabled)
                            if (enabled && !WellnessNotifications.hasNotificationPermission(context) &&
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                            ) {
                                sleepNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        modifier = Modifier.testTag("sleep_reminder_switch")
                    )
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                Text(strings.sleepDiaryTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("22:00" to "06:00", "22:30" to "06:30", "23:00" to "07:00").forEach { (b, w) ->
                        AssistChip(
                            onClick = {
                                bedtime = b
                                wakeTime = w
                                syncDurationFromTimes(b, w)
                            },
                            label = { Text("$b → $w") }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = bedtime,
                        onValueChange = {
                            bedtime = it.take(10)
                            syncDurationFromTimes(bedtime, wakeTime)
                        },
                        label = { Text(strings.bedtimeLabel) },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = wakeTime,
                        onValueChange = {
                            wakeTime = it.take(10)
                            syncDurationFromTimes(bedtime, wakeTime)
                        },
                        label = { Text(strings.wakeTimeLabel) },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = if (language == AppLanguage.BN) {
                        "ঘুমের সময়কাল: ${String.format(Locale.US, "%.1f", durationHours)} ঘণ্টা"
                    } else {
                        "Sleep Duration: ${String.format(Locale.US, "%.1f", durationHours)} hours"
                    },
                    style = MaterialTheme.typography.titleMedium
                )
                Slider(
                    value = durationHours,
                    onValueChange = { durationHours = it },
                    valueRange = 3f..12f,
                    steps = 17
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (1..5).forEach { rating ->
                        FilterChip(
                            selected = quality == rating,
                            onClick = { quality = rating },
                            label = { Text("$rating★") }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(400) },
                    label = { Text(if (language == AppLanguage.BN) "ঘুমের নোট (ঐচ্ছিক)" else "Sleep Notes (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(Modifier.height(12.dp))
                GradientButton(
                    text = strings.logSleep,
                    onClick = {
                        onLogSleep(bedtime, wakeTime, (durationHours * 60).toInt(), quality, notes)
                        notes = ""
                    },
                    modifier = Modifier.fillMaxWidth().testTag("log_sleep_btn")
                )
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                Text(strings.sleepConsistency, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                BarChartCard(
                    values = sleepBars,
                    maxValue = 10f,
                    barColorStart = ext.violetAccent,
                    barColorEnd = ext.blueAccent
                )
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.SelfImprovement, null, tint = ext.mintSuccess)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.relaxationTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                val tips = if (language == AppLanguage.BN) {
                    listOf(
                        "৪-৭-৮ শ্বাস-প্রশ্বাস: ৪ সেকেন্ড শ্বাস নিন, ৭ সেকেন্ড ধরে রাখুন, ৮ সেকেন্ড ধরে ধীরে ছাড়ুন।",
                        "ঘুমানোর ৩০ মিনিট আগে মোবাইল/টিভির নীল আলো থেকে বিরতি নিন।",
                        "হালকা গরম দুধ বা আদা-তুলসী চা পান করে শরীর শিথিল করুন।"
                    )
                } else {
                    listOf(
                        "4-7-8 Breathing: Inhale 4s, hold 7s, exhale slowly for 8s to calm your nervous system.",
                        "Dim screens 30 minutes before your planned bedtime.",
                        "Try gentle neck stretches or a warm herbal infusion to wind down."
                    )
                }
                tips.forEach { tip ->
                    Text("• $tip", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 3.dp))
                }
            }
        }

        items(sleepLogs.take(10), key = { it.id }) { log ->
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${log.dateKey} (${log.bedtime} → ${log.wakeTime})", fontWeight = FontWeight.SemiBold)
                        Text("${log.durationMinutes / 60}h ${log.durationMinutes % 60}m • ${log.qualityRating}★", color = ext.cyanAccent)
                        if (log.notes.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(log.notes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    IconButton(onClick = { onDeleteSleepLog(log.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = ext.coralAlert, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

