package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.HudIvory
import com.example.ui.theme.HudRadarBlip
import com.example.ui.theme.HudRadarFoliage
import com.example.ui.theme.HudRadarOliveCenter
import com.example.ui.theme.HudRadarOliveEdge
import com.example.ui.theme.HudRadarOliveMid
import com.example.ui.theme.HudRadarPath
import com.example.ui.theme.HudRadarShelter
import com.example.ui.theme.HudRadarStream
import com.example.ui.theme.LocalGameHapticsEnabled
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Enlarged circular Radar Minimap (Item 6).
 */
@Composable
fun HudRadarMinimap(
    scale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hapticsEnabled = LocalGameHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "radar_press",
    )
    val diameter = 84.dp * scale

    Box(
        modifier = modifier
            .size(diameter)
            .scale(pressScale)
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) {
                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag("hud_radar_minimap"),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            val c = center

            // Drop shadow
            drawCircle(
                color = Color(0x78000000),
                radius = r + 1.5.dp.toPx(),
                center = Offset(c.x, c.y + 1.dp.toPx()),
            )

            val clipCircle = Path().apply {
                addOval(Rect(c.x - r, c.y - r, c.x + r, c.y + r))
            }

            clipPath(clipCircle) {
                // Earthy muted olive terrain radial gradient
                drawCircle(
                    brush = Brush.radialGradient(
                        0f to HudRadarOliveCenter.copy(alpha = 0.90f),
                        0.72f to HudRadarOliveMid.copy(alpha = 0.92f),
                        1f to HudRadarOliveEdge.copy(alpha = 0.96f),
                        center = c,
                        radius = r,
                    ),
                    radius = r,
                    center = c,
                )

                // Range rings
                drawCircle(
                    color = HudIvory.copy(alpha = 0.13f),
                    radius = r * 0.38f,
                    center = c,
                    style = Stroke(width = 0.6.dp.toPx()),
                )
                drawCircle(
                    color = HudIvory.copy(alpha = 0.13f),
                    radius = r * 0.70f,
                    center = c,
                    style = Stroke(width = 0.6.dp.toPx()),
                )

                // Curved forest stream
                val streamPath = Path().apply {
                    moveTo(c.x - r * 0.42f, c.y - r)
                    cubicTo(
                        c.x - r * 0.16f, c.y - r * 0.35f,
                        c.x - r * 0.62f, c.y + r * 0.15f,
                        c.x - r * 0.25f, c.y + r,
                    )
                }
                drawPath(
                    streamPath,
                    color = HudRadarStream.copy(alpha = 0.77f),
                    style = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )

                // Footpath
                val footPath = Path().apply {
                    moveTo(c.x - r * 0.68f, c.y + r * 0.56f)
                    quadraticTo(c.x + r * 0.05f, c.y + r * 0.05f, c.x + r * 0.58f, c.y - r * 0.68f)
                }
                drawPath(
                    footPath,
                    color = HudRadarPath.copy(alpha = 0.69f),
                    style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )

                // Miniature shelter footprint
                rotate(degrees = 36f, pivot = Offset(c.x + r * 0.26f, c.y - r * 0.36f)) {
                    val sx = c.x + r * 0.26f - r * 0.13f
                    val sy = c.y - r * 0.36f - r * 0.08f
                    val sw = r * 0.26f
                    val sh = r * 0.16f
                    drawRect(
                        color = HudRadarShelter.copy(alpha = 0.92f),
                        topLeft = Offset(sx, sy),
                        size = Size(sw, sh),
                    )
                    drawRect(
                        color = HudIvory.copy(alpha = 0.66f),
                        topLeft = Offset(sx, sy),
                        size = Size(sw, sh),
                        style = Stroke(width = 0.7.dp.toPx()),
                    )
                }

                // Foliage markers
                val foliage = listOf(
                    Triple(-0.52f, -0.26f, 0.083f),
                    Triple(-0.62f, 0.10f, 0.071f),
                    Triple(0.45f, 0.21f, 0.083f),
                    Triple(0.33f, 0.50f, 0.071f),
                    Triple(0.60f, -0.07f, 0.071f),
                )
                foliage.forEach { (fx, fy, fr) ->
                    drawCircle(
                        color = HudRadarFoliage.copy(alpha = 0.78f),
                        radius = r * fr,
                        center = Offset(c.x + r * fx, c.y + r * fy),
                    )
                }

                // Target red blip
                val blipPos = Offset(c.x - r * 0.26f, c.y + r * 0.19f)
                drawCircle(color = HudIvory.copy(alpha = 0.86f), radius = 3.0.dp.toPx(), center = blipPos)
                drawCircle(color = HudRadarBlip, radius = 2.1.dp.toPx(), center = blipPos)

                // Player directional arrow
                val arrow = Path().apply {
                    moveTo(c.x, c.y - 4.6.dp.toPx())
                    lineTo(c.x + 3.4.dp.toPx(), c.y + 3.6.dp.toPx())
                    lineTo(c.x, c.y + 1.8.dp.toPx())
                    lineTo(c.x - 3.4.dp.toPx(), c.y + 3.6.dp.toPx())
                    close()
                }
                drawPath(arrow, color = HudIvory)

                // Cardinal inner ticks
                for (i in 0 until 4) {
                    val ang = i * PI / 2.0
                    drawLine(
                        color = HudIvory.copy(alpha = 0.43f),
                        start = Offset(
                            c.x + (cos(ang) * (r - 4.5.dp.toPx())).toFloat(),
                            c.y + (sin(ang) * (r - 4.5.dp.toPx())).toFloat(),
                        ),
                        end = Offset(
                            c.x + (cos(ang) * (r - 1.5.dp.toPx())).toFloat(),
                            c.y + (sin(ang) * (r - 1.5.dp.toPx())).toFloat(),
                        ),
                        strokeWidth = 0.8.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }

            // Sleek double-bevel bezel
            drawCircle(
                color = Color(0xB90A0E12),
                radius = r - 1.dp.toPx(),
                center = c,
                style = Stroke(width = 1.2.dp.toPx()),
            )
            drawCircle(
                color = HudIvory.copy(alpha = 0.61f),
                radius = r,
                center = c,
                style = Stroke(width = 0.9.dp.toPx()),
            )
            drawCircle(
                color = HudIvory.copy(alpha = 0.25f),
                radius = r - 2.3.dp.toPx(),
                center = c,
                style = Stroke(width = 0.6.dp.toPx()),
            )
        }
    }
}
