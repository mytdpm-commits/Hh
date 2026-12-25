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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.core.JarvisVisualState
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CyanBright
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HoloSapphire
import com.example.ui.theme.PlasmaAmber
import com.example.ui.theme.SapphireDeep
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun JarvisCoreVisualization(
    visualState: JarvisVisualState,
    audioLevel: Float,
    contentDescriptionText: String,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "jarvis_core")

    val slowRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (visualState) {
                    JarvisVisualState.THINKING -> 2600
                    JarvisVisualState.LISTENING -> 5200
                    JarvisVisualState.SPEAKING -> 4200
                    JarvisVisualState.ERROR -> 9000
                    JarvisVisualState.IDLE -> 14000
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "slow_rot"
    )

    val reverseRotation by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (visualState) {
                    JarvisVisualState.THINKING -> 1900
                    JarvisVisualState.SPEAKING -> 3800
                    else -> 9500
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "rev_rot"
    )

    val breathPulse by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (visualState) {
                    JarvisVisualState.THINKING -> 650
                    JarvisVisualState.SPEAKING -> 480
                    JarvisVisualState.LISTENING -> 720
                    JarvisVisualState.ERROR -> 550
                    JarvisVisualState.IDLE -> 2400
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_pulse"
    )

    val smoothedAudio by animateFloatAsState(
        targetValue = audioLevel.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 450f, dampingRatio = 0.72f),
        label = "audio_smooth"
    )

    val primaryColor by animateColorAsState(
        targetValue = when (visualState) {
            JarvisVisualState.IDLE -> HoloSapphire
            JarvisVisualState.LISTENING -> ElectricCyan
            JarvisVisualState.THINKING -> CyanBright
            JarvisVisualState.SPEAKING -> ElectricCyan
            JarvisVisualState.ERROR -> AlertCrimson
        },
        animationSpec = tween(260),
        label = "core_primary"
    )

    val secondaryColor by animateColorAsState(
        targetValue = when (visualState) {
            JarvisVisualState.IDLE -> ElectricCyan
            JarvisVisualState.LISTENING -> HoloSapphire
            JarvisVisualState.THINKING -> HoloSapphire
            JarvisVisualState.SPEAKING -> CyanBright
            JarvisVisualState.ERROR -> PlasmaAmber
        },
        animationSpec = tween(260),
        label = "core_secondary"
    )

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .semantics { contentDescription = contentDescriptionText }
    ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val minDim = size.minDimension
        val baseRadius = minDim * 0.44f
        val energyScale = when (visualState) {
            JarvisVisualState.LISTENING -> 1f + smoothedAudio * 0.14f
            JarvisVisualState.SPEAKING -> 1f + (breathPulse - 0.95f) * 0.9f
            JarvisVisualState.THINKING -> 0.98f + (breathPulse - 0.95f) * 0.5f
            else -> 0.96f + (breathPulse - 0.95f) * 0.35f
        }

        // Radial ambient OLED glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryColor.copy(alpha = if (visualState == JarvisVisualState.IDLE) 0.24f else 0.36f),
                    secondaryColor.copy(alpha = 0.12f),
                    Color.Transparent
                ),
                center = center,
                radius = baseRadius * 1.45f * energyScale
            ),
            radius = baseRadius * 1.45f * energyScale,
            center = center
        )

        // Outer hairline telemetry ring
        drawCircle(
            color = primaryColor.copy(alpha = 0.28f),
            radius = baseRadius * 1.04f,
            center = center,
            style = Stroke(width = 1.5f)
        )

        // Rotating tick dial (24 precision HUD ticks)
        rotate(degrees = slowRotation * 0.35f, pivot = center) {
            val tickCount = 36
            for (i in 0 until tickCount) {
                val angleRad = (i * (360f / tickCount)) * (PI / 180.0)
                val isMajor = i % 3 == 0
                val innerR = baseRadius * if (isMajor) 0.89f else 0.93f
                val outerR = baseRadius * 0.99f
                val start = Offset(
                    x = center.x + (cos(angleRad) * innerR).toFloat(),
                    y = center.y + (sin(angleRad) * innerR).toFloat()
                )
                val end = Offset(
                    x = center.x + (cos(angleRad) * outerR).toFloat(),
                    y = center.y + (sin(angleRad) * outerR).toFloat()
                )
                drawLine(
                    color = if (isMajor) primaryColor.copy(alpha = 0.8f) else secondaryColor.copy(alpha = 0.32f),
                    start = start,
                    end = end,
                    strokeWidth = if (isMajor) 3.2f else 1.5f,
                    cap = StrokeCap.Round
                )
            }
        }

        // Outer counter-rotating segmented arcs
        val outerArcRadius = baseRadius * 0.82f * energyScale
        rotate(degrees = slowRotation, pivot = center) {
            val arcTopLeft = Offset(center.x - outerArcRadius, center.y - outerArcRadius)
            val arcSize = Size(outerArcRadius * 2f, outerArcRadius * 2f)
            val segments = if (visualState == JarvisVisualState.THINKING) 4 else 3
            val sweep = if (visualState == JarvisVisualState.THINKING) 54f else 72f
            val step = 360f / segments
            for (i in 0 until segments) {
                drawArc(
                    color = primaryColor.copy(alpha = 0.88f),
                    startAngle = i * step,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 7f, cap = StrokeCap.Round)
                )
            }
        }

        // Middle reverse-rotating glowing sapphire ring
        val midRadius = baseRadius * 0.66f
        rotate(degrees = reverseRotation, pivot = center) {
            val midTopLeft = Offset(center.x - midRadius, center.y - midRadius)
            val midSize = Size(midRadius * 2f, midRadius * 2f)
            drawArc(
                color = secondaryColor.copy(alpha = 0.72f),
                startAngle = 15f,
                sweepAngle = 115f,
                useCenter = false,
                topLeft = midTopLeft,
                size = midSize,
                style = Stroke(width = 5f, cap = StrokeCap.Round)
            )
            drawArc(
                color = secondaryColor.copy(alpha = 0.55f),
                startAngle = 185f,
                sweepAngle = 125f,
                useCenter = false,
                topLeft = midTopLeft,
                size = midSize,
                style = Stroke(width = 4f, cap = StrokeCap.Round)
            )
            // Orbital beacon dots
            val beaconAngle = 15f * (PI / 180.0)
            drawCircle(
                color = CyanBright,
                radius = if (visualState == JarvisVisualState.THINKING) 7f else 5f,
                center = Offset(
                    center.x + (cos(beaconAngle) * midRadius).toFloat(),
                    center.y + (sin(beaconAngle) * midRadius).toFloat()
                )
            )
        }

        // Inner circular plate
        val innerRadius = baseRadius * 0.45f * (0.94f + smoothedAudio * 0.1f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryColor.copy(alpha = 0.92f),
                    secondaryColor.copy(alpha = 0.42f),
                    SapphireDeep.copy(alpha = 0.18f)
                ),
                center = center,
                radius = innerRadius * 1.15f
            ),
            radius = innerRadius,
            center = center
        )

        drawCircle(
            color = primaryColor.copy(alpha = 0.95f),
            radius = innerRadius * 0.62f * breathPulse.coerceIn(0.9f, 1.08f),
            center = center,
            style = Stroke(width = 3f)
        )

        // Bright core center node
        drawCircle(
            color = if (visualState == JarvisVisualState.ERROR) PlasmaAmber else Color.White.copy(alpha = 0.92f),
            radius = baseRadius * 0.13f * breathPulse.coerceIn(0.9f, 1.1f),
            center = center
        )
    }
}

@Composable
fun VoiceWaveformVisualizer(
    visualState: JarvisVisualState,
    audioLevel: Float,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "waveform")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (visualState) {
                    JarvisVisualState.LISTENING -> 620
                    JarvisVisualState.SPEAKING -> 540
                    JarvisVisualState.THINKING -> 1100
                    else -> 2600
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    val barColor by animateColorAsState(
        targetValue = when (visualState) {
            JarvisVisualState.ERROR -> PlasmaAmber
            JarvisVisualState.LISTENING -> ElectricCyan
            JarvisVisualState.SPEAKING -> CyanBright
            JarvisVisualState.THINKING -> HoloSapphire
            JarvisVisualState.IDLE -> ElectricCyan.copy(alpha = 0.42f)
        },
        animationSpec = tween(220),
        label = "wave_color"
    )

    Canvas(modifier = modifier) {
        val barCount = 29
        val spacing = size.width / (barCount + 1)
        val centerY = size.height / 2f
        val maxHalfHeight = size.height * 0.44f

        for (i in 0 until barCount) {
            val normalizedIndex = (i - barCount / 2f) / (barCount / 2f)
            val envelope = (1f - normalizedIndex * normalizedIndex * 0.78f).coerceAtLeast(0.18f)
            val wave = sin(phase + i * 0.55f).toFloat()

            val amplitude = when (visualState) {
                JarvisVisualState.LISTENING -> {
                    val live = audioLevel.coerceIn(0.12f, 1f)
                    (0.18f + live * 0.82f * kotlin.math.abs(wave)) * envelope
                }
                JarvisVisualState.SPEAKING -> {
                    (0.24f + 0.76f * kotlin.math.abs(sin(phase * 1.4f + i * 0.68f).toFloat())) * envelope
                }
                JarvisVisualState.THINKING -> {
                    val dot = ((sin(phase + i * 0.45f) + 1f) / 2f).toFloat()
                    (0.16f + 0.48f * dot * dot) * envelope
                }
                JarvisVisualState.ERROR -> 0.14f
                JarvisVisualState.IDLE -> (0.1f + 0.12f * kotlin.math.abs(wave)) * envelope
            }

            val barHalfH = (maxHalfHeight * amplitude).coerceAtLeast(3f)
            val x = spacing * (i + 1)
            drawLine(
                color = barColor,
                start = Offset(x, centerY - barHalfH),
                end = Offset(x, centerY + barHalfH),
                strokeWidth = (spacing * 0.48f).coerceIn(3f, 8f),
                cap = StrokeCap.Round
            )
        }
    }
}
