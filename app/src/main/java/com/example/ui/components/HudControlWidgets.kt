package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.HudIvory
import com.example.ui.theme.HudVipGold
import com.example.ui.theme.LocalGameHapticsEnabled
import com.example.ui.theme.VazirmatnFontFamily
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Bare #F1EDE8 sculpted icon button with ZERO circular background (Items 7, 8, 9, 10, 11, 14).
 */
@Composable
fun HudBareIconButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    iconSize: Dp,
    testTagName: String,
    onClick: () -> Unit,
    activeHighlight: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val hapticsEnabled = LocalGameHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "bare_icon_press",
    )

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .scale(pressScale)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) {
                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag(testTagName),
        contentAlignment = Alignment.Center,
    ) {
        if (activeHighlight) {
            Canvas(modifier = Modifier.size(iconSize + 10.dp)) {
                drawCircle(
                    brush = Brush.radialGradient(
                        0f to HudIvory.copy(alpha = 0.28f),
                        1f to Color.Transparent,
                    ),
                )
            }
        }
        Image(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            colorFilter = ColorFilter.tint(Color.Black.copy(alpha = 0.56f)),
            modifier = Modifier
                .size(iconSize)
                .offset(x = 0.5.dp, y = 1.6.dp),
        )
        Image(
            painter = painterResource(id = iconRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * Tentative Auto-Mode bare icon (Item 12) in bottom-left corner without circular background.
 */
@Composable
fun HudAutoToggleButton(
    enabled: Boolean,
    scale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hapticsEnabled = LocalGameHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "auto_press",
    )
    val ringSize = 20.dp * scale

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .scale(pressScale)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) {
                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag("hud_auto_toggle_button"),
        contentAlignment = Alignment.Center,
    ) {
        if (enabled) {
            Canvas(modifier = Modifier.size(ringSize + 12.dp)) {
                drawCircle(
                    brush = Brush.radialGradient(
                        0f to HudIvory.copy(alpha = 0.30f),
                        1f to Color.Transparent,
                    ),
                )
            }
        }

        Canvas(modifier = Modifier.size(ringSize)) {
            val r = size.minDimension / 2f
            val stroke = 1.4.dp.toPx()

            // Shadow arc
            drawArc(
                color = Color(0x8C000000),
                startAngle = -42f,
                sweepAngle = -285f,
                useCenter = false,
                topLeft = Offset(0f, 1.dp.toPx()),
                size = size,
                style = Stroke(width = stroke + 0.4.dp.toPx(), cap = StrokeCap.Round),
            )

            // Main #F1EDE8 open circular arrow
            drawArc(
                color = if (enabled) HudVipGold else HudIvory,
                startAngle = -42f,
                sweepAngle = -285f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )

            val ang = Math.toRadians(-42.0)
            val ax = center.x + (cos(ang) * r).toFloat()
            val ay = center.y + (sin(ang) * r).toFloat()
            val arrow = Path().apply {
                moveTo(ax + 1.5.dp.toPx(), ay - 3.dp.toPx())
                lineTo(ax - 2.6.dp.toPx(), ay - 1.dp.toPx())
                lineTo(ax + 0.5.dp.toPx(), ay + 2.dp.toPx())
                close()
            }
            drawPath(arrow, color = if (enabled) HudVipGold else HudIvory)
        }

        HudOutlinedText(
            text = "A",
            style = TextStyle(
                fontFamily = VazirmatnFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (8.5f * scale).sp,
            ),
            color = if (enabled) HudVipGold else HudIvory,
            outlineColor = Color(0x99000000),
            outlineWidthDp = 0.8.dp,
            layoutDirection = LayoutDirection.Ltr,
        )
    }
}

/**
 * Interactive Virtual Pixel Joystick (Item 13):
 * Frosted pad with 4-part orbital arc ring, cardinal micro-chevrons, inner guide ring,
 * diagonal ticks, and draggable frosted double-ring thumb puck.
 */
@Composable
fun HudPixelJoystick(
    scale: Float,
    onVectorChange: (dx: Float, dy: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val baseDiameter = 94.dp * scale
    val orbitalPad = 5.dp * scale
    val totalSize = baseDiameter + orbitalPad * 2
    val radiusPx = with(LocalDensity.current) { (baseDiameter / 2f).toPx() }
    val maxTravelPx = radiusPx * 0.66f

    var rawOffset by remember { mutableStateOf(Offset.Zero) }
    val animX by animateFloatAsState(
        targetValue = rawOffset.x,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessHigh),
        label = "joy_x",
    )
    val animY by animateFloatAsState(
        targetValue = rawOffset.y,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessHigh),
        label = "joy_y",
    )

    Box(
        modifier = modifier
            .size(totalSize)
            .pointerInput(maxTravelPx) {
                detectDragGestures(
                    onDragStart = { start ->
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val d = start - c
                        val dist = hypot(d.x, d.y).coerceAtLeast(1f)
                        val clamped = if (dist > maxTravelPx) d * (maxTravelPx / dist) else d
                        rawOffset = clamped
                        onVectorChange(clamped.x / maxTravelPx, clamped.y / maxTravelPx)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val next = rawOffset + dragAmount
                        val dist = hypot(next.x, next.y).coerceAtLeast(1f)
                        val clamped = if (dist > maxTravelPx) next * (maxTravelPx / dist) else next
                        rawOffset = clamped
                        onVectorChange(clamped.x / maxTravelPx, clamped.y / maxTravelPx)
                    },
                    onDragEnd = {
                        rawOffset = Offset.Zero
                        onVectorChange(0f, 0f)
                    },
                    onDragCancel = {
                        rawOffset = Offset.Zero
                        onVectorChange(0f, 0f)
                    },
                )
            }
            .testTag("hud_virtual_joystick"),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = baseDiameter.toPx() / 2f
            val c = center

            // Translucent frosted pad
            drawCircle(
                brush = Brush.radialGradient(
                    0f to Color(0x480E1317),
                    0.68f to Color(0x660C1014),
                    1f to Color(0x92090C10),
                    center = c,
                    radius = r,
                ),
                radius = r,
                center = c,
            )

            // Main circular rim
            drawCircle(
                color = HudIvory.copy(alpha = 0.49f),
                radius = r,
                center = c,
                style = Stroke(width = 0.85.dp.toPx()),
            )

            // Outer 4-part precision orbital ring
            val outerR = r + 3.8.dp.toPx()
            val arcTopLeft = Offset(c.x - outerR, c.y - outerR)
            val arcSize = Size(outerR * 2f, outerR * 2f)
            for (i in 0 until 4) {
                drawArc(
                    color = HudIvory.copy(alpha = 0.52f),
                    startAngle = i * 90f + 13f,
                    sweepAngle = 90f - 26f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 0.7.dp.toPx(), cap = StrokeCap.Round),
                )
            }

            // 4 cardinal outward micro-chevrons
            val chevStroke = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            for (i in 0 until 4) {
                val deg = i * 90f
                val rad = Math.toRadians(deg.toDouble())
                val cx = c.x + (cos(rad) * (outerR + 0.3.dp.toPx())).toFloat()
                val cy = c.y + (sin(rad) * (outerR + 0.3.dp.toPx())).toFloat()
                rotate(degrees = deg, pivot = Offset(cx, cy)) {
                    val chev = Path().apply {
                        moveTo(cx - 1.3.dp.toPx(), cy - 2.8.dp.toPx())
                        lineTo(cx + 1.8.dp.toPx(), cy)
                        lineTo(cx - 1.3.dp.toPx(), cy + 2.8.dp.toPx())
                    }
                    drawPath(chev, color = HudIvory.copy(alpha = 0.80f), style = chevStroke)
                }
            }

            // Inner travel guide ring
            val guideR = r * 0.57f
            drawCircle(
                color = HudIvory.copy(alpha = 0.20f),
                radius = guideR,
                center = c,
                style = Stroke(width = 0.65.dp.toPx()),
            )

            // Faint diagonal orientation ticks
            for (i in 0 until 4) {
                val rad = Math.toRadians(45.0 + i * 90.0)
                drawLine(
                    color = HudIvory.copy(alpha = 0.13f),
                    start = Offset(
                        c.x + (cos(rad) * (guideR + 2.5.dp.toPx())).toFloat(),
                        c.y + (sin(rad) * (guideR + 2.5.dp.toPx())).toFloat(),
                    ),
                    end = Offset(
                        c.x + (cos(rad) * (r - 3.dp.toPx())).toFloat(),
                        c.y + (sin(rad) * (r - 3.dp.toPx())).toFloat(),
                    ),
                    strokeWidth = 0.6.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // Draggable frosted thumb puck
            val puckCenter = Offset(c.x + animX, c.y + animY)
            val kr = r * 0.31f

            drawCircle(
                color = Color(0x69000000),
                radius = kr,
                center = Offset(puckCenter.x, puckCenter.y + 1.dp.toPx()),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    0f to HudIvory.copy(alpha = 0.41f),
                    0.72f to HudIvory.copy(alpha = 0.22f),
                    1f to HudIvory.copy(alpha = 0.14f),
                    center = Offset(puckCenter.x - kr * 0.2f, puckCenter.y - kr * 0.25f),
                    radius = kr,
                ),
                radius = kr,
                center = puckCenter,
            )
            drawCircle(
                color = HudIvory.copy(alpha = 0.82f),
                radius = kr,
                center = puckCenter,
                style = Stroke(width = 1.05.dp.toPx()),
            )
            drawCircle(
                color = HudIvory.copy(alpha = 0.32f),
                radius = kr - 2.5.dp.toPx(),
                center = puckCenter,
                style = Stroke(width = 0.55.dp.toPx()),
            )
            drawCircle(
                color = HudIvory.copy(alpha = 0.51f),
                radius = 1.3.dp.toPx(),
                center = puckCenter,
            )
        }
    }
}
