package com.example.viewmodel

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.PomodoroPreferencesRepository
import com.example.feedback.PomodoroFeedbackManager
import com.example.model.CompletedSession
import com.example.model.PomodoroUiState
import com.example.model.ThemeMode
import com.example.model.TimerPhase
import com.example.model.TimerPreset
import com.example.model.TimerSettings
import java.util.UUID
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PomodoroViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = PomodoroPreferencesRepository(application.applicationContext)
    private val feedback = PomodoroFeedbackManager(application.applicationContext)

    private val _uiState = MutableStateFlow(PomodoroUiState())
    val uiState: StateFlow<PomodoroUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var tickerJob: Job? = null
    private var targetEndElapsedMs: Long = 0L

    init {
        viewModelScope.launch {
            val initial = repository.storedDataFlow.first()
            val focusMillis = initial.settings.durationMinutesFor(TimerPhase.FOCUS) * 60_000L
            _uiState.update {
                it.copy(
                    settings = initial.settings,
                    intention = initial.intention,
                    sessions = initial.sessions,
                    stats = PomodoroPreferencesRepository.buildStatsSnapshot(initial.sessions),
                    totalDurationMillis = focusMillis,
                    remainingMillis = focusMillis,
                    isHydrated = true,
                )
            }

            // Keep listening for subsequent DataStore updates
            repository.storedDataFlow.collect { stored ->
                _uiState.update { current ->
                    current.copy(
                        settings = stored.settings,
                        sessions = stored.sessions,
                        stats = PomodoroPreferencesRepository.buildStatsSnapshot(stored.sessions),
                    )
                }
            }
        }
    }

    fun toggleStartPause() {
        val current = _uiState.value
        feedback.performTapHaptic(current.settings.vibrationEnabled)
        if (current.isRunning) {
            pauseTimer()
        } else {
            startTimer()
        }
    }

    private fun startTimer() {
        val current = _uiState.value
        if (current.remainingMillis <= 0L) {
            val freshMillis = current.settings.durationMinutesFor(current.phase) * 60_000L
            _uiState.update {
                it.copy(totalDurationMillis = freshMillis, remainingMillis = freshMillis)
            }
        }
        val activeRemaining = _uiState.value.remainingMillis
        targetEndElapsedMs = SystemClock.elapsedRealtime() + activeRemaining
        _uiState.update { it.copy(isRunning = true, hasStartedCurrentPhase = true) }

        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            while (true) {
                val left = (targetEndElapsedMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                _uiState.update { it.copy(remainingMillis = left) }
                if (left <= 0L) {
                    onPhaseCompleted()
                    break
                }
                delay(100L)
            }
        }
    }

    private fun pauseTimer() {
        tickerJob?.cancel()
        tickerJob = null
        val left = (targetEndElapsedMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
        _uiState.update {
            it.copy(
                isRunning = false,
                remainingMillis = if (it.hasStartedCurrentPhase) left else it.remainingMillis,
            )
        }
    }

    fun resetCurrentPhase() {
        val current = _uiState.value
        feedback.performTapHaptic(current.settings.vibrationEnabled)
        tickerJob?.cancel()
        tickerJob = null
        val resetMillis = current.settings.durationMinutesFor(current.phase) * 60_000L
        _uiState.update {
            it.copy(
                isRunning = false,
                hasStartedCurrentPhase = false,
                totalDurationMillis = resetMillis,
                remainingMillis = resetMillis,
            )
        }
    }

    fun selectPhase(phase: TimerPhase) {
        val current = _uiState.value
        if (current.phase == phase) return
        feedback.performTapHaptic(current.settings.vibrationEnabled)
        tickerJob?.cancel()
        tickerJob = null
        val durationMillis = current.settings.durationMinutesFor(phase) * 60_000L
        _uiState.update {
            it.copy(
                phase = phase,
                isRunning = false,
                hasStartedCurrentPhase = false,
                totalDurationMillis = durationMillis,
                remainingMillis = durationMillis,
            )
        }
    }

    fun skipToNextPhase() {
        val current = _uiState.value
        feedback.performTapHaptic(current.settings.vibrationEnabled)
        tickerJob?.cancel()
        tickerJob = null
        val (nextPhase, nextRound) = computeNextPhaseAndRound(
            currentPhase = current.phase,
            currentRound = current.currentRound,
            roundsBeforeLongBreak = current.settings.roundsBeforeLongBreak,
        )
        val durationMillis = current.settings.durationMinutesFor(nextPhase) * 60_000L
        _uiState.update {
            it.copy(
                phase = nextPhase,
                currentRound = nextRound,
                isRunning = false,
                hasStartedCurrentPhase = false,
                totalDurationMillis = durationMillis,
                remainingMillis = durationMillis,
            )
        }
    }

    fun adjustRemainingMinutes(deltaMinutes: Int) {
        val current = _uiState.value
        feedback.performTapHaptic(current.settings.vibrationEnabled)
        val deltaMillis = deltaMinutes * 60_000L
        val minMillis = 60_000L
        val maxMillis = 120 * 60_000L
        val newRemaining = (current.remainingMillis + deltaMillis).coerceIn(minMillis, maxMillis)
        val newTotal = if (!current.hasStartedCurrentPhase || newRemaining > current.totalDurationMillis) {
            newRemaining
        } else {
            current.totalDurationMillis
        }
        if (current.isRunning) {
            targetEndElapsedMs = SystemClock.elapsedRealtime() + newRemaining
        }
        _uiState.update {
            it.copy(
                remainingMillis = newRemaining,
                totalDurationMillis = newTotal,
            )
        }
    }

    private fun onPhaseCompleted() {
        tickerJob?.cancel()
        tickerJob = null
        val current = _uiState.value
        val completedPhase = current.phase
        val settings = current.settings
        val app = getApplication<Application>()

        feedback.performCompletionHaptic(settings.vibrationEnabled)
        viewModelScope.launch {
            feedback.playCompletionChime(
                enabled = settings.soundEnabled,
                isFocusComplete = completedPhase == TimerPhase.FOCUS,
            )
        }
        feedback.showCompletionNotification(
            enabled = settings.notificationsEnabled,
            completedPhase = completedPhase,
            label = current.intention,
        )

        if (completedPhase == TimerPhase.FOCUS) {
            val completedMinutes = ((current.totalDurationMillis + 30_000L) / 60_000L)
                .toInt()
                .coerceAtLeast(1)
            val session = CompletedSession(
                id = UUID.randomUUID().toString(),
                label = current.intention.ifBlank {
                    app.getString(R.string.intention_default_label)
                },
                durationMinutes = completedMinutes,
                completedAtEpochMs = System.currentTimeMillis(),
                dayKey = PomodoroPreferencesRepository.todayDayKey(),
            )
            viewModelScope.launch {
                repository.appendSession(session)
            }
        }

        val (nextPhase, nextRound) = computeNextPhaseAndRound(
            currentPhase = completedPhase,
            currentRound = current.currentRound,
            roundsBeforeLongBreak = settings.roundsBeforeLongBreak,
        )
        val nextDurationMillis = settings.durationMinutesFor(nextPhase) * 60_000L
        val autoStart = when (nextPhase) {
            TimerPhase.FOCUS -> settings.autoStartFocus
            TimerPhase.SHORT_BREAK, TimerPhase.LONG_BREAK -> settings.autoStartBreaks
        }

        val completionMessage = when {
            completedPhase == TimerPhase.FOCUS && nextPhase == TimerPhase.LONG_BREAK ->
                app.getString(R.string.complete_focus_long_break)
            completedPhase == TimerPhase.FOCUS ->
                app.getString(R.string.complete_focus_message)
            else ->
                app.getString(R.string.complete_break_message)
        }
        _messages.tryEmit(completionMessage)

        _uiState.update {
            it.copy(
                phase = nextPhase,
                currentRound = nextRound,
                isRunning = false,
                hasStartedCurrentPhase = false,
                totalDurationMillis = nextDurationMillis,
                remainingMillis = nextDurationMillis,
                completionPulseCount = it.completionPulseCount + 1,
            )
        }

        if (autoStart) {
            startTimer()
        }
    }

    private fun computeNextPhaseAndRound(
        currentPhase: TimerPhase,
        currentRound: Int,
        roundsBeforeLongBreak: Int,
    ): Pair<TimerPhase, Int> {
        val totalRounds = roundsBeforeLongBreak.coerceAtLeast(2)
        return when (currentPhase) {
            TimerPhase.FOCUS -> {
                if (currentRound >= totalRounds) {
                    TimerPhase.LONG_BREAK to totalRounds
                } else {
                    TimerPhase.SHORT_BREAK to currentRound
                }
            }
            TimerPhase.SHORT_BREAK -> {
                TimerPhase.FOCUS to (currentRound + 1).coerceAtMost(totalRounds)
            }
            TimerPhase.LONG_BREAK -> {
                TimerPhase.FOCUS to 1
            }
        }
    }

    fun updateIntention(newIntention: String) {
        val sanitized = newIntention.trim().take(60)
        _uiState.update { it.copy(intention = sanitized) }
        viewModelScope.launch {
            repository.saveIntention(sanitized)
        }
    }

    fun applyPreset(preset: TimerPreset) {
        val current = _uiState.value
        feedback.performTapHaptic(current.settings.vibrationEnabled)
        val updated = current.settings.copy(
            focusMinutes = preset.focusMinutes,
            shortBreakMinutes = preset.shortBreakMinutes,
            longBreakMinutes = preset.longBreakMinutes,
            roundsBeforeLongBreak = preset.roundsBeforeLongBreak,
        )
        persistAndSyncSettings(updated, syncTimerIfIdle = true)
    }

    fun updateFocusMinutes(minutes: Int) = updateSetting {
        it.copy(focusMinutes = minutes.coerceIn(5, 90))
    }

    fun updateShortBreakMinutes(minutes: Int) = updateSetting {
        it.copy(shortBreakMinutes = minutes.coerceIn(1, 30))
    }

    fun updateLongBreakMinutes(minutes: Int) = updateSetting {
        it.copy(longBreakMinutes = minutes.coerceIn(5, 60))
    }

    fun updateRoundsBeforeLongBreak(rounds: Int) = updateSetting {
        it.copy(roundsBeforeLongBreak = rounds.coerceIn(2, 8))
    }

    fun updateDailyGoal(sessions: Int) = updateSetting(syncTimerIfIdle = false) {
        it.copy(dailyGoalSessions = sessions.coerceIn(1, 16))
    }

    fun setAutoStartBreaks(enabled: Boolean) = updateSetting(syncTimerIfIdle = false) {
        it.copy(autoStartBreaks = enabled)
    }

    fun setAutoStartFocus(enabled: Boolean) = updateSetting(syncTimerIfIdle = false) {
        it.copy(autoStartFocus = enabled)
    }

    fun setKeepScreenOn(enabled: Boolean) = updateSetting(syncTimerIfIdle = false) {
        it.copy(keepScreenOn = enabled)
    }

    fun setSoundEnabled(enabled: Boolean) {
        updateSetting(syncTimerIfIdle = false) { it.copy(soundEnabled = enabled) }
        if (enabled) {
            viewModelScope.launch {
                feedback.playCompletionChime(enabled = true, isFocusComplete = true)
            }
        }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        updateSetting(syncTimerIfIdle = false) { it.copy(vibrationEnabled = enabled) }
        if (enabled) feedback.performTapHaptic(true)
    }

    fun setNotificationsEnabled(enabled: Boolean) = updateSetting(syncTimerIfIdle = false) {
        it.copy(notificationsEnabled = enabled)
    }

    fun setThemeMode(mode: ThemeMode) = updateSetting(syncTimerIfIdle = false) {
        it.copy(themeMode = mode)
    }

    fun clearHistory() {
        val current = _uiState.value
        feedback.performTapHaptic(current.settings.vibrationEnabled)
        viewModelScope.launch {
            repository.clearSessions()
        }
    }

    fun postMessage(message: String) {
        _messages.tryEmit(message)
    }

    private fun updateSetting(
        syncTimerIfIdle: Boolean = true,
        transform: (TimerSettings) -> TimerSettings,
    ) {
        val updated = transform(_uiState.value.settings)
        persistAndSyncSettings(updated, syncTimerIfIdle = syncTimerIfIdle)
    }

    private fun persistAndSyncSettings(updated: TimerSettings, syncTimerIfIdle: Boolean) {
        _uiState.update { current ->
            val shouldSync = syncTimerIfIdle && !current.isRunning && !current.hasStartedCurrentPhase
            val newDuration = updated.durationMinutesFor(current.phase) * 60_000L
            current.copy(
                settings = updated,
                currentRound = current.currentRound.coerceIn(1, updated.roundsBeforeLongBreak),
                totalDurationMillis = if (shouldSync) newDuration else current.totalDurationMillis,
                remainingMillis = if (shouldSync) newDuration else current.remainingMillis,
            )
        }
        viewModelScope.launch {
            repository.saveSettings(updated)
        }
    }

    override fun onCleared() {
        tickerJob?.cancel()
        super.onCleared()
    }
}
