package com.example.data

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.model.ActivityLog
import com.example.model.AiChatMessage
import com.example.model.BmiLog
import com.example.model.FavoriteMeal
import com.example.model.HabitItem
import com.example.model.HydrationLog
import com.example.model.NotificationSettings
import com.example.model.SleepLog
import com.example.model.UserProfile
import com.example.model.WeeklyWellnessPlan
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class WellnessRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireVerifiedUid(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        check(uid == expectedUserId) { "Authenticated account mismatch; refusing cross-user operation." }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val docRef = userDoc(userId)
        docRef.snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                } else {
                    null
                }
            }
            .catch { error ->
                if (auth.currentUser?.uid == userId && error !is CancellationException) {
                    handleFirestoreError(error, OperationType.GET, docRef.path)
                }
                throw error
            }
            .collect { emit(it) }
    }

    fun observeBmiLogs(userId: String): Flow<List<BmiLog>> =
        observeSubcollection(userId, "bmiLogs", BmiLog::class.java)

    fun observeHydrationLogs(userId: String): Flow<List<HydrationLog>> =
        observeSubcollection(userId, "hydrationLogs", HydrationLog::class.java)

    fun observeSleepLogs(userId: String): Flow<List<SleepLog>> =
        observeSubcollection(userId, "sleepLogs", SleepLog::class.java)

    fun observeActivityLogs(userId: String): Flow<List<ActivityLog>> =
        observeSubcollection(userId, "activityLogs", ActivityLog::class.java)

    fun observeHabits(userId: String): Flow<List<HabitItem>> =
        observeSubcollection(userId, "habits", HabitItem::class.java)

    fun observeFavoriteMeals(userId: String): Flow<List<FavoriteMeal>> =
        observeSubcollection(userId, "favoriteMeals", FavoriteMeal::class.java)

    fun observeWeeklyPlans(userId: String): Flow<List<WeeklyWellnessPlan>> =
        observeSubcollection(userId, "weeklyPlans", WeeklyWellnessPlan::class.java)

    fun observeAiMessages(userId: String): Flow<List<AiChatMessage>> = flow {
        val col = userDoc(userId).collection("aiMessages")
        col.orderBy("createdAt", Query.Direction.ASCENDING)
            .limitToLast(60)
            .snapshots()
            .map { snap -> snap.toObjects(AiChatMessage::class.java, ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                if (auth.currentUser?.uid == userId && error !is CancellationException) {
                    handleFirestoreError(error, OperationType.LIST, col.path)
                }
                throw error
            }
            .collect { emit(it) }
    }

    fun observeNotificationSettings(userId: String): Flow<NotificationSettings?> = flow {
        val docRef = userDoc(userId).collection("notificationSettings").document("default")
        docRef.snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(NotificationSettings::class.java, ServerTimestampBehavior.ESTIMATE)
                } else {
                    null
                }
            }
            .catch { error ->
                if (auth.currentUser?.uid == userId && error !is CancellationException) {
                    handleFirestoreError(error, OperationType.GET, docRef.path)
                }
                throw error
            }
            .collect { emit(it) }
    }

    private fun <T> observeSubcollection(
        userId: String,
        subcollection: String,
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        val col = userDoc(userId).collection(subcollection)
        col.orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(120)
            .snapshots()
            .map { snap -> snap.toObjects(clazz, ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                if (auth.currentUser?.uid == userId && error !is CancellationException) {
                    handleFirestoreError(error, OperationType.LIST, col.path)
                }
                throw error
            }
            .collect { emit(it) }
    }

    suspend fun saveProfile(userId: String, profile: UserProfile, isExisting: Boolean): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireVerifiedUid(userId)
            val docRef = userDoc(uid)
            if (!isExisting) {
                docRef.set(profile.toCreateMap(uid)).await()
            } else {
                val updateMap = mutableMapOf<String, Any>(
                    "displayName" to profile.displayName.take(80),
                    "age" to profile.age.coerceIn(2, 120),
                    "gender" to profile.gender,
                    "language" to profile.language,
                    "countryCulture" to profile.countryCulture.take(80),
                    "dietType" to profile.dietType,
                    "allergies" to profile.allergies.take(15),
                    "favoriteFoods" to profile.favoriteFoods.take(15),
                    "restrictions" to profile.restrictions.take(15),
                    "activityPattern" to profile.activityPattern,
                    "bedtimeTarget" to profile.bedtimeTarget.take(10),
                    "wakeTarget" to profile.wakeTarget.take(10),
                    "waterGoalMl" to profile.waterGoalMl.coerceIn(500, 5000),
                    "aiConsentGranted" to profile.aiConsentGranted,
                    "saveChatHistory" to profile.saveChatHistory,
                    "onboardingCompleted" to profile.onboardingCompleted,
                    "darkModePreference" to profile.darkModePreference,
                    "dailyAiUsageCount" to profile.dailyAiUsageCount.coerceIn(0, 500),
                    "dailyAiUsageDate" to profile.dailyAiUsageDate.take(16),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                profile.heightCm?.let { updateMap["heightCm"] = it.coerceIn(40.0, 260.0) }
                profile.weightKg?.let { updateMap["weightKg"] = it.coerceIn(5.0, 450.0) }
                docRef.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isExisting) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileFields(userId: String, fields: Map<String, Any>): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireVerifiedUid(userId)
            val payload = fields.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            userDoc(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addBmiLog(userId: String, log: BmiLog): Result<Unit> {
        val col = userDoc(userId).collection("bmiLogs")
        val docRef = col.document()
        return try {
            val uid = requireVerifiedUid(userId)
            val payload = mapOf(
                "userId" to uid,
                "weightKg" to log.weightKg.coerceIn(1.0, 500.0),
                "heightCm" to log.heightCm.coerceIn(40.0, 260.0),
                "bmiValue" to log.bmiValue.coerceIn(5.0, 120.0),
                "ageAtEntry" to log.ageAtEntry.coerceIn(2, 120),
                "categoryLabel" to log.categoryLabel.take(80).ifBlank { "Reference" },
                "unitSystem" to if (log.unitSystem == "imperial") "imperial" else "metric",
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun addHydrationLog(userId: String, amountMl: Int, dateKey: String, drinkType: String): Result<Unit> {
        val docRef = userDoc(userId).collection("hydrationLogs").document()
        return try {
            val uid = requireVerifiedUid(userId)
            val payload = mapOf(
                "userId" to uid,
                "amountMl" to amountMl.coerceIn(10, 5000),
                "dateKey" to dateKey.take(10),
                "drinkType" to drinkType.take(40).ifBlank { "Water" },
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteHydrationLog(userId: String, logId: String): Result<Unit> =
        deleteSubdoc(userId, "hydrationLogs", logId)

    suspend fun addSleepLog(userId: String, log: SleepLog): Result<Unit> {
        val docRef = userDoc(userId).collection("sleepLogs").document()
        return try {
            val uid = requireVerifiedUid(userId)
            val raw = mutableMapOf<String, Any?>(
                "userId" to uid,
                "dateKey" to log.dateKey.take(10),
                "bedtime" to log.bedtime.trim().take(12).ifBlank { "22:30" }.let { if (it.length < 3) "22:30" else it },
                "wakeTime" to log.wakeTime.trim().take(12).ifBlank { "06:30" }.let { if (it.length < 3) "06:30" else it },
                "durationMinutes" to log.durationMinutes.coerceIn(15, 1440),
                "qualityRating" to log.qualityRating.coerceIn(1, 5),
                "notes" to log.notes.take(400).takeIf { it.isNotBlank() },
                "createdAt" to FieldValue.serverTimestamp()
            )
            @Suppress("UNCHECKED_CAST")
            docRef.set(raw.filterValues { it != null } as Map<String, Any>).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun addActivityLog(userId: String, log: ActivityLog): Result<Unit> {
        val docRef = userDoc(userId).collection("activityLogs").document()
        return try {
            val uid = requireVerifiedUid(userId)
            val raw = mutableMapOf<String, Any?>(
                "userId" to uid,
                "dateKey" to log.dateKey.take(10),
                "activityType" to log.activityType.take(40).ifBlank { "walking" },
                "title" to log.title.take(120).ifBlank { "Movement" },
                "durationMinutes" to log.durationMinutes.coerceIn(1, 600),
                "enjoymentRating" to log.enjoymentRating.coerceIn(1, 5),
                "notes" to log.notes.take(400).takeIf { it.isNotBlank() },
                "createdAt" to FieldValue.serverTimestamp()
            )
            @Suppress("UNCHECKED_CAST")
            docRef.set(raw.filterValues { it != null } as Map<String, Any>).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun seedDefaultHabits(userId: String): Result<Unit> {
        return try {
            val uid = requireVerifiedUid(userId)
            val col = userDoc(uid).collection("habits")
            val existing = col.limit(1).get().await()
            if (!existing.isEmpty) return Result.success(Unit)

            val defaults = listOf(
                Triple("Morning Hydration", "সকালে ১ গ্লাস পানি পান", "water"),
                Triple("20m Outdoor Walk or Stretch", "২০ মিনিট হাঁটা বা স্ট্রেচিং", "walk"),
                Triple("Seasonal Fruit & Greens", "মৌসুমি ফল ও শাকসবজি", "nutrition"),
                Triple("Screen-Free Sleep Wind-Down", "ঘুমানোর আগে স্ক্রিন বিরতি", "sleep")
            )
            defaults.forEach { (en, bn, icon) ->
                col.document().set(
                    mapOf(
                        "userId" to uid,
                        "title" to en,
                        "titleBn" to bn,
                        "iconKey" to icon,
                        "completedDates" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$userId/habits")
            Result.failure(e)
        }
    }

    suspend fun toggleHabitDate(userId: String, habit: HabitItem, dateKey: String): Result<Unit> {
        val docRef = userDoc(userId).collection("habits").document(habit.id)
        return try {
            requireVerifiedUid(userId)
            require(habit.id.isNotBlank())
            val nextDates = if (habit.completedDates.contains(dateKey)) {
                habit.completedDates - dateKey
            } else {
                (habit.completedDates + dateKey).takeLast(90)
            }
            docRef.update(
                mapOf(
                    "completedDates" to nextDates,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun addHabit(userId: String, title: String, titleBn: String, iconKey: String): Result<Unit> {
        val docRef = userDoc(userId).collection("habits").document()
        return try {
            val uid = requireVerifiedUid(userId)
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.take(120).ifBlank { "Healthy Habit" },
                    "titleBn" to titleBn.take(160).ifBlank { title.take(120).ifBlank { "স্বাস্থ্যকর অভ্যাস" } },
                    "iconKey" to iconKey.take(40).ifBlank { "check" },
                    "completedDates" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteHabit(userId: String, habitId: String): Result<Unit> =
        deleteSubdoc(userId, "habits", habitId)

    suspend fun deleteWeeklyPlan(userId: String, planId: String): Result<Unit> =
        deleteSubdoc(userId, "weeklyPlans", planId)

    suspend fun deleteSleepLog(userId: String, logId: String): Result<Unit> =
        deleteSubdoc(userId, "sleepLogs", logId)

    suspend fun deleteActivityLog(userId: String, logId: String): Result<Unit> =
        deleteSubdoc(userId, "activityLogs", logId)

    suspend fun deleteBmiLog(userId: String, logId: String): Result<Unit> =
        deleteSubdoc(userId, "bmiLogs", logId)

    suspend fun addFavoriteMeal(userId: String, meal: FavoriteMeal): Result<Unit> {
        val docRef = userDoc(userId).collection("favoriteMeals").document()
        return try {
            val uid = requireVerifiedUid(userId)
            val raw = mutableMapOf<String, Any?>(
                "userId" to uid,
                "foodId" to meal.foodId.take(80),
                "nameEn" to meal.nameEn.take(120),
                "nameBn" to meal.nameBn.take(160),
                "mealSlot" to meal.mealSlot.take(40),
                "vegetarian" to meal.vegetarian,
                "ingredients" to meal.ingredients.take(25),
                "notes" to meal.notes.take(500).takeIf { it.isNotBlank() },
                "createdAt" to FieldValue.serverTimestamp()
            )
            @Suppress("UNCHECKED_CAST")
            docRef.set(raw.filterValues { it != null } as Map<String, Any>).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteFavoriteMeal(userId: String, mealId: String): Result<Unit> =
        deleteSubdoc(userId, "favoriteMeals", mealId)

    suspend fun saveWeeklyPlan(userId: String, plan: WeeklyWellnessPlan): Result<Unit> {
        val col = userDoc(userId).collection("weeklyPlans")
        val docRef = if (plan.id.isNotBlank()) col.document(plan.id) else col.document()
        return try {
            val uid = requireVerifiedUid(userId)
            val safeWeekDate = plan.weekStartDate.trim().take(10).let {
                if (it.length == 10) it else "2026-01-01"
            }
            val safeDaysJson = plan.daysJson.trim().take(20000).let {
                if (it.length >= 2) it else "[]"
            }
            val safeSleepRoutine = plan.sleepRoutine.trim().take(600).ifBlank { "Consistent sleep wind-down routine" }
            val safeActivityPlan = plan.activityPlan.trim().take(600).ifBlank { "Daily enjoyable movement" }
            val safeHydrationNote = plan.hydrationNote.trim().take(400).ifBlank { "Stay comfortably hydrated" }
            if (plan.id.isBlank()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to plan.title.take(120).ifBlank { "7-Day Wellness Plan" },
                        "weekStartDate" to safeWeekDate,
                        "daysJson" to safeDaysJson,
                        "sleepRoutine" to safeSleepRoutine,
                        "activityPlan" to safeActivityPlan,
                        "hydrationNote" to safeHydrationNote,
                        "habitsList" to plan.habitsList.take(15),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "title" to plan.title.take(120).ifBlank { "7-Day Wellness Plan" },
                        "daysJson" to safeDaysJson,
                        "sleepRoutine" to safeSleepRoutine,
                        "activityPlan" to safeActivityPlan,
                        "hydrationNote" to safeHydrationNote,
                        "habitsList" to plan.habitsList.take(15),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (plan.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun addAiMessage(userId: String, role: String, content: String, language: String): Result<Unit> {
        val docRef = userDoc(userId).collection("aiMessages").document()
        return try {
            val uid = requireVerifiedUid(userId)
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "role" to if (role == "model") "model" else "user",
                    "content" to content.take(8000).ifBlank { "..." },
                    "language" to if (language == "bn") "bn" else "en",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun clearAiMessages(userId: String): Result<Unit> {
        val col = userDoc(userId).collection("aiMessages")
        return try {
            requireVerifiedUid(userId)
            val snap = col.get().await()
            for (doc in snap.documents) {
                doc.reference.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, col.path)
            Result.failure(e)
        }
    }

    suspend fun saveNotificationSettings(userId: String, settings: NotificationSettings): Result<Unit> {
        val docRef = userDoc(userId).collection("notificationSettings").document("default")
        return try {
            val uid = requireVerifiedUid(userId)
            val payload = mapOf(
                "userId" to uid,
                "hydrationRemindersEnabled" to settings.hydrationRemindersEnabled,
                "bedtimeReminderEnabled" to settings.bedtimeReminderEnabled,
                "movementBreaksEnabled" to settings.movementBreaksEnabled,
                "mealRemindersEnabled" to settings.mealRemindersEnabled,
                "hydrationIntervalHours" to settings.hydrationIntervalHours.coerceIn(1, 8),
                "bedtimeHour" to settings.bedtimeHour.coerceIn(0, 23),
                "bedtimeMinute" to settings.bedtimeMinute.coerceIn(0, 59),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    private suspend fun deleteSubdoc(userId: String, subcollection: String, docId: String): Result<Unit> {
        val docRef = userDoc(userId).collection(subcollection).document(docId)
        return try {
            requireVerifiedUid(userId)
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteAllUserData(userId: String): Result<Unit> {
        return try {
            val uid = requireVerifiedUid(userId)
            val subcollections = listOf(
                "bmiLogs", "hydrationLogs", "sleepLogs", "activityLogs",
                "habits", "favoriteMeals", "weeklyPlans", "aiMessages", "notificationSettings"
            )
            for (sub in subcollections) {
                val snap = userDoc(uid).collection(sub).get().await()
                for (doc in snap.documents) {
                    doc.reference.delete().await()
                }
            }
            userDoc(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$userId")
            Result.failure(e)
        }
    }
}
