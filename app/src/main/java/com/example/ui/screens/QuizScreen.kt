package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.QuizEngine
import com.example.model.GameMode
import com.example.ui.QuizSessionUiState
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.CorrectGreenBg
import com.example.ui.theme.CorrectGreenBgDark
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StreakAmber
import com.example.ui.theme.WrongRed
import com.example.ui.theme.WrongRedBg
import com.example.ui.theme.WrongRedBgDark

@Composable
fun QuizScreen(
    state: QuizSessionUiState,
    onSelectOption: (Int) -> Unit,
    onNextQuestion: () -> Unit,
    onQuizCompleted: () -> Unit,
    onExitConfirmed: () -> Unit
) {
    var showExitConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(state.isCompleted) {
        if (state.isCompleted) {
            onQuizCompleted()
        }
    }

    BackHandler {
        showExitConfirm = true
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text("Leave Round?") },
            text = { Text("Your current round progress and points won't be saved if you exit now.") },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) {
                    Text("Keep Playing")
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitConfirm = false
                        onExitConfirmed()
                    },
                    modifier = Modifier.testTag("confirm_exit_quiz_button")
                ) {
                    Text("Exit", color = MaterialTheme.colorScheme.error)
                }
            }
        )
    }

    val question = state.currentQuestion ?: return
    val isDark = isSystemInDarkTheme()
    val optionLabels = listOf("A", "B", "C", "D")

    val timerFraction by animateFloatAsState(
        targetValue = state.timeLeftSec.toFloat() / QuizEngine.QUESTION_TIME_SEC.toFloat(),
        animationSpec = spring(),
        label = "timerFraction"
    )
    val timerColor by animateColorAsState(
        targetValue = when {
            state.timeLeftSec <= 5 -> WrongRed
            state.timeLeftSec <= 10 -> StreakAmber
            else -> MaterialTheme.colorScheme.tertiary
        },
        label = "timerColor"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top HUD: Exit, Question counter, Score, Streak
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { showExitConfirm = true },
                    modifier = Modifier.testTag("exit_quiz_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Exit quiz",
                        modifier = Modifier.size(24.dp)
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.large
                ) {
                    Text(
                        text = "${state.currentIndex + 1} / ${state.totalQuestions}",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (state.currentStreak >= 2) {
                        Surface(
                            color = StreakAmber.copy(alpha = 0.16f),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocalFireDepartment,
                                    contentDescription = "Streak",
                                    tint = StreakAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "${state.currentStreak}x",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = StreakAmber
                                )
                            }
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.large
                    ) {
                        Text(
                            text = "${state.score} pts",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Countdown Timer Bar + Digital Clock
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = question.category.accentColor.copy(alpha = 0.14f),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = if (state.mode == GameMode.DAILY_CHALLENGE) {
                                "Daily • ${question.category.shortTitle}"
                            } else {
                                question.category.title
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = question.category.accentColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Timer,
                            contentDescription = "Time remaining",
                            tint = timerColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${state.timeLeftSec}s",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = timerColor,
                            modifier = Modifier.testTag("quiz_timer_text")
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { timerFraction.coerceIn(0f, 1f) },
                    color = timerColor,
                    trackColor = timerColor.copy(alpha = 0.18f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                )
            }

            // Question Prompt Card
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                shadowElevation = 2.dp,
                shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = question.prompt,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Four Answer Options
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                question.options.forEachIndexed { index, optionText ->
                    val isSelected = state.selectedOptionIndex == index
                    val isCorrectOption = index == question.correctIndex

                    val containerColor = when {
                        !state.isRevealed -> MaterialTheme.colorScheme.surface
                        isCorrectOption -> if (isDark) CorrectGreenBgDark else CorrectGreenBg
                        isSelected && !isCorrectOption -> if (isDark) WrongRedBgDark else WrongRedBg
                        else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                    }
                    val borderColor = when {
                        !state.isRevealed -> MaterialTheme.colorScheme.outlineVariant
                        isCorrectOption -> CorrectGreen
                        isSelected && !isCorrectOption -> WrongRed
                        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    }
                    val badgeBg = when {
                        !state.isRevealed -> MaterialTheme.colorScheme.surfaceVariant
                        isCorrectOption -> CorrectGreen
                        isSelected && !isCorrectOption -> WrongRed
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                    val badgeContent = when {
                        !state.isRevealed -> MaterialTheme.colorScheme.onSurfaceVariant
                        isCorrectOption || isSelected -> Color.White
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    Surface(
                        onClick = { if (!state.isRevealed) onSelectOption(index) },
                        enabled = !state.isRevealed,
                        color = containerColor,
                        border = BorderStroke(
                            width = if (state.isRevealed && (isCorrectOption || isSelected)) 2.dp else 1.dp,
                            color = borderColor
                        ),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 58.dp)
                            .testTag("answer_option_$index")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(badgeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = optionLabels.getOrElse(index) { "${index + 1}" },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = badgeContent
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = optionText,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (state.isRevealed) {
                                Spacer(modifier = Modifier.width(8.dp))
                                if (isCorrectOption) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Correct answer",
                                        tint = CorrectGreen,
                                        modifier = Modifier.size(22.dp)
                                    )
                                } else if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.Cancel,
                                        contentDescription = "Incorrect answer",
                                        tint = WrongRed,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Reveal Feedback & Explanation + Next CTA
            AnimatedVisibility(
                visible = state.isRevealed,
                enter = fadeIn() + slideInVertically { it / 4 }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val isRight = state.selectedOptionIndex == question.correctIndex
                    val breakdown = state.lastBreakdown

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = when {
                                        state.timedOut -> "Time's Up!"
                                        isRight -> "Correct! +${breakdown?.total ?: 0} pts"
                                        else -> "Not quite!"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isRight) CorrectGreen else WrongRed
                                )
                                if (isRight && breakdown != null) {
                                    Text(
                                        text = buildString {
                                            append("+${breakdown.basePoints}")
                                            if (breakdown.timeBonus > 0) append(" • +${breakdown.timeBonus} speed")
                                            if (breakdown.streakBonus > 0) append(" • +${breakdown.streakBonus} streak")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = question.explanation,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    val isLast = state.currentIndex + 1 >= state.totalQuestions
                    Button(
                        onClick = onNextQuestion,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .testTag("next_question_button"),
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text(
                            text = if (isLast) {
                                stringResource(R.string.see_results)
                            } else {
                                stringResource(R.string.next_question)
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
