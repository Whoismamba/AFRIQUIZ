package com.example

import com.example.data.QuizEngine
import com.example.data.TriviaQuestionBank
import com.example.model.GameMode
import com.example.model.TriviaCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizEngineTest {

    @Test
    fun allSevenCategoriesHaveTenValidQuestions() {
        assertEquals(7, TriviaCategory.entries.size)
        for (category in TriviaCategory.entries) {
            val questions = TriviaQuestionBank.questionsFor(category)
            assertEquals("Expected 10 questions for ${category.name}", 10, questions.size)
            for (q in questions) {
                assertEquals(4, q.options.size)
                assertTrue(q.correctIndex in 0..3)
                assertTrue(q.prompt.isNotBlank())
                assertTrue(q.explanation.isNotBlank())
                assertEquals(4, q.options.distinct().size)
            }
        }
    }

    @Test
    fun shufflingOptionsPreservesCorrectAnswerText() {
        val original = TriviaQuestionBank.allQuestions.first()
        val expectedAnswer = original.options[original.correctIndex]
        repeat(20) {
            val shuffled = QuizEngine.shuffleOptions(original)
            assertEquals(4, shuffled.options.size)
            assertEquals(expectedAnswer, shuffled.options[shuffled.correctIndex])
        }
    }

    @Test
    fun dailyChallengeIsDeterministicForDateKey() {
        val first = QuizEngine.buildSessionQuestions(
            mode = GameMode.DAILY_CHALLENGE,
            category = null,
            dailyDateKey = "2026-12-17"
        )
        val second = QuizEngine.buildSessionQuestions(
            mode = GameMode.DAILY_CHALLENGE,
            category = null,
            dailyDateKey = "2026-12-17"
        )
        assertEquals(10, first.size)
        assertEquals(first.map { it.id }, second.map { it.id })
        assertEquals(first.map { it.options }, second.map { it.options })
    }

    @Test
    fun scoringRewardsSpeedAndStreaks() {
        val wrong = QuizEngine.calculateScore(isCorrect = false, timeLeftSec = 15, newStreak = 0)
        assertEquals(0, wrong.total)

        val firstCorrect = QuizEngine.calculateScore(isCorrect = true, timeLeftSec = 10, newStreak = 1)
        assertEquals(100, firstCorrect.basePoints)
        assertEquals(50, firstCorrect.timeBonus)
        assertEquals(0, firstCorrect.streakBonus)
        assertEquals(150, firstCorrect.total)

        val thirdStreak = QuizEngine.calculateScore(isCorrect = true, timeLeftSec = 20, newStreak = 3)
        assertEquals(100, thirdStreak.basePoints)
        assertEquals(100, thirdStreak.timeBonus)
        assertEquals(50, thirdStreak.streakBonus)
        assertEquals(250, thirdStreak.total)
    }
}
