package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.HudIvory
import com.example.ui.theme.LocalGameHapticsEnabled
import com.example.ui.theme.VazirmatnFontFamily

@Composable
fun HudCleanText(
    text: String,
    fontSize: TextUnit,
    fontWeight: FontWeight = FontWeight.SemiBold,
    color: Color = HudIvory,
    layoutDirection: LayoutDirection = LayoutDirection.Rtl,
    modifier: Modifier = Modifier,
) {
    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        Text(
            text = text,
            style = TextStyle(
                fontFamily = VazirmatnFontFamily,
                fontWeight = fontWeight,
                fontSize = fontSize,
                shadow = Shadow(
                    color = Color(0xC0000000),
                    offset = Offset(0f, 1.5f),
                    blurRadius = 3f,
                ),
            ),
            color = color,
            maxLines = 1,
            softWrap = false,
            modifier = modifier,
        )
    }
}

@DrawableRes
fun resolveCharacterBackpackItemIcon(itemId: String): Int? = when (itemId) {
    "wooden_club", "stone_spear" -> R.drawable.ic_hud_sword
    "stone_axe" -> R.drawable.ic_hud_axe
    "stone_pickaxe" -> R.drawable.ic_hud_pickaxe
    "stone_shovel" -> R.drawable.ic_hud_shovel
    "stone_sickle" -> R.drawable.ic_hud_craft
    else -> null
}

@Composable
fun CharacterBackpackItemGlyph(
    itemId: String,
    iconDescription: String?,
    alpha: Float,
    modifier: Modifier = Modifier,
) {
    val drawableRes = resolveCharacterBackpackItemIcon(itemId)
    if (drawableRes != null) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = iconDescription,
            alpha = alpha,
            contentScale = ContentScale.Fit,
            modifier = modifier,
        )
        return
    }

    val tint = HudIvory.copy(alpha = alpha)
    val shadowTint = HudIvory.copy(alpha = alpha * 0.52f)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeThin = (w * 0.075f).coerceAtLeast(1.2.dp.toPx())

        when (itemId) {
            "branch" -> {
                drawLine(
                    color = tint,
                    start = Offset(w * 0.16f, h * 0.84f),
                    end = Offset(w * 0.84f, h * 0.16f),
                    strokeWidth = w * 0.13f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.44f, h * 0.56f),
                    end = Offset(w * 0.30f, h * 0.24f),
                    strokeWidth = w * 0.085f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = shadowTint,
                    start = Offset(w * 0.62f, h * 0.38f),
                    end = Offset(w * 0.82f, h * 0.48f),
                    strokeWidth = w * 0.07f,
                    cap = StrokeCap.Round,
                )
            }

            "flint" -> {
                val shard = Path().apply {
                    moveTo(w * 0.50f, h * 0.10f)
                    lineTo(w * 0.82f, h * 0.44f)
                    lineTo(w * 0.66f, h * 0.88f)
                    lineTo(w * 0.28f, h * 0.84f)
                    lineTo(w * 0.18f, h * 0.46f)
                    close()
                }
                drawPath(shard, color = tint)
                val facet = Path().apply {
                    moveTo(w * 0.50f, h * 0.14f)
                    lineTo(w * 0.54f, h * 0.85f)
                    lineTo(w * 0.65f, h * 0.85f)
                    lineTo(w * 0.78f, h * 0.45f)
                    close()
                }
                drawPath(facet, color = Color(0x38080A0D))
            }

            "fiber" -> {
                for (dx in listOf(-0.18f, 0f, 0.18f)) {
                    val blade = Path().apply {
                        moveTo(w * (0.50f + dx * 0.45f), h * 0.86f)
                        quadraticTo(
                            w * (0.50f + dx * 1.15f),
                            h * 0.48f,
                            w * (0.50f + dx * 1.75f),
                            h * (0.14f + kotlin.math.abs(dx) * 0.35f),
                        )
                    }
                    drawPath(
                        blade,
                        color = tint,
                        style = Stroke(width = strokeThin * 1.25f, cap = StrokeCap.Round),
                    )
                }
                drawLine(
                    color = shadowTint,
                    start = Offset(w * 0.34f, h * 0.72f),
                    end = Offset(w * 0.66f, h * 0.72f),
                    strokeWidth = strokeThin * 1.15f,
                    cap = StrokeCap.Round,
                )
            }

            "rope", "rope_trap", "sinew" -> {
                drawOval(
                    color = tint,
                    topLeft = Offset(w * 0.18f, h * 0.22f),
                    size = Size(w * 0.64f, h * 0.56f),
                    style = Stroke(width = w * 0.12f),
                )
                drawOval(
                    color = shadowTint,
                    topLeft = Offset(w * 0.28f, h * 0.32f),
                    size = Size(w * 0.44f, h * 0.36f),
                    style = Stroke(width = strokeThin),
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.70f, h * 0.68f),
                    end = Offset(w * 0.86f, h * 0.88f),
                    strokeWidth = w * 0.11f,
                    cap = StrokeCap.Round,
                )
            }

            "wood", "plank", "bark" -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.14f, h * 0.30f),
                    size = Size(w * 0.72f, h * 0.40f),
                    cornerRadius = CornerRadius(w * 0.12f, h * 0.18f),
                )
                drawOval(
                    color = Color(0x45080A0D),
                    topLeft = Offset(w * 0.16f, h * 0.32f),
                    size = Size(w * 0.18f, h * 0.36f),
                )
            }

            "stone", "clay" -> {
                val rock = Path().apply {
                    moveTo(w * 0.26f, h * 0.30f)
                    lineTo(w * 0.64f, h * 0.20f)
                    lineTo(w * 0.86f, h * 0.50f)
                    lineTo(w * 0.72f, h * 0.82f)
                    lineTo(w * 0.20f, h * 0.78f)
                    lineTo(w * 0.14f, h * 0.48f)
                    close()
                }
                drawPath(rock, color = tint)
            }

            else -> {
                drawCircle(
                    color = tint,
                    radius = w * 0.28f,
                    center = Offset(w * 0.5f, h * 0.5f),
                )
                drawCircle(
                    color = shadowTint,
                    radius = w * 0.38f,
                    center = Offset(w * 0.5f, h * 0.5f),
                    style = Stroke(width = strokeThin),
                )
            }
        }
    }
}

fun buildChamferPath(width: Float, height: Float, chamfer: Float): Path {
    val c = chamfer.coerceAtMost(minOf(width, height) * 0.45f)
    return Path().apply {
        moveTo(c, 0f)
        lineTo(width - c, 0f)
        lineTo(width, c)
        lineTo(width, height - c)
        lineTo(width - c, height)
        lineTo(c, height)
        lineTo(0f, height - c)
        lineTo(0f, c)
        close()
    }
}

@Composable
fun ChamferedHudSurface(
    chamfer: Dp = 7.dp,
    fillColor: Color = Color.Transparent,
    fillBrush: Brush? = null,
    outerBorderColor: Color,
    outerBorderWidth: Dp = 0.85.dp,
    innerBorderColor: Color? = null,
    innerBorderWidth: Dp = 0.55.dp,
    innerInsetDp: Dp = 3.2.dp,
    cornerTicksColor: Color? = null,
    centerRadialHighlight: Color? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val cPx = chamfer.toPx()
            val outer = buildChamferPath(size.width, size.height, cPx)
            if (fillBrush != null) {
                drawPath(outer, brush = fillBrush)
            } else {
                drawPath(outer, color = fillColor)
            }

            if (centerRadialHighlight != null) {
                clipPath(outer) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(centerRadialHighlight, Color.Transparent),
                            center = Offset(size.width * 0.5f, size.height * 0.45f),
                            radius = size.maxDimension * 0.58f,
                        ),
                    )
                }
            }

            drawPath(outer, color = outerBorderColor, style = Stroke(width = outerBorderWidth.toPx()))

            if (innerBorderColor != null) {
                val inset = innerInsetDp.toPx()
                if (size.width > inset * 3f && size.height > inset * 3f) {
                    val innerC = (cPx - inset * 0.65f).coerceAtLeast(1.5.dp.toPx())
                    val innerPath = Path().apply {
                        val l = inset
                        val t = inset
                        val r = size.width - inset
                        val b = size.height - inset
                        moveTo(l + innerC, t)
                        lineTo(r - innerC, t)
                        lineTo(r, t + innerC)
                        lineTo(r, b - innerC)
                        lineTo(r - innerC, b)
                        lineTo(l + innerC, b)
                        lineTo(l, b - innerC)
                        lineTo(l, t + innerC)
                        close()
                    }
                    drawPath(innerPath, color = innerBorderColor, style = Stroke(width = innerBorderWidth.toPx()))
                }
            }

            if (cornerTicksColor != null) {
                val pad = 5.2.dp.toPx()
                val len = 3.6.dp.toPx()
                val stroke = 0.7.dp.toPx()
                drawLine(cornerTicksColor, Offset(pad, pad), Offset(pad + len, pad), stroke)
                drawLine(cornerTicksColor, Offset(pad, pad), Offset(pad, pad + len), stroke)
                drawLine(
                    cornerTicksColor,
                    Offset(size.width - pad - len, size.height - pad),
                    Offset(size.width - pad, size.height - pad),
                    stroke,
                )
                drawLine(
                    cornerTicksColor,
                    Offset(size.width - pad, size.height - pad - len),
                    Offset(size.width - pad, size.height - pad),
                    stroke,
                )
            }
        }
        content()
    }
}

@Composable
fun SlantedHudMetricBar(
    ratio: Float,
    fillTopColor: Color,
    fillBottomColor: Color,
    highlightColor: Color,
    trackColor: Color = Color(0xF20D1116),
    slant: Dp = 7.5.dp,
    leftValueText: String? = null,
    rightValueOrLabelText: String? = null,
    scale: Float = 1f,
    modifier: Modifier = Modifier,
) {
    val clamped = ratio.coerceIn(0f, 1f)
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val slantPx = slant.toPx().coerceAtMost(size.width * 0.25f)
            val trackPath = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width - slantPx, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(trackPath, color = trackColor)
            clipPath(trackPath) {
                val fillW = size.width * clamped
                if (fillW > 0f) {
                    drawRect(
                        brush = Brush.verticalGradient(listOf(fillTopColor, fillBottomColor)),
                        size = Size(fillW, size.height),
                    )
                    drawRect(
                        color = highlightColor.copy(alpha = 0.45f),
                        size = Size(fillW, 1.2.dp.toPx()),
                    )
                }
            }
            drawPath(
                trackPath,
                color = HudIvory.copy(alpha = 0.22f),
                style = Stroke(width = 0.75.dp.toPx()),
            )
        }

        if (leftValueText != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 8.dp * scale),
            ) {
                HudCleanText(
                    text = leftValueText,
                    fontSize = (8.0f * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = HudIvory,
                    layoutDirection = LayoutDirection.Ltr,
                )
            }
        }

        if (rightValueOrLabelText != null) {
            val isNumericRatio = rightValueOrLabelText.any { it == '/' }
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 11.dp * scale),
            ) {
                HudCleanText(
                    text = rightValueOrLabelText,
                    fontSize = (if (isNumericRatio) 7.9f else 8.3f).times(scale).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = HudIvory,
                    layoutDirection = if (isNumericRatio) LayoutDirection.Ltr else LayoutDirection.Rtl,
                )
            }
        }
    }
}

enum class OrbitalPedestalLayer {
    BACK,
    FRONT,
}

@Composable
fun PixelOrbitalPedestal(
    scale: Float,
    layer: OrbitalPedestalLayer? = null,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rx = (size.width * 0.46f).coerceAtLeast(10f)
        val ry = (size.height * 0.40f).coerceAtLeast(4f)
        val arcRect = Rect(cx - rx, cy - ry, cx + rx, cy + ry)
        val stroke = Stroke(width = (0.72.dp * scale).toPx(), join = StrokeJoin.Round)
        val arcColor = HudIvory.copy(alpha = 0.44f)

        fun drawDiamondPoint(px: Float, py: Float, r: Float, alpha: Float) {
            val d = Path().apply {
                moveTo(px, py - r)
                lineTo(px + r, py)
                lineTo(px, py + r)
                lineTo(px - r, py)
                close()
            }
            drawPath(d, color = HudIvory.copy(alpha = alpha))
        }

        val dr = 2.0.dp.toPx() * scale

        if (layer == null || layer == OrbitalPedestalLayer.BACK) {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x8A000000), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = rx * 0.78f,
                ),
                topLeft = Offset(cx - rx * 0.78f, cy - ry * 0.78f),
                size = Size(rx * 1.56f, ry * 1.56f),
            )
            listOf(192f, 282f).forEach { startAngle ->
                drawArc(
                    color = arcColor,
                    startAngle = startAngle,
                    sweepAngle = 66f,
                    useCenter = false,
                    topLeft = arcRect.topLeft,
                    size = arcRect.size,
                    style = stroke,
                )
            }
            drawDiamondPoint(cx, cy - ry, dr * 0.78f, 0.52f)
        }

        if (layer == null || layer == OrbitalPedestalLayer.FRONT) {
            listOf(12f, 102f).forEach { startAngle ->
                drawArc(
                    color = arcColor,
                    startAngle = startAngle,
                    sweepAngle = 66f,
                    useCenter = false,
                    topLeft = arcRect.topLeft,
                    size = arcRect.size,
                    style = stroke,
                )
            }
            drawDiamondPoint(cx + rx, cy, dr, 0.85f)
            drawDiamondPoint(cx - rx, cy, dr, 0.85f)
            drawDiamondPoint(cx, cy + ry, dr * 1.15f, 0.94f)
        }
    }
}

@Composable
fun CharacterBackpackSlotBox(
    unlocked: Boolean,
    selected: Boolean,
    itemId: String?,
    iconDescription: String?,
    durabilityFraction: Float?,
    quantity: Long?,
    scale: Float,
    testTagName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hapticsEnabled = LocalGameHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }

    val fillBrush: Brush? = when {
        selected -> Brush.verticalGradient(listOf(Color(0xEA2D3540), Color(0xEA171C23)))
        unlocked -> Brush.verticalGradient(listOf(Color(0xE41B2128), Color(0xE412171D)))
        else -> null
    }
    val outerBorder = when {
        selected -> HudIvory.copy(alpha = 0.94f)
        unlocked -> HudIvory.copy(alpha = 0.24f)
        else -> HudIvory.copy(alpha = 0.07f)
    }
    val innerBorder = when {
        selected -> HudIvory.copy(alpha = 0.34f)
        unlocked -> HudIvory.copy(alpha = 0.06f)
        else -> null
    }

    Box(
        modifier = modifier
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = HudIvory.copy(alpha = 0.35f)),
            ) {
                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag(testTagName),
        contentAlignment = Alignment.Center,
    ) {
        ChamferedHudSurface(
            chamfer = 6.5.dp * scale,
            fillColor = Color(0xF2080B0E),
            fillBrush = fillBrush,
            outerBorderColor = outerBorder,
            outerBorderWidth = if (selected) 1.15.dp else if (unlocked) 0.85.dp else 0.75.dp,
            innerBorderColor = innerBorder,
            innerBorderWidth = if (selected) 0.6.dp else 0.5.dp,
            innerInsetDp = if (selected) 3.2.dp else 2.8.dp,
            cornerTicksColor = if (unlocked && !selected) HudIvory.copy(alpha = 0.14f) else null,
            centerRadialHighlight = if (selected) Color(0x22F1EDE8) else null,
            modifier = Modifier.fillMaxSize(),
        ) {
            if (itemId != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 5.dp * scale, vertical = 4.dp * scale),
                ) {
                    CharacterBackpackItemGlyph(
                        itemId = itemId,
                        iconDescription = iconDescription,
                        alpha = if (selected) 1f else 0.95f,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(bottom = if (durabilityFraction != null) 4.dp * scale else 0.dp)
                            .fillMaxSize(if (durabilityFraction != null) 0.55f else 0.54f),
                    )

                    if (durabilityFraction != null) {
                        val dur = durabilityFraction.coerceIn(0f, 1f)
                        Canvas(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth(0.58f)
                                .height(2.2.dp * scale),
                        ) {
                            drawRect(color = Color(0xD8090B0E))
                            drawRect(
                                color = HudIvory,
                                size = Size(size.width * dur, size.height),
                            )
                        }
                    }

                    if (quantity != null && quantity > 1L) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 2.dp * scale),
                        ) {
                            HudCleanText(
                                text = "×${toPersianDigits(quantity.toInt())}",
                                fontSize = (7.6f * scale).sp,
                                fontWeight = FontWeight.SemiBold,
                                color = HudIvory,
                                layoutDirection = LayoutDirection.Ltr,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BackpackActionButton(
    label: String,
    @DrawableRes iconRes: Int,
    primary: Boolean,
    enabled: Boolean,
    scale: Float,
    testTagName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hapticsEnabled = LocalGameHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }

    val fillBrush = if (primary) {
        Brush.verticalGradient(listOf(Color(0xE628303A), Color(0xE61A2028)))
    } else {
        Brush.verticalGradient(listOf(Color(0xDA161B22), Color(0xDA0F1319)))
    }

    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.76f)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = HudIvory.copy(alpha = 0.35f)),
            ) {
                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag(testTagName),
        contentAlignment = Alignment.Center,
    ) {
        ChamferedHudSurface(
            chamfer = 5.5.dp * scale,
            fillBrush = fillBrush,
            outerBorderColor = if (primary) HudIvory.copy(alpha = 0.74f) else HudIvory.copy(alpha = 0.24f),
            outerBorderWidth = if (primary) 1.05.dp else 0.8.dp,
            innerBorderColor = HudIvory.copy(alpha = if (primary) 0.16f else 0.05f),
            innerBorderWidth = 0.55.dp,
            innerInsetDp = 3.dp,
            modifier = Modifier.fillMaxSize(),
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 5.dp * scale),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    HudCleanText(
                        text = label,
                        fontSize = (8.6f * scale).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = HudIvory,
                        layoutDirection = LayoutDirection.Rtl,
                    )
                    Spacer(modifier = Modifier.width(4.5.dp * scale))
                    Image(
                        painter = painterResource(id = iconRes),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(11.dp * scale),
                    )
                }
            }
        }
    }
}
