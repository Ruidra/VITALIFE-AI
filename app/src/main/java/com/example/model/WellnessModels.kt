package com.example.model

import androidx.annotation.Keep
import com.example.core.AppLanguage
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.roundToInt

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val age: Int = 24,
    val gender: String = "unspecified",
    val heightCm: Double? = null,
    val weightKg: Double? = null,
    val language: String = "en",
    val countryCulture: String = "Bangladesh",
    val dietType: String = "balanced",
    val allergies: List<String> = emptyList(),
    val favoriteFoods: List<String> = emptyList(),
    val restrictions: List<String> = emptyList(),
    val activityPattern: String = "moderately_active",
    val bedtimeTarget: String = "22:30",
    val wakeTarget: String = "06:30",
    val waterGoalMl: Int = 2000,
    val aiConsentGranted: Boolean = false,
    val saveChatHistory: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val darkModePreference: String = "dark",
    val dailyAiUsageCount: Int = 0,
    val dailyAiUsageDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "userId" to uid,
            "displayName" to displayName.take(80),
            "age" to age.coerceIn(2, 120),
            "gender" to gender,
            "heightCm" to heightCm?.coerceIn(40.0, 260.0),
            "weightKg" to weightKg?.coerceIn(5.0, 450.0),
            "language" to language,
            "countryCulture" to countryCulture.take(80),
            "dietType" to dietType,
            "allergies" to allergies.take(15),
            "favoriteFoods" to favoriteFoods.take(15),
            "restrictions" to restrictions.take(15),
            "activityPattern" to activityPattern,
            "bedtimeTarget" to bedtimeTarget.take(10),
            "wakeTarget" to wakeTarget.take(10),
            "waterGoalMl" to waterGoalMl.coerceIn(500, 5000),
            "aiConsentGranted" to aiConsentGranted,
            "saveChatHistory" to saveChatHistory,
            "onboardingCompleted" to onboardingCompleted,
            "darkModePreference" to darkModePreference,
            "dailyAiUsageCount" to dailyAiUsageCount.coerceIn(0, 500),
            "dailyAiUsageDate" to dailyAiUsageDate.take(16),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class BmiLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val weightKg: Double = 0.0,
    val heightCm: Double = 0.0,
    val bmiValue: Double = 0.0,
    val ageAtEntry: Int = 24,
    val categoryLabel: String = "",
    val unitSystem: String = "metric",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HydrationLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val amountMl: Int = 250,
    val dateKey: String = "",
    val drinkType: String = "Water",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SleepLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val bedtime: String = "22:30",
    val wakeTime: String = "06:30",
    val durationMinutes: Int = 480,
    val qualityRating: Int = 4,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ActivityLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val activityType: String = "walking",
    val title: String = "",
    val durationMinutes: Int = 30,
    val enjoymentRating: Int = 4,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HabitItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val titleBn: String = "",
    val iconKey: String = "water",
    val completedDates: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FavoriteMeal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val foodId: String = "",
    val nameEn: String = "",
    val nameBn: String = "",
    val mealSlot: String = "lunch",
    val vegetarian: Boolean = false,
    val ingredients: List<String> = emptyList(),
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WeeklyWellnessPlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val weekStartDate: String = "",
    val daysJson: String = "[]",
    val sleepRoutine: String = "",
    val activityPlan: String = "",
    val hydrationNote: String = "",
    val habitsList: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val content: String = "",
    val language: String = "en",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val hydrationRemindersEnabled: Boolean = true,
    val bedtimeReminderEnabled: Boolean = true,
    val movementBreaksEnabled: Boolean = false,
    val mealRemindersEnabled: Boolean = false,
    val hydrationIntervalHours: Int = 2,
    val bedtimeHour: Int = 22,
    val bedtimeMinute: Int = 30,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class MealSuggestion(
    val id: String,
    val slot: String,
    val nameEn: String,
    val nameBn: String,
    val descriptionEn: String,
    val descriptionBn: String,
    val ingredients: List<String>,
    val prepSteps: List<String>,
    val allergyTags: List<String>,
    val substitutions: String,
    val verifiedNutrition: String,
    val vegetarian: Boolean,
    val budgetFriendly: Boolean
)

data class WeeklyDayEntry(
    val dayName: String,
    val breakfast: String,
    val lunch: String,
    val dinner: String,
    val snack: String,
    val activityIdea: String,
    val habitFocus: String
)

data class BmiResult(
    val bmiValue: Double,
    val categoryEn: String,
    val categoryBn: String,
    val isYouthOrTeen: Boolean,
    val educationalNoteEn: String,
    val educationalNoteBn: String
)

enum class DailyDecisionVerdict {
    THRIVING,
    STEADY,
    NEEDS_ATTENTION
}

data class DailyDecisionRubric(
    val verdict: DailyDecisionVerdict,
    val balanceScore: Int,
    val hydrationPassed: Boolean,
    val sleepPassed: Boolean,
    val movementPassed: Boolean,
    val categoryTagEn: String,
    val categoryTagBn: String,
    val nextDecisionEn: String,
    val nextDecisionBn: String
)

data class MealMatchResult(
    val meal: MealSuggestion,
    val matchScore: Int,
    val reasonEn: String,
    val reasonBn: String
)

object BmiCalculator {
    fun calculate(heightCm: Double, weightKg: Double, age: Int): BmiResult {
        val safeHeightM = (heightCm / 100.0).coerceAtLeast(0.4)
        val rawBmi = weightKg / (safeHeightM * safeHeightM)
        val rounded = (rawBmi * 10.0).roundToInt() / 10.0

        if (age in 2..19) {
            return BmiResult(
                bmiValue = rounded,
                categoryEn = "Age 2–19 Growth Reference (See Chart)",
                categoryBn = "২–১৯ বছর বয়স: বয়স-ভিত্তিক চার্ট প্রযোজ্য",
                isYouthOrTeen = true,
                educationalNoteEn = "Because you are under 20, adult BMI categories do not apply. Growth and development require validated WHO or CDC age- and sex-specific BMI-for-age charts reviewed with a doctor or nutritionist.",
                educationalNoteBn = "২০ বছরের কম বয়সীদের জন্য প্রাপ্তবয়স্কদের বিএমআই বিভাগ প্রযোজ্য নয়। সঠিক মূল্যায়নের জন্য বিশ্ব স্বাস্থ্য সংস্থা (WHO)-এর বয়স ও লিঙ্গভিত্তিক চার্ট দেখে চিকিৎসকের পরামর্শ নিন।"
            )
        }

        val (catEn, catBn) = when {
            rounded < 18.5 -> "Below 18.5 (Lower Reference Range)" to "১৮.৫-এর নিচে (নিম্ন রেফারেন্স)"
            rounded < 25.0 -> "18.5–24.9 (Standard Adult Range)" to "১৮.৫–২৪.৯ (সাধারণ প্রাপ্তবয়স্ক সীমা)"
            rounded < 30.0 -> "25.0–29.9 (Elevated Reference Range)" to "২৫.০–২৯.৯ (উচ্চতর রেফারেন্স)"
            else -> "30.0+ (Higher Reference Range)" to "৩০.০+ (অধিক উচ্চ রেফারেন্স)"
        }

        return BmiResult(
            bmiValue = rounded,
            categoryEn = catEn,
            categoryBn = catBn,
            isYouthOrTeen = false,
            educationalNoteEn = "BMI estimates body mass relative to height. It does not measure muscle, bone density, or overall health, and should never be used alone to prescribe weight loss or gain.",
            educationalNoteBn = "বিএমআই কেবল উচ্চতা ও ওজনের অনুপাত দেখায়। এটি পেশি, হাড়ের ঘনত্ব বা সামগ্রিক স্বাস্থ্য নির্ণয় করে না, এবং একা ওজন কমানো বা বাড়ানোর ভিত্তি নয়।"
        )
    }

    fun imperialToMetric(feet: Int, inches: Int, pounds: Double): Pair<Double, Double> {
        val totalInches = (feet * 12) + inches
        val cm = totalInches * 2.54
        val kg = pounds * 0.45359237
        return cm to kg
    }
}

object BangladeshiFoodLibrary {
    val items: List<MealSuggestion> = listOf(
        MealSuggestion(
            id = "bd_oat_banana_egg",
            slot = "breakfast",
            nameEn = "Whole-Wheat Roti, Boiled Egg & Papaya",
            nameBn = "আটার রুটি, সিদ্ধ ডিম ও পাকা পেঁপে",
            descriptionEn = "Balanced Bangladeshi morning meal offering complex carbs, complete protein, and vitamin-rich fruit.",
            descriptionBn = "জটিল শর্করা, সম্পূর্ণ প্রোটিন ও ভিটামিনসমৃদ্ধ পাকা পেঁপে সহ সুষম সকালের নাস্তা।",
            ingredients = listOf("2 whole-wheat atta rotis (60g flour)", "1 boiled egg", "150g ripe papaya", "1 tsp mustard/olive oil cucumber salad"),
            prepSteps = listOf("Knead whole-wheat atta with warm water and toast on a dry tawa.", "Boil egg for 8–9 minutes.", "Serve fresh sliced papaya and cucumber."),
            allergyTags = listOf("gluten", "wheat", "egg"),
            substitutions = "Swap atta roti for steamed rice or oats; swap egg for 120g plain yogurt (doi) + roasted chickpeas for vegetarian/egg-free.",
            verifiedNutrition = "Ref (USDA/INFS per serving): ~360 kcal | Protein ~14g | Fiber ~6g",
            vegetarian = false,
            budgetFriendly = true
        ),
        MealSuggestion(
            id = "bd_chira_doi_kola",
            slot = "breakfast",
            nameEn = "Chira, Plain Doi & Banana Bowl",
            nameBn = "চিড়া, টক দই ও পাকা কলা",
            descriptionEn = "Classic digestive-friendly Bangladeshi breakfast with probiotic yogurt, flattened rice, and potassium-rich banana.",
            descriptionBn = "সহজপাচ্য চিড়া, প্রোবায়োটিক দই ও পটাশিয়ামসমৃদ্ধ কলার চিরায়ত সুষম নাস্তা।",
            ingredients = listOf("50g flattened rice (chira)", "120g plain yogurt (doi)", "1 medium ripe banana", "1 tbsp roasted peanuts or chia"),
            prepSteps = listOf("Rinse chira briefly and drain.", "Mix gently with plain unsweetened yogurt.", "Top with sliced banana and nuts (omit nuts if allergic)."),
            allergyTags = listOf("dairy", "milk", "peanuts", "nuts"),
            substitutions = "Use plant-based soy yogurt for dairy-free; omit peanuts or swap with pumpkin seeds.",
            verifiedNutrition = "Ref (INFS/USDA per serving): ~340 kcal | Protein ~11g | Calcium ~160mg",
            vegetarian = true,
            budgetFriendly = true
        ),
        MealSuggestion(
            id = "bd_khichuri_veg",
            slot = "breakfast",
            nameEn = "Moong Dal Vegetable Khichuri",
            nameBn = "মুগ ডাল ও সবজির খিচুড়ি",
            descriptionEn = "Warm, comforting one-pot rice and lentil dish loaded with seasonal carrots, pumpkin, and spinach.",
            descriptionBn = "গাজর, মিষ্টিকুমড়া ও পালংশাক দিয়ে রান্না করা উষ্ণ ও পুষ্টিকর মুগ ডাল-চালের খিচুড়ি।",
            ingredients = listOf("60g parboiled rice", "35g yellow moong dal", "120g mixed carrot, pumpkin & spinach", "1 tsp turmeric, cumin & ginger", "1 tsp mustard oil"),
            prepSteps = listOf("Wash rice and moong dal thoroughly.", "Saute ginger and cumin lightly in 1 tsp mustard oil.", "Simmer rice, dal, and chopped vegetables with turmeric until soft."),
            allergyTags = listOf("mustard"),
            substitutions = "Use sunflower or soybean oil if sensitive to mustard.",
            verifiedNutrition = "Ref (INFS/USDA per serving): ~380 kcal | Protein ~13g | Fiber ~7g",
            vegetarian = true,
            budgetFriendly = true
        ),
        MealSuggestion(
            id = "bd_rice_dal_rui",
            slot = "lunch",
            nameEn = "Steamed Rice, Masoor Dal, Rui Fish & Lal Shak",
            nameBn = "ভাত, মসুর ডাল, রুই মাছ ও লাল শাক",
            descriptionEn = "Traditional balanced Bangladeshi lunch plate providing iron-rich leafy greens, omega-rich fish, and plant protein.",
            descriptionBn = "আয়রনসমৃদ্ধ লাল শাক, রুই মাছ ও মসুর ডালের ঐতিহ্যবাহী সুষম দুপুরের খাবার।",
            ingredients = listOf("150g cooked parboiled rice", "1 cup thick masoor dal", "100g lightly spiced rui fish curry", "100g sauteed red amaranth (lal shak)", "Fresh lemon wedge & cucumber"),
            prepSteps = listOf("Steam parboiled rice.", "Simmer red lentils with garlic and turmeric.", "Cook rui fish lightly with onion, tomato, and minimal oil; stir-fry lal shak with garlic."),
            allergyTags = listOf("fish"),
            substitutions = "Replace rui fish with paneer/tofu bhorta or boiled egg curry for vegetarian or fish-allergic users.",
            verifiedNutrition = "Ref (INFS/USDA per meal): ~520 kcal | Protein ~29g | Iron ~4.5mg",
            vegetarian = false,
            budgetFriendly = true
        ),
        MealSuggestion(
            id = "bd_rice_dal_chana_veg",
            slot = "lunch",
            nameEn = "Rice, Thick Dal, Chana Masala & Mixed Sabzi",
            nameBn = "ভাত, ঘন ডাল, ছোলা ভুনা ও পাঁচমিশালি সবজি",
            descriptionEn = "Plant-powered Bangladeshi lunch combining lentils, chickpeas, and colorful seasonal vegetables.",
            descriptionBn = "মসুর ডাল, কাবুলি/দেশি ছোলা ও মৌসুমি সবজির সমন্বয়ে সম্পূর্ণ নিরামিষ সুষম খাবার।",
            ingredients = listOf("150g cooked parboiled rice", "120g cooked masoor dal", "80g boiled chickpea curry", "120g mixed seasonal vegetables (potol, papaya, beans)"),
            prepSteps = listOf("Boil chickpeas until tender and simmer in light tomato-cumin gravy.", "Cook seasonal vegetables with panch phoron.", "Serve warm with rice, dal, and fresh lemon."),
            allergyTags = listOf("legumes"),
            substitutions = "Swap chickpeas for soy chunks or roasted paneer cubes if preferred.",
            verifiedNutrition = "Ref (USDA/INFS per meal): ~490 kcal | Protein ~20g | Fiber ~11g",
            vegetarian = true,
            budgetFriendly = true
        ),
        MealSuggestion(
            id = "bd_roti_egg_sabzi",
            slot = "dinner",
            nameEn = "Atta Roti, Egg Bhuna & Lau-Chingri / Lau Sabzi",
            nameBn = "আটার রুটি, ডিম ভুনা ও লাউ সবজি",
            descriptionEn = "Light, soothing Bangladeshi dinner with hydrating bottle gourd (lau), protein-rich egg, and whole-grain roti.",
            descriptionBn = "সহজপাচ্য লাউ সবজি, ডিম ও লাল আটার রুটির হালকা রাতের খাবার।",
            ingredients = listOf("2 whole-wheat atta rotis", "1 egg light tomato-onion bhuna", "150g bottle gourd (lau) with coriander", "100g plain yogurt"),
            prepSteps = listOf("Cook finely diced bottle gourd with cumin and green chili.", "Prepare light egg curry with 1 tsp oil.", "Serve warm with freshly toasted atta rotis."),
            allergyTags = listOf("gluten", "wheat", "egg", "dairy"),
            substitutions = "Use boiled chickpeas or lentil soup instead of egg for vegetarian/egg-free.",
            verifiedNutrition = "Ref (INFS/USDA per meal): ~430 kcal | Protein ~19g | Fiber ~7g",
            vegetarian = false,
            budgetFriendly = true
        ),
        MealSuggestion(
            id = "bd_roti_dal_palong",
            slot = "dinner",
            nameEn = "Whole-Wheat Roti, Tarka Dal & Palong Paneer",
            nameBn = "রুটি, তড়কা ডাল ও পালং-পনির",
            descriptionEn = "Wholesome vegetarian dinner packed with calcium, folate, and slow-digesting fiber for restful sleep.",
            descriptionBn = "ক্যালসিয়াম, ফোলেট ও আঁশসমৃদ্ধ নিরামিষ রাতের খাবার যা ভালো ঘুমের সহায়ক।",
            ingredients = listOf("2 whole-wheat rotis", "120g moong-masoor tarka dal", "120g spinach cooked with 50g cottage cheese (paneer)"),
            prepSteps = listOf("Blanch spinach and simmer with garlic and paneer cubes.", "Prepare lentil dal with mild cumin-garlic tempering.", "Serve with warm rotis."),
            allergyTags = listOf("gluten", "wheat", "dairy"),
            substitutions = "Use tofu instead of paneer for dairy-free; pair with steamed rice for gluten-free.",
            verifiedNutrition = "Ref (USDA/INFS per meal): ~440 kcal | Protein ~21g | Calcium ~220mg",
            vegetarian = true,
            budgetFriendly = false
        ),
        MealSuggestion(
            id = "bd_guava_muri_chana",
            slot = "snacks",
            nameEn = "Fresh Guava, Cucumber & Roasted Chana",
            nameBn = "তাজা পেয়ারা, শসা ও ভাজা ছোলা",
            descriptionEn = "Affordable vitamin C and fiber-rich Bangladeshi afternoon snack for sustained energy.",
            descriptionBn = "ভিটামিন সি ও আঁশসমৃদ্ধ সাশ্রয়ী বিকেলের নাস্তা।",
            ingredients = listOf("1 medium guava (120g)", "1 small cucumber", "35g dry-roasted chickpeas (chana)", "Pinch of black salt & lemon"),
            prepSteps = listOf("Wash and slice guava and cucumber.", "Pair with crisp dry-roasted chana.", "Sprinkle lemon juice to boost iron absorption."),
            allergyTags = listOf("legumes"),
            substitutions = "Swap chana for puffed rice (muri) with roasted sunflower seeds.",
            verifiedNutrition = "Ref (INFS/USDA per snack): ~210 kcal | Protein ~8g | Vitamin C ~180mg",
            vegetarian = true,
            budgetFriendly = true
        ),
        MealSuggestion(
            id = "bd_yogurt_fruit_nuts",
            slot = "snacks",
            nameEn = "Plain Doi with Seasonal Mango/Banana & Seeds",
            nameBn = "টক দই, মৌসুমি ফল ও তিসি/কুমড়োর বীজ",
            descriptionEn = "Cooling gut-friendly snack combining calcium-rich yogurt and local seasonal fruit.",
            descriptionBn = "পেটের জন্য উপকারী টক দই ও তাজা মৌসুমি ফলের পুষ্টিকর নাস্তা।",
            ingredients = listOf("120g plain yogurt (doi)", "100g seasonal papaya, mango, or banana", "1 tbsp pumpkin or flax seeds"),
            prepSteps = listOf("Whisk plain yogurt briefly.", "Fold in diced seasonal fruit.", "Top with roasted seeds."),
            allergyTags = listOf("dairy", "milk"),
            substitutions = "Use coconut or soy yogurt for dairy allergy; or serve fruit with a handful of muri.",
            verifiedNutrition = "Ref (USDA per snack): ~195 kcal | Protein ~7g | Calcium ~150mg",
            vegetarian = true,
            budgetFriendly = true
        ),
        MealSuggestion(
            id = "bd_doodh_oats_khejur",
            slot = "breakfast",
            nameEn = "Milk Oats with Dates & Banana",
            nameBn = "দুধ-ওটস, খেজুর ও পাকা কলা",
            descriptionEn = "Quick high-fiber breakfast providing steady morning energy, calcium, and natural iron.",
            descriptionBn = "সকালের দ্রুত ও আঁশসমৃদ্ধ নাস্তা যা দীর্ঘক্ষণ শক্তি ও ক্যালসিয়াম জোগায়।",
            ingredients = listOf("45g rolled oats", "200ml warm milk or soy milk", "2 chopped dates", "1 small banana"),
            prepSteps = listOf("Simmer oats in milk for 4 minutes.", "Stir in chopped dates.", "Top with sliced banana."),
            allergyTags = listOf("dairy", "milk"),
            substitutions = "Use fortified soy or almond milk for dairy-free; swap oats for suji/semolina.",
            verifiedNutrition = "Ref (USDA per serving): ~330 kcal | Protein ~12g | Fiber ~5g",
            vegetarian = true,
            budgetFriendly = true
        ),
        MealSuggestion(
            id = "bd_rice_pabda_korola",
            slot = "lunch",
            nameEn = "Steamed Rice, Pabda/Tilapia Jhol & Korola-Aloo",
            nameBn = "ভাত, পাবদা/তেলাপিয়া মাছের ঝোল ও করলা ভাজি",
            descriptionEn = "Light home-style Bangladeshi lunch with gentle spiced fish broth and micronutrient-rich vegetables.",
            descriptionBn = "হালকা মসলায় রান্না মাছের ঝোল ও করলা-আলুর ঘরোয়া সুষম দুপুরের খাবার।",
            ingredients = listOf("150g cooked rice", "100g pabda or tilapia light jhol", "100g bitter gourd & potato stir-fry", "Fresh tomato-coriander salad"),
            prepSteps = listOf("Simmer fish with turmeric, cumin, and green chili.", "Lightly stir-fry sliced korola with minimal oil.", "Serve warm with rice and salad."),
            allergyTags = listOf("fish"),
            substitutions = "Swap fish for lentil-tofu patties or boiled egg curry for vegetarian/fish-free.",
            verifiedNutrition = "Ref (INFS/USDA per meal): ~480 kcal | Protein ~26g | Fiber ~5g",
            vegetarian = false,
            budgetFriendly = true
        ),
        MealSuggestion(
            id = "bd_jhalmuri_sprouts",
            slot = "snacks",
            nameEn = "Sprouted Moong, Cucumber & Tomato Chaat",
            nameBn = "অঙ্কুরিত মুগ ডাল, শসা ও টমেটো সালাদ",
            descriptionEn = "Fresh plant-protein afternoon snack rich in B vitamins, hydration, and crunch.",
            descriptionBn = "উদ্ভিজ্জ প্রোটিন ও ভিটামিনসমৃদ্ধ সতেজ বিকেলের নাস্তা।",
            ingredients = listOf("80g steamed/sprouted green moong", "80g diced cucumber & tomato", "Fresh coriander, ginger & lemon juice", "30g puffed rice (muri)"),
            prepSteps = listOf("Toss sprouted moong with cucumber, tomato, and coriander.", "Add lemon juice and pinch of roasted cumin.", "Mix with muri right before serving."),
            allergyTags = listOf("legumes"),
            substitutions = "Replace moong with boiled sweet corn or paneer cubes if sensitive to legumes.",
            verifiedNutrition = "Ref (INFS/USDA per snack): ~185 kcal | Protein ~9g | Fiber ~5g",
            vegetarian = true,
            budgetFriendly = true
        )
    )
}
