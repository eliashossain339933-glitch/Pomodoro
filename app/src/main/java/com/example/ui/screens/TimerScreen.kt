package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.PomodoroUiState
import com.example.model.TimerPhase
import com.example.ui.components.ActivePhasePalette
import com.example.ui.components.ChronometerDial
import com.example.ui.components.rememberAnimatedPhasePalette
import com.example.ui.theme.PomodoroThemeExtras

@Composable
fun TimerScreen(
    uiState: PomodoroUiState,
    onToggleStartPause: () -> Unit,
    onReset: () -> Unit,
    onSelectPhase: (TimerPhase) -> Unit,
    onSkipPhase: () -> Unit,
    onAdjustMinutes: (Int) -> Unit,
    onUpdateIntention: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val phasePalette = rememberAnimatedPhasePalette(uiState.phase)
    var showIntentionDialog by rememberSaveable { mutableStateOf(false) }

    val statusLabel = when {
        uiState.isRunning && uiState.phase == TimerPhase.FOCUS ->
            stringResource(R.string.status_focusing)
        uiState.isRunning ->
            stringResource(R.string.status_break)
        uiState.hasStartedCurrentPhase ->
            stringResource(R.string.status_paused)
        else ->
            stringResource(R.string.status_ready)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
    ) {
        val isWide = maxWidth >= 600.dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(32.dp),
            ) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    ChronometerDial(
                        formattedTime = uiState.formattedTime,
                        progress = uiState.progress,
                        statusLabel = statusLabel,
                        currentRound = uiState.currentRound,
                        totalRounds = uiState.settings.roundsBeforeLongBreak,
                        completedRounds = uiState.completedRoundsInCycle,
                        isRunning = uiState.isRunning,
                        phasePalette = phasePalette,
                        modifier = Modifier.widthIn(max = 360.dp),
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    TimerHeader(
                        todayCount = uiState.stats.todaySessionCount,
                        dailyGoal = uiState.settings.dailyGoalSessions,
                        phasePalette = phasePalette,
                    )
                    IntentionPill(
                        intention = uiState.intention,
                        phasePalette = phasePalette,
                        onClick = { showIntentionDialog = true },
                        onClear = { onUpdateIntention("") },
                    )
                    PhaseSegmentedSwitcher(
                        selectedPhase = uiState.phase,
                        phasePalette = phasePalette,
                        onSelectPhase = onSelectPhase,
                    )
                    QuickAdjustRow(
                        onAdjustMinutes = onAdjustMinutes,
                    )
                    PrimaryControlsRow(
                        isRunning = uiState.isRunning,
                        phasePalette = phasePalette,
                        onReset = onReset,
                        onToggleStartPause = onToggleStartPause,
                        onSkipPhase = onSkipPhase,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 12.dp, bottom = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                TimerHeader(
                    todayCount = uiState.stats.todaySessionCount,
                    dailyGoal = uiState.settings.dailyGoalSessions,
                    phasePalette = phasePalette,
                )

                Spacer(modifier = Modifier.height(14.dp))

                IntentionPill(
                    intention = uiState.intention,
                    phasePalette = phasePalette,
                    onClick = { showIntentionDialog = true },
                    onClear = { onUpdateIntention("") },
                )

                Spacer(modifier = Modifier.height(18.dp))

                PhaseSegmentedSwitcher(
                    selectedPhase = uiState.phase,
                    phasePalette = phasePalette,
                    onSelectPhase = onSelectPhase,
                )

                Spacer(modifier = Modifier.height(22.dp))

                ChronometerDial(
                    formattedTime = uiState.formattedTime,
                    progress = uiState.progress,
                    statusLabel = statusLabel,
                    currentRound = uiState.currentRound,
                    totalRounds = uiState.settings.roundsBeforeLongBreak,
                    completedRounds = uiState.completedRoundsInCycle,
                    isRunning = uiState.isRunning,
                    phasePalette = phasePalette,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 316.dp),
                )

                Spacer(modifier = Modifier.height(18.dp))

                QuickAdjustRow(
                    onAdjustMinutes = onAdjustMinutes,
                )

                Spacer(modifier = Modifier.height(20.dp))

                PrimaryControlsRow(
                    isRunning = uiState.isRunning,
                    phasePalette = phasePalette,
                    onReset = onReset,
                    onToggleStartPause = onToggleStartPause,
                    onSkipPhase = onSkipPhase,
                )
            }
        }
    }

    if (showIntentionDialog) {
        IntentionEditDialog(
            initialText = uiState.intention,
            phasePalette = phasePalette,
            onDismiss = { showIntentionDialog = false },
            onSave = {
                onUpdateIntention(it)
                showIntentionDialog = false
            },
        )
    }
}

@Composable
private fun TimerHeader(
    todayCount: Int,
    dailyGoal: Int,
    phasePalette: ActivePhasePalette,
) {
    val extended = PomodoroThemeExtras.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(phasePalette.accent),
            )
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        Surface(
            color = extended.cardElevated,
            shape = CircleShape,
            border = BorderStroke(1.dp, extended.hairline),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Whatshot,
                    contentDescription = null,
                    tint = phasePalette.accent,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "$todayCount / $dailyGoal",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun IntentionPill(
    intention: String,
    phasePalette: ActivePhasePalette,
    onClick: () -> Unit,
    onClear: () -> Unit,
) {
    val extended = PomodoroThemeExtras.colors
    val hasIntention = intention.isNotBlank()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 420.dp)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("intention_pill"),
        color = extended.cardElevated,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (hasIntention) phasePalette.accent.copy(alpha = 0.35f) else extended.hairline,
        ),
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = if (hasIntention) 4.dp else 14.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (hasIntention) Icons.Rounded.Edit else Icons.Rounded.Spa,
                contentDescription = stringResource(R.string.cd_edit_intention),
                tint = if (hasIntention) phasePalette.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = if (hasIntention) intention else stringResource(R.string.intention_placeholder),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (hasIntention) FontWeight.SemiBold else FontWeight.Normal,
                ),
                color = if (hasIntention) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 10.dp),
            )
            if (hasIntention) {
                IconButton(
                    onClick = onClear,
                    modifier = Modifier.testTag("clear_intention_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_clear_intention),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PhaseSegmentedSwitcher(
    selectedPhase: TimerPhase,
    phasePalette: ActivePhasePalette,
    onSelectPhase: (TimerPhase) -> Unit,
) {
    val extended = PomodoroThemeExtras.colors
    val phases = listOf(
        TimerPhase.FOCUS to stringResource(R.string.phase_focus),
        TimerPhase.SHORT_BREAK to stringResource(R.string.phase_short_break),
        TimerPhase.LONG_BREAK to stringResource(R.string.phase_long_break),
    )

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = CircleShape,
        border = BorderStroke(1.dp, extended.hairline),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 420.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            phases.forEach { (phase, label) ->
                val isSelected = phase == selectedPhase
                val bgColor = if (isSelected) phasePalette.accent else Color.Transparent
                val textColor = if (isSelected) {
                    if (extended.isDark) Color(0xFF1E1B18) else Color.White
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(bgColor)
                        .clickable { onSelectPhase(phase) }
                        .padding(vertical = 10.dp, horizontal = 6.dp)
                        .testTag("phase_tab_${phase.name.lowercase()}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickAdjustRow(
    onAdjustMinutes: (Int) -> Unit,
) {
    val extended = PomodoroThemeExtras.colors
    val items = listOf(
        -5 to stringResource(R.string.adjust_minus_five),
        -1 to stringResource(R.string.adjust_minus_one),
        1 to stringResource(R.string.adjust_plus_one),
        5 to stringResource(R.string.adjust_plus_five),
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { (delta, label) ->
            OutlinedButton(
                onClick = { onAdjustMinutes(delta) },
                shape = CircleShape,
                border = BorderStroke(1.dp, extended.hairline),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = extended.cardElevated.copy(alpha = 0.7f),
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("adjust_${if (delta > 0) "plus" else "minus"}_${kotlin.math.abs(delta)}"),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

@Composable
private fun PrimaryControlsRow(
    isRunning: Boolean,
    phasePalette: ActivePhasePalette,
    onReset: () -> Unit,
    onToggleStartPause: () -> Unit,
    onSkipPhase: () -> Unit,
) {
    val extended = PomodoroThemeExtras.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val buttonScale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
        label = "playButtonScale",
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        // Reset secondary button
        Surface(
            onClick = onReset,
            shape = CircleShape,
            color = extended.cardElevated,
            border = BorderStroke(1.dp, extended.hairline),
            modifier = Modifier
                .size(56.dp)
                .testTag("reset_timer_button"),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.cd_reset_timer),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp),
                )
            }
        }

        // Primary Start/Pause tactile ceramic button
        Surface(
            onClick = onToggleStartPause,
            interactionSource = interactionSource,
            shape = CircleShape,
            color = phasePalette.accent,
            shadowElevation = if (isRunning) 4.dp else 8.dp,
            modifier = Modifier
                .size(82.dp)
                .scale(buttonScale)
                .testTag("start_pause_button"),
        ) {
            Box(contentAlignment = Alignment.Center) {
                AnimatedContent(
                    targetState = isRunning,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "playPauseIcon",
                ) { running ->
                    Icon(
                        imageVector = if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(
                            if (running) R.string.cd_pause_timer else R.string.cd_start_timer
                        ),
                        tint = if (extended.isDark) Color(0xFF1E1B18) else Color.White,
                        modifier = Modifier.size(40.dp),
                    )
                }
            }
        }

        // Skip to next phase button
        Surface(
            onClick = onSkipPhase,
            shape = CircleShape,
            color = extended.cardElevated,
            border = BorderStroke(1.dp, extended.hairline),
            modifier = Modifier
                .size(56.dp)
                .testTag("skip_phase_button"),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = stringResource(R.string.cd_skip_phase),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IntentionEditDialog(
    initialText: String,
    phasePalette: ActivePhasePalette,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var draft by rememberSaveable { mutableStateOf(initialText) }
    val quickPicks = listOf("Deep work", "Reading", "Study", "Writing", "Design", "Coding")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PomodoroThemeExtras.colors.cardElevated,
        title = {
            Text(
                text = stringResource(R.string.intention_dialog_title),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(60) },
                    label = { Text(stringResource(R.string.intention_field_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("intention_input"),
                )
                Text(
                    text = stringResource(R.string.intention_quick_picks),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    quickPicks.forEach { pick ->
                        val selected = draft.equals(pick, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { draft = pick },
                            label = { Text(pick) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = phasePalette.container,
                                selectedLabelColor = phasePalette.onContainer,
                            ),
                        )
                    }
                }
            }
        },
        dismissButton = {
            Row {
                if (draft.isNotEmpty()) {
                    TextButton(onClick = { draft = "" }) {
                        Text(stringResource(R.string.intention_clear))
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.intention_cancel))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(draft) },
                colors = ButtonDefaults.buttonColors(containerColor = phasePalette.accent),
                modifier = Modifier.testTag("save_intention_button"),
            ) {
                Text(stringResource(R.string.intention_save))
            }
        },
    )
}
