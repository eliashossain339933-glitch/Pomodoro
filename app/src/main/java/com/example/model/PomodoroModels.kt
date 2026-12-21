package com.example.model

enum class AppDestination(val route: String) {
    TIMER("timer"),
    STATS("stats"),
    SETTINGS("settings"),
}

enum class TimerPhase {
    FOCUS,
    SHORT_BREAK,
    LONG_BREAK,
}

enum class ThemeMode(val storageValue: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromStorage(value: String?): ThemeMode =
            entries.firstOrNull { it.storageValue == value } ?: SYSTEM
    }
}

enum class TimerPreset(
    val focusMinutes: Int,
    val shortBreakMinutes: Int,
    val longBreakMinutes: Int,
    val roundsBeforeLongBreak: Int,
) {
    CLASSIC(25, 5, 15, 4),
    DEEP_WORK(50, 10, 20, 4),
    SPRINT(15, 3, 10, 4),
}

data class TimerSettings(
    val focusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val roundsBeforeLongBreak: Int = 4,
    val dailyGoalSessions: Int = 8,
    val autoStartBreaks: Boolean = false,
    val autoStartFocus: Boolean = false,
    val keepScreenOn: Boolean = true,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val notificationsEnabled: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
) {
    fun durationMinutesFor(phase: TimerPhase): Int = when (phase) {
        TimerPhase.FOCUS -> focusMinutes
        TimerPhase.SHORT_BREAK -> shortBreakMinutes
        TimerPhase.LONG_BREAK -> longBreakMinutes
    }

    fun matchingPreset(): TimerPreset? = TimerPreset.entries.firstOrNull {
        it.focusMinutes == focusMinutes &&
            it.shortBreakMinutes == shortBreakMinutes &&
            it.longBreakMinutes == longBreakMinutes &&
            it.roundsBeforeLongBreak == roundsBeforeLongBreak
    }
}

data class CompletedSession(
    val id: String,
    val label: String,
    val durationMinutes: Int,
    val completedAtEpochMs: Long,
    val dayKey: String,
)

data class DailyFocusPoint(
    val dayKey: String,
    val dayLabel: String,
    val totalMinutes: Int,
    val sessionCount: Int,
    val isToday: Boolean,
)

data class StatsSnapshot(
    val todaySessions: List<CompletedSession> = emptyList(),
    val todaySessionCount: Int = 0,
    val todayFocusMinutes: Int = 0,
    val currentStreakDays: Int = 0,
    val lastSevenDays: List<DailyFocusPoint> = emptyList(),
)

data class PomodoroUiState(
    val phase: TimerPhase = TimerPhase.FOCUS,
    val currentRound: Int = 1,
    val isRunning: Boolean = false,
    val hasStartedCurrentPhase: Boolean = false,
    val totalDurationMillis: Long = 25 * 60_000L,
    val remainingMillis: Long = 25 * 60_000L,
    val intention: String = "",
    val settings: TimerSettings = TimerSettings(),
    val sessions: List<CompletedSession> = emptyList(),
    val stats: StatsSnapshot = StatsSnapshot(),
    val completionPulseCount: Int = 0,
    val isHydrated: Boolean = false,
) {
    val progress: Float
        get() = if (totalDurationMillis <= 0L) 0f
        else (1f - (remainingMillis.toFloat() / totalDurationMillis.toFloat())).coerceIn(0f, 1f)

    val displaySecondsTotal: Long
        get() = ((remainingMillis + 999L) / 1000L).coerceAtLeast(0L)

    val formattedTime: String
        get() {
            val totalSecs = displaySecondsTotal
            val mins = totalSecs / 60L
            val secs = totalSecs % 60L
            return "%02d:%02d".format(mins, secs)
        }

    val completedRoundsInCycle: Int
        get() {
            val totalRounds = settings.roundsBeforeLongBreak.coerceAtLeast(1)
            return when (phase) {
                TimerPhase.FOCUS -> (currentRound - 1).coerceIn(0, totalRounds)
                TimerPhase.SHORT_BREAK -> currentRound.coerceIn(0, totalRounds)
                TimerPhase.LONG_BREAK -> totalRounds
            }
        }
}
