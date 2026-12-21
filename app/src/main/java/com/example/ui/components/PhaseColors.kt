package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import com.example.model.TimerPhase
import com.example.ui.theme.PomodoroThemeExtras

@Immutable
data class ActivePhasePalette(
    val accent: Color,
    val container: Color,
    val onContainer: Color,
)

@Composable
fun rememberAnimatedPhasePalette(phase: TimerPhase): ActivePhasePalette {
    val extended = PomodoroThemeExtras.colors
    val targetAccent = when (phase) {
        TimerPhase.FOCUS -> extended.focusAccent
        TimerPhase.SHORT_BREAK -> extended.shortBreakAccent
        TimerPhase.LONG_BREAK -> extended.longBreakAccent
    }
    val targetContainer = when (phase) {
        TimerPhase.FOCUS -> extended.focusContainer
        TimerPhase.SHORT_BREAK -> extended.shortBreakContainer
        TimerPhase.LONG_BREAK -> extended.longBreakContainer
    }
    val targetOnContainer = when (phase) {
        TimerPhase.FOCUS -> extended.focusOnContainer
        TimerPhase.SHORT_BREAK -> extended.shortBreakOnContainer
        TimerPhase.LONG_BREAK -> extended.longBreakOnContainer
    }

    val accent by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = 320),
        label = "phaseAccent",
    )
    val container by animateColorAsState(
        targetValue = targetContainer,
        animationSpec = tween(durationMillis = 320),
        label = "phaseContainer",
    )
    val onContainer by animateColorAsState(
        targetValue = targetOnContainer,
        animationSpec = tween(durationMillis = 320),
        label = "phaseOnContainer",
    )

    return ActivePhasePalette(
        accent = accent,
        container = container,
        onContainer = onContainer,
    )
}
