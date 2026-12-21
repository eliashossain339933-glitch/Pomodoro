package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PomodoroThemeExtras
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ChronometerDial(
    formattedTime: String,
    progress: Float,
    statusLabel: String,
    currentRound: Int,
    totalRounds: Int,
    completedRounds: Int,
    isRunning: Boolean,
    phasePalette: ActivePhasePalette,
    modifier: Modifier = Modifier,
) {
    val extended = PomodoroThemeExtras.colors
    val cardElevated = extended.cardElevated
    val hairline = extended.hairline
    val dialTrack = extended.dialTrack
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 160, easing = LinearEasing),
        label = "dialProgress",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "dialAura")
    val auraScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "auraScale",
    )
    val auraAlpha by infiniteTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "auraAlpha",
    )

    val effectiveAuraAlpha = if (isRunning) auraAlpha else 0.07f
    val effectiveAuraScale = if (isRunning) auraScale else 0.98f

    val dialDescription = stringResource(R.string.cd_timer_dial, formattedTime)

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .semantics { contentDescription = dialDescription },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val canvasMin = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerRadius = canvasMin / 2f

            // Ambient radial glow breathing gently behind the ceramic dial
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        phasePalette.accent.copy(alpha = effectiveAuraAlpha),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = outerRadius * effectiveAuraScale,
                ),
                radius = outerRadius * effectiveAuraScale,
                center = center,
            )

            // Ceramic dial face background
            val faceRadius = outerRadius * 0.82f
            drawCircle(
                color = cardElevated,
                radius = faceRadius,
                center = center,
            )

            // Hairline outer bevel ring
            drawCircle(
                color = hairline,
                radius = faceRadius,
                center = center,
                style = Stroke(width = 1.5.dp.toPx()),
            )

            // Precision 60 tick marks inside the outer ring
            val tickOuterR = outerRadius * 0.92f
            val majorTickLen = canvasMin * 0.036f
            val minorTickLen = canvasMin * 0.018f
            val elapsedTicks = (animatedProgress * 60f).toInt()
            for (i in 0 until 60) {
                val isMajor = i % 5 == 0
                val angleRad = (-90.0 + i * 6.0) * (PI / 180.0)
                val cosA = cos(angleRad).toFloat()
                val sinA = sin(angleRad).toFloat()
                val innerR = tickOuterR - if (isMajor) majorTickLen else minorTickLen
                val start = Offset(center.x + cosA * innerR, center.y + sinA * innerR)
                val end = Offset(center.x + cosA * tickOuterR, center.y + sinA * tickOuterR)

                val tickColor = if (i < elapsedTicks) {
                    phasePalette.accent.copy(alpha = if (isMajor) 0.95f else 0.55f)
                } else {
                    onSurfaceVariant.copy(alpha = if (isMajor) 0.38f else 0.18f)
                }
                drawLine(
                    color = tickColor,
                    start = start,
                    end = end,
                    strokeWidth = if (isMajor) 2.2.dp.toPx() else 1.2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // Progress track ring
            val arcRadius = outerRadius * 0.74f
            val arcStrokeWidth = canvasMin * 0.032f
            val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)
            val arcSize = Size(arcRadius * 2f, arcRadius * 2f)

            drawArc(
                color = dialTrack,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = arcStrokeWidth, cap = StrokeCap.Round),
            )

            // Active progress sweep
            val sweep = (animatedProgress * 360f).coerceAtLeast(if (animatedProgress > 0f) 0.5f else 0f)
            if (sweep > 0f) {
                drawArc(
                    color = phasePalette.accent,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = arcStrokeWidth, cap = StrokeCap.Round),
                )
            }

            // Leading tactile ceramic bead indicator
            val headAngleRad = (-90.0 + sweep) * (PI / 180.0)
            val beadCenter = Offset(
                x = center.x + cos(headAngleRad).toFloat() * arcRadius,
                y = center.y + sin(headAngleRad).toFloat() * arcRadius,
            )
            drawCircle(
                color = phasePalette.accent.copy(alpha = 0.25f),
                radius = arcStrokeWidth * 1.15f,
                center = beadCenter,
            )
            drawCircle(
                color = cardElevated,
                radius = arcStrokeWidth * 0.68f,
                center = beadCenter,
            )
            drawCircle(
                color = phasePalette.accent,
                radius = arcStrokeWidth * 0.42f,
                center = beadCenter,
            )
        }

        // Center content: status pill, tabular digits, and round indicator dots
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 24.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(phasePalette.container)
                    .padding(horizontal = 12.dp, vertical = 5.dp),
            ) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        letterSpacing = 1.6.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = phasePalette.onContainer,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = formattedTime,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 56.sp,
                    lineHeight = 62.sp,
                    letterSpacing = (-2).sp,
                    fontFeatureSettings = "tnum",
                ),
                color = onSurface,
                maxLines = 1,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.round_indicator, currentRound, totalRounds),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.3.sp,
                ),
                color = onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(12.dp))

            RoundProgressDots(
                totalRounds = totalRounds,
                completedRounds = completedRounds,
                accentColor = phasePalette.accent,
                inactiveColor = dialTrack,
            )
        }
    }
}

@Composable
private fun RoundProgressDots(
    totalRounds: Int,
    completedRounds: Int,
    accentColor: Color,
    inactiveColor: Color,
) {
    val roundsDesc = stringResource(R.string.cd_round_progress, completedRounds, totalRounds)
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.semantics { contentDescription = roundsDesc },
    ) {
        val visibleCount = totalRounds.coerceIn(2, 8)
        for (i in 1..visibleCount) {
            val isCompleted = i <= completedRounds
            val dotColor by animateColorAsState(
                targetValue = if (isCompleted) accentColor else inactiveColor,
                animationSpec = spring(),
                label = "roundDotColor",
            )
            val dotWidth = if (isCompleted) 18.dp else 8.dp
            val animatedWidth by animateFloatAsState(
                targetValue = dotWidth.value,
                animationSpec = spring(dampingRatio = 0.7f),
                label = "roundDotWidth",
            )
            Box(
                modifier = Modifier
                    .size(width = animatedWidth.dp, height = 8.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
        }
    }
}
