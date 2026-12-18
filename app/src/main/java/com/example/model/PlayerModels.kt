package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val userId: String = "",
    val displayName: String = "Player",
    val totalScore: Long = 0L,
    val highScore: Long = 0L,
    val gamesPlayed: Long = 0L,
    val totalCorrect: Long = 0L,
    val totalAnswered: Long = 0L,
    val bestStreak: Long = 0L,
    val dailyChallengesCompleted: Long = 0L,
    val lastDailyDate: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val accuracyPercent: Int
        get() = if (totalAnswered > 0L) ((totalCorrect * 100L) / totalAnswered).toInt() else 0
}

@Keep
@IgnoreExtraProperties
data class CategoryStat(
    val categoryId: String = "",
    val bestScore: Long = 0L,
    val gamesPlayed: Long = 0L,
    val totalCorrect: Long = 0L,
    val totalAnswered: Long = 0L,
    val bestStreak: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val accuracyPercent: Int
        get() = if (totalAnswered > 0L) ((totalCorrect * 100L) / totalAnswered).toInt() else 0
}

@Keep
@IgnoreExtraProperties
data class GameSession(
    @DocumentId val id: String = "",
    val mode: String = GameMode.QUICK_PLAY.id,
    val categoryId: String = "ALL",
    val score: Long = 0L,
    val correctCount: Long = 0L,
    val totalQuestions: Long = 10L,
    val maxStreak: Long = 0L,
    val avgTimeLeftSec: Double = 0.0,
    val dailyDateKey: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val accuracyPercent: Int
        get() = if (totalQuestions > 0L) ((correctCount * 100L) / totalQuestions).toInt() else 0
}
