package com.example.data

import android.util.Log
import com.example.core.AppLanguage
import com.example.model.AiChatMessage
import com.example.model.DailyDecisionRubric
import com.example.model.DailyDecisionVerdict
import com.example.model.MealMatchResult
import com.example.model.MealSuggestion
import com.example.model.UserProfile
import com.example.model.WeeklyDayEntry
import com.example.model.WeeklyWellnessPlan
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "VitaAiService"
private const val FAST_MODEL_NAME = "gemini-3.5-flash-lite"
private const val MIN_INTERVAL_MS = 1000L
const val DAILY_AI_LIMIT = 40

class VitaAiRateLimitException(message: String) : Exception(message)

data class WellnessContextSnapshot(
    val todayWaterMl: Int = 0,
    val waterGoalMl: Int = 2000,
    val latestSleepMinutes: Int = 0,
    val todayActivityMinutes: Int = 0,
    val completedHabitsToday: Int = 0,
    val totalHabits: Int = 0,
    val latestBmi: Double? = null
)

class VitaAiService {
    private var lastRequestAtMs = 0L

    private val chatSystemInstruction by lazy {
        content {
            text(
                """
                You are VITA AI, the intelligent, warm, science-grounded personal wellness companion inside VITALIFE AI.
                STRICT SAFETY & SCIENTIFIC RULES:
                1. Never diagnose medical conditions or sleep disorders, and never prescribe medicines or supplements.
                2. Never recommend restrictive diets, starvation, meal skipping, or extreme calorie targets.
                3. If the user is a teenager (age 2-19), focus strictly on healthy growth, sufficient nutrition, energy, joyful movement, and 8-10 hours of sleep—never weight loss.
                4. Never invent exact nutritional numbers; describe nutrition qualitatively or cite standard approximate food groups unless using verified reference data.
                5. Always respect food allergies and dietary restrictions strictly.
                6. Prioritize practical, affordable Bangladeshi and everyday South Asian foods (rice, atta roti, masoor/moong dal, fish, eggs, seasonal shak/vegetables, fruits, plain doi) when meal ideas are requested.
                7. Respond naturally and warmly in the user's selected language (English or Bengali/বাংলা Unicode).
                8. Keep answers crisp, structured, and directly actionable (short bullet points, 2-4 practical steps) so responses arrive quickly and read cleanly on mobile.
                """.trimIndent()
            )
        }
    }

    private val chatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FAST_MODEL_NAME,
            systemInstruction = chatSystemInstruction,
            generationConfig = generationConfig {
                temperature = 0.65f
                maxOutputTokens = 750
            }
        )
    }

    private val mealSchema = Schema.obj(
        properties = mapOf(
            "meals" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "slot" to Schema.enumeration(listOf("breakfast", "lunch", "dinner", "snacks")),
                        "nameEn" to Schema.string(description = "Concise meal name in English"),
                        "nameBn" to Schema.string(description = "Concise meal name in Bengali Unicode"),
                        "descriptionEn" to Schema.string(description = "1-sentence balanced description in English"),
                        "descriptionBn" to Schema.string(description = "1-sentence balanced description in Bengali"),
                        "ingredients" to Schema.array(items = Schema.string(), description = "3 to 5 concise ingredients"),
                        "prepSteps" to Schema.array(items = Schema.string(), description = "2 to 3 brief steps"),
                        "allergyTags" to Schema.array(items = Schema.string()),
                        "substitutions" to Schema.string(description = "1 concise substitution tip"),
                        "vegetarian" to Schema.boolean(),
                        "budgetFriendly" to Schema.boolean()
                    )
                )
            )
        )
    )

    private val mealModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FAST_MODEL_NAME,
            systemInstruction = chatSystemInstruction,
            generationConfig = generationConfig {
                temperature = 0.5f
                maxOutputTokens = 1400
                responseMimeType = "application/json"
                responseSchema = mealSchema
            }
        )
    }

    private val weeklyPlanSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(),
            "sleepRoutine" to Schema.string(description = "1 concise sleep wind-down routine"),
            "activityPlan" to Schema.string(description = "1 concise joyful movement summary"),
            "hydrationNote" to Schema.string(description = "1 concise hydration note"),
            "habits" to Schema.array(items = Schema.string(), description = "4 short daily habits"),
            "days" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "dayName" to Schema.string(),
                        "breakfast" to Schema.string(description = "Short meal idea <= 8 words"),
                        "lunch" to Schema.string(description = "Short meal idea <= 8 words"),
                        "dinner" to Schema.string(description = "Short meal idea <= 8 words"),
                        "snack" to Schema.string(description = "Short snack <= 6 words"),
                        "activityIdea" to Schema.string(description = "Short movement <= 6 words"),
                        "habitFocus" to Schema.string(description = "Short habit <= 5 words")
                    )
                )
            )
        )
    )

    private val weeklyPlanModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FAST_MODEL_NAME,
            systemInstruction = chatSystemInstruction,
            generationConfig = generationConfig {
                temperature = 0.5f
                maxOutputTokens = 1800
                responseMimeType = "application/json"
                responseSchema = weeklyPlanSchema
            }
        )
    }

    private val decisionSchema = Schema.obj(
        properties = mapOf(
            "verdict" to Schema.enumeration(listOf("THRIVING", "STEADY", "NEEDS_ATTENTION")),
            "balanceScore" to Schema.integer(description = "0 to 100 holistic daily wellness balance score"),
            "hydrationPassed" to Schema.boolean(description = "True if hydration is on track for this point in the day"),
            "sleepPassed" to Schema.boolean(description = "True if recent sleep meets age-appropriate target"),
            "movementPassed" to Schema.boolean(description = "True if daily enjoyable movement target is met or progressing well"),
            "categoryTagEn" to Schema.string(description = "2-3 word English focus category"),
            "categoryTagBn" to Schema.string(description = "2-3 word Bengali focus category"),
            "nextDecisionEn" to Schema.string(description = "One concrete, encouraging, non-medical next step in English"),
            "nextDecisionBn" to Schema.string(description = "One concrete, encouraging, non-medical next step in Bengali Unicode")
        )
    )

    private val decisionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FAST_MODEL_NAME,
            systemInstruction = chatSystemInstruction,
            generationConfig = generationConfig {
                temperature = 0.2f
                maxOutputTokens = 400
                responseMimeType = "application/json"
                responseSchema = decisionSchema
            }
        )
    }

    private val searchMatchSchema = Schema.obj(
        properties = mapOf(
            "matches" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "id" to Schema.string(description = "Exact meal id from catalog"),
                        "score" to Schema.integer(description = "Semantic similarity and suitability score 0 to 100"),
                        "reasonEn" to Schema.string(description = "Concise 1-line English explanation of why it matches"),
                        "reasonBn" to Schema.string(description = "Concise 1-line Bengali Unicode explanation of why it matches")
                    )
                )
            )
        )
    )

    private val searchMatchModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FAST_MODEL_NAME,
            systemInstruction = chatSystemInstruction,
            generationConfig = generationConfig {
                temperature = 0.2f
                maxOutputTokens = 700
                responseMimeType = "application/json"
                responseSchema = searchMatchSchema
            }
        )
    }

    fun checkRateAndQuota(dailyCount: Int, language: AppLanguage) {
        val now = System.currentTimeMillis()
        if (now - lastRequestAtMs < MIN_INTERVAL_MS) {
            throw VitaAiRateLimitException(
                if (language == AppLanguage.BN) "অনুগ্রহ করে ১ সেকেন্ড অপেক্ষা করে আবার চেষ্টা করুন।"
                else "Please wait a moment before sending another AI request."
            )
        }
        if (dailyCount >= DAILY_AI_LIMIT) {
            throw VitaAiRateLimitException(
                if (language == AppLanguage.BN) "আজকের দৈনিক এআই সীমা ($DAILY_AI_LIMIT) পূর্ণ হয়েছে। আগামীকাল আবার চেষ্টা করুন।"
                else "Daily AI request limit ($DAILY_AI_LIMIT) reached. Please try again tomorrow."
            )
        }
        lastRequestAtMs = now
    }

    private fun buildProfileContext(
        profile: UserProfile?,
        language: AppLanguage,
        snapshot: WellnessContextSnapshot? = null
    ): String {
        if (profile == null || !profile.aiConsentGranted) {
            return "User profile context not shared (consent not enabled). Preferred reply language: ${if (language == AppLanguage.BN) "Bengali (বাংলা)" else "English"}."
        }
        val teenFlag = if (profile.age in 2..19) "YES (Teen/Youth — prioritize growth, balanced nourishment, 8-10h sleep, NEVER weight loss)" else "No (Adult)"
        val liveStats = if (snapshot != null) {
            val sleepHrs = String.format(Locale.US, "%.1f", snapshot.latestSleepMinutes / 60.0)
            val bmiPart = if (snapshot.latestBmi != null && profile.age !in 2..19) {
                " | Latest BMI: ${String.format(Locale.US, "%.1f", snapshot.latestBmi)}"
            } else ""
            "\n- Today's live wellness log: Water ${snapshot.todayWaterMl}/${snapshot.waterGoalMl} ml | Sleep ${sleepHrs}h | Movement ${snapshot.todayActivityMinutes} min | Habits ${snapshot.completedHabitsToday}/${snapshot.totalHabits}$bmiPart"
        } else ""
        return """
            Necessary User Wellness Context (Consented):
            - Preferred language: ${if (language == AppLanguage.BN) "Bengali (বাংলা)" else "English"}
            - Age: ${profile.age} | Youth/Teen: $teenFlag
            - Culture: ${profile.countryCulture}
            - Diet: ${profile.dietType}
            - Allergies (MUST EXCLUDE): ${profile.allergies.joinToString().ifBlank { "None" }}
            - Restrictions: ${profile.restrictions.joinToString().ifBlank { "None" }}
            - Favorite foods: ${profile.favoriteFoods.joinToString().ifBlank { "Bangladeshi home-style meals" }}
            - Activity pattern: ${profile.activityPattern}
            - Sleep schedule target: ${profile.bedtimeTarget} to ${profile.wakeTarget}$liveStats
        """.trimIndent()
    }

    fun streamChatReply(
        prompt: String,
        history: List<AiChatMessage>,
        profile: UserProfile?,
        language: AppLanguage,
        dailyCount: Int,
        snapshot: WellnessContextSnapshot? = null
    ): Flow<String> = flow {
        checkRateAndQuota(dailyCount, language)

        val chatHistory: List<Content> = sanitizeChatHistory(history).map { (role, text) ->
            content(role) { text(text) }
        }
        val chat = chatModel.startChat(history = chatHistory)
        val fullPrompt = """
            ${buildProfileContext(profile, language, snapshot)}
            
            User message: $prompt
            
            Reply concisely in ${if (language == AppLanguage.BN) "Bengali (বাংলা Unicode)" else "English"}.
        """.trimIndent()

        val accumulated = StringBuilder()
        try {
            withTimeout(60_000L) {
                chat.sendMessageStream(fullPrompt).collect { chunk ->
                    val piece = chunk.text.orEmpty()
                    if (piece.isNotEmpty()) {
                        accumulated.append(piece)
                        emit(accumulated.toString())
                    }
                }
            }
            if (accumulated.isBlank()) {
                lastRequestAtMs = 0L
                throw IllegalStateException(
                    if (language == AppLanguage.BN) "এআই থেকে কোনো উত্তর পাওয়া যায়নি। আবার চেষ্টা করুন।"
                    else "VITA AI returned an empty response. Please try again."
                )
            }
        } catch (e: TimeoutCancellationException) {
            lastRequestAtMs = 0L
            Log.e(TAG, "Chat streaming timed out", e)
            throw Exception(
                if (language == AppLanguage.BN) "সময় শেষ হয়েছে (৬০ সেকেন্ড)। অনুগ্রহ করে আবার চেষ্টা করুন।"
                else "Request timed out after 60 seconds. Please try again."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            lastRequestAtMs = 0L
            Log.e(TAG, "Chat streaming failed", e)
            throw Exception(mapAiError(e, language), e)
        }
    }

    private fun mapAiError(e: Exception, language: AppLanguage): String {
        val rawDetail = (e.localizedMessage ?: e.message ?: e::class.java.simpleName).trim()
        val raw = rawDetail.lowercase(Locale.US)
        val conciseDetail = rawDetail.replace('\n', ' ').take(120)
        return when {
            e is VitaAiRateLimitException -> e.message.orEmpty()
            "appcheck" in raw || "403" in raw || "attest" in raw || "permission" in raw ->
                if (language == AppLanguage.BN) {
                    "অ্যাপ নিরাপত্তা যাচাই (App Check) ব্যর্থ হয়েছে। মূল বিল্ড থেকে চালান বা ইন্টারনেট দেখুন। ($conciseDetail)"
                } else {
                    "App verification (App Check) failed. ($conciseDetail)"
                }
            "quota" in raw || "429" in raw || "resource_exhausted" in raw ->
                if (language == AppLanguage.BN) "এআই সেবার সাময়িক সীমা পূর্ণ হয়েছে। একটু পর চেষ্টা করুন। ($conciseDetail)"
                else "AI service is temporarily busy. Please try again shortly. ($conciseDetail)"
            "network" in raw || "unable to resolve" in raw || "unavailable" in raw || "connect" in raw ->
                if (language == AppLanguage.BN) "ইন্টারনেট সংযোগ পরীক্ষা করে আবার চেষ্টা করুন। ($conciseDetail)"
                else "Network connection issue. Check your internet and try again. ($conciseDetail)"
            else ->
                if (language == AppLanguage.BN) "ভিটা এআই অনুরোধটি সম্পন্ন করতে পারেনি। ($conciseDetail)"
                else "VITA AI could not complete that request. ($conciseDetail)"
        }
    }

    suspend fun generateMealSuggestions(
        profile: UserProfile?,
        language: AppLanguage,
        vegetarianOnly: Boolean,
        budgetOnly: Boolean,
        slotFilter: String?,
        dailyCount: Int,
        snapshot: WellnessContextSnapshot? = null
    ): List<MealSuggestion> {
        checkRateAndQuota(dailyCount, language)

        val slotInstruction = if (slotFilter != null) {
            "Generate 2 distinct balanced Bangladeshi meal suggestions specifically for the '$slotFilter' slot."
        } else {
            "Generate 4 balanced Bangladeshi meal suggestions: one for breakfast, one for lunch, one for dinner, and one for snacks."
        }

        val vegRule = if (vegetarianOnly) {
            "- STRICTLY VEGETARIAN: No meat, fish, poultry, or seafood; set vegetarian=true on every item."
        } else {
            "- Vegetarian only: false"
        }
        val budgetRule = if (budgetOnly) {
            "- STRICTLY BUDGET-FRIENDLY: Use low-cost everyday ingredients (dal, egg, rice, seasonal shak, potato, guava/banana) and set budgetFriendly=true on every item."
        } else {
            "- Budget-friendly emphasis: false"
        }

        val prompt = """
            ${buildProfileContext(profile, language, snapshot)}
            
            $slotInstruction
            Requirements:
            - Prioritize practical Bangladeshi foods (rice, atta roti, masoor/moong dal, rui/katla/pangas fish, eggs, seasonal shak & vegetables, fruits, plain doi).
            $vegRule
            $budgetRule
            - Strictly exclude any allergens listed above.
            - Keep each meal concise: 3-5 short ingredients, 2-3 brief prep steps, 1-sentence descriptions in both English (nameEn, descriptionEn) and Bengali Unicode (nameBn, descriptionBn).
            - Do NOT invent exact calories or macros; focus on ingredients, preparation, allergies, and substitutions.
        """.trimIndent()

        return try {
            val response = withTimeout(60_000L) {
                mealModel.generateContent(prompt)
            }
            val rawJson = response.text ?: throw IllegalStateException("Empty meal response.")
            val root = JSONObject(rawJson)
            val arr = root.optJSONArray("meals") ?: throw IllegalStateException("Missing meals list in AI response.")
            val parsed = (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                val ingredientsArr = obj.optJSONArray("ingredients") ?: JSONArray()
                val stepsArr = obj.optJSONArray("prepSteps") ?: JSONArray()
                val allergyArr = obj.optJSONArray("allergyTags") ?: JSONArray()
                MealSuggestion(
                    id = "ai_${System.currentTimeMillis()}_$i",
                    slot = obj.optString("slot", slotFilter ?: "lunch").ifBlank { slotFilter ?: "lunch" },
                    nameEn = obj.optString("nameEn").ifBlank { "Balanced Meal ${i + 1}" },
                    nameBn = obj.optString("nameBn").ifBlank { "সুষম খাবার ${i + 1}" },
                    descriptionEn = obj.optString("descriptionEn"),
                    descriptionBn = obj.optString("descriptionBn"),
                    ingredients = (0 until ingredientsArr.length()).map { ingredientsArr.optString(it) }.filter { it.isNotBlank() },
                    prepSteps = (0 until stepsArr.length()).map { stepsArr.optString(it) }.filter { it.isNotBlank() },
                    allergyTags = (0 until allergyArr.length()).map { allergyArr.optString(it) }.filter { it.isNotBlank() },
                    substitutions = obj.optString("substitutions"),
                    verifiedNutrition = if (language == AppLanguage.BN) {
                        "এআই সুষম প্রস্তাবনা (ক্যালরি অনুমানবিহীন)"
                    } else {
                        "Balanced AI plan (no invented nutrition figures)"
                    },
                    vegetarian = obj.optBoolean("vegetarian", vegetarianOnly),
                    budgetFriendly = obj.optBoolean("budgetFriendly", budgetOnly)
                )
            }
            if (parsed.isEmpty()) {
                throw IllegalStateException("AI returned zero meal suggestions.")
            }
            parsed
        } catch (e: TimeoutCancellationException) {
            lastRequestAtMs = 0L
            Log.e(TAG, "Meal generation timed out", e)
            throw Exception(
                if (language == AppLanguage.BN) "খাবার তৈরি করতে সময় বেশি লেগেছে। আবার চেষ্টা করুন।"
                else "Meal generation timed out after 60 seconds. Please try again."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: JSONException) {
            lastRequestAtMs = 0L
            Log.e(TAG, "Meal JSON parse failed", e)
            throw Exception(mapAiError(e, language), e)
        } catch (e: Exception) {
            lastRequestAtMs = 0L
            Log.e(TAG, "Meal generation failed", e)
            throw Exception(mapAiError(e, language), e)
        }
    }

    suspend fun generateWeeklyPlan(
        profile: UserProfile?,
        language: AppLanguage,
        dailyCount: Int,
        snapshot: WellnessContextSnapshot? = null
    ): Pair<WeeklyWellnessPlan, List<WeeklyDayEntry>> {
        checkRateAndQuota(dailyCount, language)

        val prompt = """
            ${buildProfileContext(profile, language, snapshot)}
            
            Create a concise, non-restrictive 7-day balanced wellness plan (Day 1 to Day 7) in ${if (language == AppLanguage.BN) "Bengali (বাংলা Unicode)" else "English"}.
            Keep each meal, activity, and habit entry brief and scannable (under 8 words per field).
            Prioritize affordable Bangladeshi home-cooked foods, age-appropriate sleep routines, joyful non-calorie movement ideas, hydration reminders, and 4 daily healthy habits.
        """.trimIndent()

        return try {
            val response = withTimeout(60_000L) {
                weeklyPlanModel.generateContent(prompt)
            }
            val rawJson = response.text ?: throw IllegalStateException("Empty weekly plan response.")
            val root = JSONObject(rawJson)
            val daysArr = root.optJSONArray("days") ?: JSONArray()
            val habitsArr = root.optJSONArray("habits") ?: JSONArray()

            val dayEntries = (0 until daysArr.length()).map { i ->
                val d = daysArr.getJSONObject(i)
                WeeklyDayEntry(
                    dayName = d.optString("dayName", "Day ${i + 1}"),
                    breakfast = d.optString("breakfast"),
                    lunch = d.optString("lunch"),
                    dinner = d.optString("dinner"),
                    snack = d.optString("snack"),
                    activityIdea = d.optString("activityIdea"),
                    habitFocus = d.optString("habitFocus")
                )
            }
            if (dayEntries.isEmpty()) {
                throw IllegalStateException("AI returned an empty 7-day schedule.")
            }

            val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val plan = WeeklyWellnessPlan(
                title = root.optString("title", if (language == AppLanguage.BN) "৭ দিনের সুস্থতা পরিকল্পনা" else "7-Day Wellness Plan"),
                weekStartDate = todayStr,
                daysJson = daysArr.toString(),
                sleepRoutine = root.optString("sleepRoutine"),
                activityPlan = root.optString("activityPlan"),
                hydrationNote = root.optString("hydrationNote"),
                habitsList = (0 until habitsArr.length()).map { habitsArr.optString(it) }.filter { it.isNotBlank() }
            )
            plan to dayEntries
        } catch (e: TimeoutCancellationException) {
            lastRequestAtMs = 0L
            Log.e(TAG, "Weekly plan generation timed out", e)
            throw Exception(
                if (language == AppLanguage.BN) "সাপ্তাহিক প্ল্যান তৈরি করতে সময় বেশি লেগেছে। আবার চেষ্টা করুন।"
                else "Weekly plan generation timed out after 60 seconds. Please try again."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: JSONException) {
            lastRequestAtMs = 0L
            Log.e(TAG, "Weekly plan JSON parse failed", e)
            throw Exception(mapAiError(e, language), e)
        } catch (e: Exception) {
            lastRequestAtMs = 0L
            Log.e(TAG, "Weekly plan generation failed", e)
            throw Exception(mapAiError(e, language), e)
        }
    }

    suspend fun assessDailyWellness(
        profile: UserProfile?,
        snapshot: WellnessContextSnapshot,
        language: AppLanguage,
        dailyCount: Int
    ): DailyDecisionRubric {
        checkRateAndQuota(dailyCount, language)

        val age = profile?.age ?: 24
        val sleepHours = String.format(Locale.US, "%.1f", snapshot.latestSleepMinutes / 60.0)
        val prompt = """
            ${buildProfileContext(profile, language, snapshot)}

            Evaluate today's holistic wellness check using this rubric:
            - Hydration today: ${snapshot.todayWaterMl} / ${snapshot.waterGoalMl} ml
            - Latest sleep: ${sleepHours}h (Age $age: teen 13-18 target 8-10h, adult 7-9h)
            - Joyful movement today: ${snapshot.todayActivityMinutes} minutes (healthy daily target ~30m)
            - Habits completed today: ${snapshot.completedHabitsToday} / ${snapshot.totalHabits}

            Score 0-100, evaluate the 3 yes/no checks (hydrationPassed, sleepPassed, movementPassed), assign verdict (THRIVING >=75, STEADY 45-74, NEEDS_ATTENTION <45), a 2-3 word focus category (EN & BN), and one gentle, practical, non-restrictive next decision (EN & BN).
        """.trimIndent()

        return try {
            val response = withTimeout(45_000L) {
                decisionModel.generateContent(prompt)
            }
            val rawJson = response.text ?: throw IllegalStateException("Empty wellness decision response.")
            parseDecisionJson(rawJson, language)
        } catch (e: TimeoutCancellationException) {
            lastRequestAtMs = 0L
            Log.e(TAG, "Daily wellness assessment timed out", e)
            throw Exception(
                if (language == AppLanguage.BN) "মূল্যায়ন করতে সময় বেশি লেগেছে। আবার চেষ্টা করুন।"
                else "Wellness assessment timed out. Please try again."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: JSONException) {
            lastRequestAtMs = 0L
            Log.e(TAG, "Daily wellness decision JSON parse failed", e)
            throw Exception(mapAiError(e, language), e)
        } catch (e: Exception) {
            lastRequestAtMs = 0L
            Log.e(TAG, "Daily wellness assessment failed", e)
            throw Exception(mapAiError(e, language), e)
        }
    }

    suspend fun smartSearchMeals(
        query: String,
        candidates: List<MealSuggestion>,
        profile: UserProfile?,
        language: AppLanguage,
        dailyCount: Int
    ): List<MealMatchResult> {
        val cleanQuery = query.trim()
        if (cleanQuery.isBlank() || candidates.isEmpty()) return emptyList()
        checkRateAndQuota(dailyCount, language)

        val catalogLines = candidates.joinToString("\n") { meal ->
            "id=${meal.id} | slot=${meal.slot} | name=${meal.nameEn} (${meal.nameBn}) | veg=${meal.vegetarian} | budget=${meal.budgetFriendly} | tags=${meal.allergyTags.joinToString(",")} | desc=${meal.descriptionEn} | ingredients=${meal.ingredients.joinToString(",")}"
        }

        val prompt = """
            ${buildProfileContext(profile, language)}

            User semantic search query: "$cleanQuery"

            Rank the top up to 6 most relevant meals from this exact catalog based on semantic intent, nutrition focus, affordability, mood/comfort, and strict allergy safety:
            $catalogLines

            Return ONLY ids that exist verbatim in the catalog above, ordered best match first, with score 0-100 and a short 1-line reason in both English and Bengali Unicode.
        """.trimIndent()

        return try {
            val response = withTimeout(45_000L) {
                searchMatchModel.generateContent(prompt)
            }
            val rawJson = response.text ?: throw IllegalStateException("Empty smart search response.")
            parseSmartSearchJson(rawJson, candidates, language)
        } catch (e: TimeoutCancellationException) {
            lastRequestAtMs = 0L
            Log.e(TAG, "Smart search timed out", e)
            throw Exception(
                if (language == AppLanguage.BN) "স্মার্ট খোঁজে সময় বেশি লেগেছে। আবার চেষ্টা করুন।"
                else "Smart search timed out. Please try again."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: JSONException) {
            lastRequestAtMs = 0L
            Log.e(TAG, "Smart search JSON parse failed", e)
            throw Exception(mapAiError(e, language), e)
        } catch (e: Exception) {
            lastRequestAtMs = 0L
            Log.e(TAG, "Smart search failed", e)
            throw Exception(mapAiError(e, language), e)
        }
    }

    companion object {
        data class RawMatchCandidate(
            val id: String,
            val score: Int,
            val reasonEn: String,
            val reasonBn: String
        )

        fun normalizeDecisionRubric(
            verdictRaw: String,
            balanceScoreRaw: Int,
            hydrationPassed: Boolean,
            sleepPassed: Boolean,
            movementPassed: Boolean,
            categoryTagEnRaw: String,
            categoryTagBnRaw: String,
            nextDecisionEnRaw: String,
            nextDecisionBnRaw: String,
            language: AppLanguage
        ): DailyDecisionRubric {
            val score = balanceScoreRaw.coerceIn(0, 100)
            val verdict = when (verdictRaw.uppercase(Locale.US)) {
                "THRIVING" -> DailyDecisionVerdict.THRIVING
                "STEADY" -> DailyDecisionVerdict.STEADY
                "NEEDS_ATTENTION" -> DailyDecisionVerdict.NEEDS_ATTENTION
                else -> when {
                    score >= 75 -> DailyDecisionVerdict.THRIVING
                    score >= 45 -> DailyDecisionVerdict.STEADY
                    else -> DailyDecisionVerdict.NEEDS_ATTENTION
                }
            }
            val defaultCatEn = when (verdict) {
                DailyDecisionVerdict.THRIVING -> "Strong Momentum"
                DailyDecisionVerdict.STEADY -> "Balanced Progress"
                DailyDecisionVerdict.NEEDS_ATTENTION -> "Hydration & Rest"
            }
            val defaultCatBn = when (verdict) {
                DailyDecisionVerdict.THRIVING -> "চমৎকার ধারাবাহিকতা"
                DailyDecisionVerdict.STEADY -> "সুষম অগ্রগতি"
                DailyDecisionVerdict.NEEDS_ATTENTION -> "পানি ও বিশ্রাম"
            }
            return DailyDecisionRubric(
                verdict = verdict,
                balanceScore = score,
                hydrationPassed = hydrationPassed,
                sleepPassed = sleepPassed,
                movementPassed = movementPassed,
                categoryTagEn = categoryTagEnRaw.ifBlank { defaultCatEn },
                categoryTagBn = categoryTagBnRaw.ifBlank { defaultCatBn },
                nextDecisionEn = nextDecisionEnRaw.ifBlank {
                    if (language == AppLanguage.BN) "Drink a glass of water and take a 5-minute stretch."
                    else "Enjoy a glass of water and a calm 5-minute movement break."
                },
                nextDecisionBn = nextDecisionBnRaw.ifBlank {
                    "এক গ্লাস পানি পান করুন এবং ৫ মিনিট হালকা হাঁটাচলা করুন।"
                }
            )
        }

        fun rankSmartMatches(
            rawMatches: List<RawMatchCandidate>,
            candidates: List<MealSuggestion>,
            language: AppLanguage
        ): List<MealMatchResult> {
            val byId = candidates.associateBy { it.id }
            val seenIds = mutableSetOf<String>()
            val results = mutableListOf<MealMatchResult>()
            for (item in rawMatches) {
                val id = item.id.trim()
                val meal = byId[id] ?: continue
                if (!seenIds.add(id)) continue
                results.add(
                    MealMatchResult(
                        meal = meal,
                        matchScore = item.score.coerceIn(0, 100),
                        reasonEn = item.reasonEn.ifBlank {
                            if (language == AppLanguage.BN) "Matches your nutrition preference." else "Matches your search intent."
                        },
                        reasonBn = item.reasonBn.ifBlank {
                            "আপনার চাহিদার সাথে সামঞ্জস্যপূর্ণ।"
                        }
                    )
                )
            }
            return results.sortedByDescending { it.matchScore }
        }

        fun parseDecisionJson(rawJson: String, language: AppLanguage): DailyDecisionRubric {
            val root = JSONObject(rawJson)
            return normalizeDecisionRubric(
                verdictRaw = root.optString("verdict"),
                balanceScoreRaw = root.optInt("balanceScore", 50),
                hydrationPassed = root.optBoolean("hydrationPassed", false),
                sleepPassed = root.optBoolean("sleepPassed", false),
                movementPassed = root.optBoolean("movementPassed", false),
                categoryTagEnRaw = root.optString("categoryTagEn"),
                categoryTagBnRaw = root.optString("categoryTagBn"),
                nextDecisionEnRaw = root.optString("nextDecisionEn"),
                nextDecisionBnRaw = root.optString("nextDecisionBn"),
                language = language
            )
        }

        fun parseSmartSearchJson(
            rawJson: String,
            candidates: List<MealSuggestion>,
            language: AppLanguage
        ): List<MealMatchResult> {
            val root = JSONObject(rawJson)
            val arr = root.optJSONArray("matches") ?: JSONArray()
            val rawList = (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                RawMatchCandidate(
                    id = obj.optString("id"),
                    score = obj.optInt("score", 70),
                    reasonEn = obj.optString("reasonEn"),
                    reasonBn = obj.optString("reasonBn")
                )
            }
            return rankSmartMatches(rawList, candidates, language)
        }

        /**
         * Sanitizes persisted chat history before passing to Gemini `startChat(history)`:
         * 1. Drops blank messages and limits to the most recent 12 turns.
         * 2. Coalesces consecutive messages with the same role (e.g., if a previous turn failed).
         * 3. Ensures the history begins with `"user"` (Gemini requirement).
         * 4. Ensures the history ends with `"model"` so the next `sendMessageStream` turn (`"user"`)
         *    maintains strict `user -> model -> user` alternation.
         */
        fun sanitizeChatHistory(history: List<AiChatMessage>): List<Pair<String, String>> {
            val cleaned = history
                .asSequence()
                .filter { it.content.isNotBlank() }
                .toList()
                .takeLast(12)
                .map { msg ->
                    val normalizedRole = if (msg.role == "model") "model" else "user"
                    normalizedRole to msg.content.trim()
                }

            val merged = mutableListOf<Pair<String, String>>()
            for ((role, text) in cleaned) {
                if (merged.isEmpty()) {
                    if (role == "user") {
                        merged.add(role to text)
                    }
                    // Drop leading "model" turns since Gemini history must start with "user"
                } else {
                    val last = merged.last()
                    if (last.first == role) {
                        merged[merged.lastIndex] = role to "${last.second}\n$text"
                    } else {
                        merged.add(role to text)
                    }
                }
            }

            // Never leave a dangling "user" turn at the end of history before a new "user" prompt
            if (merged.isNotEmpty() && merged.last().first == "user") {
                merged.removeAt(merged.lastIndex)
            }
            return merged
        }
    }
}
