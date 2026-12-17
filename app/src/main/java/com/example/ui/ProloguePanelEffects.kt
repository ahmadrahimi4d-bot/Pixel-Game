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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.R
import com.example.ui.theme.CopperBright
import com.example.ui.theme.CyanBright
import com.example.ui.theme.CyanEnergy
import com.example.ui.theme.HealthCrimson
import com.example.ui.theme.HudVipGold
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * Renders one comic panel artwork with finite Deep Town-style motion:
 * - Each panel plays its signature motion/effect 1-2 times when revealed, then settles cleanly.
 * - Act 2 Panel 3 uses two aligned frames (`img_prologue_2_3` + `img_prologue_2_3_blink`) for a
 *   natural two-blink reaction while the fox gazes up-left toward the wrecked spaceship.
 * - Act 3 Panel 3 uses two aligned frames (`img_prologue_3_3_dormant` + `img_prologue_3_3`) so the
 *   ancient stone portal breathes awake twice and retains only a very faint lingering portal glow.
 */
@Composable
fun PrologueLivingPanelArtwork(
    @DrawableRes drawableRes: Int,
    contentDescription: String,
    actIndex: Int,
    panelIndex: Int,
    isRevealed: Boolean,
    modifier: Modifier = Modifier,
) {
    val beatProgress = remember(actIndex, panelIndex) { Animatable(0f) }
    var foxBlinkAlpha by remember(actIndex, panelIndex) { mutableFloatStateOf(0f) }
    var portalAwakenedOnce by remember(actIndex, panelIndex) { mutableFloatStateOf(0f) }

    LaunchedEffect(actIndex, panelIndex, isRevealed) {
        if (!isRevealed) {
            beatProgress.snapTo(0f)
            foxBlinkAlpha = 0f
            portalAwakenedOnce = 0f
            return@LaunchedEffect
        }

        beatProgress.snapTo(0f)
        val duration = when {
            actIndex == 0 && panelIndex == 0 -> 2000
            actIndex == 0 && panelIndex == 1 -> 1850
            actIndex == 0 && panelIndex == 2 -> 1700
            actIndex == 1 && panelIndex == 0 -> 1500
            actIndex == 1 && panelIndex == 1 -> 2200
            actIndex == 1 && panelIndex == 2 -> 1900
            actIndex == 2 && panelIndex == 0 -> 1900
            actIndex == 2 && panelIndex == 1 -> 2100
            else -> 2600
        }

        beatProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = duration, easing = LinearEasing),
        )

        if (actIndex == 2 && panelIndex == 2) {
            portalAwakenedOnce = 1f
        }
    }

    // Separate finite 2-blink sequence for Narenj peeking from ferns (Act 2 Panel 3)
    LaunchedEffect(actIndex, panelIndex, isRevealed) {
        if (actIndex == 1 && panelIndex == 2 && isRevealed) {
            foxBlinkAlpha = 0f
            delay(460L)
            // Blink 1
            foxBlinkAlpha = 1f
            delay(170L)
            foxBlinkAlpha = 0f
            delay(620L)
            // Blink 2
            foxBlinkAlpha = 1f
            delay(190L)
            foxBlinkAlpha = 0f
        } else {
            foxBlinkAlpha = 0f
        }
    }

    // Very soft, calm lingering breath ONLY for the final stone portal panel (after its 2-beat wake)
    val portalSubtleGlow = if (actIndex == 2 && panelIndex == 2) {
        val transition = rememberInfiniteTransition(label = "portal_lingering_glow")
        val breath by transition.animateFloat(
            initialValue = 0.18f,
            targetValue = 0.42f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "portal_breath",
        )
        breath
    } else {
        0f
    }

    val p = beatProgress.value
    val fadeEnvelope = sin(p * PI.toFloat()).coerceIn(0f, 1f)
    val settleEase = FastOutSlowInEasing.transform(p.coerceIn(0f, 1f))
    val impactDecay = (1f - p.coerceIn(0f, 1f)).pow(2.4f)

    Box(
        modifier = modifier.graphicsLayer {
            when {
                !isRevealed -> {
                    scaleX = 1.03f
                    scaleY = 1.03f
                }
                actIndex == 0 && panelIndex == 0 -> {
                    val s = 1.08f - 0.06f * settleEase
                    scaleX = s
                    scaleY = s
                    translationX = -12f * (1f - settleEase)
                }
                actIndex == 0 && panelIndex == 1 -> {
                    val shake = sin(p * 18f) * impactDecay
                    scaleX = 1.07f - 0.05f * settleEase
                    scaleY = 1.07f - 0.05f * settleEase
                    translationX = shake * 8f
                    translationY = cos(p * 14f) * impactDecay * 5f
                    rotationZ = shake * 0.9f
                }
                actIndex == 0 && panelIndex == 2 -> {
                    scaleX = 1.09f - 0.07f * settleEase
                    scaleY = 1.09f - 0.07f * settleEase
                    translationX = -10f * (1f - settleEase) + sin(p * 24f) * impactDecay * 4f
                    translationY = 8f * (1f - settleEase)
                }
                actIndex == 1 && panelIndex == 0 -> {
                    val crashShake = sin(p * 28f) * impactDecay
                    scaleX = 1.09f - 0.07f * settleEase
                    scaleY = 1.09f - 0.07f * settleEase
                    translationX = crashShake * 11f
                    translationY = cos(p * 22f) * impactDecay * 7f
                    rotationZ = crashShake * 1.3f
                }
                actIndex == 1 && panelIndex == 1 -> {
                    scaleX = 1.06f - 0.04f * settleEase
                    scaleY = 1.06f - 0.04f * settleEase
                }
                actIndex == 1 && panelIndex == 2 -> {
                    scaleX = 1.05f - 0.03f * settleEase
                    scaleY = 1.05f - 0.03f * settleEase
                }
                actIndex == 2 && panelIndex == 0 -> {
                    scaleX = 1.06f - 0.04f * settleEase
                    scaleY = 1.06f - 0.04f * settleEase
                }
                actIndex == 2 && panelIndex == 1 -> {
                    scaleX = 1.06f - 0.04f * settleEase
                    scaleY = 1.06f - 0.04f * settleEase
                    translationX = 10f * (1f - settleEase)
                }
                else -> {
                    // Act 3 Panel 3: single gentle camera push into the clearing
                    scaleX = 1.07f - 0.05f * settleEase
                    scaleY = 1.07f - 0.05f * settleEase
                }
            }
        },
    ) {
        when {
            // Act 2 Panel 3: Two aligned images for genuine fox blink
            actIndex == 1 && panelIndex == 2 -> {
                Image(
                    painter = painterResource(id = R.drawable.img_prologue_2_3),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                if (foxBlinkAlpha > 0.01f) {
                    Image(
                        painter = painterResource(id = R.drawable.img_prologue_2_3_blink),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = foxBlinkAlpha },
                    )
                }
            }

            // Act 3 Panel 3: Two aligned images (dormant -> 2-beat awakening -> subtle faint glow)
            actIndex == 2 && panelIndex == 2 -> {
                val twoBeatLit = when {
                    !isRevealed -> 0.06f
                    portalAwakenedOnce > 0.5f -> portalSubtleGlow
                    p < 0.45f -> {
                        val b1 = sin((p / 0.45f) * PI.toFloat()).coerceIn(0f, 1f)
                        0.08f + b1 * 0.78f
                    }
                    p < 0.90f -> {
                        val b2 = sin(((p - 0.45f) / 0.45f) * PI.toFloat()).coerceIn(0f, 1f)
                        0.16f + b2 * 0.76f
                    }
                    else -> {
                        val tail = ((p - 0.90f) / 0.10f).coerceIn(0f, 1f)
                        0.16f * (1f - tail) + portalSubtleGlow * tail
                    }
                }

                Image(
                    painter = painterResource(id = R.drawable.img_prologue_3_3_dormant),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Image(
                    painter = painterResource(id = R.drawable.img_prologue_3_3),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = twoBeatLit.coerceIn(0f, 1f) },
                )
            }

            else -> {
                Image(
                    painter = painterResource(id = drawableRes),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        if (isRevealed) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                when {
                    actIndex == 0 && panelIndex == 0 -> drawOrbitFiniteOverlay(p, fadeEnvelope)
                    actIndex == 0 && panelIndex == 1 -> drawNavLockFiniteOverlay(p, fadeEnvelope, impactDecay)
                    actIndex == 0 && panelIndex == 2 -> drawDiveFiniteOverlay(p, fadeEnvelope)
                    actIndex == 1 && panelIndex == 0 -> drawTreetopCrashFiniteOverlay(p, impactDecay)
                    actIndex == 1 && panelIndex == 1 -> drawWreckSmokeFiniteOverlay(p, fadeEnvelope)
                    actIndex == 1 && panelIndex == 2 -> drawMoonlitFernMistOverlay(p, fadeEnvelope)
                    actIndex == 2 && panelIndex == 0 -> drawCabinSunbeamFiniteOverlay(p, fadeEnvelope)
                    actIndex == 2 && panelIndex == 1 -> drawDawnMistFiniteOverlay(p, fadeEnvelope)
                    else -> drawPortalSubtleFinaleOverlay(p, portalAwakenedOnce > 0.5f, portalSubtleGlow)
                }
            }
        }
    }
}

private fun DrawScope.drawOrbitFiniteOverlay(p: Float, envelope: Float) {
    if (envelope <= 0.01f) return
    val starCoords = listOf(
        0.14f to 0.16f, 0.25f to 0.10f, 0.39f to 0.22f, 0.72f to 0.15f,
        0.86f to 0.26f, 0.18f to 0.38f, 0.58f to 0.12f,
    )
    starCoords.forEachIndexed { idx, (nx, ny) ->
        val twinkle = ((sin((p * 4f * PI + idx * 1.2).toFloat()) + 1f) * 0.5f) * envelope
        drawCircle(
            color = Color.White.copy(alpha = twinkle * 0.55f),
            radius = 1.1.dp.toPx() + twinkle * 0.7.dp.toPx(),
            center = Offset(size.width * nx, size.height * ny),
        )
    }
}

private fun DrawScope.drawNavLockFiniteOverlay(p: Float, envelope: Float, impactDecay: Float) {
    if (p >= 0.99f) return
    // Exactly 2 expanding turquoise shockwaves on windshield, then stops
    val wavePhase = (p * 2f) % 1f
    val waveRadius = size.minDimension * (0.14f + wavePhase * 0.68f)
    val waveAlpha = (1f - wavePhase) * 0.48f * envelope
    drawCircle(
        color = CyanBright.copy(alpha = waveAlpha),
        radius = waveRadius,
        center = Offset(size.width * 0.22f, size.height * 0.22f),
        style = Stroke(width = 2.4.dp.toPx()),
    )

    // Brief 2-pulse crimson lock vignette
    val pulse2 = ((sin(p * 4f * PI.toFloat()) + 1f) * 0.5f) * envelope
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.Transparent,
                HealthCrimson.copy(alpha = pulse2 * 0.20f + impactDecay * 0.12f),
            ),
            center = Offset(size.width * 0.5f, size.height * 0.55f),
            radius = size.maxDimension * 0.65f,
        ),
    )
}

private fun DrawScope.drawDiveFiniteOverlay(p: Float, envelope: Float) {
    if (envelope <= 0.01f) return
    // 1-2 sweeps of diagonal kinetic dive lines, fading cleanly out
    for (i in 0 until 6) {
        val progress = (p * 2f + i * 0.16f) % 1f
        val startX = size.width * (0.94f - progress * 0.62f)
        val startY = size.height * (0.10f + i * 0.12f + progress * 0.34f)
        val len = size.width * 0.11f
        val isCyan = i % 2 == 1
        drawLine(
            color = (if (isCyan) CyanBright else CopperBright).copy(alpha = (1f - progress) * 0.42f * envelope),
            start = Offset(startX, startY),
            end = Offset(startX - len, startY + len * 0.56f),
            strokeWidth = (if (isCyan) 1.4f else 2.0f).dp.toPx(),
            cap = StrokeCap.Round,
        )
    }

    val jitter = sin(p * 26f)
    val arcPath = Path().apply {
        moveTo(size.width * 0.36f, size.height * 0.62f)
        lineTo(size.width * 0.44f, size.height * (0.55f + jitter * 0.02f))
        lineTo(size.width * 0.53f, size.height * (0.59f - jitter * 0.02f))
        lineTo(size.width * 0.61f, size.height * (0.48f + jitter * 0.025f))
    }
    drawPath(
        path = arcPath,
        color = CyanBright.copy(alpha = 0.52f * envelope),
        style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawTreetopCrashFiniteOverlay(p: Float, impactDecay: Float) {
    if (p >= 0.99f) return
    for (i in 0 until 8) {
        val prog = (p * 1.35f + i * 0.08f).coerceIn(0f, 1f)
        val sx = size.width * (0.72f - prog * 0.48f + (i % 3) * 0.07f)
        val sy = size.height * (0.28f + prog * 0.46f - (i % 2) * 0.09f)
        drawCircle(
            color = (if (i % 3 == 0) Color.White else HudVipGold).copy(alpha = (1f - prog) * 0.65f),
            radius = (1.1f + (i % 2) * 0.5f).dp.toPx(),
            center = Offset(sx, sy),
        )
    }
    if (impactDecay > 0.02f) {
        drawRect(color = CopperBright.copy(alpha = impactDecay * 0.16f))
    }
}

private fun DrawScope.drawWreckSmokeFiniteOverlay(p: Float, envelope: Float) {
    if (envelope <= 0.01f) return
    // Subtle translucent smoke drift rising gently from the wreck (zero ugly orange dots)
    for (i in 0 until 4) {
        val t = (p * 1.25f + i * 0.22f).coerceIn(0f, 1f)
        val cx = size.width * (0.56f + sin(t * 4f + i) * 0.03f + t * 0.10f)
        val cy = size.height * (0.46f - t * 0.40f)
        val r = size.minDimension * (0.06f + t * 0.09f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFC2D0DC).copy(alpha = (1f - t) * 0.20f * envelope),
                    Color.Transparent,
                ),
                center = Offset(cx, cy),
                radius = r,
            ),
            center = Offset(cx, cy),
            radius = r,
        )
    }
}

private fun DrawScope.drawMoonlitFernMistOverlay(p: Float, envelope: Float) {
    if (envelope <= 0.01f) return
    // Faint moonlit mist shimmer drifting once near distant wreck while fox blinks
    val shift = p * size.width * 0.08f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF9CD4EE).copy(alpha = 0.09f * envelope),
                Color.Transparent,
            ),
            center = Offset(size.width * 0.28f + shift, size.height * 0.36f),
            radius = size.minDimension * 0.38f,
        ),
        center = Offset(size.width * 0.28f + shift, size.height * 0.36f),
        radius = size.minDimension * 0.38f,
    )
}

private fun DrawScope.drawCabinSunbeamFiniteOverlay(p: Float, envelope: Float) {
    if (envelope <= 0.01f) return
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(
                HudVipGold.copy(alpha = 0.16f * envelope),
                Color.Transparent,
            ),
            start = Offset(0f, 0f),
            end = Offset(size.width * 0.76f, size.height * 0.88f),
        ),
    )
    for (i in 0 until 7) {
        val x = size.width * (0.18f + i * 0.08f + sin(p * 3f + i) * 0.02f)
        val y = size.height * (0.24f + ((p + i * 0.14f) % 1f) * 0.52f)
        drawCircle(
            color = HudVipGold.copy(alpha = 0.36f * envelope),
            radius = (1.0f + (i % 2) * 0.5f).dp.toPx(),
            center = Offset(x, y),
        )
    }
}

private fun DrawScope.drawDawnMistFiniteOverlay(p: Float, envelope: Float) {
    if (envelope <= 0.01f) return
    for (i in 0 until 2) {
        val shift = (p * 0.28f + i * 0.22f) * size.width - size.width * 0.08f
        val cy = size.height * (0.76f + i * 0.08f)
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFEAF4F8).copy(alpha = 0.16f * envelope),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.42f + shift, cy),
                radius = size.width * 0.34f,
            ),
            topLeft = Offset(size.width * 0.08f + shift, cy - size.height * 0.09f),
            size = androidx.compose.ui.geometry.Size(size.width * 0.68f, size.height * 0.18f),
        )
    }
}

private fun DrawScope.drawPortalSubtleFinaleOverlay(
    p: Float,
    settled: Boolean,
    lingeringGlow: Float,
) {
    // Very faint turquoise inner shimmer over the portal arch matching the user's request:
    // "یک تابش خیلی کم در دروازه بماند"
    val portalCenter = Offset(size.width * 0.34f, size.height * 0.46f)
    val glowAlpha = if (settled) {
        0.04f + lingeringGlow * 0.14f
    } else {
        0.05f + sin(p * 2f * PI.toFloat()).let { (it + 1f) * 0.5f } * 0.12f
    }
    val glowRadius = size.minDimension * 0.28f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                CyanBright.copy(alpha = glowAlpha),
                CyanEnergy.copy(alpha = glowAlpha * 0.45f),
                Color.Transparent,
            ),
            center = portalCenter,
            radius = glowRadius,
        ),
        center = portalCenter,
        radius = glowRadius,
    )

    // Finite gentle rune sparks during initial 2-beat awakening only
    if (!settled && p < 0.96f) {
        val env = sin(p * PI.toFloat()).coerceIn(0f, 1f)
        for (i in 0 until 6) {
            val rise = (p * 1.4f + i * 0.16f) % 1f
            val mx = portalCenter.x + sin(rise * 5f + i * 1.1f) * size.width * 0.045f
            val my = size.height * (0.64f - rise * 0.42f)
            drawCircle(
                color = CyanBright.copy(alpha = (1f - rise) * 0.48f * env),
                radius = 1.3.dp.toPx(),
                center = Offset(mx, my),
            )
        }
    }
}
