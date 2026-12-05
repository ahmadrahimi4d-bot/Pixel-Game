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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.HudIvory
import com.example.ui.theme.LocalGameHapticsEnabled
import com.example.ui.theme.VazirmatnFontFamily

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
    val shadowTint = HudIvory.copy(alpha = alpha * 0.55f)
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
    fillColor: Color,
    outerBorderColor: Color,
    outerBorderWidth: Dp = 1.dp,
    innerBorderColor: Color? = null,
    cornerTicksColor: Color? = null,
    selectedGlowColor: Color? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val cPx = chamfer.toPx()
            val outer = buildChamferPath(size.width, size.height, cPx)
            if (selectedGlowColor != null) {
                drawPath(outer, color = selectedGlowColor, style = Stroke(width = 3.2.dp.toPx()))
            }
            drawPath(outer, color = fillColor)
            drawPath(outer, color = outerBorderColor, style = Stroke(width = outerBorderWidth.toPx()))

            if (innerBorderColor != null) {
                val inset = 2.8.dp.toPx()
                if (size.width > inset * 3f && size.height > inset * 3f) {
                    val innerC = (cPx - 2.dp.toPx()).coerceAtLeast(1.5.dp.toPx())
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
                    drawPath(innerPath, color = innerBorderColor, style = Stroke(width = 0.75.dp.toPx()))
                }
            }

            if (cornerTicksColor != null) {
                val pad = 5.dp.toPx()
                val len = 3.8.dp.toPx()
                val stroke = 0.8.dp.toPx()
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
    fillColor: Color,
    highlightColor: Color,
    trackColor: Color = Color(0xEC11151A),
    slant: Dp = 7.dp,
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
                        color = fillColor,
                        size = Size(fillW, size.height),
                    )
                    drawRect(
                        color = highlightColor.copy(alpha = 0.56f),
                        size = Size(fillW, (size.height * 0.16f).coerceAtLeast(1.2.dp.toPx())),
                    )
                }
            }
            drawPath(
                trackPath,
                color = HudIvory.copy(alpha = 0.22f),
                style = Stroke(width = 0.85.dp.toPx()),
            )
        }

        if (leftValueText != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 8.dp * scale),
            ) {
                HudOutlinedText(
                    text = leftValueText,
                    style = TextStyle(
                        fontFamily = VazirmatnFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (8.3f * scale).sp,
                    ),
                    color = HudIvory,
                    outlineColor = Color(0xA6080A0D),
                    outlineWidthDp = 0.65.dp * scale,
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
                HudOutlinedText(
                    text = rightValueOrLabelText,
                    style = TextStyle(
                        fontFamily = VazirmatnFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (if (isNumericRatio) 8.1f else 8.8f).times(scale).sp,
                    ),
                    color = HudIvory,
                    outlineColor = Color(0xA6080A0D),
                    outlineWidthDp = 0.65.dp * scale,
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
        val rx = (size.width * 0.45f).coerceAtLeast(10f)
        val ry = (size.height * 0.41f).coerceAtLeast(4f)
        val arcRect = Rect(cx - rx, cy - ry, cx + rx, cy + ry)
        val stroke = Stroke(width = (1.1.dp * scale).toPx(), join = StrokeJoin.Round)
        val arcColor = HudIvory.copy(alpha = 0.56f)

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

        val dr = 2.8.dp.toPx() * scale

        if (layer == null || layer == OrbitalPedestalLayer.BACK) {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x9C000000), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = rx,
                ),
                topLeft = Offset(cx - rx, cy - ry),
                size = Size(rx * 2f, ry * 2f),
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
            drawDiamondPoint(cx, cy - ry, dr * 0.85f, 0.70f)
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
            drawDiamondPoint(cx + rx, cy, dr, 0.90f)
            drawDiamondPoint(cx - rx, cy, dr, 0.90f)
            drawDiamondPoint(cx, cy + ry, dr * 1.08f, 0.96f)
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

    val fillColor = when {
        selected -> Color(0xE8242C35)
        unlocked -> Color(0xD8151B22)
        else -> Color(0xEA080B0E)
    }
    val outerBorder = when {
        selected -> HudIvory.copy(alpha = 0.92f)
        unlocked -> HudIvory.copy(alpha = 0.28f)
        else -> HudIvory.copy(alpha = 0.08f)
    }
    val innerBorder = when {
        selected -> HudIvory.copy(alpha = 0.36f)
        unlocked -> HudIvory.copy(alpha = 0.08f)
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
            fillColor = fillColor,
            outerBorderColor = outerBorder,
            outerBorderWidth = if (selected) 1.4.dp else if (unlocked) 1.0.dp else 0.85.dp,
            innerBorderColor = innerBorder,
            cornerTicksColor = if (unlocked && !selected) HudIvory.copy(alpha = 0.16f) else null,
            selectedGlowColor = if (selected) HudIvory.copy(alpha = 0.12f) else null,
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
                            .fillMaxSize(if (durabilityFraction != null) 0.56f else 0.54f),
                    )

                    if (durabilityFraction != null) {
                        val dur = durabilityFraction.coerceIn(0f, 1f)
                        Canvas(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth(0.58f)
                                .height(2.4.dp * scale),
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
                            HudOutlinedText(
                                text = "×${toPersianDigits(quantity.toInt())}",
                                style = TextStyle(
                                    fontFamily = VazirmatnFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = (8.4f * scale).sp,
                                ),
                                color = HudIvory,
                                outlineColor = Color(0xA6080A0D),
                                outlineWidthDp = 0.65.dp * scale,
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

    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.74f)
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
            chamfer = 6.dp * scale,
            fillColor = if (primary) Color(0xE8242C35) else Color(0xCC12171D),
            outerBorderColor = if (primary) HudIvory.copy(alpha = 0.88f) else HudIvory.copy(alpha = 0.32f),
            outerBorderWidth = if (primary) 1.3.dp else 0.95.dp,
            innerBorderColor = HudIvory.copy(alpha = if (primary) 0.24f else 0.08f),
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
                    HudOutlinedText(
                        text = label,
                        style = TextStyle(
                            fontFamily = VazirmatnFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (9.2f * scale).sp,
                        ),
                        color = HudIvory,
                        outlineColor = Color(0x9E080A0D),
                        outlineWidthDp = 0.65.dp * scale,
                        layoutDirection = LayoutDirection.Rtl,
                    )
                    Spacer(modifier = Modifier.width(4.5.dp * scale))
                    Image(
                        painter = painterResource(id = iconRes),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(11.5.dp * scale),
                    )
                }
            }
        }
    }
}
