package com.example.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.FgStudioVectorLogo
import com.example.ui.components.GameDustMotesLayer
import com.example.ui.theme.BorderCopper
import com.example.ui.theme.CopperBright
import com.example.ui.theme.CyanBright
import com.example.ui.theme.CyanEnergy
import com.example.ui.theme.IvoryMuted
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

/**
 * Stage 1 (Phase 0) redesigned Studio Splash Screen — "Telemetry Scanline Boot" (Option 2).
 *
 * Features:
 * - Seamless deep Obsidian-Navy full-bleed backdrop (#030916 -> #02060E)
 * - Subtle telemetry dot-matrix grid + center CyanEnergy radial bloom
 * - 4 chamfered weathered-copper corner brackets inside safe insets
 * - Recreated background-free vector FG Studio emblem & wordmark + cyan scanline sweep
 * - Responsive bottom progress line & skip-on-tap interaction
 */
@Composable
fun StudioSplashScreen(
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
    previewProgress: Float? = null,
) {
    val bracketAlphaAnim = remember { Animatable(previewProgress?.coerceIn(0f, 1f) ?: 0f) }
    val logoAlphaAnim = remember { Animatable(previewProgress?.coerceIn(0f, 1f) ?: 0f) }
    val logoScaleAnim = remember { Animatable(if (previewProgress != null) 1f else 0.93f) }
    val scanAnim = remember { Animatable(previewProgress ?: 0f) }
    val bootProgressAnim = remember { Animatable(previewProgress?.coerceIn(0f, 1f) ?: 0f) }

    if (previewProgress == null) {
        LaunchedEffect(Unit) {
            launch {
                bracketAlphaAnim.animateTo(1f, tween(durationMillis = 420, easing = FastOutSlowInEasing))
            }
            launch {
                logoAlphaAnim.animateTo(1f, tween(durationMillis = 620, delayMillis = 120, easing = FastOutSlowInEasing))
            }
            launch {
                logoScaleAnim.animateTo(1f, tween(durationMillis = 720, delayMillis = 120, easing = FastOutSlowInEasing))
            }
            launch {
                scanAnim.animateTo(1.15f, tween(durationMillis = 1_350, delayMillis = 420, easing = FastOutSlowInEasing))
            }
            launch {
                bootProgressAnim.animateTo(1f, tween(durationMillis = 2_900, easing = LinearEasing))
            }
        }
    }

    val bracketAlpha = previewProgress?.let { (it * 3f).coerceIn(0f, 1f) } ?: bracketAlphaAnim.value
    val logoAlpha = previewProgress?.let { (it * 2.2f).coerceIn(0f, 1f) } ?: logoAlphaAnim.value
    val logoScale = previewProgress?.let { 0.94f + 0.06f * it.coerceIn(0f, 1f) } ?: logoScaleAnim.value
    val scanPos = previewProgress ?: scanAnim.value
    val bootProgress = previewProgress?.coerceIn(0f, 1f) ?: bootProgressAnim.value

    val interactionSource = remember { MutableInteractionSource() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF071526),
                        Color(0xFF030916),
                        Color(0xFF01050C),
                    ),
                ),
            ),
    ) {
        val uiScale = (maxHeight / 380.dp).coerceIn(0.84f, 1.38f)
        val emblemSize = (104f * uiScale).dp

        // Full-screen tap-to-skip target kept as a sibling behind UI so child semantics & testTags stay accessible
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onSkip,
                )
                .testTag("studio_splash_box"),
        )

        // 1. Subtle telemetry dot matrix + central radial cyan pulse bloom
        TelemetryBackdropLayer(
            scanProgress = scanPos,
            glowAlpha = 0.20f * logoAlpha,
        )

        // Subtle floating dust motes (kept calm and sparse for premium restraint)
        GameDustMotesLayer(
            count = 14,
            modifier = Modifier.alpha(0.55f * logoAlpha),
        )

        // 2. Safe-area padded foreground stage (copper corner brackets + logo + bottom telemetry bar)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 18.dp),
        ) {
            // Chamfered copper corner brackets framing the telemetry viewport
            CopperCornerBracketsOverlay(
                alpha = bracketAlpha,
                modifier = Modifier.fillMaxSize(),
            )

            // Centerpiece: Transparent recreated FG Studio vector logo + cyan scanline sweep
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = (28f * uiScale).dp)
                    .scale(logoScale)
                    .alpha(logoAlpha)
                    .testTag("studio_splash_logo"),
                contentAlignment = Alignment.Center,
            ) {
                FgStudioVectorLogo(
                    contentDescription = stringResource(R.string.splash_cd_fg_studio),
                    emblemSize = emblemSize,
                    showSubtitle = true,
                    scanGlowProgress = scanPos,
                )

                // Horizontal cyan laser scanline sweeping cleanly across the emblem/wordmark
                if (scanPos in 0.02f..1.05f) {
                    Canvas(
                        modifier = Modifier
                            .matchParentSize(),
                    ) {
                        val yPos = (scanPos.coerceIn(0f, 1f)) * size.height
                        val fadeEdge = when {
                            scanPos < 0.12f -> scanPos / 0.12f
                            scanPos > 0.90f -> (1.05f - scanPos) / 0.15f
                            else -> 1f
                        }.coerceIn(0f, 1f)

                        // Soft horizontally-feathered glow aura around scanline (no rectangular side edges)
                        val auraLayers = listOf(
                            22.dp.toPx() to 0.06f,
                            11.dp.toPx() to 0.12f,
                            4.5.dp.toPx() to 0.28f,
                        )
                        for ((auraWidth, auraAlpha) in auraLayers) {
                            drawLine(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        CyanEnergy.copy(alpha = auraAlpha * fadeEdge),
                                        CyanBright.copy(alpha = auraAlpha * 1.2f * fadeEdge),
                                        CyanEnergy.copy(alpha = auraAlpha * fadeEdge),
                                        Color.Transparent,
                                    ),
                                ),
                                start = Offset(0f, yPos),
                                end = Offset(size.width, yPos),
                                strokeWidth = auraWidth,
                                cap = StrokeCap.Round,
                            )
                        }

                        // Crisp cyan core scanline
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    CyanEnergy.copy(alpha = 0.85f * fadeEdge),
                                    CyanBright.copy(alpha = 0.95f * fadeEdge),
                                    CyanEnergy.copy(alpha = 0.85f * fadeEdge),
                                    Color.Transparent,
                                ),
                            ),
                            start = Offset(0f, yPos),
                            end = Offset(size.width, yPos),
                            strokeWidth = 1.6.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }

            // Bottom telemetry boot progress bar + minimal status & tap-to-skip caption
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = (300f * uiScale).dp)
                    .padding(bottom = 4.dp)
                    .alpha((logoAlpha * 1.1f).coerceIn(0f, 1f)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(R.string.splash_status_booting),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = (11.5f * uiScale.coerceAtMost(1.15f)).sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = TextSecondary,
                )

                // Thin chamfered-style copper & cyan progress track
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .testTag("studio_splash_progress"),
                ) {
                    val trackH = size.height
                    // Track background
                    drawRect(
                        color = Color(0xFF152436),
                        topLeft = Offset.Zero,
                        size = Size(size.width, trackH),
                    )
                    // Copper border cap ticks at both ends
                    drawRect(
                        color = BorderCopper.copy(alpha = 0.8f),
                        topLeft = Offset.Zero,
                        size = Size(2.dp.toPx(), trackH),
                    )
                    drawRect(
                        color = BorderCopper.copy(alpha = 0.8f),
                        topLeft = Offset(size.width - 2.dp.toPx(), 0f),
                        size = Size(2.dp.toPx(), trackH),
                    )
                    // Active cyan-copper fill
                    val fillW = (size.width * bootProgress).coerceIn(0f, size.width)
                    if (fillW > 0f) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    CopperBright.copy(alpha = 0.75f),
                                    CyanEnergy,
                                    CyanBright,
                                ),
                                startX = 0f,
                                endX = fillW.coerceAtLeast(1f),
                            ),
                            topLeft = Offset.Zero,
                            size = Size(fillW, trackH),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(1.dp))

                Text(
                    text = stringResource(R.string.splash_tap_to_skip),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = (10.5f * uiScale.coerceAtMost(1.12f)).sp,
                    ),
                    color = IvoryMuted.copy(alpha = 0.58f),
                    modifier = Modifier.testTag("studio_splash_skip_hint"),
                )
            }
        }
    }
}

@Composable
private fun TelemetryBackdropLayer(
    scanProgress: Float,
    glowAlpha: Float,
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        // Subtle telemetry dot matrix
        val step = 28.dp.toPx()
        val dotRadius = 1.dp.toPx()
        val dotColor = Color(0xFF5CA8D6).copy(alpha = 0.08f)
        var x = step * 0.5f
        while (x < size.width) {
            var y = step * 0.5f
            while (y < size.height) {
                drawCircle(color = dotColor, radius = dotRadius, center = Offset(x, y))
                y += step
            }
            x += step
        }

        // Faint horizontal telemetry horizon guideline behind emblem
        val horizonY = size.height * 0.45f
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    CyanEnergy.copy(alpha = glowAlpha * 0.45f),
                    Color.Transparent,
                ),
            ),
            start = Offset(size.width * 0.08f, horizonY),
            end = Offset(size.width * 0.92f, horizonY),
            strokeWidth = 1.dp.toPx(),
        )

        // Central radial CyanEnergy bloom breathing subtly with scanline
        val pulseBoost = if (scanProgress in 0f..1f) 0.08f else 0f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    CyanEnergy.copy(alpha = (glowAlpha + pulseBoost).coerceIn(0f, 0.34f)),
                    Color(0xFF145DA0).copy(alpha = glowAlpha * 0.45f),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.5f, size.height * 0.44f),
                radius = size.minDimension * 0.56f,
            ),
            radius = size.minDimension * 0.56f,
            center = Offset(size.width * 0.5f, size.height * 0.44f),
        )
    }
}

@Composable
private fun CopperCornerBracketsOverlay(
    alpha: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        if (alpha <= 0.01f) return@Canvas
        val len = 26.dp.toPx()
        val chamfer = 8.dp.toPx()
        val strokeW = 1.6.dp.toPx()
        val copperStroke = CopperBright.copy(alpha = 0.72f * alpha)
        val dimCopper = BorderCopper.copy(alpha = 0.42f * alpha)
        val tickColor = CyanEnergy.copy(alpha = 0.65f * alpha)

        val w = size.width
        val h = size.height

        // Top-Left chamfered bracket
        val tl = Path().apply {
            moveTo(0f, len)
            lineTo(0f, chamfer)
            lineTo(chamfer, 0f)
            lineTo(len, 0f)
        }
        drawPath(tl, color = copperStroke, style = Stroke(width = strokeW, cap = StrokeCap.Square))

        // Top-Right chamfered bracket
        val tr = Path().apply {
            moveTo(w - len, 0f)
            lineTo(w - chamfer, 0f)
            lineTo(w, chamfer)
            lineTo(w, len)
        }
        drawPath(tr, color = copperStroke, style = Stroke(width = strokeW, cap = StrokeCap.Square))

        // Bottom-Left chamfered bracket
        val bl = Path().apply {
            moveTo(0f, h - len)
            lineTo(0f, h - chamfer)
            lineTo(chamfer, h)
            lineTo(len, h)
        }
        drawPath(bl, color = copperStroke, style = Stroke(width = strokeW, cap = StrokeCap.Square))

        // Bottom-Right chamfered bracket
        val br = Path().apply {
            moveTo(w - len, h)
            lineTo(w - chamfer, h)
            lineTo(w, h - chamfer)
            lineTo(w, h - len)
        }
        drawPath(br, color = copperStroke, style = Stroke(width = strokeW, cap = StrokeCap.Square))

        // Subtle secondary inner tick marks & cyan calibration dots
        val inset = 6.dp.toPx()
        val tickLen = 8.dp.toPx()
        drawLine(dimCopper, Offset(len + 6.dp.toPx(), 0f), Offset(len + 6.dp.toPx() + tickLen, 0f), strokeWidth = 1.dp.toPx())
        drawLine(dimCopper, Offset(w - len - 6.dp.toPx() - tickLen, 0f), Offset(w - len - 6.dp.toPx(), 0f), strokeWidth = 1.dp.toPx())
        drawCircle(tickColor, radius = 1.6.dp.toPx(), center = Offset(inset, inset))
        drawCircle(tickColor, radius = 1.6.dp.toPx(), center = Offset(w - inset, inset))
        drawCircle(tickColor, radius = 1.6.dp.toPx(), center = Offset(inset, h - inset))
        drawCircle(tickColor, radius = 1.6.dp.toPx(), center = Offset(w - inset, h - inset))
    }
}
