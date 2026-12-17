package com.example.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CopperBright
import com.example.ui.theme.CyanBright
import com.example.ui.theme.CyanEnergy
import com.example.ui.theme.HealthCrimson
import com.example.ui.theme.HudVipGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

/**
 * Renders one comic panel artwork wrapped in Deep Town-style multi-layer motion:
 * dynamic camera drift / shake / dolly zoom + procedural Compose Canvas particle,
 * pulse, smoke, mist, and character eye-blink layers tailored to each story beat.
 */
@Composable
fun PrologueLivingPanelArtwork(
    @DrawableRes drawableRes: Int,
    contentDescription: String,
    actIndex: Int,
    panelIndex: Int,
    isRevealed: Boolean,
    ambientPhase: Float,
    modifier: Modifier = Modifier,
) {
    val revealBurst = remember(actIndex, panelIndex) { Animatable(0f) }
    LaunchedEffect(actIndex, panelIndex, isRevealed) {
        if (isRevealed) {
            revealBurst.snapTo(0f)
            revealBurst.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing),
            )
        } else {
            revealBurst.snapTo(0f)
        }
    }

    val motion = rememberInfiniteTransition(label = "panel_motion_${actIndex}_$panelIndex")
    val dollyBreath by motion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "dolly_breath",
    )
    val fastPulse by motion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "fast_pulse",
    )

    val r = revealBurst.value
    val impactDecay = (1f - r).pow(2f)

    Box(modifier = modifier) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    when {
                        actIndex == 0 && panelIndex == 0 -> {
                            scaleX = 1.09f + dollyBreath * 0.03f
                            scaleY = 1.09f + dollyBreath * 0.03f
                            translationX = -10f * sin(ambientPhase * 2f * PI.toFloat())
                            translationY = 4f * cos(ambientPhase * 2f * PI.toFloat())
                            rotationZ = 0.65f * sin(ambientPhase * 2f * PI.toFloat())
                        }
                        actIndex == 0 && panelIndex == 1 -> {
                            scaleX = 1.08f + (1f - impactDecay) * 0.03f
                            scaleY = 1.08f + (1f - impactDecay) * 0.03f
                            translationX = sin(r * 26f) * impactDecay * 9f
                            translationY = cos(r * 21f) * impactDecay * 6f
                            rotationZ = sin(r * 18f) * impactDecay * 1.1f
                        }
                        actIndex == 0 && panelIndex == 2 -> {
                            scaleX = 1.10f + dollyBreath * 0.03f
                            scaleY = 1.10f + dollyBreath * 0.03f
                            translationX = sin(fastPulse * 4f * PI.toFloat()) * 2.5f - dollyBreath * 6f
                            translationY = cos(fastPulse * 5f * PI.toFloat()) * 2.5f + dollyBreath * 6f
                        }
                        actIndex == 1 && panelIndex == 0 -> {
                            scaleX = 1.10f + dollyBreath * 0.02f
                            scaleY = 1.10f + dollyBreath * 0.02f
                            translationX = sin(r * 30f) * impactDecay * 12f
                            translationY = cos(r * 24f) * impactDecay * 8f
                            rotationZ = sin(r * 22f) * impactDecay * 1.4f
                        }
                        actIndex == 1 && panelIndex == 1 -> {
                            scaleX = 1.06f + dollyBreath * 0.04f
                            scaleY = 1.06f + dollyBreath * 0.04f
                            translationY = -4f * dollyBreath
                        }
                        actIndex == 1 && panelIndex == 2 -> {
                            scaleX = 1.07f + dollyBreath * 0.04f
                            scaleY = 1.07f + dollyBreath * 0.04f
                            translationX = 4f * sin(ambientPhase * 2f * PI.toFloat())
                        }
                        actIndex == 2 && panelIndex == 0 -> {
                            scaleX = 1.06f + dollyBreath * 0.05f
                            scaleY = 1.06f + dollyBreath * 0.05f
                        }
                        actIndex == 2 && panelIndex == 1 -> {
                            scaleX = 1.09f
                            scaleY = 1.09f
                            translationX = (dollyBreath - 0.5f) * 14f
                        }
                        else -> {
                            // Act 3 Panel 3 finale: slow dolly push toward ancient portal
                            scaleX = 1.05f + dollyBreath * 0.08f
                            scaleY = 1.05f + dollyBreath * 0.08f
                            translationX = 6f * dollyBreath
                        }
                    }
                },
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            when {
                actIndex == 0 && panelIndex == 0 -> drawOrbitLivingOverlay(ambientPhase, fastPulse)
                actIndex == 0 && panelIndex == 1 -> drawNavLockLivingOverlay(ambientPhase, fastPulse, impactDecay)
                actIndex == 0 && panelIndex == 2 -> drawDiveLivingOverlay(ambientPhase, fastPulse)
                actIndex == 1 && panelIndex == 0 -> drawTreetopCrashOverlay(ambientPhase, fastPulse, impactDecay)
                actIndex == 1 && panelIndex == 1 -> drawWreckSmokeOverlay(ambientPhase, fastPulse)
                actIndex == 1 && panelIndex == 2 -> drawFoxEyesBlinkOverlay(ambientPhase, fastPulse)
                actIndex == 2 && panelIndex == 0 -> drawCabinWakingOverlay(ambientPhase, dollyBreath)
                actIndex == 2 && panelIndex == 1 -> drawDawnMistOverlay(ambientPhase, dollyBreath)
                else -> drawPortalFinaleOverlay(ambientPhase, dollyBreath)
            }
        }
    }
}

private fun DrawScope.drawOrbitLivingOverlay(phase: Float, pulse: Float) {
    // Twinkling deep-space stars
    val starCoords = listOf(
        0.12f to 0.16f, 0.24f to 0.09f, 0.37f to 0.21f, 0.72f to 0.14f,
        0.86f to 0.28f, 0.18f to 0.39f, 0.90f to 0.12f, 0.58f to 0.11f,
    )
    starCoords.forEachIndexed { idx, (nx, ny) ->
        val twinkle = (sin((phase * 2f * PI + idx * 1.1).toFloat()) + 1f) * 0.5f
        val driftX = ((phase + idx * 0.09f) % 1f) * 14f
        drawCircle(
            color = Color.White.copy(alpha = 0.22f + twinkle * 0.58f),
            radius = 1.1.dp.toPx() + twinkle * 0.9.dp.toPx(),
            center = Offset((size.width * nx - driftX).coerceAtLeast(4f), size.height * ny),
        )
    }

    // Pulsing ion-thruster exhaust halo
    val engineGlow = 0.55f + 0.45f * sin(pulse * 2f * PI.toFloat())
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                CyanBright.copy(alpha = 0.36f * engineGlow),
                CyanEnergy.copy(alpha = 0.14f * engineGlow),
                Color.Transparent,
            ),
            center = Offset(size.width * 0.28f, size.height * 0.34f),
            radius = size.minDimension * 0.22f,
        ),
        center = Offset(size.width * 0.28f, size.height * 0.34f),
        radius = size.minDimension * 0.22f,
    )
}

private fun DrawScope.drawNavLockLivingOverlay(phase: Float, pulse: Float, impactDecay: Float) {
    val alertPulse = (sin(pulse * 4f * PI.toFloat()) + 1f) * 0.5f
    // Expanding turquoise energy shockwave from windshield
    val waveRadius = size.minDimension * (0.18f + ((phase * 1.8f) % 1f) * 0.72f)
    val waveAlpha = (1f - ((phase * 1.8f) % 1f)) * 0.45f
    drawCircle(
        color = CyanBright.copy(alpha = waveAlpha),
        radius = waveRadius,
        center = Offset(size.width * 0.18f, size.height * 0.16f),
        style = Stroke(width = 2.6.dp.toPx()),
    )

    // Crimson lock-on edge flash
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.Transparent,
                HealthCrimson.copy(alpha = 0.12f + alertPulse * 0.18f + impactDecay * 0.15f),
            ),
            center = Offset(size.width * 0.48f, size.height * 0.56f),
            radius = size.maxDimension * 0.65f,
        ),
    )

    // Subtle targeting pulse ring on holo-console
    drawCircle(
        color = HealthCrimson.copy(alpha = 0.25f + alertPulse * 0.45f),
        radius = size.minDimension * (0.08f + alertPulse * 0.03f),
        center = Offset(size.width * 0.42f, size.height * 0.62f),
        style = Stroke(width = 1.6.dp.toPx()),
    )
}

private fun DrawScope.drawDiveLivingOverlay(phase: Float, pulse: Float) {
    // Diagonal high-speed streaks from upper-right to lower-left
    for (i in 0 until 7) {
        val progress = (pulse + i * 0.14f) % 1f
        val startX = size.width * (0.95f - progress * 0.65f)
        val startY = size.height * (0.08f + i * 0.11f + progress * 0.38f)
        val len = size.width * 0.12f
        val isCyan = i % 2 == 1
        drawLine(
            color = (if (isCyan) CyanBright else CopperBright).copy(alpha = (1f - progress) * 0.42f),
            start = Offset(startX, startY),
            end = Offset(startX - len, startY + len * 0.58f),
            strokeWidth = (if (isCyan) 1.5f else 2.1f).dp.toPx(),
            cap = StrokeCap.Round,
        )
    }

    // Crackling turquoise hull arc
    val jitter = sin(phase * 18f * PI.toFloat())
    val arcPath = Path().apply {
        moveTo(size.width * 0.36f, size.height * 0.64f)
        lineTo(size.width * 0.44f, size.height * (0.56f + jitter * 0.025f))
        lineTo(size.width * 0.52f, size.height * (0.61f - jitter * 0.02f))
        lineTo(size.width * 0.60f, size.height * (0.48f + jitter * 0.03f))
    }
    drawPath(
        path = arcPath,
        color = CyanBright.copy(alpha = 0.35f + 0.35f * sin(pulse * 6f * PI.toFloat()).let { (it + 1f) * 0.5f }),
        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawTreetopCrashOverlay(phase: Float, pulse: Float, impactDecay: Float) {
    // Sweeping hot sparks and pine-splinter embers
    for (i in 0 until 9) {
        val p = (pulse * 1.3f + i * 0.11f) % 1f
        val sx = size.width * (0.76f - p * 0.55f + (i % 3) * 0.08f)
        val sy = size.height * (0.24f + p * 0.56f - (i % 2) * 0.10f)
        drawCircle(
            color = (if (i % 3 == 0) Color.White else HudVipGold).copy(alpha = (1f - p) * 0.72f),
            radius = (1.3f + (i % 3) * 0.6f).dp.toPx(),
            center = Offset(sx, sy),
        )
    }
    if (impactDecay > 0.02f) {
        drawRect(color = CopperBright.copy(alpha = impactDecay * 0.18f))
    }
}

private fun DrawScope.drawWreckSmokeOverlay(phase: Float, pulse: Float) {
    // Slow curling translucent smoke plumes rising from crashed fuselage
    for (i in 0 until 6) {
        val t = (phase * 1.6f + i * 0.165f) % 1f
        val cx = size.width * (0.56f + sin(t * 5f + i) * 0.04f + t * 0.12f)
        val cy = size.height * (0.48f - t * 0.44f)
        val r = size.minDimension * (0.05f + t * 0.09f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFB8C6D4).copy(alpha = (1f - t) * 0.24f),
                    Color.Transparent,
                ),
                center = Offset(cx, cy),
                radius = r,
            ),
            center = Offset(cx, cy),
            radius = r,
        )
    }

    // Flickering embers beneath broken wing
    val flicker = 0.45f + 0.55f * sin(pulse * 4f * PI.toFloat())
    listOf(0.51f to 0.63f, 0.58f to 0.65f, 0.62f to 0.60f).forEachIndexed { idx, (nx, ny) ->
        drawCircle(
            color = CopperBright.copy(alpha = 0.35f + flicker * (0.45f - idx * 0.08f)),
            radius = 2.1.dp.toPx(),
            center = Offset(size.width * nx, size.height * ny),
        )
    }
}

private fun DrawScope.drawFoxEyesBlinkOverlay(phase: Float, pulse: Float) {
    // Cool moonlit mist shimmer drifting across ferns
    val mistShift = sin(phase * 2f * PI.toFloat()) * size.width * 0.05f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF9CD4EE).copy(alpha = 0.10f),
                Color.Transparent,
            ),
            center = Offset(size.width * 0.35f + mistShift, size.height * 0.35f),
            radius = size.minDimension * 0.45f,
        ),
        center = Offset(size.width * 0.35f + mistShift, size.height * 0.35f),
        radius = size.minDimension * 0.45f,
    )

    // Gentle blinking motion over the shy baby fox eyes region (lower-right fern pocket)
    // Blink triggers smoothly once near phase ~0.78..0.88
    val blinkWindow = max(0f, 1f - kotlin.math.abs(phase - 0.82f) / 0.055f)
    if (blinkWindow > 0.01f) {
        val eyeCenters = listOf(
            Offset(size.width * 0.685f, size.height * 0.775f),
            Offset(size.width * 0.785f, size.height * 0.775f),
        )
        val eyeRx = size.width * 0.036f
        val lidH = size.height * 0.044f * blinkWindow
        eyeCenters.forEach { c ->
            drawOval(
                color = Color(0xFF3E2616).copy(alpha = 0.88f * blinkWindow),
                topLeft = Offset(c.x - eyeRx, c.y - lidH * 0.65f),
                size = androidx.compose.ui.geometry.Size(eyeRx * 2f, lidH * 1.4f),
            )
        }
    }

    // Tiny innocent catchlight sparkle glinting in Narenj's timid eyes
    val sparkle = (0.55f + 0.45f * sin(pulse * 2f * PI.toFloat())) * (1f - blinkWindow)
    listOf(0.680f to 0.762f, 0.780f to 0.762f).forEach { (nx, ny) ->
        drawCircle(
            color = Color.White.copy(alpha = 0.55f * sparkle),
            radius = 1.6.dp.toPx(),
            center = Offset(size.width * nx, size.height * ny),
        )
    }
}

private fun DrawScope.drawCabinWakingOverlay(phase: Float, breath: Float) {
    // Diagonal golden dawn sunbeam breathing from upper-left shattered glass
    val sunBeam = Brush.linearGradient(
        colors = listOf(
            HudVipGold.copy(alpha = 0.16f + breath * 0.10f),
            Color.Transparent,
        ),
        start = Offset(0f, 0f),
        end = Offset(size.width * 0.78f, size.height * 0.90f),
    )
    drawRect(brush = sunBeam)

    // Floating golden dust motes in cabin beam
    for (i in 0 until 10) {
        val x = size.width * ((0.16f + i * 0.07f + sin(phase * 2f * PI.toFloat() + i) * 0.02f))
        val y = size.height * ((0.20f + ((phase + i * 0.13f) % 1f) * 0.58f))
        drawCircle(
            color = HudVipGold.copy(alpha = 0.42f),
            radius = (1.1f + (i % 2) * 0.6f).dp.toPx(),
            center = Offset(x, y),
        )
    }

    // Warm amber eye/core wake glow on Pixel (right side of cockpit)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                CopperBright.copy(alpha = 0.22f * breath),
                Color.Transparent,
            ),
            center = Offset(size.width * 0.76f, size.height * 0.40f),
            radius = size.minDimension * 0.22f,
        ),
        center = Offset(size.width * 0.76f, size.height * 0.40f),
        radius = size.minDimension * 0.22f,
    )
}

private fun DrawScope.drawDawnMistOverlay(phase: Float, breath: Float) {
    // Rolling translucent dawn mist ribbons gliding horizontally across forest moss
    for (i in 0 until 3) {
        val shift = ((phase + i * 0.33f) % 1f) * size.width * 0.36f - size.width * 0.12f
        val cy = size.height * (0.76f + i * 0.07f)
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFEAF4F8).copy(alpha = 0.18f),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.45f + shift, cy),
                radius = size.width * 0.36f,
            ),
            topLeft = Offset(size.width * 0.09f + shift, cy - size.height * 0.10f),
            size = androidx.compose.ui.geometry.Size(size.width * 0.72f, size.height * 0.20f),
        )
    }

    // Soft sun-shaft pulse
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(
                HudVipGold.copy(alpha = 0.10f + breath * 0.08f),
                Color.Transparent,
            ),
            start = Offset(size.width * 0.85f, 0f),
            end = Offset(size.width * 0.20f, size.height * 0.85f),
        ),
    )
}

private fun DrawScope.drawPortalFinaleOverlay(phase: Float, breath: Float) {
    // Pulsing turquoise energy aura radiating from ancient stone portal arch
    val portalCenter = Offset(size.width * 0.25f, size.height * 0.46f)
    val glowRadius = size.minDimension * (0.28f + breath * 0.08f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                CyanBright.copy(alpha = 0.26f + breath * 0.16f),
                CyanEnergy.copy(alpha = 0.10f + breath * 0.08f),
                Color.Transparent,
            ),
            center = portalCenter,
            radius = glowRadius,
        ),
        center = portalCenter,
        radius = glowRadius,
    )

    // Ascending turquoise rune motes drifting up from the stone portal
    for (i in 0 until 8) {
        val rise = (phase * 1.4f + i * 0.125f) % 1f
        val mx = portalCenter.x + sin(rise * 6f + i * 1.3f) * size.width * 0.06f
        val my = size.height * (0.66f - rise * 0.46f)
        drawCircle(
            color = CyanBright.copy(alpha = (1f - rise) * 0.68f),
            radius = (1.3f + (i % 2) * 0.7f).dp.toPx(),
            center = Offset(mx, my),
        )
    }
}
