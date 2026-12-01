package com.example.data

import android.util.Log
import com.example.core.AppLanguage
import com.example.model.AiChatMessage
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
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "VitaAiService"
private const val MODEL_NAME = "gemini-3.8-flash"
private const val MIN_INTERVAL_MS = 2500L
const val DAILY_AI_LIMIT = 40

class VitaAiRateLimitException(message: String) : Exception(message)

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
                """.trimIndent()
            )
        }
    }

    private val chatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            systemInstruction = chatSystemInstruction
        )
    }

    private val mealSchema = Schema.obj(
        properties = mapOf(
            "meals" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "slot" to Schema.enumeration(listOf("breakfast", "lunch", "dinner", "snacks")),
                        "nameEn" to Schema.string(description = "Meal name in English"),
                        "nameBn" to Schema.string(description = "Meal name in Bengali Unicode"),
                        "descriptionEn" to Schema.string(description = "Short balanced description in English"),
                        "descriptionBn" to Schema.string(description = "Short balanced description in Bengali"),
                        "ingredients" to Schema.array(items = Schema.string()),
                        "prepSteps" to Schema.array(items = Schema.string()),
                        "allergyTags" to Schema.array(items = Schema.string()),
                        "substitutions" to Schema.string(),
                        "vegetarian" to Schema.boolean(),
                        "budgetFriendly" to Schema.boolean()
                    )
                )
            )
        )
    )

    private val mealModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            systemInstruction = chatSystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = mealSchema
            }
        )
    }

    private val weeklyPlanSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(),
            "sleepRoutine" to Schema.string(),
            "activityPlan" to Schema.string(),
            "hydrationNote" to Schema.string(),
            "habits" to Schema.array(items = Schema.string()),
            "days" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "dayName" to Schema.string(),
                        "breakfast" to Schema.string(),
                        "lunch" to Schema.string(),
                        "dinner" to Schema.string(),
                        "snack" to Schema.string(),
                        "activityIdea" to Schema.string(),
                        "habitFocus" to Schema.string()
                    )
                )
            )
        )
    )

    private val weeklyPlanModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            systemInstruction = chatSystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = weeklyPlanSchema
            }
        )
    }

    fun checkRateAndQuota(dailyCount: Int, language: AppLanguage) {
        val now = System.currentTimeMillis()
        if (now - lastRequestAtMs < MIN_INTERVAL_MS) {
            throw VitaAiRateLimitException(
                if (language == AppLanguage.BN) "অনুগ্রহ করে ২-৩ সেকেন্ড অপেক্ষা করে আবার চেষ্টা করুন।"
                else "Please wait a couple of seconds before sending another AI request."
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

    private fun buildProfileContext(profile: UserProfile?, language: AppLanguage): String {
        if (profile == null || !profile.aiConsentGranted) {
            return "User profile context not shared (consent not enabled). Preferred reply language: ${if (language == AppLanguage.BN) "Bengali (বাংলা)" else "English"}."
        }
        val teenFlag = if (profile.age in 2..19) "YES (Teen/Youth — prioritize growth, balanced nourishment, 8-10h sleep, NEVER weight loss)" else "No (Adult)"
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
            - Sleep schedule target: ${profile.bedtimeTarget} to ${profile.wakeTarget}
        """.trimIndent()
    }

    fun streamChatReply(
        prompt: String,
        history: List<AiChatMessage>,
        profile: UserProfile?,
        language: AppLanguage,
        dailyCount: Int
    ): Flow<String> = flow {
        checkRateAndQuota(dailyCount, language)

        val chatHistory: List<Content> = history.takeLast(10).map { msg ->
            content(if (msg.role == "model") "model" else "user") {
                text(msg.content)
            }
        }
        val chat = chatModel.startChat(history = chatHistory)
        val fullPrompt = """
            ${buildProfileContext(profile, language)}
            
            User message: $prompt
            
            Reply in ${if (language == AppLanguage.BN) "Bengali (বাংলা Unicode)" else "English"}.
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
                throw IllegalStateException(
                    if (language == AppLanguage.BN) "এআই থেকে কোনো উত্তর পাওয়া যায়নি।"
                    else "VITA AI returned an empty response. Please try again."
                )
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Chat streaming timed out", e)
            throw Exception(
                if (language == AppLanguage.BN) "সময় শেষ হয়েছে (৬০ সেকেন্ড)। অনুগ্রহ করে আবার চেষ্টা করুন।"
                else "Request timed out after 60 seconds. Please try again."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Chat streaming failed", e)
            throw Exception(mapAiError(e, language), e)
        }
    }

    private fun mapAiError(e: Exception, language: AppLanguage): String {
        val raw = (e.localizedMessage ?: e.message ?: "").lowercase(Locale.US)
        return when {
            e is VitaAiRateLimitException -> e.message.orEmpty()
            "appcheck" in raw || "403" in raw || "attest" in raw || "permission" in raw ->
                if (language == AppLanguage.BN) "অ্যাপ নিরাপত্তা যাচাই ব্যর্থ হয়েছে। কিছুক্ষণ পর আবার চেষ্টা করুন।"
                else "App verification failed. Please retry in a moment."
            "quota" in raw || "429" in raw || "resource_exhausted" in raw ->
                if (language == AppLanguage.BN) "এআই সেবার সাময়িক সীমা পূর্ণ হয়েছে। একটু পর চেষ্টা করুন।"
                else "AI service is temporarily busy. Please try again shortly."
            "network" in raw || "unable to resolve" in raw || "unavailable" in raw || "connect" in raw ->
                if (language == AppLanguage.BN) "ইন্টারনেট সংযোগ পরীক্ষা করে আবার চেষ্টা করুন।"
                else "Network connection issue. Check your internet and try again."
            else ->
                if (language == AppLanguage.BN) "ভিটা এআই অনুরোধটি সম্পন্ন করতে পারেনি। আবার চেষ্টা করুন।"
                else "VITA AI could not complete that request. Please try again."
        }
    }

    suspend fun generateMealSuggestions(
        profile: UserProfile?,
        language: AppLanguage,
        vegetarianOnly: Boolean,
        budgetOnly: Boolean,
        slotFilter: String?,
        dailyCount: Int
    ): List<MealSuggestion> {
        checkRateAndQuota(dailyCount, language)

        val slotInstruction = if (slotFilter != null) {
            "Generate 2 distinct balanced Bangladeshi meal suggestions specifically for the '$slotFilter' slot."
        } else {
            "Generate 4 balanced Bangladeshi meal suggestions: one for breakfast, one for lunch, one for dinner, and one for snacks."
        }

        val prompt = """
            ${buildProfileContext(profile, language)}
            
            $slotInstruction
            Requirements:
            - Prioritize practical Bangladeshi foods (rice, atta roti, masoor/moong dal, rui/katla/pangas fish, eggs, seasonal shak & vegetables, fruits, plain doi).
            - Vegetarian only: $vegetarianOnly
            - Budget-friendly emphasis: $budgetOnly
            - Strictly exclude any allergens listed above.
            - Provide both English (nameEn, descriptionEn) and Bengali Unicode (nameBn, descriptionBn).
            - Do NOT invent exact calories or macros; focus on ingredients, preparation, allergies, and substitutions.
        """.trimIndent()

        return try {
            val response = withTimeout(60_000L) {
                mealModel.generateContent(prompt)
            }
            val rawJson = response.text ?: throw IllegalStateException("Empty meal response.")
            val root = JSONObject(rawJson)
            val arr = root.getJSONArray("meals")
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                val ingredientsArr = obj.optJSONArray("ingredients") ?: JSONArray()
                val stepsArr = obj.optJSONArray("prepSteps") ?: JSONArray()
                val allergyArr = obj.optJSONArray("allergyTags") ?: JSONArray()
                MealSuggestion(
                    id = "ai_${System.currentTimeMillis()}_$i",
                    slot = obj.optString("slot", slotFilter ?: "lunch"),
                    nameEn = obj.optString("nameEn"),
                    nameBn = obj.optString("nameBn"),
                    descriptionEn = obj.optString("descriptionEn"),
                    descriptionBn = obj.optString("descriptionBn"),
                    ingredients = (0 until ingredientsArr.length()).map { ingredientsArr.getString(it) },
                    prepSteps = (0 until stepsArr.length()).map { stepsArr.getString(it) },
                    allergyTags = (0 until allergyArr.length()).map { allergyArr.getString(it) },
                    substitutions = obj.optString("substitutions"),
                    verifiedNutrition = if (language == AppLanguage.BN) {
                        "এআই সুষম প্রস্তাবনা (অপুষ্টি বা ক্যালরি অনুমানবিহীন)"
                    } else {
                        "Balanced AI plan (no invented nutrition figures)"
                    },
                    vegetarian = obj.optBoolean("vegetarian", vegetarianOnly),
                    budgetFriendly = obj.optBoolean("budgetFriendly", budgetOnly)
                )
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Meal generation timed out", e)
            throw Exception(
                if (language == AppLanguage.BN) "খাবার তৈরি করতে সময় বেশি লেগেছে। আবার চেষ্টা করুন।"
                else "Meal generation timed out after 60 seconds."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Meal generation failed", e)
            throw Exception(mapAiError(e, language), e)
        }
    }

    suspend fun generateWeeklyPlan(
        profile: UserProfile?,
        language: AppLanguage,
        dailyCount: Int
    ): Pair<WeeklyWellnessPlan, List<WeeklyDayEntry>> {
        checkRateAndQuota(dailyCount, language)

        val prompt = """
            ${buildProfileContext(profile, language)}
            
            Create a complete, non-restrictive 7-day balanced wellness plan (Day 1 to Day 7) in ${if (language == AppLanguage.BN) "Bengali (বাংলা Unicode)" else "English"}.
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

            val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val plan = WeeklyWellnessPlan(
                title = root.optString("title", if (language == AppLanguage.BN) "৭ দিনের সুস্থতা পরিকল্পনা" else "7-Day Wellness Plan"),
                weekStartDate = todayStr,
                daysJson = daysArr.toString(),
                sleepRoutine = root.optString("sleepRoutine"),
                activityPlan = root.optString("activityPlan"),
                hydrationNote = root.optString("hydrationNote"),
                habitsList = (0 until habitsArr.length()).map { habitsArr.getString(it) }
            )
            plan to dayEntries
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Weekly plan generation timed out", e)
            throw Exception(
                if (language == AppLanguage.BN) "সাপ্তাহিক প্ল্যান তৈরি করতে সময় বেশি লেগেছে। আবার চেষ্টা করুন।"
                else "Weekly plan generation timed out after 60 seconds."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Weekly plan generation failed", e)
            throw Exception(mapAiError(e, language), e)
        }
    }
}
