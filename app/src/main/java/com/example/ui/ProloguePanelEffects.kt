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
import androidx.compose.ui.geometry.Size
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
 * Deep Town-grade motion comic panel renderer:
 * - Spotlight durations match the 2.4s beat cadence (~2.0s for Panels 1-2, ~2.8s-3.6s for Panel 3)
 *   so each panel finishes its signature beat cleanly before the next panel steals focus.
 * - Multi-frame illustrated state transitions for key story beats:
 *   * Act 1 Panel 2: calm teal navigation screen -> cyan pulse strike & red warning lock
 *   * Act 2 Panel 3: two pixel-aligned frames (`2_3` <-> `2_3_blink`) with 2 natural eased blinks
 *   * Act 3 Panel 1: powered-off dark robot -> boot flicker -> warm amber eyes & core power-on
 *   * Act 3 Panel 3: True 3-layer 2.5D parallax (dormant/lit portal background + drifting valley mist
 *     behind Pixel + separate foreground Pixel PNG gliding at independent depth) with faint lingering glow.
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
        // Let the panel fade-in settle briefly before launching its signature beat
        delay(220L)

        // Spotlight duration: Panels 0 & 1 complete cleanly (~2.0s) before the next beat enters at 2.4s!
        val duration = when {
            actIndex == 0 && panelIndex == 0 -> 2000
            actIndex == 0 && panelIndex == 1 -> 2050
            actIndex == 0 && panelIndex == 2 -> 2500
            actIndex == 1 && panelIndex == 0 -> 1950
            actIndex == 1 && panelIndex == 1 -> 2050
            actIndex == 1 && panelIndex == 2 -> 3100
            actIndex == 2 && panelIndex == 0 -> 2050
            actIndex == 2 && panelIndex == 1 -> 2050
            else -> 3600
        }

        beatProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = duration, easing = LinearEasing),
        )

        if (actIndex == 2 && panelIndex == 2) {
            portalAwakenedOnce = 1f
        }
    }

    // Smooth 2-blink sequence for Narenj peeking from ferns (Act 2 Panel 3)
    LaunchedEffect(actIndex, panelIndex, isRevealed) {
        if (actIndex == 1 && panelIndex == 2 && isRevealed) {
            foxBlinkAnim.snapTo(0f)
            delay(700L)
            // Blink 1
            foxBlinkAnim.animateTo(1f, tween(durationMillis = 150, easing = SmoothCineEasing))
            delay(85L)
            foxBlinkAnim.animateTo(0f, tween(durationMillis = 220, easing = SmoothCineEasing))

            delay(1050L)
            // Blink 2
            foxBlinkAnim.animateTo(1f, tween(durationMillis = 150, easing = SmoothCineEasing))
            delay(95L)
            foxBlinkAnim.animateTo(0f, tween(durationMillis = 230, easing = SmoothCineEasing))
        } else {
            foxBlinkAnim.snapTo(0f)
        }
    }

    // Calm, very faint lingering breath ONLY for the final ancient stone portal
    val portalSubtleGlow = if (actIndex == 2 && panelIndex == 2) {
        val transition = rememberInfiniteTransition(label = "portal_lingering_glow")
        val breath by transition.animateFloat(
            initialValue = 0.16f,
            targetValue = 0.34f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5200, easing = SmoothCineEasing),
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
    val impactEnvelope = ((p / 0.18f).coerceIn(0f, 1f)) * (1f - p).pow(1.65f)
    val foxBlinkAlpha = foxBlinkAnim.value.coerceIn(0f, 1f)

    Box(modifier = modifier) {
        when {
            // ACT 1 PANEL 2: Two-frame calm telemetry -> cyan pulse strike + crimson alert lock
            actIndex == 0 && panelIndex == 1 -> {
                val alertAlpha = when {
                    !isRevealed -> 0f
                    p < 0.22f -> 0f
                    p < 0.34f -> ((p - 0.22f) / 0.12f) * 0.92f
                    p < 0.44f -> 0.92f - ((p - 0.34f) / 0.10f) * 0.50f
                    p < 0.58f -> 0.42f + ((p - 0.44f) / 0.14f) * 0.58f
                    else -> 1f
                }
                val shake = if (p in 0.22f..0.75f) sin(p * 28f) * (1f - ((p - 0.22f) / 0.53f)).pow(1.5f) else 0f

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val s = 1.07f - 0.05f * cameraGlide
                            scaleX = s
                            scaleY = s
                            translationX = shake * 8f
                            translationY = cos(p * 22f) * kotlin.math.abs(shake) * 5f
                            rotationZ = shake * 0.8f
                        },
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_prologue_1_2_calm),
                        contentDescription = contentDescription,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (alertAlpha > 0.01f) {
                        Image(
                            painter = painterResource(id = R.drawable.img_prologue_1_2),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = alertAlpha.coerceIn(0f, 1f) },
                        )
                    }
                }
            }

            // ACT 2 PANEL 3: Two aligned images for smooth shy fox blinks looking at crashed ship
            actIndex == 1 && panelIndex == 2 -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val s = 1.05f - 0.03f * cameraGlide
                            scaleX = s
                            scaleY = s
                        },
                ) {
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
            }

            // ACT 3 PANEL 1: Two-frame robot power-off -> warm boot flicker -> awake in sunlit cabin
            actIndex == 2 && panelIndex == 0 -> {
                val wakeAlpha = when {
                    !isRevealed -> 0f
                    p < 0.22f -> 0f
                    p < 0.34f -> ((p - 0.22f) / 0.12f) * 0.55f
                    p < 0.44f -> 0.55f - ((p - 0.34f) / 0.10f) * 0.40f
                    p < 0.66f -> 0.15f + SmoothCineEasing.transform((p - 0.44f) / 0.22f) * 0.85f
                    else -> 1f
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val s = 1.06f - 0.04f * cameraGlide
                            scaleX = s
                            scaleY = s
                        },
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_prologue_3_1_off),
                        contentDescription = contentDescription,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (wakeAlpha > 0.01f) {
                        Image(
                            painter = painterResource(id = R.drawable.img_prologue_3_1),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = wakeAlpha.coerceIn(0f, 1f) },
                        )
                    }
                }
            }

            // ACT 3 PANEL 3: TRUE 3-Layer 2.5D Parallax + 2-heartbeat awakening + faint calm glow
            actIndex == 2 && panelIndex == 2 -> {
                val twoBeatLit = when {
                    !isRevealed -> 0.05f
                    portalAwakenedOnce > 0.5f -> portalSubtleGlow
                    p < 0.10f -> 0.05f
                    p < 0.48f -> {
                        val b1 = sin(((p - 0.10f) / 0.38f) * PI.toFloat()).coerceIn(0f, 1f)
                        0.06f + b1 * 0.78f
                    }
                    p < 0.54f -> 0.14f
                    p < 0.90f -> {
                        val b2 = sin(((p - 0.54f) / 0.36f) * PI.toFloat()).coerceIn(0f, 1f)
                        0.14f + b2 * 0.76f
                    }
                    else -> {
                        val tail = SmoothCineEasing.transform(((p - 0.90f) / 0.10f).coerceIn(0f, 1f))
                        0.14f * (1f - tail) + portalSubtleGlow * tail
                    }
                }

                // Layer 1 (Far): Portal valley background gently pushing closer while drifting left
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val bgScale = 1.01f + 0.045f * cameraGlide
                            scaleX = bgScale
                            scaleY = bgScale
                            translationX = -8f * cameraGlide
                        },
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_prologue_3_3_bg_dormant),
                        contentDescription = contentDescription,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Image(
                        painter = painterResource(id = R.drawable.img_prologue_3_3_bg_lit),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = twoBeatLit.coerceIn(0f, 1f) },
                    )
                }

                // Layer 2 (Midground): Mist ribbon & soft portal shimmer BEHIND Pixel
                if (isRevealed) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawPortalMidgroundDepthOverlay(
                            p = p,
                            settled = portalAwakenedOnce > 0.5f,
                            lingeringGlow = portalSubtleGlow,
                        )
                    }
                }

                // Layer 3 (Foreground): Pixel PNG gliding at independent depth/speed
                Image(
                    painter = painterResource(id = R.drawable.img_prologue_3_3_fg),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val fgScale = 1.07f - 0.055f * cameraGlide
                            scaleX = fgScale
                            scaleY = fgScale
                            translationX = 16f * (1f - cameraGlide) - 4f * cameraGlide
                            translationY = 4f * (1f - cameraGlide)
                        },
                )
            }

            // Standard single-image panels with clean 2.0s spotlight camera motion
            else -> {
                Image(
                    painter = painterResource(id = drawableRes),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            when {
                                !isRevealed -> {
                                    scaleX = 1.04f
                                    scaleY = 1.04f
                                }
                                actIndex == 0 && panelIndex == 0 -> {
                                    // Scout ship visibly glides forward from upper-left to right-center
                                    val s = 1.11f - 0.08f * cameraGlide
                                    scaleX = s
                                    scaleY = s
                                    translationX = -26f * (1f - cameraGlide)
                                    translationY = 6f * (1f - cameraGlide)
                                }
                                actIndex == 0 && panelIndex == 2 -> {
                                    val s = 1.10f - 0.07f * cameraGlide
                                    scaleX = s
                                    scaleY = s
                                    translationX = -16f * (1f - cameraGlide) + sin(p * 20f) * impactEnvelope * 4f
                                    translationY = 14f * (1f - cameraGlide)
                                }
                                actIndex == 1 && panelIndex == 0 -> {
                                    val crashShake = sin(p * 24f) * impactEnvelope
                                    val s = 1.10f - 0.07f * cameraGlide
                                    scaleX = s
                                    scaleY = s
                                    translationX = crashShake * 11f
                                    translationY = cos(p * 20f) * impactEnvelope * 7f
                                    rotationZ = crashShake * 1.2f
                                }
                                actIndex == 1 && panelIndex == 1 -> {
                                    val s = 1.09f - 0.06f * cameraGlide
                                    scaleX = s
                                    scaleY = s
                                    translationY = -8f * (1f - cameraGlide)
                                }
                                else -> {
                                    // Act 3 Panel 2: smooth dawn walk pan
                                    val s = 1.09f - 0.06f * cameraGlide
                                    scaleX = s
                                    scaleY = s
                                    translationX = 18f * (1f - cameraGlide)
                                }
                            }
                        },
                )
            }
        }

        // Foreground atmospheric overlays (skip Act 3 Panel 3 because its mist sits behind Pixel)
        if (isRevealed && !(actIndex == 2 && panelIndex == 2)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                when {
                    actIndex == 0 && panelIndex == 0 -> drawOrbitFiniteOverlay(p, fadeEnvelope)
                    actIndex == 0 && panelIndex == 1 -> drawNavLockPulseRingOverlay(p)
                    actIndex == 0 && panelIndex == 2 -> drawDiveFiniteOverlay(p, fadeEnvelope)
                    actIndex == 1 && panelIndex == 0 -> drawTreetopCrashFiniteOverlay(p, impactEnvelope)
                    actIndex == 1 && panelIndex == 1 -> drawWreckSmokeFiniteOverlay(p, fadeEnvelope)
                    actIndex == 1 && panelIndex == 2 -> drawMoonlitFernMistOverlay(p, fadeEnvelope)
                    actIndex == 2 && panelIndex == 0 -> drawCabinSunbeamFiniteOverlay(p, fadeEnvelope)
                    actIndex == 2 && panelIndex == 1 -> drawDawnMistFiniteOverlay(p, fadeEnvelope)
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
            color = Color.White.copy(alpha = twinkle * 0.55f),
            radius = 1.1.dp.toPx() + twinkle * 0.7.dp.toPx(),
            center = Offset(size.width * nx, size.height * ny),
        )
    }
}

private fun DrawScope.drawNavLockPulseRingOverlay(p: Float) {
    // Sync cyan shockwave ring exactly with the calm -> alert flash at p = 0.22..0.75
    if (p !in 0.22f..0.80f) return
    val waveP = ((p - 0.22f) / 0.58f).coerceIn(0f, 1f)
    val eased = SmoothCineEasing.transform(waveP)
    val waveAlpha = sin(waveP * PI.toFloat()).coerceIn(0f, 1f) * 0.55f
    drawCircle(
        color = CyanBright.copy(alpha = waveAlpha),
        radius = size.minDimension * (0.12f + eased * 0.65f),
        center = Offset(size.width * 0.18f, size.height * 0.28f),
        style = Stroke(width = 2.2.dp.toPx()),
    )
}

private fun DrawScope.drawDiveFiniteOverlay(p: Float, envelope: Float) {
    if (envelope <= 0.01f) return
    for (i in 0 until 6) {
        val progress = (p * 1.6f + i * 0.16f) % 1f
        val startX = size.width * (0.94f - progress * 0.62f)
        val startY = size.height * (0.10f + i * 0.12f + progress * 0.34f)
        val len = size.width * 0.11f
        val isCyan = i % 2 == 1
        drawLine(
            color = (if (isCyan) CyanBright else CopperBright).copy(alpha = (1f - progress) * 0.40f * envelope),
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
        color = CyanBright.copy(alpha = 0.48f * envelope),
        style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawTreetopCrashFiniteOverlay(p: Float, impactEnvelope: Float) {
    if (p >= 0.99f) return
    val env = sin(p * PI.toFloat()).coerceIn(0f, 1f)
    for (i in 0 until 7) {
        val prog = (p * 1.2f + i * 0.08f).coerceIn(0f, 1f)
        val sx = size.width * (0.72f - prog * 0.45f + (i % 3) * 0.06f)
        val sy = size.height * (0.28f + prog * 0.44f - (i % 2) * 0.08f)
        drawCircle(
            color = (if (i % 3 == 0) Color.White else HudVipGold).copy(alpha = (1f - prog) * 0.58f * env),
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
    for (i in 0 until 4) {
        val t = (p * 1.15f + i * 0.20f).coerceIn(0f, 1f)
        val cx = size.width * (0.56f + sin(t * 3.2f + i) * 0.03f + t * 0.10f)
        val cy = size.height * (0.46f - t * 0.38f)
        val r = size.minDimension * (0.06f + t * 0.09f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFC2D0DC).copy(alpha = (1f - t) * 0.22f * envelope),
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
    val shift = SmoothCineEasing.transform(p) * size.width * 0.08f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF9CD4EE).copy(alpha = 0.09f * envelope),
                Color.Transparent,
            ),
            center = Offset(size.width * 0.26f + shift, size.height * 0.36f),
            radius = size.minDimension * 0.36f,
        ),
        center = Offset(size.width * 0.26f + shift, size.height * 0.36f),
        radius = size.minDimension * 0.36f,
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
                    Color(0xFFEAF4F8).copy(alpha = 0.17f * envelope),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.42f + shift, cy),
                radius = size.width * 0.34f,
            ),
            topLeft = Offset(size.width * 0.08f + shift, cy - size.height * 0.09f),
            size = Size(size.width * 0.68f, size.height * 0.18f),
        )
    }
}

private fun DrawScope.drawPortalMidgroundDepthOverlay(
    p: Float,
    settled: Boolean,
    lingeringGlow: Float,
) {
    // Drifting dawn mist passing BEHIND Pixel & in front of the portal arch
    val mistEnv = if (settled) 0f else sin(p * PI.toFloat()).coerceIn(0f, 1f)
    if (mistEnv > 0.01f) {
        val shift = SmoothCineEasing.transform(p) * size.width * 0.18f
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFF6EFE0).copy(alpha = 0.18f * mistEnv),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.38f + shift, size.height * 0.72f),
                radius = size.width * 0.36f,
            ),
            topLeft = Offset(size.width * 0.04f + shift, size.height * 0.61f),
            size = Size(size.width * 0.70f, size.height * 0.22f),
        )
    }

    // Very subtle, calm turquoise glow inside the stone portal arch ("یک تابش خیلی کم در دروازه بماند")
    val portalCenter = Offset(size.width * 0.35f, size.height * 0.44f)
    val glowAlpha = if (settled) {
        0.03f + lingeringGlow * 0.12f
    } else {
        0.04f + sin(p * 2f * PI.toFloat()).let { (it + 1f) * 0.5f } * 0.11f
    }
    val glowRadius = size.minDimension * 0.28f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                CyanBright.copy(alpha = glowAlpha),
                CyanEnergy.copy(alpha = glowAlpha * 0.40f),
                Color.Transparent,
            ),
            center = portalCenter,
            radius = glowRadius,
        ),
        center = portalCenter,
        radius = glowRadius,
    )

    // Finite soft turquoise rune sparks during initial 2-beat awakening only
    if (!settled && p < 0.96f) {
        val env = sin(p * PI.toFloat()).coerceIn(0f, 1f)
        for (i in 0 until 6) {
            val rise = (p * 1.25f + i * 0.16f) % 1f
            val mx = portalCenter.x + sin(rise * 4f + i * 1.1f) * size.width * 0.04f
            val my = size.height * (0.64f - rise * 0.40f)
            drawCircle(
                color = CyanBright.copy(alpha = (1f - rise) * 0.44f * env),
                radius = 1.2.dp.toPx(),
                center = Offset(mx, my),
            )
        }
    }
}
