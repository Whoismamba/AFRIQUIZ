package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOutUser
import com.example.data.PlayerProgressRepository
import com.example.model.GameMode
import com.example.model.TriviaCategory
import com.example.ui.DashboardViewModel
import com.example.ui.QuizViewModel
import com.example.ui.components.AccountDialog
import com.example.ui.components.ScoringRulesDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.screens.ResultsScreen
import com.example.ui.screens.ScoresScreen
import com.example.ui.theme.AfriQuizTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private const val ROUTE_DASHBOARD = "dashboard"
private const val ROUTE_QUIZ = "quiz"
private const val ROUTE_RESULTS = "results"

private enum class DashboardTab {
    HOME,
    SCORES
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AfriQuizTheme {
                AfriQuizAppRoot()
            }
        }
    }
}

@Composable
fun AfriQuizAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = { /* Interactive AuthScreen handles sign-in */ },
                scope = scope
            )
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        key(user.uid) {
            AuthenticatedAfriQuizApp(
                currentUserId = user.uid,
                displayName = user.displayName ?: "AfriQuiz Player",
                email = user.email,
                onSignOut = {
                    signOutUser(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = { currentUser = null }
                    )
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedAfriQuizApp(
    currentUserId: String,
    displayName: String,
    email: String?,
    onSignOut: () -> Unit
) {
    val navController = rememberNavController()

    val dashboardViewModel: DashboardViewModel = viewModel(
        key = "dash_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                DashboardViewModel(
                    repository = PlayerProgressRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = displayName
                )
            }
        }
    )

    val quizViewModel: QuizViewModel = viewModel(
        key = "quiz_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                QuizViewModel(
                    repository = PlayerProgressRepository(db),
                    currentUserId = currentUserId,
                    playerDisplayName = displayName
                )
            }
        }
    )

    val dashboardState by dashboardViewModel.uiState.collectAsStateWithLifecycle()
    val quizState by quizViewModel.state.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf(DashboardTab.HOME) }
    var showScoringRules by remember { mutableStateOf(false) }
    var showAccountDialog by remember { mutableStateOf(false) }

    if (showScoringRules) {
        ScoringRulesDialog(onDismiss = { showScoringRules = false })
    }

    if (showAccountDialog) {
        AccountDialog(
            displayName = displayName,
            email = email,
            onSignOut = {
                showAccountDialog = false
                onSignOut()
            },
            onDismiss = { showAccountDialog = false }
        )
    }

    fun launchRound(mode: GameMode, category: TriviaCategory?, previousBest: Long) {
        quizViewModel.startQuiz(
            mode = mode,
            category = category,
            previousBestScore = previousBest
        )
        navController.navigate(ROUTE_QUIZ) {
            launchSingleTop = true
        }
    }

    NavHost(
        navController = navController,
        startDestination = ROUTE_DASHBOARD
    ) {
        composable(ROUTE_DASHBOARD) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 600.dp

                if (useNavRail) {
                    Scaffold(
                        contentWindowInsets = WindowInsets.safeDrawing
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                NavigationRailItem(
                                    selected = selectedTab == DashboardTab.HOME,
                                    onClick = { selectedTab = DashboardTab.HOME },
                                    icon = {
                                        Icon(
                                            imageVector = if (selectedTab == DashboardTab.HOME) Icons.Filled.Home else Icons.Outlined.Home,
                                            contentDescription = stringResource(R.string.nav_home)
                                        )
                                    },
                                    label = { Text(stringResource(R.string.nav_home)) },
                                    modifier = Modifier.testTag("nav_home_tab")
                                )
                                NavigationRailItem(
                                    selected = selectedTab == DashboardTab.SCORES,
                                    onClick = { selectedTab = DashboardTab.SCORES },
                                    icon = {
                                        Icon(
                                            imageVector = if (selectedTab == DashboardTab.SCORES) Icons.Filled.EmojiEvents else Icons.Outlined.EmojiEvents,
                                            contentDescription = stringResource(R.string.nav_scores)
                                        )
                                    },
                                    label = { Text(stringResource(R.string.nav_scores)) },
                                    modifier = Modifier.testTag("nav_scores_tab")
                                )
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                DashboardTabContent(
                                    selectedTab = selectedTab,
                                    dashboardState = dashboardState,
                                    onQuickPlay = { prevBest -> launchRound(GameMode.QUICK_PLAY, null, prevBest) },
                                    onDailyChallenge = { prevBest -> launchRound(GameMode.DAILY_CHALLENGE, null, prevBest) },
                                    onSelectCategory = { cat, prevBest -> launchRound(GameMode.CATEGORY, cat, prevBest) },
                                    onOpenScoresTab = { selectedTab = DashboardTab.SCORES },
                                    onOpenScoringRules = { showScoringRules = true },
                                    onOpenAccount = { showAccountDialog = true },
                                    onRetrySync = { dashboardViewModel.retry() }
                                )
                            }
                        }
                    }
                } else {
                    Scaffold(
                        contentWindowInsets = WindowInsets.safeDrawing,
                        bottomBar = {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 4.dp
                            ) {
                                NavigationBarItem(
                                    selected = selectedTab == DashboardTab.HOME,
                                    onClick = { selectedTab = DashboardTab.HOME },
                                    icon = {
                                        Icon(
                                            imageVector = if (selectedTab == DashboardTab.HOME) Icons.Filled.Home else Icons.Outlined.Home,
                                            contentDescription = stringResource(R.string.nav_home)
                                        )
                                    },
                                    label = { Text(stringResource(R.string.nav_home)) },
                                    modifier = Modifier.testTag("nav_home_tab")
                                )
                                NavigationBarItem(
                                    selected = selectedTab == DashboardTab.SCORES,
                                    onClick = { selectedTab = DashboardTab.SCORES },
                                    icon = {
                                        Icon(
                                            imageVector = if (selectedTab == DashboardTab.SCORES) Icons.Filled.EmojiEvents else Icons.Outlined.EmojiEvents,
                                            contentDescription = stringResource(R.string.nav_scores)
                                        )
                                    },
                                    label = { Text(stringResource(R.string.nav_scores)) },
                                    modifier = Modifier.testTag("nav_scores_tab")
                                )
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            DashboardTabContent(
                                selectedTab = selectedTab,
                                dashboardState = dashboardState,
                                onQuickPlay = { prevBest -> launchRound(GameMode.QUICK_PLAY, null, prevBest) },
                                onDailyChallenge = { prevBest -> launchRound(GameMode.DAILY_CHALLENGE, null, prevBest) },
                                onSelectCategory = { cat, prevBest -> launchRound(GameMode.CATEGORY, cat, prevBest) },
                                onOpenScoresTab = { selectedTab = DashboardTab.SCORES },
                                onOpenScoringRules = { showScoringRules = true },
                                onOpenAccount = { showAccountDialog = true },
                                onRetrySync = { dashboardViewModel.retry() }
                            )
                        }
                    }
                }
            }
        }

        composable(ROUTE_QUIZ) {
            QuizScreen(
                state = quizState,
                onSelectOption = { idx -> quizViewModel.selectOption(idx) },
                onNextQuestion = { quizViewModel.advanceQuestion() },
                onQuizCompleted = {
                    navController.navigate(ROUTE_RESULTS) {
                        popUpTo(ROUTE_QUIZ) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onExitConfirmed = {
                    quizViewModel.abandonQuiz()
                    navController.popBackStack(ROUTE_DASHBOARD, inclusive = false)
                }
            )
        }

        composable(ROUTE_RESULTS) {
            ResultsScreen(
                state = quizState,
                onPlayAgain = {
                    quizViewModel.startQuiz(
                        mode = quizState.mode,
                        category = quizState.selectedCategory,
                        previousBestScore = maxOf(quizState.previousBestScore, quizState.score.toLong())
                    )
                    navController.navigate(ROUTE_QUIZ) {
                        popUpTo(ROUTE_RESULTS) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onBackHome = {
                    navController.popBackStack(ROUTE_DASHBOARD, inclusive = false)
                },
                onRetrySave = { quizViewModel.retrySave() }
            )
        }
    }
}

@Composable
private fun DashboardTabContent(
    selectedTab: DashboardTab,
    dashboardState: com.example.ui.UiState<com.example.ui.DashboardData>,
    onQuickPlay: (Long) -> Unit,
    onDailyChallenge: (Long) -> Unit,
    onSelectCategory: (TriviaCategory, Long) -> Unit,
    onOpenScoresTab: () -> Unit,
    onOpenScoringRules: () -> Unit,
    onOpenAccount: () -> Unit,
    onRetrySync: () -> Unit
) {
    when (selectedTab) {
        DashboardTab.HOME -> {
            HomeScreen(
                uiState = dashboardState,
                onQuickPlay = onQuickPlay,
                onDailyChallenge = onDailyChallenge,
                onSelectCategory = onSelectCategory,
                onOpenScoresTab = onOpenScoresTab,
                onOpenScoringRules = onOpenScoringRules,
                onOpenAccount = onOpenAccount,
                onRetrySync = onRetrySync
            )
        }
        DashboardTab.SCORES -> {
            ScoresScreen(
                uiState = dashboardState,
                onStartQuickPlay = onQuickPlay,
                onOpenAccount = onOpenAccount,
                onRetrySync = onRetrySync
            )
        }
    }
}
