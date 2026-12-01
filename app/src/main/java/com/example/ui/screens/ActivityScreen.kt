package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLanguage
import com.example.i18n.AppStrings
import com.example.model.ActivityLog
import com.example.ui.theme.BarChartCard
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GradientButton
import com.example.ui.theme.LocalVitalifeColors
import com.example.ui.theme.NeonProgressRing
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActivityScreen(
    strings: AppStrings,
    language: AppLanguage,
    last7Days: List<Pair<String, String>>,
    activityLogs: List<ActivityLog>,
    onLogActivity: (type: String, title: String, durationMinutes: Int, enjoyment: Int, notes: String) -> Unit,
    onDeleteActivityLog: (String) -> Unit
) {
    val ext = LocalVitalifeColors.current
    val activityTypes = listOf(
        Triple("walking", if (language == AppLanguage.BN) "হাঁটা" else "Walking", Icons.AutoMirrored.Filled.DirectionsWalk),
        Triple("cycling", if (language == AppLanguage.BN) "সাইক্লিং" else "Cycling", Icons.AutoMirrored.Filled.DirectionsBike),
        Triple("sports", if (language == AppLanguage.BN) "খেলাধুলা" else "Sports", Icons.Filled.SportsCricket),
        Triple("stretching", if (language == AppLanguage.BN) "স্ট্রেচিং" else "Stretching", Icons.Filled.SelfImprovement),
        Triple("outdoor", if (language == AppLanguage.BN) "বাইরের কার্যক্রম" else "Outdoor", Icons.Filled.Park)
    )

    var selectedType by remember { mutableStateOf("walking") }
    var customTitle by remember { mutableStateOf("") }
    var durationMins by remember { mutableFloatStateOf(25f) }
    var enjoyment by remember { mutableIntStateOf(5) }

    var breakSecondsLeft by remember { mutableIntStateOf(120) }
    var timerRunning by remember { mutableStateOf(false) }

    LaunchedEffect(timerRunning) {
        while (timerRunning && breakSecondsLeft > 0) {
            delay(1000L)
            breakSecondsLeft -= 1
        }
        if (timerRunning && breakSecondsLeft == 0) {
            timerRunning = false
            onLogActivity(
                "stretching",
                if (language == AppLanguage.BN) "২-মিনিটের মুভমেন্ট বিরতি" else "2-Minute Movement Break",
                2,
                5,
                "Timer completed"
            )
            breakSecondsLeft = 120
        }
    }

    val movementBars = last7Days.map { (dateKey, label) ->
        label to activityLogs.filter { it.dateKey == dateKey }.sumOf { it.durationMinutes }.toFloat()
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
                    painter = painterResource(id = R.drawable.img_activity_move),
                    contentDescription = "Joyful outdoor movement",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = strings.activityPlannerTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings.activityNote,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.mintSuccess
                )
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                Text(strings.logActivity, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    activityTypes.forEach { (key, label, icon) ->
                        FilterChip(
                            selected = selectedType == key,
                            onClick = { selectedType = key },
                            leadingIcon = { Icon(icon, null) },
                            label = { Text(label) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = customTitle,
                    onValueChange = { customTitle = it.take(120) },
                    label = {
                        Text(if (language == AppLanguage.BN) "কার্যক্রমের নাম (যেমন: বিকেলে ক্রিকেট / হাঁটা)" else "Activity Name (e.g. Evening Park Walk, Badminton)")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (language == AppLanguage.BN) "সময়: ${durationMins.toInt()} মিনিট" else "Duration: ${durationMins.toInt()} minutes",
                    style = MaterialTheme.typography.titleMedium
                )
                Slider(
                    value = durationMins,
                    onValueChange = { durationMins = it },
                    valueRange = 5f..120f
                )
                Text(
                    text = if (language == AppLanguage.BN) "আনন্দের মাত্রা:" else "Enjoyment Rating:",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (1..5).forEach { r ->
                        FilterChip(
                            selected = enjoyment == r,
                            onClick = { enjoyment = r },
                            label = { Text("$r★") }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                GradientButton(
                    text = strings.logActivity,
                    onClick = {
                        val fallbackTitle = activityTypes.firstOrNull { it.first == selectedType }?.second ?: "Movement"
                        onLogActivity(selectedType, customTitle.ifBlank { fallbackTitle }, durationMins.toInt(), enjoyment, "")
                        customTitle = ""
                    },
                    modifier = Modifier.fillMaxWidth().testTag("log_activity_btn")
                )
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                Text(strings.movementBreaksTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val mm = breakSecondsLeft / 60
                    val ss = breakSecondsLeft % 60
                    NeonProgressRing(
                        progress = (120 - breakSecondsLeft) / 120f,
                        centerLabel = String.format(Locale.US, "%d:%02d", mm, ss),
                        subLabel = "2m Break",
                        size = 100.dp,
                        strokeWidth = 9.dp,
                        startColor = ext.mintSuccess,
                        endColor = ext.cyanAccent
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = { timerRunning = !timerRunning },
                            modifier = Modifier.fillMaxWidth().testTag("break_timer_toggle")
                        ) {
                            Icon(if (timerRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (timerRunning) strings.pauseTimer else strings.startTimer)
                        }
                        OutlinedButton(
                            onClick = {
                                timerRunning = false
                                breakSecondsLeft = 120
                                onLogActivity(
                                    "stretching",
                                    if (language == AppLanguage.BN) "২-মিনিটের মুভমেন্ট বিরতি" else "2-Minute Movement Break",
                                    2,
                                    5,
                                    "Movement break"
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.completeAndLog)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                val breaks = if (language == AppLanguage.BN) {
                    listOf(
                        "ঘাড় ও কাঁধ ঘোরানো + গভীর শ্বাস (২ মিনিট)",
                        "চেয়ার ছেড়ে উঠে হালকা হাঁটা ও পা প্রসারিত করা (৩ মিনিট)",
                        "ছাদে বা বারান্দায় প্রাকৃতিক আলোয় চোখ বিশ্রাম ও স্ট্রেচিং (৫ মিনিট)"
                    )
                } else {
                    listOf(
                        "Shoulder rolls + gentle neck release (2 mins)",
                        "Stand-up hallway walk & calf stretch (3 mins)",
                        "Outdoor sunlight break + deep breathing (5 mins)"
                    )
                }
                breaks.forEachIndexed { idx, label ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("• $label", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        FilterChip(
                            selected = false,
                            onClick = { onLogActivity("stretching", label, if (idx == 0) 2 else if (idx == 1) 3 else 5, 5, "Movement break") },
                            label = { Text(if (language == AppLanguage.BN) "সম্পন্ন" else "Done") }
                        )
                    }
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                Text(
                    text = if (language == AppLanguage.BN) "সাপ্তাহিক শরীরচর্চা (মিনিট)" else "7-Day Movement Minutes",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(12.dp))
                BarChartCard(
                    values = movementBars,
                    maxValue = 60f,
                    barColorStart = ext.mintSuccess,
                    barColorEnd = ext.cyanAccent
                )
            }
        }

        items(activityLogs.take(10), key = { it.id }) { log ->
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(log.title, fontWeight = FontWeight.SemiBold)
                        Text("${log.dateKey} • ${log.durationMinutes}m • ${log.enjoymentRating}★", color = ext.mintSuccess)
                    }
                    IconButton(onClick = { onDeleteActivityLog(log.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = ext.coralAlert, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

