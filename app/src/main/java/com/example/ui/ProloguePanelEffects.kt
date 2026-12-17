package com.example.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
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

private val SmoothCineEasing = CubicBezierEasing(0.37f, 0f, 0.63f, 1f)

/**
 * Renders one comic panel artwork with unhurried, smooth Deep Town-style motion:
 * - Waits briefly so the panel card finishes fading in before its internal motion peaks.
 * - Uses slow sinusoidal ease-in-out camera glides and 1-2 paced effect cycles (~3.2s-5.2s)
 *   instead of abrupt bursts, then settles calmly.
 * - Act 2 Panel 3 performs 2 smooth eased eyelid blinks using aligned open/blink frames.
 * - Act 3 Panel 3 performs 2 slow portal heartbeat awakenings using dormant/lit frames, then
 *   keeps only a very faint, peaceful breathing shimmer in the stone portal.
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
    val foxBlinkAnim = remember(actIndex, panelIndex) { Animatable(0f) }
    var portalAwakenedOnce by remember(actIndex, panelIndex) { mutableFloatStateOf(0f) }

    LaunchedEffect(actIndex, panelIndex, isRevealed) {
        if (!isRevealed) {
            beatProgress.snapTo(0f)
            portalAwakenedOnce = 0f
            return@LaunchedEffect
        }

        beatProgress.snapTo(0f)
        portalAwakenedOnce = 0f
        // Allow card alpha/scale fade-in to settle so the animation unfolds visibly, not behind fade-in
        delay(260L)

        val duration = when {
            actIndex == 0 && panelIndex == 0 -> 3800
            actIndex == 0 && panelIndex == 1 -> 3600
            actIndex == 0 && panelIndex == 2 -> 3500
            actIndex == 1 && panelIndex == 0 -> 3200
            actIndex == 1 && panelIndex == 1 -> 4200
            actIndex == 1 && panelIndex == 2 -> 3800
            actIndex == 2 && panelIndex == 0 -> 4000
            actIndex == 2 && panelIndex == 1 -> 4200
            else -> 5200
        }

        beatProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = duration, easing = LinearEasing),
        )

        if (actIndex == 2 && panelIndex == 2) {
            portalAwakenedOnce = 1f
        }
    }

    // Eased 2-blink sequence for Narenj peeking from ferns (Act 2 Panel 3)
    LaunchedEffect(actIndex, panelIndex, isRevealed) {
        if (actIndex == 1 && panelIndex == 2 && isRevealed) {
            foxBlinkAnim.snapTo(0f)
            delay(950L)
            // Blink 1 (smooth close -> brief hold -> smooth open)
            foxBlinkAnim.animateTo(1f, tween(durationMillis = 160, easing = SmoothCineEasing))
            delay(90L)
            foxBlinkAnim.animateTo(0f, tween(durationMillis = 230, easing = SmoothCineEasing))

            delay(1400L)
            // Blink 2
            foxBlinkAnim.animateTo(1f, tween(durationMillis = 160, easing = SmoothCineEasing))
            delay(100L)
            foxBlinkAnim.animateTo(0f, tween(durationMillis = 240, easing = SmoothCineEasing))
        } else {
            foxBlinkAnim.snapTo(0f)
        }
    }

    // Very soft, slow lingering breath ONLY for the final stone portal panel (after its 2-beat wake)
    val portalSubtleGlow = if (actIndex == 2 && panelIndex == 2) {
        val transition = rememberInfiniteTransition(label = "portal_lingering_glow")
        val breath by transition.animateFloat(
            initialValue = 0.16f,
            targetValue = 0.36f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5500, easing = SmoothCineEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "portal_breath",
        )
        breath
    } else {
        0f
    }

    val p = beatProgress.value.coerceIn(0f, 1f)
    val fadeEnvelope = sin(p * PI.toFloat()).coerceIn(0f, 1f)
    val cameraGlide = SmoothCineEasing.transform(p)
    // Bell-shaped impact envelope: builds rapidly from 0 -> 1 around p=0.14, then gently decays
    val impactEnvelope = ((p / 0.14f).coerceIn(0f, 1f)) * (1f - p).pow(1.75f)
    val foxBlinkAlpha = foxBlinkAnim.value.coerceIn(0f, 1f)

    Box(
        modifier = modifier.graphicsLayer {
            when {
                !isRevealed -> {
                    scaleX = 1.04f
                    scaleY = 1.04f
                }
                actIndex == 0 && panelIndex == 0 -> {
                    val s = 1.07f - 0.05f * cameraGlide
                    scaleX = s
                    scaleY = s
                    translationX = -14f * (1f - cameraGlide)
                }
                actIndex == 0 && panelIndex == 1 -> {
                    val shake = sin(p * 16f) * impactEnvelope
                    scaleX = 1.07f - 0.05f * cameraGlide
                    scaleY = 1.07f - 0.05f * cameraGlide
                    translationX = shake * 7f
                    translationY = cos(p * 12f) * impactEnvelope * 4.5f
                    rotationZ = shake * 0.7f
                }
                actIndex == 0 && panelIndex == 2 -> {
                    scaleX = 1.08f - 0.06f * cameraGlide
                    scaleY = 1.08f - 0.06f * cameraGlide
                    translationX = -12f * (1f - cameraGlide) + sin(p * 20f) * impactEnvelope * 3.5f
                    translationY = 9f * (1f - cameraGlide)
                }
                actIndex == 1 && panelIndex == 0 -> {
                    val crashShake = sin(p * 22f) * impactEnvelope
                    scaleX = 1.08f - 0.06f * cameraGlide
                    scaleY = 1.08f - 0.06f * cameraGlide
                    translationX = crashShake * 10f
                    translationY = cos(p * 18f) * impactEnvelope * 6f
                    rotationZ = crashShake * 1.1f
                }
                actIndex == 1 && panelIndex == 1 -> {
                    val s = 1.06f - 0.04f * cameraGlide
                    scaleX = s
                    scaleY = s
                }
                actIndex == 1 && panelIndex == 2 -> {
                    val s = 1.05f - 0.03f * cameraGlide
                    scaleX = s
                    scaleY = s
                }
                actIndex == 2 && panelIndex == 0 -> {
                    val s = 1.06f - 0.04f * cameraGlide
                    scaleX = s
                    scaleY = s
                }
                actIndex == 2 && panelIndex == 1 -> {
                    val s = 1.06f - 0.04f * cameraGlide
                    scaleX = s
                    scaleY = s
                    translationX = 12f * (1f - cameraGlide)
                }
                else -> {
                    // Act 3 Panel 3: slow tranquil dolly push toward ancient portal
                    val s = 1.07f - 0.05f * cameraGlide
                    scaleX = s
                    scaleY = s
                }
            }
        },
    ) {
        when {
            // Act 2 Panel 3: Two aligned images for smooth fox blink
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

            // Act 3 Panel 3: Two aligned images (dormant -> 2 slow heartbeats -> faint calm breath)
            actIndex == 2 && panelIndex == 2 -> {
                val twoBeatLit = when {
                    !isRevealed -> 0.05f
                    portalAwakenedOnce > 0.5f -> portalSubtleGlow
                    // Brief initial stillness at dormant before pulse #1 (0.0..0.08)
                    p < 0.08f -> 0.05f
                    // Heartbeat 1 (0.08..0.48)
                    p < 0.48f -> {
                        val t = (p - 0.08f) / 0.40f
                        val b1 = sin(t * PI.toFloat()).coerceIn(0f, 1f)
                        0.06f + b1 * 0.78f
                    }
                    // Gentle pause between heartbeats (0.48..0.54)
                    p < 0.54f -> 0.14f
                    // Heartbeat 2 (0.54..0.92)
                    p < 0.92f -> {
                        val t = (p - 0.54f) / 0.38f
                        val b2 = sin(t * PI.toFloat()).coerceIn(0f, 1f)
                        0.14f + b2 * 0.76f
                    }
                    // Settle smoothly into faint portal breath (0.92..1.0)
                    else -> {
                        val tail = SmoothCineEasing.transform(((p - 0.92f) / 0.08f).coerceIn(0f, 1f))
                        0.14f * (1f - tail) + portalSubtleGlow * tail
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
                    actIndex == 0 && panelIndex == 1 -> drawNavLockFiniteOverlay(p, fadeEnvelope, impactEnvelope)
                    actIndex == 0 && panelIndex == 2 -> drawDiveFiniteOverlay(p, fadeEnvelope)
                    actIndex == 1 && panelIndex == 0 -> drawTreetopCrashFiniteOverlay(p, impactEnvelope)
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
        val twinkle = ((sin((p * 3f * PI + idx * 1.1).toFloat()) + 1f) * 0.5f) * envelope
        drawCircle(
            color = Color.White.copy(alpha = twinkle * 0.52f),
            radius = 1.1.dp.toPx() + twinkle * 0.65.dp.toPx(),
            center = Offset(size.width * nx, size.height * ny),
        )
    }
}

private fun DrawScope.drawNavLockFiniteOverlay(p: Float, envelope: Float, impactEnvelope: Float) {
    if (p >= 0.99f) return
    // 2 unhurried expanding cyan pulse waves from the windshield
    val wavePhase = (p * 2f) % 1f
    val easedWave = SmoothCineEasing.transform(wavePhase)
    val waveRadius = size.minDimension * (0.14f + easedWave * 0.68f)
    val waveAlpha = (1f - wavePhase) * 0.44f * envelope
    drawCircle(
        color = CyanBright.copy(alpha = waveAlpha),
        radius = waveRadius,
        center = Offset(size.width * 0.22f, size.height * 0.22f),
        style = Stroke(width = 2.2.dp.toPx()),
    )

    val pulse2 = ((sin(p * 4f * PI.toFloat()) + 1f) * 0.5f) * envelope
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.Transparent,
                HealthCrimson.copy(alpha = pulse2 * 0.18f + impactEnvelope * 0.10f),
            ),
            center = Offset(size.width * 0.5f, size.height * 0.55f),
            radius = size.maxDimension * 0.65f,
        ),
    )
}

private fun DrawScope.drawDiveFiniteOverlay(p: Float, envelope: Float) {
    if (envelope <= 0.01f) return
    for (i in 0 until 6) {
        val progress = (p * 1.8f + i * 0.16f) % 1f
        val startX = size.width * (0.94f - progress * 0.62f)
        val startY = size.height * (0.10f + i * 0.12f + progress * 0.34f)
        val len = size.width * 0.11f
        val isCyan = i % 2 == 1
        drawLine(
            color = (if (isCyan) CyanBright else CopperBright).copy(alpha = (1f - progress) * 0.38f * envelope),
            start = Offset(startX, startY),
            end = Offset(startX - len, startY + len * 0.56f),
            strokeWidth = (if (isCyan) 1.4f else 1.9f).dp.toPx(),
            cap = StrokeCap.Round,
        )
    }

    val jitter = sin(p * 18f)
    val arcPath = Path().apply {
        moveTo(size.width * 0.36f, size.height * 0.62f)
        lineTo(size.width * 0.44f, size.height * (0.55f + jitter * 0.018f))
        lineTo(size.width * 0.53f, size.height * (0.59f - jitter * 0.018f))
        lineTo(size.width * 0.61f, size.height * (0.48f + jitter * 0.022f))
    }
    drawPath(
        path = arcPath,
        color = CyanBright.copy(alpha = 0.46f * envelope),
        style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawTreetopCrashFiniteOverlay(p: Float, impactEnvelope: Float) {
    if (p >= 0.99f) return
    val env = sin(p * PI.toFloat()).coerceIn(0f, 1f)
    for (i in 0 until 8) {
        val prog = (p * 1.25f + i * 0.07f).coerceIn(0f, 1f)
        val sx = size.width * (0.72f - prog * 0.46f + (i % 3) * 0.06f)
        val sy = size.height * (0.28f + prog * 0.44f - (i % 2) * 0.08f)
        drawCircle(
            color = (if (i % 3 == 0) Color.White else HudVipGold).copy(alpha = (1f - prog) * 0.60f * env),
            radius = (1.1f + (i % 2) * 0.45f).dp.toPx(),
            center = Offset(sx, sy),
        )
    }
    if (impactEnvelope > 0.02f) {
        drawRect(color = CopperBright.copy(alpha = impactEnvelope * 0.14f))
    }
}

private fun DrawScope.drawWreckSmokeFiniteOverlay(p: Float, envelope: Float) {
    if (envelope <= 0.01f) return
    // Slow, gentle curling smoke drift rising softly from the wrecked fuselage
    for (i in 0 until 4) {
        val t = (p * 1.15f + i * 0.20f).coerceIn(0f, 1f)
        val cx = size.width * (0.56f + sin(t * 3.2f + i) * 0.03f + t * 0.10f)
        val cy = size.height * (0.46f - t * 0.38f)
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
    val shift = SmoothCineEasing.transform(p) * size.width * 0.09f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF9CD4EE).copy(alpha = 0.09f * envelope),
                Color.Transparent,
            ),
            center = Offset(size.width * 0.26f + shift, size.height * 0.36f),
            radius = size.minDimension * 0.38f,
        ),
        center = Offset(size.width * 0.26f + shift, size.height * 0.36f),
        radius = size.minDimension * 0.38f,
    )
}

private fun DrawScope.drawCabinSunbeamFiniteOverlay(p: Float, envelope: Float) {
    if (envelope <= 0.01f) return
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(
                HudVipGold.copy(alpha = 0.15f * envelope),
                Color.Transparent,
            ),
            start = Offset(0f, 0f),
            end = Offset(size.width * 0.76f, size.height * 0.88f),
        ),
    )
    for (i in 0 until 7) {
        val x = size.width * (0.18f + i * 0.08f + sin(p * 2.5f + i) * 0.02f)
        val y = size.height * (0.24f + ((p + i * 0.14f) % 1f) * 0.50f)
        drawCircle(
            color = HudVipGold.copy(alpha = 0.34f * envelope),
            radius = (1.0f + (i % 2) * 0.45f).dp.toPx(),
            center = Offset(x, y),
        )
    }
}

private fun DrawScope.drawDawnMistFiniteOverlay(p: Float, envelope: Float) {
    if (envelope <= 0.01f) return
    val eased = SmoothCineEasing.transform(p)
    for (i in 0 until 2) {
        val shift = (eased * 0.26f + i * 0.20f) * size.width - size.width * 0.08f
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
    val portalCenter = Offset(size.width * 0.34f, size.height * 0.46f)
    val glowAlpha = if (settled) {
        0.03f + lingeringGlow * 0.12f
    } else {
        0.04f + sin(p * 2f * PI.toFloat()).let { (it + 1f) * 0.5f } * 0.10f
    }
    val glowRadius = size.minDimension * 0.28f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                CyanBright.copy(alpha = glowAlpha),
                CyanEnergy.copy(alpha = glowAlpha * 0.42f),
                Color.Transparent,
            ),
            center = portalCenter,
            radius = glowRadius,
        ),
        center = portalCenter,
        radius = glowRadius,
    )

    if (!settled && p < 0.96f) {
        val env = sin(p * PI.toFloat()).coerceIn(0f, 1f)
        for (i in 0 until 6) {
            val rise = (p * 1.25f + i * 0.16f) % 1f
            val mx = portalCenter.x + sin(rise * 4f + i * 1.1f) * size.width * 0.04f
            val my = size.height * (0.64f - rise * 0.40f)
            drawCircle(
                color = CyanBright.copy(alpha = (1f - rise) * 0.42f * env),
                radius = 1.2.dp.toPx(),
                center = Offset(mx, my),
            )
        }
    }
}
