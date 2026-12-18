package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PlayerProgressRepository
import com.example.model.CategoryStat
import com.example.model.DailyChallengeClock
import com.example.model.GameSession
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class DashboardData(
    val profile: UserProfile,
    val categoryStats: Map<String, CategoryStat>,
    val recentSessions: List<GameSession>,
    val todayKey: String
) {
    val isDailyCompletedToday: Boolean
        get() = profile.lastDailyDate == todayKey
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class DashboardViewModel(
    private val repository: PlayerProgressRepository,
    private val currentUserId: String,
    private val initialDisplayName: String
) : ViewModel() {

    private val refreshTrigger = MutableStateFlow(0)

    init {
        viewModelScope.launch {
            repository.ensureUserProfileExists(currentUserId, initialDisplayName)
        }
    }

    val uiState: StateFlow<UiState<DashboardData>> = refreshTrigger
        .flatMapLatest {
            combine(
                repository.observeUserProfile(currentUserId),
                repository.observeCategoryStats(currentUserId),
                repository.observeRecentSessions(currentUserId)
            ) { profile, catStats, sessions ->
                val resolvedProfile = profile ?: UserProfile(
                    userId = currentUserId,
                    displayName = initialDisplayName.ifBlank { "AfriQuiz Player" }
                )
                DashboardData(
                    profile = resolvedProfile,
                    categoryStats = catStats.associateBy { it.categoryId },
                    recentSessions = sessions,
                    todayKey = DailyChallengeClock.todayKey()
                )
            }
        }
        .map<DashboardData, UiState<DashboardData>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing player dashboard", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Unable to sync your progress right now."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    fun retry() {
        viewModelScope.launch {
            repository.ensureUserProfileExists(currentUserId, initialDisplayName)
            refreshTrigger.value += 1
        }
    }

    private companion object {
        const val TAG = "DashboardVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
