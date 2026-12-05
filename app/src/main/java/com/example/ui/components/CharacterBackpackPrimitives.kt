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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
fun resolveCharacterBackpackItemIcon(itemId: String): Int = when (itemId) {
    "wooden_club", "stone_spear" -> R.drawable.ic_hud_sword
    "stone_axe" -> R.drawable.ic_hud_axe
    "stone_pickaxe" -> R.drawable.ic_hud_pickaxe
    "stone_shovel" -> R.drawable.ic_hud_shovel
    "stone_sickle", "craft", "rope", "rope_trap" -> R.drawable.ic_hud_craft
    "meat_raw", "fat", "bone", "hide", "sinew", "feather" -> R.drawable.ic_hud_hand
    else -> R.drawable.ic_hud_craft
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
        Canvas(modifier = Modifier.fillMaxSize()) {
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
                val pad = 4.8.dp.toPx()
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
    trackColor: Color = Color(0xDC13171C),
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
                        color = fillColor,
                        size = Size(fillW, size.height),
                    )
                    drawRect(
                        color = highlightColor.copy(alpha = 0.56f),
                        size = Size(fillW, (size.height * 0.17f).coerceAtLeast(1.2.dp.toPx())),
                    )
                }
            }
            drawPath(
                trackPath,
                color = HudIvory.copy(alpha = 0.24f),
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
                        fontSize = (7.8f * scale).sp,
                    ),
                    color = HudIvory,
                    outlineColor = Color(0x9E080A0D),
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
                        fontSize = (if (isNumericRatio) 7.6f else 8.4f).times(scale).sp,
                    ),
                    color = HudIvory,
                    outlineColor = Color(0x9E080A0D),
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
        val stroke = Stroke(width = (1.15f * scale).dp.toPx())
        val arcColor = HudIvory.copy(alpha = 0.60f)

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

        val dr = 2.9.dp.toPx() * scale

        if (layer == null || layer == OrbitalPedestalLayer.BACK) {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x88000000), Color.Transparent),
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
            drawDiamondPoint(cx, cy - ry, dr * 0.85f, 0.72f)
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
    @DrawableRes iconRes: Int?,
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
        selected -> Color(0xD0242C35)
        unlocked -> Color(0x9E161C23)
        else -> Color(0xD40A0D11)
    }
    val outerBorder = when {
        selected -> HudIvory.copy(alpha = 0.92f)
        unlocked -> HudIvory.copy(alpha = 0.28f)
        else -> HudIvory.copy(alpha = 0.09f)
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
            if (iconRes != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 5.dp * scale, vertical = 4.dp * scale),
                ) {
                    Image(
                        painter = painterResource(id = iconRes),
                        contentDescription = iconDescription,
                        alpha = if (selected) 1f else 0.95f,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(bottom = if (durabilityFraction != null) 4.dp * scale else 0.dp)
                            .fillMaxSize(if (durabilityFraction != null) 0.56f else 0.58f),
                    )

                    if (durabilityFraction != null) {
                        val dur = durabilityFraction.coerceIn(0f, 1f)
                        Canvas(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth(0.58f)
                                .height(2.2.dp * scale),
                        ) {
                            drawRect(color = Color(0xC8090B0E))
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
                                    fontSize = (8.2f * scale).sp,
                                ),
                                color = HudIvory,
                                outlineColor = Color(0x9E080A0D),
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
            .alpha(if (enabled) 1f else 0.72f)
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
            fillColor = if (primary) Color(0xDC242C35) else Color(0xB8141A20),
            outerBorderColor = if (primary) HudIvory.copy(alpha = 0.86f) else HudIvory.copy(alpha = 0.32f),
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
                            fontSize = (8.8f * scale).sp,
                        ),
                        color = HudIvory,
                        outlineColor = Color(0x96080A0D),
                        outlineWidthDp = 0.65.dp * scale,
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
