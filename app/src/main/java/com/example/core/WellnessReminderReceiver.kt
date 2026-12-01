package com.example.core

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.model.NotificationSettings
import java.util.Calendar

private const val TAG = "WellnessReminder"
private const val EXTRA_TYPE = "reminder_type"
private const val EXTRA_LANG = "reminder_lang"

private const val REQ_HYDRATION = 2001
private const val REQ_BEDTIME = 2002
private const val REQ_MOVEMENT = 2003
private const val REQ_MEAL = 2004

class WellnessReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val type = intent.getStringExtra(EXTRA_TYPE) ?: "hydration"
        val lang = AppLanguage.fromCode(intent.getStringExtra(EXTRA_LANG))
        val (title, body, notifId) = when (type) {
            "bedtime" -> Triple(
                if (lang == AppLanguage.BN) "ঘুমানোর প্রস্তুতির সময়" else "Bedtime Wind-Down",
                if (lang == AppLanguage.BN) "স্ক্রিন থেকে বিরতি নিন এবং শান্তভাবে ঘুমের প্রস্তুতি নিন।"
                else "Time to dim screens and begin your calm bedtime routine.",
                REQ_BEDTIME
            )
            "movement" -> Triple(
                if (lang == AppLanguage.BN) "২-মিনিটের মুভমেন্ট বিরতি" else "2-Minute Movement Break",
                if (lang == AppLanguage.BN) "একটু উঠে দাঁড়ান, কাঁধ ঘোরান এবং হালকা হাঁটুন।"
                else "Stand up, roll your shoulders, and enjoy a brief stretch.",
                REQ_MOVEMENT
            )
            "meal" -> Triple(
                if (lang == AppLanguage.BN) "সুষম খাবারের সময়" else "Balanced Meal Check-In",
                if (lang == AppLanguage.BN) "সময়মতো পুষ্টিকর খাবার গ্রহণ করতে ভুলবেন না।"
                else "Remember to nourish yourself with a balanced, unhurried meal.",
                REQ_MEAL
            )
            else -> Triple(
                if (lang == AppLanguage.BN) "পানি পানের রিমাইন্ডার" else "Hydration Check-In",
                if (lang == AppLanguage.BN) "এক গ্লাস বিশুদ্ধ পানি পান করে সতেজ থাকুন।"
                else "Take a refreshing sip of water to stay comfortably hydrated.",
                REQ_HYDRATION
            )
        }
        WellnessNotifications.sendWellnessReminder(context, lang, title, body, notifId)
    }
}

object WellnessReminderScheduler {
    fun syncReminders(context: Context, settings: NotificationSettings, language: AppLanguage) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        scheduleOrCancelRepeating(
            context = context,
            alarmManager = alarmManager,
            enabled = settings.hydrationRemindersEnabled,
            type = "hydration",
            requestCode = REQ_HYDRATION,
            intervalMillis = settings.hydrationIntervalHours.coerceIn(1, 8) * AlarmManager.INTERVAL_HOUR,
            triggerAtMillis = System.currentTimeMillis() + settings.hydrationIntervalHours.coerceIn(1, 8) * AlarmManager.INTERVAL_HOUR,
            language = language
        )

        val bedCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, settings.bedtimeHour.coerceIn(0, 23))
            set(Calendar.MINUTE, settings.bedtimeMinute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        scheduleOrCancelRepeating(
            context = context,
            alarmManager = alarmManager,
            enabled = settings.bedtimeReminderEnabled,
            type = "bedtime",
            requestCode = REQ_BEDTIME,
            intervalMillis = AlarmManager.INTERVAL_DAY,
            triggerAtMillis = bedCal.timeInMillis,
            language = language
        )

        scheduleOrCancelRepeating(
            context = context,
            alarmManager = alarmManager,
            enabled = settings.movementBreaksEnabled,
            type = "movement",
            requestCode = REQ_MOVEMENT,
            intervalMillis = AlarmManager.INTERVAL_HOUR * 2,
            triggerAtMillis = System.currentTimeMillis() + AlarmManager.INTERVAL_HOUR * 2,
            language = language
        )

        scheduleOrCancelRepeating(
            context = context,
            alarmManager = alarmManager,
            enabled = settings.mealRemindersEnabled,
            type = "meal",
            requestCode = REQ_MEAL,
            intervalMillis = AlarmManager.INTERVAL_HALF_DAY,
            triggerAtMillis = System.currentTimeMillis() + AlarmManager.INTERVAL_HOUR * 4,
            language = language
        )
    }

    private fun scheduleOrCancelRepeating(
        context: Context,
        alarmManager: AlarmManager,
        enabled: Boolean,
        type: String,
        requestCode: Int,
        intervalMillis: Long,
        triggerAtMillis: Long,
        language: AppLanguage
    ) {
        val intent = Intent(context, WellnessReminderReceiver::class.java).apply {
            putExtra(EXTRA_TYPE, type)
            putExtra(EXTRA_LANG, language.code)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            if (enabled) {
                alarmManager.setInexactRepeating(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    intervalMillis,
                    pendingIntent
                )
            } else {
                alarmManager.cancel(pendingIntent)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to update alarm for $type: ${e.message}")
        }
    }
}
