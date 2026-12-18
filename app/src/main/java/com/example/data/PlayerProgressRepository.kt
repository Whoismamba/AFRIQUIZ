package com.example.data

import android.content.Context
import com.example.R
import com.example.model.CategoryStat
import com.example.model.GameMode
import com.example.model.GameSession
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.max

class PlayerProgressRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeCategoryStats(userId: String): Flow<List<CategoryStat>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/category_stats"
        emitAll(
            db.collection("users").document(uid).collection("category_stats")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CategoryStat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeRecentSessions(userId: String): Flow<List<GameSession>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/game_sessions"
        emitAll(
            db.collection("users").document(uid).collection("game_sessions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(15)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(GameSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfileExists(userId: String, displayName: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val safeName = displayName.trim().take(80).ifBlank { "AfriQuiz Player" }
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "totalScore" to 0L,
                    "highScore" to 0L,
                    "gamesPlayed" to 0L,
                    "totalCorrect" to 0L,
                    "totalAnswered" to 0L,
                    "bestStreak" to 0L,
                    "dailyChallengesCompleted" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordCompletedRound(
        userId: String,
        displayName: String,
        mode: GameMode,
        categoryKey: String,
        score: Int,
        correctCount: Int,
        totalQuestions: Int,
        maxStreak: Int,
        avgTimeLeftSec: Double,
        dailyDateKey: String?
    ): Result<Unit> {
        val safeScore = score.coerceIn(0, 1_000_000)
        val safeTotal = totalQuestions.coerceIn(1, 20)
        val safeCorrect = correctCount.coerceIn(0, safeTotal)
        val safeStreak = maxStreak.coerceIn(0, safeTotal)
        val safeAvgTime = avgTimeLeftSec.coerceIn(0.0, 30.0)
        val safeName = displayName.trim().take(80).ifBlank { "AfriQuiz Player" }

        val userPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }

            // 1. Create or update UserProfile
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                val createPayload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "totalScore" to safeScore.toLong(),
                    "highScore" to safeScore.toLong(),
                    "gamesPlayed" to 1L,
                    "totalCorrect" to safeCorrect.toLong(),
                    "totalAnswered" to safeTotal.toLong(),
                    "bestStreak" to safeStreak.toLong(),
                    "dailyChallengesCompleted" to if (mode == GameMode.DAILY_CHALLENGE) 1L else 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (mode == GameMode.DAILY_CHALLENGE && !dailyDateKey.isNullOrBlank()) {
                    createPayload["lastDailyDate"] = dailyDateKey
                }
                userRef.set(createPayload).await()
            } else {
                val prevTotalScore = userSnap.getLong("totalScore") ?: 0L
                val prevHighScore = userSnap.getLong("highScore") ?: 0L
                val prevGames = userSnap.getLong("gamesPlayed") ?: 0L
                val prevCorrect = userSnap.getLong("totalCorrect") ?: 0L
                val prevAnswered = userSnap.getLong("totalAnswered") ?: 0L
                val prevBestStreak = userSnap.getLong("bestStreak") ?: 0L
                val prevDailyCount = userSnap.getLong("dailyChallengesCompleted") ?: 0L
                val prevLastDaily = userSnap.getString("lastDailyDate")

                val isNewDailyToday = mode == GameMode.DAILY_CHALLENGE &&
                    !dailyDateKey.isNullOrBlank() &&
                    prevLastDaily != dailyDateKey

                val updatePayload = mutableMapOf<String, Any>(
                    "displayName" to safeName,
                    "totalScore" to (prevTotalScore + safeScore),
                    "highScore" to max(prevHighScore, safeScore.toLong()),
                    "gamesPlayed" to (prevGames + 1L),
                    "totalCorrect" to (prevCorrect + safeCorrect),
                    "totalAnswered" to (prevAnswered + safeTotal),
                    "bestStreak" to max(prevBestStreak, safeStreak.toLong()),
                    "dailyChallengesCompleted" to (prevDailyCount + if (isNewDailyToday) 1L else 0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (mode == GameMode.DAILY_CHALLENGE && !dailyDateKey.isNullOrBlank()) {
                    updatePayload["lastDailyDate"] = dailyDateKey
                }
                userRef.update(updatePayload).await()
            }

            // 2. Create or update CategoryStat when playing a specific category or Daily Challenge
            val statKey = when (mode) {
                GameMode.DAILY_CHALLENGE -> "DAILY"
                GameMode.CATEGORY -> categoryKey
                GameMode.QUICK_PLAY -> null
            }
            if (statKey != null) {
                val catRef = userRef.collection("category_stats").document(statKey)
                val catSnap = catRef.get().await()
                if (!catSnap.exists()) {
                    catRef.set(
                        mapOf(
                            "categoryId" to statKey,
                            "bestScore" to safeScore.toLong(),
                            "gamesPlayed" to 1L,
                            "totalCorrect" to safeCorrect.toLong(),
                            "totalAnswered" to safeTotal.toLong(),
                            "bestStreak" to safeStreak.toLong(),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    val prevCatBest = catSnap.getLong("bestScore") ?: 0L
                    val prevCatGames = catSnap.getLong("gamesPlayed") ?: 0L
                    val prevCatCorrect = catSnap.getLong("totalCorrect") ?: 0L
                    val prevCatAnswered = catSnap.getLong("totalAnswered") ?: 0L
                    val prevCatStreak = catSnap.getLong("bestStreak") ?: 0L
                    catRef.update(
                        mapOf(
                            "bestScore" to max(prevCatBest, safeScore.toLong()),
                            "gamesPlayed" to (prevCatGames + 1L),
                            "totalCorrect" to (prevCatCorrect + safeCorrect),
                            "totalAnswered" to (prevCatAnswered + safeTotal),
                            "bestStreak" to max(prevCatStreak, safeStreak.toLong()),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            // 3. Record immutable GameSession
            val sessionCategoryKey = when (mode) {
                GameMode.DAILY_CHALLENGE -> "DAILY"
                GameMode.QUICK_PLAY -> "ALL"
                GameMode.CATEGORY -> categoryKey
            }
            val sessionRef = userRef.collection("game_sessions").document()
            val sessionPayload = buildMap<String, Any> {
                put("mode", mode.id)
                put("categoryId", sessionCategoryKey)
                put("score", safeScore.toLong())
                put("correctCount", safeCorrect.toLong())
                put("totalQuestions", safeTotal.toLong())
                put("maxStreak", safeStreak.toLong())
                put("avgTimeLeftSec", safeAvgTime)
                if (mode == GameMode.DAILY_CHALLENGE && !dailyDateKey.isNullOrBlank()) {
                    put("dailyDateKey", dailyDateKey)
                }
                put("createdAt", FieldValue.serverTimestamp())
            }
            sessionRef.set(sessionPayload).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }
}
