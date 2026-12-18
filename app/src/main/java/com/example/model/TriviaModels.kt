package com.example.model

import androidx.compose.ui.graphics.Color
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class TriviaCategory(
    val id: String,
    val title: String,
    val shortTitle: String,
    val subtitle: String,
    val accentColor: Color
) {
    HISTORY(
        id = "HISTORY",
        title = "African History",
        shortTitle = "History",
        subtitle = "Empires, kingdoms & independence",
        accentColor = Color(0xFFB8432B)
    ),
    GEOGRAPHY(
        id = "GEOGRAPHY",
        title = "Geography",
        shortTitle = "Geography",
        subtitle = "Rivers, peaks, capitals & islands",
        accentColor = Color(0xFF1D6F4E)
    ),
    FOOTBALL(
        id = "FOOTBALL",
        title = "Football",
        shortTitle = "Football",
        subtitle = "AFCON legends, clubs & World Cup",
        accentColor = Color(0xFF0E7490)
    ),
    MUSIC(
        id = "MUSIC",
        title = "Music",
        shortTitle = "Music",
        subtitle = "Afrobeat, Amapiano, Highlife & icons",
        accentColor = Color(0xFFC57B14)
    ),
    ENTERTAINMENT(
        id = "ENTERTAINMENT",
        title = "Entertainment",
        shortTitle = "Film & Lit",
        subtitle = "Nollywood, cinema & literature",
        accentColor = Color(0xFF7C3AED)
    ),
    CULTURE(
        id = "CULTURE",
        title = "Culture",
        shortTitle = "Culture",
        subtitle = "Traditions, cuisine, textiles & languages",
        accentColor = Color(0xFFBE185D)
    ),
    GENERAL(
        id = "GENERAL",
        title = "General Knowledge",
        shortTitle = "General",
        subtitle = "Nations, landmarks, science & heritage",
        accentColor = Color(0xFF3F6212)
    );

    companion object {
        fun fromId(raw: String?): TriviaCategory? =
            entries.firstOrNull { it.id == raw }
    }
}

enum class GameMode(val id: String, val label: String) {
    QUICK_PLAY("QUICK_PLAY", "Quick Play"),
    CATEGORY("CATEGORY", "Category Mix"),
    DAILY_CHALLENGE("DAILY_CHALLENGE", "Daily Challenge");

    companion object {
        fun fromId(raw: String): GameMode =
            entries.firstOrNull { it.id == raw } ?: QUICK_PLAY
    }
}

enum class Difficulty {
    EASY,
    MEDIUM,
    HARD
}

data class TriviaQuestion(
    val id: String,
    val category: TriviaCategory,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val difficulty: Difficulty = Difficulty.MEDIUM
)

data class ShuffledQuestion(
    val id: String,
    val category: TriviaCategory,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val difficulty: Difficulty
)

data class ScoreBreakdown(
    val basePoints: Int,
    val timeBonus: Int,
    val streakBonus: Int
) {
    val total: Int get() = basePoints + timeBonus + streakBonus
}

object DailyChallengeClock {
    fun todayKey(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return formatter.format(Date())
    }
}
