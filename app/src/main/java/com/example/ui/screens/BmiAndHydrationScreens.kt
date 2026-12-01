package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.i18n.AppStrings
import com.example.model.BmiCalculator
import com.example.model.BmiLog
import com.example.model.HydrationLog
import com.example.model.UserProfile
import com.example.ui.theme.AnimatedBmiGauge
import com.example.ui.theme.BarChartCard
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GradientButton
import com.example.ui.theme.LocalVitalifeColors
import com.example.ui.theme.NeonProgressRing
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SmartBmiScreen(
    profile: UserProfile?,
    strings: AppStrings,
    language: AppLanguage,
    bmiLogs: List<BmiLog>,
    onCalculateAndSave: (heightCm: Double, weightKg: Double, age: Int, unitSystem: String) -> Unit,
    onDeleteBmiLog: (String) -> Unit,
    onBack: () -> Unit
) {
    val ext = LocalVitalifeColors.current
    var isMetric by remember { mutableStateOf(true) }
    var ageText by remember(profile) { mutableStateOf((profile?.age ?: 24).toString()) }

    var heightCmText by remember(profile) { mutableStateOf((profile?.heightCm ?: 168.0).toInt().toString()) }
    var weightKgText by remember(profile) { mutableStateOf((profile?.weightKg ?: 62.0).toInt().toString()) }

    var feetText by remember { mutableStateOf("5") }
    var inchesText by remember { mutableStateOf("6") }
    var poundsText by remember { mutableStateOf("136") }

    val age = (ageText.toIntOrNull() ?: 24).coerceIn(2, 120)
    val (computedHeightCm, computedWeightKg) = if (isMetric) {
        (heightCmText.toDoubleOrNull() ?: 168.0).coerceIn(40.0, 260.0) to
            (weightKgText.toDoubleOrNull() ?: 62.0).coerceIn(5.0, 450.0)
    } else {
        val (cm, kg) = BmiCalculator.imperialToMetric(
            feet = (feetText.toIntOrNull() ?: 5).coerceIn(1, 8),
            inches = (inchesText.toIntOrNull() ?: 6).coerceIn(0, 11),
            pounds = (poundsText.toDoubleOrNull() ?: 136.0).coerceIn(10.0, 900.0)
        )
        cm.coerceIn(40.0, 260.0) to kg.coerceIn(5.0, 450.0)
    }

    val previewResult = BmiCalculator.calculate(computedHeightCm, computedWeightKg, age)

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(strings.bmiTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("bmi_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = isMetric,
                            onClick = { isMetric = true },
                            label = { Text(strings.metricUnits) },
                            modifier = Modifier.testTag("bmi_metric_chip")
                        )
                        FilterChip(
                            selected = !isMetric,
                            onClick = { isMetric = false },
                            label = { Text(strings.imperialUnits) },
                            modifier = Modifier.testTag("bmi_imperial_chip")
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = ageText,
                        onValueChange = { ageText = it.filter(Char::isDigit).take(3) },
                        label = { Text(strings.ageLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(Modifier.height(10.dp))
                    if (isMetric) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = heightCmText,
                                onValueChange = { heightCmText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(6) },
                                label = { Text(strings.heightCmLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f).testTag("bmi_height_cm"),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = weightKgText,
                                onValueChange = { weightKgText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(6) },
                                label = { Text(strings.weightKgLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f).testTag("bmi_weight_kg"),
                                singleLine = true
                            )
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = feetText,
                                onValueChange = { feetText = it.filter(Char::isDigit).take(1) },
                                label = { Text(if (language == AppLanguage.BN) "ফুট" else "ft") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = inchesText,
                                onValueChange = { inchesText = it.filter(Char::isDigit).take(2) },
                                label = { Text(if (language == AppLanguage.BN) "ইঞ্চি" else "in") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = poundsText,
                                onValueChange = { poundsText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(6) },
                                label = { Text(if (language == AppLanguage.BN) "পাউন্ড" else "lbs") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1.3f),
                                singleLine = true
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    GradientButton(
                        text = strings.calculateBmi,
                        onClick = {
                            onCalculateAndSave(
                                computedHeightCm,
                                computedWeightKg,
                                age,
                                if (isMetric) "metric" else "imperial"
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("bmi_calculate_btn")
                    )
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                    AnimatedBmiGauge(bmiValue = previewResult.bmiValue)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.1f", previewResult.bmiValue),
                            style = MaterialTheme.typography.displaySmall,
                            color = ext.cyanAccent,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (language == AppLanguage.BN) previewResult.categoryBn else previewResult.categoryEn,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (!previewResult.isYouthOrTeen) {
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("< 18.5", style = MaterialTheme.typography.labelSmall, color = ext.cyanAccent)
                            Text("18.5–24.9", style = MaterialTheme.typography.labelSmall, color = ext.mintSuccess)
                            Text("25.0–29.9", style = MaterialTheme.typography.labelSmall, color = ext.amberWarning)
                            Text("30.0+", style = MaterialTheme.typography.labelSmall, color = ext.coralAlert)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = if (previewResult.isYouthOrTeen) strings.bmiTeenNotice else strings.bmiAdultNotice,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (previewResult.isYouthOrTeen) ext.amberWarning else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = strings.bmiEducationTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (language == AppLanguage.BN) previewResult.educationalNoteBn else previewResult.educationalNoteEn,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Text(
                    text = strings.bmiHistory,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)
                )
            }

            items(bmiLogs.take(15), key = { it.id }) { log ->
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.MonitorWeight, null, tint = ext.cyanAccent)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "BMI ${String.format(Locale.US, "%.1f", log.bmiValue)} • ${log.categoryLabel}",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = if (language == AppLanguage.BN) {
                                        "${log.heightCm.toInt()} সেমি • ${String.format(Locale.US, "%.1f", log.weightKg)} কেজি • বয়স ${log.ageAtEntry}"
                                    } else {
                                        "${log.heightCm.toInt()} cm • ${String.format(Locale.US, "%.1f", log.weightKg)} kg • Age ${log.ageAtEntry}"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = { onDeleteBmiLog(log.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = ext.coralAlert, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HydrationTrackerScreen(
    profile: UserProfile?,
    strings: AppStrings,
    language: AppLanguage,
    todayKey: String,
    last7Days: List<Pair<String, String>>,
    hydrationLogs: List<HydrationLog>,
    onAddWater: (amountMl: Int, drinkType: String) -> Unit,
    onDeleteLog: (String) -> Unit,
    onBack: () -> Unit
) {
    val ext = LocalVitalifeColors.current
    val goalMl = (profile?.waterGoalMl ?: 2000).coerceAtLeast(500)
    val todayLogs = hydrationLogs.filter { it.dateKey == todayKey }
    val todayTotal = todayLogs.sumOf { it.amountMl }

    val weeklyBars = last7Days.map { (dateKey, label) ->
        label to hydrationLogs.filter { it.dateKey == dateKey }.sumOf { it.amountMl }.toFloat()
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(strings.hydrationTrackerTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("hydration_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        NeonProgressRing(
                            progress = todayTotal.toFloat() / goalMl.toFloat(),
                            centerLabel = "$todayTotal ml",
                            subLabel = "/ $goalMl ml",
                            size = 154.dp,
                            strokeWidth = 13.dp
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = strings.hydrationDisclaimer,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { onAddWater(150, if (language == AppLanguage.BN) "পানি" else "Water") },
                            modifier = Modifier.weight(1f)
                        ) { Text("+150 ml") }
                        FilledTonalButton(
                            onClick = { onAddWater(250, if (language == AppLanguage.BN) "পানি" else "Water") },
                            modifier = Modifier.weight(1f).testTag("hydration_add_250")
                        ) { Text("+250 ml") }
                        FilledTonalButton(
                            onClick = { onAddWater(500, if (language == AppLanguage.BN) "পানি" else "Water") },
                            modifier = Modifier.weight(1f)
                        ) { Text("+500 ml") }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { onAddWater(250, if (language == AppLanguage.BN) "ডাবের পানি" else "Coconut Water") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (language == AppLanguage.BN) "+২৫০ ডাবের পানি" else "+250 Coconut")
                        }
                        FilledTonalButton(
                            onClick = { onAddWater(200, if (language == AppLanguage.BN) "ভেষজ চা" else "Herbal Tea") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (language == AppLanguage.BN) "+২০০ ভেষজ চা" else "+200 Herbal Tea")
                        }
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                    Text(
                        text = if (language == AppLanguage.BN) "সাপ্তাহিক পানি পানের ধারা" else "Weekly Hydration Trends",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(12.dp))
                    BarChartCard(
                        values = weeklyBars,
                        maxValue = goalMl.toFloat(),
                        barColorStart = ext.cyanAccent,
                        barColorEnd = ext.blueAccent
                    )
                }
            }

            item {
                Text(
                    text = strings.waterHistory,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)
                )
            }

            items(todayLogs, key = { it.id }) { log ->
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.WaterDrop, null, tint = ext.cyanAccent)
                            Spacer(Modifier.width(10.dp))
                            Text("${log.drinkType} • ${log.amountMl} ml", style = MaterialTheme.typography.titleMedium)
                        }
                        IconButton(onClick = { onDeleteLog(log.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = ext.coralAlert)
                        }
                    }
                }
            }
        }
    }
}

