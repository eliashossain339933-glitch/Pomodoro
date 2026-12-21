package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.model.ThemeMode
import com.example.model.TimerPreset
import com.example.model.TimerSettings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PomodoroThemeExtras

@Composable
fun SettingsScreen(
    settings: TimerSettings,
    onApplyPreset: (TimerPreset) -> Unit,
    onFocusMinutesChange: (Int) -> Unit,
    onShortBreakMinutesChange: (Int) -> Unit,
    onLongBreakMinutesChange: (Int) -> Unit,
    onRoundsChange: (Int) -> Unit,
    onDailyGoalChange: (Int) -> Unit,
    onAutoStartBreaksChange: (Boolean) -> Unit,
    onAutoStartFocusChange: (Boolean) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onSoundEnabledChange: (Boolean) -> Unit,
    onVibrationEnabledChange: (Boolean) -> Unit,
    onNotificationsEnabledChange: (Boolean) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onNotificationPermissionDenied: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val extended = PomodoroThemeExtras.colors
    val activePreset = settings.matchingPreset()

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            onNotificationsEnabledChange(true)
        } else {
            onNotificationsEnabledChange(false)
            onNotificationPermissionDenied()
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = stringResource(R.string.settings_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Quick Presets
            item {
                SectionLabel(stringResource(R.string.settings_presets_title))
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PresetCard(
                        title = stringResource(R.string.preset_classic_title),
                        subtitle = stringResource(R.string.preset_classic_desc),
                        selected = activePreset == TimerPreset.CLASSIC,
                        onClick = { onApplyPreset(TimerPreset.CLASSIC) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("preset_classic"),
                    )
                    PresetCard(
                        title = stringResource(R.string.preset_deep_title),
                        subtitle = stringResource(R.string.preset_deep_desc),
                        selected = activePreset == TimerPreset.DEEP_WORK,
                        onClick = { onApplyPreset(TimerPreset.DEEP_WORK) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("preset_deep"),
                    )
                    PresetCard(
                        title = stringResource(R.string.preset_sprint_title),
                        subtitle = stringResource(R.string.preset_sprint_desc),
                        selected = activePreset == TimerPreset.SPRINT,
                        onClick = { onApplyPreset(TimerPreset.SPRINT) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("preset_sprint"),
                    )
                }
            }

            // Intervals
            item {
                SectionLabel(stringResource(R.string.settings_intervals_title))
                Spacer(modifier = Modifier.height(8.dp))
                SettingsCard {
                    StepperSettingRow(
                        label = stringResource(R.string.setting_focus_duration),
                        valueText = stringResource(R.string.unit_minutes, settings.focusMinutes),
                        canDecrease = settings.focusMinutes > 5,
                        canIncrease = settings.focusMinutes < 90,
                        onDecrease = { onFocusMinutesChange(settings.focusMinutes - 5) },
                        onIncrease = { onFocusMinutesChange(settings.focusMinutes + 5) },
                        testTagPrefix = "focus_duration",
                    )
                    HairlineInsetDivider()
                    StepperSettingRow(
                        label = stringResource(R.string.setting_short_break),
                        valueText = stringResource(R.string.unit_minutes, settings.shortBreakMinutes),
                        canDecrease = settings.shortBreakMinutes > 1,
                        canIncrease = settings.shortBreakMinutes < 30,
                        onDecrease = { onShortBreakMinutesChange(settings.shortBreakMinutes - 1) },
                        onIncrease = { onShortBreakMinutesChange(settings.shortBreakMinutes + 1) },
                        testTagPrefix = "short_break",
                    )
                    HairlineInsetDivider()
                    StepperSettingRow(
                        label = stringResource(R.string.setting_long_break),
                        valueText = stringResource(R.string.unit_minutes, settings.longBreakMinutes),
                        canDecrease = settings.longBreakMinutes > 5,
                        canIncrease = settings.longBreakMinutes < 60,
                        onDecrease = { onLongBreakMinutesChange(settings.longBreakMinutes - 5) },
                        onIncrease = { onLongBreakMinutesChange(settings.longBreakMinutes + 5) },
                        testTagPrefix = "long_break",
                    )
                    HairlineInsetDivider()
                    StepperSettingRow(
                        label = stringResource(R.string.setting_rounds_cycle),
                        valueText = stringResource(R.string.unit_rounds, settings.roundsBeforeLongBreak),
                        canDecrease = settings.roundsBeforeLongBreak > 2,
                        canIncrease = settings.roundsBeforeLongBreak < 8,
                        onDecrease = { onRoundsChange(settings.roundsBeforeLongBreak - 1) },
                        onIncrease = { onRoundsChange(settings.roundsBeforeLongBreak + 1) },
                        testTagPrefix = "rounds_cycle",
                    )
                    HairlineInsetDivider()
                    StepperSettingRow(
                        label = stringResource(R.string.setting_daily_goal),
                        valueText = stringResource(R.string.unit_sessions, settings.dailyGoalSessions),
                        canDecrease = settings.dailyGoalSessions > 1,
                        canIncrease = settings.dailyGoalSessions < 16,
                        onDecrease = { onDailyGoalChange(settings.dailyGoalSessions - 1) },
                        onIncrease = { onDailyGoalChange(settings.dailyGoalSessions + 1) },
                        testTagPrefix = "daily_goal",
                    )
                }
            }

            // Flow & Pacing
            item {
                SectionLabel(stringResource(R.string.settings_flow_title))
                Spacer(modifier = Modifier.height(8.dp))
                SettingsCard {
                    ToggleSettingRow(
                        title = stringResource(R.string.setting_auto_breaks),
                        subtitle = stringResource(R.string.setting_auto_breaks_desc),
                        checked = settings.autoStartBreaks,
                        onCheckedChange = onAutoStartBreaksChange,
                        testTag = "toggle_auto_breaks",
                    )
                    HairlineInsetDivider()
                    ToggleSettingRow(
                        title = stringResource(R.string.setting_auto_focus),
                        subtitle = stringResource(R.string.setting_auto_focus_desc),
                        checked = settings.autoStartFocus,
                        onCheckedChange = onAutoStartFocusChange,
                        testTag = "toggle_auto_focus",
                    )
                    HairlineInsetDivider()
                    ToggleSettingRow(
                        title = stringResource(R.string.setting_keep_screen_on),
                        subtitle = stringResource(R.string.setting_keep_screen_on_desc),
                        checked = settings.keepScreenOn,
                        onCheckedChange = onKeepScreenOnChange,
                        testTag = "toggle_keep_screen_on",
                    )
                }
            }

            // Sound & Alerts
            item {
                SectionLabel(stringResource(R.string.settings_alerts_title))
                Spacer(modifier = Modifier.height(8.dp))
                SettingsCard {
                    ToggleSettingRow(
                        title = stringResource(R.string.setting_sound),
                        subtitle = stringResource(R.string.setting_sound_desc),
                        checked = settings.soundEnabled,
                        onCheckedChange = onSoundEnabledChange,
                        testTag = "toggle_sound",
                    )
                    HairlineInsetDivider()
                    ToggleSettingRow(
                        title = stringResource(R.string.setting_vibration),
                        subtitle = stringResource(R.string.setting_vibration_desc),
                        checked = settings.vibrationEnabled,
                        onCheckedChange = onVibrationEnabledChange,
                        testTag = "toggle_vibration",
                    )
                    HairlineInsetDivider()
                    ToggleSettingRow(
                        title = stringResource(R.string.setting_notifications),
                        subtitle = stringResource(R.string.setting_notifications_desc),
                        checked = settings.notificationsEnabled,
                        onCheckedChange = { enable ->
                            if (!enable) {
                                onNotificationsEnabledChange(false)
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val hasPermission = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS,
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPermission) {
                                    onNotificationsEnabledChange(true)
                                } else {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            } else {
                                onNotificationsEnabledChange(true)
                            }
                        },
                        testTag = "toggle_notifications",
                    )
                }
            }

            // Appearance
            item {
                SectionLabel(stringResource(R.string.settings_appearance_title))
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = extended.cardElevated,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, extended.hairline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val options = listOf(
                            ThemeMode.SYSTEM to stringResource(R.string.theme_system),
                            ThemeMode.LIGHT to stringResource(R.string.theme_light),
                            ThemeMode.DARK to stringResource(R.string.theme_dark),
                        )
                        options.forEach { (mode, label) ->
                            val selected = settings.themeMode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (selected) extended.focusAccent else Color.Transparent)
                                    .clickable { onThemeModeChange(mode) }
                                    .padding(vertical = 12.dp)
                                    .testTag("theme_${mode.storageValue}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) {
                                        if (extended.isDark) Color(0xFF1E1B18) else Color.White
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    val extended = PomodoroThemeExtras.colors
    Surface(
        color = extended.cardElevated,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, extended.hairline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun HairlineInsetDivider() {
    HorizontalDivider(
        color = PomodoroThemeExtras.colors.hairline,
        modifier = Modifier.padding(horizontal = 16.dp),
    )
}

@Composable
private fun PresetCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = PomodoroThemeExtras.colors
    Surface(
        onClick = onClick,
        color = if (selected) extended.focusContainer else extended.cardElevated,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) extended.focusAccent else extended.hairline,
        ),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) extended.focusOnContainer else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = extended.focusAccent,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                ),
                color = if (selected) {
                    extended.focusOnContainer.copy(alpha = 0.8f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun StepperSettingRow(
    label: String,
    valueText: String,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    testTagPrefix: String,
) {
    val extended = PomodoroThemeExtras.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onDecrease,
                enabled = canDecrease,
                modifier = Modifier.testTag("${testTagPrefix}_dec"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = stringResource(R.string.cd_decrease, label),
                    tint = if (canDecrease) extended.focusAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
            IconButton(
                onClick = onIncrease,
                enabled = canIncrease,
                modifier = Modifier.testTag("${testTagPrefix}_inc"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.cd_increase, label),
                    tint = if (canIncrease) extended.focusAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    val extended = PomodoroThemeExtras.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = extended.focusAccent,
                checkedThumbColor = if (extended.isDark) Color(0xFF1E1B18) else Color.White,
            ),
        )
    }
}
