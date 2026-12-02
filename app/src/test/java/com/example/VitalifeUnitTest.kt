package com.example

import com.example.core.AppLanguage
import com.example.data.VitaAiService
import com.example.i18n.AppStrings
import com.example.i18n.stringsFor
import com.example.model.AiChatMessage
import com.example.model.BangladeshiFoodLibrary
import com.example.model.BmiCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VitalifeUnitTest {

    @Test
    fun `adult BMI calculation returns expected value and non-teen flag`() {
        val result = BmiCalculator.calculate(heightCm = 170.0, weightKg = 65.0, age = 25)
        assertEquals(22.5, result.bmiValue, 0.1)
        assertFalse(result.isYouthOrTeen)
        assertTrue(result.categoryEn.contains("18.5–24.9"))
    }

    @Test
    fun `teenager age 2 to 19 never receives adult BMI category including boundary 19 vs 20`() {
        val teen15 = BmiCalculator.calculate(heightCm = 165.0, weightKg = 58.0, age = 15)
        assertTrue(teen15.isYouthOrTeen)
        assertFalse(teen15.categoryEn.contains("Standard Adult"))
        assertTrue(teen15.educationalNoteEn.contains("WHO"))

        val teen19 = BmiCalculator.calculate(heightCm = 168.0, weightKg = 62.0, age = 19)
        assertTrue(teen19.isYouthOrTeen)
        assertFalse(teen19.categoryEn.contains("18.5–24.9"))

        val adult20 = BmiCalculator.calculate(heightCm = 168.0, weightKg = 62.0, age = 20)
        assertFalse(adult20.isYouthOrTeen)
        assertTrue(adult20.categoryEn.contains("18.5–24.9"))
    }

    @Test
    fun `imperial to metric conversion is accurate`() {
        val (cm, kg) = BmiCalculator.imperialToMetric(feet = 5, inches = 10, pounds = 154.0)
        assertEquals(177.8, cm, 0.2)
        assertEquals(69.85, kg, 0.2)
    }

    @Test
    fun `Bangladeshi food library includes at least 12 meals with vegetarian and allergy-filterable options`() {
        assertTrue(BangladeshiFoodLibrary.items.size >= 12)
        val vegMeals = BangladeshiFoodLibrary.items.filter { it.vegetarian }
        assertTrue(vegMeals.isNotEmpty())
        val fishMeals = BangladeshiFoodLibrary.items.filter { it.allergyTags.contains("fish") }
        assertTrue(fishMeals.isNotEmpty())
        assertTrue(BangladeshiFoodLibrary.items.all { it.nameEn.isNotBlank() && it.nameBn.isNotBlank() })
    }

    @Test
    fun `bilingual strings provide non-empty English and Bangla translations for all fields`() {
        val en = stringsFor(AppLanguage.EN)
        val bn = stringsFor(AppLanguage.BN)
        assertTrue(bn.navVitaAi.contains("ভিটা"))

        AppStrings::class.java.declaredFields
            .filter { it.type == String::class.java }
            .forEach { field ->
                field.isAccessible = true
                val enVal = field.get(en) as? String ?: ""
                val bnVal = field.get(bn) as? String ?: ""
                assertTrue("EN field ${field.name} should not be blank", enVal.isNotBlank())
                assertTrue("BN field ${field.name} should not be blank", bnVal.isNotBlank())
            }
    }

    @Test
    fun `sanitizeChatHistory strips leading model, merges consecutive roles, and strips trailing user`() {
        val raw = listOf(
            AiChatMessage(id = "1", role = "model", content = "Stray intro"),
            AiChatMessage(id = "2", role = "user", content = "Hi"),
            AiChatMessage(id = "3", role = "user", content = "Quick lunch?"),
            AiChatMessage(id = "4", role = "model", content = "Try rice, dal, and fish."),
            AiChatMessage(id = "5", role = "user", content = "Failed attempt with no reply")
        )
        val sanitized = VitaAiService.sanitizeChatHistory(raw)
        assertEquals(2, sanitized.size)
        assertEquals("user" to "Hi\nQuick lunch?", sanitized[0])
        assertEquals("model" to "Try rice, dal, and fish.", sanitized[1])
    }

    @Test
    fun `sanitizeChatHistory drops single dangling user message after failed first turn`() {
        val raw = listOf(
            AiChatMessage(id = "1", role = "user", content = "First attempt failed")
        )
        val sanitized = VitaAiService.sanitizeChatHistory(raw)
        assertTrue(sanitized.isEmpty())
    }

    @Test
    fun `normalizeDecisionRubric parses rubric checks, clamps score, and maps verdict`() {
        val parsed = VitaAiService.normalizeDecisionRubric(
            verdictRaw = "THRIVING",
            balanceScoreRaw = 115,
            hydrationPassed = true,
            sleepPassed = true,
            movementPassed = false,
            categoryTagEnRaw = "Strong Hydration",
            categoryTagBnRaw = "চমৎকার পানি পান",
            nextDecisionEnRaw = "Enjoy a 15-minute evening walk.",
            nextDecisionBnRaw = "বিকেলে ১৫ মিনিট হাঁটুন।",
            language = AppLanguage.EN
        )
        assertEquals(com.example.model.DailyDecisionVerdict.THRIVING, parsed.verdict)
        assertEquals(100, parsed.balanceScore)
        assertTrue(parsed.hydrationPassed)
        assertTrue(parsed.sleepPassed)
        assertFalse(parsed.movementPassed)
        assertEquals("Strong Hydration", parsed.categoryTagEn)
        assertEquals("বিকেলে ১৫ মিনিট হাঁটুন।", parsed.nextDecisionBn)
    }

    @Test
    fun `rankSmartMatches sorts descending, deduplicates ids, and ignores unknown ids`() {
        val raw = listOf(
            VitaAiService.Companion.RawMatchCandidate("unknown_id", 99, "Ignore me", "বাদ"),
            VitaAiService.Companion.RawMatchCandidate("bd_guava_muri_chana", 78, "Affordable snack", "সাশ্রয়ী"),
            VitaAiService.Companion.RawMatchCandidate("bd_rice_dal_rui", 94, "Iron-rich lal shak & rui", "আয়রনসমৃদ্ধ লাল শাক"),
            VitaAiService.Companion.RawMatchCandidate("bd_rice_dal_rui", 50, "Duplicate", "ডুপ্লিকেট")
        )
        val matches = VitaAiService.rankSmartMatches(raw, BangladeshiFoodLibrary.items, AppLanguage.EN)
        assertEquals(2, matches.size)
        assertEquals("bd_rice_dal_rui", matches[0].meal.id)
        assertEquals(94, matches[0].matchScore)
        assertEquals("bd_guava_muri_chana", matches[1].meal.id)
        assertEquals(78, matches[1].matchScore)
    }
}


