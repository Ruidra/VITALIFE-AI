package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLanguage
import com.example.i18n.AppStrings
import com.example.model.BangladeshiFoodLibrary
import com.example.model.FavoriteMeal
import com.example.model.MealMatchResult
import com.example.model.MealSuggestion
import com.example.model.UserProfile
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GradientButton
import com.example.ui.theme.LocalVitalifeColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NutritionScreen(
    profile: UserProfile?,
    strings: AppStrings,
    language: AppLanguage,
    aiMeals: List<MealSuggestion>,
    aiMealsLoading: Boolean,
    aiMealsError: String?,
    aiMealsGeneratedByAi: Boolean = false,
    favorites: List<FavoriteMeal>,
    smartSearchResults: List<MealMatchResult>,
    smartSearchActive: Boolean,
    smartSearchLoading: Boolean,
    smartSearchError: String?,
    onSmartSearch: (query: String, candidates: List<MealSuggestion>) -> Unit,
    onClearSmartSearch: () -> Unit,
    onGenerateAllMeals: (vegetarianOnly: Boolean, budgetOnly: Boolean) -> Unit,
    onReplaceMeal: (slot: String, vegetarianOnly: Boolean, budgetOnly: Boolean) -> Unit,
    onToggleFavorite: (MealSuggestion) -> Unit,
    onDeleteFavorite: (String) -> Unit
) {
    val ext = LocalVitalifeColors.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var vegOnly by remember { mutableStateOf(profile?.dietType == "vegetarian") }
    var budgetOnly by remember { mutableStateOf(false) }
    var allergySafeOnly by remember { mutableStateOf(true) }
    var slotFilter by remember { mutableStateOf("all") }
    var searchQuery by remember { mutableStateOf("") }
    var selectedMealDetail by remember { mutableStateOf<MealSuggestion?>(null) }

    val userAllergies = remember(profile) {
        profile?.allergies.orEmpty().map { it.lowercase().trim() }.filter { it.isNotBlank() }
    }

    fun passesFilters(meal: MealSuggestion): Boolean {
        if (slotFilter != "all" && meal.slot != slotFilter) return false
        if (vegOnly && !meal.vegetarian) return false
        if (budgetOnly && !meal.budgetFriendly) return false
        if (allergySafeOnly && userAllergies.isNotEmpty()) {
            val hay = (meal.allergyTags + meal.ingredients).joinToString(" ").lowercase()
            if (userAllergies.any { allergen -> hay.contains(allergen) }) return false
        }
        return true
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(strings.aiMealPlanner) },
                modifier = Modifier.testTag("nutrition_tab_ai")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text(strings.foodLibrary) },
                modifier = Modifier.testTag("nutrition_tab_library")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("${strings.favoritesTab} (${favorites.size})") },
                modifier = Modifier.testTag("nutrition_tab_favorites")
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if ((profile?.age ?: 24) in 2..19) {
                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                        borderColor = ext.mintSuccess.copy(alpha = 0.5f)
                    ) {
                        Text(
                            text = strings.teenNutritionNote,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.mintSuccess
                        )
                    }
                }
            }

            if (selectedTab == 0 || selectedTab == 1) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = vegOnly,
                                onClick = { vegOnly = !vegOnly },
                                label = { Text(strings.vegetarianFilter) },
                                modifier = Modifier.testTag("filter_veg")
                            )
                            FilterChip(
                                selected = budgetOnly,
                                onClick = { budgetOnly = !budgetOnly },
                                label = { Text(strings.budgetFriendly) },
                                modifier = Modifier.testTag("filter_budget")
                            )
                            FilterChip(
                                selected = allergySafeOnly,
                                onClick = { allergySafeOnly = !allergySafeOnly },
                                label = { Text(strings.allergySafe) },
                                modifier = Modifier.testTag("filter_allergy")
                            )
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                "all" to if (language == AppLanguage.BN) "সব বেলা" else "All Meals",
                                "breakfast" to strings.breakfast,
                                "lunch" to strings.lunch,
                                "dinner" to strings.dinner,
                                "snacks" to strings.snacks
                            ).forEach { (key, label) ->
                                FilterChip(
                                    selected = slotFilter == key,
                                    onClick = { slotFilter = key },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    item {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_bangladeshi_meal),
                                contentDescription = "Balanced Bangladeshi meal",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(145.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                            Spacer(Modifier.height(12.dp))
                            GradientButton(
                                text = if (aiMealsLoading) strings.loading else strings.generateMeals,
                                enabled = !aiMealsLoading,
                                onClick = { onGenerateAllMeals(vegOnly, budgetOnly) },
                                leadingIcon = {
                                    if (aiMealsLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(Icons.Filled.AutoAwesome, null, tint = MaterialTheme.colorScheme.onPrimary)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().testTag("generate_ai_meals_btn")
                            )
                            if (aiMealsError != null) {
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = aiMealsError,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ext.coralAlert,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = { onGenerateAllMeals(vegOnly, budgetOnly) }) {
                                        Text(strings.retry, color = ext.cyanAccent)
                                    }
                                }
                            } else if (aiMealsGeneratedByAi) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = if (language == AppLanguage.BN) "জেমিনি এআই দ্বারা সদ্য প্রস্তুত খাবার তালিকা" else "Freshly generated by VITA AI (Gemini)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ext.mintSuccess
                                )
                            }
                        }
                    }

                    val filteredAi = aiMeals.filter(::passesFilters)
                    val shownMeals = filteredAi.ifEmpty {
                        BangladeshiFoodLibrary.items.filter(::passesFilters)
                    }
                    items(shownMeals, key = { it.id }) { meal ->
                        val isSaved = favorites.any { it.foodId == meal.id }
                        MealSuggestionCard(
                            meal = meal,
                            strings = strings,
                            language = language,
                            isFavorite = isSaved,
                            replaceEnabled = !aiMealsLoading,
                            onClick = { selectedMealDetail = meal },
                            onToggleFavorite = { onToggleFavorite(meal) },
                            onReplace = { onReplaceMeal(meal.slot, vegOnly, budgetOnly) },
                            modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)
                        )
                    }
                }

                1 -> {
                    val catalogCandidates = (BangladeshiFoodLibrary.items + aiMeals)
                        .distinctBy { it.id }
                        .filter(::passesFilters)
                        .ifEmpty { BangladeshiFoodLibrary.items }

                    fun triggerSmartSearch(customQuery: String = searchQuery) {
                        val trimmed = customQuery.trim()
                        if (trimmed.isNotBlank()) {
                            searchQuery = trimmed
                            onSmartSearch(trimmed, catalogCandidates)
                        }
                    }

                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = {
                                        searchQuery = it
                                        if (it.isBlank() && smartSearchActive) {
                                            onClearSmartSearch()
                                        }
                                    },
                                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                                    placeholder = { Text(strings.searchFoodsHint) },
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(onSearch = { triggerSmartSearch() }),
                                    modifier = Modifier.weight(1f).testTag("food_library_search"),
                                    singleLine = true
                                )
                                FilledTonalButton(
                                    onClick = { triggerSmartSearch() },
                                    enabled = searchQuery.isNotBlank() && !smartSearchLoading,
                                    modifier = Modifier.testTag("food_library_smart_match_btn")
                                ) {
                                    if (smartSearchLoading) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.smartMatchLoading)
                                    } else {
                                        Icon(Icons.Filled.AutoAwesome, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.smartMatchAction)
                                    }
                                }
                            }

                            val semanticPrompts = if (language == AppLanguage.BN) {
                                listOf("আয়রনসমৃদ্ধ সাশ্রয়ী খাবার", "হালকা সহজপাচ্য রাতের খাবার", "পড়াশোনার মাঝে সতেজ নাস্তা")
                            } else {
                                listOf("High-iron budget meal", "Light soothing dinner", "Quick study energy snack")
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                semanticPrompts.forEach { preset ->
                                    AssistChip(
                                        onClick = { triggerSmartSearch(preset) },
                                        leadingIcon = {
                                            Icon(Icons.Filled.AutoAwesome, null, modifier = Modifier.size(14.dp), tint = ext.cyanAccent)
                                        },
                                        label = { Text(preset) }
                                    )
                                }
                            }

                            if (smartSearchError != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = smartSearchError,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ext.coralAlert,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = { triggerSmartSearch() }) {
                                        Text(strings.retry, color = ext.cyanAccent)
                                    }
                                }
                            } else if (smartSearchActive) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${strings.smartMatchHint} (${smartSearchResults.size})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ext.mintSuccess,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = {
                                            searchQuery = ""
                                            onClearSmartSearch()
                                        }
                                    ) {
                                        Text(strings.clearSmartMatch, color = ext.cyanAccent)
                                    }
                                }
                            }
                        }
                    }

                    if (smartSearchActive) {
                        if (smartSearchResults.isEmpty()) {
                            item {
                                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                                    Text(
                                        text = if (language == AppLanguage.BN) {
                                            "আপনার খোঁজার সাথে সরাসরি কোনো খাবার মেলেনি। অন্য শব্দ লিখে আবার চেষ্টা করুন।"
                                        } else {
                                            "No direct semantic match found for that query. Try another phrase or Reset."
                                        },
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        } else {
                            items(smartSearchResults, key = { it.meal.id }) { matched ->
                                val isSaved = favorites.any { it.foodId == matched.meal.id }
                                MealSuggestionCard(
                                    meal = matched.meal,
                                    strings = strings,
                                    language = language,
                                    isFavorite = isSaved,
                                    replaceEnabled = false,
                                    matchScore = matched.matchScore,
                                    matchReason = if (language == AppLanguage.BN) matched.reasonBn else matched.reasonEn,
                                    onClick = { selectedMealDetail = matched.meal },
                                    onToggleFavorite = { onToggleFavorite(matched.meal) },
                                    onReplace = null,
                                    modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)
                                )
                            }
                        }
                    } else {
                        val libraryMatches = BangladeshiFoodLibrary.items.filter { meal ->
                            passesFilters(meal) && (searchQuery.isBlank() ||
                                meal.nameEn.contains(searchQuery, ignoreCase = true) ||
                                meal.nameBn.contains(searchQuery, ignoreCase = true) ||
                                meal.ingredients.any { it.contains(searchQuery, ignoreCase = true) })
                        }
                        items(libraryMatches, key = { it.id }) { meal ->
                            val isSaved = favorites.any { it.foodId == meal.id }
                            MealSuggestionCard(
                                meal = meal,
                                strings = strings,
                                language = language,
                                isFavorite = isSaved,
                                replaceEnabled = false,
                                onClick = { selectedMealDetail = meal },
                                onToggleFavorite = { onToggleFavorite(meal) },
                                onReplace = null,
                                modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)
                            )
                        }
                    }
                }

                2 -> {
                    if (favorites.isEmpty()) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                                Text(
                                    text = if (language == AppLanguage.BN) {
                                        "এখনো কোনো খাবার সংরক্ষণ করা হয়নি।"
                                    } else {
                                        "No favorite meals saved yet. Tap Save on any meal card."
                                    },
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        }
                    } else {
                        items(favorites, key = { it.id }) { fav ->
                            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (language == AppLanguage.BN) fav.nameBn else fav.nameEn,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = fav.ingredients.joinToString(" • "),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onDeleteFavorite(fav.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Remove", tint = ext.coralAlert)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedMealDetail?.let { meal ->
        AlertDialog(
            onDismissRequest = { selectedMealDetail = null },
            title = {
                Text(if (language == AppLanguage.BN) meal.nameBn else meal.nameEn)
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (language == AppLanguage.BN) meal.descriptionBn else meal.descriptionEn,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(strings.ingredientsLabel, fontWeight = FontWeight.Bold)
                    meal.ingredients.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
                    Text(strings.prepLabel, fontWeight = FontWeight.Bold)
                    meal.prepSteps.forEachIndexed { i, step ->
                        Text("${i + 1}. $step", style = MaterialTheme.typography.bodyMedium)
                    }
                    Text("${strings.allergyInfoLabel}: ${meal.allergyTags.joinToString().ifBlank { strings.noneLabel }}")
                    Text("${strings.substitutionsLabel}: ${meal.substitutions}")
                    Text(
                        text = meal.verifiedNutrition,
                        style = MaterialTheme.typography.labelLarge,
                        color = ext.cyanAccent
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedMealDetail = null }) {
                    Text(strings.okLabel)
                }
            }
        )
    }
}

@Composable
private fun MealSuggestionCard(
    meal: MealSuggestion,
    strings: AppStrings,
    language: AppLanguage,
    isFavorite: Boolean,
    replaceEnabled: Boolean,
    matchScore: Int? = null,
    matchReason: String? = null,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onReplace: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val ext = LocalVitalifeColors.current
    val slotLabel = when (meal.slot) {
        "breakfast" -> strings.breakfast
        "lunch" -> strings.lunch
        "dinner" -> strings.dinner
        else -> strings.snacks
    }
    GlassCard(
        modifier = modifier,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(ext.cyanAccent.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = slotLabel.uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        color = ext.cyanAccent,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (matchScore != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(ext.mintSuccess.copy(alpha = 0.18f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "$matchScore%",
                            style = MaterialTheme.typography.labelLarge,
                            color = ext.mintSuccess,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Text(
                text = meal.verifiedNutrition,
                style = MaterialTheme.typography.labelSmall,
                color = ext.mintSuccess
            )
        }
        if (!matchReason.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = matchReason,
                style = MaterialTheme.typography.labelLarge,
                color = ext.violetAccent
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (language == AppLanguage.BN) meal.nameBn else meal.nameEn,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (language == AppLanguage.BN) meal.descriptionBn else meal.descriptionEn,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "${strings.ingredientsLabel}: ${meal.ingredients.joinToString(", ")}",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "${strings.substitutionsLabel}: ${meal.substitutions}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = if (isFavorite) ext.coralAlert else MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(6.dp))
                Text(if (isFavorite) strings.saved else strings.saveFavorite)
            }
            if (onReplace != null) {
                OutlinedButton(onClick = onReplace, enabled = replaceEnabled) {
                    Icon(Icons.Filled.Refresh, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.regenerate)
                }
            }
        }
    }
}

