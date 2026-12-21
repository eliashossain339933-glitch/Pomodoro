package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.CompletedSession
import com.example.model.DailyFocusPoint
import com.example.model.StatsSnapshot
import com.example.model.ThemeMode
import com.example.model.TimerSettings
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.pomodoroDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "pomodoro_preferences"
)

data class StoredPomodoroData(
    val settings: TimerSettings,
    val intention: String,
    val sessions: List<CompletedSession>,
)

class PomodoroPreferencesRepository(private val context: Context) {

    private object Keys {
        val FOCUS_MINUTES = intPreferencesKey("focus_minutes")
        val SHORT_BREAK_MINUTES = intPreferencesKey("short_break_minutes")
        val LONG_BREAK_MINUTES = intPreferencesKey("long_break_minutes")
        val ROUNDS_BEFORE_LONG = intPreferencesKey("rounds_before_long")
        val DAILY_GOAL = intPreferencesKey("daily_goal")
        val AUTO_START_BREAKS = booleanPreferencesKey("auto_start_breaks")
        val AUTO_START_FOCUS = booleanPreferencesKey("auto_start_focus")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val INTENTION = stringPreferencesKey("intention")
        val SESSIONS_JSON = stringPreferencesKey("sessions_json")
    }

    val storedDataFlow: Flow<StoredPomodoroData> = context.pomodoroDataStore.data.map { prefs ->
        val settings = TimerSettings(
            focusMinutes = (prefs[Keys.FOCUS_MINUTES] ?: 25).coerceIn(5, 90),
            shortBreakMinutes = (prefs[Keys.SHORT_BREAK_MINUTES] ?: 5).coerceIn(1, 30),
            longBreakMinutes = (prefs[Keys.LONG_BREAK_MINUTES] ?: 15).coerceIn(5, 60),
            roundsBeforeLongBreak = (prefs[Keys.ROUNDS_BEFORE_LONG] ?: 4).coerceIn(2, 8),
            dailyGoalSessions = (prefs[Keys.DAILY_GOAL] ?: 8).coerceIn(1, 16),
            autoStartBreaks = prefs[Keys.AUTO_START_BREAKS] ?: false,
            autoStartFocus = prefs[Keys.AUTO_START_FOCUS] ?: false,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: false,
            themeMode = ThemeMode.fromStorage(prefs[Keys.THEME_MODE]),
        )
        val intention = prefs[Keys.INTENTION] ?: ""
        val sessions = parseSessions(prefs[Keys.SESSIONS_JSON])
        StoredPomodoroData(settings = settings, intention = intention, sessions = sessions)
    }

    suspend fun saveSettings(settings: TimerSettings) {
        context.pomodoroDataStore.edit { prefs ->
            prefs[Keys.FOCUS_MINUTES] = settings.focusMinutes.coerceIn(5, 90)
            prefs[Keys.SHORT_BREAK_MINUTES] = settings.shortBreakMinutes.coerceIn(1, 30)
            prefs[Keys.LONG_BREAK_MINUTES] = settings.longBreakMinutes.coerceIn(5, 60)
            prefs[Keys.ROUNDS_BEFORE_LONG] = settings.roundsBeforeLongBreak.coerceIn(2, 8)
            prefs[Keys.DAILY_GOAL] = settings.dailyGoalSessions.coerceIn(1, 16)
            prefs[Keys.AUTO_START_BREAKS] = settings.autoStartBreaks
            prefs[Keys.AUTO_START_FOCUS] = settings.autoStartFocus
            prefs[Keys.KEEP_SCREEN_ON] = settings.keepScreenOn
            prefs[Keys.SOUND_ENABLED] = settings.soundEnabled
            prefs[Keys.VIBRATION_ENABLED] = settings.vibrationEnabled
            prefs[Keys.NOTIFICATIONS_ENABLED] = settings.notificationsEnabled
            prefs[Keys.THEME_MODE] = settings.themeMode.storageValue
        }
    }

    suspend fun saveIntention(intention: String) {
        context.pomodoroDataStore.edit { prefs ->
            prefs[Keys.INTENTION] = intention.take(60)
        }
    }

    suspend fun appendSession(session: CompletedSession) {
        context.pomodoroDataStore.edit { prefs ->
            val current = parseSessions(prefs[Keys.SESSIONS_JSON]).toMutableList()
            current.add(0, session)
            // Keep most recent 250 sessions to stay lightweight in DataStore
            val trimmed = if (current.size > 250) current.subList(0, 250) else current
            prefs[Keys.SESSIONS_JSON] = serializeSessions(trimmed)
        }
    }

    suspend fun clearSessions() {
        context.pomodoroDataStore.edit { prefs ->
            prefs[Keys.SESSIONS_JSON] = "[]"
        }
    }

    private fun parseSessions(raw: String?): List<CompletedSession> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val label = obj.optString("label")
                    val duration = obj.optInt("durationMinutes", 25)
                    val completedAt = obj.optLong("completedAtEpochMs", 0L)
                    val dayKey = obj.optString("dayKey")
                    if (id.isNotBlank() && completedAt > 0L && dayKey.isNotBlank()) {
                        add(
                            CompletedSession(
                                id = id,
                                label = label,
                                durationMinutes = duration,
                                completedAtEpochMs = completedAt,
                                dayKey = dayKey,
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun serializeSessions(sessions: List<CompletedSession>): String {
        val array = JSONArray()
        sessions.forEach { session ->
            val obj = JSONObject().apply {
                put("id", session.id)
                put("label", session.label)
                put("durationMinutes", session.durationMinutes)
                put("completedAtEpochMs", session.completedAtEpochMs)
                put("dayKey", session.dayKey)
            }
            array.put(obj)
        }
        return array.toString()
    }

    companion object {
        private fun dayKeyFormatter(): SimpleDateFormat =
            SimpleDateFormat("yyyy-MM-dd", Locale.US)

        private fun dayLabelFormatter(): SimpleDateFormat =
            SimpleDateFormat("EEE", Locale.getDefault())

        fun todayDayKey(nowEpochMs: Long = System.currentTimeMillis()): String =
            dayKeyFormatter().format(Date(nowEpochMs))

        fun buildStatsSnapshot(
            sessions: List<CompletedSession>,
            nowEpochMs: Long = System.currentTimeMillis(),
        ): StatsSnapshot {
            val keyFmt = dayKeyFormatter()
            val labelFmt = dayLabelFormatter()
            val todayKey = keyFmt.format(Date(nowEpochMs))

            val groupedByDay = sessions.groupBy { it.dayKey }
            val todayList = groupedByDay[todayKey].orEmpty()
                .sortedByDescending { it.completedAtEpochMs }

            val lastSevenDays = buildList {
                val cal = Calendar.getInstance().apply {
                    timeInMillis = nowEpochMs
                    add(Calendar.DAY_OF_YEAR, -6)
                }
                for (i in 0..6) {
                    val date = cal.time
                    val key = keyFmt.format(date)
                    val list = groupedByDay[key].orEmpty()
                    add(
                        DailyFocusPoint(
                            dayKey = key,
                            dayLabel = labelFmt.format(date).take(3),
                            totalMinutes = list.sumOf { it.durationMinutes },
                            sessionCount = list.size,
                            isToday = key == todayKey,
                        )
                    )
                    cal.add(Calendar.DAY_OF_YEAR, 1)
                }
            }

            // Compute consecutive day streak ending today (or yesterday if today has none yet)
            val activeDays = groupedByDay.keys
            val streakCal = Calendar.getInstance().apply { timeInMillis = nowEpochMs }
            if (!activeDays.contains(keyFmt.format(streakCal.time))) {
                streakCal.add(Calendar.DAY_OF_YEAR, -1)
            }
            var streak = 0
            while (activeDays.contains(keyFmt.format(streakCal.time))) {
                streak++
                streakCal.add(Calendar.DAY_OF_YEAR, -1)
            }

            return StatsSnapshot(
                todaySessions = todayList,
                todaySessionCount = todayList.size,
                todayFocusMinutes = todayList.sumOf { it.durationMinutes },
                currentStreakDays = streak,
                lastSevenDays = lastSevenDays,
            )
        }
    }
}
