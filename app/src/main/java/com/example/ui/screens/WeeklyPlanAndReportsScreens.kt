package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.ThemeMode
import com.example.core.WellnessExporter
import com.example.core.WellnessNotifications
import com.example.i18n.AppStrings
import com.example.model.ActivityLog
import com.example.model.BmiLog
import com.example.model.HabitItem
import com.example.model.HydrationLog
import com.example.model.NotificationSettings
import com.example.model.SleepLog
import com.example.model.UserProfile
import com.example.model.WeeklyDayEntry
import com.example.model.WeeklyWellnessPlan
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GradientButton
import com.example.ui.theme.LocalVitalifeColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeeklyPlanScreen(
    strings: AppStrings,
    language: AppLanguage,
    plans: List<WeeklyWellnessPlan>,
    isLoading: Boolean,
    errorMessage: String?,
    parseDays: (String) -> List<WeeklyDayEntry>,
    onGeneratePlan: () -> Unit,
    onUpdateDay: (WeeklyWellnessPlan, Int, WeeklyDayEntry) -> Unit,
    onSaveMealFavorite: (mealName: String, slot: String) -> Unit,
    onDeletePlan: (String) -> Unit,
    onBack: () -> Unit
) {
    val ext = LocalVitalifeColors.current
    var selectedPlanIdx by remember { mutableIntStateOf(0) }
    val safeIdx = selectedPlanIdx.coerceIn(0, (plans.size - 1).coerceAtLeast(0))
    val activePlan = plans.getOrNull(safeIdx)
    val dayEntries = remember(activePlan) {
        activePlan?.let { parseDays(it.daysJson) } ?: emptyList()
    }

    var editingPair by remember { mutableStateOf<Pair<Int, WeeklyDayEntry>?>(null) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(strings.weeklyPlanTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("weekly_plan_back_btn")) {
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
                Column(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                    GradientButton(
                        text = if (isLoading) strings.loading else strings.generateWeeklyPlan,
                        enabled = !isLoading,
                        onClick = onGeneratePlan,
                        leadingIcon = {
                            if (isLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Filled.AutoAwesome, null, tint = Color.White)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("generate_weekly_plan_btn")
                    )
                    if (errorMessage != null) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = errorMessage,
                                color = ext.coralAlert,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onGeneratePlan, enabled = !isLoading) {
                                Text(strings.retry, color = ext.cyanAccent)
                            }
                        }
                    }
                }
            }

            if (plans.size > 1) {
                item {
                    Column(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                        Text(strings.previousPlans, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            plans.take(4).forEachIndexed { idx, p ->
                                FilterChip(
                                    selected = safeIdx == idx,
                                    onClick = { selectedPlanIdx = idx },
                                    label = { Text(p.weekStartDate) }
                                )
                            }
                        }
                    }
                }
            }

            if (activePlan == null) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                        Text(
                            text = if (language == AppLanguage.BN) {
                                "আপনার ব্যক্তিগত ৭ দিনের সুষম খাবার, ঘুম ও মুভমেন্ট প্ল্যান তৈরি করতে উপরের বাটনে ট্যাপ করুন।"
                            } else {
                                "Tap the button above to generate your personalized 7-day Bangladeshi meal, sleep, hydration, and activity plan with Gemini."
                            },
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            } else {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = activePlan.title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = {
                                onDeletePlan(activePlan.id)
                                selectedPlanIdx = 0
                            }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete plan", tint = ext.coralAlert)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("${strings.sleepTitle}: ${activePlan.sleepRoutine}", style = MaterialTheme.typography.bodyMedium)
                        Text("${strings.activityTitle}: ${activePlan.activityPlan}", style = MaterialTheme.typography.bodyMedium)
                        Text("${strings.hydrationTitle}: ${activePlan.hydrationNote}", style = MaterialTheme.typography.bodyMedium, color = ext.cyanAccent)
                    }
                }

                itemsIndexed(dayEntries) { idx, day ->
                    GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(day.dayName, style = MaterialTheme.typography.titleMedium, color = ext.cyanAccent, fontWeight = FontWeight.Bold)
                            IconButton(onClick = { editingPair = idx to day }) {
                                Icon(
                                    Icons.Filled.Edit,
                                    contentDescription = if (language == AppLanguage.BN) "সম্পাদনা করুন" else "Edit day"
                                )
                            }
                        }
                        Text("${strings.breakfast}: ${day.breakfast}", style = MaterialTheme.typography.bodyMedium)
                        Text("${strings.lunch}: ${day.lunch}", style = MaterialTheme.typography.bodyMedium)
                        Text("${strings.dinner}: ${day.dinner}", style = MaterialTheme.typography.bodyMedium)
                        Text("${strings.snacks}: ${day.snack}", style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(6.dp))
                        Text("${strings.activityTitle}: ${day.activityIdea}", style = MaterialTheme.typography.bodyMedium, color = ext.mintSuccess)
                        Text("${strings.habitsTitle}: ${day.habitFocus}", style = MaterialTheme.typography.labelLarge, color = ext.violetAccent)
                        Spacer(Modifier.height(8.dp))
                        AssistChip(
                            onClick = { onSaveMealFavorite(day.lunch, "lunch") },
                            leadingIcon = { Icon(Icons.Filled.FavoriteBorder, null, modifier = Modifier.size(16.dp)) },
                            label = {
                                Text(if (language == AppLanguage.BN) "দুপুরের খাবার সংরক্ষণ করুন" else "Save Lunch to Favorites")
                            }
                        )
                    }
                }
            }
        }
    }

    editingPair?.let { (idx, day) ->
        var breakfast by remember(day) { mutableStateOf(day.breakfast) }
        var lunch by remember(day) { mutableStateOf(day.lunch) }
        var dinner by remember(day) { mutableStateOf(day.dinner) }
        var snack by remember(day) { mutableStateOf(day.snack) }

        AlertDialog(
            onDismissRequest = { editingPair = null },
            title = { Text(day.dayName) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = breakfast, onValueChange = { breakfast = it }, label = { Text(strings.breakfast) })
                    OutlinedTextField(value = lunch, onValueChange = { lunch = it }, label = { Text(strings.lunch) })
                    OutlinedTextField(value = dinner, onValueChange = { dinner = it }, label = { Text(strings.dinner) })
                    OutlinedTextField(value = snack, onValueChange = { snack = it }, label = { Text(strings.snacks) })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    activePlan?.let { plan ->
                        onUpdateDay(plan, idx, day.copy(breakfast = breakfast, lunch = lunch, dinner = dinner, snack = snack))
                    }
                    editingPair = null
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { editingPair = null }) { Text(strings.cancel) }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReportsAndProfileScreen(
    profile: UserProfile?,
    strings: AppStrings,
    language: AppLanguage,
    themeMode: ThemeMode,
    last7Days: List<Pair<String, String>>,
    hydrationLogs: List<HydrationLog>,
    sleepLogs: List<SleepLog>,
    activityLogs: List<ActivityLog>,
    bmiLogs: List<BmiLog>,
    habits: List<HabitItem>,
    notificationSettings: NotificationSettings,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onUpdateConsent: (Boolean) -> Unit,
    onUpdateSaveHistory: (Boolean) -> Unit,
    onUpdateNotifications: (NotificationSettings) -> Unit,
    onEditProfile: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccountData: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val ext = LocalVitalifeColors.current
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var notificationStatus by remember { mutableStateOf<String?>(null) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            notificationStatus = null
            WellnessNotifications.sendWellnessReminder(
                context = context,
                language = language,
                title = "VITALIFE AI",
                body = if (language == AppLanguage.BN) {
                    "সুস্থতার রিমাইন্ডার সক্রিয় হয়েছে! পানি পান করতে ভুলবেন না।"
                } else {
                    "Wellness reminders enabled! Remember to take a hydration & stretch break."
                }
            )
        } else {
            notificationStatus = if (language == AppLanguage.BN) {
                "নোটিফিকেশন অনুমতি প্রত্যাখ্যান করা হয়েছে।"
            } else {
                "Notification permission denied. Enable in system settings anytime."
            }
        }
    }

    fun handleReminderToggle(updated: NotificationSettings, enabled: Boolean) {
        onUpdateNotifications(updated)
        if (enabled && !WellnessNotifications.hasNotificationPermission(context) &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(strings.profileSettingsTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("profile_back_btn")) {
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
                    val memberFallback = if (language == AppLanguage.BN) "VITALIFE সদস্য" else "VITALIFE Member"
                    Text(
                        text = profile?.displayName?.ifBlank { memberFallback } ?: memberFallback,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (language == AppLanguage.BN) {
                            "বয়স: ${profile?.age ?: "-"} • ${profile?.countryCulture ?: "Bangladesh"} • ${profile?.dietType ?: "balanced"}"
                        } else {
                            "Age: ${profile?.age ?: "-"} • ${profile?.countryCulture ?: "Bangladesh"} • ${profile?.dietType ?: "balanced"}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = onEditProfile, modifier = Modifier.testTag("edit_profile_btn")) {
                        Icon(Icons.Filled.Edit, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.editProfile)
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                    Text(strings.languageLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = language == AppLanguage.EN,
                            onClick = { onLanguageChange(AppLanguage.EN) },
                            label = { Text("English") }
                        )
                        FilterChip(
                            selected = language == AppLanguage.BN,
                            onClick = { onLanguageChange(AppLanguage.BN) },
                            label = { Text("বাংলা") }
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(strings.darkModeLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = themeMode == ThemeMode.DARK, onClick = { onThemeChange(ThemeMode.DARK) }, label = { Text(strings.darkTheme) })
                        FilterChip(selected = themeMode == ThemeMode.LIGHT, onClick = { onThemeChange(ThemeMode.LIGHT) }, label = { Text(strings.lightTheme) })
                        FilterChip(selected = themeMode == ThemeMode.SYSTEM, onClick = { onThemeChange(ThemeMode.SYSTEM) }, label = { Text(strings.systemTheme) })
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                    Text(strings.habitCalendarTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    if (habits.isEmpty()) {
                        Text(
                            text = if (language == AppLanguage.BN) "এখনো কোনো অভ্যাস যুক্ত করা হয়নি।" else "No habits tracked yet.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        habits.forEach { habit ->
                            Text(
                                text = if (language == AppLanguage.BN) habit.titleBn else habit.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                last7Days.forEach { (dateKey, label) ->
                                    val done = habit.completedDates.contains(dateKey)
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .background(
                                                    if (done) ext.mintSuccess else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                                    CircleShape
                                                )
                                        )
                                        Text(label.take(2), style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                        }
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Notifications, null, tint = ext.cyanAccent)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.notificationsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(8.dp))
                    SettingSwitchRow(
                        label = strings.hydrationTitle,
                        checked = notificationSettings.hydrationRemindersEnabled,
                        onCheckedChange = {
                            handleReminderToggle(notificationSettings.copy(hydrationRemindersEnabled = it), it)
                        }
                    )
                    SettingSwitchRow(
                        label = strings.bedtimeReminder,
                        checked = notificationSettings.bedtimeReminderEnabled,
                        onCheckedChange = {
                            handleReminderToggle(notificationSettings.copy(bedtimeReminderEnabled = it), it)
                        }
                    )
                    SettingSwitchRow(
                        label = strings.movementBreaksTitle,
                        checked = notificationSettings.movementBreaksEnabled,
                        onCheckedChange = {
                            handleReminderToggle(notificationSettings.copy(movementBreaksEnabled = it), it)
                        }
                    )
                    SettingSwitchRow(
                        label = strings.mealRemindersLabel,
                        checked = notificationSettings.mealRemindersEnabled,
                        onCheckedChange = {
                            handleReminderToggle(notificationSettings.copy(mealRemindersEnabled = it), it)
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            if (WellnessNotifications.hasNotificationPermission(context)) {
                                WellnessNotifications.sendWellnessReminder(
                                    context = context,
                                    language = language,
                                    title = "VITALIFE AI",
                                    body = if (language == AppLanguage.BN) {
                                        "পানি পান ও হালকা স্ট্রেচিংয়ের সময় হয়েছে!"
                                    } else {
                                        "Time for a mindful hydration & posture break!"
                                    }
                                )
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("test_notification_btn")
                    ) {
                        Text(strings.testNotification)
                    }
                    if (notificationStatus != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(notificationStatus.orEmpty(), color = ext.amberWarning, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                    Text(strings.aiConsentTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    SettingSwitchRow(
                        label = strings.aiConsentToggle,
                        checked = profile?.aiConsentGranted == true,
                        onCheckedChange = onUpdateConsent
                    )
                    SettingSwitchRow(
                        label = strings.saveChatHistoryToggle,
                        checked = profile?.saveChatHistory == true,
                        onCheckedChange = onUpdateSaveHistory
                    )
                    Spacer(Modifier.height(10.dp))
                    GradientButton(
                        text = strings.exportPdfReport,
                        onClick = {
                            WellnessExporter.exportWeeklyPdfAndShare(
                                context, profile, hydrationLogs, sleepLogs, activityLogs, bmiLogs, habits, language
                            )
                        },
                        leadingIcon = { Icon(Icons.Filled.PictureAsPdf, null, tint = Color.White) },
                        modifier = Modifier.fillMaxWidth().testTag("export_pdf_btn")
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            WellnessExporter.exportJsonAndShare(
                                context, profile, hydrationLogs, sleepLogs, activityLogs, bmiLogs, habits
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("export_json_btn")
                    ) {
                        Icon(Icons.Filled.Download, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.exportJsonData)
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier.fillMaxWidth().testTag("sign_out_btn")
                    ) {
                        Text(strings.signOut)
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { showDeleteConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = ext.coralAlert),
                        modifier = Modifier.fillMaxWidth().testTag("delete_account_btn")
                    ) {
                        Icon(Icons.Filled.DeleteForever, null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.deleteAccount)
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.deleteAccount) },
            text = { Text(strings.deleteAccountConfirm) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDeleteAccountData()
                }) { Text(strings.confirmDelete, color = ext.coralAlert) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f).padding(end = 10.dp)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

