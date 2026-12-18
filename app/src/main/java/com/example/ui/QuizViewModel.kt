package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PlayerProgressRepository
import com.example.data.QuizEngine
import com.example.model.DailyChallengeClock
import com.example.model.GameMode
import com.example.model.ScoreBreakdown
import com.example.model.ShuffledQuestion
import com.example.model.TriviaCategory
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface SaveResultState {
    data object Idle : SaveResultState
    data object Saving : SaveResultState
    data object Saved : SaveResultState
    data class Error(val message: String) : SaveResultState
}

data class QuizSessionUiState(
    val sessionId: Long = 0L,
    val mode: GameMode = GameMode.QUICK_PLAY,
    val selectedCategory: TriviaCategory? = null,
    val dailyDateKey: String = DailyChallengeClock.todayKey(),
    val questions: List<ShuffledQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val timeLeftSec: Int = QuizEngine.QUESTION_TIME_SEC,
    val selectedOptionIndex: Int? = null,
    val isRevealed: Boolean = false,
    val timedOut: Boolean = false,
    val score: Int = 0,
    val currentStreak: Int = 0,
    val maxStreak: Int = 0,
    val correctCount: Int = 0,
    val accumulatedTimeLeftSec: Int = 0,
    val lastBreakdown: ScoreBreakdown? = null,
    val isCompleted: Boolean = false,
    val previousBestScore: Long = 0L,
    val saveState: SaveResultState = SaveResultState.Idle
) {
    val currentQuestion: ShuffledQuestion?
        get() = questions.getOrNull(currentIndex)

    val totalQuestions: Int
        get() = questions.size

    val avgTimeLeftSec: Double
        get() = if (questions.isNotEmpty()) accumulatedTimeLeftSec.toDouble() / questions.size else 0.0

    val accuracyPercent: Int
        get() = if (questions.isNotEmpty()) ((correctCount * 100) / questions.size) else 0

    val isNewPersonalBest: Boolean
        get() = isCompleted && score > 0 && score.toLong() > previousBestScore
}

class QuizViewModel(
    private val repository: PlayerProgressRepository,
    private val currentUserId: String,
    private val playerDisplayName: String
) : ViewModel() {

    private val _state = MutableStateFlow(QuizSessionUiState())
    val state: StateFlow<QuizSessionUiState> = _state.asStateFlow()

    private var timerJob: Job? = null

    fun startQuiz(
        mode: GameMode,
        category: TriviaCategory?,
        previousBestScore: Long
    ) {
        timerJob?.cancel()
        val todayKey = DailyChallengeClock.todayKey()
        val questions = QuizEngine.buildSessionQuestions(
            mode = mode,
            category = category,
            dailyDateKey = todayKey
        )
        _state.value = QuizSessionUiState(
            sessionId = System.currentTimeMillis(),
            mode = mode,
            selectedCategory = category,
            dailyDateKey = todayKey,
            questions = questions,
            currentIndex = 0,
            timeLeftSec = QuizEngine.QUESTION_TIME_SEC,
            previousBestScore = previousBestScore,
            saveState = SaveResultState.Idle
        )
        startCountdownTimer()
    }

    private fun startCountdownTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_state.value.timeLeftSec > 0 && !_state.value.isRevealed && !_state.value.isCompleted) {
                delay(1000L)
                val current = _state.value
                if (!current.isRevealed && !current.isCompleted) {
                    val nextTime = (current.timeLeftSec - 1).coerceAtLeast(0)
                    if (nextTime == 0) {
                        _state.update {
                            it.copy(
                                timeLeftSec = 0,
                                selectedOptionIndex = null,
                                isRevealed = true,
                                timedOut = true,
                                currentStreak = 0,
                                lastBreakdown = ScoreBreakdown(0, 0, 0)
                            )
                        }
                    } else {
                        _state.update { it.copy(timeLeftSec = nextTime) }
                    }
                }
            }
        }
    }

    fun selectOption(optionIndex: Int) {
        val current = _state.value
        if (current.isRevealed || current.isCompleted) return
        val question = current.currentQuestion ?: return
        timerJob?.cancel()

        val isCorrect = optionIndex == question.correctIndex
        val newStreak = if (isCorrect) current.currentStreak + 1 else 0
        val newMaxStreak = maxOf(current.maxStreak, newStreak)
        val breakdown = QuizEngine.calculateScore(
            isCorrect = isCorrect,
            timeLeftSec = current.timeLeftSec,
            newStreak = newStreak
        )

        _state.update {
            it.copy(
                selectedOptionIndex = optionIndex,
                isRevealed = true,
                timedOut = false,
                score = it.score + breakdown.total,
                currentStreak = newStreak,
                maxStreak = newMaxStreak,
                correctCount = it.correctCount + if (isCorrect) 1 else 0,
                accumulatedTimeLeftSec = it.accumulatedTimeLeftSec + if (isCorrect) it.timeLeftSec else 0,
                lastBreakdown = breakdown
            )
        }
    }

    fun advanceQuestion() {
        val current = _state.value
        if (!current.isRevealed || current.isCompleted) return
        val nextIndex = current.currentIndex + 1
        if (nextIndex >= current.questions.size) {
            timerJob?.cancel()
            _state.update { it.copy(isCompleted = true) }
            persistCompletedRound()
        } else {
            _state.update {
                it.copy(
                    currentIndex = nextIndex,
                    timeLeftSec = QuizEngine.QUESTION_TIME_SEC,
                    selectedOptionIndex = null,
                    isRevealed = false,
                    timedOut = false,
                    lastBreakdown = null
                )
            }
            startCountdownTimer()
        }
    }

    fun abandonQuiz() {
        timerJob?.cancel()
    }

    fun retrySave() {
        if (_state.value.isCompleted) {
            persistCompletedRound()
        }
    }

    private fun persistCompletedRound() {
        val snapshot = _state.value
        if (snapshot.questions.isEmpty()) return
        _state.update { it.copy(saveState = SaveResultState.Saving) }
        val categoryKey = snapshot.selectedCategory?.id ?: when (snapshot.mode) {
            GameMode.DAILY_CHALLENGE -> "DAILY"
            else -> "ALL"
        }
        viewModelScope.launch {
            val result = repository.recordCompletedRound(
                userId = currentUserId,
                displayName = playerDisplayName,
                mode = snapshot.mode,
                categoryKey = categoryKey,
                score = snapshot.score,
                correctCount = snapshot.correctCount,
                totalQuestions = snapshot.totalQuestions,
                maxStreak = snapshot.maxStreak,
                avgTimeLeftSec = snapshot.avgTimeLeftSec,
                dailyDateKey = if (snapshot.mode == GameMode.DAILY_CHALLENGE) snapshot.dailyDateKey else null
            )
            _state.update { state ->
                state.copy(
                    saveState = result.fold(
                        onSuccess = { SaveResultState.Saved },
                        onFailure = { err ->
                            SaveResultState.Error(err.localizedMessage ?: "Failed to save score")
                        }
                    )
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }
}
