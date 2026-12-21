package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.AppDestination
import com.example.model.ThemeMode
import com.example.ui.components.rememberAnimatedPhasePalette
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.screens.TimerScreen
import com.example.ui.theme.PomodoroTheme
import com.example.ui.theme.PomodoroThemeExtras
import com.example.viewmodel.PomodoroViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: PomodoroViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            val darkTheme = when (uiState.settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            // Keep screen awake cleanly when enabled and timer is actively running
            val shouldKeepScreenOn = uiState.settings.keepScreenOn && uiState.isRunning
            DisposableEffect(shouldKeepScreenOn) {
                if (shouldKeepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                onDispose {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            PomodoroTheme(darkTheme = darkTheme) {
                PomodoroAppShell(viewModel = viewModel, uiState = uiState)
            }
        }
    }
}

@Composable
private fun PomodoroAppShell(
    viewModel: PomodoroViewModel,
    uiState: com.example.model.PomodoroUiState,
) {
    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.TIMER) }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val phasePalette = rememberAnimatedPhasePalette(uiState.phase)
    val extended = PomodoroThemeExtras.colors

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Back press on secondary tabs returns cleanly to the Timer screen
    BackHandler(enabled = currentDestination != AppDestination.TIMER) {
        currentDestination = AppDestination.TIMER
    }

    val navItems = listOf(
        Triple(AppDestination.TIMER, R.string.nav_timer, Icons.Rounded.Timer to Icons.Outlined.Timer),
        Triple(AppDestination.STATS, R.string.nav_stats, Icons.Rounded.BarChart to Icons.Outlined.BarChart),
        Triple(AppDestination.SETTINGS, R.string.nav_settings, Icons.Rounded.Settings to Icons.Outlined.Settings),
    )

    val subtleAmbientBackground = Brush.verticalGradient(
        colors = listOf(
            phasePalette.accent.copy(alpha = if (extended.isDark) 0.08f else 0.055f),
            MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.background,
        ),
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(subtleAmbientBackground),
    ) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = extended.cardElevated.copy(alpha = 0.94f),
                        tonalElevation = 0.dp,
                    ) {
                        navItems.forEach { (destination, labelRes, icons) ->
                            val selected = currentDestination == destination
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentDestination = destination },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = stringResource(labelRes),
                                    )
                                },
                                label = { Text(stringResource(labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = phasePalette.accent,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    indicatorColor = phasePalette.container,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("nav_${destination.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = extended.cardElevated.copy(alpha = 0.92f),
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets(0, 0, 0, 0)),
                    ) {
                        navItems.forEach { (destination, labelRes, icons) ->
                            val selected = currentDestination == destination
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentDestination = destination },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = stringResource(labelRes),
                                    )
                                },
                                label = { Text(stringResource(labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = phasePalette.accent,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    indicatorColor = phasePalette.container,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("rail_${destination.route}"),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    AnimatedContent(
                        targetState = currentDestination,
                        transitionSpec = {
                            fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                        },
                        label = "screenTransition",
                    ) { destination ->
                        when (destination) {
                            AppDestination.TIMER -> TimerScreen(
                                uiState = uiState,
                                onToggleStartPause = viewModel::toggleStartPause,
                                onReset = viewModel::resetCurrentPhase,
                                onSelectPhase = viewModel::selectPhase,
                                onSkipPhase = viewModel::skipToNextPhase,
                                onAdjustMinutes = viewModel::adjustRemainingMinutes,
                                onUpdateIntention = viewModel::updateIntention,
                            )
                            AppDestination.STATS -> StatsScreen(
                                stats = uiState.stats,
                                dailyGoal = uiState.settings.dailyGoalSessions,
                                hasAnySessions = uiState.sessions.isNotEmpty(),
                                onClearHistory = viewModel::clearHistory,
                                onNavigateToTimer = { currentDestination = AppDestination.TIMER },
                            )
                            AppDestination.SETTINGS -> SettingsScreen(
                                settings = uiState.settings,
                                onApplyPreset = viewModel::applyPreset,
                                onFocusMinutesChange = viewModel::updateFocusMinutes,
                                onShortBreakMinutesChange = viewModel::updateShortBreakMinutes,
                                onLongBreakMinutesChange = viewModel::updateLongBreakMinutes,
                                onRoundsChange = viewModel::updateRoundsBeforeLongBreak,
                                onDailyGoalChange = viewModel::updateDailyGoal,
                                onAutoStartBreaksChange = viewModel::setAutoStartBreaks,
                                onAutoStartFocusChange = viewModel::setAutoStartFocus,
                                onKeepScreenOnChange = viewModel::setKeepScreenOn,
                                onSoundEnabledChange = viewModel::setSoundEnabled,
                                onVibrationEnabledChange = viewModel::setVibrationEnabled,
                                onNotificationsEnabledChange = viewModel::setNotificationsEnabled,
                                onThemeModeChange = viewModel::setThemeMode,
                                onNotificationPermissionDenied = {
                                    viewModel.postMessage(
                                        context.getString(R.string.notification_permission_denied)
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
