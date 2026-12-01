package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.i18n.AppStrings
import com.example.model.UserProfile
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GradientButton
import com.example.ui.theme.LocalVitalifeColors
import com.example.ui.theme.VitalifeBackground

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    userId: String,
    initialProfile: UserProfile?,
    strings: AppStrings,
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onComplete: (UserProfile) -> Unit
) {
    val ext = LocalVitalifeColors.current
    var step by remember { mutableIntStateOf(1) }

    var nickname by remember { mutableStateOf(initialProfile?.displayName ?: "") }
    var ageText by remember { mutableStateOf((initialProfile?.age ?: 22).toString()) }
    var gender by remember { mutableStateOf(initialProfile?.gender ?: "unspecified") }
    var countryCulture by remember { mutableStateOf(initialProfile?.countryCulture ?: "Bangladesh") }
    var heightText by remember { mutableStateOf(initialProfile?.heightCm?.toInt()?.toString() ?: "") }
    var weightText by remember { mutableStateOf(initialProfile?.weightKg?.toInt()?.toString() ?: "") }
    var activityPattern by remember { mutableStateOf(initialProfile?.activityPattern ?: "moderately_active") }
    var dietType by remember { mutableStateOf(initialProfile?.dietType ?: "balanced") }
    var allergiesText by remember { mutableStateOf(initialProfile?.allergies?.joinToString(", ") ?: "") }
    var favoritesText by remember { mutableStateOf(initialProfile?.favoriteFoods?.joinToString(", ") ?: "Rice, Masoor Dal, Rui Fish, Shak") }
    var restrictionsText by remember { mutableStateOf(initialProfile?.restrictions?.joinToString(", ") ?: "") }
    var bedtimeTarget by remember { mutableStateOf(initialProfile?.bedtimeTarget ?: "22:30") }
    var wakeTarget by remember { mutableStateOf(initialProfile?.wakeTarget ?: "06:30") }
    var aiConsentGranted by remember { mutableStateOf(initialProfile?.aiConsentGranted ?: true) }
    var saveChatHistory by remember { mutableStateOf(initialProfile?.saveChatHistory ?: true) }

    VitalifeBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 580.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = strings.onboardingTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${strings.onboardingStep} $step / 4",
                    style = MaterialTheme.typography.labelLarge,
                    color = ext.cyanAccent
                )
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { step / 4f },
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                    color = ext.cyanAccent
                )
                Spacer(Modifier.height(18.dp))

                AnimatedContent(targetState = step, label = "onboardingStep") { currentStep ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        when (currentStep) {
                            1 -> {
                                Text(strings.languageLabel, style = MaterialTheme.typography.titleMedium)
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
                                OutlinedTextField(
                                    value = nickname,
                                    onValueChange = { nickname = it.take(80) },
                                    label = { Text(strings.nicknameLabel) },
                                    placeholder = { Text(strings.nicknameHint) },
                                    modifier = Modifier.fillMaxWidth().testTag("onboarding_nickname_input"),
                                    singleLine = true
                                )
                                Spacer(Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = ageText,
                                    onValueChange = { ageText = it.filter(Char::isDigit).take(3) },
                                    label = { Text(strings.ageLabel) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.fillMaxWidth().testTag("onboarding_age_input"),
                                    singleLine = true
                                )
                                Spacer(Modifier.height(12.dp))
                                Text(strings.genderOptionalLabel, style = MaterialTheme.typography.labelLarge)
                                Spacer(Modifier.height(6.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(
                                        "unspecified" to strings.genderUnspecified,
                                        "female" to strings.genderFemale,
                                        "male" to strings.genderMale,
                                        "non_binary" to strings.genderNonBinary
                                    ).forEach { (key, label) ->
                                        FilterChip(
                                            selected = gender == key,
                                            onClick = { gender = key },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = countryCulture,
                                    onValueChange = { countryCulture = it.take(80) },
                                    label = { Text(strings.countryCultureLabel) },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                            }

                            2 -> {
                                OutlinedTextField(
                                    value = heightText,
                                    onValueChange = { heightText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(6) },
                                    label = { Text(strings.heightCmLabel) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                Spacer(Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = weightText,
                                    onValueChange = { weightText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(6) },
                                    label = { Text(strings.weightKgLabel) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                Spacer(Modifier.height(16.dp))
                                Text(strings.activityPatternLabel, style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(8.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(
                                        "mostly_sedentary" to if (language == AppLanguage.BN) "কম সচল" else "Mostly Seated",
                                        "lightly_active" to if (language == AppLanguage.BN) "হালকা সচল" else "Lightly Active",
                                        "moderately_active" to if (language == AppLanguage.BN) "মাঝারি সচল" else "Moderately Active",
                                        "active" to if (language == AppLanguage.BN) "অনেক সচল" else "Very Active"
                                    ).forEach { (key, label) ->
                                        FilterChip(
                                            selected = activityPattern == key,
                                            onClick = { activityPattern = key },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                            }

                            3 -> {
                                Text(strings.dietPreferenceLabel, style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(8.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(
                                        "balanced" to if (language == AppLanguage.BN) "সুষম" else "Balanced",
                                        "vegetarian" to if (language == AppLanguage.BN) "নিরামিষ" else "Vegetarian",
                                        "pescatarian" to if (language == AppLanguage.BN) "মাছ-সবজি" else "Fish & Veg",
                                        "halal" to if (language == AppLanguage.BN) "হালাল" else "Halal"
                                    ).forEach { (key, label) ->
                                        FilterChip(
                                            selected = dietType == key,
                                            onClick = { dietType = key },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = allergiesText,
                                    onValueChange = { allergiesText = it.take(200) },
                                    label = { Text(strings.allergiesLabel) },
                                    placeholder = { Text("e.g. peanuts, shellfish, dairy") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                Spacer(Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = favoritesText,
                                    onValueChange = { favoritesText = it.take(200) },
                                    label = { Text(strings.favoriteFoodsLabel) },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                Spacer(Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = restrictionsText,
                                    onValueChange = { restrictionsText = it.take(200) },
                                    label = { Text(strings.restrictionsLabel) },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                            }

                            4 -> {
                                Text(strings.sleepScheduleLabel, style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    OutlinedTextField(
                                        value = bedtimeTarget,
                                        onValueChange = { bedtimeTarget = it.take(10) },
                                        label = { Text(strings.bedtimeLabel) },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = wakeTarget,
                                        onValueChange = { wakeTarget = it.take(10) },
                                        label = { Text(strings.wakeTimeLabel) },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                }
                                Spacer(Modifier.height(18.dp))
                                Text(
                                    text = strings.aiConsentTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ext.cyanAccent
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = strings.aiConsentDescription,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = strings.aiConsentToggle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f).padding(end = 12.dp)
                                    )
                                    Switch(
                                        checked = aiConsentGranted,
                                        onCheckedChange = { aiConsentGranted = it },
                                        modifier = Modifier.testTag("onboarding_ai_consent_switch")
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = strings.saveChatHistoryToggle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f).padding(end = 12.dp)
                                    )
                                    Switch(
                                        checked = saveChatHistory,
                                        onCheckedChange = { saveChatHistory = it }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 580.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (step > 1) {
                    OutlinedButton(
                        onClick = { step -= 1 },
                        modifier = Modifier.weight(1f).height(52.dp)
                    ) {
                        Text(strings.back)
                    }
                }
                GradientButton(
                    text = if (step < 4) strings.next else strings.finishSetup,
                    onClick = {
                        if (step < 4) {
                            step += 1
                        } else {
                            val parsedAge = (ageText.toIntOrNull() ?: 24).coerceIn(2, 120)
                            val parsedHeight = heightText.toDoubleOrNull()?.coerceIn(40.0, 260.0)
                            val parsedWeight = weightText.toDoubleOrNull()?.coerceIn(5.0, 450.0)
                            val allergies = allergiesText.split(",").map { it.trim() }.filter { it.isNotBlank() }.take(15)
                            val favorites = favoritesText.split(",").map { it.trim() }.filter { it.isNotBlank() }.take(15)
                            val restrictions = restrictionsText.split(",").map { it.trim() }.filter { it.isNotBlank() }.take(15)

                            onComplete(
                                UserProfile(
                                    userId = userId,
                                    displayName = nickname.trim(),
                                    age = parsedAge,
                                    gender = gender,
                                    heightCm = parsedHeight,
                                    weightKg = parsedWeight,
                                    language = language.code,
                                    countryCulture = countryCulture.trim().ifBlank { "Bangladesh" },
                                    dietType = dietType,
                                    allergies = allergies,
                                    favoriteFoods = favorites,
                                    restrictions = restrictions,
                                    activityPattern = activityPattern,
                                    bedtimeTarget = bedtimeTarget.ifBlank { "22:30" },
                                    wakeTarget = wakeTarget.ifBlank { "06:30" },
                                    waterGoalMl = if (parsedAge < 14) 1600 else 2200,
                                    aiConsentGranted = aiConsentGranted,
                                    saveChatHistory = saveChatHistory,
                                    onboardingCompleted = true
                                )
                            )
                        }
                    },
                    modifier = Modifier.weight(1.4f).testTag("onboarding_next_or_finish")
                )
            }
        }
    }
}
