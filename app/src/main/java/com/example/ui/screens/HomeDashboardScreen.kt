package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLanguage
import com.example.core.ThemeMode
import com.example.i18n.AppStrings
import com.example.model.ActivityLog
import com.example.model.DailyDecisionRubric
import com.example.model.DailyDecisionVerdict
import com.example.model.HabitItem
import com.example.model.HydrationLog
import com.example.model.MealSuggestion
import com.example.model.SleepLog
import com.example.model.UserProfile
import com.example.ui.theme.BarChartCard
import com.example.ui.theme.GlassCard
import com.example.ui.theme.LocalVitalifeColors
import com.example.ui.theme.NeonProgressRing

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeDashboardScreen(
    profile: UserProfile?,
    strings: AppStrings,
    language: AppLanguage,
    themeMode: ThemeMode,
    todayKey: String,
    last7Days: List<Pair<String, String>>,
    hydrationLogs: List<HydrationLog>,
    sleepLogs: List<SleepLog>,
    activityLogs: List<ActivityLog>,
    habits: List<HabitItem>,
    featuredMeal: MealSuggestion?,
    dailyDecision: DailyDecisionRubric?,
    dailyDecisionLoading: Boolean,
    dailyDecisionError: String?,
    onRunDailyDecision: () -> Unit,
    onAddWater: (Int) -> Unit,
    onToggleHabit: (HabitItem) -> Unit,
    onAddHabit: (title: String, titleBn: String, iconKey: String) -> Unit,
    onDeleteHabit: (habitId: String) -> Unit,
    onToggleTheme: () -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenBmi: () -> Unit,
    onOpenHydration: () -> Unit,
    onOpenWeeklyPlan: () -> Unit,
    onOpenReportsProfile: () -> Unit,
    onOpenNutrition: () -> Unit,
    onOpenSleep: () -> Unit,
    onOpenActivity: () -> Unit
) {
    val ext = LocalVitalifeColors.current
    val todayWaterMl = hydrationLogs.filter { it.dateKey == todayKey }.sumOf { it.amountMl }
    val waterGoalMl = (profile?.waterGoalMl ?: 2000).coerceAtLeast(500)
    val todaySleepMins = sleepLogs.firstOrNull { it.dateKey == todayKey }?.durationMinutes
        ?: sleepLogs.firstOrNull()?.durationMinutes ?: 0
    val targetSleepMins = if ((profile?.age ?: 24) in 13..18) 540f else 480f
    val todayActivityMins = activityLogs.filter { it.dateKey == todayKey }.sumOf { it.durationMinutes }
    val completedHabitsToday = habits.count { it.completedDates.contains(todayKey) }

    val waterScore = (todayWaterMl.toFloat() / waterGoalMl.toFloat()).coerceIn(0f, 1f) * 25f
    val sleepScore = (todaySleepMins.toFloat() / targetSleepMins).coerceIn(0f, 1f) * 25f
    val moveScore = (todayActivityMins.toFloat() / 30f).coerceIn(0f, 1f) * 25f
    val habitScore = if (habits.isEmpty()) 0f else (completedHabitsToday.toFloat() / habits.size.toFloat()).coerceIn(0f, 1f) * 25f
    val momentumTarget = (waterScore + sleepScore + moveScore + habitScore).toInt().coerceIn(0, 100)
    val animatedMomentum by animateIntAsState(
        targetValue = momentumTarget,
        animationSpec = tween(durationMillis = 800),
        label = "momentumScore"
    )

    var showAddHabitDialog by remember { mutableStateOf(false) }

    val weeklyWaterBars = last7Days.map { (dateKey, label) ->
        label to hydrationLogs.filter { it.dateKey == dateKey }.sumOf { it.amountMl }.toFloat()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${strings.welcomePrefix} ${profile?.displayName?.ifBlank { strings.friendFallback } ?: strings.friendFallback}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = strings.tagline,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AssistChip(
                        onClick = onToggleLanguage,
                        label = { Text(if (language == AppLanguage.EN) "বাংলা" else "EN") },
                        modifier = Modifier.testTag("home_lang_toggle")
                    )
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.testTag("home_theme_toggle")
                    ) {
                        Icon(
                            imageVector = if (themeMode == ThemeMode.LIGHT) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                            contentDescription = "Toggle theme",
                            tint = ext.cyanAccent
                        )
                    }
                    IconButton(
                        onClick = onOpenReportsProfile,
                        modifier = Modifier.testTag("home_profile_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = strings.reportsAndProfile,
                            tint = ext.violetAccent
                        )
                    }
                }
            }
        }

        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_wellness),
                        contentDescription = "Wellness hero banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(22.dp))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xDE070D1D),
                                        Color(0xA8070D1D),
                                        Color(0x55070D1D)
                                    )
                                )
                            )
                            .padding(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = strings.todaysOverview,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (language == AppLanguage.BN) {
                                        "পানি: $todayWaterMl/$waterGoalMl ml • ঘুম: ${todaySleepMins / 60}ঘ • ব্যায়াম: ${todayActivityMins}মি"
                                    } else {
                                        "Water: $todayWaterMl/$waterGoalMl ml • Sleep: ${todaySleepMins / 60}h • Move: ${todayActivityMins}m"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFDCE9FF)
                                )
                                Spacer(Modifier.height(2.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = onOpenWeeklyPlan,
                                        modifier = Modifier.testTag("home_weekly_plan_btn")
                                    ) {
                                        Icon(Icons.Filled.CalendarMonth, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.weeklyPlan)
                                    }
                                    FilledTonalButton(
                                        onClick = onOpenBmi,
                                        modifier = Modifier.testTag("home_bmi_btn")
                                    ) {
                                        Icon(Icons.Filled.MonitorWeight, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.smartBmi)
                                    }
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            AnimatedVisibility(visible = true, enter = fadeIn(tween(500))) {
                                NeonProgressRing(
                                    progress = animatedMomentum / 100f,
                                    centerLabel = "$animatedMomentum%",
                                    subLabel = strings.wellnessScoreLabel.split(" ").lastOrNull() ?: "Score",
                                    size = 86.dp,
                                    strokeWidth = 8.dp,
                                    startColor = ext.mintSuccess,
                                    endColor = ext.cyanAccent
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            AiDecisionRubricCard(
                decision = dailyDecision,
                isLoading = dailyDecisionLoading,
                errorMessage = dailyDecisionError,
                strings = strings,
                language = language,
                onEvaluate = onRunDailyDecision,
                modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassCard(
                    modifier = Modifier.weight(1f),
                    onClick = onOpenHydration
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.WaterDrop, null, tint = ext.cyanAccent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.hydrationTitle, style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(10.dp))
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        NeonProgressRing(
                            progress = todayWaterMl.toFloat() / waterGoalMl.toFloat(),
                            centerLabel = "${todayWaterMl}ml",
                            subLabel = "/ ${waterGoalMl}ml",
                            size = 104.dp,
                            strokeWidth = 9.dp
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    FilledTonalButton(
                        onClick = { onAddWater(250) },
                        modifier = Modifier.fillMaxWidth().testTag("home_add_water_btn")
                    ) {
                        Text("+250 ml")
                    }
                }

                GlassCard(
                    modifier = Modifier.weight(1f),
                    onClick = onOpenSleep
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Bedtime, null, tint = ext.violetAccent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.sleepTitle, style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(10.dp))
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        NeonProgressRing(
                            progress = todaySleepMins / targetSleepMins,
                            centerLabel = "${todaySleepMins / 60}h ${todaySleepMins % 60}m",
                            subLabel = profile?.bedtimeTarget ?: "22:30",
                            size = 104.dp,
                            strokeWidth = 9.dp,
                            startColor = ext.violetAccent,
                            endColor = ext.blueAccent
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "${profile?.bedtimeTarget ?: "22:30"} → ${profile?.wakeTarget ?: "06:30"}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }
        }

        if (featuredMeal != null) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                    onClick = onOpenNutrition
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Restaurant, null, tint = ext.mintSuccess)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.nutritionTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = if (language == AppLanguage.BN) "দেখুন →" else "View →",
                            style = MaterialTheme.typography.labelLarge,
                            color = ext.cyanAccent
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (language == AppLanguage.BN) featuredMeal.nameBn else featuredMeal.nameEn,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (language == AppLanguage.BN) featuredMeal.descriptionBn else featuredMeal.descriptionEn,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                onClick = onOpenActivity
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Filled.DirectionsWalk, null, tint = ext.mintSuccess)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.activityTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = if (language == AppLanguage.BN) "$todayActivityMins মিনিট আজ" else "$todayActivityMins min today",
                        style = MaterialTheme.typography.labelLarge,
                        color = ext.mintSuccess
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings.activityNote,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = strings.habitsTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$completedHabitsToday / ${habits.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = ext.mintSuccess
                        )
                    }
                    AssistChip(
                        onClick = { showAddHabitDialog = true },
                        leadingIcon = { Icon(Icons.Filled.Add, null, modifier = Modifier.size(16.dp)) },
                        label = { Text(strings.addHabitLabel) },
                        modifier = Modifier.testTag("add_habit_btn")
                    )
                }
                Spacer(Modifier.height(10.dp))
                if (habits.isEmpty()) {
                    Text(
                        text = if (language == AppLanguage.BN) "অভ্যাস লোড হচ্ছে..." else "Setting up your daily habits...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        habits.forEach { habit ->
                            val done = habit.completedDates.contains(todayKey)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .background(ext.cyanAccent.copy(alpha = 0.14f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = habitIcon(habit.iconKey),
                                            contentDescription = null,
                                            tint = ext.cyanAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = if (language == AppLanguage.BN) habit.titleBn else habit.title,
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onToggleHabit(habit) },
                                        modifier = Modifier.testTag("habit_toggle_${habit.iconKey}")
                                    ) {
                                        Icon(
                                            imageVector = if (done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                            contentDescription = "Toggle habit",
                                            tint = if (done) ext.mintSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (habits.size > 1) {
                                        IconButton(onClick = { onDeleteHabit(habit.id) }) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = "Delete habit",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                Text(
                    text = strings.weeklyInsights,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (language == AppLanguage.BN) "গত ৭ দিনের পানি পানের প্রবণতা (ml)" else "7-Day Hydration Trend (ml)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                BarChartCard(
                    values = weeklyWaterBars,
                    maxValue = waterGoalMl.toFloat(),
                    barColorStart = ext.cyanAccent,
                    barColorEnd = ext.blueAccent
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickShortcutCard(
                    title = strings.reportsAndProfile,
                    icon = Icons.Filled.Person,
                    accent = ext.violetAccent,
                    onClick = onOpenReportsProfile,
                    modifier = Modifier.weight(1f)
                )
                QuickShortcutCard(
                    title = strings.smartBmi,
                    icon = Icons.Filled.MonitorWeight,
                    accent = ext.amberWarning,
                    onClick = onOpenBmi,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showAddHabitDialog) {
        var newHabitTitle by remember { mutableStateOf("") }
        var selectedIcon by remember { mutableStateOf("check") }
        AlertDialog(
            onDismissRequest = { showAddHabitDialog = false },
            title = { Text(strings.addHabitLabel) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newHabitTitle,
                        onValueChange = { newHabitTitle = it.take(120) },
                        placeholder = { Text(strings.habitTitleHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("water", "walk", "nutrition", "sleep", "check").forEach { key ->
                            FilterChip(
                                selected = selectedIcon == key,
                                onClick = { selectedIcon = key },
                                label = { Icon(habitIcon(key), contentDescription = key, modifier = Modifier.size(18.dp)) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = newHabitTitle.isNotBlank(),
                    onClick = {
                        val clean = newHabitTitle.trim()
                        onAddHabit(clean, clean, selectedIcon)
                        showAddHabitDialog = false
                    }
                ) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showAddHabitDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun QuickShortcutCard(
    title: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun habitIcon(key: String): ImageVector = when (key) {
    "water" -> Icons.Filled.WaterDrop
    "walk" -> Icons.AutoMirrored.Filled.DirectionsWalk
    "nutrition" -> Icons.Filled.Restaurant
    "sleep" -> Icons.Filled.Bedtime
    else -> Icons.Filled.CheckCircle
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiDecisionRubricCard(
    decision: DailyDecisionRubric?,
    isLoading: Boolean,
    errorMessage: String?,
    strings: AppStrings,
    language: AppLanguage,
    onEvaluate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalVitalifeColors.current
    GlassCard(
        modifier = modifier,
        borderColor = ext.violetAccent.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.AutoAwesome, null, tint = ext.violetAccent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = strings.aiDecideTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.width(8.dp))
            FilledTonalButton(
                onClick = onEvaluate,
                enabled = !isLoading,
                modifier = Modifier.testTag("home_ai_decide_btn")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Text(strings.aiDecideAction)
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        if (errorMessage != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.coralAlert,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onEvaluate) {
                    Text(strings.retry, color = ext.cyanAccent)
                }
            }
        } else if (decision == null) {
            Text(
                text = strings.aiDecideHint,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            val (verdictLabel, verdictColor) = when (decision.verdict) {
                DailyDecisionVerdict.THRIVING -> strings.verdictThriving to ext.mintSuccess
                DailyDecisionVerdict.STEADY -> strings.verdictSteady to ext.cyanAccent
                DailyDecisionVerdict.NEEDS_ATTENTION -> strings.verdictNeedsAttention to ext.amberWarning
            }
            val categoryLabel = if (language == AppLanguage.BN) decision.categoryTagBn else decision.categoryTagEn

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(verdictColor.copy(alpha = 0.18f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${decision.balanceScore}/100 • $verdictLabel",
                        style = MaterialTheme.typography.labelLarge,
                        color = verdictColor,
                        fontWeight = FontWeight.Bold
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(ext.violetAccent.copy(alpha = 0.16f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = categoryLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = ext.violetAccent
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RubricCheckChip(label = strings.checkHydration, passed = decision.hydrationPassed)
                RubricCheckChip(label = strings.checkSleep, passed = decision.sleepPassed)
                RubricCheckChip(label = strings.checkMovement, passed = decision.movementPassed)
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = if (language == AppLanguage.BN) decision.nextDecisionBn else decision.nextDecisionEn,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun RubricCheckChip(label: String, passed: Boolean) {
    val ext = LocalVitalifeColors.current
    val tint = if (passed) ext.mintSuccess else ext.coralAlert
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(tint.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (passed) Icons.Filled.CheckCircle else Icons.Filled.Cancel,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = tint,
            fontWeight = FontWeight.SemiBold
        )
    }
}

