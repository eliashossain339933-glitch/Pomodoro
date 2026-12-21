package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class PomodoroExtendedColors(
    val isDark: Boolean,
    val cardElevated: Color,
    val hairline: Color,
    val dialTrack: Color,
    val focusAccent: Color,
    val focusContainer: Color,
    val focusOnContainer: Color,
    val shortBreakAccent: Color,
    val shortBreakContainer: Color,
    val shortBreakOnContainer: Color,
    val longBreakAccent: Color,
    val longBreakContainer: Color,
    val longBreakOnContainer: Color,
)

private val LightExtendedColors = PomodoroExtendedColors(
    isDark = false,
    cardElevated = PureCeramicCard,
    hairline = SoftHairline,
    dialTrack = SubtleSandTrack,
    focusAccent = FocusPrimaryLight,
    focusContainer = FocusContainerLight,
    focusOnContainer = FocusOnContainerLight,
    shortBreakAccent = ShortBreakLight,
    shortBreakContainer = ShortBreakContainerLight,
    shortBreakOnContainer = ShortBreakOnContainerLight,
    longBreakAccent = LongBreakLight,
    longBreakContainer = LongBreakContainerLight,
    longBreakOnContainer = LongBreakOnContainerLight,
)

private val DarkExtendedColors = PomodoroExtendedColors(
    isDark = true,
    cardElevated = ElevatedDeskCard,
    hairline = DarkHairline,
    dialTrack = DarkTrack,
    focusAccent = FocusPrimaryDark,
    focusContainer = FocusContainerDark,
    focusOnContainer = FocusOnContainerDark,
    shortBreakAccent = ShortBreakDark,
    shortBreakContainer = ShortBreakContainerDark,
    shortBreakOnContainer = ShortBreakOnContainerDark,
    longBreakAccent = LongBreakDark,
    longBreakContainer = LongBreakContainerDark,
    longBreakOnContainer = LongBreakOnContainerDark,
)

val LocalPomodoroColors = staticCompositionLocalOf { LightExtendedColors }

private val DarkColorScheme = darkColorScheme(
    primary = FocusPrimaryDark,
    onPrimary = Color(0xFF1E1B18),
    primaryContainer = FocusContainerDark,
    onPrimaryContainer = FocusOnContainerDark,
    secondary = ShortBreakDark,
    onSecondary = Color(0xFF0E2B24),
    secondaryContainer = ShortBreakContainerDark,
    onSecondaryContainer = ShortBreakOnContainerDark,
    tertiary = LongBreakDark,
    onTertiary = Color(0xFF102242),
    tertiaryContainer = LongBreakContainerDark,
    onTertiaryContainer = LongBreakOnContainerDark,
    background = ObsidianBg,
    onBackground = WarmIvoryInk,
    surface = CharcoalSurface,
    onSurface = WarmIvoryInk,
    surfaceVariant = ElevatedDeskCard,
    onSurfaceVariant = MutedAshInk,
    outline = DarkHairline,
    outlineVariant = Color(0xFF2B2622),
)

private val LightColorScheme = lightColorScheme(
    primary = FocusPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = FocusContainerLight,
    onPrimaryContainer = FocusOnContainerLight,
    secondary = ShortBreakLight,
    onSecondary = Color.White,
    secondaryContainer = ShortBreakContainerLight,
    onSecondaryContainer = ShortBreakOnContainerLight,
    tertiary = LongBreakLight,
    onTertiary = Color.White,
    tertiaryContainer = LongBreakContainerLight,
    onTertiaryContainer = LongBreakOnContainerLight,
    background = AlabasterBg,
    onBackground = DeepEspressoInk,
    surface = WarmOatSurface,
    onSurface = DeepEspressoInk,
    surfaceVariant = WarmOatSurface,
    onSurfaceVariant = MutedStoneInk,
    outline = SoftHairline,
    outlineVariant = Color(0xFFEBE3D8),
)

val PomodoroShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun PomodoroTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalPomodoroColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = PomodoroShapes,
            content = content,
        )
    }
}

object PomodoroThemeExtras {
    val colors: PomodoroExtendedColors
        @Composable get() = LocalPomodoroColors.current
}
