package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.outlined.DirectionsRun
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.signOut
import com.example.core.AppLanguage
import com.example.core.PreferencesStore
import com.example.core.ThemeMode
import com.example.core.UiState
import com.example.core.configureAppCheck
import com.example.data.VitaAiService
import com.example.data.WellnessRepository
import com.example.i18n.stringsFor
import com.example.model.UserProfile
import com.example.ui.screens.ActivityScreen
import com.example.ui.screens.AuthAndSplashScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.HydrationTrackerScreen
import com.example.ui.screens.NutritionScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ReportsAndProfileScreen
import com.example.ui.screens.SleepScreen
import com.example.ui.screens.SmartBmiScreen
import com.example.ui.screens.VitaAiScreen
import com.example.ui.screens.WeeklyPlanScreen
import com.example.ui.theme.GlassCard
import com.example.ui.theme.VitalifeBackground
import com.example.ui.theme.VitalifeTheme
import com.example.viewmodel.WellnessViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

object Routes {
    const val HOME = "home"
    const val NUTRITION = "nutrition"
    const val SLEEP = "sleep"
    const val ACTIVITY = "activity"
    const val VITA_AI = "vita_ai"
    const val BMI = "bmi"
    const val HYDRATION = "hydration"
    const val WEEKLY_PLAN = "weekly_plan"
    const val REPORTS_PROFILE = "reports_profile"
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModels, or Firebase ops
        configureAppCheck(this, intent)

        // STEP 2: Enable Edge-to-Edge display
        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val prefs = remember(context) { PreferencesStore(context.applicationContext) }
            val preAuthLang by prefs.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.EN)
            val preAuthTheme by prefs.themeModeFlow.collectAsStateWithLifecycle(initialValue = ThemeMode.DARK)
            val scope = rememberCoroutineScope()

            val currentUser by Firebase.auth.authStateFlow()
                .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

            val user = currentUser
            var retryKey by remember { mutableIntStateOf(0) }
            if (user == null) {
                VitalifeTheme(themeMode = preAuthTheme, isBengali = preAuthLang == AppLanguage.BN) {
                    AuthAndSplashScreen(
                        strings = stringsFor(preAuthLang),
                        language = preAuthLang,
                        onLanguageChange = { lang -> scope.launch { prefs.setLanguage(lang) } },
                        onAuthSuccess = { /* authStateFlow updates automatically */ }
                    )
                }
            } else {
                key(user.uid, retryKey) {
                    AuthenticatedAppRoot(
                        currentUserId = user.uid,
                        retryKey = retryKey,
                        onRetry = { retryKey += 1 },
                        prefs = prefs
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedAppRoot(
    currentUserId: String,
    retryKey: Int,
    onRetry: () -> Unit,
    prefs: PreferencesStore
) {
    val viewModel: WellnessViewModel = viewModel(
        key = "${currentUserId}_$retryKey",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                WellnessViewModel(
                    repository = WellnessRepository(db),
                    aiService = VitaAiService(),
                    prefs = PreferencesStore(app),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val language by viewModel.language.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val strings = stringsFor(language)

    var isEditingProfile by remember { mutableStateOf(false) }

    VitalifeTheme(themeMode = themeMode, isBengali = language == AppLanguage.BN) {
        when (val state = profileState) {
            is UiState.Loading -> {
                VitalifeBackground {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }

            is UiState.Error -> {
                VitalifeBackground {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp)) {
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.error
                            )
                            Spacer(Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Button(onClick = onRetry) {
                                    Text(strings.retry)
                                }
                                OutlinedButton(onClick = { signOut(credentialManager, scope) }) {
                                    Text(strings.signOut)
                                }
                            }
                        }
                    }
                }
            }

            is UiState.Success -> {
                val profile: UserProfile? = state.data
                if (profile == null || !profile.onboardingCompleted || isEditingProfile) {
                    OnboardingScreen(
                        userId = currentUserId,
                        initialProfile = profile,
                        strings = strings,
                        language = language,
                        onLanguageChange = { viewModel.setLanguage(it) },
                        onComplete = { updated ->
                            viewModel.saveProfile(updated, isExisting = profile != null) {
                                isEditingProfile = false
                            }
                        }
                    )
                } else {
                    MainWellnessScaffold(
                        viewModel = viewModel,
                        profile = profile,
                        onEditProfile = { isEditingProfile = true },
                        onSignOut = { signOut(credentialManager, scope) },
                        onDeleteAccountData = {
                            viewModel.deleteAccountData {
                                signOut(credentialManager, scope)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MainWellnessScaffold(
    viewModel: WellnessViewModel,
    profile: UserProfile,
    onEditProfile: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccountData: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val language by viewModel.language.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val strings = stringsFor(language)

    val bmiLogs by viewModel.bmiLogs.collectAsStateWithLifecycle()
    val hydrationLogs by viewModel.hydrationLogs.collectAsStateWithLifecycle()
    val sleepLogs by viewModel.sleepLogs.collectAsStateWithLifecycle()
    val activityLogs by viewModel.activityLogs.collectAsStateWithLifecycle()
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val favoriteMeals by viewModel.favoriteMeals.collectAsStateWithLifecycle()
    val weeklyPlans by viewModel.weeklyPlans.collectAsStateWithLifecycle()
    val aiMeals by viewModel.aiMeals.collectAsStateWithLifecycle()
    val aiMealsLoading by viewModel.aiMealsLoading.collectAsStateWithLifecycle()
    val aiMealsError by viewModel.aiMealsError.collectAsStateWithLifecycle()
    val aiMealsGeneratedByAi by viewModel.aiMealsGeneratedByAi.collectAsStateWithLifecycle()
    val savedAiMessages by viewModel.aiMessages.collectAsStateWithLifecycle()
    val localAiMessages by viewModel.localChatMessages.collectAsStateWithLifecycle()
    val streamingAiText by viewModel.streamingAiText.collectAsStateWithLifecycle()
    val chatLoading by viewModel.chatLoading.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
    val dailyAiUsage by viewModel.dailyAiUsage.collectAsStateWithLifecycle()
    val weeklyPlanLoading by viewModel.weeklyPlanLoading.collectAsStateWithLifecycle()
    val weeklyPlanError by viewModel.weeklyPlanError.collectAsStateWithLifecycle()
    val dailyDecision by viewModel.dailyDecision.collectAsStateWithLifecycle()
    val dailyDecisionLoading by viewModel.dailyDecisionLoading.collectAsStateWithLifecycle()
    val dailyDecisionError by viewModel.dailyDecisionError.collectAsStateWithLifecycle()
    val smartSearchResults by viewModel.smartSearchResults.collectAsStateWithLifecycle()
    val smartSearchActive by viewModel.smartSearchActive.collectAsStateWithLifecycle()
    val smartSearchLoading by viewModel.smartSearchLoading.collectAsStateWithLifecycle()
    val smartSearchError by viewModel.smartSearchError.collectAsStateWithLifecycle()
    val notificationSettings by viewModel.notificationSettings.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    val tabs = listOf(
        BottomNavTab(Routes.HOME, strings.navHome, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
        BottomNavTab(Routes.NUTRITION, strings.navNutrition, Icons.Filled.Restaurant, Icons.Outlined.Restaurant, "nav_nutrition"),
        BottomNavTab(Routes.SLEEP, strings.navSleep, Icons.Filled.Bedtime, Icons.Outlined.Bedtime, "nav_sleep"),
        BottomNavTab(Routes.ACTIVITY, strings.navActivity, Icons.AutoMirrored.Filled.DirectionsRun, Icons.AutoMirrored.Outlined.DirectionsRun, "nav_activity"),
        BottomNavTab(Routes.VITA_AI, strings.navVitaAi, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_vita_ai")
    )

    val showBottomBar = currentRoute in tabs.map { it.route }

    fun navigateTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    VitalifeBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail && showBottomBar) {
                    NavigationRail {
                        Spacer(Modifier.height(16.dp))
                        tabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopTab(tab.route) },
                                icon = {
                                    Icon(
                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (!useRail && showBottomBar) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                            ) {
                                tabs.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTopTab(tab.route) },
                                        icon = {
                                            Icon(
                                                if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    val context = LocalContext.current
                    val last7 = remember(viewModel.todayKey, language) { viewModel.last7DaysKeys(language) }
                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME,
                        enterTransition = { fadeIn(animationSpec = tween(220)) },
                        exitTransition = { fadeOut(animationSpec = tween(180)) },
                        popEnterTransition = { fadeIn(animationSpec = tween(220)) },
                        popExitTransition = { fadeOut(animationSpec = tween(180)) },
                        modifier = Modifier.fillMaxSize().padding(innerPadding)
                    ) {
                        composable(Routes.HOME) {
                            HomeDashboardScreen(
                                profile = profile,
                                strings = strings,
                                language = language,
                                themeMode = themeMode,
                                todayKey = viewModel.todayKey,
                                last7Days = last7,
                                hydrationLogs = hydrationLogs,
                                sleepLogs = sleepLogs,
                                activityLogs = activityLogs,
                                habits = habits,
                                featuredMeal = aiMeals.firstOrNull(),
                                dailyDecision = dailyDecision,
                                dailyDecisionLoading = dailyDecisionLoading,
                                dailyDecisionError = dailyDecisionError,
                                onRunDailyDecision = { viewModel.runDailyWellnessDecision() },
                                onAddWater = { ml -> viewModel.addHydration(ml) },
                                onToggleHabit = { viewModel.toggleHabit(it) },
                                onAddHabit = { t, tBn, icon -> viewModel.addHabit(t, tBn, icon) },
                                onDeleteHabit = { viewModel.deleteHabit(it) },
                                onToggleTheme = {
                                    viewModel.setThemeMode(
                                        if (themeMode == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
                                    )
                                },
                                onToggleLanguage = {
                                    viewModel.setLanguage(
                                        if (language == AppLanguage.EN) AppLanguage.BN else AppLanguage.EN
                                    )
                                },
                                onOpenBmi = { navController.navigate(Routes.BMI) },
                                onOpenHydration = { navController.navigate(Routes.HYDRATION) },
                                onOpenWeeklyPlan = { navController.navigate(Routes.WEEKLY_PLAN) },
                                onOpenReportsProfile = { navController.navigate(Routes.REPORTS_PROFILE) },
                                onOpenNutrition = { navigateTopTab(Routes.NUTRITION) },
                                onOpenSleep = { navigateTopTab(Routes.SLEEP) },
                                onOpenActivity = { navigateTopTab(Routes.ACTIVITY) }
                            )
                        }

                        composable(Routes.NUTRITION) {
                            NutritionScreen(
                                profile = profile,
                                strings = strings,
                                language = language,
                                aiMeals = aiMeals,
                                aiMealsLoading = aiMealsLoading,
                                aiMealsError = aiMealsError,
                                aiMealsGeneratedByAi = aiMealsGeneratedByAi,
                                favorites = favoriteMeals,
                                smartSearchResults = smartSearchResults,
                                smartSearchActive = smartSearchActive,
                                smartSearchLoading = smartSearchLoading,
                                smartSearchError = smartSearchError,
                                onSmartSearch = { query, candidates -> viewModel.runSmartFoodMatch(query, candidates) },
                                onClearSmartSearch = { viewModel.clearSmartFoodMatch() },
                                onGenerateAllMeals = { veg, budget -> viewModel.generateAiMeals(veg, budget, null) },
                                onReplaceMeal = { slot, veg, budget -> viewModel.generateAiMeals(veg, budget, slot) },
                                onToggleFavorite = { viewModel.toggleFavoriteMeal(it) },
                                onDeleteFavorite = { viewModel.deleteFavoriteMealById(it) }
                            )
                        }

                        composable(Routes.SLEEP) {
                            SleepScreen(
                                profile = profile,
                                strings = strings,
                                language = language,
                                last7Days = last7,
                                sleepLogs = sleepLogs,
                                notificationSettings = notificationSettings,
                                onLogSleep = { bed, wake, mins, qual, notes ->
                                    viewModel.logSleep(bed, wake, mins, qual, notes)
                                },
                                onDeleteSleepLog = { viewModel.deleteSleepLog(it) },
                                onToggleBedtimeReminder = { enabled ->
                                    viewModel.updateNotificationSettings(
                                        notificationSettings.copy(bedtimeReminderEnabled = enabled),
                                        context = context
                                    )
                                }
                            )
                        }

                        composable(Routes.ACTIVITY) {
                            ActivityScreen(
                                strings = strings,
                                language = language,
                                last7Days = last7,
                                activityLogs = activityLogs,
                                onLogActivity = { type, title, mins, enjoy, notes ->
                                    viewModel.logActivity(type, title, mins, enjoy, notes)
                                },
                                onDeleteActivityLog = { viewModel.deleteActivityLog(it) }
                            )
                        }

                        composable(Routes.VITA_AI) {
                            val displayedMessages = if (profile.saveChatHistory) savedAiMessages else localAiMessages
                            VitaAiScreen(
                                profile = profile,
                                strings = strings,
                                language = language,
                                messages = displayedMessages,
                                streamingText = streamingAiText,
                                isLoading = chatLoading,
                                errorMessage = chatError,
                                dailyUsage = dailyAiUsage,
                                onSendMessage = { viewModel.sendChatPrompt(it) },
                                onRetryLast = { viewModel.retryLastChatPrompt() },
                                onEnableConsent = { viewModel.updateAiConsent(true) },
                                onClearChat = { viewModel.clearChatHistory() }
                            )
                        }

                        composable(Routes.BMI) {
                            SmartBmiScreen(
                                profile = profile,
                                strings = strings,
                                language = language,
                                bmiLogs = bmiLogs,
                                onCalculateAndSave = { h, w, age, unit -> viewModel.logBmi(h, w, age, unit) },
                                onDeleteBmiLog = { viewModel.deleteBmiLog(it) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.HYDRATION) {
                            HydrationTrackerScreen(
                                profile = profile,
                                strings = strings,
                                language = language,
                                todayKey = viewModel.todayKey,
                                last7Days = last7,
                                hydrationLogs = hydrationLogs,
                                onAddWater = { ml, drink -> viewModel.addHydration(ml, drink) },
                                onDeleteLog = { viewModel.deleteHydration(it) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.WEEKLY_PLAN) {
                            WeeklyPlanScreen(
                                strings = strings,
                                language = language,
                                plans = weeklyPlans,
                                isLoading = weeklyPlanLoading,
                                errorMessage = weeklyPlanError,
                                parseDays = { viewModel.parseWeeklyDays(it) },
                                onGeneratePlan = { viewModel.generateWeeklyPlan() },
                                onUpdateDay = { plan, idx, updated -> viewModel.updateWeeklyDayEntry(plan, idx, updated) },
                                onSaveMealFavorite = { name, slot -> viewModel.saveWeeklyMealToFavorites(name, slot) },
                                onDeletePlan = { viewModel.deleteWeeklyPlan(it) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.REPORTS_PROFILE) {
                            ReportsAndProfileScreen(
                                profile = profile,
                                strings = strings,
                                language = language,
                                themeMode = themeMode,
                                last7Days = last7,
                                hydrationLogs = hydrationLogs,
                                sleepLogs = sleepLogs,
                                activityLogs = activityLogs,
                                bmiLogs = bmiLogs,
                                habits = habits,
                                notificationSettings = notificationSettings,
                                onLanguageChange = { viewModel.setLanguage(it) },
                                onThemeChange = { viewModel.setThemeMode(it) },
                                onUpdateConsent = { viewModel.updateAiConsent(it) },
                                onUpdateSaveHistory = { viewModel.updateSaveChatHistory(it) },
                                onUpdateNotifications = { viewModel.updateNotificationSettings(it, context) },
                                onEditProfile = {
                                    navController.popBackStack()
                                    onEditProfile()
                                },
                                onSignOut = onSignOut,
                                onDeleteAccountData = onDeleteAccountData,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
